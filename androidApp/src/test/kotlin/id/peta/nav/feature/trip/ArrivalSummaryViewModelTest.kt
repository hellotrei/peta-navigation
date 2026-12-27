package id.peta.nav.feature.trip

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ArrivalSummaryRoute
import id.peta.nav.navigation.HomeRoute
import id.peta.nav.navigation.WelcomeRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.engine.NavGateState
import id.peta.nav.shared.engine.SessionEvent
import id.peta.nav.shared.engine.StoppedBy
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangProvider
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
class ArrivalSummaryViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var clock: FakeClock
    private lateinit var logger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var stateMachine: WatchSessionStateMachine
    private lateinit var navigator: Navigator

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        clock = FakeClock(now = 1_000L)
        logger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = clock, logger = logger)
        stateMachine = WatchSessionStateMachine()
        navigator = testNavigator(startRoute = WelcomeRoute)
        navigator.navigate(ArrivalSummaryRoute)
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

    private fun advanceToArrival() {
        val epoch = stateMachine.current().connectionEpoch
        listOf(122_000L, 242_000L, 362_000L).forEach { stamp ->
            clock.now = stamp
            assertTrue(sessionStore.advanceDemo())
            val nav = sessionStore.state.value.activeDemo?.nav ?: return
            val updated = stateMachine.dispatch(SessionEvent.NavigationUpdated(epoch, nav))
            if (updated.navGate == NavGateState.AT_DESTINATION_GATE) {
                stateMachine.dispatch(SessionEvent.Arrived(epoch, clock.nowMs()))
            }
        }
    }

    private fun viewModel(): ArrivalSummaryViewModel = ArrivalSummaryViewModel(
        dispatchers = FakeDispatcherProvider(testDispatcher),
        logger = logger,
        sessionStore = sessionStore,
        sessionStateMachine = stateMachine,
        navigator = navigator,
    )

    @Test
    fun `arrival evicts route steps and reports anonymous metrics only`() = runTest {
        startTrip()
        advanceToArrival()

        val vm = viewModel()
        val state = vm.uiState.value

        assertNull(sessionStore.state.value.activeDemo)
        assertTrue(state.ramEvicted)
        assertEquals("6 mnt", state.durationText)
        assertEquals("2,0 km", state.distanceText)
        assertEquals(4, state.turnCount)
        assertEquals(StoppedBy.ARRIVED, state.stoppedBy)
        assertEquals(
            "Tiba di tujuan",
            LangProvider.get(stoppedByLabelKey(state.stoppedBy), AppLocale.ID),
        )
        assertFalse(state.toString().contains("Sudirman"))
        assertFalse(state.toString().contains("Thamrin"))
    }

    @Test
    fun `phone stop keeps the phone badge and still evicts the route`() = runTest {
        startTrip()
        stateMachine.dispatch(
            SessionEvent.StopRequested(
                stateMachine.current().connectionEpoch,
                StoppedBy.PHONE,
                clock.nowMs(),
            ),
        )
        clock.now += 90_000L

        val state = viewModel().uiState.value

        assertNull(sessionStore.state.value.activeDemo)
        assertEquals(WatchSessionState.SESSION_ENDED, stateMachine.current().state)
        assertEquals(StoppedBy.PHONE, state.stoppedBy)
        assertEquals(
            "Dihentikan dari HP",
            LangProvider.get(stoppedByLabelKey(state.stoppedBy), AppLocale.ID),
        )
        assertEquals("1 mnt", state.durationText)
    }

    @Test
    fun `watch stop label uses the watch copy`() {
        assertEquals(
            "Dihentikan dari jam",
            LangProvider.get(stoppedByLabelKey(StoppedBy.WATCH), AppLocale.ID),
        )
        assertEquals(
            "Stopped from watch",
            LangProvider.get(stoppedByLabelKey(StoppedBy.WATCH), AppLocale.EN),
        )
    }

    @Test
    fun `back to home clears back stack and promotes home as root`() = runTest {
        startTrip()
        advanceToArrival()
        val vm = viewModel()

        vm.onAction(ArrivalSummaryUiAction.BackToHome)

        assertEquals(HomeRoute, navigator.currentRoute)
        assertEquals(HomeRoute, navigator.rootRoute)
        assertFalse(navigator.goBack())
    }

    @Test
    fun `summary without a live route shows zeroed metrics instead of stale street data`() = runTest {
        val state = viewModel().uiState.value

        assertTrue(state.ramEvicted)
        assertEquals("0 dtk", state.durationText)
        assertEquals("0 m", state.distanceText)
        assertEquals(0, state.turnCount)
        assertFalse(state.toString().contains("Jl."))
    }

    @Test
    fun `placeholder renders both locales with the ram badge`() {
        val id = ArrivalSummaryUiState.placeholder(AppLocale.ID)
        val en = ArrivalSummaryUiState.placeholder(AppLocale.EN)

        assertEquals("6 mnt", id.durationText)
        assertEquals("2,0 km", id.distanceText)
        assertEquals("6 min", en.durationText)
        assertEquals("2.0 km", en.distanceText)
        assertTrue(id.ramEvicted && en.ramEvicted)
    }

    private class FakeClock(var now: Long) : MonotonicClock {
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
