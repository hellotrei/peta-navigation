package id.peta.nav.feature.settings.display

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaBadgeIcon
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaHudArrow
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaHudTypography
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.ManeuverCode

/** Screen 14: Checklist of CanonicalNavState elements shown on the watch face. */
@Composable
fun ScreenInfoScreen(
    uiState: WatchCustomizationUiState,
    onAction: (WatchCustomizationUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }
    val counter = t(LangKeys.SCREEN_INFO_COUNTER_FMT).format(uiState.activeInfoCount)
    val accentHex = uiState.accentColor.toComposeColor()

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
                title = t(LangKeys.SCREEN_INFO_TITLE),
                backLabel = t(LangKeys.COMMON_BACK),
                trailingLabel = counter,
                trailingColor = PetaColor.Accent,
                onBack = { onAction(WatchCustomizationUiAction.Dismiss) },
            )

            PetaCard {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    MiniRoundWatchPreview {
                        if (uiState.showClock) {
                            Text(text = t(LangKeys.WATCH_DISPLAY_PREVIEW_CLOCK), style = PetaHudTypography.heroEta)
                        }
                        PetaHudArrow(
                            maneuverCode = ManeuverCode.TURN_RIGHT,
                            isAmbient = false,
                            color = PetaColor.TextPrimary,
                            modifier = Modifier.size(PetaDp.heroArrow),
                        )
                        Text(
                            text = t(if (uiState.useMiles) LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_MI else LangKeys.WATCH_DISPLAY_PREVIEW_DISTANCE_KM),
                            style = PetaHudTypography.watchCompactDistance.copy(color = accentHex),
                            maxLines = 1,
                        )
                        Text(
                            text = t(LangKeys.WATCH_DISPLAY_PREVIEW_STREET),
                            style = PetaHudTypography.heroStreet,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (uiState.showEta || uiState.showRemainingDistance) {
                            val bottom = listOfNotNull(
                                t(LangKeys.WATCH_DISPLAY_PREVIEW_ETA_SHORT).takeIf { uiState.showEta },
                                "${t(if (uiState.useMiles) LangKeys.WATCH_DISPLAY_PREVIEW_REMAIN_VAL_MI else LangKeys.WATCH_DISPLAY_PREVIEW_REMAIN_VAL)} ${t(if (uiState.useMiles) LangKeys.WATCH_DISPLAY_PREVIEW_UNIT_MI else LangKeys.WATCH_DISPLAY_PREVIEW_UNIT_KM)}"
                                    .takeIf { uiState.showRemainingDistance },
                            ).joinToString(" · ")
                            Text(text = bottom, style = PetaHudTypography.watchMeta, maxLines = 1)
                        }
                    }
                }
            }

            Text(text = t(LangKeys.SCREEN_INFO_SECTION), style = MaterialTheme.typography.titleMedium)

            PetaCard {
                SwitchLine(
                    label = t(LangKeys.SCREEN_INFO_CLOCK_TITLE),
                    subtitle = t(LangKeys.SCREEN_INFO_CLOCK_SUB),
                    checked = uiState.showClock,
                    onCheckedChange = { onAction(WatchCustomizationUiAction.SetShowClock(it)) },
                )
                HorizontalDivider(color = PetaColor.Divider, thickness = PetaDp.hairline)
                SwitchLine(
                    label = t(LangKeys.SCREEN_INFO_ETA_TITLE),
                    subtitle = t(LangKeys.SCREEN_INFO_ETA_SUB),
                    checked = uiState.showEta,
                    onCheckedChange = { onAction(WatchCustomizationUiAction.SetShowEta(it)) },
                )
                HorizontalDivider(color = PetaColor.Divider, thickness = PetaDp.hairline)
                SwitchLine(
                    label = t(LangKeys.SCREEN_INFO_REMAIN_TITLE),
                    subtitle = t(LangKeys.SCREEN_INFO_REMAIN_SUB),
                    checked = uiState.showRemainingDistance,
                    onCheckedChange = { onAction(WatchCustomizationUiAction.SetShowRemainingDistance(it)) },
                )
                HorizontalDivider(color = PetaColor.Divider, thickness = PetaDp.hairline)
                SwitchLine(
                    label = t(LangKeys.SCREEN_INFO_STEP_TITLE),
                    subtitle = t(LangKeys.SCREEN_INFO_STEP_SUB),
                    checked = uiState.showStepIndex,
                    onCheckedChange = { onAction(WatchCustomizationUiAction.SetShowStepIndex(it)) },
                )
                HorizontalDivider(color = PetaColor.Divider, thickness = PetaDp.hairline)
                SwitchLine(
                    label = t(LangKeys.SCREEN_INFO_HAPTIC_TITLE),
                    subtitle = t(LangKeys.SCREEN_INFO_HAPTIC_SUB),
                    checked = uiState.showHapticBadge,
                    onCheckedChange = { onAction(WatchCustomizationUiAction.SetShowHapticBadge(it)) },
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = PetaShapes.cardLarge,
                color = PetaColor.AccentOutlineSurface,
                border = BorderStroke(PetaDp.hairline, PetaColor.AccentBorder),
            ) {
                Row(
                    modifier = Modifier.padding(PetaDp.md),
                    horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PetaBadgeIcon(
                        icon = PetaIcons.Info,
                        backgroundColor = PetaColor.AccentMid,
                        iconTint = PetaColor.Accent,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
                        Text(text = t(LangKeys.SCREEN_INFO_TIP_TITLE), style = MaterialTheme.typography.labelLarge)
                        Text(text = t(LangKeys.SCREEN_INFO_TIP_BODY), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            PetaButton(
                text = t(LangKeys.SCREEN_INFO_CTA_SAVE),
                onClick = { onAction(WatchCustomizationUiAction.ApplyAndClose) },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ScreenInfoScreenPreview() {
    PetaTheme {
        ScreenInfoScreen(uiState = WatchCustomizationUiState.placeholder(), onAction = {})
    }
}
