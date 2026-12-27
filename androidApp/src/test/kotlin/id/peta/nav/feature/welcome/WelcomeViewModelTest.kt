package id.peta.nav.feature.welcome

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.feature.demo.api.DemoModeRoute
import id.peta.nav.navigation.NearbyWatchesRoute
import id.peta.nav.navigation.ReposterSettingsRoute
import id.peta.nav.navigation.WatchBrandRoute
import id.peta.nav.navigation.WelcomeRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.i18n.AppLocale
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var navigator: Navigator
    private lateinit var viewModel: WelcomeViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        navigator = testNavigator(startRoute = WelcomeRoute)
        viewModel = WelcomeViewModel(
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
    fun `connect watch navigates to nearby watches`() = runTest {
        viewModel.onAction(WelcomeUiAction.ConnectWatch)
        assertEquals(NearbyWatchesRoute, navigator.currentRoute)
        assertEquals("WELCOME_CONNECT", fakeLogger.records.single().code)
    }

    @Test
    fun `pick other brand navigates to watch brand`() = runTest {
        viewModel.onAction(WelcomeUiAction.PickOtherBrand)
        assertEquals(WatchBrandRoute, navigator.currentRoute)
        assertEquals("WELCOME_BRAND", fakeLogger.records.single().code)
    }

    @Test
    fun `open reposter navigates to reposter settings`() = runTest {
        viewModel.onAction(WelcomeUiAction.OpenReposter)
        assertEquals(ReposterSettingsRoute, navigator.currentRoute)
        assertEquals("WELCOME_REPOSTER", fakeLogger.records.single().code)
    }

    @Test
    fun `open demo navigates to demo mode with active locale`() = runTest {
        viewModel.onAction(WelcomeUiAction.OpenDemo)
        assertEquals(DemoModeRoute(AppLocale.ID.name), navigator.currentRoute)
        assertEquals("WELCOME_DEMO", fakeLogger.records.single().code)
    }

    @Test
    fun `locale updates reactively when session preferences change`() = runTest {
        assertEquals(AppLocale.ID, viewModel.uiState.value.locale)

        sessionStore.updatePreferences { it.copy(locale = AppLocale.EN) }
        advanceUntilIdle()

        assertEquals(AppLocale.EN, viewModel.uiState.value.locale)
        viewModel.onAction(WelcomeUiAction.OpenDemo)
        assertEquals(DemoModeRoute(AppLocale.EN.name), navigator.currentRoute)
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
