package id.peta.nav.feature.paywall

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaOutlineButton
import id.peta.nav.core.ui.component.PetaStatusBadge
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun PaywallScreen(
    uiState: PaywallUiState,
    onAction: (PaywallUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PetaColor.Background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(PetaDp.lg),
            verticalArrangement = Arrangement.spacedBy(PetaDp.lg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
                Text(
                    text = t(LangKeys.PAYWALL_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = t(LangKeys.PAYWALL_SUBTITLE),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            PetaStatusBadge(
                text = uiState.activeEntitlementLabel(),
                color = PetaColor.Accent,
            )

            uiState.plans.forEach { planUi ->
                PlanCard(
                    planUi = planUi,
                    locale = uiState.locale,
                    selected = planUi.plan == uiState.selectedPlan,
                    active = planUi.plan == uiState.entitlement,
                    onSelect = { onAction(PaywallUiAction.SelectPlan(planUi.plan)) },
                )
            }

            Text(
                text = t(LangKeys.PAYWALL_NOTE_SIMULATION),
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextMuted,
            )

            PetaButton(
                text = t(LangKeys.PAYWALL_CTA_ACTIVATE),
                onClick = { onAction(PaywallUiAction.ConfirmSelection) },
            )
            PetaOutlineButton(
                text = t(LangKeys.PAYWALL_CTA_RESTORE),
                onClick = { onAction(PaywallUiAction.RestorePurchase) },
            )
            PetaOutlineButton(
                text = t(LangKeys.PAYWALL_CTA_BACK),
                onClick = { onAction(PaywallUiAction.Dismiss) },
            )
        }
    }
}

@Composable
private fun PlanCard(
    planUi: PaywallPlanUi,
    locale: AppLocale,
    selected: Boolean,
    active: Boolean,
    onSelect: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        shape = PetaShapes.card,
        color = if (selected) PetaColor.AccentOutlineSurface else PetaColor.Surface,
        border = BorderStroke(
            PetaDp.border,
            if (selected) PetaColor.Accent else PetaColor.Border,
        ),
    ) {
        Column(
            modifier = Modifier.padding(PetaDp.lg),
            verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = LangProvider.get(planUi.titleKey, locale),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) PetaColor.Accent else PetaColor.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (active) {
                    PetaStatusBadge(
                        text = LangProvider.get(LangKeys.PAYWALL_BADGE_CURRENT, locale),
                        color = PetaColor.Accent,
                    )
                }
            }
            Text(
                text = LangProvider.get(planUi.priceKey, locale),
                style = MaterialTheme.typography.labelLarge,
                color = PetaColor.TextPrimary,
            )
            Text(
                text = LangProvider.get(planUi.detailKey, locale),
                style = MaterialTheme.typography.bodyMedium,
                color = PetaColor.TextSecondary,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PaywallScreenPreview() {
    PetaTheme {
        PaywallScreen(
            uiState = PaywallUiState.placeholder(),
            onAction = {},
        )
    }
}
