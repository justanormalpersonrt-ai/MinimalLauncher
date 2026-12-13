package com.aether.launcher.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aether.launcher.model.IconShapeType
import com.aether.launcher.model.LauncherState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun iconShapeToComposeShape(type: IconShapeType): Shape = when (type) {
    IconShapeType.SQUIRCLE -> RoundedCornerShape(28.dp)
    IconShapeType.CIRCLE -> CircleShape
    IconShapeType.ROUNDED_SQUARE -> RoundedCornerShape(14.dp)
    IconShapeType.TEARDROP -> RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 28.dp,
        bottomStart = 28.dp,
        bottomEnd = 6.dp
    )
    IconShapeType.HEXAGON -> GenericShape { size, _ ->
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(cx, cy)
        for (i in 0 until 6) {
            val angle = (PI / 3.0 * i - PI / 6.0).toFloat()
            val x = cx + r * cos(angle.toDouble()).toFloat()
            val y = cy + r * sin(angle.toDouble()).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    IconShapeType.SYSTEM_DEFAULT -> RoundedCornerShape(22.dp)
}

fun Modifier.safeBlur(radiusPx: Float, enabled: Boolean = true): Modifier {
    if (!enabled || radiusPx <= 0.5f) return this
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val clamped = radiusPx.coerceIn(0f, 80f).dp
        this.blur(radius = clamped)
    } else {
        this
    }
}

@Composable
fun AetherLauncherTheme(
    state: LauncherState,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = state.wallpaperBlurConfig.forceDarkMode ?: isSystemInDarkTheme()
    val accent = Color(state.wallpaperBlurConfig.accentColorHex)

    val colorScheme = if (state.wallpaperBlurConfig.dynamicColorsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (darkTheme) {
        darkColorScheme(
            primary = accent,
            secondary = accent.copy(alpha = 0.8f),
            background = Color(state.wallpaperBlurConfig.darkSurfaceHex),
            surface = Color(state.wallpaperBlurConfig.darkSurfaceHex).copy(alpha = 0.92f)
        )
    } else {
        lightColorScheme(
            primary = accent,
            secondary = accent.copy(alpha = 0.8f),
            background = Color(state.wallpaperBlurConfig.lightSurfaceHex),
            surface = Color(state.wallpaperBlurConfig.lightSurfaceHex).copy(alpha = 0.92f)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
