package id.peta.nav.feature.trip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaSettingsRow
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun TripStartScreen(
    uiState: TripStartUiState,
    onAction: (TripStartUiAction) -> Unit,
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
                    text = t(LangKeys.TRIP_START_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = t(LangKeys.TRIP_START_SUBTITLE),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            ModePillRow(
                selected = uiState.selectedMode,
                label = { mode -> t(modeKey(mode)) },
                onSelect = { mode -> onAction(TripStartUiAction.SelectMode(mode)) },
            )

            PetaCard {
                Text(
                    text = t(LangKeys.TRIP_START_HANDOFF_TITLE),
                    style = MaterialTheme.typography.titleMedium,
                    color = PetaColor.TextPrimary,
                )
                Text(
                    text = t(LangKeys.TRIP_START_HANDOFF_BODY),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetaColor.TextSecondary,
                )
                PetaButton(
                    text = t(LangKeys.TRIP_START_HANDOFF_CTA),
                    onClick = { onAction(TripStartUiAction.OpenMapsHandoff) },
                )
            }

            Text(
                text = t(LangKeys.TRIP_START_ROUTES_LABEL),
                style = MaterialTheme.typography.titleMedium,
                color = PetaColor.TextPrimary,
            )
            uiState.routes.forEach { route ->
                PetaCard {
                    PetaSettingsRow(
                        badgeColor = PetaColor.AccentSoft,
                        icon = PetaIcons.RouteSign,
                        title = t(route.titleKey),
                        subtitle = t(route.subtitleKey),
                        onClick = { onAction(TripStartUiAction.StartRoute(route.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ModePillRow(
    selected: VehicleMode,
    label: (VehicleMode) -> String,
    onSelect: (VehicleMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PetaDp.sm)) {
        Text(
            text = LangProvider.get(LangKeys.TRIP_START_MODE_LABEL),
            style = MaterialTheme.typography.labelSmall,
            color = PetaColor.TextSecondary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
        ) {
            VehicleMode.entries.forEach { mode ->
                ModePill(
                    text = label(mode),
                    selected = mode == selected,
                    onClick = { onSelect(mode) },
                )
            }
        }
    }
}

@Composable
private fun ModePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(PetaShapes.pill)
            .background(if (selected) PetaColor.Accent else PetaColor.TonalSurface)
            .border(
                BorderStroke(PetaDp.border, if (selected) PetaColor.Accent else PetaColor.Border),
                PetaShapes.pill,
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .heightIn(min = PetaDp.touchMin)
            .padding(horizontal = PetaDp.md),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) PetaColor.OnAccent else PetaColor.TextPrimary,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TripStartScreenPreview() {
    PetaTheme {
        TripStartScreen(
            uiState = TripStartUiState.placeholder(),
            onAction = {},
        )
    }
}
