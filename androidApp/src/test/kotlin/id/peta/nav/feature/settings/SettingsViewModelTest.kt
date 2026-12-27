package id.peta.nav.feature.settings

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.AboutRoute
import id.peta.nav.navigation.DiagnosticsRoute
import id.peta.nav.navigation.GuidanceSettingsRoute
import id.peta.nav.navigation.LanguageSettingsRoute
import id.peta.nav.navigation.OtaUpdatesRoute
import id.peta.nav.navigation.PaywallRoute
import id.peta.nav.navigation.PrivacySettingsRoute
import id.peta.nav.navigation.ReposterSettingsRoute
import id.peta.nav.navigation.SettingsRoute
import id.peta.nav.navigation.WatchDisplaySettingsRoute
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var navigator: Navigator
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeMonotonicClock(now = 4_200L), logger = fakeLogger)
        navigator = testNavigator(startRoute = SettingsRoute)
        viewModel = SettingsViewModel(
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
    fun `three groups hold nine rows with nine unique centered icons`() {
        val state = viewModel.uiState.value
        assertEquals(3, state.groups.size)
        val rows = state.groups.flatMap { it.rows }
        assertEquals(9, rows.size)
        assertEquals(
            listOf(
                "PetaStar",
                "PetaRouteSign",
                "PetaWatch",
                "PetaBell",
                "PetaShieldCheck",
                "PetaGlobe",
                "PetaLock",
                "PetaRefresh",
                "PetaInfo",
            ),
            rows.map { it.icon.name },
        )
        assertEquals(9, rows.map { it.icon.name }.toSet().size)
        assertEquals(9, rows.map { it.id }.toSet().size)
        rows.forEach { row ->
            assertEquals(row.icon.defaultWidth, row.icon.defaultHeight)
        }
    }

    @Test
    fun `group headings match the locked baseline`() {
        assertEquals(
            listOf(
                LangKeys.SETTINGS_GROUP_PLAN,
                LangKeys.SETTINGS_GROUP_WATCH,
                LangKeys.SETTINGS_GROUP_APP,
            ),
            viewModel.uiState.value.groups.map { it.titleKey },
        )
    }

    @Test
    fun `every row navigates directly to its typed NavKey and logs the row`() = runTest {
        val expected = mapOf(
            SettingsRowId.PRO to PaywallRoute,
            SettingsRowId.GUIDANCE to GuidanceSettingsRoute,
            SettingsRowId.WATCH_DISPLAY to WatchDisplaySettingsRoute,
            SettingsRowId.REPOSTER to ReposterSettingsRoute,
            SettingsRowId.STABILITY to DiagnosticsRoute,
            SettingsRowId.LANGUAGE to LanguageSettingsRoute,
            SettingsRowId.PRIVACY to PrivacySettingsRoute,
            SettingsRowId.UPDATE to OtaUpdatesRoute,
            SettingsRowId.ABOUT to AboutRoute,
        )
        assertEquals(9, expected.size)

        expected.forEach { (id, route) ->
            fakeLogger.records.clear()
            navigator.selectTab(SettingsRoute)
            viewModel.onAction(SettingsUiAction.OpenRow(id))
            assertEquals(route, navigator.currentRoute)
            assertEquals("SETTINGS_ROW_OPENED", fakeLogger.records.last().code)
            assertEquals(id.ordinal.toLong(), fakeLogger.records.last().metrics["row"])
        }
    }

    @Test
    fun `labels stay free of technical jargon in both locales`() {
        val forbidden = listOf("Ed25519", "AOD", "Zero-PII", "LangKeys", "NavLink", "OTA", "ASCII")
        val keys = buildList {
            add(LangKeys.SETTINGS_TITLE)
            viewModel.uiState.value.groups.forEach { group ->
                add(group.titleKey)
                group.rows.forEach { row ->
                    add(row.titleKey)
                    row.subtitleKey?.let { add(it) }
                }
            }
        }
        AppLocale.entries.forEach { locale ->
            keys.forEach { key ->
                val text = LangProvider.get(key, locale)
                forbidden.forEach { term ->
                    assertFalse("$key in $locale contains $term", text.contains(term, ignoreCase = true))
                }
            }
        }
    }

    @Test
    fun `placeholder exposes the same groups as the ready state`() {
        val placeholder = SettingsUiState.placeholder(AppLocale.EN)
        assertEquals(AppLocale.EN, placeholder.locale)
        assertEquals(viewModel.uiState.value.groups, placeholder.groups)
    }

    @Test
    fun `locale follows the session preferences`() = runTest {
        sessionStore.updatePreferences { it.copy(locale = AppLocale.EN) }
        advanceUntilIdle()

        assertEquals(AppLocale.EN, viewModel.uiState.value.locale)
    }

    private class FakeDispatcherProvider(dispatcher: CoroutineDispatcher) : DispatcherProvider {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }

    private class FakeMonotonicClock(private val now: Long) : MonotonicClock {
        override fun nowMs(): Long = now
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
