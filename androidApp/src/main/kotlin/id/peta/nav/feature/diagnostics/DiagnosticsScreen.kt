package id.peta.nav.feature.diagnostics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaStatusRow
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun DiagnosticsScreen(
    uiState: DiagnosticsUiState,
    onAction: (DiagnosticsUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }
    val summary = "${uiState.readyCount}/${uiState.totalCount}"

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
                    text = t(LangKeys.DIAG_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = t(LangKeys.DIAG_SUBTITLE),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            PetaCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
                ) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.headlineSmall,
                        color = PetaColor.Accent,
                    )
                    Text(
                        text = t(LangKeys.DIAG_SUMMARY_LABEL),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            PetaCard {
                uiState.rows.forEach { row ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = PetaDp.touchMin)
                            .clickable { onAction(DiagnosticsUiAction.FixRow(row.id)) }
                            .padding(vertical = PetaDp.sm),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        PetaStatusRow(
                            label = t(row.labelKey),
                            statusText = t(statusKey(row.isHealthy)),
                            isHealthy = row.isHealthy,
                        )
                    }
                }
            }

            Text(
                text = t(LangKeys.DIAG_HINT_TAP_FIX),
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextMuted,
            )
        }
    }
}

private fun statusKey(ready: Boolean): LangKeys =
    if (ready) LangKeys.DIAG_STATUS_READY else LangKeys.DIAG_STATUS_NEEDS_FIX

@Preview(showBackground = true)
@Composable
private fun DiagnosticsScreenPreview() {
    PetaTheme {
        DiagnosticsScreen(
            uiState = DiagnosticsUiState.placeholder(),
            onAction = {},
        )
    }
}
