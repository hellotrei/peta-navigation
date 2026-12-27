package id.peta.nav.feature.settings.display

import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.model.MapOrientation
import id.peta.nav.shared.model.MapStyleMode
import id.peta.nav.shared.model.MapZoomLevel
import id.peta.nav.shared.model.WatchAccentColor
import id.peta.nav.shared.model.WatchDisplayMode
import id.peta.nav.shared.model.WatchHudStyle
import id.peta.nav.shared.model.WatchTextSize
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
class WatchCustomizationViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var logger: FakeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var viewModel: WatchCustomizationViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        logger = FakeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = logger)
        viewModel = WatchCustomizationViewModel(
            dispatchers = FakeDispatchers(testDispatcher),
            logger = logger,
            sessionStore = sessionStore,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `text and color updates apply and reset cleanly`() = runTest {
        viewModel.onAction(WatchCustomizationUiAction.SetTextSize(WatchTextSize.LARGE))
        viewModel.onAction(WatchCustomizationUiAction.SetAccentColor(WatchAccentColor.CYAN))
        viewModel.onAction(WatchCustomizationUiAction.SetStreetTwoLines(false))
        viewModel.onAction(WatchCustomizationUiAction.SetBoldDistance(false))
        advanceUntilIdle()

        val updated = viewModel.uiState.value
        assertEquals(WatchTextSize.LARGE, updated.textSize)
        assertEquals(WatchAccentColor.CYAN, updated.accentColor)
        assertFalse(updated.streetTwoLines)
        assertFalse(updated.boldDistance)

        viewModel.onAction(WatchCustomizationUiAction.ResetTextColor)
        advanceUntilIdle()

        val reset = viewModel.uiState.value
        assertEquals(WatchTextSize.NORMAL, reset.textSize)
        assertEquals(WatchAccentColor.EMERALD, reset.accentColor)
        assertTrue(reset.streetTwoLines)
        assertTrue(reset.boldDistance)
    }

    @Test
    fun `screen info checklist updates active count`() = runTest {
        assertEquals(4, viewModel.uiState.value.activeInfoCount)

        viewModel.onAction(WatchCustomizationUiAction.SetShowStepIndex(true))
        viewModel.onAction(WatchCustomizationUiAction.SetShowEta(false))
        advanceUntilIdle()

        assertEquals(4, viewModel.uiState.value.activeInfoCount)
        assertTrue(viewModel.uiState.value.showStepIndex)
        assertFalse(viewModel.uiState.value.showEta)
        assertFalse(sessionStore.state.value.preferences.showCenterEta)
    }

    @Test
    fun `map mode preferences persist in session store`() = runTest {
        viewModel.onAction(WatchCustomizationUiAction.SetMapOrientation(MapOrientation.NORTH_UP))
        viewModel.onAction(WatchCustomizationUiAction.SetMapZoomLevel(MapZoomLevel.NEAR))
        viewModel.onAction(WatchCustomizationUiAction.SetMapStyleMode(MapStyleMode.CONTRAST))
        viewModel.onAction(WatchCustomizationUiAction.SetAutoAodOnMap(false))
        viewModel.onAction(WatchCustomizationUiAction.SetHideSmallLabels(false))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(MapOrientation.NORTH_UP, state.mapOrientation)
        assertEquals(MapZoomLevel.NEAR, state.mapZoomLevel)
        assertEquals(MapStyleMode.CONTRAST, state.mapStyleMode)
        assertFalse(state.autoAodOnMap)
        assertFalse(state.hideSmallLabels)
    }

    @Test
    fun `full preview switches shape, aod, style and emits actions`() = runTest {
        viewModel.onAction(WatchCustomizationUiAction.SelectPreviewShape(isSquare = true, ambient = false))
        viewModel.onAction(WatchCustomizationUiAction.SelectPreviewStyle(WatchDisplayMode.HUD, WatchHudStyle.CAPSULE))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSquarePreview)
        assertEquals(WatchDisplayMode.HUD, viewModel.uiState.value.displayMode)
        assertEquals(WatchHudStyle.CAPSULE, viewModel.uiState.value.hudStyle)
        assertFalse(viewModel.uiState.value.ambient)

        viewModel.onAction(WatchCustomizationUiAction.SelectPreviewShape(isSquare = false, ambient = true))
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isSquarePreview)
        assertTrue(viewModel.uiState.value.ambient)

        viewModel.onAction(WatchCustomizationUiAction.TestVibration)
        advanceUntilIdle()
        assertEquals(WatchCustomizationUiEvent.OpenGuidance, viewModel.events.first())

        viewModel.onAction(WatchCustomizationUiAction.OpenSimulation)
        advanceUntilIdle()
        assertEquals(WatchCustomizationUiEvent.OpenDemoMode, viewModel.events.first())
    }

    private class FakeClock : MonotonicClock {
        override fun nowMs(): Long = 1_000L
    }

    private class FakeDispatchers(d: CoroutineDispatcher) : DispatcherProvider {
        override val main: CoroutineDispatcher = d
        override val io: CoroutineDispatcher = d
        override val default: CoroutineDispatcher = d
    }

    private class FakeLogger : SafeLogger {
        override fun event(category: LogCategory, code: String, metrics: Map<String, Long>) = Unit
    }
}
