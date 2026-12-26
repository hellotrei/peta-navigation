package id.peta.nav.feature.settings.reposter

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaOutlineButton
import id.peta.nav.core.ui.component.PetaStatusBadge
import id.peta.nav.core.ui.component.PetaToggleSwitch
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun ReposterSettingsScreen(
    uiState: ReposterSettingsUiState,
    onAction: (ReposterSettingsUiAction) -> Unit,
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
                    text = t(LangKeys.REPOSTER_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = t(LangKeys.REPOSTER_SUBTITLE),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            PetaCard {
                Text(
                    text = t(LangKeys.REPOSTER_SECTION_PREVIEW),
                    style = MaterialTheme.typography.labelSmall,
                    color = PetaColor.TextMuted,
                )
                Text(
                    text = t(uiState.previewArrowKey),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (uiState.reposterEnabled) PetaColor.Accent else PetaColor.TextMuted,
                )
            }

            PetaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
                    ) {
                        Text(
                            text = t(LangKeys.REPOSTER_TOGGLE_TITLE),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = t(LangKeys.REPOSTER_TOGGLE_SUBTITLE),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    PetaToggleSwitch(
                        checked = uiState.reposterEnabled,
                        onCheckedChange = { enabled ->
                            onAction(ReposterSettingsUiAction.SetReposterEnabled(enabled))
                        },
                    )
                }
            }

            Text(
                text = t(LangKeys.REPOSTER_SECTION_STYLE),
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextMuted,
                modifier = Modifier.padding(start = PetaDp.sm),
            )
            PetaCard {
                StyleOptionRow(
                    title = t(LangKeys.REPOSTER_STYLE_UNICODE_TITLE),
                    sample = t(LangKeys.REPOSTER_STYLE_UNICODE_SUBTITLE),
                    activeLabel = t(LangKeys.SETTINGS_BADGE_ACTIVE),
                    selected = !uiState.asciiMode,
                    onClick = { onAction(ReposterSettingsUiAction.SetAsciiMode(false)) },
                )
                StyleOptionRow(
                    title = t(LangKeys.REPOSTER_STYLE_ASCII_TITLE),
                    sample = t(LangKeys.REPOSTER_STYLE_ASCII_SUBTITLE),
                    activeLabel = t(LangKeys.SETTINGS_BADGE_ACTIVE),
                    selected = uiState.asciiMode,
                    onClick = { onAction(ReposterSettingsUiAction.SetAsciiMode(true)) },
                )
            }

            Text(
                text = t(LangKeys.REPOSTER_HINT),
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextMuted,
            )

            PetaOutlineButton(
                text = t(LangKeys.COMMON_BACK),
                onClick = { onAction(ReposterSettingsUiAction.Dismiss) },
            )
        }
    }
}

@Composable
private fun StyleOptionRow(
    title: String,
    sample: String,
    activeLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) PetaColor.TextPrimary else PetaColor.TextSecondary,
            )
            Text(
                text = sample,
                style = MaterialTheme.typography.bodyMedium,
                color = PetaColor.TextSecondary,
            )
        }
        if (selected) {
            PetaStatusBadge(text = activeLabel, color = PetaColor.Accent)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ReposterSettingsScreenPreview() {
    PetaTheme {
        ReposterSettingsScreen(
            uiState = ReposterSettingsUiState.placeholder(),
            onAction = {},
        )
    }
}
