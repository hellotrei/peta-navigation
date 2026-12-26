package id.peta.nav.feature.settings.guidance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaOutlineButton
import id.peta.nav.core.ui.component.PetaToggleSwitch
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun GuidanceSettingsScreen(
    uiState: GuidanceSettingsUiState,
    onAction: (GuidanceSettingsUiAction) -> Unit,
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
                    text = t(LangKeys.GUIDANCE_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = t(LangKeys.GUIDANCE_SUBTITLE),
                    style = MaterialTheme.typography.bodyMedium,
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
                            text = t(LangKeys.GUIDANCE_TOGGLE_TITLE),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = t(LangKeys.GUIDANCE_TOGGLE_SUBTITLE),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    PetaToggleSwitch(
                        checked = uiState.hapticEnabled,
                        onCheckedChange = { enabled ->
                            onAction(GuidanceSettingsUiAction.SetHapticEnabled(enabled))
                        },
                    )
                }
            }

            SectionTitle(text = t(LangKeys.GUIDANCE_SECTION_PATTERNS))
            PetaCard {
                uiState.patterns.forEach { pattern ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = t(pattern.labelKey),
                            style = MaterialTheme.typography.bodyMedium,
                            color = PetaColor.TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onAction(GuidanceSettingsUiAction.TestPattern(pattern.haptic)) }) {
                            Text(
                                text = t(LangKeys.GUIDANCE_TEST_CTA),
                                style = MaterialTheme.typography.labelLarge,
                                color = PetaColor.Accent,
                            )
                        }
                    }
                }
            }
            Text(
                text = t(LangKeys.GUIDANCE_HINT),
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextMuted,
            )

            SectionTitle(text = t(LangKeys.GUIDANCE_SECTION_THRESHOLDS))
            PetaCard {
                uiState.thresholds.forEach { threshold ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = t(threshold.labelKey),
                            style = MaterialTheme.typography.bodyMedium,
                            color = PetaColor.TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = t(threshold.valueKey),
                            style = MaterialTheme.typography.labelLarge,
                            color = PetaColor.TextPrimary,
                        )
                    }
                }
            }

            PetaOutlineButton(
                text = t(LangKeys.COMMON_BACK),
                onClick = { onAction(GuidanceSettingsUiAction.Dismiss) },
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = PetaColor.TextMuted,
        modifier = Modifier.padding(start = PetaDp.sm),
    )
}

@Preview(showBackground = true)
@Composable
private fun GuidanceSettingsScreenPreview() {
    PetaTheme {
        GuidanceSettingsScreen(
            uiState = GuidanceSettingsUiState.placeholder(),
            onAction = {},
        )
    }
}
