package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext

/**
 * Respects Android's system-wide "Remove animations / Animator duration scale" accessibility setting.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale <= 0.05f
        }.getOrDefault(false)
    }
}

object StudioMotionSpecs {
    @OptIn(ExperimentalSharedTransitionApi::class)
    fun sharedCardBoundsTransform(reduceMotion: Boolean): BoundsTransform = BoundsTransform { _, _ ->
        if (reduceMotion) {
            tween(durationMillis = 120)
        } else {
            spring<Rect>(
                dampingRatio = 0.84f,
                stiffness = 340f
            )
        }
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    fun sharedRibbonBoundsTransform(reduceMotion: Boolean): BoundsTransform = BoundsTransform { _, _ ->
        if (reduceMotion) {
            tween(durationMillis = 120)
        } else {
            spring<Rect>(
                dampingRatio = 0.82f,
                stiffness = 360f
            )
        }
    }

    fun <T> silkySpring(reduceMotion: Boolean, dampingRatio: Float = 0.80f, stiffness: Float = 400f) =
        if (reduceMotion) tween<T>(durationMillis = 120)
        else spring<T>(dampingRatio = dampingRatio, stiffness = stiffness)
}
