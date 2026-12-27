package id.peta.nav.feature.guide

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ConnectionRoute
import id.peta.nav.navigation.IllustratedGuideRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.model.GuideOemBrand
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
class IllustratedGuideViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var sessionStore: UiSessionStore
    private lateinit var navigator: Navigator
    private lateinit var viewModel: IllustratedGuideViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        val logger = object : SafeLogger {
            override fun event(category: LogCategory, code: String, metrics: Map<String, Long>) = Unit
        }
        sessionStore = UiSessionStore(clock = object : MonotonicClock { override fun nowMs(): Long = 1_000L }, logger = logger)
        navigator = testNavigator(startRoute = ConnectionRoute)
        navigator.navigate(IllustratedGuideRoute)
        viewModel = IllustratedGuideViewModel(
            dispatchers = FakeDispatchers(testDispatcher),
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
    fun `switching oem brand persists preference and resets to step zero`() = runTest {
        viewModel.onAction(IllustratedGuideUiAction.NextStep)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.stepIndex)

        viewModel.onAction(IllustratedGuideUiAction.SelectBrand(GuideOemBrand.SAMSUNG))
        advanceUntilIdle()

        assertEquals(GuideOemBrand.SAMSUNG, viewModel.uiState.value.selectedBrand)
        assertEquals(GuideOemBrand.SAMSUNG, sessionStore.state.value.preferences.guideOemBrand)
        assertEquals(0, viewModel.uiState.value.stepIndex)
    }

    @Test
    fun `next advances through three steps and pops back on last step`() = runTest {
        assertFalse(viewModel.uiState.value.isLastStep)

        viewModel.onAction(IllustratedGuideUiAction.NextStep)
        viewModel.onAction(IllustratedGuideUiAction.NextStep)
        assertTrue(viewModel.uiState.value.isLastStep)
        assertEquals(2, viewModel.uiState.value.stepIndex)

        viewModel.onAction(IllustratedGuideUiAction.NextStep)
        assertEquals(ConnectionRoute, navigator.currentRoute)
    }

    @Test
    fun `skip pops back immediately`() = runTest {
        viewModel.onAction(IllustratedGuideUiAction.Skip)
        assertEquals(ConnectionRoute, navigator.currentRoute)
    }

    private class FakeDispatchers(d: CoroutineDispatcher) : DispatcherProvider {
        override val main: CoroutineDispatcher = d
        override val io: CoroutineDispatcher = d
        override val default: CoroutineDispatcher = d
    }
}
