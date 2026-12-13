package com.aether.launcher

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.aether.launcher.ui.LauncherHomeScreen
import com.aether.launcher.ui.settings.CustomizationCenterScreen
import com.aether.launcher.ui.theme.AetherLauncherTheme
import com.aether.launcher.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AetherRootApp(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshInstalledApps()
        viewModel.onHostActivityResumed(this)
    }
}

@Composable
private fun AetherRootApp(viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val currentPage by viewModel.currentPage.collectAsState()
    val activeTransition by viewModel.activeTransition.collectAsState()
    val openFolderId by viewModel.openFolderId.collectAsState()
    val editMode by viewModel.editMode.collectAsState()
    val settingsOpen by viewModel.settingsOpen.collectAsState()

    val wallpaperBitmap: Bitmap? = remember(state.wallpaperBlurConfig.customWallpaperUri) {
        viewModel.repository.getSystemWallpaperBitmap()?.takeIf { !it.isRecycled }
    }

    val iconPx = remember(state.iconConfig.iconSizeDp, state.performanceConfig.batteryFriendlyMode) {
        val density = context.resources.displayMetrics.density
        val base = (state.iconConfig.iconSizeDp * density).toInt()
        if (state.performanceConfig.batteryFriendlyMode) base.coerceIn(48, 112) else base.coerceIn(64, 168)
    }

    val iconProvider: (String, String?) -> Bitmap? = remember(iconPx, state.performanceConfig.iconCacheMaxEntries) {
        { pkg, cls -> viewModel.repository.getAppIconBitmap(pkg, cls, iconPx)?.takeIf { !it.isRecycled } }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshInstalledApps()
    }

    AetherLauncherTheme(state = state) {
        if (settingsOpen) {
            CustomizationCenterScreen(
                state = state,
                onClose = { viewModel.setSettingsOpen(false) },
                onSelectStyle = { viewModel.applyStylePreset(it) },
                onUpdateState = { fn ->
                    val next = fn(state)
                    viewModel.updateGridConfig(next.gridConfig)
                    viewModel.updateIconConfig(next.iconConfig)
                    viewModel.updateDockConfig(next.dockConfig)
                    viewModel.updateAnimationConfig(next.animationConfig)
                    viewModel.updateWallpaperAndBlur(next.wallpaperBlurConfig)
                    viewModel.updatePerformanceConfig(next.performanceConfig)
                    viewModel.setPageCount(next.pageCount)
                    viewModel.setInfiniteScrolling(next.infiniteScrolling)
                    next.gestures.forEach { (g, a) -> viewModel.setGestureAction(g, a) }
                },
                onPreviewAnimation = { isOpen ->
                    viewModel.previewAnimation(
                        config = state.animationConfig,
                        style = if (isOpen) state.animationConfig.openingStyle else state.animationConfig.closingStyle,
                        isOpening = isOpen
                    )
                },
                onCreateBackup = { viewModel.createBackup() },
                onRestoreBackup = { viewModel.restoreBackup() },
                onExportAnimJson = { viewModel.exportAnimationJson() },
                onImportAnimJson = { viewModel.importAnimationJson(it) },
                onCreateFolder = { name ->
                    val pkgs = installedApps.take(4).map { it.packageName }
                    viewModel.createFolderFromApps(name, pkgs)
                }
            )
        } else {
            LauncherHomeScreen(
                state = state,
                installedApps = installedApps,
                currentPage = currentPage,
                activeTransition = activeTransition,
                openFolderId = openFolderId,
                editMode = editMode,
                wallpaperBitmap = wallpaperBitmap,
                iconBitmapProvider = iconProvider,
                onPageSelected = { viewModel.setCurrentPage(it) },
                onPageOffsetChanged = { viewModel.updatePageScrollOffset(it) },
                onLaunchApp = { appInfo, rect ->
                    viewModel.launchAppWithAnimation(
                        packageName = appInfo.packageName,
                        className = appInfo.className,
                        label = appInfo.label,
                        sourceBounds = rect
                    )
                },
                onOpenFolder = { folderId, rect -> viewModel.openFolder(folderId, rect) },
                onDismissFolder = { viewModel.openFolder(null) },
                onUpdateFolder = { folderId, fn -> viewModel.updateFolder(folderId, fn) },
                onAddSubFolder = { parentId -> viewModel.addSubFolder(parentId) },
                onMovePlacement = { id, page, cx, cy, fx, fy, toDock ->
                    viewModel.moveAppPlacement(id, page, cx, cy, fx, fy, toDock)
                },
                onGestureTriggered = { g -> viewModel.executeGesture(g) },
                onOpenSettings = { viewModel.setSettingsOpen(true) },
                onToggleEditMode = { viewModel.setEditMode(it) }
            )
        }
    }
}
