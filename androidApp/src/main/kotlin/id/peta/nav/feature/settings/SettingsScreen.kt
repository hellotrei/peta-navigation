package id.peta.nav.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaSettingsRow
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onAction: (SettingsUiAction) -> Unit,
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
            Text(
                text = t(LangKeys.SETTINGS_TITLE),
                style = MaterialTheme.typography.headlineSmall,
            )
            uiState.groups.forEach { group ->
                SettingsGroup(
                    group = group,
                    locale = uiState.locale,
                    onAction = onAction,
                )
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    group: SettingsGroupUi,
    locale: AppLocale,
    onAction: (SettingsUiAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PetaDp.sm)) {
        Text(
            text = LangProvider.get(group.titleKey, locale),
            style = MaterialTheme.typography.labelSmall,
            color = PetaColor.TextMuted,
            modifier = Modifier.padding(start = PetaDp.sm),
        )
        PetaCard {
            group.rows.forEachIndexed { index, row ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(PetaDp.border)
                            .background(PetaColor.Divider),
                    )
                }
                PetaSettingsRow(
                    badgeColor = row.badgeColor,
                    icon = row.icon,
                    title = LangProvider.get(row.titleKey, locale),
                    subtitle = row.subtitleKey?.let { LangProvider.get(it, locale) },
                    onClick = { onAction(SettingsUiAction.OpenRow(row.id)) },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    PetaTheme {
        SettingsScreen(
            uiState = SettingsUiState.placeholder(),
            onAction = {},
        )
    }
}
