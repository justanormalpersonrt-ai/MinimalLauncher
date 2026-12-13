package com.aether.launcher.ui

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.engine.ActiveTransitionState
import com.aether.launcher.model.FolderItem
import com.aether.launcher.model.GestureType
import com.aether.launcher.model.HomeAppPlacement
import com.aether.launcher.model.LauncherState
import com.aether.launcher.system.InstalledAppInfo
import com.aether.launcher.ui.components.FolderOverlaySheet
import com.aether.launcher.ui.components.TransitionOverlay
import com.aether.launcher.ui.theme.iconShapeToComposeShape
import com.aether.launcher.ui.theme.safeBlur
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherHomeScreen(
    state: LauncherState,
    installedApps: List<InstalledAppInfo>,
    currentPage: Int,
    activeTransition: ActiveTransitionState?,
    openFolderId: String?,
    editMode: Boolean,
    wallpaperBitmap: Bitmap?,
    iconBitmapProvider: (String, String?) -> Bitmap?,
    onPageSelected: (Int) -> Unit,
    onPageOffsetChanged: (Float) -> Unit,
    onLaunchApp: (InstalledAppInfo, Rect) -> Unit,
    onOpenFolder: (String, Rect) -> Unit,
    onDismissFolder: () -> Unit,
    onUpdateFolder: (String, (FolderItem) -> FolderItem) -> Unit,
    onAddSubFolder: (String) -> Unit,
    onMovePlacement: (String, Int, Int, Int, Float?, Float?, Boolean) -> Unit,
    onGestureTriggered: (GestureType) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleEditMode: (Boolean) -> Unit
) {
    val pageCount = state.pageCount.coerceAtLeast(1)
    val safeInitialPage = currentPage.coerceIn(0, pageCount - 1)
    val pagerState = rememberPagerState(initialPage = safeInitialPage) { pageCount }

    LaunchedEffect(currentPage, pageCount) {
        val target = currentPage.coerceIn(0, pageCount - 1)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    LaunchedEffect(pagerState.currentPage, pagerState.currentPageOffsetFraction) {
        onPageSelected(pagerState.currentPage)
        onPageOffsetChanged(pagerState.currentPage + pagerState.currentPageOffsetFraction)
    }

    val appLookup = remember(installedApps) {
        installedApps.associateBy { it.packageName }
    }

    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onGestureTriggered(GestureType.DOUBLE_TAP) },
                    onLongPress = {
                        onToggleEditMode(!editMode)
                        onGestureTriggered(GestureType.LONG_PRESS)
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        dragAccumX = 0f
                        dragAccumY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumX += dragAmount.x
                        dragAccumY += dragAmount.y
                    },
                    onDragEnd = {
                        if (kotlin.math.abs(dragAccumY) > kotlin.math.abs(dragAccumX) && kotlin.math.abs(dragAccumY) > 140f) {
                            if (dragAccumY < 0f) {
                                onGestureTriggered(GestureType.SWIPE_UP)
                            } else {
                                onGestureTriggered(GestureType.SWIPE_DOWN)
                            }
                        }
                    }
                )
            }
    ) {
        val density = LocalDensity.current
        val maxWPx = with(density) { maxWidth.toPx() }.coerceAtLeast(100f)
        val maxHPx = with(density) { maxHeight.toPx() }.coerceAtLeast(100f)

        if (wallpaperBitmap != null && !wallpaperBitmap.isRecycled) {
            val parallaxShiftPx = if (state.wallpaperBlurConfig.parallaxEnabled) {
                -((pagerState.currentPage + pagerState.currentPageOffsetFraction) / pageCount.coerceAtLeast(1)) * (maxWPx * 0.10f)
            } else {
                0f
            }
            Image(
                bitmap = wallpaperBitmap.asImageBitmap(),
                contentDescription = "Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(parallaxShiftPx.roundToInt(), 0) }
                    .safeBlur(state.wallpaperBlurConfig.wallpaperBlurRadiusPx)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = state.gridConfig.screenMarginHorizontalDp.dp,
                    end = state.gridConfig.screenMarginHorizontalDp.dp,
                    top = state.gridConfig.screenMarginTopDp.dp,
                    bottom = state.gridConfig.screenMarginBottomDp.dp
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(pageCount) { idx ->
                        val active = idx == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .size(if (active) 10.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) Color.White else Color.White.copy(alpha = 0.42f)
                                )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editMode) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                            modifier = Modifier.clickable { onToggleEditMode(false) }
                        ) {
                            Text(
                                text = "Done Editing",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    SmallFloatingActionButton(
                        onClick = onOpenSettings,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Customization Center")
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIdx ->
                val gridCfg = state.pageGridOverrides[pageIdx] ?: state.gridConfig
                val pagePlacements = state.placements.filter { !it.isDockItem && it.pageIndex == pageIdx }
                val pageFolders = state.folders.filter { it.pageIndex == pageIdx }

                if (gridCfg.freePositioning) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        pagePlacements.forEach { placement ->
                            val appInfo = appLookup[placement.packageName] ?: return@forEach
                            var dragX by remember(placement.id) { mutableFloatStateOf(0f) }
                            var dragY by remember(placement.id) { mutableFloatStateOf(0f) }
                            var bounds by remember { mutableStateOf(Rect.Zero) }

                            val baseX = (placement.freeXRatio ?: (placement.cellX / gridCfg.columns.coerceAtLeast(1).toFloat())) * maxWPx
                            val baseY = (placement.freeYRatio ?: (placement.cellY / gridCfg.rows.coerceAtLeast(1).toFloat())) * (maxHPx * 0.65f)
                            val maxX = (maxWPx - 120f).coerceAtLeast(0f).toInt()
                            val maxY = (maxHPx * 0.68f).coerceAtLeast(0f).toInt()

                            AppTile(
                                state = state,
                                appInfo = appInfo,
                                bitmap = iconBitmapProvider(appInfo.packageName, appInfo.className),
                                onClick = { onLaunchApp(appInfo, bounds) },
                                onLongClick = { onToggleEditMode(true) },
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (baseX + dragX).roundToInt().coerceIn(0, maxX),
                                            (baseY + dragY).roundToInt().coerceIn(0, maxY)
                                        )
                                    }
                                    .onGloballyPositioned { bounds = it.boundsInWindow() }
                                    .pointerInput(placement.id) {
                                        detectDragGestures(
                                            onDrag = { change, amt ->
                                                change.consume()
                                                dragX += amt.x
                                                dragY += amt.y
                                            },
                                            onDragEnd = {
                                                val newXRatio = ((baseX + dragX) / maxWPx).coerceIn(0f, 0.85f)
                                                val newYRatio = ((baseY + dragY) / (maxHPx * 0.65f)).coerceIn(0f, 0.85f)
                                                onMovePlacement(placement.id, pageIdx, placement.cellX, placement.cellY, newXRatio, newYRatio, false)
                                                dragX = 0f
                                                dragY = 0f
                                            }
                                        )
                                    }
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridCfg.columns.coerceIn(2, 8)),
                        contentPadding = PaddingValues(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(gridCfg.horizontalSpacingDp.dp),
                        verticalArrangement = Arrangement.spacedBy(gridCfg.verticalSpacingDp.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(pageFolders, key = { it.id }) { folder ->
                            var fBounds by remember { mutableStateOf(Rect.Zero) }
                            FolderTile(
                                folder = folder,
                                state = state,
                                iconBitmapProvider = iconBitmapProvider,
                                onClick = { onOpenFolder(folder.id, fBounds) },
                                modifier = Modifier.onGloballyPositioned { fBounds = it.boundsInWindow() }
                            )
                        }

                        items(pagePlacements, key = { it.id }) { placement: HomeAppPlacement ->
                            val appInfo = appLookup[placement.packageName] ?: return@items
                            var bounds by remember { mutableStateOf(Rect.Zero) }
                            var dragDx by remember(placement.id) { mutableFloatStateOf(0f) }
                            var dragDy by remember(placement.id) { mutableFloatStateOf(0f) }

                            AppTile(
                                state = state,
                                appInfo = appInfo,
                                bitmap = iconBitmapProvider(appInfo.packageName, appInfo.className),
                                onClick = { onLaunchApp(appInfo, bounds) },
                                onLongClick = { onToggleEditMode(true) },
                                modifier = Modifier
                                    .offset { IntOffset(dragDx.roundToInt(), dragDy.roundToInt()) }
                                    .onGloballyPositioned { bounds = it.boundsInWindow() }
                                    .pointerInput(placement.id, editMode) {
                                        if (editMode) {
                                            detectDragGestures(
                                                onDrag = { change, amt ->
                                                    change.consume()
                                                    dragDx += amt.x
                                                    dragDy += amt.y
                                                },
                                                onDragEnd = {
                                                    val cellW = (maxWPx / gridCfg.columns.coerceAtLeast(1)).coerceAtLeast(1f)
                                                    val cellH = ((maxHPx * 0.65f) / gridCfg.rows.coerceAtLeast(1)).coerceAtLeast(1f)
                                                    val nextCol = (placement.cellX + (dragDx / cellW).roundToInt())
                                                        .coerceIn(0, (gridCfg.columns - 1).coerceAtLeast(0))
                                                    val nextRow = (placement.cellY + (dragDy / cellH).roundToInt())
                                                        .coerceIn(0, (gridCfg.rows - 1).coerceAtLeast(0))
                                                    onMovePlacement(placement.id, pageIdx, nextCol, nextRow, null, null, false)
                                                    dragDx = 0f
                                                    dragDy = 0f
                                                }
                                            )
                                        }
                                    }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.dockConfig.visible) {
                val dockApps = state.placements.filter { it.isDockItem }.take(state.dockConfig.columnsPerPage.coerceAtLeast(1))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(state.dockConfig.heightDp.dp)
                        .safeBlur(state.dockConfig.blurRadiusPx),
                    shape = RoundedCornerShape(state.dockConfig.cornerRadiusDp.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = state.dockConfig.backgroundAlpha.coerceIn(0.15f, 0.95f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockApps.forEach { dockItem ->
                            val appInfo = appLookup[dockItem.packageName] ?: return@forEach
                            var bounds by remember { mutableStateOf(Rect.Zero) }
                            AppTile(
                                state = state,
                                appInfo = appInfo,
                                bitmap = iconBitmapProvider(appInfo.packageName, appInfo.className),
                                showLabelOverride = state.dockConfig.showLabels,
                                onClick = { onLaunchApp(appInfo, bounds) },
                                onLongClick = { onToggleEditMode(true) },
                                modifier = Modifier.onGloballyPositioned { bounds = it.boundsInWindow() }
                            )
                        }
                    }
                }
            }
        }

        val activeFolder = state.folders.find { it.id == openFolderId }
        if (activeFolder != null) {
            FolderOverlaySheet(
                folder = activeFolder,
                allApps = installedApps,
                iconProvider = iconBitmapProvider,
                onDismiss = onDismissFolder,
                onUpdateFolder = { fn -> onUpdateFolder(activeFolder.id, fn) },
                onAddSubFolder = onAddSubFolder,
                onLaunchApp = { appInfo, rect ->
                    onDismissFolder()
                    onLaunchApp(appInfo, rect)
                }
            )
        }

        TransitionOverlay(
            transition = activeTransition,
            iconBitmapProvider = { pkg -> pkg?.let { iconBitmapProvider(it, null) } }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(
    state: LauncherState,
    appInfo: InstalledAppInfo,
    bitmap: Bitmap?,
    showLabelOverride: Boolean? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = iconShapeToComposeShape(state.iconConfig.iconShape)
    val customLabel = state.iconConfig.customAppLabels[appInfo.packageName] ?: appInfo.label
    val showLabel = showLabelOverride ?: state.iconConfig.showLabels

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(4.dp)
    ) {
        if (bitmap != null && !bitmap.isRecycled) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = customLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(state.iconConfig.iconSizeDp.dp)
                    .clip(shape)
            )
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = customLabel,
                fontSize = state.iconConfig.labelSizeSp.sp,
                maxLines = state.iconConfig.labelMaxLines.coerceAtLeast(1),
                overflow = TextOverflow.Ellipsis,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun FolderTile(
    folder: FolderItem,
    state: LauncherState,
    iconBitmapProvider: (String, String?) -> Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = iconShapeToComposeShape(state.iconConfig.iconShape)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(state.iconConfig.iconSizeDp.dp)
                .clip(shape)
                .background(Color(folder.backgroundColorHex).copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center
        ) {
            val firstPkg = folder.appPackages.firstOrNull()
            val bmp = firstPkg?.let { iconBitmapProvider(it, null) }
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = folder.title,
                    modifier = Modifier
                        .fillMaxSize(0.72f)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = folder.title,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        if (state.iconConfig.showLabels) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = folder.title,
                fontSize = state.iconConfig.labelSizeSp.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = Color.White
            )
        }
    }
}
