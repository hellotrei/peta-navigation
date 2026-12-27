package id.peta.nav.feature.connection

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ConnectionRoute
import id.peta.nav.navigation.IllustratedGuideRoute
import id.peta.nav.navigation.NearbyWatchesRoute
import id.peta.nav.navigation.OemWizardRoute
import id.peta.nav.navigation.PocketTestRoute
import id.peta.nav.navigation.RecoveryStatusRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.model.WatchBrand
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var navigator: Navigator
    private lateinit var viewModel: ConnectionViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        navigator = testNavigator(startRoute = ConnectionRoute)
        viewModel = ConnectionViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            clock = FakeClock(),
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
    fun `default state flags phone and watch as needing setup`() {
        val state = viewModel.uiState.value
        assertFalse(state.phoneReady)
        assertFalse(state.watchReady)
        assertFalse(state.linkDropped)
        assertNull(state.watchName)
        assertTrue(state.reposterEnabled)
    }

    @Test
    fun `phone only reads ready when notification access and battery exemption are both granted`() = runTest {
        sessionStore.setNotificationAccess(true)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.phoneReady)

        sessionStore.setBatteryUnrestricted(true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.phoneReady)
    }

    @Test
    fun `paired watch transitions watch row to ready`() = runTest {
        sessionStore.pairWatch(
            id = "watch-1",
            brand = WatchBrand.WEAR_OS,
            displayName = "Galaxy Watch 7",
            negotiatedMtu = 247,
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.watchReady)
        assertEquals("Galaxy Watch 7", state.watchName)
        assertFalse(state.linkDropped)
    }

    @Test
    fun `simulated disconnect shows link drop banner and clears ready row`() = runTest {
        sessionStore.pairWatch(
            id = "watch-1",
            brand = WatchBrand.WEAR_OS,
            displayName = "Galaxy Watch 7",
            negotiatedMtu = 247,
        )
        advanceUntilIdle()

        sessionStore.setWatchLinked(false)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.linkDropped)
        assertFalse(state.watchReady)

        sessionStore.unpairWatch()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.linkDropped)
    }

    @Test
    fun `reposter toggle flips ui state and session preference`() = runTest {
        viewModel.onAction(ConnectionUiAction.SetReposterEnabled(false))
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.reposterEnabled)
        assertFalse(sessionStore.state.value.preferences.reposterEnabled)

        viewModel.onAction(ConnectionUiAction.SetReposterEnabled(true))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.reposterEnabled)
        assertTrue(sessionStore.state.value.preferences.reposterEnabled)
        assertEquals("REPOSTER_TOGGLED", fakeLogger.records.last().code)
    }

    @Test
    fun `actions navigate directly via navigator`() = runTest {
        viewModel.onAction(ConnectionUiAction.OpenWatchPicker)
        assertEquals(NearbyWatchesRoute, navigator.currentRoute)

        viewModel.onAction(ConnectionUiAction.OpenOemWizard)
        assertEquals(OemWizardRoute, navigator.currentRoute)

        viewModel.onAction(ConnectionUiAction.OpenIllustratedGuide)
        assertEquals(IllustratedGuideRoute, navigator.currentRoute)

        viewModel.onAction(ConnectionUiAction.OpenRecovery)
        assertEquals(RecoveryStatusRoute, navigator.currentRoute)

        viewModel.onAction(ConnectionUiAction.RunPocketPing)
        assertEquals(PocketTestRoute, navigator.currentRoute)
        assertEquals("PING_REQUESTED", fakeLogger.records.last().code)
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
