package id.peta.nav.feature.diagnostics

import android.Manifest
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.core.platform.PermissionSnapshot
import id.peta.nav.core.platform.SystemPermissionProbe
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.DiagnosticsRoute
import id.peta.nav.navigation.DisclosureRoute
import id.peta.nav.navigation.HomeRoute
import id.peta.nav.navigation.NearbyWatchesRoute
import id.peta.nav.navigation.OemWizardRoute
import id.peta.nav.navigation.testNavigator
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
class DiagnosticsViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var fakeProbe: FakePermissionProbe
    private lateinit var navigator: Navigator
    private lateinit var viewModel: DiagnosticsViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        fakeProbe = FakePermissionProbe()
        navigator = testNavigator(startRoute = HomeRoute)
        navigator.navigate(DiagnosticsRoute)
        viewModel = DiagnosticsViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            clock = FakeClock(),
            logger = fakeLogger,
            sessionStore = sessionStore,
            permissionProbe = fakeProbe,
            navigator = navigator,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `default state lists six unhealthy indicators with zero score`() {
        val state = viewModel.uiState.value
        assertEquals(6, state.rows.size)
        assertEquals(6, state.totalCount)
        assertEquals(0, state.readyCount)
        assertTrue(state.rows.none { it.isHealthy })
    }

    @Test
    fun `score counts every healthy indicator`() = runTest {
        sessionStore.pairWatch(
            id = "watch-1",
            brand = WatchBrand.WEAR_OS,
            displayName = "Galaxy Watch 7",
            negotiatedMtu = 247,
        )
        sessionStore.setNotificationAccess(true)
        sessionStore.setBatteryUnrestricted(true)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3, state.readyCount)
        assertTrue(state.rows.first { it.id == DiagnosticsId.WATCH_LINK }.isHealthy)
        assertTrue(state.rows.first { it.id == DiagnosticsId.NOTIF_ACCESS }.isHealthy)
        assertTrue(state.rows.first { it.id == DiagnosticsId.BATTERY_OEM }.isHealthy)
        assertFalse(state.rows.first { it.id == DiagnosticsId.MAPS_CHANNEL }.isHealthy)
    }

    @Test
    fun `amber rows navigate to their fix routes`() = runTest {
        viewModel.onAction(DiagnosticsUiAction.FixRow(DiagnosticsId.WATCH_LINK))
        assertEquals(NearbyWatchesRoute, navigator.currentRoute)

        viewModel.onAction(DiagnosticsUiAction.FixRow(DiagnosticsId.NOTIF_ACCESS))
        assertEquals(DisclosureRoute, navigator.currentRoute)

        viewModel.onAction(DiagnosticsUiAction.FixRow(DiagnosticsId.BATTERY_OEM))
        assertEquals(OemWizardRoute, navigator.currentRoute)
        assertEquals("DIAG_FIX_REQUESTED", fakeLogger.records.last().code)
    }

    @Test
    fun `healthy fix route rows do not navigate`() = runTest {
        sessionStore.setNotificationAccess(true)
        advanceUntilIdle()

        viewModel.onAction(DiagnosticsUiAction.FixRow(DiagnosticsId.NOTIF_ACCESS))
        assertEquals(DiagnosticsRoute, navigator.currentRoute)
        assertEquals(1, fakeLogger.records.count { it.code == "DIAG_FIX_REQUESTED" })
    }

    @Test
    fun `system probe rows emit settings and runtime permission events`() = runTest {
        viewModel.onAction(DiagnosticsUiAction.FixRow(DiagnosticsId.MAPS_CHANNEL))
        assertEquals(DiagnosticsUiEvent.OpenMapsNotificationSettings, viewModel.events.first())

        viewModel.onAction(DiagnosticsUiAction.FixRow(DiagnosticsId.APP_NOT_PAUSED))
        assertEquals(DiagnosticsUiEvent.OpenAppDetails, viewModel.events.first())

        fakeProbe.missingNotif = listOf(Manifest.permission.POST_NOTIFICATIONS)
        viewModel.onAction(DiagnosticsUiAction.FixRow(DiagnosticsId.LIVE_UPDATES))
        assertEquals(
            DiagnosticsUiEvent.RequestNotificationPermissions(listOf(Manifest.permission.POST_NOTIFICATIONS)),
            viewModel.events.first(),
        )

        fakeProbe.missingNotif = emptyList()
        viewModel.onAction(DiagnosticsUiAction.FixRow(DiagnosticsId.LIVE_UPDATES))
        assertEquals(DiagnosticsUiEvent.OpenPromotedNotificationSettings, viewModel.events.first())
    }

    @Test
    fun `sync from system raises score to 6 of 6 once paired`() = runTest {
        sessionStore.pairWatch("watch-1", WatchBrand.WEAR_OS, "Galaxy Watch 7", 247)
        sessionStore.syncFromSystem(
            PermissionSnapshot(
                notificationAccess = true,
                postNotificationsGranted = true,
                promotedNotificationsAllowed = true,
                bluetoothGranted = true,
                batteryUnrestricted = true,
                appNotPaused = true,
                mapsInstalled = true,
            ),
        )
        advanceUntilIdle()

        assertEquals(6, viewModel.uiState.value.readyCount)
    }

    private class FakePermissionProbe(
        var missingNotif: List<String> = emptyList(),
    ) : SystemPermissionProbe {
        override fun snapshot() = PermissionSnapshot(
            notificationAccess = false,
            postNotificationsGranted = missingNotif.isEmpty(),
            promotedNotificationsAllowed = true,
            bluetoothGranted = true,
            batteryUnrestricted = false,
            appNotPaused = false,
            mapsInstalled = false,
        )

        override fun isGranted(permission: String): Boolean = permission !in missingNotif
        override fun missingBluetoothPermissions(): List<String> = emptyList()
        override fun missingNotificationPermissions(): List<String> = missingNotif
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
