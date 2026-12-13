package com.aether.launcher.viewmodel

import android.app.Activity
import android.app.ActivityOptions
import android.app.Application
import android.content.Intent
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aether.launcher.data.LauncherStateStorage
import com.aether.launcher.engine.ActiveTransitionState
import com.aether.launcher.engine.TransitionCoordinator
import com.aether.launcher.model.AnimationConfig
import com.aether.launcher.model.DockConfig
import com.aether.launcher.model.FolderDisplayMode
import com.aether.launcher.model.FolderItem
import com.aether.launcher.model.FolderPreviewStyle
import com.aether.launcher.model.GestureAction
import com.aether.launcher.model.GestureType
import com.aether.launcher.model.GridConfig
import com.aether.launcher.model.HomeAppPlacement
import com.aether.launcher.model.IconConfig
import com.aether.launcher.model.LauncherState
import com.aether.launcher.model.LauncherStylePreset
import com.aether.launcher.model.PerformanceConfig
import com.aether.launcher.model.PlacedWidgetInfo
import com.aether.launcher.model.StylePresets
import com.aether.launcher.model.TransitionEffectStyle
import com.aether.launcher.model.WallpaperAndBlurConfig
import com.aether.launcher.system.AppRepository
import com.aether.launcher.system.InstalledAppInfo
import com.aether.launcher.system.SystemActionDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class LauncherViewModel(app: Application) : AndroidViewModel(app) {

    val repository = AppRepository(app)
    val storage = LauncherStateStorage(app)
    val actionDispatcher = SystemActionDispatcher(app)

    private val _state = MutableStateFlow(storage.loadState())
    val state: StateFlow<LauncherState> = _state.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _pageScrollOffset = MutableStateFlow(0f)
    val pageScrollOffset: StateFlow<Float> = _pageScrollOffset.asStateFlow()

    private val _activeTransition = MutableStateFlow<ActiveTransitionState?>(null)
    val activeTransition: StateFlow<ActiveTransitionState?> = _activeTransition.asStateFlow()

    private val _openFolderId = MutableStateFlow<String?>(null)
    val openFolderId: StateFlow<String?> = _openFolderId.asStateFlow()

    private val _editMode = MutableStateFlow(false)
    val editMode: StateFlow<Boolean> = _editMode.asStateFlow()

    private val _settingsOpen = MutableStateFlow(false)
    val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val transitionCoordinator = TransitionCoordinator(
        scope = viewModelScope,
        onStateChanged = { _activeTransition.value = it },
        onLaunchReady = { intent, options -> launchIntent(intent, options) }
    )

    init {
        refreshInstalledApps()
        applyPerformanceConfig(_state.value.performanceConfig)
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = repository.queryInstalledApps()
            _installedApps.value = apps
            autoPopulateInitialLayoutIfNeeded(apps)
        }
    }

    private fun autoPopulateInitialLayoutIfNeeded(apps: List<InstalledAppInfo>) {
        val current = _state.value
        if (current.placements.isNotEmpty() || apps.isEmpty()) return

        val cols = current.gridConfig.columns.coerceAtLeast(3)
        val rows = current.gridConfig.rows.coerceAtLeast(3)
        val dockCols = current.dockConfig.columnsPerPage.coerceAtLeast(3)

        val dockApps = apps.take(dockCols)
        val dockPlacements = dockApps.mapIndexed { idx, appInfo ->
            HomeAppPlacement(
                id = "dock_${appInfo.packageName}_$idx",
                packageName = appInfo.packageName,
                className = appInfo.className,
                pageIndex = 0,
                cellX = idx,
                cellY = 0,
                isDockItem = true,
                dockPage = 0
            )
        }

        val remaining = apps.drop(dockCols)
        val pageCapacity = cols * rows
        val gridPlacements = mutableListOf<HomeAppPlacement>()
        remaining.forEachIndexed { index, appInfo ->
            val pageIdx = (index / pageCapacity).coerceAtMost((current.pageCount - 1).coerceAtLeast(0))
            val localSlot = index % pageCapacity
            val r = localSlot / cols
            val c = localSlot % cols
            gridPlacements.add(
                HomeAppPlacement(
                    id = "home_${appInfo.packageName}_$index",
                    packageName = appInfo.packageName,
                    className = appInfo.className,
                    pageIndex = pageIdx,
                    cellX = c,
                    cellY = r,
                    isDockItem = false
                )
            )
        }

        updateAndPersist {
            it.copy(placements = dockPlacements + gridPlacements)
        }
    }

    fun setCurrentPage(page: Int) {
        val count = _state.value.pageCount.coerceAtLeast(1)
        val normalized = if (_state.value.infiniteScrolling) {
            ((page % count) + count) % count
        } else {
            page.coerceIn(0, count - 1)
        }
        _currentPage.value = normalized
    }

    fun updatePageScrollOffset(offset: Float) {
        if (_state.value.performanceConfig.reduceRedraws && kotlin.math.abs(offset - _pageScrollOffset.value) < 0.004f) {
            return
        }
        _pageScrollOffset.value = offset
    }

    fun setEditMode(enabled: Boolean) {
        _editMode.value = enabled
    }

    fun setSettingsOpen(open: Boolean) {
        _settingsOpen.value = open
    }

    fun openFolder(folderId: String?, sourceBounds: Rect = Rect.Zero) {
        if (folderId == null) {
            val currentFolder = _state.value.folders.find { it.id == _openFolderId.value }
            _openFolderId.value = null
            if (currentFolder != null) {
                val animCfg = _state.value.animationConfig
                transitionCoordinator.startClosingTransition(
                    label = currentFolder.title,
                    packageName = null,
                    sourceBounds = sourceBounds,
                    config = animCfg,
                    styleOverride = if (animCfg.folderIndependentAnimation) animCfg.folderClosingStyle else animCfg.closingStyle,
                    performanceMode = _state.value.performanceConfig.animationPerformanceMode
                )
            }
            return
        }
        val folder = _state.value.folders.find { it.id == folderId } ?: return
        _openFolderId.value = folderId
        val animCfg = _state.value.animationConfig
        transitionCoordinator.startOpeningTransition(
            context = getApplication(),
            intent = Intent(),
            label = folder.title,
            packageName = null,
            sourceBounds = sourceBounds,
            config = animCfg,
            styleOverride = if (animCfg.folderIndependentAnimation) animCfg.folderOpeningStyle else animCfg.openingStyle,
            performanceMode = _state.value.performanceConfig.animationPerformanceMode,
            launchAfterAnimation = false
        )
    }

    fun launchAppWithAnimation(
        packageName: String,
        className: String?,
        label: String,
        sourceBounds: Rect,
        isWidget: Boolean = false
    ) {
        val intent = repository.buildLaunchIntent(packageName, className) ?: return
        val cfg = _state.value.animationConfig
        val perf = _state.value.performanceConfig
        val style = if (isWidget && cfg.widgetIndependentAnimation) {
            cfg.widgetOpeningStyle
        } else {
            cfg.openingStyle
        }
        transitionCoordinator.startOpeningTransition(
            context = getApplication(),
            intent = intent,
            label = label,
            packageName = packageName,
            sourceBounds = sourceBounds,
            config = cfg,
            styleOverride = style,
            performanceMode = perf.animationPerformanceMode,
            launchAfterAnimation = true
        )
    }

    fun previewAnimation(config: AnimationConfig, style: TransitionEffectStyle, isOpening: Boolean = true) {
        val sampleBounds = Rect(left = 120f, top = 420f, right = 260f, bottom = 560f)
        if (isOpening) {
            transitionCoordinator.startOpeningTransition(
                context = getApplication(),
                intent = Intent(),
                label = "Preview: ${config.presetName}",
                packageName = null,
                sourceBounds = sampleBounds,
                config = config,
                styleOverride = style,
                performanceMode = false,
                launchAfterAnimation = false
            )
        } else {
            transitionCoordinator.startClosingTransition(
                label = "Preview Close",
                packageName = null,
                sourceBounds = sampleBounds,
                config = config,
                styleOverride = style,
                performanceMode = false
            )
        }
    }

    fun onHostActivityResumed(activity: Activity) {
        val cfg = _state.value.animationConfig
        if (_activeTransition.value == null && cfg.durationMs > 0) {
            transitionCoordinator.applyActivityCloseTransition(activity, cfg)
        }
    }

    private fun launchIntent(intent: Intent, options: ActivityOptions?) {
        actionDispatcher.launchIntentSafely(intent, options)
    }

    fun moveAppPlacement(
        placementId: String,
        targetPage: Int,
        targetCellX: Int,
        targetCellY: Int,
        freeXRatio: Float? = null,
        freeYRatio: Float? = null,
        toDock: Boolean = false,
        dockPage: Int = 0
    ) {
        updateAndPersist { current ->
            val updated = current.placements.map { p ->
                if (p.id == placementId) {
                    p.copy(
                        pageIndex = targetPage.coerceIn(0, (current.pageCount - 1).coerceAtLeast(0)),
                        cellX = targetCellX.coerceAtLeast(0),
                        cellY = targetCellY.coerceAtLeast(0),
                        freeXRatio = freeXRatio,
                        freeYRatio = freeYRatio,
                        isDockItem = toDock,
                        dockPage = dockPage
                    )
                } else {
                    p
                }
            }
            current.copy(placements = updated)
        }
    }

    fun createFolderFromApps(
        title: String,
        appPackages: List<String>,
        pageIndex: Int = _currentPage.value,
        cellX: Int = 0,
        cellY: Int = 0
    ) {
        val newFolder = FolderItem(
            id = "folder_${UUID.randomUUID().toString().take(8)}",
            title = title.ifBlank { "Folder" },
            pageIndex = pageIndex,
            cellX = cellX,
            cellY = cellY,
            appPackages = appPackages
        )
        updateAndPersist { current ->
            current.copy(folders = current.folders + newFolder)
        }
        _statusMessage.value = "Created folder '${newFolder.title}'"
    }

    fun updateFolder(folderId: String, transform: (FolderItem) -> FolderItem) {
        updateAndPersist { current ->
            current.copy(
                folders = current.folders.map { f -> if (f.id == folderId) transform(f) else f }
            )
        }
    }

    fun deleteFolder(folderId: String) {
        if (_openFolderId.value == folderId) _openFolderId.value = null
        updateAndPersist { current ->
            current.copy(folders = current.folders.filterNot { it.id == folderId })
        }
    }

    fun addSubFolder(parentFolderId: String, title: String = "Subfolder") {
        val sub = FolderItem(
            id = "sub_${UUID.randomUUID().toString().take(8)}",
            title = title,
            pageIndex = _currentPage.value,
            cellX = 0,
            cellY = 0
        )
        updateAndPersist { current ->
            val withSub = current.folders.map { f ->
                if (f.id == parentFolderId) f.copy(subFolderIds = f.subFolderIds + sub.id) else f
            } + sub
            current.copy(folders = withSub)
        }
    }

    fun addWidgetPlacement(info: PlacedWidgetInfo) {
        updateAndPersist { current ->
            current.copy(widgets = current.widgets + info)
        }
    }

    fun removeWidgetPlacement(appWidgetId: Int) {
        updateAndPersist { current ->
            current.copy(widgets = current.widgets.filterNot { it.appWidgetId == appWidgetId })
        }
    }

    fun applyStylePreset(preset: LauncherStylePreset) {
        updateAndPersist { current ->
            StylePresets.applyStyle(current, preset)
        }
        _statusMessage.value = "Applied ${preset.displayName}"
    }

    fun updateGridConfig(grid: GridConfig, pageOverride: Int? = null) {
        updateAndPersist { current ->
            if (pageOverride != null) {
                current.copy(pageGridOverrides = current.pageGridOverrides + (pageOverride to grid))
            } else {
                current.copy(gridConfig = grid)
            }
        }
    }

    fun updateIconConfig(icon: IconConfig) {
        updateAndPersist { it.copy(iconConfig = icon) }
    }

    fun updateDockConfig(dock: DockConfig) {
        updateAndPersist { it.copy(dockConfig = dock) }
    }

    fun updateAnimationConfig(anim: AnimationConfig) {
        updateAndPersist { it.copy(animationConfig = anim) }
    }

    fun saveAnimationPreset(config: AnimationConfig) {
        updateAndPersist { current ->
            val filtered = current.savedAnimationPresets.filterNot { it.presetName == config.presetName }
            current.copy(
                animationConfig = config,
                savedAnimationPresets = filtered + config
            )
        }
        _statusMessage.value = "Saved animation preset '${config.presetName}'"
    }

    fun updateWallpaperAndBlur(cfg: WallpaperAndBlurConfig) {
        updateAndPersist { it.copy(wallpaperBlurConfig = cfg) }
    }

    fun updatePerformanceConfig(cfg: PerformanceConfig) {
        applyPerformanceConfig(cfg)
        updateAndPersist { it.copy(performanceConfig = cfg) }
    }

    private fun applyPerformanceConfig(cfg: PerformanceConfig) {
        repository.configureCacheSize(cfg.iconCacheMaxEntries)
    }

    fun setPageCount(count: Int) {
        val safe = count.coerceIn(1, 12)
        updateAndPersist { it.copy(pageCount = safe) }
        if (_currentPage.value >= safe) _currentPage.value = safe - 1
    }

    fun setInfiniteScrolling(enabled: Boolean) {
        updateAndPersist { it.copy(infiniteScrolling = enabled) }
    }

    fun setGestureAction(gesture: GestureType, action: GestureAction) {
        updateAndPersist { current ->
            current.copy(gestures = current.gestures + (gesture to action))
        }
    }

    fun executeGesture(gesture: GestureType, targetPageIndex: Int? = null) {
        val action = _state.value.gestures[gesture] ?: return
        when (action) {
            GestureAction.None -> Unit
            is GestureAction.OpenApp -> {
                val appInfo = _installedApps.value.find { it.packageName == action.packageName }
                launchAppWithAnimation(
                    packageName = action.packageName,
                    className = appInfo?.className,
                    label = action.label,
                    sourceBounds = Rect(200f, 300f, 320f, 420f)
                )
            }
            is GestureAction.OpenFolder -> openFolder(action.folderId)
            GestureAction.OpenNotificationPanel -> actionDispatcher.openNotificationPanel()
            GestureAction.OpenQuickSettings -> actionDispatcher.openQuickSettings()
            GestureAction.LockScreen -> actionDispatcher.triggerLockScreen()
            is GestureAction.SwitchPage -> setCurrentPage(targetPageIndex ?: action.pageIndex)
            is GestureAction.LaunchShortcut -> actionDispatcher.launchShortcutUri(action.uriString)
            GestureAction.OpenCustomizationCenter -> setSettingsOpen(true)
        }
    }

    fun createBackup(): String {
        val json = storage.createBackupSnapshot(_state.value)
        _statusMessage.value = "Backup snapshot saved"
        return json
    }

    fun restoreBackup(): Boolean {
        val restored = storage.restoreFromBackupFile() ?: return false
        _state.value = restored
        storage.saveState(restored)
        _statusMessage.value = "Restored layout & settings backup"
        return true
    }

    fun importFullStateJson(raw: String): Boolean {
        val parsed = storage.importStateFromJson(raw) ?: return false
        _state.value = parsed
        storage.saveState(parsed)
        _statusMessage.value = "Imported configuration JSON"
        return true
    }

    fun exportAnimationJson(): String = storage.exportAnimationConfigJson(_state.value.animationConfig)

    fun importAnimationJson(raw: String): Boolean {
        val parsed = storage.importAnimationConfigJson(raw) ?: return false
        updateAnimationConfig(parsed)
        _statusMessage.value = "Imported animation profile"
        return true
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun updateAndPersist(reducer: (LauncherState) -> LauncherState) {
        _state.update { prev ->
            val next = reducer(prev)
            storage.saveState(next)
            next
        }
    }
}
