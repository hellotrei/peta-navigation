package id.peta.nav.feature.trip

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ActiveTripRoute
import id.peta.nav.navigation.ArrivalSummaryRoute
import id.peta.nav.navigation.HomeRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.engine.NavGateState
import id.peta.nav.shared.engine.SessionEvent
import id.peta.nav.shared.engine.StoppedBy
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.model.DemoRouteCatalog
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import id.peta.nav.shared.protocol.NavLinkCodec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
class ActiveTripViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var clock: FakeClock
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var stateMachine: WatchSessionStateMachine
    private lateinit var navigator: Navigator
    private lateinit var viewModel: ActiveTripViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        clock = FakeClock()
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = clock, logger = fakeLogger)
        stateMachine = WatchSessionStateMachine()
        navigator = testNavigator(startRoute = HomeRoute)
        navigator.navigate(ActiveTripRoute)
        viewModel = ActiveTripViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            clock = clock,
            logger = fakeLogger,
            sessionStore = sessionStore,
            sessionStateMachine = stateMachine,
            navigator = navigator,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun startTrip() {
        sessionStore.startDemo(DemoRouteCatalog.SUDIRMAN_ROUNDABOUT)
        var snapshot = stateMachine.dispatch(SessionEvent.TransportConnected(clock.nowMs()))
        snapshot = stateMachine.dispatch(SessionEvent.HandshakeAck(snapshot.connectionEpoch, clock.nowMs()))
        snapshot = stateMachine.dispatch(SessionEvent.SessionStarted(snapshot.connectionEpoch, clock.nowMs()))
        val nav = sessionStore.state.value.activeDemo?.nav ?: return
        stateMachine.dispatch(SessionEvent.NavigationUpdated(snapshot.connectionEpoch, nav))
    }

    @Test
    fun `next step advances the route and refreshes the hero`() = runTest {
        startTrip()
        advanceUntilIdle()

        assertEquals("420 m", viewModel.uiState.value.hero.distanceText)
        assertEquals("6 mnt · 2,0 km", viewModel.uiState.value.hero.etaText)
        assertEquals(4, viewModel.uiState.value.stepCount)

        viewModel.onAction(ActiveTripUiAction.NextStep)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, sessionStore.state.value.activeDemo?.stepIndex)
        assertEquals("180 m", state.hero.distanceText)
        assertEquals("Bundaran HI", state.hero.streetName)
        assertEquals(1, state.stepIndex)
        assertEquals(4, state.stepCount)
        assertFalse(state.arrived)
    }

    @Test
    fun `stepping into the destination replaces active trip with arrival summary`() = runTest {
        startTrip()
        advanceUntilIdle()

        repeat(3) { viewModel.onAction(ActiveTripUiAction.NextStep) }
        advanceUntilIdle()

        assertEquals(listOf(HomeRoute, ArrivalSummaryRoute), navigator.activeBackStack)
        assertEquals(WatchSessionState.ARRIVED, stateMachine.current().state)
        assertEquals(NavGateState.AT_DESTINATION_GATE, stateMachine.current().navGate)
        assertTrue(viewModel.uiState.value.arrived)
        assertEquals("Tiba", viewModel.uiState.value.hero.distanceText)
    }

    @Test
    fun `next step after arrival is ignored`() = runTest {
        startTrip()
        advanceUntilIdle()
        repeat(3) { viewModel.onAction(ActiveTripUiAction.NextStep) }
        advanceUntilIdle()

        viewModel.onAction(ActiveTripUiAction.NextStep)
        advanceUntilIdle()

        assertEquals(3, sessionStore.state.value.activeDemo?.stepIndex)
        assertEquals(WatchSessionState.ARRIVED, stateMachine.current().state)
    }

    @Test
    fun `toggle pause flips session between paused and navigating`() = runTest {
        startTrip()
        advanceUntilIdle()

        viewModel.onAction(ActiveTripUiAction.TogglePause)
        advanceUntilIdle()
        assertEquals(WatchSessionState.SESSION_PAUSED, stateMachine.current().state)
        assertTrue(viewModel.uiState.value.paused)

        viewModel.onAction(ActiveTripUiAction.TogglePause)
        advanceUntilIdle()
        assertEquals(WatchSessionState.NAVIGATING, stateMachine.current().state)
        assertFalse(viewModel.uiState.value.paused)
    }

    @Test
    fun `reroute drops duplicate taps while a request is in flight`() = runTest {
        startTrip()
        advanceUntilIdle()

        viewModel.onAction(ActiveTripUiAction.SimulateReroute)
        advanceUntilIdle()
        assertEquals(NavGateState.REROUTE_IN_FLIGHT, stateMachine.current().navGate)
        assertTrue(viewModel.uiState.value.rerouteInFlight)

        viewModel.onAction(ActiveTripUiAction.SimulateReroute)
        advanceUntilIdle()

        assertEquals(NavGateState.REROUTE_IN_FLIGHT, stateMachine.current().navGate)
        val rerouteCodes = fakeLogger.records.map { it.code }.filter { it.startsWith("TRIP_REROUTE") }
        assertEquals(listOf("TRIP_REROUTE_REQUESTED", "TRIP_REROUTE_GUARDED"), rerouteCodes)
    }

    @Test
    fun `next step clears an in flight reroute gate`() = runTest {
        startTrip()
        advanceUntilIdle()
        viewModel.onAction(ActiveTripUiAction.SimulateReroute)
        advanceUntilIdle()

        viewModel.onAction(ActiveTripUiAction.NextStep)
        advanceUntilIdle()

        assertNull(stateMachine.current().navGate)
        assertFalse(viewModel.uiState.value.rerouteInFlight)
    }

    @Test
    fun `end trip stops the session, evicts the route and replaces top with arrival summary`() = runTest {
        startTrip()
        advanceUntilIdle()

        viewModel.onAction(ActiveTripUiAction.EndTrip)
        advanceUntilIdle()

        assertEquals(listOf(HomeRoute, ArrivalSummaryRoute), navigator.activeBackStack)
        assertEquals(WatchSessionState.SESSION_ENDED, stateMachine.current().state)
        assertEquals(StoppedBy.PHONE, stateMachine.current().stoppedBy)
        assertEquals(StoppedBy.PHONE, sessionStore.state.value.tripSummary?.stoppedBy)
        assertNull(sessionStore.state.value.activeDemo)
    }

    @Test
    fun `telemetry shows anonymous packet sizes, crc status, epoch and seq`() = runTest {
        startTrip()
        advanceUntilIdle()

        val telemetry = viewModel.uiState.value.telemetry
        assertEquals(NavLinkCodec.DIST_TICK_SIZE, telemetry.distTickBytes)
        assertTrue(telemetry.fullNavBytes in NavLinkCodec.FULL_NAV_MIN_SIZE..40)
        assertTrue(telemetry.crcOk)
        assertEquals(stateMachine.current().connectionEpoch, telemetry.epoch)
        assertEquals(sessionStore.state.value.activeDemo?.nav?.seq?.toInt(), telemetry.seq)
    }

    @Test
    fun `placeholder renders an english or indonesian hero without a live session`() {
        val id = ActiveTripUiState.placeholder(AppLocale.ID)
        val en = ActiveTripUiState.placeholder(AppLocale.EN)

        assertEquals("420 m", id.hero.distanceText)
        assertEquals("6 mnt · 2,0 km", id.hero.etaText)
        assertEquals("6 min · 2.0 km", en.hero.etaText)
        assertEquals(DemoRouteCatalog.routes.first().steps.size, id.stepCount)
    }

    private class FakeClock : MonotonicClock {
        private var now: Long = 1_000L
        override fun nowMs(): Long = now
    }

    private class FakeDispatcherProvider(dispatcher: CoroutineDispatcher) : DispatcherProvider {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }

    private data class LogRecord(
        val category: LogCategory,
        val code: String,
        val metrics: Map<String, Long>,
    )

    private class FakeSafeLogger : SafeLogger {
        val records = mutableListOf<LogRecord>()
        override fun event(category: LogCategory, code: String, metrics: Map<String, Long>) {
            records.add(LogRecord(category, code, metrics))
        }
    }
}
