package com.euthopiar.ui.settings.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.euthopiar.core.js.computeCanonicalRepoId
import com.euthopiar.core.model.PluginManifest
import com.euthopiar.core.model.PluginRepositoryIndex
import com.euthopiar.tv.companion.TvDialogPillButton
import com.euthopiar.ui.components.LocalSnackbarController
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.settings.PluginManagerViewModel
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import kotlinx.coroutines.launch

private val TV_REPO_CATEGORIES = listOf("All", "Movies", "Series", "Anime", "Dramas")

@Composable
fun TvRepoPluginsInlineView(
    repoUrl: String,
    viewModel: PluginManagerViewModel,
    onBack: () -> Unit
) {
    val snackbar = LocalSnackbarController.current
    val scope = rememberCoroutineScope()
    val installedPlugins by viewModel.installedPlugins.collectAsState()
    val providerRepos by viewModel.providerRepos.collectAsState()
    val installingIds by viewModel.installingPluginIds.collectAsState()
    val testingIds by viewModel.testingPluginIds.collectAsState()
    val healthMap by viewModel.pluginHealthMap.collectAsState()

    var repoIndex by remember(repoUrl) { mutableStateOf<PluginRepositoryIndex?>(null) }
    var isLoading by remember(repoUrl) { mutableStateOf(true) }
    var selectedCategory by remember { mutableStateOf("All") }
    var isInstallingAll by remember { mutableStateOf(false) }
    var detailPlugin by remember { mutableStateOf<PluginManifest?>(null) }

    LaunchedEffect(repoUrl) {
        isLoading = true
        val cached = providerRepos.find { it.url == repoUrl }
        repoIndex = if (cached != null) {
            PluginRepositoryIndex(cached.name, cached.description, 1, cached.plugins)
        } else {
            viewModel.fetchRepoDetails(repoUrl)
        }
        isLoading = false
    }

    val canonicalId = remember(repoUrl) { computeCanonicalRepoId(repoUrl) }
    val filtered = remember(repoIndex, selectedCategory) {
        filterRepoPluginsByCategory(repoIndex?.plugins.orEmpty(), selectedCategory)
    }
    val findInstalled: (PluginManifest) -> PluginManifest? = { p -> findInstalledRepoPlugin(installedPlugins, canonicalId, p) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TvSettingsInlineBackHeader(
            parentLabel = "Plugins & Addons",
            title = repoIndex?.name ?: repoUrl.substringAfterLast("/").substringBefore(".json"),
            subtitle = repoUrl.removePrefix("https://").removePrefix("http://"),
            onBack = onBack,
            trailing = {
                TvDialogPillButton(
                    text = if (isInstallingAll) "Installing..." else "Install All",
                    isPrimary = true,
                    enabled = !isInstallingAll,
                    onClick = {
                        isInstallingAll = true
                        scope.launch {
                            viewModel.installAllInRepo(repoUrl) { count ->
                                isInstallingAll = false
                                snackbar.show("Installed $count scrapers")
                            }
                        }
                    }
                )
            }
        )

        TvRepoCategoryTrack(selectedCategory = selectedCategory, onSelectCategory = { selectedCategory = it })

        TvRepoPluginsListBody(
            isLoading = isLoading,
            filteredPlugins = filtered,
            canonicalId = canonicalId,
            installingIds = installingIds,
            findInstalled = findInstalled,
            onOpenDetails = { detailPlugin = it },
            onToggleInstall = { plugin, installed ->
                if (installed != null) {
                    viewModel.uninstallPlugin(installed) { snackbar.show("Uninstalled ${plugin.name}") }
                } else {
                    viewModel.installPlugin(plugin) { ok -> snackbar.show(if (ok) "Installed ${plugin.name}" else "Failed to install ${plugin.name}") }
                }
            }
        )
    }

    detailPlugin?.let { plugin ->
        val installed = findInstalled(plugin)
        val ns = "$canonicalId:${plugin.id.substringAfter(":")}"
        TvProviderDetailDialog(
            plugin = plugin,
            isInstalled = installed != null,
            isInstalling = installingIds.contains(plugin.id) || installingIds.contains(ns),
            isTesting = testingIds.contains(plugin.id) || testingIds.contains(ns),
            health = healthMap[plugin.id] ?: healthMap[ns],
            onTest = { viewModel.testPlugin(plugin) },
            onInstall = { viewModel.installPlugin(plugin) { ok -> snackbar.show(if (ok) "Installed ${plugin.name}" else "Install failed") } },
            onUninstall = { viewModel.uninstallPlugin(installed ?: plugin) { snackbar.show("Uninstalled ${plugin.name}") } },
            onDismiss = { detailPlugin = null }
        )
    }
}

@Composable
fun TvRepoPluginsOverlay(
    repoUrl: String,
    viewModel: PluginManagerViewModel,
    onDismiss: () -> Unit
) {
    // Deep-link fallback wrapper delegating directly to the unified inline view
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvRepoOverlayMood")
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)) {
        ApplyDialogWindowBlur()
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.80f))
                    .padding(horizontal = 48.dp, vertical = 28.dp)
                    .focusGroup(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .heroMoodGlassSurface(shape = RoundedCornerShape(24.dp), moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.94f)
                        .padding(28.dp)
                ) {
                    TvRepoPluginsInlineView(repoUrl = repoUrl, viewModel = viewModel, onBack = onDismiss)
                }
            }
        }
    }
}

@Composable
private fun TvRepoCategoryTrack(selectedCategory: String, onSelectCategory: (String) -> Unit) {
    val trackShape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(trackShape)
            .background(Color.White.copy(alpha = 0.055f), trackShape)
            .border(0.5.dp, Color.White.copy(alpha = 0.09f), trackShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TV_REPO_CATEGORIES.forEach { cat ->
            TvSegmentedChipButton(
                label = cat,
                isSelected = selectedCategory == cat,
                onClick = { onSelectCategory(cat) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TvRepoPluginsListBody(
    isLoading: Boolean,
    filteredPlugins: List<PluginManifest>,
    canonicalId: String,
    installingIds: Set<String>,
    findInstalled: (PluginManifest) -> PluginManifest?,
    onOpenDetails: (PluginManifest) -> Unit,
    onToggleInstall: (PluginManifest, PluginManifest?) -> Unit
) {
    if (isLoading) {
        Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
        }
        return
    }
    val distinctPlugins = filteredPlugins.distinctBy { it.id }
    if (distinctPlugins.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
            Text(text = "No scrapers in this category", style = TextStyle(fontFamily = AppFontFamily, fontSize = 14.sp, color = Color.White.copy(alpha = 0.54f)))
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        distinctPlugins.forEachIndexed { idx, plugin ->
            val installed = findInstalled(plugin)
            val isInst = installed != null
            val isInstalling = installingIds.contains(plugin.id) || installingIds.contains("$canonicalId:${plugin.id.substringAfter(":")}")
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvSettingsActionRow(
                        title = plugin.name,
                        subtitle = "v${plugin.versionName.ifBlank { plugin.version.toString() }} · ${plugin.description.ifBlank { "Scraper provider" }}",
                        valueText = if (isInst) "Installed" else "Details",
                        showDivider = false,
                        onClick = { onOpenDetails(plugin) },
                        modifier = Modifier.weight(1f)
                    )
                    TvCompactIconButton(
                        icon = if (isInst) Icons.Outlined.DeleteOutline else Icons.Outlined.Download,
                        contentDescription = if (isInst) "Uninstall ${plugin.name}" else "Install ${plugin.name}",
                        isLoading = isInstalling,
                        onClick = { onToggleInstall(plugin, installed) }
                    )
                }
                if (idx < distinctPlugins.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun TvProviderDetailDialog(
    plugin: PluginManifest,
    isInstalled: Boolean,
    isInstalling: Boolean,
    isTesting: Boolean,
    health: PluginManagerViewModel.PluginHealth?,
    onTest: () -> Unit,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvProviderDetailMood")
    val primaryFocus = remember { FocusRequester() }
    LaunchedEffect(plugin.id) { withFrameNanos { }; runCatching { primaryFocus.requestFocus() } }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ApplyDialogWindowBlur()
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && (ev.key == Key.Back || ev.key == Key.Escape)) {
                            onDismiss(); true
                        } else false
                    }
                    .focusGroup(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 460.dp, max = 560.dp)
                        .heroMoodGlassSurface(shape = RoundedCornerShape(24.dp), moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.95f, useWindowBlurTranslucentFill = true)
                        .padding(26.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(text = plugin.name, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 21.sp, color = Color.White))
                    Text(
                        text = "v${plugin.versionName.ifBlank { plugin.version.toString() }} · ${plugin.supportedTypes.joinToString(" · ").ifBlank { "All Media" }}",
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.5.sp, color = Color.White.copy(alpha = 0.56f))
                    )
                    if (plugin.description.isNotBlank()) {
                        Text(text = plugin.description, style = TextStyle(fontFamily = AppFontFamily, fontSize = 14.5.sp, lineHeight = 20.sp, color = Color.White.copy(alpha = 0.80f)), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    health?.let { h ->
                        Text(
                            text = if (h.isWorking) "Health check: ${h.message}" else "Health check failed: ${h.message}",
                            style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.5.sp, color = if (h.isWorking) Color(0xFF4CC38A) else Color(0xFFFCA5A5))
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvDialogPillButton(text = if (isTesting) "Testing..." else "Test", isPrimary = false, enabled = !isTesting, onClick = onTest, modifier = Modifier.weight(1f))
                        if (isInstalled) {
                            TvDialogPillButton(text = "Uninstall", isPrimary = false, onClick = onUninstall, modifier = Modifier.weight(1f))
                        } else {
                            TvDialogPillButton(text = if (isInstalling) "Installing..." else "Install", isPrimary = true, enabled = !isInstalling, onClick = onInstall, modifier = Modifier.weight(1f).focusRequester(primaryFocus))
                        }
                        TvDialogPillButton(
                            text = "Close",
                            isPrimary = isInstalled,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).then(if (isInstalled) Modifier.focusRequester(primaryFocus) else Modifier)
                        )
                    }
                }
            }
        }
    }
}

private fun filterRepoPluginsByCategory(plugins: List<PluginManifest>, category: String): List<PluginManifest> =
    when (category) {
        "Movies" -> plugins.filter { p -> p.supportedTypes.any { it.contains("movie", true) } }
        "Series" -> plugins.filter { p -> p.supportedTypes.any { it.contains("series", true) || it.contains("tv", true) } }
        "Anime" -> plugins.filter { p -> p.supportedTypes.any { it.contains("anime", true) } }
        "Dramas" -> plugins.filter { p -> p.supportedTypes.any { it.contains("drama", true) || it.contains("asian", true) } }
        else -> plugins
    }

private fun findInstalledRepoPlugin(
    installedPlugins: List<PluginManifest>,
    canonicalId: String,
    plugin: PluginManifest
): PluginManifest? {
    val cleanId = plugin.id.substringAfter(":")
    val ns = "$canonicalId:$cleanId"
    return installedPlugins.find {
        it.id == ns || it.id == plugin.id || (it.id.startsWith("$canonicalId:") && it.id.substringAfter(":") == cleanId)
    }
}
