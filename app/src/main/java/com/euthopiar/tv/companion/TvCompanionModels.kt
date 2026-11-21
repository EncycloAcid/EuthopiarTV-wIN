package com.euthopiar.tv.companion

import com.euthopiar.data.backup.BackupInspectionResult
import kotlinx.serialization.Serializable

enum class PortalSection(val queryParam: String, val displayTitle: String) {
    PLUGINS("plugins", "Plugins & Repositories"),
    ADDONS("addons", "Stremio Addons"),
    DEBRID("debrid", "Debrid Services"),
    SIMKL("simkl", "Simkl Tracking"),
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
data class SearchPushRequest(
    val query: String,
    val submit: Boolean = false
)

@Serializable
data class SearchPushResponse(
    val accepted: Boolean,
    val query: String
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
