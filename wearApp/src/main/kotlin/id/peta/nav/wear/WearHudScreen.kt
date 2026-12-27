package id.peta.nav.wear

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import id.peta.nav.core.ui.component.PetaHudArrow
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaHudTypography
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.WatchHudStyle

/**
 * Glanceable Wear OS HUD: pure #000000 OLED, zero marquee, max 4 content elements.
 * Ambient mode swaps to the wireframe arrow and drops ETA + stop control (<= 15% on-pixel).
 */
@Composable
fun WearHudScreen(
    uiState: WearHudUiState,
    onAction: (WearHudUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PetaColor.Background)
            .padding(PetaDp.hudMargin),
        contentAlignment = Alignment.Center,
    ) {
        if (uiState.ambient) {
            WearAmbientHud(uiState)
        } else {
            when (uiState.hudStyle) {
                WatchHudStyle.LANE -> WearActiveHud(uiState, onAction)
                WatchHudStyle.CAPSULE -> WearCapsuleHud(uiState, onAction)
                WatchHudStyle.DIAL -> WearDialHud(uiState, onAction)
            }
        }
    }
}

@Composable
private fun WearActiveHud(
    uiState: WearHudUiState,
    onAction: (WearHudUiAction) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
    ) {
        if (!uiState.hasRoute) {
            Text(
                text = LangProvider.get(LangKeys.WEAR_HUD_WAITING, uiState.locale),
                style = PetaHudTypography.hudStatus,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            return@Column
        }
        val reconnecting = uiState.phase == WearHudPhase.RECONNECTING
        PetaHudArrow(
            maneuverCode = uiState.maneuver,
            isAmbient = false,
            color = PetaColor.TextPrimary,
            modifier = Modifier.requiredSize(PetaDp.hudArrow),
        )
        Text(
            text = uiState.distanceText,
            style = if (reconnecting) {
                PetaHudTypography.hudDistance.copy(color = PetaColor.TextMuted)
            } else {
                PetaHudTypography.hudDistance
            },
            maxLines = 1,
        )
        if (uiState.streetName.isNotEmpty()) {
            Text(
                text = uiState.streetName,
                style = PetaHudTypography.hudStreet,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val statusText = if (reconnecting) {
            LangProvider.get(LangKeys.WEAR_HUD_RECONNECTING, uiState.locale)
        } else {
            uiState.etaText
        }
        if (statusText.isNotEmpty()) {
            Text(
                text = statusText,
                style = PetaHudTypography.hudEta,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (uiState.showsStop) {
            WearStopPill(locale = uiState.locale, onStop = { onAction(WearHudUiAction.StopNavigation) })
        }
    }
}

@Composable
private fun WearCapsuleHud(
    uiState: WearHudUiState,
    onAction: (WearHudUiAction) -> Unit,
) {
    if (!uiState.hasRoute) {
        WearActiveHud(uiState, onAction)
        return
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PetaDp.sm),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(PetaDp.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .width(PetaDp.hudCapsuleHeroW)
                    .clip(PetaShapes.capsuleHero)
                    .background(PetaColor.CapsuleHeroSurface)
                    .border(PetaDp.hairline, PetaColor.CapsuleHeroBorder, PetaShapes.capsuleHero)
                    .padding(vertical = PetaDp.md, horizontal = PetaDp.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
            ) {
                PetaHudArrow(
                    maneuverCode = uiState.maneuver,
                    isAmbient = false,
                    color = PetaColor.TextPrimary,
                    modifier = Modifier.size(PetaDp.heroArrow),
                )
                Text(text = uiState.distanceText, style = PetaHudTypography.wearCapsuleDistance, maxLines = 1)
            }
            if (uiState.etaText.isNotEmpty()) {
                Text(
                    text = uiState.etaText,
                    style = PetaHudTypography.hudEta,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (uiState.streetName.isNotEmpty()) {
            Text(
                text = uiState.streetName,
                style = PetaHudTypography.hudStreet,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (uiState.showsStop) {
            WearStopPill(locale = uiState.locale, onStop = { onAction(WearHudUiAction.StopNavigation) })
        }
    }
}

@Composable
private fun WearDialHud(
    uiState: WearHudUiState,
    onAction: (WearHudUiAction) -> Unit,
) {
    if (!uiState.hasRoute) {
        WearActiveHud(uiState, onAction)
        return
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val d = size.minDimension
            val ringSize = d * 0.88f
            val topLeft = Offset((size.width - ringSize) / 2f, (size.height - ringSize) / 2f)
            val stroke = PetaDp.dialProgressStroke.toPx()
            drawArc(
                color = PetaColor.HudProgressTrack,
                startAngle = 130f,
                sweepAngle = 280f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(ringSize, ringSize),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = PetaColor.Accent,
                startAngle = 130f,
                sweepAngle = 202f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(ringSize, ringSize),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        WearActiveHud(uiState, onAction)
    }
}

@Composable
private fun WearStopPill(
    locale: AppLocale,
    onStop: () -> Unit,
) {
    val label = LangProvider.get(LangKeys.WEAR_HUD_STOP, locale)
    Box(
        modifier = Modifier
            .heightIn(min = PetaDp.touchMin)
            .clip(PetaShapes.pill)
            .background(PetaColor.StopSurface)
            .border(PetaDp.border, PetaColor.StopBorder, PetaShapes.pill)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onStop)
            .padding(horizontal = PetaDp.md),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = PetaIcons.Close,
            contentDescription = label,
            tint = PetaColor.TextPrimary,
            modifier = Modifier.size(PetaDp.icon),
        )
    }
}

@Composable
private fun WearAmbientHud(uiState: WearHudUiState) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
    ) {
        if (!uiState.hasRoute) {
            Text(
                text = LangProvider.get(LangKeys.WEAR_HUD_WAITING, uiState.locale),
                style = PetaHudTypography.hudStatus.copy(color = PetaColor.TextMuted),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            return@Column
        }
        PetaHudArrow(
            maneuverCode = uiState.maneuver,
            isAmbient = true,
            color = PetaColor.TextSecondary,
            modifier = Modifier.requiredSize(PetaDp.hudArrowAmbient),
        )
        Text(
            text = uiState.distanceText,
            style = PetaHudTypography.hudDistance.copy(color = PetaColor.TextMuted),
            maxLines = 1,
        )
        if (uiState.streetName.isNotEmpty()) {
            Text(
                text = uiState.streetName,
                style = PetaHudTypography.hudStreet.copy(color = PetaColor.TextSecondary),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun WearHudNavigatingPreview() {
    MaterialTheme {
        WearHudScreen(
            uiState = WearHudUiState.placeholder(phase = WearHudPhase.NAVIGATING),
            onAction = {},
        )
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun WearHudAmbientPreview() {
    MaterialTheme {
        WearHudScreen(
            uiState = WearHudUiState.placeholder(phase = WearHudPhase.NAVIGATING, ambient = true),
            onAction = {},
        )
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun WearHudCapsuleRoundPreview() {
    MaterialTheme {
        WearHudScreen(
            uiState = WearHudUiState.placeholder(phase = WearHudPhase.NAVIGATING, hudStyle = WatchHudStyle.CAPSULE),
            onAction = {},
        )
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun WearHudDialRoundPreview() {
    MaterialTheme {
        WearHudScreen(
            uiState = WearHudUiState.placeholder(phase = WearHudPhase.NAVIGATING, hudStyle = WatchHudStyle.DIAL),
            onAction = {},
        )
    }
}

@Preview(device = "id:wearos_square", showSystemUi = true)
@Composable
private fun WearHudSquarePreview() {
    MaterialTheme {
        WearHudScreen(
            uiState = WearHudUiState.placeholder(phase = WearHudPhase.NAVIGATING, hudStyle = WatchHudStyle.LANE),
            onAction = {},
        )
    }
}
