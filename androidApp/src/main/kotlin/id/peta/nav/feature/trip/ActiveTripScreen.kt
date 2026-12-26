package id.peta.nav.feature.trip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import id.peta.nav.core.ui.component.PetaOutlineButton
import id.peta.nav.core.ui.component.PetaWatchPreviewHero
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun ActiveTripScreen(
    uiState: ActiveTripUiState,
    onAction: (ActiveTripUiAction) -> Unit,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = t(LangKeys.TRIP_ACTIVE_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                    color = PetaColor.TextPrimary,
                )
                TelemetryChip(
                    text = t(
                        if (uiState.paused) {
                            LangKeys.TRIP_ACTIVE_STATUS_PAUSED
                        } else {
                            LangKeys.TRIP_ACTIVE_STATUS_NAVIGATING
                        },
                    ),
                    highlighted = !uiState.paused,
                )
            }

            if (uiState.reconnect.active) {
                ReconnectBanner(
                    reconnect = uiState.reconnect,
                    locale = uiState.locale,
                    onRetry = { onAction(ActiveTripUiAction.RetryReconnect) },
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                PetaWatchPreviewHero(
                    preview = uiState.hero,
                    onStopClick = { onAction(ActiveTripUiAction.EndTrip) },
                    stopContentDescription = t(LangKeys.TRIP_ACTIVE_CTA_END),
                )
            }

            Text(
                text = t(LangKeys.TRIP_ACTIVE_STEP_LABEL).format(uiState.stepIndex + 1, uiState.stepCount),
                style = MaterialTheme.typography.bodyMedium,
                color = PetaColor.TextSecondary,
            )

            PacketTelemetryCard(uiState = uiState, t = t)

            PetaButton(
                text = t(LangKeys.TRIP_ACTIVE_CTA_NEXT_STEP),
                onClick = { onAction(ActiveTripUiAction.NextStep) },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
            ) {
                PetaOutlineButton(
                    text = t(
                        if (uiState.paused) {
                            LangKeys.TRIP_ACTIVE_CTA_RESUME
                        } else {
                            LangKeys.TRIP_ACTIVE_CTA_PAUSE
                        },
                    ),
                    onClick = { onAction(ActiveTripUiAction.TogglePause) },
                    modifier = Modifier.weight(1f),
                )
                PetaOutlineButton(
                    text = t(
                        if (uiState.rerouteInFlight) {
                            LangKeys.TRIP_ACTIVE_CTA_REROUTE_BUSY
                        } else {
                            LangKeys.TRIP_ACTIVE_CTA_REROUTE
                        },
                    ),
                    onClick = { onAction(ActiveTripUiAction.SimulateReroute) },
                    enabled = !uiState.rerouteInFlight,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
            ) {
                PetaOutlineButton(
                    text = t(LangKeys.TRIP_ACTIVE_CTA_SIMULATE_DROP),
                    onClick = { onAction(ActiveTripUiAction.SimulateLinkDrop) },
                    enabled = !uiState.reconnect.active,
                    modifier = Modifier.weight(1f),
                )
                PetaOutlineButton(
                    text = t(LangKeys.TRIP_ACTIVE_CTA_SIMULATE_WATCH_STOP),
                    onClick = { onAction(ActiveTripUiAction.SimulateWatchStop) },
                    modifier = Modifier.weight(1f),
                )
            }

            PetaOutlineButton(
                text = t(LangKeys.TRIP_ACTIVE_CTA_END),
                onClick = { onAction(ActiveTripUiAction.EndTrip) },
            )
        }
    }
}

/** Amber, non-destructive banner: the hero above keeps the last valid maneuver readable. */
@Composable
private fun ReconnectBanner(
    reconnect: ActiveTripReconnectUi,
    locale: AppLocale,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PetaShapes.card)
            .background(PetaColor.WarnSoft)
            .border(BorderStroke(PetaDp.border, PetaColor.WarnBorder), PetaShapes.card)
            .padding(PetaDp.md),
        verticalArrangement = Arrangement.spacedBy(PetaDp.sm),
    ) {
        Text(
            text = LangProvider.get(LangKeys.TRIP_ACTIVE_RECONNECT_TITLE, locale),
            style = MaterialTheme.typography.titleMedium,
            color = PetaColor.StatusWarn,
        )
        Text(
            text = LangProvider.get(LangKeys.TRIP_ACTIVE_RECONNECT_DETAIL, locale)
                .format(reconnect.attempt + 1, reconnect.retryInMs),
            style = MaterialTheme.typography.bodyMedium,
            color = PetaColor.TextSecondary,
        )
        PetaOutlineButton(
            text = LangProvider.get(LangKeys.TRIP_ACTIVE_RECONNECT_CTA, locale),
            onClick = onRetry,
        )
    }
}

@Composable
private fun PacketTelemetryCard(
    uiState: ActiveTripUiState,
    t: (LangKeys) -> String,
) {
    val telemetry = uiState.telemetry
    PetaCard {
        Text(
            text = t(LangKeys.TRIP_ACTIVE_TELEMETRY_TITLE),
            style = MaterialTheme.typography.titleMedium,
            color = PetaColor.TextPrimary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(PetaDp.sm)) {
            TelemetryChip(t(LangKeys.TRIP_ACTIVE_TELEMETRY_DIST_TICK).format(telemetry.distTickBytes))
            TelemetryChip(t(LangKeys.TRIP_ACTIVE_TELEMETRY_FULL_NAV).format(telemetry.fullNavBytes))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(PetaDp.sm)) {
            TelemetryChip(
                text = t(
                    if (telemetry.crcOk) {
                        LangKeys.TRIP_ACTIVE_TELEMETRY_CRC_OK
                    } else {
                        LangKeys.TRIP_ACTIVE_TELEMETRY_CRC_FAIL
                    },
                ),
                highlighted = telemetry.crcOk,
            )
            TelemetryChip(t(LangKeys.TRIP_ACTIVE_TELEMETRY_EPOCH).format(telemetry.epoch))
            TelemetryChip(t(LangKeys.TRIP_ACTIVE_TELEMETRY_SEQ).format(telemetry.seq))
        }
    }
}

@Composable
private fun TelemetryChip(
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
private fun ActiveTripScreenPreview() {
    PetaTheme {
        ActiveTripScreen(
            uiState = ActiveTripUiState.placeholder(),
            onAction = {},
        )
    }
}
