package id.peta.nav.feature.home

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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaDisclosureDialog
import id.peta.nav.core.ui.component.PetaOutlineButton
import id.peta.nav.core.ui.component.PetaStatusRow
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onAction: (HomeUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PetaColor.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(PetaDp.lg),
            verticalArrangement = Arrangement.spacedBy(PetaDp.lg),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = t(LangKeys.HOME_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                )
                TextButton(onClick = { onAction(HomeUiAction.ToggleLocale) }) {
                    Text(text = uiState.locale.name, color = PetaColor.Accent)
                }
            }

            Text(
                text = t(LangKeys.HOME_SUBTITLE),
                style = MaterialTheme.typography.bodyMedium,
            )

            PetaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t(LangKeys.HOME_WATCH_SECTION_TITLE),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = uiState.oemLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = PetaColor.TextSecondary,
                    )
                }
                uiState.diagnostics.forEach { row ->
                    val statusKey = if (row.isHealthy) LangKeys.COMMON_OK else LangKeys.COMMON_NEEDS_SETUP
                    PetaStatusRow(
                        label = t(row.labelKey),
                        statusText = t(statusKey),
                        isHealthy = row.isHealthy,
                    )
                }
            }

            PetaButton(
                text = t(LangKeys.HOME_CTA_RUN_PING),
                onClick = { onAction(HomeUiAction.RunPocketPing) },
            )
            PetaOutlineButton(
                text = t(LangKeys.HOME_CTA_OPEN_WIZARD),
                onClick = { onAction(HomeUiAction.OpenOemWizard) },
            )
        }
    }

    if (uiState.showDisclosure) {
        PetaDisclosureDialog(
            title = t(LangKeys.DISCLOSURE_NOTIF_TITLE),
            body = t(LangKeys.DISCLOSURE_NOTIF_BODY),
            acceptLabel = t(LangKeys.DISCLOSURE_NOTIF_ACCEPT),
            dismissLabel = t(LangKeys.COMMON_CANCEL),
            onAccept = { onAction(HomeUiAction.AcceptDisclosure) },
            onDismiss = { onAction(HomeUiAction.DismissDisclosure) },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    PetaTheme {
        HomeScreen(
            uiState = HomeUiState.placeholder(),
            snackbarHostState = remember { SnackbarHostState() },
            onAction = {},
        )
    }
}
