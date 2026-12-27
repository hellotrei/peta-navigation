package id.peta.nav.feature.oemwizard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.platform.OemManufacturer
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaStatusRow
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun OemWizardScreen(
    uiState: OemWizardUiState,
    onAction: (OemWizardUiAction) -> Unit,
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
                    text = t(LangKeys.OEM_WIZARD_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = t(LangKeys.OEM_WIZARD_SUBTITLE),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            OemTabRow(
                tabs = uiState.tabs,
                selectedOem = uiState.selectedOem,
                labelFor = t,
                onSelect = { oem -> onAction(OemWizardUiAction.SelectOem(oem)) },
            )

            val isReady = uiState.completed || uiState.systemBatteryExempt
            PetaCard {
                PetaStatusRow(
                    label = t(LangKeys.OEM_WIZARD_STATUS_LABEL),
                    statusText = t(statusKey(isReady)),
                    isHealthy = isReady,
                )
            }

            PetaButton(
                text = t(LangKeys.OEM_WIZARD_OPEN_SETTINGS_CTA),
                onClick = { onAction(OemWizardUiAction.OpenSystemSettings) },
            )

            uiState.steps.forEach { step ->
                OemStepCard(
                    title = t(step.titleKey),
                    body = t(step.bodyKey),
                    checked = step.checked,
                    onToggle = { onAction(OemWizardUiAction.ToggleStep(step.id)) },
                )
            }

            if (uiState.completed) {
                Text(
                    text = t(LangKeys.OEM_WIZARD_COMPLETED_MSG),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetaColor.Accent,
                )
            }
        }
    }
}

private fun statusKey(completed: Boolean): LangKeys =
    if (completed) LangKeys.COMMON_OK else LangKeys.COMMON_NEEDS_SETUP

@Composable
private fun OemTabRow(
    tabs: List<OemTabUi>,
    selectedOem: OemManufacturer,
    labelFor: (LangKeys) -> String,
    onSelect: (OemManufacturer) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
    ) {
        tabs.forEach { tab ->
            val selected = tab.oem == selectedOem
            Box(
                modifier = Modifier
                    .clip(PetaShapes.pill)
                    .background(if (selected) PetaColor.AccentSoft else PetaColor.Surface)
                    .border(
                        PetaDp.border,
                        if (selected) PetaColor.AccentBorder else PetaColor.Border,
                        PetaShapes.pill,
                    )
                    .clickable(role = Role.Tab) { onSelect(tab.oem) }
                    .heightIn(min = PetaDp.touchMin)
                    .padding(horizontal = PetaDp.md),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labelFor(tab.labelKey),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) PetaColor.Accent else PetaColor.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun OemStepCard(
    title: String,
    body: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    PetaCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() }),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = PetaColor.Accent,
                    uncheckedColor = PetaColor.Border,
                    checkmarkColor = PetaColor.OnAccent,
                ),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (checked) PetaColor.Accent else PetaColor.TextPrimary,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetaColor.TextSecondary,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OemWizardScreenPreview() {
    PetaTheme {
        OemWizardScreen(
            uiState = OemWizardUiState.placeholder(),
            onAction = {},
        )
    }
}
