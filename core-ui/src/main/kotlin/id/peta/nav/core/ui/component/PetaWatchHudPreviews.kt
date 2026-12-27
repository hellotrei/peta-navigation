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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaHudTypography
import id.peta.nav.core.ui.theme.PetaShapes

/** Perspective lane-flow HUD preview powered strictly by CanonicalNavState values. */
@Composable
internal fun HudLaneWatchFace(data: WatchFacePreviewData, modifier: Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val lane = Path().apply {
                moveTo(w * 0.18f, h)
                cubicTo(w * 0.28f, h * 0.74f, w * 0.37f, h * 0.62f, w * 0.50f, h * 0.55f)
                cubicTo(w * 0.63f, h * 0.62f, w * 0.72f, h * 0.74f, w * 0.82f, h)
                close()
            }
            drawPath(lane, PetaColor.HudLaneSurface)
            val leftRail = Path().apply {
                moveTo(w * 0.20f, h)
                cubicTo(w * 0.30f, h * 0.74f, w * 0.39f, h * 0.62f, w * 0.50f, h * 0.55f)
            }
            val rightRail = Path().apply {
                moveTo(w * 0.80f, h)
                cubicTo(w * 0.70f, h * 0.74f, w * 0.61f, h * 0.62f, w * 0.50f, h * 0.55f)
            }
            drawPath(leftRail, PetaColor.Accent.copy(alpha = 0.22f), style = Stroke(7f, cap = StrokeCap.Round))
            drawPath(rightRail, PetaColor.Accent.copy(alpha = 0.22f), style = Stroke(7f, cap = StrokeCap.Round))
            drawPath(leftRail, PetaColor.Accent, style = Stroke(2.4f, cap = StrokeCap.Round))
            drawPath(rightRail, PetaColor.Accent, style = Stroke(2.4f, cap = StrokeCap.Round))
            val chevY = floatArrayOf(0.73f, 0.66f, 0.60f)
            val chevColors = arrayOf(PetaColor.Accent, PetaColor.HudCyanLight, PetaColor.TextPrimary)
            chevY.forEachIndexed { idx, fy ->
                val spread = w * (if (idx == 1) 0.055f else 0.045f)
                val path = Path().apply {
                    moveTo(w * 0.50f - spread, h * (fy + 0.028f))
                    lineTo(w * 0.50f, h * fy)
                    lineTo(w * 0.50f + spread, h * (fy + 0.028f))
                }
                drawPath(path, chevColors[idx], style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            drawCircle(PetaColor.Accent.copy(alpha = 0.24f), radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.83f))
            drawCircle(PetaColor.Accent, radius = w * 0.038f, center = Offset(w * 0.50f, h * 0.83f))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = PetaDp.md, horizontal = PetaDp.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = data.clock, style = PetaHudTypography.heroEta, maxLines = 1)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PetaDp.xs),
                ) {
                    PetaHudArrow(
                        maneuverCode = data.maneuver,
                        isAmbient = false,
                        color = PetaColor.TextPrimary,
                        modifier = Modifier.size(PetaDp.smallArrow),
                    )
                    Text(text = data.distanceText, style = PetaHudTypography.heroDistance, maxLines = 1)
                }
                Text(text = data.streetShort, style = PetaHudTypography.heroStreet, maxLines = 1)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlankPill(data.remainValue, data.remainUnit, PetaColor.TextSecondary)
                FlankPill(data.etaShort.substringBefore(" "), data.etaUnit, PetaColor.HudCyanLight)
            }
            Text(text = data.arriveText, style = PetaHudTypography.watchBadgeLabel, maxLines = 1)
        }
    }
}

@Composable
private fun FlankPill(value: String, unit: String, unitColor: Color) {
    Column(
        modifier = Modifier
            .clip(PetaShapes.dialBadge)
            .background(PetaColor.Surface)
            .border(PetaDp.hairline, PetaColor.Border, PetaShapes.dialBadge)
            .padding(horizontal = PetaDp.sm, vertical = PetaDp.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value, style = PetaHudTypography.watchBadgeValue, maxLines = 1)
        Text(text = unit, style = PetaHudTypography.watchBadgeLabel, color = unitColor, maxLines = 1)
    }
}

/** Three-capsule HUD preview matching Screen 09. */
@Composable
internal fun HudCapsuleWatchFace(
    data: WatchFacePreviewData,
    showCenterEta: Boolean,
    showStreetBottom: Boolean,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = PetaDp.md, horizontal = PetaDp.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = data.clock, style = PetaHudTypography.heroEta, maxLines = 1)
        Row(
            horizontalArrangement = Arrangement.spacedBy(PetaDp.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .width(PetaDp.hudCapsuleW)
                    .height(PetaDp.hudCapsuleH)
                    .clip(PetaShapes.capsule)
                    .background(PetaColor.CapsuleSurface)
                    .border(PetaDp.hairline, PetaColor.CapsuleBorder, PetaShapes.capsule),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                Text(text = data.remainValue, style = PetaHudTypography.watchBadgeValue, maxLines = 1)
                Text(text = data.remainUnit, style = PetaHudTypography.watchBadgeLabel, maxLines = 1)
                Box(
                    modifier = Modifier
                        .width(PetaDp.progressBarW)
                        .height(PetaDp.progressBarH)
                        .clip(PetaShapes.pill)
                        .background(PetaColor.TrackOff),
                ) {
                    Box(
                        modifier = Modifier
                            .width(PetaDp.lg)
                            .height(PetaDp.progressBarH)
                            .clip(PetaShapes.pill)
                            .background(PetaColor.Accent),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .width(PetaDp.hudCapsuleHeroW)
                    .height(PetaDp.hudCapsuleHeroH)
                    .clip(PetaShapes.capsuleHero)
                    .background(PetaColor.CapsuleHeroSurface)
                    .border(PetaDp.hairline, PetaColor.CapsuleHeroBorder, PetaShapes.capsuleHero),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                PetaHudArrow(
                    maneuverCode = data.maneuver,
                    isAmbient = false,
                    color = PetaColor.TextPrimary,
                    modifier = Modifier.size(PetaDp.smallArrow),
                )
                Text(text = data.distanceText, style = PetaHudTypography.wearCapsuleDistance, maxLines = 1)
                if (showCenterEta) {
                    Text(text = data.etaShort, style = PetaHudTypography.watchBadgeLabel, color = PetaColor.TextPrimary, maxLines = 1)
                }
            }
            Column(
                modifier = Modifier
                    .width(PetaDp.hudCapsuleW)
                    .height(PetaDp.hudCapsuleH)
                    .clip(PetaShapes.capsule)
                    .background(PetaColor.CapsuleSurface)
                    .border(PetaDp.hairline, PetaColor.CapsuleBorder, PetaShapes.capsule),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                Icon(
                    imageVector = PetaIcons.Vibration,
                    contentDescription = null,
                    tint = PetaColor.StatusWarn,
                    modifier = Modifier.size(PetaDp.lg),
                )
                Text(text = "${data.hapticEarly}${data.meterUnit}", style = PetaHudTypography.watchBadgeLabel, color = PetaColor.StatusWarn, maxLines = 1)
                Text(text = data.stepValue, style = PetaHudTypography.watchBadgeLabel, color = PetaColor.HudCyanLight, maxLines = 1)
            }
        }
        if (showStreetBottom) {
            Text(text = data.streetShort, style = PetaHudTypography.heroStreet, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Concentric radial progress dial HUD preview matching Screen 10. */
@Composable
internal fun HudDialWatchFace(
    data: WatchFacePreviewData,
    showRingProgress: Boolean,
    showStreetBottom: Boolean,
    modifier: Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val d = size.minDimension
            val outer = d * 0.78f
            val inner = d * 0.56f
            val outerStroke = PetaDp.dialOuterStroke.toPx()
            val innerStroke = PetaDp.dialProgressStroke.toPx()
            val outerTopLeft = Offset((size.width - outer) / 2f, (size.height - outer) / 2f)
            val innerTopLeft = Offset((size.width - inner) / 2f, (size.height - inner) / 2f)
            drawCircle(PetaColor.HudDialTrack, radius = d * 0.34f, style = Stroke(2f))
            drawArc(PetaColor.BadgeCyan, 145f, 77f, false, outerTopLeft, Size(outer, outer), style = Stroke(outerStroke, cap = StrokeCap.Round))
            drawArc(PetaColor.StatusWarn, -42f, 77f, false, outerTopLeft, Size(outer, outer), style = Stroke(outerStroke, cap = StrokeCap.Round))
            if (showRingProgress) {
                drawArc(PetaColor.HudProgressTrack, 130f, 280f, false, innerTopLeft, Size(inner, inner), style = Stroke(innerStroke, cap = StrokeCap.Round))
                drawArc(PetaColor.Accent, 130f, 202f, false, innerTopLeft, Size(inner, inner), style = Stroke(innerStroke, cap = StrokeCap.Round))
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(PetaDp.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = data.clock, style = PetaHudTypography.heroEta, maxLines = 1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DialFlankBadge(data.stepValue, data.stepLabel, PetaColor.BadgeCyan, PetaColor.HudBadgeCyanSurface)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PetaHudArrow(
                        maneuverCode = data.maneuver,
                        isAmbient = false,
                        color = PetaColor.TextPrimary,
                        modifier = Modifier.size(PetaDp.smallArrow),
                    )
                    Text(text = data.distanceText, style = PetaHudTypography.heroDistance, maxLines = 1)
                }
                DialFlankBadge(data.hapticEarly, data.hapticShortLabel, PetaColor.StatusWarn, PetaColor.HudBadgeWarnSurface)
            }
            Text(
                text = if (showStreetBottom) data.streetShort else "${data.etaShort} · ${data.remainValue} ${data.remainUnit}",
                style = PetaHudTypography.heroEta,
                color = PetaColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DialFlankBadge(value: String, caption: String, border: Color, fill: Color) {
    Column(
        modifier = Modifier
            .width(PetaDp.dialBadgeW)
            .height(PetaDp.dialBadgeH)
            .clip(PetaShapes.dialBadge)
            .background(fill)
            .border(PetaDp.hairline, border, PetaShapes.dialBadge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = value, style = PetaHudTypography.watchBadgeValue, maxLines = 1)
        Text(text = caption, style = PetaHudTypography.watchBadgeLabel, color = border, maxLines = 1)
    }
}
