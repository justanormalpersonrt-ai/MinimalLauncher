package com.aether.launcher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aether.launcher.model.AnimationCurveType
import com.aether.launcher.model.GestureAction
import com.aether.launcher.model.GestureType
import com.aether.launcher.model.IconShapeType
import com.aether.launcher.model.LauncherState
import com.aether.launcher.model.LauncherStylePreset
import com.aether.launcher.model.TransitionEffectStyle

enum class SettingsCategory(val title: String) {
    HOME_SCREEN("Home Screen"),
    ICONS("Icons"),
    FOLDERS("Folders"),
    ANIMATIONS("Animations"),
    GESTURES("Gestures"),
    DOCK("Dock"),
    GRID_LAYOUT("Grid & Layout"),
    WIDGETS("Widgets"),
    WALLPAPER("Wallpaper"),
    BLUR_TRANSPARENCY("Blur & Transparency"),
    APPEARANCE("Appearance"),
    PERFORMANCE("Performance"),
    BACKUP_RESTORE("Backup & Restore"),
    ADVANCED("Advanced Settings")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomizationCenterScreen(
    state: LauncherState,
    onClose: () -> Unit,
    onSelectStyle: (LauncherStylePreset) -> Unit,
    onUpdateState: ((LauncherState) -> LauncherState) -> Unit,
    onPreviewAnimation: (Boolean) -> Unit,
    onCreateBackup: () -> String,
    onRestoreBackup: () -> Boolean,
    onExportAnimJson: () -> String,
    onImportAnimJson: (String) -> Boolean,
    onCreateFolder: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(SettingsCategory.ANIMATIONS) }
    var jsonTransferText by remember { mutableStateOf("") }
    var newFolderName by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Aether Customization Center") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SettingsCategory.entries) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category.title) }
                    )
                }
            }
            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedCategory) {
                    SettingsCategory.ANIMATIONS -> {
                        item {
                            Text("Animation Engine & Physics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onPreviewAnimation(true) }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Text("Preview Open")
                                }
                                OutlinedButton(onClick = { onPreviewAnimation(false) }) {
                                    Text("Preview Close")
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Saved Presets")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.savedAnimationPresets.forEach { preset ->
                                    FilterChip(
                                        selected = state.animationConfig.presetName == preset.presetName,
                                        onClick = { onUpdateState { it.copy(animationConfig = preset) } },
                                        label = { Text(preset.presetName) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Duration: ${state.animationConfig.durationMs} ms")
                            Slider(
                                value = state.animationConfig.durationMs.toFloat(),
                                onValueChange = { v ->
                                    onUpdateState { it.copy(animationConfig = it.animationConfig.copy(durationMs = v.toInt())) }
                                },
                                valueRange = 100f..900f
                            )

                            Text("Speed Multiplier: ${"%.2f".format(state.animationConfig.speedMultiplier)}x")
                            Slider(
                                value = state.animationConfig.speedMultiplier,
                                onValueChange = { v ->
                                    onUpdateState { it.copy(animationConfig = it.animationConfig.copy(speedMultiplier = v)) }
                                },
                                valueRange = 0.5f..2.0f
                            )

                            Text("Animation Curve / Interpolator")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AnimationCurveType.entries.forEach { curve ->
                                    FilterChip(
                                        selected = state.animationConfig.curveType == curve,
                                        onClick = {
                                            onUpdateState { it.copy(animationConfig = it.animationConfig.copy(curveType = curve)) }
                                        },
                                        label = { Text(curve.displayName) }
                                    )
                                }
                            }

                            if (state.animationConfig.curveType == AnimationCurveType.CUSTOM_BEZIER) {
                                val bz = state.animationConfig.customBezier
                                Text("Custom Bezier X1: ${"%.2f".format(bz.x1)}  Y1: ${"%.2f".format(bz.y1)}")
                                Slider(
                                    value = bz.x1,
                                    onValueChange = { x1 ->
                                        onUpdateState {
                                            it.copy(animationConfig = it.animationConfig.copy(customBezier = bz.copy(x1 = x1)))
                                        }
                                    }
                                )
                                Slider(
                                    value = bz.y1.coerceIn(0f, 1.5f),
                                    onValueChange = { y1 ->
                                        onUpdateState {
                                            it.copy(animationConfig = it.animationConfig.copy(customBezier = bz.copy(y1 = y1)))
                                        }
                                    },
                                    valueRange = 0f..1.5f
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Opening Animation Style")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TransitionEffectStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = state.animationConfig.openingStyle == style,
                                        onClick = {
                                            onUpdateState { it.copy(animationConfig = it.animationConfig.copy(openingStyle = style)) }
                                        },
                                        label = { Text(style.displayName) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Closing Animation Style")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TransitionEffectStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = state.animationConfig.closingStyle == style,
                                        onClick = {
                                            onUpdateState { it.copy(animationConfig = it.animationConfig.copy(closingStyle = style)) }
                                        },
                                        label = { Text(style.displayName) }
                                    )
                                }
                            }

                            SwitchRow(
                                title = "Parallel Wallpaper Depth Effect",
                                checked = state.animationConfig.parallelWallpaperScale,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(animationConfig = it.animationConfig.copy(parallelWallpaperScale = b)) }
                                }
                            )
                            SwitchRow(
                                title = "Parallel Backdrop Scrim / Blur",
                                checked = state.animationConfig.parallelBlurOverlay,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(animationConfig = it.animationConfig.copy(parallelBlurOverlay = b)) }
                                }
                            )
                            SwitchRow(
                                title = "Parallel Rotation Effect",
                                checked = state.animationConfig.parallelRotation,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(animationConfig = it.animationConfig.copy(parallelRotation = b)) }
                                }
                            )
                            SwitchRow(
                                title = "Independent Folder Animation",
                                checked = state.animationConfig.folderIndependentAnimation,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(animationConfig = it.animationConfig.copy(folderIndependentAnimation = b)) }
                                }
                            )
                            SwitchRow(
                                title = "Independent Widget Animation",
                                checked = state.animationConfig.widgetIndependentAnimation,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(animationConfig = it.animationConfig.copy(widgetIndependentAnimation = b)) }
                                }
                            )
                        }
                    }

                    SettingsCategory.APPEARANCE -> {
                        item {
                            Text("Launcher Style Presets (Mixable)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            LauncherStylePreset.entries.forEach { preset ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(preset.displayName, fontWeight = FontWeight.Bold)
                                            Text(preset.tagline, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Button(onClick = { onSelectStyle(preset) }) {
                                            Text(if (state.activeStyle == preset) "Active" else "Apply")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.ICONS -> {
                        item {
                            Text("Icon Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Icon Size: ${state.iconConfig.iconSizeDp.toInt()} dp")
                            Slider(
                                value = state.iconConfig.iconSizeDp,
                                onValueChange = { v -> onUpdateState { it.copy(iconConfig = it.iconConfig.copy(iconSizeDp = v)) } },
                                valueRange = 40f..74f
                            )
                            SwitchRow(
                                title = "Show App Labels",
                                checked = state.iconConfig.showLabels,
                                onCheckedChange = { b -> onUpdateState { it.copy(iconConfig = it.iconConfig.copy(showLabels = b)) } }
                            )
                            Text("Icon Shape")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconShapeType.entries.forEach { shape ->
                                    FilterChip(
                                        selected = state.iconConfig.iconShape == shape,
                                        onClick = { onUpdateState { it.copy(iconConfig = it.iconConfig.copy(iconShape = shape)) } },
                                        label = { Text(shape.displayName) }
                                    )
                                }
                            }
                        }
                    }

                    SettingsCategory.GRID_LAYOUT, SettingsCategory.HOME_SCREEN -> {
                        item {
                            Text("Home Screen Grid & Pages", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Home Screen Pages: ${state.pageCount}")
                            Slider(
                                value = state.pageCount.toFloat(),
                                onValueChange = { v -> onUpdateState { it.copy(pageCount = v.toInt().coerceIn(1, 10)) } },
                                valueRange = 1f..10f,
                                steps = 8
                            )
                            Text("Columns: ${state.gridConfig.columns}  |  Rows: ${state.gridConfig.rows}")
                            Slider(
                                value = state.gridConfig.columns.toFloat(),
                                onValueChange = { v ->
                                    onUpdateState { it.copy(gridConfig = it.gridConfig.copy(columns = v.toInt().coerceIn(3, 7))) }
                                },
                                valueRange = 3f..7f,
                                steps = 3
                            )
                            Slider(
                                value = state.gridConfig.rows.toFloat(),
                                onValueChange = { v ->
                                    onUpdateState { it.copy(gridConfig = it.gridConfig.copy(rows = v.toInt().coerceIn(3, 8))) }
                                },
                                valueRange = 3f..8f,
                                steps = 4
                            )
                            SwitchRow(
                                title = "Infinite Page Scrolling",
                                checked = state.infiniteScrolling,
                                onCheckedChange = { b -> onUpdateState { it.copy(infiniteScrolling = b) } }
                            )
                            SwitchRow(
                                title = "Free Positioning Mode",
                                checked = state.gridConfig.freePositioning,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(gridConfig = it.gridConfig.copy(freePositioning = b)) }
                                }
                            )
                        }
                    }

                    SettingsCategory.DOCK -> {
                        item {
                            Text("Dock Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            SwitchRow(
                                title = "Show Dock",
                                checked = state.dockConfig.visible,
                                onCheckedChange = { b -> onUpdateState { it.copy(dockConfig = it.dockConfig.copy(visible = b)) } }
                            )
                            SwitchRow(
                                title = "Show Dock Icon Labels",
                                checked = state.dockConfig.showLabels,
                                onCheckedChange = { b -> onUpdateState { it.copy(dockConfig = it.dockConfig.copy(showLabels = b)) } }
                            )
                            Text("Dock Pages: ${state.dockConfig.dockPages}")
                            Slider(
                                value = state.dockConfig.dockPages.toFloat(),
                                onValueChange = { v -> onUpdateState { it.copy(dockConfig = it.dockConfig.copy(dockPages = v.toInt().coerceIn(1, 3))) } },
                                valueRange = 1f..3f,
                                steps = 1
                            )
                            Text("Dock Corner Radius: ${state.dockConfig.cornerRadiusDp.toInt()} dp")
                            Slider(
                                value = state.dockConfig.cornerRadiusDp,
                                onValueChange = { v -> onUpdateState { it.copy(dockConfig = it.dockConfig.copy(cornerRadiusDp = v)) } },
                                valueRange = 0f..44f
                            )
                        }
                    }

                    SettingsCategory.FOLDERS -> {
                        item {
                            Text("Folders (${state.folders.size} active)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newFolderName,
                                    onValueChange = { newFolderName = it },
                                    label = { Text("New Folder Name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = {
                                    onCreateFolder(newFolderName.ifBlank { "Folder" })
                                    newFolderName = ""
                                }) {
                                    Text("Create")
                                }
                            }
                        }
                    }

                    SettingsCategory.GESTURES -> {
                        item {
                            Text("Gesture Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            GestureType.entries.forEach { gesture ->
                                val currentAction = state.gestures[gesture] ?: GestureAction.None
                                val nextAction = when (currentAction) {
                                    GestureAction.OpenCustomizationCenter -> GestureAction.OpenNotificationPanel
                                    GestureAction.OpenNotificationPanel -> GestureAction.OpenQuickSettings
                                    GestureAction.OpenQuickSettings -> GestureAction.LockScreen
                                    GestureAction.LockScreen -> GestureAction.SwitchPage(0)
                                    else -> GestureAction.OpenCustomizationCenter
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(gesture.displayName, fontWeight = FontWeight.SemiBold)
                                        Text(currentAction.summary(), style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(onClick = {
                                        onUpdateState { it.copy(gestures = it.gestures + (gesture to nextAction)) }
                                    }) {
                                        Text("Cycle Action")
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.BLUR_TRANSPARENCY, SettingsCategory.WALLPAPER -> {
                        item {
                            Text("Blur, Transparency & Parallax", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            SwitchRow(
                                title = "Parallax Wallpaper Effect",
                                checked = state.wallpaperBlurConfig.parallaxEnabled,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(wallpaperBlurConfig = it.wallpaperBlurConfig.copy(parallaxEnabled = b)) }
                                }
                            )
                            SwitchRow(
                                title = "Material You Dynamic Colors",
                                checked = state.wallpaperBlurConfig.dynamicColorsEnabled,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(wallpaperBlurConfig = it.wallpaperBlurConfig.copy(dynamicColorsEnabled = b)) }
                                }
                            )
                            Text("Surface Blur Radius: ${state.wallpaperBlurConfig.surfaceBlurRadiusPx.toInt()} px")
                            Slider(
                                value = state.wallpaperBlurConfig.surfaceBlurRadiusPx,
                                onValueChange = { v ->
                                    onUpdateState {
                                        it.copy(wallpaperBlurConfig = it.wallpaperBlurConfig.copy(surfaceBlurRadiusPx = v))
                                    }
                                },
                                valueRange = 0f..64f
                            )
                            Text("Surface Transparency: ${(state.wallpaperBlurConfig.surfaceTransparency * 100).toInt()}%")
                            Slider(
                                value = state.wallpaperBlurConfig.surfaceTransparency,
                                onValueChange = { v ->
                                    onUpdateState { it.copy(wallpaperBlurConfig = it.wallpaperBlurConfig.copy(surfaceTransparency = v)) }
                                },
                                valueRange = 0.2f..1.0f
                            )
                        }
                    }

                    SettingsCategory.PERFORMANCE, SettingsCategory.WIDGETS, SettingsCategory.ADVANCED -> {
                        item {
                            Text("Performance & Low-End Device Tuning", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            SwitchRow(
                                title = "Battery-Friendly Mode",
                                checked = state.performanceConfig.batteryFriendlyMode,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(performanceConfig = it.performanceConfig.copy(batteryFriendlyMode = b)) }
                                }
                            )
                            SwitchRow(
                                title = "Animation Performance Mode (Cap Duration)",
                                checked = state.performanceConfig.animationPerformanceMode,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(performanceConfig = it.performanceConfig.copy(animationPerformanceMode = b)) }
                                }
                            )
                            SwitchRow(
                                title = "Reduce Unnecessary Redraws",
                                checked = state.performanceConfig.reduceRedraws,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(performanceConfig = it.performanceConfig.copy(reduceRedraws = b)) }
                                }
                            )
                            SwitchRow(
                                title = "Lazy Page Loading",
                                checked = state.performanceConfig.lazyLoadPages,
                                onCheckedChange = { b ->
                                    onUpdateState { it.copy(performanceConfig = it.performanceConfig.copy(lazyLoadPages = b)) }
                                }
                            )
                            Text("Icon Cache Capacity: ${state.performanceConfig.iconCacheMaxEntries} icons")
                            Slider(
                                value = state.performanceConfig.iconCacheMaxEntries.toFloat(),
                                onValueChange = { v ->
                                    onUpdateState { it.copy(performanceConfig = it.performanceConfig.copy(iconCacheMaxEntries = v.toInt())) }
                                },
                                valueRange = 48f..360f
                            )
                        }
                    }

                    SettingsCategory.BACKUP_RESTORE -> {
                        item {
                            Text("Backup, Restore & JSON Config", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { jsonTransferText = onCreateBackup() }) {
                                    Text("Save Backup")
                                }
                                OutlinedButton(onClick = { onRestoreBackup() }) {
                                    Text("Restore Backup")
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { jsonTransferText = onExportAnimJson() }) {
                                    Text("Export Anim JSON")
                                }
                                Button(onClick = { onImportAnimJson(jsonTransferText) }) {
                                    Text("Import Anim JSON")
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = jsonTransferText,
                                onValueChange = { jsonTransferText = it },
                                label = { Text("JSON Configuration Payload") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
