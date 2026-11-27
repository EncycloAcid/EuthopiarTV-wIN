package com.euthopiar.tv.ecosystem

import android.content.Context
import android.os.Build
import android.util.Log
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.tv.companion.LanAddressResult
import com.euthopiar.tv.companion.LanNetworkResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class TvEcosystemCompanionManager private constructor(private val appContext: Context) {

    companion object {
        @Volatile
        private var instance: TvEcosystemCompanionManager? = null

        fun getInstance(context: Context): TvEcosystemCompanionManager {
            return instance ?: synchronized(this) {
                instance ?: TvEcosystemCompanionManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val prefs = PreferencesRepository.getInstance(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val secureRandom = SecureRandom()
    private val pinLock = Any()
    private val devicesLock = Any()
    private val lifecycleMutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Volatile private var activePin: String = generateRandomPin()
    @Volatile private var pairedDevicesList: List<PairedPhoneDevice> = emptyList()
    @Volatile private var cachedTvId: String = ""
    @Volatile private var cachedTvName: String = ""

    private val nsdAdvertiser = TvNsdAdvertiser(appContext)
    private val pairRateLimiter = TvMobileCompanionServer.PairRateLimiter()
    private var server: TvMobileCompanionServer? = null
    private var statusTickerJob: Job? = null
    private var wsCollectJob: Job? = null
    private var initialized = false

    private val _uiState = MutableStateFlow(TvEcosystemUiState(pairingPin = activePin))
    val uiState: StateFlow<TvEcosystemUiState> = _uiState.asStateFlow()

    suspend fun startIfEnabled() {
        val enabled = prefs.tvCompanionEnabled.first()
        ensureMetadataLoaded()
        if (enabled) {
            startInternal()
        } else {
            refreshUiState(enabled = false, isRunning = false, error = null)
        }
    }

    fun setEnabled(enabled: Boolean) {
        scope.launch {
            prefs.setTvCompanionEnabled(enabled)
            ensureMetadataLoaded()
            if (enabled) {
                startInternal()
            } else {
                stopInternal()
            }
        }
    }

    fun regeneratePin() {
        synchronized(pinLock) {
            activePin = generateRandomPin()
        }
        refreshUiState(
            enabled = _uiState.value.enabled,
            isRunning = server?.isRunning == true,
            error = _uiState.value.errorMessage
        )
    }

    fun refreshNetworkState() {
        scope.launch {
            ensureMetadataLoaded()
            val ip = (LanNetworkResolver.resolveLocalLanAddress() as? LanAddressResult.Ready)?.ipAddress
            refreshUiState(
                enabled = _uiState.value.enabled,
                isRunning = server?.isRunning == true,
                error = _uiState.value.errorMessage,
                resolvedIp = ip
            )
        }
    }

    fun revokeDevice(deviceId: String) {
        scope.launch {
            var removedToken: String? = null
            val updated = synchronized(devicesLock) {
                val target = pairedDevicesList.firstOrNull { it.id == deviceId }
                removedToken = target?.token
                pairedDevicesList.filterNot { it.id == deviceId }.also { pairedDevicesList = it }
            }
            removedToken?.let { server?.disconnectToken(it) }
            persistPairedDevices(updated)
            refreshUiState(
                enabled = _uiState.value.enabled,
                isRunning = server?.isRunning == true,
                error = _uiState.value.errorMessage
            )
        }
    }

    fun revokeAllDevices() {
        scope.launch {
            synchronized(devicesLock) { pairedDevicesList = emptyList() }
            server?.disconnectAllClients()
            persistPairedDevices(emptyList())
            regeneratePin()
        }
    }

    private suspend fun ensureMetadataLoaded() {
        if (initialized) return
        lifecycleMutex.withLock {
            if (initialized) return
            val existingId = prefs.tvCompanionDeviceId.first().trim()
            val finalId = existingId.ifEmpty {
                UUID.randomUUID().toString().also { prefs.setTvCompanionDeviceId(it) }
            }
            val existingName = prefs.tvCompanionDeviceName.first().trim()
            val finalName = existingName.ifEmpty {
                computeDefaultTvName().also { prefs.setTvCompanionDeviceName(it) }
            }
            val rawDevices = prefs.tvCompanionPairedDevicesJson.first()
            val loadedDevices = runCatching {
                json.decodeFromString<List<PairedPhoneDevice>>(rawDevices)
            }.getOrDefault(emptyList())

            cachedTvId = finalId
            cachedTvName = finalName
            synchronized(devicesLock) { pairedDevicesList = loadedDevices }
            initialized = true
        }
    }

    private suspend fun startInternal() {
        lifecycleMutex.withLock {
            if (server?.isRunning == true) {
                refreshUiState(enabled = true, isRunning = true, error = null)
                return
            }
            val srv = TvMobileCompanionServer(
                validatePinAndIssueToken = { pin, deviceName ->
                    handlePairAttempt(pin, deviceName, "unknown")
                },
                authenticateBearerToken = ::authenticateToken,
                onHandoff = { payload, deviceName ->
                    TvEcosystemBridge.emitHandoff(payload, deviceName)
                },
                onCommand = { command, _ ->
                    TvEcosystemBridge.dispatchRemoteCommand(appContext, command)
                },
                onConfigPush = { payload, deviceName ->
                    val res = TvEcosystemConfigSyncEngine.applyConfigPush(appContext, payload)
                    if (res.ok) {
                        val addedTotal = res.reposAdded + res.addonsAdded
                        val msg = if (addedTotal > 0 || res.debridUpdated) {
                            "Synced config from $deviceName"
                        } else {
                            "Config already up to date with $deviceName"
                        }
                        TvEcosystemBridge.emitToast(msg)
                    }
                    res
                },
                currentStatusProvider = { TvEcosystemBridge.liveStatus.value },
                validatePinWithAddress = ::handlePairAttempt,
                pairRateLimiter = pairRateLimiter
            )
            val startRes = srv.start(TV_COMPANION_DEFAULT_PORT)
            if (startRes.isFailure) {
                val msg = startRes.exceptionOrNull()?.message ?: "Could not bind port $TV_COMPANION_DEFAULT_PORT"
                Log.w("TvCompanionManager", "Server start failed: $msg")
                refreshUiState(enabled = true, isRunning = false, error = msg)
                return
            }
            server = srv
            val boundPort = startRes.getOrDefault(TV_COMPANION_DEFAULT_PORT)
            val appVersion = runCatching {
                appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName ?: "1.0.0"
            }.getOrDefault("1.0.0")

            nsdAdvertiser.start(
                serviceName = cachedTvName,
                port = boundPort,
                tvName = cachedTvName,
                tvId = cachedTvId,
                versionName = appVersion
            )

            wsCollectJob?.cancel()
            wsCollectJob = scope.launch {
                srv.connectedDeviceNames.collect { names ->
                    _uiState.update { it.copy(connectedDeviceNames = names) }
                }
            }
            startStatusTicker(srv)
            refreshUiState(enabled = true, isRunning = true, error = null)
        }
    }

    private suspend fun stopInternal() {
        lifecycleMutex.withLock {
            statusTickerJob?.cancel()
            statusTickerJob = null
            wsCollectJob?.cancel()
            wsCollectJob = null
            nsdAdvertiser.stop()
            server?.stop()
            server = null
            refreshUiState(enabled = false, isRunning = false, error = null)
        }
    }

    private fun startStatusTicker(srv: TvMobileCompanionServer) {
        statusTickerJob?.cancel()
        statusTickerJob = scope.launch {
            var lastPushedStatus: TvLiveStatus? = null
            var lastPushTimeMs = 0L
            launch {
                TvEcosystemBridge.liveStatus.collect { status ->
                    if (srv.connectedDeviceNames.value.isNotEmpty() && status != lastPushedStatus) {
                        lastPushedStatus = status
                        lastPushTimeMs = System.currentTimeMillis()
                        srv.broadcastStatus(status)
                    }
                }
            }
            while (isActive) {
                delay(1000L)
                val clientsActive = srv.connectedDeviceNames.value.isNotEmpty()
                if (!clientsActive) continue
                val current = TvEcosystemBridge.liveStatus.value
                val elapsed = System.currentTimeMillis() - lastPushTimeMs
                if (current != lastPushedStatus || (current.isPlaying && elapsed >= 950L)) {
                    lastPushedStatus = current
                    lastPushTimeMs = System.currentTimeMillis()
                    srv.broadcastStatus(current)
                }
            }
        }
    }

    private suspend fun handlePairAttempt(
        providedPin: String,
        deviceName: String,
        remoteAddress: String
    ): TvMobileCompanionServer.PairResult {
        val normalizedProvided = providedPin.filter { it.isDigit() }
        val expected = synchronized(pinLock) { activePin }
        if (normalizedProvided.length != 6 ||
            !MessageDigest.isEqual(normalizedProvided.toByteArray(), expected.toByteArray())
        ) {
            return TvMobileCompanionServer.PairResult.Rejected("Invalid pairing PIN")
        }

        val cleanName = deviceName
            .filterNot { it.isISOControl() }
            .trim()
            .ifBlank { "Euthopiar Mobile" }
            .take(48)
        val approved = TvEcosystemBridge.requestPairApproval(
            deviceName = cleanName,
            remoteAddress = remoteAddress
        )
        if (!approved) {
            return TvMobileCompanionServer.PairResult.Rejected("Pairing declined on TV")
        }
        val token = generateHexToken(32)
        val newDevice = PairedPhoneDevice(
            id = UUID.randomUUID().toString(),
            deviceName = cleanName,
            token = token,
            pairedAtMs = System.currentTimeMillis()
        )
        val updatedList = synchronized(devicesLock) {
            val filtered = pairedDevicesList.filterNot { it.deviceName.equals(cleanName, ignoreCase = true) }
            (listOf(newDevice) + filtered).take(12).also { pairedDevicesList = it }
        }
        persistPairedDevices(updatedList)
        TvEcosystemBridge.emitToast("Paired with $cleanName")
        refreshUiState(
            enabled = _uiState.value.enabled,
            isRunning = server?.isRunning == true,
            error = null
        )
        return TvMobileCompanionServer.PairResult.Accepted(
            TvPairResponse(
                ok = true,
                token = token,
                tvId = cachedTvId,
                tvName = cachedTvName,
                error = null
            )
        )
    }

    private fun authenticateToken(token: String): TvMobileCompanionServer.AuthenticatedDevice? {
        val candidateBytes = token.trim().toByteArray(Charsets.UTF_8)
        if (candidateBytes.isEmpty()) return null
        val snapshot = synchronized(devicesLock) { pairedDevicesList }
        for (device in snapshot) {
            if (MessageDigest.isEqual(device.token.toByteArray(Charsets.UTF_8), candidateBytes)) {
                return TvMobileCompanionServer.AuthenticatedDevice(
                    token = device.token,
                    deviceName = device.deviceName
                )
            }
        }
        return null
    }

    private suspend fun persistPairedDevices(list: List<PairedPhoneDevice>) {
        runCatching {
            prefs.setTvCompanionPairedDevicesJson(json.encodeToString(list))
        }
    }

    private fun refreshUiState(
        enabled: Boolean,
        isRunning: Boolean,
        error: String?,
        resolvedIp: String? = (LanNetworkResolver.resolveLocalLanAddress() as? LanAddressResult.Ready)?.ipAddress
    ) {
        val pinSnapshot = synchronized(pinLock) { activePin }
        val devicesSnapshot = synchronized(devicesLock) { pairedDevicesList }
        val port = server?.listeningPort?.takeIf { it > 0 } ?: TV_COMPANION_DEFAULT_PORT
        val qr = if (!resolvedIp.isNullOrBlank()) {
            "euthopiar-tv://pair?host=$resolvedIp&port=$port&pin=$pinSnapshot"
        } else {
            ""
        }
        _uiState.value = TvEcosystemUiState(
            enabled = enabled,
            isRunning = isRunning,
            lanIp = resolvedIp,
            port = port,
            tvId = cachedTvId,
            tvName = cachedTvName.ifBlank { computeDefaultTvName() },
            pairingPin = pinSnapshot,
            pairedDevices = devicesSnapshot,
            connectedDeviceNames = server?.connectedDeviceNames?.value ?: emptySet(),
            errorMessage = error,
            qrPayload = qr
        )
    }

    private fun generateRandomPin(): String {
        val num = secureRandom.nextInt(1_000_000)
        return String.format(java.util.Locale.US, "%06d", num)
    }

    private fun generateHexToken(numBytes: Int): String {
        val bytes = ByteArray(numBytes)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun computeDefaultTvName(): String {
        val model = Build.MODEL.orEmpty().trim()
        val mfg = Build.MANUFACTURER.orEmpty().trim()
        return when {
            model.isBlank() -> "Living Room TV"
            model.startsWith(mfg, ignoreCase = true) -> model
            mfg.isNotBlank() -> "${mfg.replaceFirstChar { it.uppercase() }} $model"
            else -> model
        }.take(40)
    }
}
