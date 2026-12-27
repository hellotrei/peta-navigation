package id.peta.nav.feature.trip

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ActiveTripRoute
import id.peta.nav.navigation.DisclosureRoute
import id.peta.nav.navigation.HomeRoute
import id.peta.nav.navigation.TripStartRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.i18n.AppLocale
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TripStartViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var stateMachine: WatchSessionStateMachine
    private lateinit var navigator: Navigator
    private lateinit var viewModel: TripStartViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        stateMachine = WatchSessionStateMachine()
        navigator = testNavigator(startRoute = HomeRoute)
        navigator.navigate(TripStartRoute)
        viewModel = TripStartViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            clock = FakeClock(),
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

    @Test
    fun `placeholder exposes motor mode and two simulated jakarta routes`() {
        val state = viewModel.uiState.value
        assertEquals(VehicleMode.MOTOR, state.selectedMode)
        assertEquals(
            listOf(DemoRouteCatalog.SUDIRMAN_ROUNDABOUT, DemoRouteCatalog.CITY_MULTI_TURN),
            state.routes.map { it.id },
        )
    }

    @Test
    fun `selecting a vehicle mode updates state and logs ascii metric only`() {
        viewModel.onAction(TripStartUiAction.SelectMode(VehicleMode.BICYCLE))
        val state = viewModel.uiState.value
        assertEquals(VehicleMode.BICYCLE, state.selectedMode)
        val record = fakeLogger.records.last()
        assertEquals("TRIP_MODE_SELECTED", record.code)
        assertEquals(VehicleMode.BICYCLE.ordinal.toLong(), record.metrics.getValue("mode"))
    }

    @Test
    fun `maps handoff routes through disclosure until notification access is granted`() = runTest {
        viewModel.onAction(TripStartUiAction.OpenMapsHandoff)
        assertEquals(DisclosureRoute, navigator.currentRoute)
        assertEquals("TRIP_MAPS_HANDOFF", fakeLogger.records.last().code)

        sessionStore.setNotificationAccess(true)
        viewModel.onAction(TripStartUiAction.OpenMapsHandoff)
        assertEquals(ActiveTripRoute, navigator.currentRoute)
    }

    @Test
    fun `starting a route drives the session machine to navigating and opens active trip`() = runTest {
        viewModel.onAction(TripStartUiAction.StartRoute(DemoRouteCatalog.SUDIRMAN_ROUNDABOUT))

        assertEquals(ActiveTripRoute, navigator.currentRoute)
        assertEquals(DemoRouteCatalog.SUDIRMAN_ROUNDABOUT, sessionStore.state.value.activeDemo?.routeId)
        assertEquals(WatchSessionState.NAVIGATING, stateMachine.current().state)
        assertEquals(0, sessionStore.state.value.activeDemo?.stepIndex)
        val record = fakeLogger.records.last()
        assertEquals("TRIP_STARTED", record.code)
        assertEquals(WatchSessionState.NAVIGATING.ordinal.toLong(), record.metrics.getValue("session_state"))
    }

    @Test
    fun `unknown route id is ignored`() = runTest {
        viewModel.onAction(TripStartUiAction.StartRoute("nope"))
        assertNull(sessionStore.state.value.activeDemo)
        assertEquals(WatchSessionState.DISCONNECTED, stateMachine.current().state)
        assertEquals(TripStartRoute, navigator.currentRoute)
        assertEquals(emptyList<String>(), fakeLogger.records.map { it.code })
    }

    @Test
    fun `locale change refreshes ui state locale`() = runTest {
        sessionStore.updatePreferences { it.copy(locale = AppLocale.EN) }
        advanceUntilIdle()
        assertEquals(AppLocale.EN, viewModel.uiState.value.locale)
    }

    private class FakeClock(var now: Long = 1_000L) : MonotonicClock {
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
