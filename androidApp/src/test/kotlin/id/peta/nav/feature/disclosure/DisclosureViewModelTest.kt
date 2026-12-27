package id.peta.nav.feature.disclosure

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ConnectionRoute
import id.peta.nav.navigation.DisclosureRoute
import id.peta.nav.navigation.HomeRoute
import id.peta.nav.navigation.testNavigator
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
    private lateinit var navigator: Navigator
    private lateinit var viewModel: DisclosureViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        navigator = testNavigator(startRoute = HomeRoute)
        navigator.navigate(DisclosureRoute)
        viewModel = DisclosureViewModel(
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
    fun `accept emits settings event without faking access and opens connection`() = runTest {
        viewModel.onAction(DisclosureUiAction.Accept)

        assertFalse(sessionStore.state.value.readiness.notificationAccess)
        assertTrue(viewModel.uiState.value.acknowledged)
        assertEquals(DisclosureUiEvent.OpenNotificationListenerSettings, viewModel.events.first())
        assertEquals(ConnectionRoute, navigator.currentRoute)
        assertEquals("DISCLOSURE_ACCEPTED", fakeLogger.records.single().code)
        assertEquals(LogCategory.LIFECYCLE, fakeLogger.records.single().category)
    }

    @Test
    fun `accept skips settings event when notification access is already granted`() = runTest {
        sessionStore.setNotificationAccess(true)

        viewModel.onAction(DisclosureUiAction.Accept)

        assertTrue(sessionStore.state.value.readiness.notificationAccess)
        assertTrue(viewModel.uiState.value.acknowledged)
        assertEquals(ConnectionRoute, navigator.currentRoute)
        assertEquals("DISCLOSURE_ACCEPTED", fakeLogger.records.single().code)
    }

    @Test
    fun `dismiss pops back stack and keeps notification access off`() = runTest {
        viewModel.onAction(DisclosureUiAction.Dismiss)

        assertFalse(sessionStore.state.value.readiness.notificationAccess)
        assertFalse(viewModel.uiState.value.acknowledged)
        assertEquals(HomeRoute, navigator.currentRoute)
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
