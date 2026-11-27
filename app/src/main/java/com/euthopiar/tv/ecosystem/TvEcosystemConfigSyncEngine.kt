package com.euthopiar.tv.ecosystem

import android.content.Context
import android.util.Log
import com.euthopiar.app.plugin.PluginRepositoryService
import com.euthopiar.core.addons.AddonRepository
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.sync.supabase.SupabaseSyncManager
import com.euthopiar.tv.companion.LanNetworkResolver
import com.euthopiar.tv.companion.TvCompanionCommitEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

object TvEcosystemConfigSyncEngine {

    suspend fun applyConfigPush(
        context: Context,
        payload: TvConfigPushPayload
    ): TvConfigPushResponse = withContext(Dispatchers.IO) {
        val prefs = PreferencesRepository.getInstance(context)
        val pluginService = PluginRepositoryService.getInstance(context)
        val addonRepo = AddonRepository.getInstance(context)
        addonRepo.initialize()

        val serverIp = (LanNetworkResolver.resolveLocalLanAddress() as? com.euthopiar.tv.companion.LanAddressResult.Ready)?.ipAddress

        val existingRepos = prefs.repositoryUrls.first().map { it.trim() }.toMutableSet()
        var reposAdded = 0
        for (rawUrl in payload.repoUrls) {
            val cleanRes = TvCompanionCommitEngine.normalizeAndValidateRemoteUrl(
                rawUrl = rawUrl,
                allowStremioScheme = false,
                serverIp = serverIp
            )
            val cleanUrl = cleanRes.getOrNull() ?: continue
            if (existingRepos.any { it.equals(cleanUrl, ignoreCase = true) }) continue
            val installedCount = runCatching { pluginService.installAllFromRepo(cleanUrl) }.getOrDefault(-1)
            if (installedCount >= 0) {
                prefs.addRepositoryUrl(cleanUrl)
                existingRepos.add(cleanUrl)
                reposAdded++
                Log.i("TvEcosystemSync", "Added repo via Phone Push ($installedCount plugins): $cleanUrl")
            } else {
                Log.w("TvEcosystemSync", "Skipped persisting broken repo via Phone Push: $cleanUrl")
            }
        }

        val existingAddons = addonRepo.uiState.value.addons.map { it.manifestUrl }.toMutableSet()
        var addonsAdded = 0
        for (rawUrl in payload.stremioAddonUrls) {
            val cleanRes = TvCompanionCommitEngine.normalizeAndValidateRemoteUrl(
                rawUrl = rawUrl,
                allowStremioScheme = true,
                serverIp = serverIp
            )
            val cleanUrl = cleanRes.getOrNull() ?: continue
            if (existingAddons.any { it.equals(cleanUrl, ignoreCase = true) }) continue
            if (addonRepo.installAddon(cleanUrl).isSuccess) {
                existingAddons.add(cleanUrl)
                addonsAdded++
            }
        }

        var debridUpdated = false
        payload.debridEnabled?.let { enabled ->
            prefs.setDebridEnabled(enabled)
            debridUpdated = true
        }
        normalizeDebridProviderId(payload.activeDebridProvider)?.let { normalized ->
            prefs.setActiveDebridProvider(normalized)
            debridUpdated = true
        }
        payload.realDebridApiKey?.trim()?.takeIf { it.isNotEmpty() }?.let { key ->
            prefs.setRealDebridApiKey(key)
            debridUpdated = true
        }
        payload.allDebridApiKey?.trim()?.takeIf { it.isNotEmpty() }?.let { key ->
            prefs.setAllDebridApiKey(key)
            debridUpdated = true
        }
        payload.torBoxApiKey?.trim()?.takeIf { it.isNotEmpty() }?.let { key ->
            prefs.setTorBoxApiKey(key)
            debridUpdated = true
        }

        if (reposAdded > 0) {
            runCatching { pluginService.initializePlugins() }
        }
        if (reposAdded > 0 || addonsAdded > 0 || debridUpdated) {
            runCatching { SupabaseSyncManager.getInstance(context).scheduleSync(500L) }
        }

        TvConfigPushResponse(
            ok = true,
            reposAdded = reposAdded,
            addonsAdded = addonsAdded,
            debridUpdated = debridUpdated
        )
    }
}
