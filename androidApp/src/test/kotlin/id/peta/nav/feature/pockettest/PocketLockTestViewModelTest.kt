package id.peta.nav.feature.pockettest

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.HomeRoute
import id.peta.nav.navigation.PocketTestRoute
import id.peta.nav.navigation.WelcomeRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PocketLockTestViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var navigator: Navigator
    private lateinit var viewModel: PocketLockTestViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        navigator = testNavigator(startRoute = WelcomeRoute)
        navigator.navigate(PocketTestRoute)
        viewModel = PocketLockTestViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            clock = FakeClock(),
            logger = fakeLogger,
            sessionStore = sessionStore,
            navigator = navigator,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `default state is idle with turn one watch preview`() {
        val state = viewModel.uiState.value
        assertEquals(PocketTestPhase.IDLE, state.phase)
        assertEquals(PocketTestUiState.COUNTDOWN_START, state.countdownSeconds)
        assertFalse(state.isRunning)
        assertFalse(state.isPassed)
        assertEquals(ManeuverCode.TURN_LEFT, state.hero.maneuver)
        assertEquals("150 m", state.hero.distanceText)
        assertEquals("Belok kiri", state.hero.streetName)
    }

    @Test
    fun `countdown walks from ten to zero then sends both turns and passes`() = runTest {
        viewModel.onAction(PocketTestUiAction.StartTest)
        runCurrent()

        assertEquals(PocketTestPhase.COUNTDOWN, viewModel.uiState.value.phase)
        assertEquals(10, viewModel.uiState.value.countdownSeconds)

        for (step in 1..10) {
            advanceTimeBy(1_000)
            runCurrent()
            assertEquals(PocketTestPhase.COUNTDOWN, viewModel.uiState.value.phase)
            assertEquals(10 - step, viewModel.uiState.value.countdownSeconds)
        }

        advanceTimeBy(400)
        runCurrent()
        assertEquals(PocketTestPhase.SENDING_TURN_1, viewModel.uiState.value.phase)
        assertEquals(ManeuverCode.TURN_LEFT, viewModel.uiState.value.hero.maneuver)
        assertEquals("Sinyal 1", viewModel.uiState.value.hero.etaText)
        assertFalse(sessionStore.state.value.readiness.pocketTestPassed)

        advanceTimeBy(400)
        runCurrent()
        assertEquals(PocketTestPhase.SENDING_TURN_2, viewModel.uiState.value.phase)
        assertEquals(ManeuverCode.STRAIGHT, viewModel.uiState.value.hero.maneuver)
        assertEquals("300 m", viewModel.uiState.value.hero.distanceText)
        assertEquals("Lurus", viewModel.uiState.value.hero.streetName)
        assertEquals("Sinyal 2", viewModel.uiState.value.hero.etaText)

        advanceTimeBy(400)
        runCurrent()
        assertEquals(PocketTestPhase.PASSED, viewModel.uiState.value.phase)
        assertTrue(viewModel.uiState.value.isPassed)
        assertTrue(sessionStore.state.value.readiness.pocketTestPassed)
        assertEquals(
            listOf("POCKET_TEST_STARTED", "POCKET_TEST_SIGNAL_SENT", "POCKET_TEST_SIGNAL_SENT", "POCKET_TEST_PASSED"),
            fakeLogger.records.map { it.code },
        )
        assertEquals(listOf(1L, 2L), fakeLogger.records.filter { it.code == "POCKET_TEST_SIGNAL_SENT" }.map { it.metrics.getValue("turn") })
    }

    @Test
    fun `cancel during countdown stops the run and keeps setup incomplete`() = runTest {
        viewModel.onAction(PocketTestUiAction.StartTest)
        runCurrent()
        advanceTimeBy(3_000)
        runCurrent()
        assertEquals(7, viewModel.uiState.value.countdownSeconds)

        viewModel.onAction(PocketTestUiAction.CancelTest)
        runCurrent()
        assertEquals(PocketTestPhase.CANCELLED, viewModel.uiState.value.phase)
        assertFalse(viewModel.uiState.value.isRunning)

        advanceTimeBy(60_000)
        runCurrent()
        assertEquals(PocketTestPhase.CANCELLED, viewModel.uiState.value.phase)
        assertFalse(sessionStore.state.value.readiness.pocketTestPassed)
    }

    @Test
    fun `retry restarts countdown from ten after cancel`() = runTest {
        viewModel.onAction(PocketTestUiAction.StartTest)
        runCurrent()
        viewModel.onAction(PocketTestUiAction.CancelTest)
        runCurrent()
        assertEquals(PocketTestPhase.CANCELLED, viewModel.uiState.value.phase)

        viewModel.onAction(PocketTestUiAction.RetryTest)
        runCurrent()
        assertEquals(PocketTestPhase.COUNTDOWN, viewModel.uiState.value.phase)
        assertEquals(10, viewModel.uiState.value.countdownSeconds)
    }

    @Test
    fun `finish clears onboarding and promotes home as root`() = runTest {
        viewModel.onAction(PocketTestUiAction.Finish)
        assertEquals(HomeRoute, navigator.currentRoute)
        assertEquals(HomeRoute, navigator.rootRoute)
        assertFalse(navigator.goBack())
        assertEquals("POCKET_TEST_FINISHED", fakeLogger.records.last().code)
    }

    @Test
    fun `locale change refreshes the watch preview copy`() = runTest {
        sessionStore.updatePreferences { it.copy(locale = AppLocale.EN) }
        advanceUntilIdle()
        assertEquals(AppLocale.EN, viewModel.uiState.value.locale)
        assertEquals("Turn left", viewModel.uiState.value.hero.streetName)
        assertEquals("Signal 1", viewModel.uiState.value.hero.etaText)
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
