package com.aether.launcher.engine

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.ui.geometry.Rect
import com.aether.launcher.model.AnimationConfig
import com.aether.launcher.model.TransitionEffectStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class ActiveTransitionState(
    val isOpening: Boolean,
    val progress: Float, // 0f -> 1f for opening; 1f -> 0f or 0f -> 1f tracked cleanly
    val label: String,
    val packageName: String?,
    val sourceBounds: Rect,
    val style: TransitionEffectStyle,
    val config: AnimationConfig
)

/**
 * Coordinates custom launcher-drawn app/folder/widget opening & closing animations
 * with Android's Activity launch lifecycle.
 *
 * IMPORTANT ANDROID VERSION & SYSTEM TRANSITION NOTES:
 * - On Android 10+ (API 29+), system-level window transitions and shell animations are managed
 *   by SystemUI / Launcher3 / WM Shell. A standard third-party launcher cannot completely suppress
 *   or override every system-controlled window animation across all OEM ROMs without system privileges.
 * - ActivityOptions.makeScaleUpAnimation / makeClipRevealAnimation / makeCustomAnimation provide
 *   hints/bounds to Android's WindowManager, while our independent overlay layer renders the
 *   parallel icon morph, backdrop blur/dim, and geometry animation synchronously from the exact
 *   source icon bounds.
 * - On Android 14+ (API 34+), overrideActivityTransition() replaces deprecated
 *   overridePendingTransition() for Activity-level window transitions where permitted.
 */
class TransitionCoordinator(
    private val scope: CoroutineScope,
    private val onStateChanged: (ActiveTransitionState?) -> Unit,
    private val onLaunchReady: (Intent, ActivityOptions?) -> Unit
) {
    private var activeJob: Job? = null
    private var lastLaunchedIntent: Intent? = null
    private var lastConfig: AnimationConfig? = null
    private var lastSourceBounds: Rect = Rect.Zero

    fun startOpeningTransition(
        context: Context,
        intent: Intent,
        label: String,
        packageName: String?,
        sourceBounds: Rect,
        config: AnimationConfig,
        styleOverride: TransitionEffectStyle? = null,
        performanceMode: Boolean = false,
        launchAfterAnimation: Boolean = true
    ) {
        activeJob?.cancel()
        val style = styleOverride ?: config.openingStyle
        val durationMs = AnimationInterpolators.effectiveDurationMs(config, performanceMode)
        val easing = AnimationInterpolators.toComposeEasing(config)

        lastLaunchedIntent = intent
        lastConfig = config
        lastSourceBounds = sourceBounds

        val options = buildActivityOptions(context, sourceBounds, durationMs)

        activeJob = scope.launch {
            val steps = ((durationMs / 16L).toInt()).coerceIn(8, 90)
            val stepDelay = (durationMs / steps).coerceAtLeast(8L)
            for (i in 0..steps) {
                val linearT = i.toFloat() / steps.toFloat()
                val eased = easing.transform(linearT)
                onStateChanged(
                    ActiveTransitionState(
                        isOpening = true,
                        progress = eased,
                        label = label,
                        packageName = packageName,
                        sourceBounds = sourceBounds,
                        style = style,
                        config = config
                    )
                )
                delay(stepDelay)
            }

            if (launchAfterAnimation) {
                onLaunchReady(intent, options)
                // Hold overlay briefly so Activity window comes up smoothly without visual snap
                delay(140L)
            }
            onStateChanged(null)
        }
    }

    fun startClosingTransition(
        label: String,
        packageName: String?,
        sourceBounds: Rect? = null,
        config: AnimationConfig? = null,
        styleOverride: TransitionEffectStyle? = null,
        performanceMode: Boolean = false
    ) {
        val activeConfig = config ?: lastConfig ?: return
        val bounds = sourceBounds ?: lastSourceBounds
        val style = styleOverride ?: activeConfig.closingStyle
        val durationMs = AnimationInterpolators.effectiveDurationMs(activeConfig, performanceMode)
        val easing = AnimationInterpolators.toComposeEasing(activeConfig)

        activeJob?.cancel()
        activeJob = scope.launch {
            val steps = ((durationMs / 16L).toInt()).coerceIn(8, 90)
            val stepDelay = (durationMs / steps).coerceAtLeast(8L)
            for (i in 0..steps) {
                val linearT = i.toFloat() / steps.toFloat()
                // Progress goes from 1f (expanded) back to 0f (settled into icon)
                val progress = 1f - easing.transform(linearT)
                onStateChanged(
                    ActiveTransitionState(
                        isOpening = false,
                        progress = progress,
                        label = label,
                        packageName = packageName,
                        sourceBounds = bounds,
                        style = style,
                        config = activeConfig
                    )
                )
                delay(stepDelay)
            }
            onStateChanged(null)
        }
    }

    fun applyActivityCloseTransition(activity: Activity, config: AnimationConfig) {
        val durationMs = AnimationInterpolators.effectiveDurationMs(config, false).toInt()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activity.overrideActivityTransition(
                Activity.OVERRIDE_TRANSITION_CLOSE,
                android.R.anim.fade_in,
                android.R.anim.fade_out,
                0x00000000
            )
        } else {
            @Suppress("DEPRECATION")
            activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        startClosingTransition(
            label = "Home",
            packageName = null,
            config = config.copy(durationMs = durationMs)
        )
    }

    private fun buildActivityOptions(
        context: Context,
        bounds: Rect,
        durationMs: Long
    ): ActivityOptions? {
        return try {
            val w = bounds.width.toInt().coerceAtLeast(48)
            val h = bounds.height.toInt().coerceAtLeast(48)
            val x = bounds.left.toInt().coerceAtLeast(0)
            val y = bounds.top.toInt().coerceAtLeast(0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                ActivityOptions.makeClipRevealAnimation(
                    android.view.View(context),
                    x,
                    y,
                    w,
                    h
                )
            } else {
                ActivityOptions.makeScaleUpAnimation(
                    android.view.View(context),
                    x,
                    y,
                    w,
                    h
                )
            }
        } catch (_: Throwable) {
            null
        }
    }
}
