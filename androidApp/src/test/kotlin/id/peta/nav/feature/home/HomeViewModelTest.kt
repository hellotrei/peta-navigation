package id.peta.nav.feature.home

import id.peta.nav.core.platform.OemManufacturer
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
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
class HomeViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var fakeClock: FakeMonotonicClock
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        fakeClock = FakeMonotonicClock(now = 4_200L)
        viewModel = HomeViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            clock = fakeClock,
            logger = fakeLogger,
            oemManufacturer = OemManufacturer.XIAOMI,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state uses detected OEM label and ID locale`() {
        val state = viewModel.uiState.value
        assertEquals(AppLocale.ID, state.locale)
        assertEquals("XIAOMI", state.oemLabel)
        assertFalse(state.showDisclosure)
        assertEquals(3, state.diagnostics.size)
    }

    @Test
    fun `toggle locale switches between ID and EN`() {
        viewModel.onAction(HomeUiAction.ToggleLocale)
        assertEquals(AppLocale.EN, viewModel.uiState.value.locale)

        viewModel.onAction(HomeUiAction.ToggleLocale)
        assertEquals(AppLocale.ID, viewModel.uiState.value.locale)
    }

    @Test
    fun `run pocket ping logs monotonic timestamp and emits message event`() = runTest {
        viewModel.onAction(HomeUiAction.RunPocketPing)
        advanceUntilIdle()

        val event = viewModel.events.first()
        assertEquals(HomeUiEvent.ShowMessage(LangKeys.HOME_PING_SENT_MSG), event)
        assertEquals(1, fakeLogger.records.size)
        val record = fakeLogger.records.single()
        assertEquals(LogCategory.DIAGNOSTICS, record.category)
        assertEquals("PING_REQUESTED", record.code)
        assertEquals(4_200L, record.metrics["mono_ms"])
    }

    @Test
    fun `open OEM wizard emits placeholder event`() = runTest {
        viewModel.onAction(HomeUiAction.OpenOemWizard)
        advanceUntilIdle()

        assertEquals(HomeUiEvent.ShowMessage(LangKeys.HOME_WIZARD_PLACEHOLDER_MSG), viewModel.events.first())
    }

    @Test
    fun `disclosure dialog toggles and logs acceptance`() {
        viewModel.onAction(HomeUiAction.RequestNotifDisclosure)
        assertTrue(viewModel.uiState.value.showDisclosure)

        viewModel.onAction(HomeUiAction.DismissDisclosure)
        assertFalse(viewModel.uiState.value.showDisclosure)

        viewModel.onAction(HomeUiAction.RequestNotifDisclosure)
        viewModel.onAction(HomeUiAction.AcceptDisclosure)
        assertFalse(viewModel.uiState.value.showDisclosure)
        assertEquals("DISCLOSURE_ACCEPTED", fakeLogger.records.last().code)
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
