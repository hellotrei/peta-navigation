package id.peta.nav.feature.settings

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.feature.settings.display.WatchDisplayUiAction
import id.peta.nav.feature.settings.display.WatchDisplayViewModel
import id.peta.nav.feature.settings.guidance.GuidanceSettingsUiAction
import id.peta.nav.feature.settings.guidance.GuidanceSettingsUiEvent
import id.peta.nav.feature.settings.guidance.GuidanceSettingsViewModel
import id.peta.nav.navigation.GuidanceSettingsRoute
import id.peta.nav.navigation.SettingsRoute
import id.peta.nav.navigation.WatchDisplaySettingsRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.model.HapticCode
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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GuidanceDisplayViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var navigator: Navigator
    private lateinit var guidanceViewModel: GuidanceSettingsViewModel
    private lateinit var displayViewModel: WatchDisplayViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        navigator = testNavigator(startRoute = SettingsRoute)
        guidanceViewModel = GuidanceSettingsViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            logger = fakeLogger,
            sessionStore = sessionStore,
            navigator = navigator,
        )
        displayViewModel = WatchDisplayViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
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
    fun `guidance defaults list four haptic patterns and two fixed thresholds`() {
        val state = guidanceViewModel.uiState.value
        assertTrue(state.hapticEnabled)
        assertEquals(
            listOf(HapticCode.LEFT, HapticCode.RIGHT, HapticCode.UTURN, HapticCode.ARRIVED),
            state.patterns.map { it.haptic },
        )
        assertEquals(2, state.thresholds.size)
    }

    @Test
    fun `haptic toggle persists in session store for the running session`() = runTest {
        guidanceViewModel.onAction(GuidanceSettingsUiAction.SetHapticEnabled(false))
        advanceUntilIdle()

        assertFalse(sessionStore.state.value.preferences.hapticEnabled)
        assertFalse(guidanceViewModel.uiState.value.hapticEnabled)

        guidanceViewModel.onAction(GuidanceSettingsUiAction.SetHapticEnabled(true))
        advanceUntilIdle()

        assertTrue(sessionStore.state.value.preferences.hapticEnabled)
        assertTrue(guidanceViewModel.uiState.value.hapticEnabled)
    }

    @Test
    fun `every pattern test emits its vibrate event`() = runTest {
        HapticCode.entries.filter { it != HapticCode.NONE }.forEach { haptic ->
            guidanceViewModel.onAction(GuidanceSettingsUiAction.TestPattern(haptic))
            advanceUntilIdle()
            assertEquals(GuidanceSettingsUiEvent.Vibrate(haptic), guidanceViewModel.events.first())
        }
        assertEquals(4, fakeLogger.records.count { it.code == "GUIDANCE_PATTERN_TESTED" })
    }

    @Test
    fun `guidance dismiss pops back stack`() = runTest {
        navigator.navigate(GuidanceSettingsRoute)
        guidanceViewModel.onAction(GuidanceSettingsUiAction.Dismiss)
        assertEquals(SettingsRoute, navigator.currentRoute)
    }

    @Test
    fun `watch display defaults show active arrow with two street lines`() {
        val state = displayViewModel.uiState.value
        assertFalse(state.ambient)
        assertTrue(state.streetTwoLines)
        assertFalse(state.useMiles)
        assertEquals(LangKeys.WATCH_DISPLAY_MODE_ACTIVE, state.modeLabelKey)
        assertEquals(LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_KM, state.distanceTextKey)
        assertEquals(2, state.streetMaxLines)
    }

    @Test
    fun `watch display toggles persist and drive the live preview state`() = runTest {
        displayViewModel.onAction(WatchDisplayUiAction.SetAmbient(true))
        displayViewModel.onAction(WatchDisplayUiAction.SetStreetTwoLines(false))
        displayViewModel.onAction(WatchDisplayUiAction.SetUseMiles(true))
        advanceUntilIdle()

        val prefs = sessionStore.state.value.preferences
        assertTrue(prefs.watchAmbient)
        assertFalse(prefs.streetTwoLines)
        assertTrue(prefs.useMiles)

        val state = displayViewModel.uiState.value
        assertTrue(state.ambient)
        assertEquals(LangKeys.WATCH_DISPLAY_MODE_AMBIENT, state.modeLabelKey)
        assertEquals(LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_MI, state.distanceTextKey)
        assertEquals(1, state.streetMaxLines)

        displayViewModel.onAction(WatchDisplayUiAction.SetAmbient(false))
        displayViewModel.onAction(WatchDisplayUiAction.SetStreetTwoLines(true))
        displayViewModel.onAction(WatchDisplayUiAction.SetUseMiles(false))
        advanceUntilIdle()

        val reset = displayViewModel.uiState.value
        assertFalse(reset.ambient)
        assertTrue(reset.streetTwoLines)
        assertFalse(reset.useMiles)
    }

    @Test
    fun `watch display dismiss pops back stack`() = runTest {
        navigator.navigate(WatchDisplaySettingsRoute)
        displayViewModel.onAction(WatchDisplayUiAction.Dismiss)
        assertEquals(SettingsRoute, navigator.currentRoute)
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
