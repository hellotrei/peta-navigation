package id.peta.nav.feature.welcome

import id.peta.nav.data.UiSessionStore
import id.peta.nav.shared.i18n.AppLocale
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var viewModel: WelcomeViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        viewModel = WelcomeViewModel(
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
    fun `connect watch emits nearby watches event`() = runTest {
        viewModel.onAction(WelcomeUiAction.ConnectWatch)
        advanceUntilIdle()

        assertEquals(WelcomeUiEvent.OpenNearbyWatches, viewModel.events.first())
        assertEquals("WELCOME_CONNECT", fakeLogger.records.single().code)
    }

    @Test
    fun `pick other brand emits watch brand event`() = runTest {
        viewModel.onAction(WelcomeUiAction.PickOtherBrand)
        advanceUntilIdle()

        assertEquals(WelcomeUiEvent.OpenWatchBrand, viewModel.events.first())
        assertEquals("WELCOME_BRAND", fakeLogger.records.single().code)
    }

    @Test
    fun `open reposter emits reposter settings event`() = runTest {
        viewModel.onAction(WelcomeUiAction.OpenReposter)
        advanceUntilIdle()

        assertEquals(WelcomeUiEvent.OpenReposterSettings, viewModel.events.first())
        assertEquals("WELCOME_REPOSTER", fakeLogger.records.single().code)
    }

    @Test
    fun `open demo emits demo mode event`() = runTest {
        viewModel.onAction(WelcomeUiAction.OpenDemo)
        advanceUntilIdle()

        assertEquals(WelcomeUiEvent.OpenDemoMode, viewModel.events.first())
        assertEquals("WELCOME_DEMO", fakeLogger.records.single().code)
    }

    @Test
    fun `locale updates reactively when session preferences change`() = runTest {
        assertEquals(AppLocale.ID, viewModel.uiState.value.locale)

        sessionStore.updatePreferences { it.copy(locale = AppLocale.EN) }
        advanceUntilIdle()

        assertEquals(AppLocale.EN, viewModel.uiState.value.locale)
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
