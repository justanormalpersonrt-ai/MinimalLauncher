package com.aether.launcher.model

object StylePresets {
    fun applyStyle(current: LauncherState, style: LauncherStylePreset): LauncherState {
        return when (style) {
            LauncherStylePreset.PIXEL -> current.copy(
                activeStyle = style,
                gridConfig = GridConfig(columns = 5, rows = 5, horizontalSpacingDp = 8f, verticalSpacingDp = 12f),
                iconConfig = current.iconConfig.copy(
                    iconSizeDp = 54f,
                    showLabels = true,
                    iconShape = IconShapeType.SQUIRCLE
                ),
                dockConfig = DockConfig(
                    visible = true,
                    dockPages = 1,
                    columnsPerPage = 5,
                    heightDp = 84f,
                    cornerRadiusDp = 32f,
                    backgroundAlpha = 0.45f,
                    blurRadiusPx = 22f,
                    showLabels = false
                ),
                wallpaperBlurConfig = current.wallpaperBlurConfig.copy(
                    accentColorHex = 0xFF60A5FA,
                    surfaceTransparency = 0.72f,
                    surfaceBlurRadiusPx = 22f
                ),
                animationConfig = defaultAnimationPresets()[0]
            )

            LauncherStylePreset.ONE_UI -> current.copy(
                activeStyle = style,
                gridConfig = GridConfig(
                    columns = 4,
                    rows = 5,
                    horizontalSpacingDp = 12f,
                    verticalSpacingDp = 16f,
                    screenMarginTopDp = 52f
                ),
                iconConfig = current.iconConfig.copy(
                    iconSizeDp = 56f,
                    showLabels = true,
                    iconShape = IconShapeType.ROUNDED_SQUARE
                ),
                dockConfig = DockConfig(
                    visible = true,
                    dockPages = 1,
                    columnsPerPage = 4,
                    heightDp = 88f,
                    cornerRadiusDp = 24f,
                    backgroundAlpha = 0.36f,
                    blurRadiusPx = 18f,
                    showLabels = true
                ),
                animationConfig = defaultAnimationPresets()[2]
            )

            LauncherStylePreset.HYPER_OS -> current.copy(
                activeStyle = style,
                gridConfig = GridConfig(columns = 5, rows = 6, horizontalSpacingDp = 7f, verticalSpacingDp = 10f),
                iconConfig = current.iconConfig.copy(
                    iconSizeDp = 55f,
                    showLabels = true,
                    iconShape = IconShapeType.SQUIRCLE
                ),
                dockConfig = DockConfig(
                    visible = true,
                    dockPages = 1,
                    columnsPerPage = 5,
                    heightDp = 86f,
                    cornerRadiusDp = 28f,
                    backgroundAlpha = 0.52f,
                    blurRadiusPx = 28f,
                    showLabels = false
                ),
                wallpaperBlurConfig = current.wallpaperBlurConfig.copy(
                    accentColorHex = 0xFF38BDF8,
                    surfaceTransparency = 0.64f,
                    surfaceBlurRadiusPx = 28f
                ),
                animationConfig = defaultAnimationPresets()[1]
            )

            LauncherStylePreset.ORIGIN_OS -> current.copy(
                activeStyle = style,
                gridConfig = GridConfig(columns = 5, rows = 5, horizontalSpacingDp = 9f, verticalSpacingDp = 13f),
                iconConfig = current.iconConfig.copy(
                    iconSizeDp = 54f,
                    showLabels = true,
                    iconShape = IconShapeType.SQUIRCLE
                ),
                dockConfig = DockConfig(
                    visible = true,
                    dockPages = 2,
                    columnsPerPage = 5,
                    heightDp = 86f,
                    cornerRadiusDp = 26f,
                    backgroundAlpha = 0.48f,
                    blurRadiusPx = 24f
                ),
                wallpaperBlurConfig = current.wallpaperBlurConfig.copy(
                    accentColorHex = 0xFFA78BFA,
                    surfaceTransparency = 0.66f,
                    surfaceBlurRadiusPx = 24f
                ),
                animationConfig = defaultAnimationPresets()[0].copy(
                    presetName = "Origin Elastic",
                    openingStyle = TransitionEffectStyle.CLIP_IRIS,
                    closingStyle = TransitionEffectStyle.ICON_MORPH_EXPAND
                )
            )

            LauncherStylePreset.COLOR_OS -> current.copy(
                activeStyle = style,
                gridConfig = GridConfig(columns = 4, rows = 6, horizontalSpacingDp = 10f, verticalSpacingDp = 14f),
                iconConfig = current.iconConfig.copy(
                    iconSizeDp = 56f,
                    showLabels = true,
                    iconShape = IconShapeType.SQUIRCLE
                ),
                dockConfig = DockConfig(
                    visible = true,
                    dockPages = 1,
                    columnsPerPage = 4,
                    heightDp = 84f,
                    cornerRadiusDp = 30f,
                    backgroundAlpha = 0.44f,
                    blurRadiusPx = 20f
                ),
                wallpaperBlurConfig = current.wallpaperBlurConfig.copy(
                    accentColorHex = 0xFF34D399,
                    surfaceTransparency = 0.70f,
                    surfaceBlurRadiusPx = 20f
                ),
                animationConfig = defaultAnimationPresets()[1].copy(presetName = "ColorOS Silk")
            )

            LauncherStylePreset.IOS_INSPIRED -> current.copy(
                activeStyle = style,
                gridConfig = GridConfig(columns = 4, rows = 6, horizontalSpacingDp = 14f, verticalSpacingDp = 16f),
                iconConfig = current.iconConfig.copy(
                    iconSizeDp = 58f,
                    showLabels = true,
                    iconShape = IconShapeType.SQUIRCLE
                ),
                dockConfig = DockConfig(
                    visible = true,
                    dockPages = 2,
                    columnsPerPage = 4,
                    heightDp = 90f,
                    cornerRadiusDp = 34f,
                    backgroundAlpha = 0.56f,
                    blurRadiusPx = 30f,
                    showLabels = false
                ),
                animationConfig = defaultAnimationPresets()[0].copy(presetName = "Fluid iOS Curve")
            )

            LauncherStylePreset.MINIMAL_AOSP -> current.copy(
                activeStyle = style,
                gridConfig = GridConfig(columns = 4, rows = 5, horizontalSpacingDp = 12f, verticalSpacingDp = 14f),
                iconConfig = current.iconConfig.copy(
                    iconSizeDp = 52f,
                    showLabels = false,
                    iconShape = IconShapeType.CIRCLE
                ),
                dockConfig = DockConfig(
                    visible = true,
                    dockPages = 1,
                    columnsPerPage = 4,
                    heightDp = 76f,
                    cornerRadiusDp = 20f,
                    backgroundAlpha = 0.30f,
                    blurRadiusPx = 8f,
                    showLabels = false
                ),
                wallpaperBlurConfig = current.wallpaperBlurConfig.copy(
                    surfaceBlurRadiusPx = 6f,
                    surfaceTransparency = 0.85f
                ),
                performanceConfig = current.performanceConfig.copy(
                    batteryFriendlyMode = true,
                    animationPerformanceMode = true
                ),
                animationConfig = defaultAnimationPresets()[3]
            )

            LauncherStylePreset.CUSTOM -> current.copy(activeStyle = style)
        }
    }
}
