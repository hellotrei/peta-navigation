package id.peta.nav.navigation

import id.peta.nav.feature.demo.api.DemoModeRoute
import id.peta.nav.shared.i18n.AppLocale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PetaDeepLinkParserTest {

    @Test
    fun `parses top-level and secondary deep links deterministically`() {
        assertEquals(listOf(HomeRoute), PetaDeepLinkParser.parse("peta://nav"))
        assertEquals(listOf(HomeRoute), PetaDeepLinkParser.parse("peta://nav/home"))
        assertEquals(listOf(ConnectionRoute), PetaDeepLinkParser.parse("peta://nav/connection/"))
        assertEquals(listOf(SettingsRoute), PetaDeepLinkParser.parse("peta://nav/settings"))
        assertEquals(listOf(SettingsRoute, LanguageSettingsRoute), PetaDeepLinkParser.parse("peta://nav/settings/language"))
        assertEquals(listOf(SettingsRoute, GuidanceSettingsRoute), PetaDeepLinkParser.parse("peta://nav/settings/guidance"))
        assertEquals(listOf(SettingsRoute, WatchDisplaySettingsRoute), PetaDeepLinkParser.parse("peta://nav/settings/watch-display"))
        assertEquals(listOf(SettingsRoute, ReposterSettingsRoute), PetaDeepLinkParser.parse("peta://nav/settings/reposter"))
        assertEquals(listOf(SettingsRoute, PrivacySettingsRoute), PetaDeepLinkParser.parse("peta://nav/settings/privacy"))
        assertEquals(listOf(SettingsRoute, OtaUpdatesRoute), PetaDeepLinkParser.parse("peta://nav/settings/updates"))
        assertEquals(listOf(SettingsRoute, AboutRoute), PetaDeepLinkParser.parse("peta://nav/settings/about"))
        assertEquals(listOf(HomeRoute, DiagnosticsRoute), PetaDeepLinkParser.parse("peta://nav/diagnostics"))
        assertEquals(listOf(HomeRoute, TripStartRoute), PetaDeepLinkParser.parse("peta://nav/trip/start"))
        assertEquals(listOf(ConnectionRoute, RecoveryStatusRoute), PetaDeepLinkParser.parse("peta://nav/recovery"))
        assertEquals(listOf(ConnectionRoute, IllustratedGuideRoute), PetaDeepLinkParser.parse("peta://nav/guide"))
        assertEquals(listOf(SettingsRoute, PaywallRoute), PetaDeepLinkParser.parse("peta://nav/paywall"))
    }

    @Test
    fun `parses nested watch-display deep links and walks synthetic stack back cleanly`() {
        val cases = mapOf(
            "peta://nav/settings/watch-display/text-color" to TextColorSettingsRoute,
            "peta://nav/settings/watch-display/screen-info" to ScreenInfoSettingsRoute,
            "peta://nav/settings/watch-display/map-mode" to MapModeSettingsRoute,
            "peta://nav/settings/watch-display/preview" to FullWatchPreviewRoute,
        )
        cases.forEach { (uri, leaf) ->
            val stack = PetaDeepLinkParser.parse(uri)
            assertEquals(listOf(SettingsRoute, WatchDisplaySettingsRoute, leaf), stack)

            val navigator = testNavigator(startRoute = WelcomeRoute)
            navigator.navigateWithSyntheticStack(stack.orEmpty())
            assertEquals(leaf, navigator.currentRoute)
            assertTrue(navigator.goBack())
            assertEquals(WatchDisplaySettingsRoute, navigator.currentRoute)
            assertTrue(navigator.goBack())
            assertEquals(SettingsRoute, navigator.currentRoute)
            assertTrue(navigator.goBack())
            assertEquals(HomeRoute, navigator.currentRoute)
        }
    }

    @Test
    fun `demo deep link reads locale query param and defaults to ID`() {
        assertEquals(
            listOf(HomeRoute, DemoModeRoute(AppLocale.EN.name)),
            PetaDeepLinkParser.parse("peta://nav/demo?locale=en"),
        )
        assertEquals(
            listOf(HomeRoute, DemoModeRoute(AppLocale.ID.name)),
            PetaDeepLinkParser.parse("peta://nav/demo?locale=id"),
        )
        assertEquals(
            listOf(HomeRoute, DemoModeRoute(AppLocale.ID.name)),
            PetaDeepLinkParser.parse("peta://nav/demo"),
        )
    }

    @Test
    fun `rejects invalid or unknown deep links`() {
        assertNull(PetaDeepLinkParser.parse(null))
        assertNull(PetaDeepLinkParser.parse(""))
        assertNull(PetaDeepLinkParser.parse("https://example.com/nav/home"))
        assertNull(PetaDeepLinkParser.parse("peta://navigating/home"))
        assertNull(PetaDeepLinkParser.parse("peta://nav/unknown"))
    }
}
