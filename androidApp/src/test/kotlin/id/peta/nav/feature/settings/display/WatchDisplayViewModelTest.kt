package id.peta.nav.feature.settings.display

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.FullWatchPreviewRoute
import id.peta.nav.navigation.GuidanceSettingsRoute
import id.peta.nav.navigation.MapModeSettingsRoute
import id.peta.nav.navigation.ScreenInfoSettingsRoute
import id.peta.nav.navigation.SettingsRoute
import id.peta.nav.navigation.TextColorSettingsRoute
import id.peta.nav.navigation.WatchDisplaySettingsRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.model.WatchDisplayMode
import id.peta.nav.shared.model.WatchHudStyle
import id.peta.nav.shared.model.WatchShape
import id.peta.nav.shared.model.WatchSourceMode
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WatchDisplayViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var logger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var navigator: Navigator
    private lateinit var viewModel: WatchDisplayViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        logger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = logger)
        navigator = testNavigator(startRoute = SettingsRoute)
        navigator.navigate(WatchDisplaySettingsRoute)
        viewModel = WatchDisplayViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            logger = logger,
            sessionStore = sessionStore,
            navigator = navigator,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `source mode updates available display tabs and guards map mode`() = runTest {
        assertEquals(
            listOf(WatchDisplayMode.COMPACT, WatchDisplayMode.HUD, WatchDisplayMode.AOD),
            viewModel.uiState.value.availableDisplayModes,
        )

        viewModel.onAction(WatchDisplayUiAction.SelectDisplayMode(WatchDisplayMode.MAP))
        advanceUntilIdle()
        assertEquals(WatchDisplayMode.COMPACT, viewModel.uiState.value.displayMode)

        viewModel.onAction(WatchDisplayUiAction.SelectSourceMode(WatchSourceMode.PETA_ROUTE))
        advanceUntilIdle()
        assertEquals(
            listOf(WatchDisplayMode.COMPACT, WatchDisplayMode.MAP, WatchDisplayMode.HUD),
            viewModel.uiState.value.availableDisplayModes,
        )

        viewModel.onAction(WatchDisplayUiAction.SelectDisplayMode(WatchDisplayMode.MAP))
        advanceUntilIdle()
        assertEquals(WatchDisplayMode.MAP, viewModel.uiState.value.displayMode)

        viewModel.onAction(WatchDisplayUiAction.SelectSourceMode(WatchSourceMode.MIRRORING_MAPS))
        advanceUntilIdle()
        assertEquals(WatchDisplayMode.COMPACT, viewModel.uiState.value.displayMode)
    }

    @Test
    fun `hud style picker and inline toggles match capsule and dial states`() = runTest {
        viewModel.onAction(WatchDisplayUiAction.SelectDisplayMode(WatchDisplayMode.HUD))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showsHudStylePicker)
        assertFalse(viewModel.uiState.value.showsInlineToggles)

        viewModel.onAction(WatchDisplayUiAction.SelectHudStyle(WatchHudStyle.CAPSULE))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showsInlineToggles)

        viewModel.onAction(WatchDisplayUiAction.SetShowCenterEta(false))
        viewModel.onAction(WatchDisplayUiAction.SetShowStreetBottom(false))
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showCenterEta)
        assertFalse(viewModel.uiState.value.showStreetBottom)

        viewModel.onAction(WatchDisplayUiAction.SelectHudStyle(WatchHudStyle.DIAL))
        viewModel.onAction(WatchDisplayUiAction.SetShowRingProgress(false))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showsInlineToggles)
        assertFalse(viewModel.uiState.value.showRingProgress)
    }

    @Test
    fun `aod mode syncs ambient flag bidirectionally`() = runTest {
        viewModel.onAction(WatchDisplayUiAction.SelectDisplayMode(WatchDisplayMode.AOD))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.ambient)
        assertTrue(sessionStore.state.value.preferences.watchAmbient)

        viewModel.onAction(WatchDisplayUiAction.SelectDisplayMode(WatchDisplayMode.COMPACT))
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.ambient)
        assertFalse(sessionStore.state.value.preferences.watchAmbient)
    }

    @Test
    fun `model picker updates watch bezel shape and closes modal`() = runTest {
        assertFalse(viewModel.uiState.value.isSquareWatch)

        viewModel.onAction(WatchDisplayUiAction.OpenModelPicker)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.modelPickerVisible)

        viewModel.onAction(WatchDisplayUiAction.SelectWatchModel("watch-huawei-fit3"))
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.modelPickerVisible)
        assertEquals(WatchShape.SQUARE, viewModel.uiState.value.selectedWatchModel.shape)
        assertTrue(viewModel.uiState.value.isSquareWatch)
    }

    @Test
    fun `tile and preview actions navigate directly and toggle preferences`() = runTest {
        viewModel.onAction(WatchDisplayUiAction.OpenPreview)
        assertEquals(FullWatchPreviewRoute, navigator.currentRoute)

        viewModel.onAction(WatchDisplayUiAction.OpenTile(WatchDisplayTile.TEXT_COLOR))
        assertEquals(TextColorSettingsRoute, navigator.currentRoute)

        viewModel.onAction(WatchDisplayUiAction.OpenTile(WatchDisplayTile.INFO))
        assertEquals(ScreenInfoSettingsRoute, navigator.currentRoute)

        viewModel.onAction(WatchDisplayUiAction.OpenTile(WatchDisplayTile.MAP_MODE))
        assertEquals(MapModeSettingsRoute, navigator.currentRoute)

        viewModel.onAction(WatchDisplayUiAction.OpenTile(WatchDisplayTile.VIBRATION))
        assertEquals(GuidanceSettingsRoute, navigator.currentRoute)

        viewModel.onAction(WatchDisplayUiAction.OpenTile(WatchDisplayTile.UNITS))
        viewModel.onAction(WatchDisplayUiAction.OpenTile(WatchDisplayTile.AOD))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.useMiles)
        assertTrue(state.ambient)
    }

    private class FakeClock : MonotonicClock {
        override fun nowMs(): Long = 1_000L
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
