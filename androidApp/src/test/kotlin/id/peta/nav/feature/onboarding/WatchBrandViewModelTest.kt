package id.peta.nav.feature.onboarding

import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.model.WatchBrand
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
class WatchBrandViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var viewModel: WatchBrandViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        viewModel = buildViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel(): WatchBrandViewModel = WatchBrandViewModel(
        dispatchers = FakeDispatcherProvider(testDispatcher),
        logger = fakeLogger,
        sessionStore = sessionStore,
    )

    @Test
    fun `shows five ecosystem cards with one re-poster mode`() {
        val state = viewModel.uiState.value
        assertEquals(5, state.brands.size)
        assertEquals(WatchBrand.WEAR_OS, state.brands.first().brand)
        assertEquals(
            listOf(BrandConnectionMode.RE_POSTER),
            state.brands.filter { it.mode == BrandConnectionMode.RE_POSTER }.map { it.mode },
        )
        assertEquals(
            listOf(WatchBrand.UNIVERSAL_REPOSTER),
            state.brands.filter { it.mode == BrandConnectionMode.RE_POSTER }.map { it.brand },
        )
        assertEquals(listOf(WatchBrand.WEAR_OS), state.brands.filter { it.recommended }.map { it.brand })
    }

    @Test
    fun `every direct sdk brand routes to nearby watches without enabling re-poster`() = runTest {
        val directBrands = listOf(
            WatchBrand.WEAR_OS,
            WatchBrand.GARMIN,
            WatchBrand.HUAWEI,
            WatchBrand.AMAZFIT,
        )
        directBrands.forEach { brand ->
            val store = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
            val vm = WatchBrandViewModel(
                dispatchers = FakeDispatcherProvider(testDispatcher),
                logger = fakeLogger,
                sessionStore = store,
            )

            vm.onAction(WatchBrandUiAction.SelectBrand(brand))
            advanceUntilIdle()

            assertEquals(WatchBrandUiEvent.OpenNearbyWatches, vm.events.first())
            assertEquals(brand, vm.uiState.value.selectedBrand)
            assertEquals(brand, store.state.value.selectedBrand)
            assertFalse(store.state.value.preferences.reposterEnabled)
        }
    }

    @Test
    fun `universal re-poster brand enables re-poster mode and routes to connection`() = runTest {
        viewModel.onAction(WatchBrandUiAction.SelectBrand(WatchBrand.UNIVERSAL_REPOSTER))
        advanceUntilIdle()

        assertEquals(WatchBrandUiEvent.OpenConnection, viewModel.events.first())
        assertEquals(WatchBrand.UNIVERSAL_REPOSTER, sessionStore.state.value.selectedBrand)
        assertTrue(sessionStore.state.value.preferences.reposterEnabled)
        assertEquals(WatchBrand.UNIVERSAL_REPOSTER, viewModel.uiState.value.selectedBrand)
        assertEquals("BRAND_PICKED", fakeLogger.records.last().code)
    }

    @Test
    fun `brand without a card is ignored`() = runTest {
        viewModel.onAction(WatchBrandUiAction.SelectBrand(WatchBrand.APPLE_WATCH))
        advanceUntilIdle()

        assertEquals(null, viewModel.uiState.value.selectedBrand)
        assertEquals(null, sessionStore.state.value.selectedBrand)
        assertTrue(fakeLogger.records.isEmpty())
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
