package id.peta.nav.feature.disclosure

import id.peta.nav.data.UiSessionStore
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
class DisclosureViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var viewModel: DisclosureViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        viewModel = DisclosureViewModel(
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
    fun `accept records notification access and opens connection`() = runTest {
        viewModel.onAction(DisclosureUiAction.Accept)
        advanceUntilIdle()

        assertTrue(sessionStore.state.value.readiness.notificationAccess)
        assertTrue(viewModel.uiState.value.acknowledged)
        assertEquals(DisclosureUiEvent.OpenConnection, viewModel.events.first())
        assertEquals("DISCLOSURE_ACCEPTED", fakeLogger.records.single().code)
        assertEquals(LogCategory.LIFECYCLE, fakeLogger.records.single().category)
    }

    @Test
    fun `dismiss emits dismiss event and keeps notification access off`() = runTest {
        viewModel.onAction(DisclosureUiAction.Dismiss)
        advanceUntilIdle()

        assertFalse(sessionStore.state.value.readiness.notificationAccess)
        assertFalse(viewModel.uiState.value.acknowledged)
        assertEquals(DisclosureUiEvent.Dismiss, viewModel.events.first())
        assertEquals("DISCLOSURE_DISMISSED", fakeLogger.records.single().code)
    }

    @Test
    fun `placeholder state uses session locale`() {
        assertEquals(sessionStore.state.value.preferences.locale, viewModel.uiState.value.locale)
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
