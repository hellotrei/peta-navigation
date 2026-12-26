package id.peta.nav.feature.home

import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.i18n.AppLocale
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
import kotlinx.coroutines.test.TestScope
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
class HomeViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeMonotonicClock(now = 4_200L), logger = fakeLogger)
        viewModel = HomeViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            logger = fakeLogger,
            sessionStore = sessionStore,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is ID locale, auto-start on, six diagnostics pending`() {
        val state = viewModel.uiState.value
        assertEquals(AppLocale.ID, state.locale)
        assertTrue(state.autoStartMirroring)
        assertEquals(0, state.diagReadyCount)
        assertEquals(6, state.diagTotalCount)
        assertEquals(6, state.pendingCount)
        assertFalse(state.allReady)
        assertEquals(null, state.watchName)
    }

    @Test
    fun `auto-start toggle flips state and logs the change`() = runTest {
        viewModel.onAction(HomeUiAction.SetAutoStart(false))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.autoStartMirroring)
        val record = fakeLogger.records.last()
        assertEquals("AUTO_START_TOGGLED", record.code)
        assertEquals(0L, record.metrics["enabled"])

        viewModel.onAction(HomeUiAction.SetAutoStart(true))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.autoStartMirroring)
        assertEquals(1L, fakeLogger.records.last().metrics["enabled"])
    }

    @Test
    fun `diagnostics count follows session readiness`() = runTest {
        sessionStore.setNotificationAccess(granted = true)
        sessionStore.setBatteryUnrestricted(granted = true)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.diagReadyCount)
        assertEquals(6, state.diagTotalCount)
        assertEquals(4, state.pendingCount)
        assertTrue(state.notificationAccess)
        assertFalse(state.allReady)

        sessionStore.updateReadiness {
            it.copy(
                watchLinked = true,
                mapsChannelReady = true,
                appNotPaused = true,
                liveUpdatesReady = true,
            )
        }
        advanceUntilIdle()

        assertEquals(6, viewModel.uiState.value.diagReadyCount)
        assertTrue(viewModel.uiState.value.allReady)
        assertEquals(0, viewModel.uiState.value.pendingCount)
    }

    @Test
    fun `paired watch name is surfaced on the device card`() = runTest {
        sessionStore.pairWatch(
            id = "watch-1",
            brand = WatchBrand.WEAR_OS,
            displayName = "Pixel Watch 3",
            negotiatedMtu = 247,
        )
        advanceUntilIdle()

        assertEquals("Pixel Watch 3", viewModel.uiState.value.watchName)
        assertEquals(1, viewModel.uiState.value.diagReadyCount)
    }

    @Test
    fun `each card emits its navigation event`() = runTest {
        assertNavEvent(HomeUiAction.StartTrip, HomeUiEvent.OpenTripStart)
        assertNavEvent(HomeUiAction.OpenDevice, HomeUiEvent.OpenConnection)
        assertNavEvent(HomeUiAction.OpenDiagnostics, HomeUiEvent.OpenDiagnostics)
        assertNavEvent(HomeUiAction.OpenMirroring, HomeUiEvent.OpenMirroring)
    }

    private suspend fun TestScope.assertNavEvent(action: HomeUiAction, expected: HomeUiEvent) {
        viewModel.onAction(action)
        advanceUntilIdle()
        assertEquals(expected, viewModel.events.first())
    }

    private class FakeDispatcherProvider(dispatcher: CoroutineDispatcher) : DispatcherProvider {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }

    private class FakeMonotonicClock(private val now: Long) : MonotonicClock {
        override fun nowMs(): Long = now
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
