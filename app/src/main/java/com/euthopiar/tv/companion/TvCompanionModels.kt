package com.euthopiar.tv.companion

import com.euthopiar.core.sync.supabase.SupabaseSession
import com.euthopiar.data.backup.BackupInspectionResult
import kotlinx.serialization.Serializable

enum class PortalSection(val queryParam: String, val displayTitle: String) {
    PLUGINS("plugins", "Plugins & Repositories"),
    ADDONS("addons", "Stremio Addons"),
    DEBRID("debrid", "Debrid Services"),
    TRAKT("trakt", "Trakt.tv Tracking"),
    SIMKL("simkl", "Simkl Tracking"),
    GOOGLE("google", "Google Cloud Sync"),
    AVATAR("avatar", "Profile Avatar"),
    BACKUP("backup", "Backup & Restore"),
    SEARCH("search", "TV Search Keyboard")
}

@Serializable
enum class ChangeOperation {
    ADD,
    REMOVE,
    UPDATE,
    SYNC,
    RESTORE
}

@Serializable
enum class CommitApprovalStatus {
    AWAITING_TV_CONFIRMATION,
    APPLYING,
    APPLIED,
    REJECTED_ON_TV,
    FAILED
}

@Serializable
data class PortalRepoDto(
    val url: String,
    val name: String,
    val scraperCount: Int
)

@Serializable
data class PortalAddonDto(
    val manifestUrl: String,
    val title: String,
    val version: String,
    val description: String,
    val enabled: Boolean,
    val configurable: Boolean,
    val configureUrl: String? = null
)

@Serializable
data class PortalScraperDto(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val enabled: Boolean,
    val isBuiltIn: Boolean,
    val supportedTypes: List<String> = emptyList()
)

@Serializable
data class PortalDebridDto(
    val enabled: Boolean,
    val activeProvider: String,
    val realDebridConfigured: Boolean,
    val realDebridHint: String,
    val allDebridConfigured: Boolean,
    val allDebridHint: String,
    val torBoxConfigured: Boolean,
    val torBoxHint: String
)

@Serializable
data class PortalSimklDto(
    val connected: Boolean,
    val scrobbleEnabled: Boolean,
    val syncWatchlist: Boolean,
    val syncHistory: Boolean
)

@Serializable
data class PortalTraktDto(
    val connected: Boolean,
    val username: String = "",
    val scrobbleEnabled: Boolean,
    val syncWatchlist: Boolean,
    val syncPlayback: Boolean,
    val syncHistory: Boolean
)

@Serializable
data class PortalGoogleDto(
    val connected: Boolean,
    val email: String? = null,
    val displayName: String? = null,
    val oauthConfigured: Boolean = false,
    val syncPlayback: Boolean = true,
    val syncWatchlist: Boolean = true,
    val syncPlaylists: Boolean = true,
    val syncSettings: Boolean = true,
    val syncAddons: Boolean = true
)

@Serializable
data class PortalProfileSummaryDto(
    val id: String,
    val name: String,
    val avatarId: String,
    val isActive: Boolean
)

@Serializable
data class PortalAvatarPresetDto(
    val id: String,
    val label: String
)

@Serializable
data class PortalAvatarDto(
    val activeProfileId: String,
    val targetProfileId: String,
    val profiles: List<PortalProfileSummaryDto> = emptyList(),
    val presets: List<PortalAvatarPresetDto> = emptyList(),
    val recentCustomAvatars: List<String> = emptyList()
)

@Serializable
data class PortalBackupStatsDto(
    val repositoriesCount: Int,
    val addonsCount: Int,
    val scrapersCount: Int,
    val profilesCount: Int
)

@Serializable
data class CommitChangeSummaryItem(
    val operation: ChangeOperation,
    val category: String,
    val title: String,
    val detail: String = ""
)

@Serializable
data class ValidationItemResult(
    val itemType: String,
    val identifier: String,
    val label: String,
    val valid: Boolean,
    val errorMessage: String? = null,
    val resolvedTitle: String? = null
)

@Serializable
data class PendingCommitDto(
    val commitId: String,
    val status: CommitApprovalStatus,
    val summary: List<CommitChangeSummaryItem>,
    val warnings: List<String> = emptyList(),
    val resultMessage: String? = null
)

@Serializable
data class PortalSnapshotResponse(
    val tvDeviceName: String,
    val appVersion: String,
    val initialSection: String,
    val repositories: List<PortalRepoDto>,
    val addons: List<PortalAddonDto>,
    val scrapers: List<PortalScraperDto>,
    val debrid: PortalDebridDto,
    val simkl: PortalSimklDto,
    val trakt: PortalTraktDto = PortalTraktDto(
        connected = false,
        username = "",
        scrobbleEnabled = false,
        syncWatchlist = true,
        syncPlayback = true,
        syncHistory = true
    ),
    val google: PortalGoogleDto = PortalGoogleDto(connected = false),
    val avatar: PortalAvatarDto? = null,
    val backupStats: PortalBackupStatsDto,
    val pendingCommit: PendingCommitDto? = null
)

@Serializable
data class DebridCommitPatch(
    val enabled: Boolean? = null,
    val activeProvider: String? = null,
    val realDebridKey: String? = null,
    val allDebridKey: String? = null,
    val torBoxKey: String? = null
)

@Serializable
data class SimklCommitPatch(
    val codeOrToken: String? = null,
    val disconnect: Boolean = false,
    val scrobbleEnabled: Boolean? = null,
    val syncWatchlist: Boolean? = null,
    val syncHistory: Boolean? = null
)

@Serializable
data class TraktCommitPatch(
    val codeOrToken: String? = null,
    val disconnect: Boolean = false,
    val scrobbleEnabled: Boolean? = null,
    val syncWatchlist: Boolean? = null,
    val syncPlayback: Boolean? = null,
    val syncHistory: Boolean? = null
)

@Serializable
data class GoogleCommitPatch(
    val tokenOrRedirectUrl: String? = null,
    val signOut: Boolean = false,
    val syncPlayback: Boolean? = null,
    val syncWatchlist: Boolean? = null,
    val syncPlaylists: Boolean? = null,
    val syncSettings: Boolean? = null,
    val syncAddons: Boolean? = null
)

@Serializable
data class AvatarCommitPatch(
    val profileId: String? = null,
    val presetOrRecentAvatarId: String? = null,
    val customImageBase64: String? = null
)

@Serializable
data class PortalCommitRequest(
    val repositoriesToAdd: List<String> = emptyList(),
    val repositoriesToRemove: List<String> = emptyList(),
    val syncOfficialRepos: Boolean = false,
    val addonsToAdd: List<String> = emptyList(),
    val addonsToRemove: List<String> = emptyList(),
    val addonToggleChanges: Map<String, Boolean> = emptyMap(),
    val scraperToggleChanges: Map<String, Boolean> = emptyMap(),
    val scrapersToUninstall: List<String> = emptyList(),
    val debridChanges: DebridCommitPatch? = null,
    val simklChanges: SimklCommitPatch? = null,
    val traktChanges: TraktCommitPatch? = null,
    val googleChanges: GoogleCommitPatch? = null,
    val avatarChanges: AvatarCommitPatch? = null,
    val backupRestoreJson: String? = null
)

@Serializable
data class PortalCommitResponse(
    val accepted: Boolean,
    val message: String,
    val commit: PendingCommitDto? = null,
    val validationResults: List<ValidationItemResult> = emptyList()
)

@Serializable
data class CommitStatusResponse(
    val active: Boolean,
    val commit: PendingCommitDto? = null
)

@Serializable
data class BackupInspectRequest(
    val rawJson: String
)

@Serializable
data class BackupInspectResponse(
    val valid: Boolean,
    val errorMessage: String? = null,
    val preferencesCount: Int = 0,
    val profilesCount: Int = 0,
    val repositoriesCount: Int = 0,
    val addonsCount: Int = 0,
    val playlistsCount: Int = 0,
    val savedContentCount: Int = 0,
    val historyCount: Int = 0,
    val deviceModel: String? = null,
    val appVersion: String? = null
)

@Serializable
data class SimklAuthUrlResponse(
    val authUrl: String
)

@Serializable
data class TraktAuthUrlResponse(
    val authUrl: String
)

@Serializable
data class GoogleAuthUrlResponse(
    val authUrl: String,
    val configured: Boolean = true
)

@Serializable
data class SearchPushRequest(
    val query: String,
    val submit: Boolean = false
)

@Serializable
data class SearchPushResponse(
    val accepted: Boolean,
    val query: String
)

data class ValidatedAvatarUpdate(
    val targetProfileId: String?,
    val presetOrRecentAvatarId: String? = null,
    val decodedCustomPngBytes: ByteArray? = null
)

data class ValidatedCommitPayload(
    val repositoriesToAdd: List<Pair<String, String>>,
    val repositoriesToRemove: List<String>,
    val syncOfficialRepos: Boolean,
    val addonsToAdd: List<Pair<String, String>>,
    val addonsToRemove: List<String>,
    val addonToggleChanges: Map<String, Boolean>,
    val scraperToggleChanges: Map<String, Boolean>,
    val scrapersToUninstall: List<String>,
    val debridChanges: DebridCommitPatch?,
    val resolvedSimklToken: String?,
    val simklDisconnect: Boolean,
    val simklScrobble: Boolean?,
    val simklSyncWatchlist: Boolean?,
    val simklSyncHistory: Boolean?,
    val resolvedTraktAccessToken: String? = null,
    val resolvedTraktRefreshToken: String? = null,
    val resolvedTraktUsername: String? = null,
    val traktDisconnect: Boolean = false,
    val traktScrobble: Boolean? = null,
    val traktSyncWatchlist: Boolean? = null,
    val traktSyncPlayback: Boolean? = null,
    val traktSyncHistory: Boolean? = null,
    val resolvedSupabaseSession: SupabaseSession? = null,
    val googleSignOut: Boolean = false,
    val googleSyncPlayback: Boolean? = null,
    val googleSyncWatchlist: Boolean? = null,
    val googleSyncPlaylists: Boolean? = null,
    val googleSyncSettings: Boolean? = null,
    val googleSyncAddons: Boolean? = null,
    val avatarUpdate: ValidatedAvatarUpdate? = null,
    val backupInspection: BackupInspectionResult?
)

data class PendingTvCommit(
    val commitId: String,
    val createdAtMs: Long,
    val summary: List<CommitChangeSummaryItem>,
    val warnings: List<String>,
    val status: CommitApprovalStatus,
    val payload: ValidatedCommitPayload,
    val resultMessage: String? = null
) {
    fun toDto(): PendingCommitDto = PendingCommitDto(
        commitId = commitId,
        status = status,
        summary = summary,
        warnings = warnings,
        resultMessage = resultMessage
    )
}
