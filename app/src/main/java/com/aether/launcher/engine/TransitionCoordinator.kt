package com.aether.launcher.engine

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import androidx.compose.ui.geometry.Rect
import com.aether.launcher.model.AnimationConfig
import com.aether.launcher.model.TransitionEffectStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class ActiveTransitionState(
    val isOpening: Boolean,
    val progress: Float,
    val label: String,
    val packageName: String?,
    val sourceBounds: Rect,
    val style: TransitionEffectStyle,
    val config: AnimationConfig
)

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

        val options = buildActivityOptions(context, sourceBounds)

        activeJob = scope.launch {
            val steps = ((durationMs / 16L).toInt()).coerceIn(6, 75)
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
                delay(120L)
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
            val steps = ((durationMs / 16L).toInt()).coerceIn(6, 75)
            val stepDelay = (durationMs / steps).coerceAtLeast(8L)
            for (i in 0..steps) {
                val linearT = i.toFloat() / steps.toFloat()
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
        try {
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
        } catch (_: Throwable) {
        }
    }

    private fun buildActivityOptions(context: Context, bounds: Rect): ActivityOptions? {
        return try {
            val w = bounds.width.toInt().coerceAtLeast(48)
            val h = bounds.height.toInt().coerceAtLeast(48)
            val x = bounds.left.toInt().coerceAtLeast(0)
            val y = bounds.top.toInt().coerceAtLeast(0)
            val sourceView = View(context).apply {
                left = x
                top = y
                right = x + w
                bottom = y + h
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                ActivityOptions.makeClipRevealAnimation(sourceView, 0, 0, w, h)
            } else {
                ActivityOptions.makeScaleUpAnimation(sourceView, 0, 0, w, h)
            }
        } catch (_: Throwable) {
            null
        }
    }
}
