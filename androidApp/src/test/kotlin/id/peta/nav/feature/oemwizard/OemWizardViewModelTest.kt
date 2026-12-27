package id.peta.nav.feature.oemwizard

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.core.platform.OemManufacturer
import id.peta.nav.core.platform.PermissionSnapshot
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.ConnectionRoute
import id.peta.nav.navigation.OemWizardRoute
import id.peta.nav.navigation.testNavigator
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
class OemWizardViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var navigator: Navigator
    private lateinit var viewModel: OemWizardViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        navigator = testNavigator(startRoute = ConnectionRoute)
        navigator.navigate(OemWizardRoute)
        viewModel = OemWizardViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            logger = fakeLogger,
            sessionStore = sessionStore,
            detectedOem = OemManufacturer.XIAOMI,
            navigator = navigator,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `default state starts on detected oem with three unchecked steps`() {
        val state = viewModel.uiState.value
        assertEquals(OemManufacturer.XIAOMI, state.selectedOem)
        assertEquals(6, state.tabs.size)
        assertEquals(OemWizardContent.STEP_COUNT, state.steps.size)
        assertTrue(state.steps.none { it.checked })
        assertFalse(state.completed)
        assertFalse(sessionStore.state.value.readiness.batteryUnrestricted)
    }

    @Test
    fun `selecting an oem tab swaps step copy to that oem`() = runTest {
        viewModel.onAction(OemWizardUiAction.SelectOem(OemManufacturer.SAMSUNG))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(OemManufacturer.SAMSUNG, state.selectedOem)
        assertEquals(LangKeys.OEM_WIZARD_SAMSUNG_STEP1_TITLE, state.steps.first().titleKey)
        assertEquals("OEM_WIZARD_TAB_SELECTED", fakeLogger.records.last().code)
    }

    @Test
    fun `checking every step completes wizard, marks battery exemption healthy, and pops back`() = runTest {
        val stepIds = viewModel.uiState.value.steps.map { it.id }
        assertEquals(listOf(0, 1, 2), stepIds)

        stepIds.dropLast(1).forEach { id ->
            viewModel.onAction(OemWizardUiAction.ToggleStep(id))
            assertFalse(viewModel.uiState.value.completed)
            assertFalse(sessionStore.state.value.readiness.batteryUnrestricted)
            assertEquals(OemWizardRoute, navigator.currentRoute)
        }
        assertTrue(viewModel.uiState.value.steps.take(2).all { it.checked })

        viewModel.onAction(OemWizardUiAction.ToggleStep(stepIds.last()))

        assertTrue(viewModel.uiState.value.completed)
        assertTrue(viewModel.uiState.value.steps.all { it.checked })
        assertTrue(sessionStore.state.value.readiness.batteryUnrestricted)
        assertEquals(ConnectionRoute, navigator.currentRoute)
        assertEquals("OEM_WIZARD_COMPLETED", fakeLogger.records.last().code)
    }

    @Test
    fun `unchecking a completed step clears battery exemption`() = runTest {
        listOf(0, 1, 2).forEach { viewModel.onAction(OemWizardUiAction.ToggleStep(it)) }
        assertTrue(sessionStore.state.value.readiness.batteryUnrestricted)

        viewModel.onAction(OemWizardUiAction.ToggleStep(1))

        assertFalse(viewModel.uiState.value.completed)
        assertFalse(viewModel.uiState.value.steps[1].checked)
        assertFalse(sessionStore.state.value.readiness.batteryUnrestricted)
    }

    @Test
    fun `unknown step id is ignored`() = runTest {
        viewModel.onAction(OemWizardUiAction.ToggleStep(9))

        assertTrue(viewModel.uiState.value.steps.none { it.checked })
        assertTrue(fakeLogger.records.isEmpty())
    }

    @Test
    fun `every oem tab exposes three distinct step keys`() {
        OemWizardContent.tabs.forEach { tab ->
            val steps = OemWizardContent.stepsFor(tab.oem, emptySet())
            assertEquals(OemWizardContent.STEP_COUNT, steps.size)
            assertTrue(steps.all { it.titleKey.name.startsWith("OEM_WIZARD_") })
            assertTrue(steps.all { it.bodyKey.name.startsWith("OEM_WIZARD_") })
        }
    }

    @Test
    fun `open system settings emits battery settings event for selected oem`() = runTest {
        viewModel.onAction(OemWizardUiAction.SelectOem(OemManufacturer.SAMSUNG))
        viewModel.onAction(OemWizardUiAction.OpenSystemSettings)

        assertEquals(
            OemWizardUiEvent.OpenBatterySettings(OemManufacturer.SAMSUNG),
            viewModel.events.first(),
        )
        assertEquals("OEM_WIZARD_OPEN_SETTINGS", fakeLogger.records.last().code)
    }

    @Test
    fun `system battery exemption updates wizard state`() = runTest {
        sessionStore.syncFromSystem(
            PermissionSnapshot(
                notificationAccess = false,
                postNotificationsGranted = false,
                promotedNotificationsAllowed = false,
                bluetoothGranted = false,
                batteryUnrestricted = true,
                appNotPaused = false,
                mapsInstalled = false,
            ),
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.systemBatteryExempt)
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
