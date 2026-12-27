package id.peta.nav.feature.settings

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.feature.settings.privacy.AboutUiAction
import id.peta.nav.feature.settings.privacy.OtaUpdatesUiAction
import id.peta.nav.feature.settings.privacy.PrivacyAboutViewModel
import id.peta.nav.feature.settings.privacy.PrivacySettingsUiAction
import id.peta.nav.navigation.AboutRoute
import id.peta.nav.navigation.OtaUpdatesRoute
import id.peta.nav.navigation.PrivacySettingsRoute
import id.peta.nav.navigation.SettingsRoute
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacyAboutViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var navigator: Navigator
    private lateinit var viewModel: PrivacyAboutViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        sessionStore.updatePreferences { it.copy(locale = AppLocale.EN, useMiles = true, asciiMode = true) }
        navigator = testNavigator(startRoute = SettingsRoute)
        viewModel = PrivacyAboutViewModel(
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
    fun `telemetry opt-in defaults off`() {
        assertFalse(viewModel.privacyState.value.telemetryOptIn)
        assertFalse(sessionStore.state.value.preferences.telemetryOptIn)
    }

    @Test
    fun `telemetry opt-in persists and logs once per change`() = runTest {
        viewModel.onPrivacyAction(PrivacySettingsUiAction.SetTelemetryOptIn(true))
        advanceUntilIdle()

        assertTrue(sessionStore.state.value.preferences.telemetryOptIn)
        assertTrue(viewModel.privacyState.value.telemetryOptIn)
        assertEquals(1, fakeLogger.records.count { it.code == "PRIVACY_TELEMETRY_TOGGLED" })

        viewModel.onPrivacyAction(PrivacySettingsUiAction.SetTelemetryOptIn(false))
        advanceUntilIdle()

        assertFalse(viewModel.privacyState.value.telemetryOptIn)
        assertEquals(2, fakeLogger.records.count { it.code == "PRIVACY_TELEMETRY_TOGGLED" })
    }

    @Test
    fun `clear local data resets preferences but keeps picked language`() = runTest {
        viewModel.onPrivacyAction(PrivacySettingsUiAction.SetTelemetryOptIn(true))
        advanceUntilIdle()
        assertTrue(viewModel.privacyState.value.telemetryOptIn)

        viewModel.onPrivacyAction(PrivacySettingsUiAction.ClearLocalData)
        advanceUntilIdle()

        val prefs = sessionStore.state.value.preferences
        assertFalse(prefs.telemetryOptIn)
        assertFalse(prefs.useMiles)
        assertFalse(prefs.asciiMode)
        assertTrue(prefs.reposterEnabled)
        assertEquals(AppLocale.EN, prefs.locale)
        assertTrue(viewModel.privacyState.value.localDataCleared)
        assertEquals(1, fakeLogger.records.count { it.code == "PRIVACY_LOCAL_DATA_CLEARED" })
    }

    @Test
    fun `check update marks checked and logs pack health`() = runTest {
        val state = viewModel.otaState.value
        assertFalse(state.checked)
        assertEquals(1, state.packVersion)
        assertTrue(state.packHealthy)

        viewModel.onOtaAction(OtaUpdatesUiAction.CheckUpdate)
        advanceUntilIdle()

        assertTrue(viewModel.otaState.value.checked)
        val record = fakeLogger.records.single { it.code == "OTA_UPDATE_CHECKED" }
        assertEquals(state.packVersion.toLong(), record.metrics["pack_version"])
        assertEquals(1L, record.metrics["healthy"])
    }

    @Test
    fun `about reports app version`() {
        assertEquals("0.1.0", viewModel.aboutState.value.versionName)
    }

    @Test
    fun `dismiss actions pop back stack for each screen`() = runTest {
        navigator.navigate(PrivacySettingsRoute)
        viewModel.onPrivacyAction(PrivacySettingsUiAction.Dismiss)
        assertEquals(SettingsRoute, navigator.currentRoute)

        navigator.navigate(OtaUpdatesRoute)
        viewModel.onOtaAction(OtaUpdatesUiAction.Dismiss)
        assertEquals(SettingsRoute, navigator.currentRoute)

        navigator.navigate(AboutRoute)
        viewModel.onAboutAction(AboutUiAction.Dismiss)
        assertEquals(SettingsRoute, navigator.currentRoute)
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
