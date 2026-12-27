package id.peta.nav.feature.trip

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ActiveTripRoute
import id.peta.nav.navigation.ArrivalSummaryRoute
import id.peta.nav.navigation.HomeRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.engine.SessionEvent
import id.peta.nav.shared.engine.StoppedBy
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.model.DemoRouteCatalog
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TripReconnectViewModelTest {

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
    fun `simulated link drop shows the reconnect banner and keeps the last maneuver`() = runTest {
        startTrip()
        advanceUntilIdle()
        val lastStreet = viewModel.uiState.value.hero.streetName

        viewModel.onAction(ActiveTripUiAction.SimulateLinkDrop)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.reconnect.active)
        assertEquals(0, state.reconnect.attempt)
        assertEquals(300L, state.reconnect.retryInMs)
        assertEquals(lastStreet, state.hero.streetName)
        assertEquals("420 m", state.hero.distanceText)
        assertEquals(WatchSessionState.DISCONNECTED, stateMachine.current().state)
        assertNotNull(sessionStore.state.value.activeDemo)
        assertNotNull(stateMachine.current().nav)
    }

    @Test
    fun `reconnect backoff climbs 300 1000 2000 4000 ms and ignores early retries`() = runTest {
        startTrip()
        advanceUntilIdle()
        viewModel.onAction(ActiveTripUiAction.SimulateLinkDrop)
        advanceUntilIdle()
        assertEquals(300L, viewModel.uiState.value.reconnect.retryInMs)

        clock.advance(299)
        viewModel.onAction(ActiveTripUiAction.RetryReconnect)
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.reconnect.attempt)

        clock.advance(1)
        viewModel.onAction(ActiveTripUiAction.RetryReconnect)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.reconnect.attempt)
        assertEquals(1_000L, viewModel.uiState.value.reconnect.retryInMs)

        clock.advance(1_000)
        viewModel.onAction(ActiveTripUiAction.RetryReconnect)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.reconnect.attempt)
        assertEquals(2_000L, viewModel.uiState.value.reconnect.retryInMs)

        clock.advance(2_000)
        viewModel.onAction(ActiveTripUiAction.RetryReconnect)
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.reconnect.attempt)
        assertEquals(4_000L, viewModel.uiState.value.reconnect.retryInMs)

        clock.advance(4_000)
        viewModel.onAction(ActiveTripUiAction.RetryReconnect)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.reconnect.active)
        assertEquals(WatchSessionState.NAVIGATING, stateMachine.current().state)
        assertEquals(2, stateMachine.current().connectionEpoch)
        assertEquals("420 m", viewModel.uiState.value.hero.distanceText)
        assertEquals("Jl. Jend. Sudirman", viewModel.uiState.value.hero.streetName)
    }

    @Test
    fun `stale epoch watch stop is ignored after reconnect bumps the epoch`() = runTest {
        startTrip()
        advanceUntilIdle()
        val staleEpoch = stateMachine.current().connectionEpoch

        viewModel.onAction(ActiveTripUiAction.SimulateLinkDrop)
        advanceUntilIdle()
        clock.advance(300)
        viewModel.onAction(ActiveTripUiAction.RetryReconnect)
        advanceUntilIdle()
        clock.advance(1_000)
        viewModel.onAction(ActiveTripUiAction.RetryReconnect)
        advanceUntilIdle()
        clock.advance(2_000)
        viewModel.onAction(ActiveTripUiAction.RetryReconnect)
        advanceUntilIdle()
        clock.advance(4_000)
        viewModel.onAction(ActiveTripUiAction.RetryReconnect)
        advanceUntilIdle()
        assertEquals(staleEpoch + 1, stateMachine.current().connectionEpoch)

        viewModel.onWatchCommand(staleEpoch, WatchCommand.STOP_NAVIGATION)
        advanceUntilIdle()

        assertEquals(WatchSessionState.NAVIGATING, stateMachine.current().state)
        assertNotNull(sessionStore.state.value.activeDemo)
        assertFalse(fakeLogger.records.any { it.code == "TRIP_STOPPED" })
        assertTrue(fakeLogger.records.any { it.code == "TRIP_WATCH_STOP_STALE" })
    }

    @Test
    fun `watch stop command ends session as watch, evicts ram and replaces top with arrival summary`() = runTest {
        startTrip()
        advanceUntilIdle()

        viewModel.onAction(ActiveTripUiAction.SimulateWatchStop)
        advanceUntilIdle()

        assertEquals(WatchSessionState.SESSION_ENDED, stateMachine.current().state)
        assertEquals(StoppedBy.WATCH, stateMachine.current().stoppedBy)
        assertNull(stateMachine.current().nav)
        assertNull(sessionStore.state.value.activeDemo)
        assertEquals(StoppedBy.WATCH, sessionStore.state.value.tripSummary?.stoppedBy)
        assertEquals(listOf(HomeRoute, ArrivalSummaryRoute), navigator.activeBackStack)
    }

    private class FakeClock : MonotonicClock {
        private var now: Long = 1_000L
        override fun nowMs(): Long = now
        fun advance(deltaMs: Long) {
            now += deltaMs
        }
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
