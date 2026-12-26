package id.peta.nav.feature.trip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun ArrivalSummaryScreen(
    uiState: ArrivalSummaryUiState,
    onAction: (ArrivalSummaryUiAction) -> Unit,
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
                text = t(LangKeys.TRIP_ARRIVAL_TITLE),
                style = MaterialTheme.typography.headlineSmall,
                color = PetaColor.TextPrimary,
            )
            Text(
                text = t(LangKeys.TRIP_ARRIVAL_SUBTITLE),
                style = MaterialTheme.typography.bodyMedium,
                color = PetaColor.TextSecondary,
            )

            ArrivalChip(text = t(stoppedByLabelKey(uiState.stoppedBy)))

            PetaCard {
                MetricRow(
                    label = t(LangKeys.TRIP_ARRIVAL_METRIC_DURATION_LABEL),
                    value = uiState.durationText,
                )
                MetricRow(
                    label = t(LangKeys.TRIP_ARRIVAL_METRIC_DISTANCE_LABEL),
                    value = uiState.distanceText,
                )
                MetricRow(
                    label = t(LangKeys.TRIP_ARRIVAL_METRIC_TURNS_LABEL),
                    value = t(LangKeys.TRIP_ARRIVAL_METRIC_TURNS).format(uiState.turnCount),
                )
            }

            if (uiState.ramEvicted) {
                ArrivalChip(
                    text = t(LangKeys.TRIP_ARRIVAL_PII_BADGE),
                    highlighted = true,
                )
            }

            PetaButton(
                text = t(LangKeys.TRIP_ARRIVAL_CTA_HOME),
                onClick = { onAction(ArrivalSummaryUiAction.BackToHome) },
            )
        }
    }
}

@Composable
private fun MetricRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = PetaColor.TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = PetaColor.TextPrimary,
        )
    }
}

@Composable
private fun ArrivalChip(
    text: String,
    highlighted: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = if (highlighted) PetaColor.Accent else PetaColor.TextSecondary,
        modifier = Modifier
            .clip(PetaShapes.chip)
            .background(if (highlighted) PetaColor.AccentSoft else PetaColor.TonalSurface)
            .border(
                BorderStroke(PetaDp.border, if (highlighted) PetaColor.AccentBorder else PetaColor.Border),
                PetaShapes.chip,
            )
            .padding(horizontal = PetaDp.md, vertical = PetaDp.sm),
    )
}

@Preview(showBackground = true)
@Composable
private fun ArrivalSummaryScreenPreview() {
    PetaTheme {
        ArrivalSummaryScreen(
            uiState = ArrivalSummaryUiState.placeholder(),
            onAction = {},
        )
    }
}
