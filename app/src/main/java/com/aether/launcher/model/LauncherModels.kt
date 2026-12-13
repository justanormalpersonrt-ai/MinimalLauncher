package com.aether.launcher.model

import kotlinx.serialization.Serializable

@Serializable
enum class LauncherStylePreset(val displayName: String, val tagline: String) {
    PIXEL("Pixel Launcher", "Clean Material You pill dock, balanced 5x5 grid, fluid scale & fade"),
    ONE_UI("One UI Home", "Spacious bottom-weighted layout, soft rounded cards, spring bounce"),
    HYPER_OS("HyperOS Launcher", "Crisp geometric badges, frosted blur folders, snappy motion"),
    ORIGIN_OS("OriginOS Style", "Layered depth widgets, elastic morphs, expressive motion"),
    COLOR_OS("ColorOS Style", "Vibrant cards, smooth parallax layers, silky ease curves"),
    IOS_INSPIRED("iOS-Inspired", "Tight icon spacing, frosted dock, squircle icons & dock pages"),
    MINIMAL_AOSP("Minimal AOSP", "Pure, ultra-lightweight grid with minimal overhead for low-RAM devices"),
    CUSTOM("Custom Hybrid", "Mix and match any style properties, curves, and layout rules")
}

@Serializable
enum class AnimationCurveType(val displayName: String) {
    LINEAR("Linear"),
    EASE_IN_OUT("Smooth Ease In/Out"),
    DECELERATE("Decelerate"),
    ACCELERATE("Accelerate"),
    SPRING("Spring Physics"),
    BOUNCE("Bounce Physics"),
    OVERSHOOT("Overshoot"),
    CUSTOM_BEZIER("Custom Cubic Bezier")
}

@Serializable
enum class TransitionEffectStyle(val displayName: String) {
    ICON_MORPH_EXPAND("Icon Morph & Expand"),
    ZOOM_REVEAL("Zoom Reveal"),
    SLIDE_SCALE("Slide & Scale"),
    ROTATE_POP("Rotate Pop"),
    CLIP_IRIS("Clip Iris Reveal"),
    PARALLAX_DEPTH("Parallel Parallax Depth")
}

@Serializable
enum class IconShapeType(val displayName: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded Square"),
    TEARDROP("Teardrop"),
    HEXAGON("Hexagon"),
    SYSTEM_DEFAULT("System Adaptive")
}

@Serializable
enum class FolderDisplayMode(val displayName: String) {
    FLOATING_POPUP("Floating Card"),
    FULL_SCREEN("Full Screen"),
    MORPH_EXPAND("Morphing Overlay")
}

@Serializable
enum class FolderPreviewStyle(val displayName: String) {
    GRID_2X2("2x2 Mini Grid"),
    GRID_3X3("3x3 Mini Grid"),
    STACK_FAN("Stacked Fan"),
    SINGLE_COVER("Cover / First App")
}

@Serializable
enum class GestureType(val displayName: String) {
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down"),
    DOUBLE_TAP("Double Tap"),
    LONG_PRESS("Long Press"),
    TWO_FINGER_SWIPE("Two-Finger Swipe"),
    PINCH("Pinch"),
    SPREAD("Spread"),
    EDGE_SWIPE("Edge Swipe")
}

@Serializable
sealed class GestureAction {
    @Serializable object None : GestureAction()
    @Serializable data class OpenApp(val packageName: String, val label: String) : GestureAction()
    @Serializable data class OpenFolder(val folderId: String, val label: String) : GestureAction()
    @Serializable object OpenNotificationPanel : GestureAction()
    @Serializable object OpenQuickSettings : GestureAction()
    @Serializable object LockScreen : GestureAction()
    @Serializable data class SwitchPage(val pageIndex: Int) : GestureAction()
    @Serializable data class LaunchShortcut(val uriString: String, val label: String) : GestureAction()
    @Serializable object OpenCustomizationCenter : GestureAction()

    fun summary(): String = when (this) {
        None -> "No Action"
        is OpenApp -> "Open App: $label"
        is OpenFolder -> "Open Folder: $label"
        OpenNotificationPanel -> "Open Notification Panel"
        OpenQuickSettings -> "Open Quick Settings"
        LockScreen -> "Lock Screen"
        is SwitchPage -> "Switch to Page ${pageIndex + 1}"
        is LaunchShortcut -> "Shortcut: $label"
        OpenCustomizationCenter -> "Open Aether Settings"
    }
}

@Serializable
data class BezierConfig(
    val x1: Float = 0.22f,
    val y1: Float = 1.0f,
    val x2: Float = 0.36f,
    val y2: Float = 1.0f
)

@Serializable
data class AnimationConfig(
    val durationMs: Int = 340,
    val speedMultiplier: Float = 1.0f,
    val curveType: AnimationCurveType = AnimationCurveType.SPRING,
    val customBezier: BezierConfig = BezierConfig(),
    val springStiffness: Float = 260f,
    val springDamping: Float = 0.72f,
    val bounceAmplitude: Float = 0.18f,
    val overshootTension: Float = 1.65f,
    val openingStyle: TransitionEffectStyle = TransitionEffectStyle.ICON_MORPH_EXPAND,
    val closingStyle: TransitionEffectStyle = TransitionEffectStyle.ICON_MORPH_EXPAND,
    val parallelWallpaperScale: Boolean = true,
    val parallelBlurOverlay: Boolean = true,
    val parallelRotation: Boolean = false,
    val rotationDegrees: Float = 8f,
    val parallelClipMorph: Boolean = true,
    val originFromIconBounds: Boolean = true,
    val folderIndependentAnimation: Boolean = true,
    val folderOpeningStyle: TransitionEffectStyle = TransitionEffectStyle.ICON_MORPH_EXPAND,
    val folderClosingStyle: TransitionEffectStyle = TransitionEffectStyle.ICON_MORPH_EXPAND,
    val widgetIndependentAnimation: Boolean = true,
    val widgetOpeningStyle: TransitionEffectStyle = TransitionEffectStyle.ZOOM_REVEAL,
    val widgetClosingStyle: TransitionEffectStyle = TransitionEffectStyle.ZOOM_REVEAL,
    val presetName: String = "Fluid Spring"
)

@Serializable
data class GridConfig(
    val columns: Int = 5,
    val rows: Int = 5,
    val horizontalSpacingDp: Float = 8f,
    val verticalSpacingDp: Float = 12f,
    val screenMarginHorizontalDp: Float = 14f,
    val screenMarginTopDp: Float = 28f,
    val screenMarginBottomDp: Float = 16f,
    val freePositioning: Boolean = false,
    val snapToFineGrid: Boolean = true
)

@Serializable
data class IconConfig(
    val iconSizeDp: Float = 54f,
    val showLabels: Boolean = true,
    val labelSizeSp: Float = 11.5f,
    val labelMaxLines: Int = 1,
    val iconShape: IconShapeType = IconShapeType.SQUIRCLE,
    val iconPackPackage: String? = null,
    val iconPackName: String = "System Default",
    val customAppIcons: Map<String, String> = emptyMap(),
    val customAppLabels: Map<String, String> = emptyMap()
)

@Serializable
data class FolderItem(
    val id: String,
    val title: String,
    val pageIndex: Int = 0,
    val cellX: Int = 0,
    val cellY: Int = 0,
    val freeXRatio: Float? = null,
    val freeYRatio: Float? = null,
    val appPackages: List<String> = emptyList(),
    val subFolderIds: List<String> = emptyList(),
    val widgetIds: List<Int> = emptyList(),
    val displayMode: FolderDisplayMode = FolderDisplayMode.FLOATING_POPUP,
    val previewStyle: FolderPreviewStyle = FolderPreviewStyle.GRID_2X2,
    val columns: Int = 3,
    val rows: Int = 3,
    val widthDp: Float = 320f,
    val heightDp: Float = 360f,
    val cornerRadiusDp: Float = 28f,
    val backgroundAlpha: Float = 0.78f,
    val blurRadiusPx: Float = 24f,
    val backgroundColorHex: Long = 0xFF1A202C,
    val customCoverIconBase64: String? = null,
    val sizePreset: String = "Standard"
)

@Serializable
data class HomeAppPlacement(
    val id: String,
    val packageName: String,
    val className: String,
    val pageIndex: Int,
    val cellX: Int,
    val cellY: Int,
    val freeXRatio: Float? = null,
    val freeYRatio: Float? = null,
    val isDockItem: Boolean = false,
    val dockPage: Int = 0
)

@Serializable
data class DockConfig(
    val visible: Boolean = true,
    val dockPages: Int = 1,
    val columnsPerPage: Int = 5,
    val heightDp: Float = 84f,
    val cornerRadiusDp: Float = 28f,
    val backgroundAlpha: Float = 0.42f,
    val blurRadiusPx: Float = 20f,
    val showLabels: Boolean = false
)

@Serializable
data class PlacedWidgetInfo(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val pageIndex: Int,
    val cellX: Int,
    val cellY: Int,
    val spanX: Int = 2,
    val spanY: Int = 1,
    val label: String = "Widget"
)

@Serializable
data class WallpaperAndBlurConfig(
    val customWallpaperUri: String? = null,
    val wallpaperBlurRadiusPx: Float = 0f,
    val wallpaperScaleOnParallax: Float = 1.12f,
    val parallaxEnabled: Boolean = true,
    val surfaceBlurRadiusPx: Float = 22f,
    val surfaceTransparency: Float = 0.68f,
    val dynamicColorsEnabled: Boolean = true,
    val accentColorHex: Long = 0xFF38BDF8,
    val darkSurfaceHex: Long = 0xFF0E131F,
    val lightSurfaceHex: Long = 0xFFF8FAFC,
    val forceDarkMode: Boolean? = null
)

@Serializable
data class PerformanceConfig(
    val iconCacheMaxEntries: Int = 180,
    val lazyLoadPages: Boolean = true,
    val reduceRedraws: Boolean = true,
    val targetHighRefreshRate: Boolean = true,
    val batteryFriendlyMode: Boolean = false,
    val animationPerformanceMode: Boolean = false
)

@Serializable
data class LauncherState(
    val activeStyle: LauncherStylePreset = LauncherStylePreset.PIXEL,
    val pageCount: Int = 3,
    val infiniteScrolling: Boolean = true,
    val gridConfig: GridConfig = GridConfig(),
    val pageGridOverrides: Map<Int, GridConfig> = emptyMap(),
    val iconConfig: IconConfig = IconConfig(),
    val dockConfig: DockConfig = DockConfig(),
    val animationConfig: AnimationConfig = AnimationConfig(),
    val savedAnimationPresets: List<AnimationConfig> = defaultAnimationPresets(),
    val wallpaperBlurConfig: WallpaperAndBlurConfig = WallpaperAndBlurConfig(),
    val performanceConfig: PerformanceConfig = PerformanceConfig(),
    val placements: List<HomeAppPlacement> = emptyList(),
    val folders: List<FolderItem> = emptyList(),
    val widgets: List<PlacedWidgetInfo> = emptyList(),
    val gestures: Map<GestureType, GestureAction> = defaultGestures()
)

fun defaultGestures(): Map<GestureType, GestureAction> = mapOf(
    GestureType.SWIPE_UP to GestureAction.OpenCustomizationCenter,
    GestureType.SWIPE_DOWN to GestureAction.OpenNotificationPanel,
    GestureType.DOUBLE_TAP to GestureAction.LockScreen,
    GestureType.LONG_PRESS to GestureAction.OpenCustomizationCenter,
    GestureType.TWO_FINGER_SWIPE to GestureAction.OpenQuickSettings,
    GestureType.PINCH to GestureAction.SwitchPage(0),
    GestureType.SPREAD to GestureAction.SwitchPage(1),
    GestureType.EDGE_SWIPE to GestureAction.SwitchPage(0)
)

fun defaultAnimationPresets(): List<AnimationConfig> = listOf(
    AnimationConfig(
        presetName = "Fluid Spring",
        durationMs = 340,
        speedMultiplier = 1.0f,
        curveType = AnimationCurveType.SPRING,
        springStiffness = 260f,
        springDamping = 0.72f,
        openingStyle = TransitionEffectStyle.ICON_MORPH_EXPAND,
        closingStyle = TransitionEffectStyle.ICON_MORPH_EXPAND,
        parallelWallpaperScale = true,
        parallelBlurOverlay = true,
        parallelClipMorph = true
    ),
    AnimationConfig(
        presetName = "HyperOS Crisp",
        durationMs = 260,
        speedMultiplier = 1.15f,
        curveType = AnimationCurveType.CUSTOM_BEZIER,
        customBezier = BezierConfig(0.2f, 0.95f, 0.25f, 1.0f),
        openingStyle = TransitionEffectStyle.PARALLAX_DEPTH,
        closingStyle = TransitionEffectStyle.ZOOM_REVEAL,
        parallelWallpaperScale = true,
        parallelBlurOverlay = true,
        parallelClipMorph = true
    ),
    AnimationConfig(
        presetName = "Elastic Bounce",
        durationMs = 420,
        speedMultiplier = 1.0f,
        curveType = AnimationCurveType.BOUNCE,
        bounceAmplitude = 0.22f,
        openingStyle = TransitionEffectStyle.ROTATE_POP,
        closingStyle = TransitionEffectStyle.SLIDE_SCALE,
        parallelRotation = true,
        rotationDegrees = 10f
    ),
    AnimationConfig(
        presetName = "Low-RAM Instant",
        durationMs = 150,
        speedMultiplier = 1.3f,
        curveType = AnimationCurveType.DECELERATE,
        openingStyle = TransitionEffectStyle.ZOOM_REVEAL,
        closingStyle = TransitionEffectStyle.ZOOM_REVEAL,
        parallelWallpaperScale = false,
        parallelBlurOverlay = false,
        parallelClipMorph = false
    )
)
