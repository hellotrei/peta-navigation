package id.peta.nav.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator

/**
 * Single source of truth for Nav3 navigation state across single or multi-backstack hosts.
 * Backed by [rememberNavBackStack] in Compose (rotation + process death safe) and
 * [mutableStateListOf] in [inMemory] for pure JVM unit tests.
 */
@Stable
class NavigationState(
    val startRoute: NavKey,
    val homeRoute: NavKey,
    val topLevelRoutes: Set<NavKey>,
    private val topLevelRouteState: MutableState<NavKey>,
    private val rootRouteState: MutableState<NavKey>,
    val backStacks: Map<NavKey, MutableList<NavKey>>,
) {
    /** Active root route; promoted to [homeRoute] after [Navigator.clearAndNavigate]. */
    var rootRoute: NavKey
        get() = rootRouteState.value
        set(value) {
            rootRouteState.value = value
        }

    var topLevelRoute: NavKey
        get() = topLevelRouteState.value
        set(value) {
            topLevelRouteState.value = value
        }

    val currentStack: MutableList<NavKey>
        get() = backStacks[topLevelRoute]
            ?: error("No back stack registered for top-level route: $topLevelRoute")

    val currentRoute: NavKey
        get() = currentStack.lastOrNull() ?: topLevelRoute

    companion object {
        /** Pure JVM factory for unit tests (no Compose runtime or Robolectric required). */
        fun inMemory(
            startRoute: NavKey,
            homeRoute: NavKey = startRoute,
            topLevelRoutes: Set<NavKey> = linkedSetOf(homeRoute),
        ): NavigationState {
            val roots = linkedSetOf<NavKey>().apply {
                add(homeRoute)
                addAll(topLevelRoutes)
                add(startRoute)
            }
            val stacks = LinkedHashMap<NavKey, MutableList<NavKey>>(roots.size)
            roots.forEach { root -> stacks[root] = mutableStateListOf(root) }
            return NavigationState(
                startRoute = startRoute,
                homeRoute = homeRoute,
                topLevelRoutes = topLevelRoutes,
                topLevelRouteState = mutableStateOf(startRoute),
                rootRouteState = mutableStateOf(startRoute),
                backStacks = stacks,
            )
        }
    }
}

/** Creates a config-change and process-death safe [NavigationState] with one stack per root. */
@Composable
fun rememberNavigationState(
    startRoute: NavKey,
    homeRoute: NavKey,
    topLevelRoutes: Set<NavKey>,
): NavigationState {
    val roots = remember(startRoute, homeRoute, topLevelRoutes) {
        linkedSetOf<NavKey>().apply {
            add(homeRoute)
            addAll(topLevelRoutes)
            add(startRoute)
        }
    }
    val topLevelHolder = rememberNavBackStack(startRoute)
    val rootHolder = rememberNavBackStack(startRoute)
    val stacks = LinkedHashMap<NavKey, MutableList<NavKey>>(roots.size)
    roots.forEach { root ->
        stacks[root] = rememberNavBackStack(root)
    }
    return remember(startRoute, homeRoute, topLevelRoutes, topLevelHolder, rootHolder) {
        NavigationState(
            startRoute = startRoute,
            homeRoute = homeRoute,
            topLevelRoutes = topLevelRoutes,
            topLevelRouteState = topLevelHolder.asSingleElementState(startRoute),
            rootRouteState = rootHolder.asSingleElementState(startRoute),
            backStacks = stacks,
        )
    }
}

/**
 * Decorates EVERY stack unconditionally so switching tabs never triggers `ViewModel.onCleared()`
 * or discards `rememberSaveable` scroll state. Each entry receives a root-scoped `contentKey`
 * so the same destination key pushed under two different tabs never collides.
 */
@Composable
fun NavigationState.toDecoratedEntries(
    entryProvider: (NavKey) -> NavEntry<NavKey>,
    extraDecorators: List<NavEntryDecorator<NavKey>> = emptyList(),
): List<NavEntry<NavKey>> {
    val decorators = buildList<NavEntryDecorator<NavKey>> {
        add(rememberSaveableStateHolderNavEntryDecorator())
        add(rememberViewModelStoreNavEntryDecorator())
        add(rememberResultEventBusNavEntryDecorator())
        addAll(extraDecorators)
    }
    val decoratedByRoot = LinkedHashMap<NavKey, List<NavEntry<NavKey>>>(backStacks.size)
    backStacks.forEach { (root, stack) ->
        val scopedProvider = remember(root, entryProvider) {
            { key: NavKey ->
                val base = entryProvider(key)
                NavEntry(
                    key = key,
                    contentKey = "${root::class.java.name}:${base.contentKey}",
                    metadata = base.metadata,
                ) {
                    base.Content()
                }
            }
        }
        decoratedByRoot[root] = rememberDecoratedNavEntries(
            backStack = stack,
            entryDecorators = decorators,
            entryProvider = scopedProvider,
        )
    }

    val activeEntries = decoratedByRoot[topLevelRoute].orEmpty()
    if (topLevelRoute == homeRoute || topLevelRoute !in topLevelRoutes) {
        return activeEntries
    }
    // Keep only Home's root underneath secondary tabs to preserve predictive-back preview
    // without exposing Home's secondary destinations (prevents duplicate-route conflicts).
    val homeRootEntry = decoratedByRoot[homeRoute]?.firstOrNull()
    return if (homeRootEntry != null) listOf(homeRootEntry) + activeEntries else activeEntries
}

private fun NavBackStack<NavKey>.asSingleElementState(default: NavKey): MutableState<NavKey> =
    object : MutableState<NavKey> {
        override var value: NavKey
            get() = lastOrNull() ?: default
            set(newValue) {
                if (isEmpty()) {
                    add(newValue)
                } else if (lastOrNull() != newValue || size != 1) {
                    clear()
                    add(newValue)
                }
            }

        override fun component1(): NavKey = value

        override fun component2(): (NavKey) -> Unit = { value = it }
    }
