package id.peta.nav.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import id.peta.nav.core.ui.component.PetaTab

/** Consistent, snappy Dark OLED motion specs shared by [PetaNavGraph]. */
object PetaNavTransitions {
    const val TAB_FADE_MS = 180
    const val PUSH_MS = 240
    const val BAR_ENTER_MS = 160
    const val BAR_EXIT_MS = 120
    private const val SLIDE_ENTER_DIVISOR = 6
    private const val SLIDE_EXIT_DIVISOR = 12
    private const val EXIT_DIM_ALPHA = 0.85f

    fun isTabSwitch(from: NavDestination?, to: NavDestination?): Boolean =
        from.isTopLevelTab() && to.isTopLevelTab()

    fun enter(scope: AnimatedContentTransitionScope<NavBackStackEntry>): EnterTransition =
        if (isTabSwitch(scope.initialState.destination, scope.targetState.destination)) {
            androidx.compose.animation.fadeIn(tween(TAB_FADE_MS))
        } else {
            scope.slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(PUSH_MS, easing = FastOutSlowInEasing),
                initialOffset = { it / SLIDE_ENTER_DIVISOR },
            ) + androidx.compose.animation.fadeIn(tween(PUSH_MS, easing = FastOutSlowInEasing))
        }

    fun exit(scope: AnimatedContentTransitionScope<NavBackStackEntry>): ExitTransition =
        if (isTabSwitch(scope.initialState.destination, scope.targetState.destination)) {
            androidx.compose.animation.fadeOut(tween(TAB_FADE_MS))
        } else {
            scope.slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(PUSH_MS, easing = FastOutSlowInEasing),
                targetOffset = { it / SLIDE_EXIT_DIVISOR },
            ) + androidx.compose.animation.fadeOut(tween(PUSH_MS), targetAlpha = EXIT_DIM_ALPHA)
        }

    fun popEnter(scope: AnimatedContentTransitionScope<NavBackStackEntry>): EnterTransition =
        if (isTabSwitch(scope.initialState.destination, scope.targetState.destination)) {
            androidx.compose.animation.fadeIn(tween(TAB_FADE_MS))
        } else {
            scope.slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(PUSH_MS, easing = FastOutSlowInEasing),
                initialOffset = { it / SLIDE_EXIT_DIVISOR },
            ) + androidx.compose.animation.fadeIn(tween(PUSH_MS), initialAlpha = EXIT_DIM_ALPHA)
        }

    fun popExit(scope: AnimatedContentTransitionScope<NavBackStackEntry>): ExitTransition =
        if (isTabSwitch(scope.initialState.destination, scope.targetState.destination)) {
            androidx.compose.animation.fadeOut(tween(TAB_FADE_MS))
        } else {
            scope.slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(PUSH_MS, easing = FastOutSlowInEasing),
                targetOffset = { it / SLIDE_ENTER_DIVISOR },
            ) + androidx.compose.animation.fadeOut(tween(PUSH_MS, easing = FastOutSlowInEasing))
        }
}

private fun NavDestination?.isTopLevelTab(): Boolean = this != null && (
    hasRoute<HomeRoute>() || hasRoute<ConnectionRoute>() || hasRoute<SettingsRoute>()
)

/** Prevents duplicate copies of the same route on rapid double-taps. */
internal fun NavController.navigateSingleTop(route: Any) {
    navigate(route) {
        launchSingleTop = true
    }
}

/** Switches between top-level tabs while preserving each tab's state. */
internal fun NavController.navigateToTab(tab: PetaTab) {
    navigate(PetaRoutes.routeForTab(tab)) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Resets the entire back stack onto [HomeRoute], even after first-launch onboarding. */
internal fun NavController.resetToHome() {
    navigate(HomeRoute) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/** Guards against popping past the root destination on rapid double-back taps. */
internal fun NavController.safePopBackStack() {
    if (previousBackStackEntry != null) {
        popBackStack()
    }
}
