package id.peta.nav.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay

/** Consistent, snappy Dark OLED motion specs shared by [NavDisplay] and route metadata. */
object PetaNavTransitions {
    const val TAB_FADE_MS = 180
    const val PUSH_MS = 240
    const val BAR_ENTER_MS = 160
    const val BAR_EXIT_MS = 120
    private const val SLIDE_ENTER_DIVISOR = 6
    private const val SLIDE_EXIT_DIVISOR = 12
    private const val MODAL_OFFSET_DIVISOR = 4
    private const val EXIT_DIM_ALPHA = 0.85f

    val forwardSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        pushTransform()
    }

    val popSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        popTransform()
    }

    val predictivePopSpec: AnimatedContentTransitionScope<Scene<NavKey>>.(Int) -> ContentTransform = { _ ->
        popTransform()
    }

    /** Short crossfade metadata for top-level bottom bar tab roots. */
    fun tabMetadata(): Map<String, Any> =
        NavDisplay.transitionSpec { fadeTransform() } +
            NavDisplay.popTransitionSpec { fadeTransform() } +
            NavDisplay.predictivePopTransitionSpec { _ -> fadeTransform() }

    /** Vertical sheet-like motion metadata for modal, demo, disclosure, and paywall routes. */
    fun modalMetadata(): Map<String, Any> =
        NavDisplay.transitionSpec { modalEnterTransform() } +
            NavDisplay.popTransitionSpec { modalExitTransform() } +
            NavDisplay.predictivePopTransitionSpec { _ -> modalExitTransform() }

    private fun pushTransform(): ContentTransform =
        (slideInHorizontally(tween(PUSH_MS, easing = FastOutSlowInEasing)) { it / SLIDE_ENTER_DIVISOR } +
            fadeIn(tween(PUSH_MS, easing = FastOutSlowInEasing))) togetherWith
            (slideOutHorizontally(tween(PUSH_MS, easing = FastOutSlowInEasing)) { -it / SLIDE_EXIT_DIVISOR } +
                fadeOut(tween(PUSH_MS), targetAlpha = EXIT_DIM_ALPHA))

    private fun popTransform(): ContentTransform =
        (slideInHorizontally(tween(PUSH_MS, easing = FastOutSlowInEasing)) { -it / SLIDE_EXIT_DIVISOR } +
            fadeIn(tween(PUSH_MS), initialAlpha = EXIT_DIM_ALPHA)) togetherWith
            (slideOutHorizontally(tween(PUSH_MS, easing = FastOutSlowInEasing)) { it / SLIDE_ENTER_DIVISOR } +
                fadeOut(tween(PUSH_MS, easing = FastOutSlowInEasing)))

    private fun fadeTransform(): ContentTransform =
        fadeIn(tween(TAB_FADE_MS)) togetherWith fadeOut(tween(TAB_FADE_MS))

    private fun modalEnterTransform(): ContentTransform =
        (slideInVertically(tween(PUSH_MS, easing = FastOutSlowInEasing)) { it / MODAL_OFFSET_DIVISOR } +
            fadeIn(tween(PUSH_MS, easing = FastOutSlowInEasing))) togetherWith
            fadeOut(tween(TAB_FADE_MS), targetAlpha = EXIT_DIM_ALPHA)

    private fun modalExitTransform(): ContentTransform =
        fadeIn(tween(TAB_FADE_MS), initialAlpha = EXIT_DIM_ALPHA) togetherWith
            (slideOutVertically(tween(PUSH_MS, easing = FastOutSlowInEasing)) { it / MODAL_OFFSET_DIVISOR } +
                fadeOut(tween(PUSH_MS, easing = FastOutSlowInEasing)))
}
