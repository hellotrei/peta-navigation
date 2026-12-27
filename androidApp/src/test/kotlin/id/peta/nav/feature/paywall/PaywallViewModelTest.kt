package id.peta.nav.feature.paywall

import id.peta.nav.core.navigation.Navigator
import id.peta.nav.data.PaywallPlan
import id.peta.nav.data.UiSessionStore
import id.peta.nav.navigation.PaywallRoute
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
class PaywallViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeLogger: FakeSafeLogger
    private lateinit var sessionStore: UiSessionStore
    private lateinit var navigator: Navigator
    private lateinit var viewModel: PaywallViewModel

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeLogger = FakeSafeLogger()
        sessionStore = UiSessionStore(clock = FakeMonotonicClock(now = 4_200L), logger = fakeLogger)
        navigator = testNavigator(startRoute = SettingsRoute)
        navigator.navigate(PaywallRoute)
        viewModel = PaywallViewModel(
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
    fun `four locked plans show free first and pro yearly selected`() {
        val state = viewModel.uiState.value
        assertEquals(
            listOf(
                PaywallPlan.FREE,
                PaywallPlan.PRO_MONTHLY,
                PaywallPlan.PRO_ANNUAL,
                PaywallPlan.MIRRORING_PASS,
            ),
            state.plans.map { it.plan },
        )
        assertEquals(PaywallPlan.PRO_ANNUAL, state.selectedPlan)
        assertEquals(PaywallPlan.FREE, state.entitlement)
    }

    @Test
    fun `selecting a plan updates selection and logs the plan`() = runTest {
        viewModel.onAction(PaywallUiAction.SelectPlan(PaywallPlan.MIRRORING_PASS))
        advanceUntilIdle()

        assertEquals(PaywallPlan.MIRRORING_PASS, viewModel.uiState.value.selectedPlan)
        assertEquals("PAYWALL_PLAN_SELECTED", fakeLogger.records.last().code)
        assertEquals(PaywallPlan.MIRRORING_PASS.ordinal.toLong(), fakeLogger.records.last().metrics["plan"])
    }

    @Test
    fun `confirming a plan updates the simulated entitlement badge`() = runTest {
        viewModel.onAction(PaywallUiAction.SelectPlan(PaywallPlan.PRO_MONTHLY))
        viewModel.onAction(PaywallUiAction.ConfirmSelection)
        advanceUntilIdle()

        assertEquals(PaywallPlan.PRO_MONTHLY, sessionStore.state.value.entitlement)
        assertEquals(PaywallPlan.PRO_MONTHLY, viewModel.uiState.value.entitlement)
        assertEquals("PAYWALL_PLAN_SIMULATED", fakeLogger.records.last().code)
        assertEquals(
            PaywallUiEvent.EntitlementSimulated(PaywallPlan.PRO_MONTHLY),
            viewModel.events.first(),
        )
    }

    @Test
    fun `restore emits restore requested event`() = runTest {
        viewModel.onAction(PaywallUiAction.RestorePurchase)
        advanceUntilIdle()

        assertEquals(PaywallUiEvent.RestoreRequested, viewModel.events.first())
        assertEquals("PAYWALL_RESTORE_TAPPED", fakeLogger.records.last().code)
    }

    @Test
    fun `dismiss pops back stack via navigator`() = runTest {
        viewModel.onAction(PaywallUiAction.Dismiss)
        assertEquals(SettingsRoute, navigator.currentRoute)
    }

    @Test
    fun `zero login and no cloud routing copy stays explicit in both locales`() {
        val expected = mapOf(
            AppLocale.ID to listOf("Tanpa login", "tanpa rute internet di iPhone"),
            AppLocale.EN to listOf("No login", "no iPhone internet routing"),
        )
        expected.forEach { (locale, needles) ->
            val keys = listOf(
                LangKeys.PAYWALL_SUBTITLE,
                LangKeys.PAYWALL_PLAN_MIRRORING_DETAIL,
            )
            keys.forEachIndexed { index, key ->
                val text = LangProvider.get(key, locale)
                assertTrue("$key in $locale missing '${needles[index]}'", text.contains(needles[index]))
            }
        }
    }

    @Test
    fun `labels stay free of technical jargon in both locales`() {
        val forbidden = listOf("Ed25519", "AOD", "Zero-PII", "LangKeys", "NavLink", "OTA", "ASCII")
        val keys = buildList {
            add(LangKeys.PAYWALL_TITLE)
            add(LangKeys.PAYWALL_SUBTITLE)
            add(LangKeys.PAYWALL_BADGE_ACTIVE)
            add(LangKeys.PAYWALL_BADGE_CURRENT)
            add(LangKeys.PAYWALL_CTA_ACTIVATE)
            add(LangKeys.PAYWALL_CTA_RESTORE)
            add(LangKeys.PAYWALL_CTA_BACK)
            add(LangKeys.PAYWALL_NOTE_SIMULATION)
            viewModel.uiState.value.plans.forEach { plan ->
                add(plan.titleKey)
                add(plan.priceKey)
                add(plan.detailKey)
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
    fun `placeholder matches ready state and active label resolves per the plan titles`() {
        val placeholder = PaywallUiState.placeholder(AppLocale.EN)
        assertEquals(AppLocale.EN, placeholder.locale)
        assertEquals(viewModel.uiState.value.plans, placeholder.plans)

        val label = placeholder.activeEntitlementLabel()
        assertEquals(
            LangProvider.get(LangKeys.PAYWALL_BADGE_ACTIVE, AppLocale.EN)
                .format(LangProvider.get(LangKeys.PAYWALL_PLAN_FREE_TITLE, AppLocale.EN)),
            label,
        )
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
