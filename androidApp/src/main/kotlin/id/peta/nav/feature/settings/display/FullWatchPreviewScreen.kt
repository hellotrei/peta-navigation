package id.peta.nav.feature.settings.display

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaHudArrow
import id.peta.nav.core.ui.component.PetaSegmentedPill
import id.peta.nav.core.ui.component.PetaTonalButton
import id.peta.nav.core.ui.component.PetaWatchBezel
import id.peta.nav.core.ui.component.PetaWatchFacePreview
import id.peta.nav.core.ui.component.WatchFacePreviewData
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.WatchDisplayMode
import id.peta.nav.shared.model.WatchHudStyle

/** Screen 18: Full watch preview comparing Round, Square, and AOD modes across styles. */
@Composable
fun FullWatchPreviewScreen(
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
    val tabIndex = when {
        uiState.ambient -> 2
        uiState.isSquarePreview -> 1
        else -> 0
    }
    val styleName = when {
        uiState.displayMode == WatchDisplayMode.COMPACT -> t(LangKeys.WATCH_DISPLAY_MODE_COMPACT)
        uiState.displayMode == WatchDisplayMode.AOD -> t(LangKeys.WATCH_DISPLAY_MODE_AOD)
        uiState.displayMode == WatchDisplayMode.MAP -> t(LangKeys.WATCH_DISPLAY_MODE_MAP)
        uiState.hudStyle == WatchHudStyle.CAPSULE -> t(LangKeys.WATCH_DISPLAY_STYLE_CAPSULE)
        uiState.hudStyle == WatchHudStyle.DIAL -> t(LangKeys.WATCH_DISPLAY_STYLE_DIAL)
        else -> t(LangKeys.WATCH_DISPLAY_STYLE_LANE)
    }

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
                title = t(LangKeys.PREVIEW_TITLE),
                backLabel = t(LangKeys.COMMON_BACK),
                trailingLabel = t(if (uiState.ambient) LangKeys.PREVIEW_BADGE_AOD else LangKeys.PREVIEW_BADGE_ACTIVE),
                trailingColor = if (uiState.ambient) PetaColor.TextSecondary else PetaColor.Accent,
                onBack = { onAction(WatchCustomizationUiAction.Dismiss) },
            )

            PetaSegmentedPill(
                items = listOf(
                    t(LangKeys.PREVIEW_TAB_ROUND),
                    t(LangKeys.PREVIEW_TAB_SQUARE),
                    t(LangKeys.PREVIEW_TAB_AOD),
                ),
                selectedIndex = tabIndex,
                onSelect = { idx ->
                    when (idx) {
                        0 -> onAction(WatchCustomizationUiAction.SelectPreviewShape(isSquare = false, ambient = false))
                        1 -> onAction(WatchCustomizationUiAction.SelectPreviewShape(isSquare = true, ambient = false))
                        else -> onAction(WatchCustomizationUiAction.SelectPreviewShape(isSquare = uiState.isSquarePreview, ambient = true))
                    }
                },
                accentActive = true,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = PetaShapes.sheet,
                color = PetaColor.StageBg,
                border = BorderStroke(PetaDp.hairline, PetaColor.BorderSoft),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(PetaDp.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(PetaDp.lg),
                ) {
                    PetaWatchBezel(isSquare = uiState.isSquarePreview) {
                        PetaWatchFacePreview(
                            mode = if (uiState.ambient) WatchDisplayMode.AOD else uiState.displayMode,
                            hudStyle = uiState.hudStyle,
                            data = previewData,
                            streetMaxLines = if (uiState.streetTwoLines) 2 else 1,
                            showCenterEta = uiState.showCenterEta,
                            showRingProgress = uiState.showRingProgress,
                            showStreetBottom = uiState.showStreetBottom,
                        )
                    }
                    Text(
                        text = t(LangKeys.PREVIEW_CAPTION_FMT).format(uiState.selectedWatchModel.displayName, styleName),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Text(text = t(LangKeys.PREVIEW_STYLE_HEADER), style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
            ) {
                listOf(
                    Triple(WatchDisplayMode.COMPACT, WatchHudStyle.LANE, LangKeys.WATCH_DISPLAY_MODE_COMPACT),
                    Triple(WatchDisplayMode.HUD, WatchHudStyle.LANE, LangKeys.WATCH_DISPLAY_STYLE_LANE),
                    Triple(WatchDisplayMode.HUD, WatchHudStyle.CAPSULE, LangKeys.WATCH_DISPLAY_STYLE_CAPSULE),
                    Triple(WatchDisplayMode.HUD, WatchHudStyle.DIAL, LangKeys.WATCH_DISPLAY_STYLE_DIAL),
                ).forEach { (mode, style, labelKey) ->
                    val selected = !uiState.ambient &&
                        uiState.displayMode == mode &&
                        (mode != WatchDisplayMode.HUD || uiState.hudStyle == style)
                    StyleThumbCard(
                        label = t(labelKey),
                        selected = selected,
                        onClick = { onAction(WatchCustomizationUiAction.SelectPreviewStyle(mode, style)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            PetaCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(PetaDp.miniSquareW)
                            .height(PetaDp.miniSquareH)
                            .clip(PetaShapes.chip)
                            .background(PetaColor.WatchScreen)
                            .border(PetaDp.hairline, PetaColor.BezelStroke, PetaShapes.chip),
                        contentAlignment = Alignment.Center,
                    ) {
                        PetaHudArrow(
                            maneuverCode = ManeuverCode.TURN_RIGHT,
                            isAmbient = false,
                            color = PetaColor.Accent,
                            modifier = Modifier.size(PetaDp.lg),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
                        Text(text = t(LangKeys.PREVIEW_PARITY_TITLE), style = MaterialTheme.typography.labelLarge)
                        Text(text = t(LangKeys.PREVIEW_PARITY_BODY), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
            ) {
                PetaTonalButton(
                    text = t(LangKeys.PREVIEW_CTA_VIBRATE),
                    onClick = { onAction(WatchCustomizationUiAction.TestVibration) },
                    modifier = Modifier.weight(1f),
                )
                PetaButton(
                    text = t(LangKeys.PREVIEW_CTA_PLAY),
                    onClick = { onAction(WatchCustomizationUiAction.OpenSimulation) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StyleThumbCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(PetaDp.thumbCardH)
            .clip(PetaShapes.card)
            .clickable(role = Role.Tab, onClick = onClick),
        shape = PetaShapes.card,
        color = if (selected) PetaColor.AccentSoft else PetaColor.Surface,
        border = BorderStroke(PetaDp.hairline, if (selected) PetaColor.Accent else PetaColor.BorderSoft),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) PetaColor.Accent else PetaColor.TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FullWatchPreviewScreenPreview() {
    PetaTheme {
        FullWatchPreviewScreen(uiState = WatchCustomizationUiState.placeholder(), onAction = {})
    }
}
