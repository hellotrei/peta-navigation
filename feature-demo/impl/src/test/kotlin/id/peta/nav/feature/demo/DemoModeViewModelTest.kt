package id.peta.nav.feature.demo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.navigation3.runtime.NavKey
import id.peta.nav.core.navigation.NavigationState
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.feature.demo.api.DemoModeRoute
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.engine.WatchSessionStateMachine
import id.peta.nav.shared.i18n.AppLocale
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
class DemoModeViewModelTest {
    private data object HomeStub : NavKey

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var clock: FakeClock
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var navigator: Navigator
    private lateinit var stateMachine: WatchSessionStateMachine
    private lateinit var viewModel: DemoModeViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        clock = FakeClock()
        fakeLogger = FakeSafeLogger()
        navigator = Navigator(NavigationState.inMemory(HomeStub))
        navigator.navigate(DemoModeRoute(AppLocale.ID.name))
        stateMachine = WatchSessionStateMachine()
        viewModel = DemoModeViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            clock = clock,
            logger = fakeLogger,
            navigator = navigator,
            sessionStateMachine = stateMachine,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `placeholder shows the first route step without any watch session`() {
        val state = viewModel.uiState.value

        assertEquals("420 m", state.hero.distanceText)
        assertEquals("Jl. Jend. Sudirman", state.hero.streetName)
        assertEquals("6 mnt · 2,0 km", state.hero.etaText)
        assertEquals(4, state.stepCount)
        assertEquals(WatchSessionState.DISCONNECTED, stateMachine.current().state)
    }

    @Test
    fun `play starts the session at the first step and pause resumes it`() = runTest {
        viewModel.onAction(DemoModeUiAction.Play)
        runCurrent()

        assertEquals(WatchSessionState.NAVIGATING, stateMachine.current().state)
        assertTrue(viewModel.uiState.value.playing)
        assertFalse(viewModel.uiState.value.paused)
        assertEquals(0, viewModel.uiState.value.stepIndex)

        viewModel.onAction(DemoModeUiAction.Pause)
        runCurrent()

        assertEquals(WatchSessionState.SESSION_PAUSED, stateMachine.current().state)
        assertTrue(viewModel.uiState.value.paused)
        assertFalse(viewModel.uiState.value.playing)

        viewModel.onAction(DemoModeUiAction.Play)
        runCurrent()

        assertEquals(WatchSessionState.NAVIGATING, stateMachine.current().state)
        assertTrue(viewModel.uiState.value.playing)
    }

    @Test
    fun `next turn advances one step and refreshes both previews`() = runTest {
        viewModel.onAction(DemoModeUiAction.NextTurn)
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals(1, state.stepIndex)
        assertEquals("180 m", state.hero.distanceText)
        assertEquals("Bundaran HI", state.hero.streetName)
        assertEquals(WatchSessionState.NAVIGATING, stateMachine.current().state)
        assertFalse(state.arrived)
    }

    @Test
    fun `playback auto advances on the step interval without extra taps`() = runTest {
        viewModel.onAction(DemoModeUiAction.Play)
        runCurrent()
        assertEquals(0, viewModel.uiState.value.stepIndex)

        advanceTimeBy(DemoModeViewModel.STEP_INTERVAL_MS - 1)
        runCurrent()
        assertEquals(0, viewModel.uiState.value.stepIndex)

        advanceTimeBy(2)
        runCurrent()
        assertEquals(1, viewModel.uiState.value.stepIndex)

        viewModel.onAction(DemoModeUiAction.Pause)
        runCurrent()
        advanceTimeBy(DemoModeViewModel.STEP_INTERVAL_MS * 3)
        runCurrent()
        assertEquals(1, viewModel.uiState.value.stepIndex)
    }

    @Test
    fun `ambient toggle flips the highlighted watch preview`() {
        assertFalse(viewModel.uiState.value.ambient)

        viewModel.onAction(DemoModeUiAction.ToggleAmbient)

        assertTrue(viewModel.uiState.value.ambient)
        assertEquals(1L, fakeLogger.records.last().metrics["ambient"])

        viewModel.onAction(DemoModeUiAction.ToggleAmbient)

        assertFalse(viewModel.uiState.value.ambient)
        assertEquals(0L, fakeLogger.records.last().metrics["ambient"])
    }

    @Test
    fun `final step shows the arrival summary and ignores further steps`() = runTest {
        repeat(3) {
            viewModel.onAction(DemoModeUiAction.NextTurn)
            runCurrent()
        }

        val state = viewModel.uiState.value
        assertTrue(state.arrived)
        assertFalse(state.playing)
        assertEquals(3, state.stepIndex)
        assertEquals("Tiba", state.hero.distanceText)
        assertEquals(4, state.arrival?.turnCount)
        assertEquals("2,0 km", state.arrival?.distanceText)
        assertEquals(WatchSessionState.ARRIVED, stateMachine.current().state)

        viewModel.onAction(DemoModeUiAction.NextTurn)
        runCurrent()
        assertEquals(3, viewModel.uiState.value.stepIndex)
    }

    @Test
    fun `reset after arrival returns to a clean idle first step`() = runTest {
        repeat(3) {
            viewModel.onAction(DemoModeUiAction.NextTurn)
            runCurrent()
        }
        assertTrue(viewModel.uiState.value.arrived)

        viewModel.onAction(DemoModeUiAction.Reset)
        runCurrent()

        val state = viewModel.uiState.value
        assertFalse(state.arrived)
        assertFalse(state.playing)
        assertFalse(state.paused)
        assertNull(state.arrival)
        assertEquals(0, state.stepIndex)
        assertEquals("420 m", state.hero.distanceText)
        assertEquals(WatchSessionState.SESSION_ENDED, stateMachine.current().state)
    }

    @Test
    fun `stop clears the session and pops route directly via navigator`() = runTest {
        viewModel.onAction(DemoModeUiAction.Play)
        runCurrent()

        viewModel.onAction(DemoModeUiAction.Stop)
        runCurrent()

        assertEquals(listOf<NavKey>(HomeStub), navigator.activeBackStack)
        assertEquals(WatchSessionState.SESSION_ENDED, stateMachine.current().state)
        assertEquals(0, viewModel.uiState.value.stepIndex)
        assertFalse(viewModel.uiState.value.playing)
    }

    @Test
    fun `clearing ViewModelStore cancels the active playback ticker`() = runTest {
        val store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = DemoModeViewModel(
                dispatchers = FakeDispatcherProvider(testDispatcher),
                clock = clock,
                logger = fakeLogger,
                navigator = navigator,
                sessionStateMachine = WatchSessionStateMachine(),
                locale = DemoModeRoute(AppLocale.EN.name).appLocale,
            ) as T
        }
        val scopedVm = ViewModelProvider(store, factory)[DemoModeViewModel::class.java]
        assertEquals(AppLocale.EN, scopedVm.uiState.value.locale)

        scopedVm.onAction(DemoModeUiAction.Play)
        runCurrent()
        assertTrue(scopedVm.isTickerActive)

        store.clear()
        assertFalse(scopedVm.isTickerActive)
    }

    @Test
    fun `placeholder follows the english locale`() {
        val en = DemoModeUiState.placeholder(AppLocale.EN)

        assertEquals("6 min · 2.0 km", en.hero.etaText)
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
