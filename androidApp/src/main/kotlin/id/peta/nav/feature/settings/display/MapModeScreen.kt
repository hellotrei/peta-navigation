package id.peta.nav.feature.settings.display

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaSegmentedPill
import id.peta.nav.core.ui.component.PetaWatchBezel
import id.peta.nav.core.ui.component.PetaWatchFacePreview
import id.peta.nav.core.ui.component.WatchFacePreviewData
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.MapOrientation
import id.peta.nav.shared.model.MapStyleMode
import id.peta.nav.shared.model.MapZoomLevel
import id.peta.nav.shared.model.WatchDisplayMode

/** Screen 15: Mode & Map preferences for Fase 1B Turn-by-Turn route navigation. */
@Composable
fun MapModeScreen(
    uiState: WatchCustomizationUiState,
    onAction: (WatchCustomizationUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }
    val previewData = WatchFacePreviewData(
        maneuver = ManeuverCode.TURN_RIGHT,
        distanceText = t(if (uiState.useMiles) LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_MI else LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_KM),
        streetShort = t(LangKeys.WATCH_DISPLAY_PREVIEW_STREET),
        streetTurn = t(LangKeys.WATCH_DISPLAY_PREVIEW_STREET_TURN),
        clock = t(LangKeys.WATCH_DISPLAY_PREVIEW_CLOCK),
        topMeta = t(if (uiState.useMiles) LangKeys.WATCH_DISPLAY_PREVIEW_TOP_META_MI else LangKeys.WATCH_DISPLAY_PREVIEW_TOP_META),
        etaFull = t(LangKeys.WATCH_DISPLAY_PREVIEW_ETA),
        etaShort = t(LangKeys.WATCH_DISPLAY_PREVIEW_ETA_SHORT),
        arriveText = t(LangKeys.WATCH_DISPLAY_PREVIEW_ARRIVE),
        remainValue = t(if (uiState.useMiles) LangKeys.WATCH_DISPLAY_PREVIEW_REMAIN_VAL_MI else LangKeys.WATCH_DISPLAY_PREVIEW_REMAIN_VAL),
        remainUnit = t(if (uiState.useMiles) LangKeys.WATCH_DISPLAY_PREVIEW_UNIT_MI else LangKeys.WATCH_DISPLAY_PREVIEW_UNIT_KM),
        etaUnit = t(LangKeys.WATCH_DISPLAY_PREVIEW_UNIT_MIN),
        stepValue = t(LangKeys.WATCH_DISPLAY_PREVIEW_STEP),
        stepLabel = t(LangKeys.WATCH_DISPLAY_PREVIEW_STEP_LABEL),
        hapticEarly = t(LangKeys.WATCH_DISPLAY_PREVIEW_HAPTIC_EARLY),
        hapticFinal = t(LangKeys.WATCH_DISPLAY_PREVIEW_HAPTIC_FINAL),
        hapticEarlyLabel = t(LangKeys.WATCH_DISPLAY_PREVIEW_HAPTIC_LABEL_1),
        hapticFinalLabel = t(LangKeys.WATCH_DISPLAY_PREVIEW_HAPTIC_LABEL_2),
        hapticShortLabel = t(LangKeys.WATCH_DISPLAY_PREVIEW_HAPTIC_SHORT),
        meterUnit = t(LangKeys.WATCH_DISPLAY_PREVIEW_UNIT_M),
    )

    Scaffold(modifier = modifier.fillMaxSize(), containerColor = PetaColor.Background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(PetaDp.lg),
            verticalArrangement = Arrangement.spacedBy(PetaDp.lg),
        ) {
            SubScreenTopBar(
                title = t(LangKeys.MAP_MODE_TITLE),
                backLabel = t(LangKeys.COMMON_BACK),
                trailingLabel = t(LangKeys.MAP_MODE_BADGE_PHASE),
                trailingColor = PetaColor.Accent,
                onBack = { onAction(WatchCustomizationUiAction.Dismiss) },
            )

            PetaCard {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PetaWatchBezel(isSquare = true) {
                        PetaWatchFacePreview(
                            mode = WatchDisplayMode.MAP,
                            hudStyle = uiState.hudStyle,
                            data = previewData,
                            streetMaxLines = if (uiState.streetTwoLines) 2 else 1,
                            showCenterEta = uiState.showCenterEta,
                            showRingProgress = uiState.showRingProgress,
                            showStreetBottom = uiState.showStreetBottom,
                        )
                    }
                }
            }

            PetaCard {
                Text(text = t(LangKeys.MAP_MODE_ORIENT_TITLE), style = MaterialTheme.typography.titleMedium)
                PetaSegmentedPill(
                    items = listOf(t(LangKeys.MAP_MODE_ORIENT_HEADING), t(LangKeys.MAP_MODE_ORIENT_NORTH)),
                    selectedIndex = if (uiState.mapOrientation == MapOrientation.HEADING_UP) 0 else 1,
                    onSelect = { idx ->
                        onAction(
                            WatchCustomizationUiAction.SetMapOrientation(
                                if (idx == 0) MapOrientation.HEADING_UP else MapOrientation.NORTH_UP,
                            ),
                        )
                    },
                )
            }

            PetaCard {
                Text(text = t(LangKeys.MAP_MODE_ZOOM_TITLE), style = MaterialTheme.typography.titleMedium)
                val zooms = listOf(MapZoomLevel.FAR, MapZoomLevel.MEDIUM, MapZoomLevel.NEAR)
                PetaSegmentedPill(
                    items = listOf(
                        t(LangKeys.MAP_MODE_ZOOM_FAR),
                        t(LangKeys.MAP_MODE_ZOOM_MEDIUM),
                        t(LangKeys.MAP_MODE_ZOOM_NEAR),
                    ),
                    selectedIndex = zooms.indexOf(uiState.mapZoomLevel).coerceAtLeast(0),
                    onSelect = { idx -> onAction(WatchCustomizationUiAction.SetMapZoomLevel(zooms[idx])) },
                )
            }

            PetaCard {
                Text(text = t(LangKeys.MAP_MODE_STYLE_TITLE), style = MaterialTheme.typography.titleMedium)
                val styles = listOf(MapStyleMode.DARK, MapStyleMode.CONTRAST, MapStyleMode.SAVER)
                PetaSegmentedPill(
                    items = listOf(
                        t(LangKeys.MAP_MODE_STYLE_DARK),
                        t(LangKeys.MAP_MODE_STYLE_CONTRAST),
                        t(LangKeys.MAP_MODE_STYLE_SAVER),
                    ),
                    selectedIndex = styles.indexOf(uiState.mapStyleMode).coerceAtLeast(0),
                    onSelect = { idx -> onAction(WatchCustomizationUiAction.SetMapStyleMode(styles[idx])) },
                )
            }

            PetaCard {
                SwitchLine(
                    label = t(LangKeys.MAP_MODE_TOGGLE_AUTO_AOD),
                    checked = uiState.autoAodOnMap,
                    onCheckedChange = { onAction(WatchCustomizationUiAction.SetAutoAodOnMap(it)) },
                )
                HorizontalDivider(color = PetaColor.Divider, thickness = PetaDp.hairline)
                SwitchLine(
                    label = t(LangKeys.MAP_MODE_TOGGLE_HIDE_LABELS),
                    checked = uiState.hideSmallLabels,
                    onCheckedChange = { onAction(WatchCustomizationUiAction.SetHideSmallLabels(it)) },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MapModeScreenPreview() {
    PetaTheme {
        MapModeScreen(uiState = WatchCustomizationUiState.placeholder(), onAction = {})
    }
}
