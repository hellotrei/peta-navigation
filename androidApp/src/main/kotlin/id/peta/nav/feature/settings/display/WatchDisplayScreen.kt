package id.peta.nav.feature.settings.display

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaCircleIconButton
import id.peta.nav.core.ui.component.PetaCustomiseTile
import id.peta.nav.core.ui.component.PetaSegmentedPill
import id.peta.nav.core.ui.component.PetaToggleSwitch
import id.peta.nav.core.ui.component.PetaWatchBezel
import id.peta.nav.core.ui.component.PetaWatchFacePreview
import id.peta.nav.core.ui.component.PetaWatchModelPill
import id.peta.nav.core.ui.component.WatchFacePreviewData
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.WatchDisplayMode
import id.peta.nav.shared.model.WatchHudStyle
import id.peta.nav.shared.model.WatchSourceMode

/**
 * Page 4 Watch Display & Customization hub (Screens 07–12).
 * Clean-room Dual-Mode: Zero-GPS Android Mirroring + Fase 1B Peta Route previews.
 */
@Composable
fun WatchDisplayScreen(
    uiState: WatchDisplayUiState,
    onAction: (WatchDisplayUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }
    val previewData = WatchFacePreviewData(
        maneuver = uiState.previewManeuver,
        distanceText = t(uiState.distanceTextKey),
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

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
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
                TopBar(
                    title = t(LangKeys.WATCH_DISPLAY_TITLE),
                    backLabel = t(LangKeys.COMMON_BACK),
                    previewLabel = t(LangKeys.WATCH_DISPLAY_CTA_PREVIEW),
                    onBack = { onAction(WatchDisplayUiAction.Dismiss) },
                    onPreview = { onAction(WatchDisplayUiAction.OpenPreview) },
                )

                PetaSegmentedPill(
                    items = listOf(t(LangKeys.WATCH_DISPLAY_SOURCE_MIRROR), t(LangKeys.WATCH_DISPLAY_SOURCE_ROUTE)),
                    selectedIndex = if (uiState.sourceMode == WatchSourceMode.MIRRORING_MAPS) 0 else 1,
                    onSelect = { idx ->
                        val next = if (idx == 0) WatchSourceMode.MIRRORING_MAPS else WatchSourceMode.PETA_ROUTE
                        onAction(WatchDisplayUiAction.SelectSourceMode(next))
                    },
                    height = PetaDp.segmentTopHeight,
                    accentActive = true,
                )

                PreviewCard(uiState = uiState, previewData = previewData, t = t, onAction = onAction)

                Column(verticalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
                    val isRoute = uiState.sourceMode == WatchSourceMode.PETA_ROUTE
                    Text(
                        text = t(if (isRoute) LangKeys.WATCH_DISPLAY_SECTION_CUSTOMISE else LangKeys.WATCH_DISPLAY_SECTION_MIRROR),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = t(if (isRoute) LangKeys.WATCH_DISPLAY_SECTION_ROUTE_SUB else LangKeys.WATCH_DISPLAY_SECTION_MIRROR_SUB),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                TileGrid(
                    tiles = uiState.visibleTiles,
                    t = t,
                    onClick = { tile -> onAction(WatchDisplayUiAction.OpenTile(tile)) },
                )
            }
        }

        if (uiState.modelPickerVisible) {
            WatchModelPickerOverlay(
                locale = uiState.locale,
                selectedModel = uiState.selectedWatchModel,
                onSelect = { id -> onAction(WatchDisplayUiAction.SelectWatchModel(id)) },
                onDismiss = { onAction(WatchDisplayUiAction.DismissModelPicker) },
            )
        }
    }
}

@Composable
private fun TopBar(
    title: String,
    backLabel: String,
    previewLabel: String,
    onBack: () -> Unit,
    onPreview: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
    ) {
        PetaCircleIconButton(
            icon = PetaIcons.ChevronLeft,
            contentDescription = backLabel,
            onClick = onBack,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = previewLabel,
            style = MaterialTheme.typography.labelLarge,
            color = PetaColor.Accent,
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onPreview)
                .padding(horizontal = PetaDp.xs, vertical = PetaDp.sm),
        )
    }
}

@Composable
private fun PreviewCard(
    uiState: WatchDisplayUiState,
    previewData: WatchFacePreviewData,
    t: (LangKeys) -> String,
    onAction: (WatchDisplayUiAction) -> Unit,
) {
    val modes = uiState.availableDisplayModes
    val modeLabels = modes.map { mode ->
        when (mode) {
            WatchDisplayMode.COMPACT -> t(LangKeys.WATCH_DISPLAY_MODE_COMPACT)
            WatchDisplayMode.MAP -> t(LangKeys.WATCH_DISPLAY_MODE_MAP)
            WatchDisplayMode.HUD -> t(LangKeys.WATCH_DISPLAY_MODE_HUD)
            WatchDisplayMode.AOD -> t(LangKeys.WATCH_DISPLAY_MODE_AOD)
        }
    }
    val styles = listOf(WatchHudStyle.LANE, WatchHudStyle.CAPSULE, WatchHudStyle.DIAL)
    val styleLabels = listOf(
        t(LangKeys.WATCH_DISPLAY_STYLE_LANE),
        t(LangKeys.WATCH_DISPLAY_STYLE_CAPSULE),
        t(LangKeys.WATCH_DISPLAY_STYLE_DIAL),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PetaShapes.cardPreview,
        color = PetaColor.Surface,
        border = BorderStroke(PetaDp.hairline, PetaColor.BorderSoft),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PetaDp.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PetaDp.md),
        ) {
            PetaWatchBezel(isSquare = uiState.isSquareWatch) {
                PetaWatchFacePreview(
                    mode = uiState.displayMode,
                    hudStyle = uiState.hudStyle,
                    data = previewData,
                    streetMaxLines = uiState.streetMaxLines,
                    showCenterEta = uiState.showCenterEta,
                    showRingProgress = uiState.showRingProgress,
                    showStreetBottom = uiState.showStreetBottom,
                )
            }

            PetaSegmentedPill(
                items = modeLabels,
                selectedIndex = modes.indexOf(uiState.displayMode).coerceAtLeast(0),
                onSelect = { idx -> onAction(WatchDisplayUiAction.SelectDisplayMode(modes[idx])) },
                height = PetaDp.segmentHeight,
            )

            if (uiState.showsHudStylePicker) {
                PetaSegmentedPill(
                    items = styleLabels,
                    selectedIndex = styles.indexOf(uiState.hudStyle).coerceAtLeast(0),
                    onSelect = { idx -> onAction(WatchDisplayUiAction.SelectHudStyle(styles[idx])) },
                    height = PetaDp.segmentSubHeight,
                )
            }

            if (uiState.showsInlineToggles) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (uiState.hudStyle == WatchHudStyle.CAPSULE) {
                        InlineToggleRow(
                            label = t(LangKeys.WATCH_DISPLAY_TOGGLE_ETA_CENTER),
                            checked = uiState.showCenterEta,
                            onCheckedChange = { onAction(WatchDisplayUiAction.SetShowCenterEta(it)) },
                        )
                    } else {
                        InlineToggleRow(
                            label = t(LangKeys.WATCH_DISPLAY_TOGGLE_RING_PROGRESS),
                            checked = uiState.showRingProgress,
                            onCheckedChange = { onAction(WatchDisplayUiAction.SetShowRingProgress(it)) },
                        )
                    }
                    HorizontalDivider(color = PetaColor.Divider, thickness = PetaDp.hairline)
                    InlineToggleRow(
                        label = t(LangKeys.WATCH_DISPLAY_TOGGLE_STREET_BOTTOM),
                        checked = uiState.showStreetBottom,
                        onCheckedChange = { onAction(WatchDisplayUiAction.SetShowStreetBottom(it)) },
                    )
                }
            }

            PetaWatchModelPill(
                label = uiState.selectedWatchModel.displayName,
                isSquare = uiState.isSquareWatch,
                onClick = { onAction(WatchDisplayUiAction.OpenModelPicker) },
            )
        }
    }
}

@Composable
private fun InlineToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = PetaDp.xs),
        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = PetaColor.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        PetaToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun TileGrid(
    tiles: List<WatchDisplayTile>,
    t: (LangKeys) -> String,
    onClick: (WatchDisplayTile) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PetaDp.md)) {
        tiles.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
            ) {
                pair.forEach { tile ->
                    val (color, icon, labelKey, tint) = when (tile) {
                        WatchDisplayTile.MAP_MODE -> TileSpec(PetaColor.BadgeBlue, PetaIcons.MapFold, LangKeys.WATCH_DISPLAY_TILE_MAP_MODE, PetaColor.TextPrimary)
                        WatchDisplayTile.TEXT_COLOR -> TileSpec(PetaColor.BadgeAmber, PetaIcons.TextAa, LangKeys.WATCH_DISPLAY_TILE_TEXT_COLOR, PetaColor.OnAccent)
                        WatchDisplayTile.INFO -> TileSpec(PetaColor.BadgeCyan, PetaIcons.Clock, LangKeys.WATCH_DISPLAY_TILE_INFO, PetaColor.OnAccent)
                        WatchDisplayTile.VIBRATION -> TileSpec(PetaColor.BadgeRose, PetaIcons.Vibration, LangKeys.WATCH_DISPLAY_TILE_VIBRATION, PetaColor.TextPrimary)
                        WatchDisplayTile.AOD -> TileSpec(PetaColor.Accent, PetaIcons.Moon, LangKeys.WATCH_DISPLAY_TILE_AOD, PetaColor.OnAccent)
                        WatchDisplayTile.UNITS -> TileSpec(PetaColor.BadgeIndigo, PetaIcons.Ruler, LangKeys.WATCH_DISPLAY_TILE_UNITS, PetaColor.TextPrimary)
                    }
                    PetaCustomiseTile(
                        badgeColor = color,
                        icon = icon,
                        label = t(labelKey),
                        iconTint = tint,
                        onClick = { onClick(tile) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private data class TileSpec(
    val color: androidx.compose.ui.graphics.Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val labelKey: LangKeys,
    val tint: androidx.compose.ui.graphics.Color,
)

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
