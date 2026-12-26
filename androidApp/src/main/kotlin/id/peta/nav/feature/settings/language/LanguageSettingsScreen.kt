package id.peta.nav.feature.settings.language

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
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun LanguageSettingsScreen(
    uiState: LanguageSettingsUiState,
    onAction: (LanguageSettingsUiAction) -> Unit,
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
                    text = t(LangKeys.LANGUAGE_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = t(LangKeys.LANGUAGE_SUBTITLE),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Text(
                text = t(LangKeys.LANGUAGE_SECTION_PICK),
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextMuted,
                modifier = Modifier.padding(start = PetaDp.sm),
            )
            PetaCard {
                uiState.options.forEach { option ->
                    val selected = option.locale == uiState.locale
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onAction(LanguageSettingsUiAction.SelectLocale(option.locale)) },
                            ),
                        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
                        ) {
                            Text(
                                text = t(option.titleKey),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) PetaColor.TextPrimary else PetaColor.TextSecondary,
                            )
                            Text(
                                text = t(option.subtitleKey),
                                style = MaterialTheme.typography.bodyMedium,
                                color = PetaColor.TextSecondary,
                            )
                        }
                        if (selected) {
                            PetaStatusBadge(
                                text = t(LangKeys.SETTINGS_BADGE_ACTIVE),
                                color = PetaColor.Accent,
                            )
                        }
                    }
                }
            }

            Text(
                text = t(LangKeys.LANGUAGE_HINT),
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextMuted,
            )

            PetaOutlineButton(
                text = t(LangKeys.COMMON_BACK),
                onClick = { onAction(LanguageSettingsUiAction.Dismiss) },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LanguageSettingsScreenPreview() {
    PetaTheme {
        LanguageSettingsScreen(
            uiState = LanguageSettingsUiState.placeholder(),
            onAction = {},
        )
    }
}
