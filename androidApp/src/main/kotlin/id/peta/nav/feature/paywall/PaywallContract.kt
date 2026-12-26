package id.peta.nav.feature.paywall

import androidx.compose.runtime.Immutable
import id.peta.nav.data.PaywallPlan
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Immutable
data class PaywallPlanUi(
    val plan: PaywallPlan,
    val titleKey: LangKeys,
    val priceKey: LangKeys,
    val detailKey: LangKeys,
)

@Immutable
data class PaywallUiState(
    val locale: AppLocale = AppLocale.ID,
    val plans: List<PaywallPlanUi> = defaultPaywallPlans(),
    val selectedPlan: PaywallPlan = PaywallPlan.PRO_ANNUAL,
    val entitlement: PaywallPlan = PaywallPlan.FREE,
) {
    /** Active entitlement label, e.g. "Paket aktif: Pro Tahunan". */
    fun activeEntitlementLabel(): String {
        val titleKey = plans.first { it.plan == entitlement }.titleKey
        return LangProvider.get(LangKeys.PAYWALL_BADGE_ACTIVE, locale)
            .format(LangProvider.get(titleKey, locale))
    }

    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): PaywallUiState =
            PaywallUiState(locale = locale)
    }
}

/** Four locked plans per README §Monetisasi; free tier stays first. */
internal fun defaultPaywallPlans(): List<PaywallPlanUi> = listOf(
    PaywallPlanUi(
        plan = PaywallPlan.FREE,
        titleKey = LangKeys.PAYWALL_PLAN_FREE_TITLE,
        priceKey = LangKeys.PAYWALL_PLAN_FREE_PRICE,
        detailKey = LangKeys.PAYWALL_PLAN_FREE_DETAIL,
    ),
    PaywallPlanUi(
        plan = PaywallPlan.PRO_MONTHLY,
        titleKey = LangKeys.PAYWALL_PLAN_MONTHLY_TITLE,
        priceKey = LangKeys.PAYWALL_PLAN_MONTHLY_PRICE,
        detailKey = LangKeys.PAYWALL_PLAN_MONTHLY_DETAIL,
    ),
    PaywallPlanUi(
        plan = PaywallPlan.PRO_ANNUAL,
        titleKey = LangKeys.PAYWALL_PLAN_ANNUAL_TITLE,
        priceKey = LangKeys.PAYWALL_PLAN_ANNUAL_PRICE,
        detailKey = LangKeys.PAYWALL_PLAN_ANNUAL_DETAIL,
    ),
    PaywallPlanUi(
        plan = PaywallPlan.MIRRORING_PASS,
        titleKey = LangKeys.PAYWALL_PLAN_MIRRORING_TITLE,
        priceKey = LangKeys.PAYWALL_PLAN_MIRRORING_PRICE,
        detailKey = LangKeys.PAYWALL_PLAN_MIRRORING_DETAIL,
    ),
)

internal fun UiSessionState.toPaywallUiState(): PaywallUiState =
    PaywallUiState(
        locale = preferences.locale,
        entitlement = entitlement,
    )

sealed interface PaywallUiAction {
    data class SelectPlan(val plan: PaywallPlan) : PaywallUiAction
    data object ConfirmSelection : PaywallUiAction
    data object RestorePurchase : PaywallUiAction
    data object Dismiss : PaywallUiAction
}

sealed interface PaywallUiEvent {
    data class EntitlementSimulated(val plan: PaywallPlan) : PaywallUiEvent
    data object RestoreRequested : PaywallUiEvent
    data object Dismiss : PaywallUiEvent
}
