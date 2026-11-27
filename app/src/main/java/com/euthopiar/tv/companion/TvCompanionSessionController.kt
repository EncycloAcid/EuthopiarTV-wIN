package com.euthopiar.tv.companion

import android.content.Context
import com.euthopiar.data.backup.ConfigurationBackupManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicLong

sealed interface TvCompanionSessionState {
    data object Idle : TvCompanionSessionState
    data object Starting : TvCompanionSessionState
    data class Active(
        val portalUrl: String,
        val displayUrl: String,
        val ipAddress: String,
        val port: Int,
        val section: PortalSection,
        val phoneConnected: Boolean = false,
        val pendingCommit: PendingTvCommit? = null,
        val lastAppliedMessage: String? = null
    ) : TvCompanionSessionState

    data class Error(val message: String) : TvCompanionSessionState
}

class TvCompanionSessionController(
    private val context: Context,
    private val onSearchQueryPushed: ((query: String, submit: Boolean) -> Unit)? = null,
    private val onChangesApplied: (() -> Unit)? = null,
    private val onAvatarApplied: ((avatarId: String) -> Unit)? = null
) {
    companion object {
        private const val IDLE_TIMEOUT_MS = 10L * 60L * 1000L
        private val safeCustomFileNameRegex = Regex("""^[a-zA-Z0-9_.-]+\.(png|jpg|jpeg)$""")
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val commitMutex = Mutex()
    private val lastActivityAtMs = AtomicLong(0L)

    private var scope: CoroutineScope? = null
    private var server: TvCompanionHttpServer? = null
    private var idleWatchdogJob: Job? = null
    private var activeSection: PortalSection = PortalSection.PLUGINS
    private var activeTargetProfileId: String? = null
    private var activeIpAddress: String? = null
    private var currentToken: String = ""

    private val _state = MutableStateFlow<TvCompanionSessionState>(TvCompanionSessionState.Idle)
    val state: StateFlow<TvCompanionSessionState> = _state.asStateFlow()

    @Volatile
    private var latestCommitRecord: PendingTvCommit? = null

    fun start(section: PortalSection, targetProfileId: String? = null) {
        stop()
        activeSection = section
        activeTargetProfileId = targetProfileId
        _state.value = TvCompanionSessionState.Starting

        val lanResult = LanNetworkResolver.resolveLocalLanAddress()
        if (lanResult is LanAddressResult.Unavailable) {
            _state.value = TvCompanionSessionState.Error(lanResult.reason)
            return
        }
        val ready = lanResult as LanAddressResult.Ready
        activeIpAddress = ready.ipAddress
        currentToken = generateSecureToken()
        latestCommitRecord = null

        val httpServer = TvCompanionHttpServer(
            sessionToken = currentToken,
            onHandleRequest = { req -> routeRequest(req) }
        )

        val bindResult = httpServer.start()
        if (bindResult.isFailure) {
            _state.value = TvCompanionSessionState.Error(
                bindResult.exceptionOrNull()?.message ?: "Could not start local companion portal"
            )
            return
        }

        val port = bindResult.getOrThrow()
        server = httpServer
        lastActivityAtMs.set(System.currentTimeMillis())

        val sectionParam = section.queryParam
        val portalUrl = "http://${ready.ipAddress}:$port/?token=$currentToken&section=$sectionParam"
        val displayUrl = "http://${ready.ipAddress}:$port"

        _state.value = TvCompanionSessionState.Active(
            portalUrl = portalUrl,
            displayUrl = displayUrl,
            ipAddress = ready.ipAddress,
            port = port,
            section = section
        )

        val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = sessionScope
        idleWatchdogJob = sessionScope.launch {
            while (true) {
                delay(30_000L)
                val idleMs = System.currentTimeMillis() - lastActivityAtMs.get()
                if (idleMs >= IDLE_TIMEOUT_MS) {
                    stop()
                    _state.value = TvCompanionSessionState.Error(
                        "Session timed out after 10 minutes of inactivity. Reopen to generate a fresh QR code."
                    )
                    break
                }
            }
        }
    }

    fun stop() {
        runCatching { idleWatchdogJob?.cancel() }
        runCatching { server?.stop() }
        runCatching { scope?.cancel() }
        idleWatchdogJob = null
        server = null
        scope = null
        latestCommitRecord = null
        currentToken = ""
        activeIpAddress = null
        activeTargetProfileId = null
        _state.value = TvCompanionSessionState.Idle
    }

    fun approvePendingCommit() {
        val sessionScope = scope ?: return
        sessionScope.launch {
            commitMutex.withLock {
                val pending = latestCommitRecord ?: return@withLock
                if (pending.status != CommitApprovalStatus.AWAITING_TV_CONFIRMATION) return@withLock

                val applying = pending.copy(status = CommitApprovalStatus.APPLYING)
                latestCommitRecord = applying
                updateActiveState { it.copy(pendingCommit = applying) }

                val result = TvCompanionCommitEngine.applyApprovedCommit(
                    context = context,
                    commit = applying,
                    onAvatarResolved = { avatarId -> onAvatarApplied?.invoke(avatarId) }
                )
                if (result.isSuccess) {
                    val msg = result.getOrDefault("Changes applied to TV")
                    val applied = applying.copy(
                        status = CommitApprovalStatus.APPLIED,
                        resultMessage = msg
                    )
                    latestCommitRecord = applied
                    updateActiveState {
                        it.copy(
                            pendingCommit = null,
                            lastAppliedMessage = msg
                        )
                    }
                    onChangesApplied?.invoke()
                } else {
                    val errMsg = result.exceptionOrNull()?.message ?: "Failed to apply changes"
                    val failed = applying.copy(
                        status = CommitApprovalStatus.FAILED,
                        resultMessage = errMsg
                    )
                    latestCommitRecord = failed
                    updateActiveState {
                        it.copy(
                            pendingCommit = null,
                            lastAppliedMessage = "Apply error: $errMsg"
                        )
                    }
                }
            }
        }
    }

    fun rejectPendingCommit() {
        val sessionScope = scope ?: return
        sessionScope.launch {
            commitMutex.withLock {
                val pending = latestCommitRecord ?: return@withLock
                if (pending.status != CommitApprovalStatus.AWAITING_TV_CONFIRMATION) return@withLock
                val rejected = pending.copy(
                    status = CommitApprovalStatus.REJECTED_ON_TV,
                    resultMessage = "Rejected on TV — your edits remain on your phone"
                )
                latestCommitRecord = rejected
                updateActiveState {
                    it.copy(
                        pendingCommit = null,
                        lastAppliedMessage = "Pending changes rejected"
                    )
                }
            }
        }
    }

    private suspend fun routeRequest(req: HttpRequest): HttpResponse {
        touchActivity()
        return when {
            req.method == "GET" && (req.path == "/" || req.path == "/index.html") -> {
                markPhoneConnected()
                val html = TvCompanionWebPortalHtml.buildPage(
                    sessionToken = currentToken,
                    initialSection = activeSection.queryParam
                )
                HttpResponse.html(200, html)
            }

            req.method == "GET" && req.path == "/api/state" -> {
                markPhoneConnected()
                val snapshot = TvCompanionCommitEngine.buildSnapshot(
                    context = context,
                    initialSection = activeSection,
                    pendingCommit = latestCommitRecord,
                    targetProfileId = activeTargetProfileId
                )
                HttpResponse.json(200, json.encodeToString(snapshot))
            }

            req.method == "GET" && req.path == "/api/commit/status" -> {
                val resp = CommitStatusResponse(
                    active = server != null,
                    commit = latestCommitRecord?.toDto()
                )
                HttpResponse.json(200, json.encodeToString(resp))
            }

            req.method == "POST" && req.path == "/api/commit" -> {
                handleCommitPost(req)
            }

            req.method == "GET" && req.path == "/api/simkl/auth-url" -> {
                val authUrl = TvCompanionCommitEngine.generateSimklAuthUrl(context)
                HttpResponse.json(200, json.encodeToString(SimklAuthUrlResponse(authUrl)))
            }

            req.method == "GET" && (req.path == "/api/trakt-auth" || req.path == "/api/trakt/auth-url") -> {
                val authUrl = TvCompanionCommitEngine.generateTraktAuthUrl(context)
                HttpResponse.json(200, json.encodeToString(TraktAuthUrlResponse(authUrl)))
            }

            req.method == "GET" && req.path == "/api/google/auth-url" -> {
                val (authUrl, configured) = TvCompanionCommitEngine.generateGoogleAuthUrl()
                HttpResponse.json(200, json.encodeToString(GoogleAuthUrlResponse(authUrl, configured)))
            }

            req.method == "GET" && req.path == "/api/avatar/image" -> {
                serveAvatarImage(req.queryParams["id"])
            }

            req.method == "GET" && req.path == "/api/backup/export" -> {
                val backupRes = ConfigurationBackupManager(context).exportConfigurationJson()
                if (backupRes.isSuccess) {
                    val fileName = "euthopiar-tv-backup-${System.currentTimeMillis() / 1000L}.json"
                    HttpResponse.downloadJson(fileName, backupRes.getOrThrow())
                } else {
                    val err = backupRes.exceptionOrNull()?.message ?: "Export failed"
                    HttpResponse.json(500, """{"error":"${err.replace("\"", "'")}"}""")
                }
            }

            req.method == "POST" && req.path == "/api/backup/inspect" -> {
                val body = runCatching {
                    json.decodeFromString<BackupInspectRequest>(req.bodyText())
                }.getOrNull() ?: return HttpResponse.json(400, """{"error":"Malformed backup inspection request"}""")

                val inspection = ConfigurationBackupManager(context).inspectBackupJson(body.rawJson)
                val summary = inspection.summary
                val response = BackupInspectResponse(
                    valid = inspection.isValid,
                    errorMessage = inspection.errorMessage,
                    preferencesCount = summary?.preferencesCount ?: 0,
                    profilesCount = summary?.profilesCount ?: 0,
                    repositoriesCount = summary?.repositoriesCount ?: 0,
                    addonsCount = summary?.addonsCount ?: 0,
                    playlistsCount = summary?.playlistsCount ?: 0,
                    savedContentCount = summary?.savedContentCount ?: 0,
                    historyCount = summary?.historyCount ?: 0,
                    deviceModel = summary?.deviceModel,
                    appVersion = summary?.appVersion
                )
                HttpResponse.json(200, json.encodeToString(response))
            }

            req.method == "POST" && req.path == "/api/search/push" -> {
                markPhoneConnected()
                val pushReq = runCatching {
                    json.decodeFromString<SearchPushRequest>(req.bodyText())
                }.getOrNull() ?: return HttpResponse.json(400, """{"error":"Malformed search payload"}""")

                val cleanQuery = pushReq.query.take(120)
                onSearchQueryPushed?.invoke(cleanQuery, pushReq.submit)
                HttpResponse.json(200, json.encodeToString(SearchPushResponse(true, cleanQuery)))
            }

            else -> HttpResponse.json(404, """{"error":"Endpoint not found"}""")
        }
    }

    private suspend fun handleCommitPost(req: HttpRequest): HttpResponse {
        val parsed = runCatching {
            json.decodeFromString<PortalCommitRequest>(req.bodyText())
        }.getOrElse {
            return HttpResponse.json(400, """{"error":"Malformed commit JSON payload"}""")
        }

        val busy = commitMutex.withLock {
            val current = latestCommitRecord
            current != null && (
                current.status == CommitApprovalStatus.AWAITING_TV_CONFIRMATION ||
                    current.status == CommitApprovalStatus.APPLYING
                )
        }
        if (busy) {
            return HttpResponse.json(
                409,
                json.encodeToString(
                    PortalCommitResponse(
                        accepted = false,
                        message = "A commit is already awaiting confirmation on your TV screen.",
                        commit = latestCommitRecord?.toDto()
                    )
                )
            )
        }

        val outcome = TvCompanionCommitEngine.validateAndStageCommit(
            context = context,
            request = parsed,
            serverIp = activeIpAddress
        )

        return when (outcome) {
            is StageCommitOutcome.NoValidChanges -> {
                HttpResponse.json(
                    422,
                    json.encodeToString(
                        PortalCommitResponse(
                            accepted = false,
                            message = outcome.message,
                            validationResults = outcome.validationResults
                        )
                    )
                )
            }
            is StageCommitOutcome.Staged -> {
                val staged = commitMutex.withLock {
                    val existing = latestCommitRecord
                    if (existing != null && (
                            existing.status == CommitApprovalStatus.AWAITING_TV_CONFIRMATION ||
                                existing.status == CommitApprovalStatus.APPLYING
                            )
                    ) {
                        null
                    } else {
                        latestCommitRecord = outcome.pendingCommit
                        updateActiveState { it.copy(pendingCommit = outcome.pendingCommit) }
                        outcome.pendingCommit
                    }
                }
                if (staged == null) {
                    HttpResponse.json(
                        409,
                        json.encodeToString(
                            PortalCommitResponse(
                                accepted = false,
                                message = "Another commit is already waiting on your TV."
                            )
                        )
                    )
                } else {
                    HttpResponse.json(
                        200,
                        json.encodeToString(
                            PortalCommitResponse(
                                accepted = true,
                                message = "Validated and sent to your TV. Confirm on your TV screen to apply.",
                                commit = staged.toDto(),
                                validationResults = outcome.validationResults
                            )
                        )
                    )
                }
            }
        }
    }

    private fun touchActivity() {
        lastActivityAtMs.set(System.currentTimeMillis())
    }

    private fun markPhoneConnected() {
        updateActiveState { if (it.phoneConnected) it else it.copy(phoneConnected = true) }
    }

    private fun updateActiveState(transform: (TvCompanionSessionState.Active) -> TvCompanionSessionState.Active) {
        _state.update { current ->
            if (current is TvCompanionSessionState.Active) transform(current) else current
        }
    }

    private fun generateSecureToken(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun serveAvatarImage(rawId: String?): HttpResponse {
        val id = rawId?.trim().orEmpty()
        if (id.isEmpty()) return HttpResponse.json(400, """{"error":"Missing avatar id"}""")

        if (Regex("""^avatar_[1-8]$""").matches(id)) {
            val bytes = runCatching {
                context.assets.open("profiles/$id.png").use { it.readBytes() }
            }.getOrNull() ?: return HttpResponse.json(404, """{"error":"Avatar preset not found"}""")
            return HttpResponse.bytes(200, "image/png", bytes)
        }

        if (id.startsWith("custom:")) {
            val fileName = id.removePrefix("custom:")
            if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\") ||
                !safeCustomFileNameRegex.matches(fileName)
            ) {
                return HttpResponse.json(400, """{"error":"Invalid avatar identifier"}""")
            }
            val file = com.euthopiar.data.profile.CustomAvatarRepository.getAvatarFile(context, fileName)
            if (!file.exists()) return HttpResponse.json(404, """{"error":"Custom avatar not found"}""")
            val bytes = runCatching { file.readBytes() }.getOrNull()
                ?: return HttpResponse.json(500, """{"error":"Unable to read avatar"}""")
            val mime = if (fileName.endsWith(".jpg", true) || fileName.endsWith(".jpeg", true)) {
                "image/jpeg"
            } else {
                "image/png"
            }
            return HttpResponse.bytes(200, mime, bytes)
        }

        return HttpResponse.json(404, """{"error":"Unknown avatar id"}""")
    }
}
