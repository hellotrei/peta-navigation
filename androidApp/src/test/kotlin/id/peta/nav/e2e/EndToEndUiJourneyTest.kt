package id.peta.nav.e2e

import id.peta.nav.core.platform.OemManufacturer
import id.peta.nav.data.DemoRouteCatalog
import id.peta.nav.data.UiSessionStore
import id.peta.nav.feature.connection.ConnectionUiAction
import id.peta.nav.feature.connection.ConnectionUiEvent
import id.peta.nav.feature.connection.ConnectionViewModel
import id.peta.nav.feature.demo.DemoModeUiAction
import id.peta.nav.feature.demo.DemoModeUiEvent
import id.peta.nav.feature.demo.DemoModeViewModel
import id.peta.nav.feature.diagnostics.DiagnosticsId
import id.peta.nav.feature.diagnostics.DiagnosticsUiAction
import id.peta.nav.feature.diagnostics.DiagnosticsViewModel
import id.peta.nav.feature.disclosure.DisclosureUiAction
import id.peta.nav.feature.disclosure.DisclosureUiEvent
import id.peta.nav.feature.disclosure.DisclosureViewModel
import id.peta.nav.feature.home.HomeUiAction
import id.peta.nav.feature.home.HomeUiEvent
import id.peta.nav.feature.home.HomeViewModel
import id.peta.nav.feature.oemwizard.OemWizardContent
import id.peta.nav.feature.oemwizard.OemWizardUiAction
import id.peta.nav.feature.oemwizard.OemWizardUiEvent
import id.peta.nav.feature.oemwizard.OemWizardViewModel
import id.peta.nav.feature.onboarding.WatchBrandUiAction
import id.peta.nav.feature.onboarding.WatchBrandUiEvent
import id.peta.nav.feature.onboarding.WatchBrandViewModel
import id.peta.nav.feature.pairing.NearbyWatchesUiAction
import id.peta.nav.feature.pairing.NearbyWatchesUiEvent
import id.peta.nav.feature.pairing.NearbyWatchesViewModel
import id.peta.nav.feature.pockettest.PocketLockTestViewModel
import id.peta.nav.feature.pockettest.PocketTestPhase
import id.peta.nav.feature.pockettest.PocketTestUiAction
import id.peta.nav.feature.pockettest.PocketTestUiEvent
import id.peta.nav.feature.settings.SettingsRowId
import id.peta.nav.feature.settings.SettingsUiAction
import id.peta.nav.feature.settings.SettingsUiEvent
import id.peta.nav.feature.settings.SettingsViewModel
import id.peta.nav.feature.trip.ActiveTripUiAction
import id.peta.nav.feature.trip.ActiveTripUiEvent
import id.peta.nav.feature.trip.ActiveTripViewModel
import id.peta.nav.feature.trip.ArrivalSummaryUiAction
import id.peta.nav.feature.trip.ArrivalSummaryUiEvent
import id.peta.nav.feature.trip.ArrivalSummaryViewModel
import id.peta.nav.feature.trip.ReconnectBackoff
import id.peta.nav.feature.trip.TripStartUiAction
import id.peta.nav.feature.trip.TripStartUiEvent
import id.peta.nav.feature.trip.TripStartViewModel
import id.peta.nav.feature.trip.VehicleMode
import id.peta.nav.feature.welcome.WelcomeUiAction
import id.peta.nav.feature.welcome.WelcomeUiEvent
import id.peta.nav.feature.welcome.WelcomeViewModel
import id.peta.nav.shared.engine.NavGateState
import id.peta.nav.shared.engine.StoppedBy
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.model.WatchBrand
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EndToEndUiJourneyTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var clock: FakeClock
    private lateinit var logger: FakeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var stateMachine: WatchSessionStateMachine

    private val dispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher get() = testDispatcher
        override val io: CoroutineDispatcher get() = testDispatcher
        override val default: CoroutineDispatcher get() = testDispatcher
    }

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        clock = FakeClock()
        logger = FakeLogger()
        sessionStore = UiSessionStore(clock = clock, logger = logger)
        stateMachine = WatchSessionStateMachine()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun TestScope.mirrorToHome(): HomeViewModel {
        val welcome = WelcomeViewModel(dispatchers, logger, sessionStore)
        assertEquals(AppLocale.ID, welcome.uiState.value.locale)
        welcome.onAction(WelcomeUiAction.ConnectWatch)
        advanceUntilIdle()
        assertEquals(WelcomeUiEvent.OpenNearbyWatches, welcome.events.first())

        val brand = WatchBrandViewModel(dispatchers, logger, sessionStore)
        brand.onAction(WatchBrandUiAction.SelectBrand(WatchBrand.WEAR_OS))
        advanceUntilIdle()
        assertEquals(WatchBrandUiEvent.OpenNearbyWatches, brand.events.first())
        assertEquals(WatchBrand.WEAR_OS, sessionStore.state.value.selectedBrand)

        val pairing = NearbyWatchesViewModel(dispatchers, clock, logger, sessionStore, stateMachine)
        pairing.onAction(NearbyWatchesUiAction.SelectWatch("watch-wear"))
        advanceUntilIdle()
        assertEquals(NearbyWatchesUiEvent.OpenDisclosure, pairing.events.first())
        assertTrue(sessionStore.state.value.readiness.watchLinked)
        assertEquals(WatchSessionState.READY, stateMachine.current().state)

        val disclosure = DisclosureViewModel(dispatchers, logger, sessionStore)
        disclosure.onAction(DisclosureUiAction.Accept)
        advanceUntilIdle()
        assertEquals(DisclosureUiEvent.OpenConnection, disclosure.events.first())
        assertTrue(sessionStore.state.value.readiness.notificationAccess)

        val connection = ConnectionViewModel(dispatchers, clock, logger, sessionStore)
        advanceUntilIdle()
        assertTrue(connection.uiState.value.watchReady)
        assertFalse(connection.uiState.value.phoneReady)
        connection.onAction(ConnectionUiAction.OpenOemWizard)
        advanceUntilIdle()
        assertEquals(ConnectionUiEvent.OpenOemWizard, connection.events.first())

        val oem = OemWizardViewModel(dispatchers, logger, sessionStore, OemManufacturer.XIAOMI)
        repeat(OemWizardContent.STEP_COUNT) { step -> oem.onAction(OemWizardUiAction.ToggleStep(step)) }
        advanceUntilIdle()
        assertEquals(OemWizardUiEvent.Completed, oem.events.first())
        assertTrue(oem.uiState.value.completed)
        assertTrue(sessionStore.state.value.readiness.batteryUnrestricted)
        assertTrue(connection.uiState.value.phoneReady)

        val pocket = PocketLockTestViewModel(dispatchers, clock, logger, sessionStore)
        pocket.onAction(PocketTestUiAction.StartTest)
        advanceUntilIdle()
        assertEquals(PocketTestPhase.PASSED, pocket.uiState.value.phase)
        assertTrue(sessionStore.state.value.readiness.pocketTestPassed)
        pocket.onAction(PocketTestUiAction.Finish)
        advanceUntilIdle()
        assertEquals(PocketTestUiEvent.OpenHome, pocket.events.first())

        val home = HomeViewModel(dispatchers, logger, sessionStore)
        advanceUntilIdle()
        return home
    }

    @Test
    fun `mirroring journey runs welcome to arrival summary with diagnostics climbing to 6 of 6`() = runTest {
        val home = mirrorToHome()
        assertEquals(3, home.uiState.value.diagReadyCount)
        assertEquals(6, home.uiState.value.diagTotalCount)
        assertFalse(home.uiState.value.allReady)
        home.onAction(HomeUiAction.StartTrip)
        advanceUntilIdle()
        assertEquals(HomeUiEvent.OpenTripStart, home.events.first())

        val diagnostics = DiagnosticsViewModel(dispatchers, clock, logger, sessionStore)
        advanceUntilIdle()
        assertEquals(3, diagnostics.uiState.value.readyCount)
        listOf(DiagnosticsId.MAPS_CHANNEL, DiagnosticsId.APP_NOT_PAUSED, DiagnosticsId.LIVE_UPDATES)
            .forEach { diagnostics.onAction(DiagnosticsUiAction.FixRow(it)) }
        advanceUntilIdle()
        assertEquals(6, diagnostics.uiState.value.readyCount)
        assertEquals(6, home.uiState.value.diagReadyCount)
        assertTrue(home.uiState.value.allReady)

        val tripStart = TripStartViewModel(dispatchers, clock, logger, sessionStore, stateMachine)
        tripStart.onAction(TripStartUiAction.SelectMode(VehicleMode.CAR))
        tripStart.onAction(TripStartUiAction.StartRoute(DemoRouteCatalog.SUDIRMAN_ROUNDABOUT))
        advanceUntilIdle()
        assertEquals(TripStartUiEvent.OpenActiveTrip, tripStart.events.first())
        assertEquals(VehicleMode.CAR, tripStart.uiState.value.selectedMode)
        assertEquals(WatchSessionState.NAVIGATING, stateMachine.current().state)

        val active = ActiveTripViewModel(dispatchers, clock, logger, sessionStore, stateMachine)
        advanceUntilIdle()
        assertFalse(active.uiState.value.arrived)
        active.onAction(ActiveTripUiAction.NextStep)
        advanceUntilIdle()
        assertEquals(1, sessionStore.state.value.activeDemo?.stepIndex)

        active.onAction(ActiveTripUiAction.SimulateLinkDrop)
        advanceUntilIdle()
        assertEquals(WatchSessionState.DISCONNECTED, stateMachine.current().state)
        assertTrue(active.uiState.value.reconnect.active)
        val droppedEpoch = stateMachine.current().connectionEpoch

        active.onAction(ActiveTripUiAction.RetryReconnect)
        advanceUntilIdle()
        assertEquals(0, active.uiState.value.reconnect.attempt)

        var retries = 0
        while (stateMachine.current().state == WatchSessionState.DISCONNECTED && retries < 6) {
            clock.now += ReconnectBackoff.delayMs(active.uiState.value.reconnect.attempt)
            active.onAction(ActiveTripUiAction.RetryReconnect)
            advanceUntilIdle()
            retries++
        }
        assertEquals(WatchSessionState.NAVIGATING, stateMachine.current().state)
        assertTrue(stateMachine.current().connectionEpoch > droppedEpoch)
        assertFalse(active.uiState.value.reconnect.active)

        repeat(2) {
            active.onAction(ActiveTripUiAction.NextStep)
            advanceUntilIdle()
        }
        assertEquals(ActiveTripUiEvent.ArrivalSummary, active.events.first())
        assertEquals(WatchSessionState.ARRIVED, stateMachine.current().state)
        assertEquals(NavGateState.AT_DESTINATION_GATE, stateMachine.current().navGate)

        clock.now += 120_000L
        val arrival = ArrivalSummaryViewModel(dispatchers, logger, sessionStore, stateMachine)
        assertTrue(arrival.uiState.value.ramEvicted)
        assertNull(sessionStore.state.value.activeDemo)
        assertEquals(StoppedBy.ARRIVED, arrival.uiState.value.stoppedBy)
        assertEquals(4, arrival.uiState.value.turnCount)
        arrival.onAction(ArrivalSummaryUiAction.BackToHome)
        advanceUntilIdle()
        assertEquals(ArrivalSummaryUiEvent.ReturnHome, arrival.events.first())

        val settings = SettingsViewModel(dispatchers, logger, sessionStore)
        advanceUntilIdle()
        assertEquals(9, settings.uiState.value.groups.sumOf { it.rows.size })
        settings.onAction(SettingsUiAction.OpenRow(SettingsRowId.LANGUAGE))
        advanceUntilIdle()
        assertEquals(SettingsUiEvent.OpenLanguage, settings.events.first())

        assertTrue(logger.records.none { it.metrics.containsKey("streetName") })
    }

    @Test
    fun `watch stop command ends the trip, evicts route PII and shows watch reason`() = runTest {
        val home = mirrorToHome()
        home.onAction(HomeUiAction.StartTrip)
        advanceUntilIdle()
        assertEquals(HomeUiEvent.OpenTripStart, home.events.first())

        val tripStart = TripStartViewModel(dispatchers, clock, logger, sessionStore, stateMachine)
        tripStart.onAction(TripStartUiAction.StartRoute(DemoRouteCatalog.SUDIRMAN_ROUNDABOUT))
        advanceUntilIdle()
        assertEquals(TripStartUiEvent.OpenActiveTrip, tripStart.events.first())

        val active = ActiveTripViewModel(dispatchers, clock, logger, sessionStore, stateMachine)
        advanceUntilIdle()
        active.onAction(ActiveTripUiAction.SimulateWatchStop)
        advanceUntilIdle()

        assertEquals(ActiveTripUiEvent.ArrivalSummary, active.events.first())
        assertEquals(WatchSessionState.SESSION_ENDED, stateMachine.current().state)
        assertEquals(StoppedBy.WATCH, stateMachine.current().stoppedBy)
        assertNull(stateMachine.current().nav)
        assertNull(sessionStore.state.value.activeDemo)

        val arrival = ArrivalSummaryViewModel(dispatchers, logger, sessionStore, stateMachine)
        assertTrue(arrival.uiState.value.ramEvicted)
        assertEquals(StoppedBy.WATCH, arrival.uiState.value.stoppedBy)
        assertEquals(4, arrival.uiState.value.turnCount)
        assertNull(sessionStore.state.value.activeDemo)
    }

    @Test
    fun `demo mode journey plays, pauses and arrives without touching the watch session`() = runTest {
        val demoMachine = WatchSessionStateMachine()
        val demo = DemoModeViewModel(dispatchers, clock, logger, demoMachine)
        assertEquals(WatchSessionState.DISCONNECTED, demoMachine.current().state)

        demo.onAction(DemoModeUiAction.Play)
        runCurrent()
        assertEquals(WatchSessionState.NAVIGATING, demoMachine.current().state)
        assertTrue(demo.uiState.value.playing)

        demo.onAction(DemoModeUiAction.ToggleAmbient)
        runCurrent()
        assertTrue(demo.uiState.value.ambient)

        demo.onAction(DemoModeUiAction.Pause)
        runCurrent()
        assertEquals(WatchSessionState.SESSION_PAUSED, demoMachine.current().state)
        assertTrue(demo.uiState.value.paused)

        demo.onAction(DemoModeUiAction.Play)
        runCurrent()
        assertEquals(WatchSessionState.NAVIGATING, demoMachine.current().state)

        repeat(3) {
            demo.onAction(DemoModeUiAction.NextTurn)
            runCurrent()
        }
        assertTrue(demo.uiState.value.arrived)
        assertEquals(4, demo.uiState.value.arrival?.turnCount)
        assertEquals(WatchSessionState.ARRIVED, demoMachine.current().state)

        demo.onAction(DemoModeUiAction.Stop)
        runCurrent()
        assertEquals(DemoModeUiEvent.Dismiss, demo.events.first())
        assertEquals(WatchSessionState.SESSION_ENDED, demoMachine.current().state)

        assertNull(sessionStore.state.value.pairedWatch)
        assertNull(sessionStore.state.value.activeDemo)
        assertEquals(WatchSessionState.DISCONNECTED, stateMachine.current().state)
    }

    private class FakeClock(var now: Long = 1_000L) : MonotonicClock {
        override fun nowMs(): Long = now
    }

    private class FakeLogger : SafeLogger {
        val records = mutableListOf<Record>()

        override fun event(category: LogCategory, code: String, metrics: Map<String, Long>) {
            records.add(Record(category, code, metrics))
        }
    }

    private data class Record(val category: LogCategory, val code: String, val metrics: Map<String, Long>)
}
