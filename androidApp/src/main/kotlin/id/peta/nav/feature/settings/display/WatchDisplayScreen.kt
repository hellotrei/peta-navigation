package id.peta.nav.feature.settings.display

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaHudArrow
import id.peta.nav.core.ui.component.PetaOutlineButton
import id.peta.nav.core.ui.component.PetaStatusBadge
import id.peta.nav.core.ui.component.PetaToggleSwitch
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun WatchDisplayScreen(
    uiState: WatchDisplayUiState,
    onAction: (WatchDisplayUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }
    val arrowColor = if (uiState.ambient) PetaColor.TextSecondary else PetaColor.Accent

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
                    text = t(LangKeys.WATCH_DISPLAY_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = t(LangKeys.WATCH_DISPLAY_SUBTITLE),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            PetaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = t(LangKeys.WATCH_DISPLAY_SECTION_PREVIEW),
                        style = MaterialTheme.typography.labelSmall,
                        color = PetaColor.TextMuted,
                    )
                    PetaStatusBadge(
                        text = t(uiState.modeLabelKey),
                        color = if (uiState.ambient) PetaColor.TextSecondary else PetaColor.Accent,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PetaDp.xs),
                ) {
                    PetaHudArrow(
                        maneuverCode = uiState.previewManeuver,
                        isAmbient = uiState.ambient,
                        color = arrowColor,
                    )
                    Text(
                        text = t(uiState.distanceTextKey),
                        style = MaterialTheme.typography.headlineSmall,
                        color = arrowColor,
                    )
                }
                Text(
                    text = t(LangKeys.WATCH_DISPLAY_PREVIEW_STREET),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetaColor.TextPrimary,
                    maxLines = uiState.streetMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            ToggleCard(
                title = t(LangKeys.WATCH_DISPLAY_TOGGLE_AMBIENT_TITLE),
                subtitle = t(LangKeys.WATCH_DISPLAY_TOGGLE_AMBIENT_SUBTITLE),
                checked = uiState.ambient,
                onCheckedChange = { enabled -> onAction(WatchDisplayUiAction.SetAmbient(enabled)) },
            )
            ToggleCard(
                title = t(LangKeys.WATCH_DISPLAY_TOGGLE_STREET_TITLE),
                subtitle = t(LangKeys.WATCH_DISPLAY_TOGGLE_STREET_SUBTITLE),
                checked = uiState.streetTwoLines,
                onCheckedChange = { enabled -> onAction(WatchDisplayUiAction.SetStreetTwoLines(enabled)) },
            )
            ToggleCard(
                title = t(LangKeys.WATCH_DISPLAY_TOGGLE_MILES_TITLE),
                subtitle = t(LangKeys.WATCH_DISPLAY_TOGGLE_MILES_SUBTITLE),
                checked = uiState.useMiles,
                onCheckedChange = { enabled -> onAction(WatchDisplayUiAction.SetUseMiles(enabled)) },
            )

            PetaOutlineButton(
                text = t(LangKeys.COMMON_BACK),
                onClick = { onAction(WatchDisplayUiAction.Dismiss) },
            )
        }
    }
}

@Composable
private fun ToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            PetaToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WatchDisplayScreenPreview() {
    PetaTheme {
        WatchDisplayScreen(
            uiState = WatchDisplayUiState.placeholder(),
            onAction = {},
        )
    }
}
