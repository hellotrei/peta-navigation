package id.peta.nav.feature.settings.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaOutlineButton
import id.peta.nav.core.ui.component.PetaStatusBadge
import id.peta.nav.core.ui.component.PetaStatusRow
import id.peta.nav.core.ui.component.PetaToggleSwitch
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun PrivacySettingsScreen(
    uiState: PrivacySettingsUiState,
    onAction: (PrivacySettingsUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }

    SettingsSubScaffold(
        title = t(LangKeys.PRIVACY_TITLE),
        subtitle = t(LangKeys.PRIVACY_SUBTITLE),
        modifier = modifier,
    ) {
        PetaCard {
            SectionLabel(t(LangKeys.PRIVACY_SECTION_PROMISE))
            CardHeading(t(LangKeys.PRIVACY_PROMISE_TITLE))
            CardBody(t(LangKeys.PRIVACY_PROMISE_SUBTITLE))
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
                    CardHeading(t(LangKeys.PRIVACY_TELEMETRY_TITLE))
                    CardBody(t(LangKeys.PRIVACY_TELEMETRY_SUBTITLE))
                }
                PetaToggleSwitch(
                    checked = uiState.telemetryOptIn,
                    onCheckedChange = { enabled ->
                        onAction(PrivacySettingsUiAction.SetTelemetryOptIn(enabled))
                    },
                )
            }
        }

        PetaCard {
            SectionLabel(t(LangKeys.PRIVACY_SECTION_LOCAL))
            CardHeading(t(LangKeys.PRIVACY_CLEAR_TITLE))
            CardBody(t(LangKeys.PRIVACY_CLEAR_SUBTITLE))
            if (uiState.localDataCleared) {
                PetaStatusBadge(
                    text = t(LangKeys.PRIVACY_CLEAR_DONE),
                    color = PetaColor.Accent,
                )
            }
            PetaOutlineButton(
                text = t(LangKeys.PRIVACY_CLEAR_CTA),
                onClick = { onAction(PrivacySettingsUiAction.ClearLocalData) },
            )
        }

        HintLine(t(LangKeys.PRIVACY_HINT))
        PetaOutlineButton(
            text = t(LangKeys.COMMON_BACK),
            onClick = { onAction(PrivacySettingsUiAction.Dismiss) },
        )
    }
}

@Composable
fun OtaUpdatesScreen(
    uiState: OtaUpdatesUiState,
    onAction: (OtaUpdatesUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }

    SettingsSubScaffold(
        title = t(LangKeys.OTA_TITLE),
        subtitle = t(LangKeys.OTA_SUBTITLE),
        modifier = modifier,
    ) {
        PetaCard {
            SectionLabel(t(LangKeys.OTA_SECTION_STATUS))
            PetaStatusRow(
                label = t(LangKeys.OTA_VERSION_LABEL),
                statusText = uiState.packVersion.toString(),
                isHealthy = uiState.packHealthy,
            )
            PetaStatusRow(
                label = t(LangKeys.OTA_HEALTH_LABEL),
                statusText = t(
                    if (uiState.packHealthy) LangKeys.OTA_HEALTH_OK else LangKeys.OTA_HEALTH_ROLLBACK,
                ),
                isHealthy = uiState.packHealthy,
            )
            if (uiState.checked) {
                PetaStatusBadge(text = t(LangKeys.OTA_CHECK_DONE), color = PetaColor.Accent)
            }
        }

        PetaButton(
            text = t(LangKeys.OTA_CHECK_CTA),
            onClick = { onAction(OtaUpdatesUiAction.CheckUpdate) },
        )
        HintLine(t(LangKeys.OTA_HINT))
        PetaOutlineButton(
            text = t(LangKeys.COMMON_BACK),
            onClick = { onAction(OtaUpdatesUiAction.Dismiss) },
        )
    }
}

@Composable
fun AboutScreen(
    uiState: AboutUiState,
    onAction: (AboutUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }

    SettingsSubScaffold(
        title = t(LangKeys.ABOUT_TITLE),
        subtitle = t(LangKeys.ABOUT_SUBTITLE),
        modifier = modifier,
    ) {
        PetaCard {
            PetaStatusRow(
                label = t(LangKeys.ABOUT_VERSION_LABEL),
                statusText = uiState.versionName,
                isHealthy = true,
            )
        }

        PetaCard {
            CardHeading(t(LangKeys.ABOUT_LICENSE_TITLE))
            CardBody(t(LangKeys.ABOUT_LICENSE_SUBTITLE))
        }

        PetaCard {
            CardHeading(t(LangKeys.ABOUT_CLEANROOM_TITLE))
            CardBody(t(LangKeys.ABOUT_CLEANROOM_SUBTITLE))
        }

        HintLine(t(LangKeys.ABOUT_HINT))
        PetaOutlineButton(
            text = t(LangKeys.COMMON_BACK),
            onClick = { onAction(AboutUiAction.Dismiss) },
        )
    }
}

@Composable
private fun SettingsSubScaffold(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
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
                Text(text = title, style = MaterialTheme.typography.headlineSmall)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
            }
            content()
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = PetaColor.TextMuted,
    )
}

@Composable
private fun CardHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun CardBody(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = PetaColor.TextSecondary,
    )
}

@Composable
private fun HintLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = PetaColor.TextMuted,
    )
}

@Preview(showBackground = true)
@Composable
private fun PrivacySettingsScreenPreview() {
    PetaTheme {
        PrivacySettingsScreen(
            uiState = PrivacySettingsUiState.placeholder(locale = AppLocale.ID),
            onAction = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OtaUpdatesScreenPreview() {
    PetaTheme {
        OtaUpdatesScreen(
            uiState = OtaUpdatesUiState.placeholder(locale = AppLocale.ID),
            onAction = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AboutScreenPreview() {
    PetaTheme {
        AboutScreen(
            uiState = AboutUiState.placeholder(locale = AppLocale.ID),
            onAction = {},
        )
    }
}
