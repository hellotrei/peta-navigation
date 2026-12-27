package id.peta.nav.core.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationStateTest {
    private data object Welcome : NavKey
    private data object Home : NavKey
    private data object Connection : NavKey
    private data object Settings : NavKey
    private data object Diagnostics : NavKey

    private class ProbeViewModel : ViewModel() {
        var cleared: Boolean = false
            private set

        override fun onCleared() {
            cleared = true
            super.onCleared()
        }
    }

    @Test
    fun `inMemory registers distinct mutable stacks for each root without aliasing`() {
        val tabs = linkedSetOf<NavKey>(Home, Connection, Settings)
        val state = NavigationState.inMemory(startRoute = Welcome, homeRoute = Home, topLevelRoutes = tabs)

        assertEquals(setOf<NavKey>(Home, Connection, Settings, Welcome), state.backStacks.keys)
        state.backStacks[Home]?.add(Diagnostics)
        state.backStacks[Settings]?.add(Diagnostics)

        assertEquals(listOf<NavKey>(Home, Diagnostics), state.backStacks[Home]?.toList())
        assertEquals(listOf<NavKey>(Settings, Diagnostics), state.backStacks[Settings]?.toList())
        assertEquals(listOf<NavKey>(Connection), state.backStacks[Connection]?.toList())
        assertEquals(listOf<NavKey>(Welcome), state.backStacks[Welcome]?.toList())
    }

    @Test
    fun `currentRoute tracks last entry of active top-level stack`() {
        val tabs = linkedSetOf<NavKey>(Home, Connection, Settings)
        val state = NavigationState.inMemory(startRoute = Home, homeRoute = Home, topLevelRoutes = tabs)
        val nav = Navigator(state)

        nav.navigate(Diagnostics)
        assertEquals(Diagnostics, state.currentRoute)
        nav.selectTab(Connection)
        assertEquals(Connection, state.currentRoute)
        nav.selectTab(Home)
        assertEquals(Diagnostics, state.currentRoute)
    }

    @Test
    fun `tab switch keeps tab ViewModelStore alive while popped entry store clears`() {
        val tabs = linkedSetOf<NavKey>(Home, Connection, Settings)
        val nav = Navigator(NavigationState.inMemory(startRoute = Home, homeRoute = Home, topLevelRoutes = tabs))
        val stores = mapOf(
            Home to ViewModelStore(),
            Settings to ViewModelStore(),
        )
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ProbeViewModel() as T
        }
        val homeVm = ViewModelProvider(stores.getValue(Home), factory)[ProbeViewModel::class.java]
        val settingsDetailStore = ViewModelStore()
        val settingsDetailVm = ViewModelProvider(settingsDetailStore, factory)[ProbeViewModel::class.java]

        nav.selectTab(Settings)
        nav.navigate(Diagnostics)
        nav.selectTab(Home)
        assertFalse(homeVm.cleared)
        assertFalse(settingsDetailVm.cleared)

        nav.selectTab(Settings)
        assertTrue(nav.goBack())
        settingsDetailStore.clear()
        assertTrue(settingsDetailVm.cleared)
        assertFalse(homeVm.cleared)

        stores.values.forEach { it.clear() }
        assertTrue(homeVm.cleared)
    }
}
