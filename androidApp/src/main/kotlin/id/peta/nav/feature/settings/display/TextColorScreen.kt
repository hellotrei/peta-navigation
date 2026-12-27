package id.peta.nav.feature.settings.display

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaCircleIconButton
import id.peta.nav.core.ui.component.PetaHudArrow
import id.peta.nav.core.ui.component.PetaSegmentedPill
import id.peta.nav.core.ui.component.PetaToggleSwitch
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaHudTypography
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.WatchAccentColor
import id.peta.nav.shared.model.WatchTextSize

/** Screen 13: Watch HUD text scale, accent palette, and street line customization. */
@Composable
fun TextColorScreen(
    uiState: WatchCustomizationUiState,
    onAction: (WatchCustomizationUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }
    val accentHex = uiState.accentColor.toComposeColor()
    val distanceStyle = (if (uiState.textSize == WatchTextSize.LARGE) {
        PetaHudTypography.hudDistance
    } else {
        PetaHudTypography.watchCompactDistance
    }).copy(
        color = accentHex,
        fontWeight = if (uiState.boldDistance) FontWeight.Bold else FontWeight.Medium,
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
                title = t(LangKeys.TEXT_COLOR_TITLE),
                backLabel = t(LangKeys.COMMON_BACK),
                trailingLabel = t(LangKeys.TEXT_COLOR_RESET),
                trailingColor = PetaColor.TextSecondary,
                onBack = { onAction(WatchCustomizationUiAction.Dismiss) },
                onTrailing = { onAction(WatchCustomizationUiAction.ResetTextColor) },
            )

            PetaCard {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    MiniRoundWatchPreview {
                        Text(text = t(LangKeys.WATCH_DISPLAY_PREVIEW_CLOCK), style = PetaHudTypography.heroEta)
                        PetaHudArrow(
                            maneuverCode = ManeuverCode.TURN_RIGHT,
                            isAmbient = false,
                            color = PetaColor.TextPrimary,
                            modifier = Modifier.size(PetaDp.heroArrow),
                        )
                        Text(
                            text = t(if (uiState.useMiles) LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_MI else LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_KM),
                            style = distanceStyle,
                            maxLines = 1,
                        )
                        Text(
                            text = t(LangKeys.WATCH_DISPLAY_PREVIEW_STREET_TURN),
                            style = PetaHudTypography.heroStreet,
                            textAlign = TextAlign.Center,
                            maxLines = if (uiState.streetTwoLines) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            PetaCard {
                Text(text = t(LangKeys.TEXT_COLOR_SIZE_TITLE), style = MaterialTheme.typography.titleMedium)
                PetaSegmentedPill(
                    items = listOf(t(LangKeys.TEXT_COLOR_SIZE_NORMAL), t(LangKeys.TEXT_COLOR_SIZE_LARGE)),
                    selectedIndex = if (uiState.textSize == WatchTextSize.NORMAL) 0 else 1,
                    onSelect = { idx ->
                        onAction(
                            WatchCustomizationUiAction.SetTextSize(
                                if (idx == 0) WatchTextSize.NORMAL else WatchTextSize.LARGE,
                            ),
                        )
                    },
                )
                Text(text = t(LangKeys.TEXT_COLOR_SIZE_HINT), style = MaterialTheme.typography.bodyMedium)
            }

            PetaCard {
                Text(text = t(LangKeys.TEXT_COLOR_ACCENT_TITLE), style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    listOf(
                        WatchAccentColor.EMERALD to LangKeys.TEXT_COLOR_ACCENT_EMERALD,
                        WatchAccentColor.CYAN to LangKeys.TEXT_COLOR_ACCENT_CYAN,
                        WatchAccentColor.AMBER to LangKeys.TEXT_COLOR_ACCENT_AMBER,
                        WatchAccentColor.WHITE to LangKeys.TEXT_COLOR_ACCENT_WHITE,
                    ).forEach { (option, labelKey) ->
                        AccentSwatch(
                            color = option.toComposeColor(),
                            label = t(labelKey),
                            selected = uiState.accentColor == option,
                            onClick = { onAction(WatchCustomizationUiAction.SetAccentColor(option)) },
                        )
                    }
                }
            }

            PetaCard {
                SwitchLine(
                    label = t(LangKeys.TEXT_COLOR_TOGGLE_TWO_LINES),
                    checked = uiState.streetTwoLines,
                    onCheckedChange = { onAction(WatchCustomizationUiAction.SetStreetTwoLines(it)) },
                )
                HorizontalDivider(color = PetaColor.Divider, thickness = PetaDp.hairline)
                SwitchLine(
                    label = t(LangKeys.TEXT_COLOR_TOGGLE_BOLD_DIST),
                    checked = uiState.boldDistance,
                    onCheckedChange = { onAction(WatchCustomizationUiAction.SetBoldDistance(it)) },
                )
            }

            PetaButton(
                text = t(LangKeys.TEXT_COLOR_CTA_APPLY),
                onClick = { onAction(WatchCustomizationUiAction.ApplyAndClose) },
            )
        }
    }
}

@Composable
internal fun SubScreenTopBar(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    trailingLabel: String? = null,
    trailingColor: Color = PetaColor.Accent,
    onTrailing: (() -> Unit)? = null,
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
        if (trailingLabel != null) {
            Text(
                text = trailingLabel,
                style = MaterialTheme.typography.labelLarge,
                color = trailingColor,
                modifier = if (onTrailing != null) {
                    Modifier
                        .clickable(role = Role.Button, onClick = onTrailing)
                        .padding(horizontal = PetaDp.xs, vertical = PetaDp.sm)
                } else {
                    Modifier.padding(horizontal = PetaDp.xs, vertical = PetaDp.sm)
                },
            )
        }
    }
}

@Composable
internal fun MiniRoundWatchPreview(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .size(PetaDp.miniWatch)
            .clip(CircleShape)
            .background(PetaColor.Background)
            .border(PetaDp.watchPreviewInset, PetaColor.BezelTop, CircleShape)
            .padding(PetaDp.lg),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
            content = content,
        )
    }
}

@Composable
private fun AccentSwatch(
    color: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
        modifier = Modifier.clickable(role = Role.RadioButton, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(PetaDp.swatchOuter)
                .clip(CircleShape)
                .then(
                    if (selected) {
                        Modifier.border(PetaDp.iconStroke, PetaColor.TextPrimary, CircleShape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(PetaDp.swatchInner)
                    .clip(CircleShape)
                    .background(color),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) PetaColor.TextPrimary else PetaColor.TextSecondary,
        )
    }
}

@Composable
internal fun SwitchLine(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = PetaDp.xs),
        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = PetaColor.TextPrimary)
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = PetaColor.TextSecondary)
            }
        }
        PetaToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

internal fun WatchAccentColor.toComposeColor(): Color = when (this) {
    WatchAccentColor.EMERALD -> PetaColor.Accent
    WatchAccentColor.CYAN -> PetaColor.BadgeCyan
    WatchAccentColor.AMBER -> PetaColor.StatusWarn
    WatchAccentColor.WHITE -> PetaColor.TextPrimary
}

@Preview(showBackground = true)
@Composable
private fun TextColorScreenPreview() {
    PetaTheme {
        TextColorScreen(uiState = WatchCustomizationUiState.placeholder(), onAction = {})
    }
}
