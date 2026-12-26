package id.peta.nav.feature.demo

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaHudArrow
import id.peta.nav.core.ui.component.PetaOutlineButton
import id.peta.nav.core.ui.component.PetaStatusBadge
import id.peta.nav.core.ui.component.PetaToggleSwitch
import id.peta.nav.core.ui.component.PetaWatchPreviewHero
import id.peta.nav.core.ui.component.WatchHudPreviewUi
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaHudTypography
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun DemoModeScreen(
    uiState: DemoModeUiState,
    onAction: (DemoModeUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }
    val statusColor = when {
        uiState.arrived -> PetaColor.Accent
        uiState.playing -> PetaColor.Accent
        uiState.paused -> PetaColor.StatusWarn
        else -> PetaColor.TextSecondary
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
                ) {
                    Text(text = t(LangKeys.DEMO_TITLE), style = MaterialTheme.typography.headlineSmall)
                    Text(text = t(LangKeys.DEMO_SUBTITLE), style = MaterialTheme.typography.bodyMedium)
                }
                PetaStatusBadge(
                    text = t(uiState.statusKey),
                    color = statusColor,
                    modifier = Modifier.padding(start = PetaDp.sm),
                )
            }

            PetaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t(LangKeys.DEMO_SECTION_PREVIEW),
                        style = MaterialTheme.typography.labelSmall,
                        color = PetaColor.TextMuted,
                    )
                    PetaStatusBadge(
                        text = t(
                            if (uiState.ambient) LangKeys.DEMO_MODE_AMBIENT else LangKeys.DEMO_MODE_ACTIVE,
                        ),
                        color = if (uiState.ambient) PetaColor.TextSecondary else PetaColor.Accent,
                    )
                }
                WatchModePanel(label = t(LangKeys.DEMO_MODE_ACTIVE), selected = !uiState.ambient) {
                    PetaWatchPreviewHero(preview = uiState.hero)
                }
                WatchModePanel(label = t(LangKeys.DEMO_MODE_AMBIENT), selected = uiState.ambient) {
                    AmbientHudPreview(preview = uiState.hero)
                }
                Text(
                    text = t(LangKeys.DEMO_STEP_LABEL).format(uiState.stepIndex + 1, uiState.stepCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetaColor.TextSecondary,
                )
            }

            if (uiState.arrived) {
                ArrivalSection(uiState = uiState, t = t, onAction = onAction)
            } else {
                PlaybackControls(uiState = uiState, t = t, onAction = onAction)
            }
        }
    }
}

@Composable
private fun PlaybackControls(
    uiState: DemoModeUiState,
    t: (LangKeys) -> String,
    onAction: (DemoModeUiAction) -> Unit,
) {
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
                Text(text = t(LangKeys.DEMO_TOGGLE_AMBIENT_TITLE), style = MaterialTheme.typography.titleMedium)
                Text(text = t(LangKeys.DEMO_TOGGLE_AMBIENT_SUBTITLE), style = MaterialTheme.typography.bodyMedium)
            }
            PetaToggleSwitch(
                checked = uiState.ambient,
                onCheckedChange = { onAction(DemoModeUiAction.ToggleAmbient) },
            )
        }
    }

    PetaButton(
        text = t(if (uiState.paused) LangKeys.DEMO_CTA_RESUME else LangKeys.DEMO_CTA_PLAY),
        onClick = { onAction(DemoModeUiAction.Play) },
        enabled = !uiState.playing,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
    ) {
        PetaOutlineButton(
            text = t(LangKeys.DEMO_CTA_PAUSE),
            onClick = { onAction(DemoModeUiAction.Pause) },
            enabled = uiState.playing,
            modifier = Modifier.weight(1f),
        )
        PetaOutlineButton(
            text = t(LangKeys.DEMO_CTA_NEXT),
            onClick = { onAction(DemoModeUiAction.NextTurn) },
            modifier = Modifier.weight(1f),
        )
    }

    PetaOutlineButton(
        text = t(LangKeys.DEMO_CTA_STOP),
        onClick = { onAction(DemoModeUiAction.Stop) },
    )
}

@Composable
private fun ArrivalSection(
    uiState: DemoModeUiState,
    t: (LangKeys) -> String,
    onAction: (DemoModeUiAction) -> Unit,
) {
    PetaCard {
        Text(text = t(LangKeys.DEMO_ARRIVAL_TITLE), style = MaterialTheme.typography.titleMedium)
        Text(text = t(LangKeys.DEMO_ARRIVAL_SUBTITLE), style = MaterialTheme.typography.bodyMedium)
        uiState.arrival?.let { arrival ->
            MetricRow(
                label = t(LangKeys.DEMO_ARRIVAL_TURNS_LABEL),
                value = t(LangKeys.DEMO_ARRIVAL_TURNS).format(arrival.turnCount),
            )
            MetricRow(
                label = t(LangKeys.DEMO_ARRIVAL_DISTANCE_LABEL),
                value = arrival.distanceText,
            )
        }
    }
    PetaButton(
        text = t(LangKeys.DEMO_CTA_RESET),
        onClick = { onAction(DemoModeUiAction.Reset) },
    )
    PetaOutlineButton(
        text = t(LangKeys.DEMO_CTA_STOP),
        onClick = { onAction(DemoModeUiAction.Stop) },
    )
}

@Composable
private fun WatchModePanel(
    label: String,
    selected: Boolean,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PetaShapes.card)
            .background(if (selected) PetaColor.AccentSoft else PetaColor.TonalSurface)
            .border(
                BorderStroke(PetaDp.border, if (selected) PetaColor.AccentBorder else PetaColor.Border),
                PetaShapes.card,
            )
            .padding(PetaDp.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) PetaColor.Accent else PetaColor.TextSecondary,
        )
        content()
    }
}

/** Dim ambient variant: wireframe arrow plus muted HUD copy, no bezel artwork. */
@Composable
private fun AmbientHudPreview(preview: WatchHudPreviewUi) {
    Column(
        modifier = Modifier.padding(PetaDp.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PetaHudArrow(
                maneuverCode = preview.maneuver,
                isAmbient = true,
                color = PetaColor.TextSecondary,
            )
            Text(
                text = preview.distanceText,
                style = PetaHudTypography.heroDistance,
                color = PetaColor.TextSecondary,
                maxLines = 1,
                modifier = Modifier.padding(start = PetaDp.xs),
            )
        }
        if (preview.streetName.isNotEmpty()) {
            Text(
                text = preview.streetName,
                style = PetaHudTypography.heroStreet,
                color = PetaColor.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (preview.etaText.isNotEmpty()) {
            Text(
                text = preview.etaText,
                style = PetaHudTypography.heroEta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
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

@Preview(showBackground = true)
@Composable
private fun DemoModeScreenPreview() {
    PetaTheme {
        DemoModeScreen(
            uiState = DemoModeUiState.placeholder(),
            onAction = {},
        )
    }
}
