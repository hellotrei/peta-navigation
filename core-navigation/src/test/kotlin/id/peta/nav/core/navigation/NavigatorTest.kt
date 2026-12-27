package id.peta.nav.core.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigatorTest {
    private data object Welcome : NavKey
    private data object Home : NavKey
    private data object Connection : NavKey
    private data object Settings : NavKey
    private data object Diagnostics : NavKey
    private data object ActiveTrip : NavKey
    private data object ArrivalSummary : NavKey
    private data class Detail(val id: String) : NavKey

    private val tabs: Set<NavKey> = linkedSetOf(Home, Connection, Settings)

    private fun navigator(start: NavKey = Home): Navigator =
        Navigator(NavigationState.inMemory(startRoute = start, homeRoute = Home, topLevelRoutes = tabs))

    @Test
    fun `navigate pushes with singleTop dedupe and moves earlier duplicate to top`() {
        val nav = navigator()
        nav.navigate(Diagnostics)
        nav.navigate(Diagnostics)
        assertEquals(listOf(Home, Diagnostics), nav.activeBackStack)

        nav.navigate(Detail("1"))
        nav.navigate(Diagnostics)
        assertEquals(listOf(Home, Detail("1"), Diagnostics), nav.activeBackStack)
    }

    @Test
    fun `goBack pops active stack and protects root`() {
        val nav = navigator()
        nav.navigate(Diagnostics)
        assertTrue(nav.goBack())
        assertEquals(Home, nav.currentRoute)
        assertFalse(nav.goBack())
        assertEquals(listOf(Home), nav.activeBackStack)
    }

    @Test
    fun `clearAndNavigate promotes home as root so back cannot return to onboarding`() {
        val nav = navigator(start = Welcome)
        nav.navigate(Detail("pairing"))
        nav.clearAndNavigate(Home)

        assertEquals(Home, nav.currentRoute)
        assertEquals(Home, nav.rootRoute)
        assertEquals(listOf(Welcome), nav.stackFor(Welcome))
        assertFalse(nav.goBack())
        assertEquals(Home, nav.currentRoute)
    }

    @Test
    fun `replaceTop swaps ActiveTrip for ArrivalSummary cleanly`() {
        val nav = navigator()
        nav.navigate(ActiveTrip)
        nav.replaceTop(ArrivalSummary)

        assertEquals(listOf(Home, ArrivalSummary), nav.activeBackStack)
        assertTrue(nav.goBack())
        assertEquals(Home, nav.currentRoute)
    }

    @Test
    fun `multi-backstack preserves independent stacks and reselect pops tab to root`() {
        val nav = navigator()
        nav.navigate(Diagnostics)
        nav.selectTab(Settings)
        nav.navigate(Detail("display"))

        assertEquals(listOf(Home, Diagnostics), nav.stackFor(Home))
        assertEquals(listOf(Settings, Detail("display")), nav.stackFor(Settings))

        nav.selectTab(Home)
        assertEquals(Diagnostics, nav.currentRoute)

        nav.selectTab(Settings)
        assertEquals(Detail("display"), nav.currentRoute)

        nav.selectTab(Settings)
        assertEquals(listOf(Settings), nav.stackFor(Settings))

        assertTrue(nav.goBack())
        assertEquals(Home, nav.topLevelRoute)
    }

    @Test
    fun `navigateWithSyntheticStack supports tab-rooted and non-tab-rooted deep links`() {
        val nav = navigator(start = Welcome)
        nav.navigateWithSyntheticStack(listOf(Settings, Detail("language")))
        assertEquals(Settings, nav.topLevelRoute)
        assertEquals(Home, nav.rootRoute)
        assertEquals(listOf(Settings, Detail("language")), nav.activeBackStack)
        assertTrue(nav.goBack())
        assertEquals(Settings, nav.currentRoute)
        assertTrue(nav.goBack())
        assertEquals(Home, nav.currentRoute)

        nav.navigateWithSyntheticStack(listOf(Diagnostics, Detail("fix")))
        assertEquals(Home, nav.topLevelRoute)
        assertEquals(listOf(Home, Diagnostics, Detail("fix")), nav.activeBackStack)
    }

    @Test
    fun `bind reattaches navigator to restored state after configuration change`() {
        val nav = navigator()
        nav.navigate(Diagnostics)

        val restored = NavigationState.inMemory(startRoute = Home, homeRoute = Home, topLevelRoutes = tabs)
        nav.bind(restored)
        nav.navigate(Detail("after-rotate"))

        assertEquals(listOf(Home, Detail("after-rotate")), restored.currentStack)
    }
}
