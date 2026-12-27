package id.peta.nav.navigation

import id.peta.nav.core.navigation.PetaNavTransitions
import id.peta.nav.core.ui.component.PetaTab
import id.peta.nav.feature.demo.api.DemoModeRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PetaRoutesTest {

    @Test
    fun `first launch starts at welcome route`() {
        assertEquals(WelcomeRoute, PetaRoutes.startDestination(hasPairedWatch = false))
    }

    @Test
    fun `paired watch starts at home route`() {
        assertEquals(HomeRoute, PetaRoutes.startDestination(hasPairedWatch = true))
    }

    @Test
    fun `bottom nav shows only on top level tabs`() {
        assertEquals(PetaTab.HOME, PetaRoutes.topLevelTab(HomeRoute))
        assertEquals(PetaTab.CONNECTION, PetaRoutes.topLevelTab(ConnectionRoute))
        assertEquals(PetaTab.SETTINGS, PetaRoutes.topLevelTab(SettingsRoute))
        assertEquals(setOf(HomeRoute, ConnectionRoute, SettingsRoute), PetaRoutes.topLevelRoutes)
    }

    @Test
    fun `bottom nav hides on secondary and onboarding routes`() {
        val hiddenRoutes = listOf(
            WelcomeRoute,
            NearbyWatchesRoute,
            WatchBrandRoute,
            DisclosureRoute,
            OemWizardRoute,
            DiagnosticsRoute,
            PocketTestRoute,
            TripStartRoute,
            ActiveTripRoute,
            ArrivalSummaryRoute,
            PaywallRoute,
            GuidanceSettingsRoute,
            WatchDisplaySettingsRoute,
            ReposterSettingsRoute,
            LanguageSettingsRoute,
            PrivacySettingsRoute,
            OtaUpdatesRoute,
            AboutRoute,
            DemoModeRoute(),
            TextColorSettingsRoute,
            ScreenInfoSettingsRoute,
            MapModeSettingsRoute,
            IllustratedGuideRoute,
            RecoveryStatusRoute,
            FullWatchPreviewRoute,
            null,
        )
        hiddenRoutes.forEach { route -> assertNull("tab should hide for $route", PetaRoutes.topLevelTab(route)) }
    }

    @Test
    fun `tab routes round trip through top level predicate`() {
        PetaTab.entries.forEach { tab ->
            assertEquals(tab, PetaRoutes.topLevelTab(PetaRoutes.routeForTab(tab)))
        }
    }

    @Test
    fun `mirroring destination requires disclosure when notification access is off`() {
        assertEquals(
            DisclosureRoute,
            PetaRoutes.mirroringDestination(notificationAccess = false, hasActiveTrip = false),
        )
        assertEquals(
            DisclosureRoute,
            PetaRoutes.mirroringDestination(notificationAccess = false, hasActiveTrip = true),
        )
    }

    @Test
    fun `mirroring destination opens active trip only when a trip is active`() {
        assertEquals(
            ActiveTripRoute,
            PetaRoutes.mirroringDestination(notificationAccess = true, hasActiveTrip = true),
        )
        assertEquals(
            TripStartRoute,
            PetaRoutes.mirroringDestination(notificationAccess = true, hasActiveTrip = false),
        )
    }

    @Test
    fun `nav transition durations stay snappy and ordered`() {
        assertEquals(true, PetaNavTransitions.TAB_FADE_MS in 120..220)
        assertEquals(true, PetaNavTransitions.PUSH_MS in 180..300)
        assertEquals(true, PetaNavTransitions.BAR_EXIT_MS <= PetaNavTransitions.BAR_ENTER_MS)
    }
}
