package com.aether.launcher.engine

import android.view.animation.AccelerateInterpolator
import android.view.animation.BounceInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.Interpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import com.aether.launcher.model.AnimationConfig
import com.aether.launcher.model.AnimationCurveType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

object AnimationInterpolators {

    fun toComposeEasing(config: AnimationConfig): Easing {
        return when (config.curveType) {
            AnimationCurveType.LINEAR -> Easing { it }
            AnimationCurveType.EASE_IN_OUT -> CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f)
            AnimationCurveType.DECELERATE -> CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)
            AnimationCurveType.ACCELERATE -> CubicBezierEasing(0.4f, 0.0f, 1.0f, 1.0f)
            AnimationCurveType.CUSTOM_BEZIER -> CubicBezierEasing(
                config.customBezier.x1.coerceIn(0f, 1f),
                config.customBezier.y1.coerceIn(-1f, 2f),
                config.customBezier.x2.coerceIn(0f, 1f),
                config.customBezier.y2.coerceIn(-1f, 2f)
            )
            AnimationCurveType.SPRING -> Easing { t ->
                val clamped = t.coerceIn(0f, 1f)
                val dampingRatio = config.springDamping.coerceIn(0.15f, 1.5f)
                val freq = (config.springStiffness / 180f).coerceIn(0.6f, 4.5f) * PI.toFloat()
                if (dampingRatio < 1f) {
                    val omegaD = freq * kotlin.math.sqrt((1f - dampingRatio * dampingRatio).toDouble()).toFloat()
                    val decay = exp((-dampingRatio * freq * clamped).toDouble()).toFloat()
                    val value = 1f - decay * (cos((omegaD * clamped).toDouble()).toFloat() +
                        (dampingRatio * freq / omegaD) * sin((omegaD * clamped).toDouble()).toFloat())
                    if (clamped > 0.98f) lerp(value, 1f, (clamped - 0.98f) / 0.02f) else value
                } else {
                    1f - (1f - clamped).pow(2.4f)
                }
            }
            AnimationCurveType.BOUNCE -> Easing { t ->
                val clamped = t.coerceIn(0f, 1f)
                val amp = config.bounceAmplitude.coerceIn(0.02f, 0.45f)
                val base = 1f - (1f - clamped).pow(2.2f)
                val bounce = kotlin.math.abs(sin((clamped * 3.5 * PI).toDouble())).toFloat() *
                    (1f - clamped).pow(1.6f) * amp * 2.2f
                if (clamped > 0.97f) lerp(base + bounce, 1f, (clamped - 0.97f) / 0.03f) else base + bounce
            }
            AnimationCurveType.OVERSHOOT -> Easing { t ->
                val clamped = t.coerceIn(0f, 1f)
                val tension = config.overshootTension.coerceIn(0.2f, 4.0f)
                val x = clamped - 1f
                val value = x * x * ((tension + 1f) * x + tension) + 1f
                if (clamped > 0.97f) lerp(value, 1f, (clamped - 0.97f) / 0.03f) else value
            }
        }
    }

    fun toAndroidInterpolator(config: AnimationConfig): Interpolator {
        return when (config.curveType) {
            AnimationCurveType.LINEAR -> LinearInterpolator()
            AnimationCurveType.EASE_IN_OUT -> androidx.interpolator.view.animation.FastOutSlowInInterpolator()
            AnimationCurveType.DECELERATE -> DecelerateInterpolator()
            AnimationCurveType.ACCELERATE -> AccelerateInterpolator()
            AnimationCurveType.BOUNCE -> BounceInterpolator()
            AnimationCurveType.OVERSHOOT -> OvershootInterpolator(config.overshootTension)
            AnimationCurveType.SPRING, AnimationCurveType.CUSTOM_BEZIER -> Interpolator { input ->
                toComposeEasing(config).transform(input)
            }
        }
    }

    fun effectiveDurationMs(config: AnimationConfig, performanceMode: Boolean = false): Long {
        val speed = config.speedMultiplier.coerceIn(0.25f, 3.0f)
        val raw = config.durationMs / speed
        val capped = if (performanceMode) raw.coerceAtMost(180f) else raw
        return capped.toLong().coerceIn(80L, 1400L)
    }

    private fun lerp(a: Float, b: Float, f: Float): Float = a + (b - a) * f.coerceIn(0f, 1f)
}
