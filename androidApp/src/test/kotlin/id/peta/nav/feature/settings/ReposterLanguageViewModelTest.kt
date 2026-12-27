package id.peta.nav.feature.settings

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.feature.settings.language.LanguageSettingsUiAction
import id.peta.nav.feature.settings.language.LanguageSettingsViewModel
import id.peta.nav.feature.settings.reposter.ReposterSettingsUiAction
import id.peta.nav.feature.settings.reposter.ReposterSettingsViewModel
import id.peta.nav.navigation.LanguageSettingsRoute
import id.peta.nav.navigation.ReposterSettingsRoute
import id.peta.nav.navigation.SettingsRoute
import id.peta.nav.navigation.testNavigator
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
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
class ReposterLanguageViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var navigator: Navigator
    private lateinit var reposterViewModel: ReposterSettingsViewModel
    private lateinit var languageViewModel: LanguageSettingsViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeClock(), logger = fakeLogger)
        navigator = testNavigator(startRoute = SettingsRoute)
        reposterViewModel = ReposterSettingsViewModel(
            dispatchers = FakeDispatcherProvider(testDispatcher),
            logger = fakeLogger,
            sessionStore = sessionStore,
            navigator = navigator,
        )
        languageViewModel = LanguageSettingsViewModel(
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
    fun `reposter defaults on with symbol arrow preview`() {
        val state = reposterViewModel.uiState.value
        assertTrue(state.reposterEnabled)
        assertFalse(state.asciiMode)
        assertEquals(LangKeys.REPOSTER_PREVIEW_UNICODE, state.previewArrowKey)
    }

    @Test
    fun `ascii toggle persists and switches the preview card to plain arrow`() = runTest {
        reposterViewModel.onAction(ReposterSettingsUiAction.SetAsciiMode(true))
        advanceUntilIdle()

        assertTrue(sessionStore.state.value.preferences.asciiMode)
        val asciiKey = reposterViewModel.uiState.value.previewArrowKey
        assertEquals(LangKeys.REPOSTER_PREVIEW_ASCII, asciiKey)
        assertEquals("<- 150 m", LangProvider.get(asciiKey, AppLocale.ID))

        reposterViewModel.onAction(ReposterSettingsUiAction.SetAsciiMode(false))
        advanceUntilIdle()

        assertFalse(sessionStore.state.value.preferences.asciiMode)
        val unicodeKey = reposterViewModel.uiState.value.previewArrowKey
        assertEquals(LangKeys.REPOSTER_PREVIEW_UNICODE, unicodeKey)
        assertEquals("← 150 m", LangProvider.get(unicodeKey, AppLocale.ID))
    }

    @Test
    fun `reposter toggle persists and logs once per change`() = runTest {
        reposterViewModel.onAction(ReposterSettingsUiAction.SetReposterEnabled(false))
        advanceUntilIdle()

        assertFalse(sessionStore.state.value.preferences.reposterEnabled)
        assertFalse(reposterViewModel.uiState.value.reposterEnabled)
        assertEquals(1, fakeLogger.records.count { it.code == "REPOSTER_TOGGLED" })

        reposterViewModel.onAction(ReposterSettingsUiAction.SetReposterEnabled(true))
        advanceUntilIdle()

        assertTrue(reposterViewModel.uiState.value.reposterEnabled)
        assertEquals(2, fakeLogger.records.count { it.code == "REPOSTER_TOGGLED" })
    }

    @Test
    fun `reposter dismiss pops back stack`() = runTest {
        navigator.navigate(ReposterSettingsRoute)
        reposterViewModel.onAction(ReposterSettingsUiAction.Dismiss)
        assertEquals(SettingsRoute, navigator.currentRoute)
    }

    @Test
    fun `language options list both locales with indonesian selected by default`() {
        val state = languageViewModel.uiState.value
        assertEquals(AppLocale.ID, state.locale)
        assertEquals(listOf(AppLocale.ID, AppLocale.EN), state.options.map { it.locale })
        assertEquals(LangKeys.LANGUAGE_OPTION_ID_TITLE, state.options.first().titleKey)
        assertEquals(LangKeys.LANGUAGE_OPTION_EN_TITLE, state.options.last().titleKey)
    }

    @Test
    fun `selecting a locale updates the session store so the whole app re-renders`() = runTest {
        languageViewModel.onAction(LanguageSettingsUiAction.SelectLocale(AppLocale.EN))
        advanceUntilIdle()

        assertEquals(AppLocale.EN, sessionStore.state.value.preferences.locale)
        assertEquals(AppLocale.EN, languageViewModel.uiState.value.locale)
        assertEquals(1, fakeLogger.records.count { it.code == "LANGUAGE_SELECTED" })

        languageViewModel.onAction(LanguageSettingsUiAction.SelectLocale(AppLocale.ID))
        advanceUntilIdle()

        assertEquals(AppLocale.ID, sessionStore.state.value.preferences.locale)
        assertEquals(AppLocale.ID, languageViewModel.uiState.value.locale)
    }

    @Test
    fun `language dismiss pops back stack`() = runTest {
        navigator.navigate(LanguageSettingsRoute)
        languageViewModel.onAction(LanguageSettingsUiAction.Dismiss)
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
