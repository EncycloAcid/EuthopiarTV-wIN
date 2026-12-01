package com.euthopiar.tv.ecosystem

import com.euthopiar.core.model.MediaType
import kotlinx.serialization.Serializable
import java.net.URI
import java.util.Locale

const val TV_COMPANION_DEFAULT_PORT = 47831
const val TV_COMPANION_NSD_SERVICE_TYPE = "_euthopiar._tcp."
const val TV_COMPANION_PROTOCOL_VERSION = 2
const val TV_COMPANION_UDP_DISCOVERY_PORT = 47832
const val TV_COMPANION_UDP_DISCOVER_MAGIC = "EUTHOPIAR_DISCOVER_V1"
const val TV_COMPANION_UDP_ANNOUNCE_MAGIC = "EUTHOPIAR_TV_V1"

@Serializable
data class TvInfoResponse(
    val ok: Boolean = true,
    val tvId: String,
    val tvName: String,
    val port: Int,
    val appVersion: String,
    val protocolVersion: Int = TV_COMPANION_PROTOCOL_VERSION
)

@Serializable
data class TvUdpReplyPacket(
    val magic: String = TV_COMPANION_UDP_ANNOUNCE_MAGIC,
    val tvId: String,
    val tvName: String,
    val port: Int,
    val version: String,
    val protocolVersion: Int = TV_COMPANION_PROTOCOL_VERSION
)

@Serializable
data class TvPairRequest(
    val pin: String = "",
    val deviceName: String = "Euthopiar Mobile",
    val protocolVersion: Int = 1
)

@Serializable
data class TvPairResponse(
    val ok: Boolean,
    val token: String? = null,
    val tvId: String? = null,
    val tvName: String? = null,
    val error: String? = null
)

@Serializable
data class TvOkResponse(
    val ok: Boolean,
    val error: String? = null
)

@Serializable
data class TvConfigPushResponse(
    val ok: Boolean,
    val reposAdded: Int = 0,
    val addonsAdded: Int = 0,
    val debridUpdated: Boolean = false,
    val error: String? = null
)

@Serializable
data class TvHandoffPayload(
    val action: String = "play",
    val mediaId: String,
    val title: String = "",
    val mediaType: String = "MOVIE",
    val provider: String? = null,
    val episodeData: String? = null,
    val episodeTitle: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val streamUrl: String? = null,
    val streamHeaders: Map<String, String> = emptyMap(),
    val isM3u8: Boolean = false,
    val subtitleUrl: String? = null,
    val subtitleLabel: String? = null,
    val profileId: String? = null
)

@Serializable
data class TvConfigPushPayload(
    val repoUrls: List<String> = emptyList(),
    val stremioAddonUrls: List<String> = emptyList(),
    val activeDebridProvider: String? = null,
    val realDebridApiKey: String? = null,
    val allDebridApiKey: String? = null,
    val torBoxApiKey: String? = null,
    val debridEnabled: Boolean? = null
)

@Serializable
data class TvRemoteCommand(
    val command: String,
    val valueMs: Long? = null,
    val text: String? = null,
    val key: String? = null
)

@Serializable
data class TvLiveStatus(
    val isPlaying: Boolean = false,
    val mediaId: String? = null,
    val title: String? = null,
    val episodeTitle: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val posterUrl: String? = null,
    val activeInputFocused: Boolean = false,
    val currentInputHint: String? = null
)

@Serializable
data class TvWsEnvelope(
    val type: String,
    val status: TvLiveStatus? = null,
    val command: TvRemoteCommand? = null
)

@Serializable
data class PairedPhoneDevice(
    val id: String,
    val deviceName: String,
    val token: String,
    val pairedAtMs: Long
)

data class TvHandoffLaunchArgs(
    val initialPositionMs: Long,
    val directStreamUrl: String?,
    val directStreamHeaders: Map<String, String>,
    val directIsM3u8: Boolean,
    val directSubtitleUrl: String?,
    val directSubtitleLabel: String?,
    val posterUrl: String?,
    val backdropUrl: String?
)

data class TvEcosystemUiState(
    val enabled: Boolean = true,
    val isRunning: Boolean = false,
    val lanIp: String? = null,
    val port: Int = TV_COMPANION_DEFAULT_PORT,
    val tvId: String = "",
    val tvName: String = "Living Room TV",
    val pairingPin: String = "",
    val pairedDevices: List<PairedPhoneDevice> = emptyList(),
    val connectedDeviceNames: Set<String> = emptySet(),
    val errorMessage: String? = null,
    val qrPayload: String = ""
)

fun normalizeHandoffMediaType(raw: String?): MediaType {
    return when (raw?.trim()?.uppercase(Locale.US)) {
        "SERIES", "TV", "TV_SERIES", "SHOW" -> MediaType.TV_SERIES
        "ANIME" -> MediaType.ANIME
        "LIVE", "LIVE_TV" -> MediaType.LIVE_TV
        else -> MediaType.MOVIE
    }
}

fun isLoopbackOrLocalUrl(url: String?): Boolean {
    val clean = url?.trim()?.takeIf { it.isNotEmpty() } ?: return true
    val lower = clean.lowercase(Locale.US)
    if (lower.startsWith("file://") || lower.startsWith("content://")) return true
    val host = runCatching { URI(clean).host?.lowercase(Locale.US).orEmpty().removeSurrounding("[", "]") }.getOrDefault("")
    if (host.isBlank()) return true
    return host == "localhost" ||
        host.endsWith(".localhost") ||
        host == "::1" ||
        host == "0.0.0.0" ||
        host.startsWith("127.")
}

fun normalizeDebridProviderId(raw: String?): String? {
    val clean = raw?.trim()?.uppercase(Locale.US) ?: return null
    return when {
        clean.isBlank() || clean == "NONE" -> null
        clean == "REAL_DEBRID" || clean == "REALDEBRID" -> "realdebrid"
        clean == "ALL_DEBRID" || clean == "ALLDEBRID" -> "alldebrid"
        clean == "TORBOX" || clean == "TOR_BOX" -> "torbox"
        else -> null
    }
}

fun buildPairingQrPayload(host: String?, port: Int, pin: String, tvName: String): String {
    if (host.isNullOrBlank()) return ""
    val encodedName = java.net.URLEncoder.encode(tvName.ifBlank { "Living Room TV" }, "UTF-8").replace("+", "%20")
    return "euthopiar-tv://pair?host=$host&port=$port&pin=$pin&name=$encodedName"
}
