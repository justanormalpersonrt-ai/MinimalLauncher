package com.aether.launcher.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aether.launcher.model.FolderDisplayMode
import com.aether.launcher.model.FolderItem
import com.aether.launcher.model.FolderPreviewStyle
import com.aether.launcher.system.InstalledAppInfo
import com.aether.launcher.ui.theme.safeBlur

@Composable
fun FolderOverlaySheet(
    folder: FolderItem,
    allApps: List<InstalledAppInfo>,
    iconProvider: (String, String?) -> Bitmap?,
    onDismiss: () -> Unit,
    onUpdateFolder: ((FolderItem) -> FolderItem) -> Unit,
    onAddSubFolder: (String) -> Unit,
    onLaunchApp: (InstalledAppInfo, Rect) -> Unit
) {
    var editingTitle by remember(folder.id) { mutableStateOf(false) }
    var draftTitle by remember(folder.id) { mutableStateOf(folder.title) }
    var customizingFolder by remember(folder.id) { mutableStateOf(false) }

    val folderApps = remember(folder.appPackages, allApps) {
        val map = allApps.associateBy { it.packageName }
        folder.appPackages.mapNotNull { map[it] }
    }

    val isFullScreen = folder.displayMode == FolderDisplayMode.FULL_SCREEN

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .then(
                    if (isFullScreen) Modifier.fillMaxSize()
                    else Modifier
                        .width(folder.widthDp.dp)
                        .height(folder.heightDp.dp)
                )
                .safeBlur(folder.blurRadiusPx)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(if (isFullScreen) 0.dp else folder.cornerRadiusDp.dp),
            color = Color(folder.backgroundColorHex).copy(alpha = folder.backgroundAlpha.coerceIn(0.15f, 0.98f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (editingTitle) {
                        OutlinedTextField(
                            value = draftTitle,
                            onValueChange = { draftTitle = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            onUpdateFolder { it.copy(title = draftTitle.ifBlank { "Folder" }) }
                            editingTitle = false
                        }) {
                            Text("Save")
                        }
                    } else {
                        Text(
                            text = folder.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { editingTitle = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Rename Folder", tint = Color.White)
                        }
                        IconButton(onClick = { onAddSubFolder(folder.id) }) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = "Add Nested Folder", tint = Color.White)
                        }
                        IconButton(onClick = { customizingFolder = !customizingFolder }) {
                            Text(
                                text = if (customizingFolder) "Apps" else "Style",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close Folder", tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (customizingFolder) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text("Display Mode", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FolderDisplayMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = folder.displayMode == mode,
                                    onClick = {
                                        onUpdateFolder {
                                            it.copy(
                                                displayMode = mode,
                                                widthDp = if (mode == FolderDisplayMode.FULL_SCREEN) 420f else 320f,
                                                heightDp = if (mode == FolderDisplayMode.FULL_SCREEN) 760f else 360f
                                            )
                                        }
                                    },
                                    label = { Text(mode.displayName) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Icon Preview Style", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FolderPreviewStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = folder.previewStyle == style,
                                    onClick = { onUpdateFolder { it.copy(previewStyle = style) } },
                                    label = { Text(style.displayName) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Transparency: ${(folder.backgroundAlpha * 100).toInt()}%",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = folder.backgroundAlpha,
                            onValueChange = { alpha -> onUpdateFolder { it.copy(backgroundAlpha = alpha) } }
                        )
                        Text(
                            "Corner Radius: ${folder.cornerRadiusDp.toInt()} dp",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = folder.cornerRadiusDp,
                            onValueChange = { r -> onUpdateFolder { it.copy(cornerRadiusDp = r) } },
                            valueRange = 0f..48f
                        )
                        Text(
                            "Folder Columns: ${folder.columns}",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = folder.columns.toFloat(),
                            onValueChange = { c -> onUpdateFolder { it.copy(columns = c.toInt().coerceIn(2, 5)) } },
                            valueRange = 2f..5f,
                            steps = 2
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(folder.columns.coerceIn(2, 5)),
                        contentPadding = PaddingValues(4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(folderApps, key = { it.packageName }) { appInfo ->
                            var itemBounds by remember { mutableStateOf(Rect.Zero) }
                            val bmp = iconProvider(appInfo.packageName, appInfo.className)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .onGloballyPositioned { itemBounds = it.boundsInWindow() }
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onLaunchApp(appInfo, itemBounds) }
                                    .padding(6.dp)
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = appInfo.label,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = appInfo.label,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
