package id.peta.nav.wear

import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.WatchHudStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WearHudStateTest {

    @Test
    fun navigatingStateFormatsDistanceStreetAndEta() {
        val state = WearHudUiState.placeholder(phase = WearHudPhase.NAVIGATING)

        assertEquals(ManeuverCode.TURN_LEFT, state.maneuver)
        assertEquals("150 m", state.distanceText)
        assertEquals("Jl. Jend. Sudirman", state.streetName)
        assertEquals("7 mnt · 2,4 km", state.etaText)
        assertTrue(state.hasRoute)
        assertTrue(state.showsStop)
    }

    @Test
    fun arrivedStateDropsEtaAndStopControl() {
        val state = WearHudUiState.from(SampleNav, WearHudPhase.ARRIVED)

        assertEquals(ManeuverCode.ARRIVED, state.maneuver)
        assertEquals("Tiba", state.distanceText)
        assertEquals("", state.etaText)
        assertTrue(state.hasRoute)
        assertFalse(state.showsStop)
    }

    @Test
    fun waitingStateCarriesNoRouteLabels() {
        val state = WearHudUiState.placeholder(phase = WearHudPhase.WAITING)

        assertFalse(state.hasRoute)
        assertFalse(state.showsStop)
        assertEquals("", state.distanceText)
        assertEquals("", state.streetName)
        assertEquals("", state.etaText)
    }

    @Test
    fun ambientFlagSurvivesPhaseConversion() {
        val state = WearHudUiState.placeholder(phase = WearHudPhase.NAVIGATING, ambient = true)

        assertTrue(state.ambient)
        assertEquals(WearHudPhase.NAVIGATING, state.phase)
    }

    @Test
    fun stopNavigationReducerClearsRouteAndEmitsWatchCommand() {
        val state = WearHudUiState.placeholder(phase = WearHudPhase.NAVIGATING)

        val next = state.reduce(WearHudUiAction.StopNavigation)
        assertEquals(WearHudPhase.WAITING, next.phase)
        assertEquals("", next.distanceText)
        assertEquals("", next.streetName)
        assertEquals("", next.etaText)

        assertEquals(
            WearHudUiEvent.SendWatchCommand(WearWatchCommand.STOP_NAVIGATION),
            WearHudUiAction.StopNavigation.toEvent(),
        )
    }

    @Test
    fun distanceFormatterSwitchesToKilometresAtThousandMeters() {
        assertEquals("150 m", formatHudDistance(150u, AppLocale.ID))
        assertEquals("1,0 km", formatHudDistance(1000u, AppLocale.ID))
        assertEquals("2.4 km", formatHudDistance(2400u, AppLocale.EN))
    }

    @Test
    fun hudStyleSurvivesPhaseAndAmbientConversion() {
        WatchHudStyle.entries.forEach { style ->
            val active = WearHudUiState.placeholder(phase = WearHudPhase.NAVIGATING, hudStyle = style)
            val ambient = WearHudUiState.from(SampleNav, WearHudPhase.NAVIGATING, ambient = true, hudStyle = style)
            assertEquals(style, active.hudStyle)
            assertEquals(style, ambient.hudStyle)
            assertTrue(ambient.ambient)
        }
    }
}
