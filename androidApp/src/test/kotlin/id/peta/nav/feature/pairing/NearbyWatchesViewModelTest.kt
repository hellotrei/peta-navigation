package id.peta.nav.feature.pairing

import android.Manifest
import id.peta.nav.core.navigation.Navigator
import id.peta.nav.core.platform.PermissionSnapshot
import id.peta.nav.core.platform.SystemPermissionProbe
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ConnectionRoute
import id.peta.nav.navigation.DisclosureRoute
import id.peta.nav.navigation.NearbyWatchesRoute
import id.peta.nav.navigation.WelcomeRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.engine.WatchSessionStateMachine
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NearbyWatchesViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var stateMachine: WatchSessionStateMachine
    private lateinit var fakeProbe: FakePermissionProbe
    private lateinit var navigator: Navigator
    private lateinit var viewModel: NearbyWatchesViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        stateMachine = WatchSessionStateMachine()
        fakeProbe = FakePermissionProbe()
        navigator = testNavigator(startRoute = WelcomeRoute)
        navigator.navigate(NearbyWatchesRoute)
        viewModel = buildViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel(): NearbyWatchesViewModel = NearbyWatchesViewModel(
        dispatchers = FakeDispatcherProvider(testDispatcher),
        clock = FakeClock(),
        logger = fakeLogger,
        sessionStore = sessionStore,
        sessionStateMachine = stateMachine,
        permissionProbe = fakeProbe,
        navigator = navigator,
    )

    @Test
    fun `starts scanning with simulated nearby watches`() {
        val state = viewModel.uiState.value
        assertTrue(state.scanning)
        assertFalse(state.bluetoothPermissionRequired)
        assertEquals(5, state.watches.size)
        assertNull(state.selectedId)
    }

    @Test
    fun `missing bluetooth permissions emit request event and pause scanning`() = runTest {
        fakeProbe.missingBt = listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        val vm = buildViewModel()

        assertFalse(vm.uiState.value.scanning)
        assertTrue(vm.uiState.value.bluetoothPermissionRequired)
        val event = vm.events.first() as NearbyWatchesUiEvent.RequestBluetoothPermissions
        assertEquals(
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT),
            event.permissions,
        )
        assertEquals("PAIRING_BT_PERM_REQUESTED", fakeLogger.records.last().code)
    }

    @Test
    fun `selecting wear watch without bluetooth permission re-requests instead of pairing`() = runTest {
        fakeProbe.missingBt = listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        val vm = buildViewModel()
        vm.events.first()

        vm.onAction(NearbyWatchesUiAction.SelectWatch("watch-wear"))

        assertNull(sessionStore.state.value.pairedWatch)
        assertEquals(NearbyWatchesRoute, navigator.currentRoute)
        assertTrue(vm.events.first() is NearbyWatchesUiEvent.RequestBluetoothPermissions)
    }

    @Test
    fun `selecting universal reposter succeeds even without bluetooth permissions`() = runTest {
        fakeProbe.missingBt = listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        val vm = buildViewModel()

        vm.onAction(NearbyWatchesUiAction.SelectWatch("watch-lite"))

        assertEquals("Redmi Watch 4", sessionStore.state.value.pairedWatch?.displayName)
        assertEquals(DisclosureRoute, navigator.currentRoute)
    }

    @Test
    fun `permission result updates scanning state and logs outcome`() = runTest {
        fakeProbe.missingBt = listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        val vm = buildViewModel()

        vm.onAction(NearbyWatchesUiAction.PermissionResult(allGranted = false))
        assertFalse(vm.uiState.value.scanning)
        assertTrue(vm.uiState.value.bluetoothPermissionRequired)
        assertFalse(sessionStore.state.value.readiness.bluetoothPermissionsGranted)
        assertEquals("PAIRING_BT_PERM_DENIED", fakeLogger.records.last().code)

        vm.onAction(NearbyWatchesUiAction.PermissionResult(allGranted = true))
        assertTrue(vm.uiState.value.scanning)
        assertFalse(vm.uiState.value.bluetoothPermissionRequired)
        assertTrue(sessionStore.state.value.readiness.bluetoothPermissionsGranted)
        assertEquals("PAIRING_BT_PERM_GRANTED", fakeLogger.records.last().code)
    }

    @Test
    fun `selecting a watch pairs device, completes handshake, and opens disclosure`() = runTest {
        viewModel.onAction(NearbyWatchesUiAction.SelectWatch("watch-wear"))

        val paired = sessionStore.state.value.pairedWatch
        assertNotNull(paired)
        assertEquals("watch-wear:…BE:00", paired?.id)
        assertEquals("Galaxy Watch 7", paired?.displayName)
        assertEquals(247, paired?.negotiatedMtu)
        assertTrue(sessionStore.state.value.readiness.watchLinked)
        assertEquals(WatchSessionState.READY, stateMachine.current().state)

        val state = viewModel.uiState.value
        assertEquals("watch-wear", state.selectedId)
        assertFalse(state.scanning)
        assertEquals(DisclosureRoute, navigator.currentRoute)
    }

    @Test
    fun `selecting a watch with notification access granted opens connection`() = runTest {
        sessionStore.setNotificationAccess(true)
        viewModel = buildViewModel()

        viewModel.onAction(NearbyWatchesUiAction.SelectWatch("watch-lite"))

        assertEquals("Redmi Watch 4", sessionStore.state.value.pairedWatch?.displayName)
        assertEquals(ConnectionRoute, navigator.currentRoute)
    }

    @Test
    fun `rescan resets selection and returns to scanning`() = runTest {
        viewModel.onAction(NearbyWatchesUiAction.SelectWatch("watch-sport"))
        viewModel.onAction(NearbyWatchesUiAction.Rescan)

        val state = viewModel.uiState.value
        assertTrue(state.scanning)
        assertNull(state.selectedId)
        assertEquals(5, state.watches.size)
        assertEquals("PAIRING_RESCAN", fakeLogger.records.last().code)
    }

    @Test
    fun `skip advances onboarding without pairing`() = runTest {
        viewModel.onAction(NearbyWatchesUiAction.Skip)

        assertNull(sessionStore.state.value.pairedWatch)
        assertEquals(DisclosureRoute, navigator.currentRoute)
        assertEquals("PAIRING_SKIPPED", fakeLogger.records.single().code)
    }

    @Test
    fun `close pops back stack`() = runTest {
        viewModel.onAction(NearbyWatchesUiAction.Close)

        assertEquals(WelcomeRoute, navigator.currentRoute)
        assertEquals("PAIRING_DISMISSED", fakeLogger.records.single().code)
    }

    private class FakePermissionProbe(
        var missingBt: List<String> = emptyList(),
    ) : SystemPermissionProbe {
        override fun snapshot() = PermissionSnapshot(
            notificationAccess = false,
            postNotificationsGranted = true,
            promotedNotificationsAllowed = true,
            bluetoothGranted = missingBt.isEmpty(),
            batteryUnrestricted = false,
            appNotPaused = false,
            mapsInstalled = false,
        )

        override fun isGranted(permission: String): Boolean = permission !in missingBt
        override fun missingBluetoothPermissions(): List<String> = missingBt
        override fun missingNotificationPermissions(): List<String> = emptyList()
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
