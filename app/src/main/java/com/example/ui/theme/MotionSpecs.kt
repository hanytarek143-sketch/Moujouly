package com.example.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import com.example.ui.AppStage
import com.example.ui.components.StudioTab

/**
 * Observes Android's system-wide "Remove animations / Animator duration scale" setting
 * reactively so toggling Reduced Motion takes effect immediately without restarting.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    fun readScaleDisabled(): Boolean = runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale <= 0.05f
    }.getOrDefault(false)

    var reduced by remember(context) { mutableStateOf(readScaleDisabled()) }

    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = readScaleDisabled()
            }
        }
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        runCatching {
            context.contentResolver.registerContentObserver(uri, false, observer)
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    return reduced
}

object StudioMotionSpecs {
    @OptIn(ExperimentalSharedTransitionApi::class)
    fun sharedCardBoundsTransform(reduceMotion: Boolean): BoundsTransform = BoundsTransform { _, _ ->
        if (reduceMotion) {
            tween(durationMillis = 120, easing = FastOutSlowInEasing)
        } else {
            spring<Rect>(
                dampingRatio = 0.86f,
                stiffness = 360f
            )
        }
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    fun sharedRibbonBoundsTransform(reduceMotion: Boolean): BoundsTransform = BoundsTransform { _, _ ->
        if (reduceMotion) {
            tween(durationMillis = 120, easing = FastOutSlowInEasing)
        } else {
            spring<Rect>(
                dampingRatio = 0.85f,
                stiffness = 380f
            )
        }
    }

    fun <T> silkySpring(reduceMotion: Boolean, dampingRatio: Float = 0.82f, stiffness: Float = 400f) =
        if (reduceMotion) tween<T>(durationMillis = 110, easing = FastOutSlowInEasing)
        else spring<T>(dampingRatio = dampingRatio, stiffness = stiffness)

    /**
     * Unified bidirectional choreography for spatial stage transitions:
     * - MainTabs <-> ClientProfile: shared card morphs directly into/out of Profile Header while
     *   the underlying tabs gently yield/settle in depth (0.97f <-> 1.0f).
     * - ClientProfile <-> FreshVisit (with shared reference ribbon): ribbon morphs seamlessly while
     *   the Silk Porcelain fresh sheet unfurls on enter and tucks back down on exit.
     * - MainTabs <-> FreshVisit (direct/walk-in without shared ribbon): cohesive sheet unfurl/tuck.
     */
    fun stageTransitionSpec(
        initialStage: AppStage,
        targetStage: AppStage,
        reduceMotion: Boolean
    ): ContentTransform {
        if (reduceMotion) {
            return (fadeIn(tween(110)) togetherWith fadeOut(tween(90))).apply {
                targetContentZIndex = stageZIndex(targetStage)
            }
        }

        val transform = when {
            // Forward: MainTabs -> ClientProfile (card morphs up into header)
            initialStage is AppStage.MainTabs && targetStage is AppStage.ClientProfile -> {
                fadeIn(tween(210, easing = FastOutSlowInEasing)) togetherWith
                    (scaleOut(targetScale = 0.97f, animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                        fadeOut(tween(170, easing = FastOutLinearInEasing)))
            }

            // Return: ClientProfile -> MainTabs (header morphs right back into the exact list card)
            initialStage is AppStage.ClientProfile && targetStage is AppStage.MainTabs -> {
                (scaleIn(initialScale = 0.97f, animationSpec = tween(230, easing = FastOutSlowInEasing)) +
                    fadeIn(tween(190, easing = FastOutSlowInEasing))) togetherWith
                    fadeOut(tween(170, easing = FastOutLinearInEasing))
            }

            // Forward: ClientProfile -> FreshVisit (reference card morphs into top ribbon)
            initialStage is AppStage.ClientProfile && targetStage is AppStage.FreshVisit -> {
                fadeIn(tween(190, easing = FastOutSlowInEasing)) togetherWith
                    (scaleOut(targetScale = 0.98f, animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                        fadeOut(tween(160, easing = FastOutLinearInEasing)))
            }

            // Return: FreshVisit -> ClientProfile (ribbon morphs back to exact card, sheet tucks away)
            initialStage is AppStage.FreshVisit && targetStage is AppStage.ClientProfile -> {
                (scaleIn(initialScale = 0.98f, animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                    fadeIn(tween(190, easing = FastOutSlowInEasing))) togetherWith
                    fadeOut(tween(175, easing = FastOutLinearInEasing))
            }

            // Direct Forward: MainTabs -> FreshVisit (walk-in or direct from appointment button)
            initialStage is AppStage.MainTabs && targetStage is AppStage.FreshVisit -> {
                (slideInVertically(
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
                    initialOffsetY = { it / 7 }
                ) + fadeIn(tween(200, easing = FastOutSlowInEasing))) togetherWith
                    (scaleOut(targetScale = 0.97f, animationSpec = tween(210)) +
                        fadeOut(tween(165, easing = FastOutLinearInEasing)))
            }

            // Direct Return: FreshVisit -> MainTabs
            initialStage is AppStage.FreshVisit && targetStage is AppStage.MainTabs -> {
                (scaleIn(initialScale = 0.97f, animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                    fadeIn(tween(185))) togetherWith
                    (slideOutVertically(
                        animationSpec = tween(195, easing = FastOutSlowInEasing),
                        targetOffsetY = { it / 7 }
                    ) + fadeOut(tween(160, easing = FastOutLinearInEasing)))
            }

            else -> fadeIn(tween(180)) togetherWith fadeOut(tween(150))
        }

        transform.targetContentZIndex = stageZIndex(targetStage)
        return transform
    }

    private fun stageZIndex(stage: AppStage): Float = when (stage) {
        AppStage.MainTabs -> 0f
        is AppStage.ClientProfile -> 1f
        is AppStage.FreshVisit -> 2f
    }

    /**
     * Gentle directional RTL-aware tab crossfade matching the capsule dock's physical direction.
     */
    fun tabTransitionSpec(
        initialTab: StudioTab,
        targetTab: StudioTab,
        reduceMotion: Boolean
    ): ContentTransform {
        if (reduceMotion) {
            return fadeIn(tween(100)) togetherWith fadeOut(tween(80))
        }
        val forward = targetTab.ordinal > initialTab.ordinal
        // In RTL Persian layout, advancing tabs moves visually leftward
        val enterOffset: (Int) -> Int = { width -> if (forward) -(width / 22) else (width / 22) }
        val exitOffset: (Int) -> Int = { width -> if (forward) (width / 26) else -(width / 26) }
        return (slideInHorizontally(
            animationSpec = tween(210, easing = FastOutSlowInEasing),
            initialOffsetX = enterOffset
        ) + fadeIn(tween(190, easing = FastOutSlowInEasing))) togetherWith
            (slideOutHorizontally(
                animationSpec = tween(170, easing = FastOutLinearInEasing),
                targetOffsetX = exitOffset
            ) + fadeOut(tween(145, easing = FastOutLinearInEasing)))
    }

    /**
     * Silky critically-damped snap spec for programmatic tab taps on HorizontalPager.
     */
    fun pagerTabSnapSpec(reduceMotion: Boolean) = if (reduceMotion) {
        tween<Float>(durationMillis = 1)
    } else {
        spring<Float>(
            dampingRatio = 0.88f,
            stiffness = 340f
        )
    }
}
