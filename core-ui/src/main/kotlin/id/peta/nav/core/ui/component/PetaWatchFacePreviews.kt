package id.peta.nav.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaHudTypography
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.WatchDisplayMode
import id.peta.nav.shared.model.WatchHudStyle

/** Localized values rendered inside the Watch Display OLED preview (strictly RAM-only). */
data class WatchFacePreviewData(
    val maneuver: ManeuverCode,
    val distanceText: String,
    val streetShort: String,
    val streetTurn: String,
    val clock: String,
    val topMeta: String,
    val etaFull: String,
    val etaShort: String,
    val arriveText: String,
    val remainValue: String,
    val remainUnit: String,
    val etaUnit: String,
    val stepValue: String,
    val stepLabel: String,
    val hapticEarly: String,
    val hapticFinal: String,
    val hapticEarlyLabel: String,
    val hapticFinalLabel: String,
    val hapticShortLabel: String,
    val meterUnit: String,
)

/** Dispatches to the exact Page 4 OLED face layout for the selected mode and sub-style. */
@Composable
fun PetaWatchFacePreview(
    mode: WatchDisplayMode,
    hudStyle: WatchHudStyle,
    data: WatchFacePreviewData,
    streetMaxLines: Int,
    showCenterEta: Boolean,
    showRingProgress: Boolean,
    showStreetBottom: Boolean,
    modifier: Modifier = Modifier,
) {
    when (mode) {
        WatchDisplayMode.COMPACT -> CompactWatchFace(data, streetMaxLines, modifier)
        WatchDisplayMode.MAP -> MapWatchFace(data, streetMaxLines, modifier)
        WatchDisplayMode.AOD -> AmbientWatchFace(data, streetMaxLines, modifier)
        WatchDisplayMode.HUD -> when (hudStyle) {
            WatchHudStyle.LANE -> HudLaneWatchFace(data, modifier)
            WatchHudStyle.CAPSULE -> HudCapsuleWatchFace(data, showCenterEta, showStreetBottom, modifier)
            WatchHudStyle.DIAL -> HudDialWatchFace(data, showRingProgress, showStreetBottom, modifier)
        }
    }
}

@Composable
private fun CompactWatchFace(data: WatchFacePreviewData, streetMaxLines: Int, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = PetaDp.sm, vertical = PetaDp.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PetaDp.xs),
        ) {
            Box(
                modifier = Modifier
                    .size(PetaDp.microClose)
                    .clip(CircleShape)
                    .background(PetaColor.StopSurface)
                    .border(PetaDp.hairline, PetaColor.StopBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PetaIcons.Close,
                    contentDescription = null,
                    tint = PetaColor.TextPrimary,
                    modifier = Modifier.size(PetaDp.microCloseIcon),
                )
            }
            Text(text = data.topMeta, style = PetaHudTypography.watchMeta, color = PetaColor.StatusWarn, maxLines = 1)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            HapticMicroBadge(data.hapticEarly, data.meterUnit, data.hapticEarlyLabel, PetaColor.Accent, PetaColor.HudHapticSurface)
            PetaHudArrow(
                maneuverCode = data.maneuver,
                isAmbient = false,
                color = PetaColor.TextPrimary,
                modifier = Modifier.size(PetaDp.heroArrow),
            )
            HapticMicroBadge(data.hapticFinal, data.meterUnit, data.hapticFinalLabel, PetaColor.StatusWarn, PetaColor.WarnSoft)
        }
        Text(text = data.distanceText, style = PetaHudTypography.watchCompactDistance, maxLines = 1)
        Text(
            text = data.streetTurn,
            style = PetaHudTypography.heroStreet,
            textAlign = TextAlign.Center,
            maxLines = streetMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
        Text(text = data.etaFull, style = PetaHudTypography.watchMeta, maxLines = 1)
    }
}

@Composable
private fun HapticMicroBadge(
    value: String,
    unit: String,
    caption: String,
    ringColor: Color,
    surfaceColor: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(PetaDp.hapticBadge)
                .clip(CircleShape)
                .background(surfaceColor)
                .border(PetaDp.hairline, ringColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = value, style = PetaHudTypography.watchBadgeValue, maxLines = 1)
                Text(text = unit, style = PetaHudTypography.watchBadgeLabel, color = ringColor, maxLines = 1)
            }
        }
        Text(text = caption, style = PetaHudTypography.watchBadgeLabel, maxLines = 1)
    }
}

@Composable
private fun MapWatchFace(data: WatchFacePreviewData, streetMaxLines: Int, modifier: Modifier) {
    Box(modifier = modifier.fillMaxSize().background(PetaColor.WatchScreen)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawLine(PetaColor.WatchRoad, Offset(0f, h * 0.25f), Offset(w, h * 0.35f), strokeWidth = 10f)
            drawLine(PetaColor.WatchRoad, Offset(0f, h * 0.62f), Offset(w, h * 0.56f), strokeWidth = 9f)
            drawLine(PetaColor.WatchRoad, Offset(w * 0.25f, 0f), Offset(w * 0.32f, h), strokeWidth = 8f)
            drawLine(PetaColor.WatchRoadAlt, Offset(w * 0.68f, 0f), Offset(w * 0.62f, h), strokeWidth = 11f)
            val route = Path().apply {
                moveTo(w * 0.46f, h * 0.60f)
                lineTo(w * 0.46f, h * 0.33f)
                lineTo(w * 0.84f, h * 0.33f)
            }
            drawPath(route, PetaColor.Accent.copy(alpha = 0.22f), style = Stroke(14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(route, PetaColor.Accent, style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(PetaColor.Accent.copy(alpha = 0.24f), radius = 18f, center = Offset(w * 0.46f, h * 0.48f))
            drawCircle(PetaColor.Accent, radius = 9f, center = Offset(w * 0.46f, h * 0.48f))
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = PetaDp.sm)
                .clip(PetaShapes.pill)
                .background(PetaColor.CapsuleSurface)
                .border(PetaDp.hairline, PetaColor.CapsuleBorder, PetaShapes.pill)
                .padding(horizontal = PetaDp.md, vertical = PetaDp.xs),
        ) {
            Text(text = data.topMeta, style = PetaHudTypography.watchBadgeValue, maxLines = 1)
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, PetaColor.Background.copy(alpha = 0.94f), PetaColor.Background)))
                .padding(horizontal = PetaDp.md, vertical = PetaDp.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PetaDp.xs),
            ) {
                PetaHudArrow(data.maneuver, isAmbient = false, color = PetaColor.TextPrimary, modifier = Modifier.size(PetaDp.icon))
                Text(text = data.distanceText, style = PetaHudTypography.heroDistance, maxLines = 1)
            }
            Text(text = data.streetShort, style = PetaHudTypography.heroStreet, maxLines = streetMaxLines, overflow = TextOverflow.Ellipsis)
            Text(text = data.etaFull, style = PetaHudTypography.watchMeta, maxLines = 1)
        }
    }
}

@Composable
private fun AmbientWatchFace(data: WatchFacePreviewData, streetMaxLines: Int, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(PetaDp.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PetaHudArrow(
            maneuverCode = data.maneuver,
            isAmbient = true,
            color = PetaColor.TextSecondary,
            modifier = Modifier.size(PetaDp.heroArrow),
        )
        Text(text = data.distanceText, style = PetaHudTypography.watchCompactDistance, color = PetaColor.TextMuted, maxLines = 1)
        Text(
            text = data.streetShort,
            style = PetaHudTypography.heroStreet,
            color = PetaColor.TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = streetMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
