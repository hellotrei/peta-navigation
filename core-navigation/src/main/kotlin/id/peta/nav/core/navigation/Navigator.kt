package id.peta.nav.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * Deterministic Nav3 back-stack mutator shared by ViewModels and Compose navigation hosts.
 * ViewModels call [Navigator] synchronously so navigation is pure state mutation, not an effect.
 */
class Navigator(initialState: NavigationState) {
    private var state: NavigationState = initialState

    val currentRoute: NavKey
        get() = state.currentRoute

    val topLevelRoute: NavKey
        get() = state.topLevelRoute

    val rootRoute: NavKey
        get() = state.rootRoute

    val activeBackStack: List<NavKey>
        get() = state.currentStack.toList()

    fun stackFor(topLevel: NavKey): List<NavKey> =
        state.backStacks[topLevel]?.toList().orEmpty()

    /** Rebinds to the live Compose-restored [NavigationState] after configuration change. */
    fun bind(navigationState: NavigationState) {
        state = navigationState
    }

    /** Switches tabs for top-level keys; pushes onto the active stack with singleTop dedupe. */
    fun navigate(key: NavKey) {
        if (key in state.topLevelRoutes) {
            state.topLevelRoute = key
            return
        }
        val stack = state.currentStack
        if (stack.lastOrNull() == key) return
        stack.removeAll { it == key }
        stack.add(key)
    }

    /** Switches to [tabKey], or pops that tab back to its root when re-selected. */
    fun selectTab(tabKey: NavKey) {
        require(tabKey in state.topLevelRoutes) { "Route $tabKey is not a registered top-level tab" }
        if (state.topLevelRoute == tabKey) {
            val stack = state.currentStack
            if (stack.size > 1) {
                val root = stack.first()
                stack.clear()
                stack.add(root)
            }
            return
        }
        state.topLevelRoute = tabKey
    }

    /** Pops the active stack; returns to [NavigationState.homeRoute] from secondary tab roots. */
    fun goBack(): Boolean {
        val stack = state.currentStack
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            return true
        }
        val onSecondaryTabRoot = state.topLevelRoute != state.rootRoute &&
            state.topLevelRoute in state.topLevelRoutes &&
            state.homeRoute in state.backStacks
        if (onSecondaryTabRoot) {
            state.topLevelRoute = state.homeRoute
            return true
        }
        return false
    }

    /** Replaces the top entry without duplicating [key] deeper in the active stack. */
    fun replaceTop(key: NavKey) {
        if (key in state.topLevelRoutes) {
            selectTab(key)
            return
        }
        val stack = state.currentStack
        if (stack.isNotEmpty()) {
            stack.removeAt(stack.lastIndex)
        }
        stack.removeAll { it == key }
        stack.add(key)
    }

    /** Resets every stack to its root and promotes [NavigationState.homeRoute] as the new root. */
    fun clearAndNavigate(key: NavKey) {
        state.backStacks.forEach { (root, stack) ->
            stack.clear()
            stack.add(root)
        }
        state.rootRoute = state.homeRoute
        if (key == state.homeRoute || key in state.topLevelRoutes) {
            state.topLevelRoute = key
            return
        }
        state.topLevelRoute = state.homeRoute
        val homeStack = state.currentStack
        if (homeStack.lastOrNull() != key) {
            homeStack.add(key)
        }
    }

    /** Builds a deterministic synthetic back stack (e.g., from a deep link URI). */
    fun navigateWithSyntheticStack(keys: List<NavKey>) {
        if (keys.isEmpty()) return
        val first = keys.first()
        if (first in state.backStacks) {
            state.topLevelRoute = first
            val targetStack = state.currentStack
            targetStack.clear()
            targetStack.addAll(keys.distinct())
            if (first in state.topLevelRoutes) {
                state.rootRoute = state.homeRoute
            }
            return
        }
        state.rootRoute = state.homeRoute
        state.topLevelRoute = state.homeRoute
        val homeStack = state.currentStack
        homeStack.clear()
        homeStack.addAll((listOf(state.homeRoute) + keys).distinct())
    }
}
