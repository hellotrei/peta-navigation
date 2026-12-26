package id.peta.nav.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import id.peta.nav.core.ui.icon.DEG_TO_RAD
import id.peta.nav.core.ui.icon.ICON_CENTER
import id.peta.nav.core.ui.icon.ICON_VIEWPORT
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.icon.ring
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.shared.model.ManeuverCode
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private const val HUD_STROKE_LIVE = 4.5f
private const val HUD_STROKE_AMBIENT = 2f
private const val HUD_CORNER_RADIUS = 3f
private const val HUD_HEAD_LENGTH = 5f
private const val HUD_HEAD_SPREAD = 0.6632f // 38 degrees in radians
private const val EMBLEM_GLYPH_RATIO = 0.62f

/**
 * Turn-arrow HUD glyph. Active (interactive) mode draws a thick solid stroke,
 * ambient mode the 2dp wireframe; both are plain `ImageVector`s, so no bitmap is allocated.
 */
@Composable
fun PetaHudArrow(
    maneuverCode: ManeuverCode,
    isAmbient: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val vector = remember(maneuverCode, isAmbient) { PetaHudArrows.of(maneuverCode, isAmbient) }
    Image(
        imageVector = vector,
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = modifier.size(PetaDp.icon),
    )
}

/**
 * Circular icon badge. The `24.dp` glyph is centered by the `Box`, which matches the
 * §7.4 offset formula `(badgeSize - 24 * iconScale) / 2` at `iconScale = 1`.
 */
@Composable
fun PetaBadgeIcon(
    icon: ImageVector,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = PetaDp.badge,
    iconTint: Color = PetaColor.TextPrimary,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(PetaShapes.pill)
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(PetaDp.icon),
        )
    }
}

/** Peta emblem: emerald disc with the centered navigation glyph. */
@Composable
fun PetaEmblem(
    size: Dp = PetaDp.badge,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(PetaShapes.pill)
            .background(PetaColor.Accent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = PetaIcons.NavArrow,
            contentDescription = null,
            tint = PetaColor.OnAccent,
            modifier = Modifier.size(size * EMBLEM_GLYPH_RATIO),
        )
    }
}

/**
 * OLED toggle switch (44x26 track, 20dp thumb). Touch target height is `48.dp` and
 * `toggleable(role = Role.Switch)` exposes the switch semantics for TalkBack.
 */
@Composable
fun PetaToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) PetaDp.switchThumbTravel else Dp(0f),
        label = "PetaToggleThumb",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) PetaColor.Accent else PetaColor.TrackOff,
        label = "PetaToggleTrack",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) PetaColor.OnAccent else PetaColor.TextSecondary,
        label = "PetaToggleThumbTint",
    )

    Box(
        modifier = modifier
            .heightIn(min = PetaDp.touchMin)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(PetaDp.switchTrackWidth, PetaDp.switchTrackHeight)
                .clip(PetaShapes.pill)
                .background(trackColor)
                .padding(PetaDp.switchThumbInset),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(PetaDp.switchThumb)
                    .clip(PetaShapes.pill)
                    .background(thumbColor),
            )
        }
    }
}

/** Stroke-only HUD turn arrows for all 17 [ManeuverCode] values, cached per state. */
internal object PetaHudArrows {
    private typealias Pt = Pair<Float, Float>

    fun of(maneuver: ManeuverCode, isAmbient: Boolean): ImageVector =
        ImageVector.Builder(
            name = "PetaHud_${maneuver.name}_${if (isAmbient) "AOD" else "LIVE"}",
            defaultWidth = PetaDp.icon,
            defaultHeight = PetaDp.icon,
            viewportWidth = ICON_VIEWPORT,
            viewportHeight = ICON_VIEWPORT,
        ).addPath(
            pathData = PathBuilder().apply { route(maneuver) }.nodes,
            stroke = SolidColor(Color.White),
            strokeLineWidth = if (isAmbient) HUD_STROKE_AMBIENT else HUD_STROKE_LIVE,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()

    private fun PathBuilder.route(code: ManeuverCode) {
        when (code) {
            ManeuverCode.STRAIGHT, ManeuverCode.UNKNOWN -> poly(listOf(12f to 20.4f, 12f to 6.8f))
            ManeuverCode.SLIGHT_LEFT -> poly(listOf(14.4f to 20.4f, 14.4f to 13.6f, 10.2f to 6.8f))
            ManeuverCode.TURN_LEFT -> poly(listOf(16.0f to 20.4f, 16.0f to 12.0f, 8.2f to 12.0f))
            ManeuverCode.SHARP_LEFT -> poly(listOf(16.2f to 19.4f, 16.2f to 8.6f, 7.8f to 15.2f))
            ManeuverCode.SLIGHT_RIGHT -> poly(listOf(9.6f to 20.4f, 9.6f to 13.6f, 13.8f to 6.8f))
            ManeuverCode.TURN_RIGHT -> poly(listOf(8.0f to 20.4f, 8.0f to 12.0f, 15.8f to 12.0f))
            ManeuverCode.SHARP_RIGHT -> poly(listOf(7.8f to 19.4f, 7.8f to 8.6f, 16.2f to 15.2f))
            ManeuverCode.UTURN_LEFT -> poly(
                listOf(15.6f to 20.4f, 15.6f to 10.4f, 8.4f to 10.4f, 8.4f to 16.4f),
            )
            ManeuverCode.UTURN_RIGHT -> poly(
                listOf(8.4f to 20.4f, 8.4f to 10.4f, 15.6f to 10.4f, 15.6f to 16.4f),
            )
            ManeuverCode.MERGE -> {
                poly(listOf(7.4f to 18.4f, 9.6f to 14.4f, 12.0f to 12.6f), head = false)
                poly(listOf(12.0f to 20.4f, 12.0f to 7.0f))
            }
            ManeuverCode.FERRY -> {
                moveTo(4.8f, 15.2f); lineTo(19.2f, 15.2f); lineTo(16.2f, 19.6f); lineTo(7.8f, 19.6f); close()
                moveTo(9.6f, 12.0f); lineTo(9.6f, 8.4f); lineTo(14.4f, 8.4f); lineTo(14.4f, 12.0f)
            }
            ManeuverCode.ARRIVED -> {
                moveTo(8.4f, 3.8f); lineTo(8.4f, 20.4f)
                moveTo(8.4f, 4.6f); lineTo(17.2f, 7.8f); lineTo(8.4f, 11.0f)
            }
            ManeuverCode.ROUNDABOUT_EXIT_1 -> roundabout(0f)
            ManeuverCode.ROUNDABOUT_EXIT_2 -> roundabout(-55f)
            ManeuverCode.ROUNDABOUT_EXIT_3 -> roundabout(-125f)
            ManeuverCode.ROUNDABOUT_EXIT_4 -> roundabout(180f)
        }
    }

    private fun PathBuilder.roundabout(exitAngleDeg: Float) {
        ring(ICON_CENTER, ICON_CENTER, 6.2f)
        poly(listOf(12f to 21.2f, 12f to 18.2f), head = false)
        val angle = exitAngleDeg * DEG_TO_RAD
        val exit = listOf(
            (12f + 6.2f * cos(angle)) to (12f + 6.2f * sin(angle)),
            (12f + 11.2f * cos(angle)) to (12f + 11.2f * sin(angle)),
        )
        poly(exit)
    }

    private fun PathBuilder.poly(pts: List<Pt>, head: Boolean = true, radius: Float = HUD_CORNER_RADIUS) {
        if (pts.size < 2) return
        moveTo(pts.first().first, pts.first().second)
        for (index in 1 until pts.size - 1) {
            val previous = pts[index - 1]
            val corner = pts[index]
            val next = pts[index + 1]
            val entry = toward(corner, previous, minOf(radius, distance(corner, previous) * 0.45f))
            val exit = toward(corner, next, minOf(radius, distance(corner, next) * 0.45f))
            lineTo(entry.first, entry.second)
            quadTo(corner.first, corner.second, exit.first, exit.second)
        }
        val tip = pts.last()
        lineTo(tip.first, tip.second)
        if (head) headToward(pts[pts.size - 2], tip)
    }

    private fun PathBuilder.headToward(from: Pt, tip: Pt) {
        val length = distance(from, tip)
        if (length < 0.01f) return
        val ux = (tip.first - from.first) / length
        val uy = (tip.second - from.second) / length
        val headLength = minOf(HUD_HEAD_LENGTH, length * 0.55f)
        for (sign in intArrayOf(-1, 1)) {
            val angle = sign * HUD_HEAD_SPREAD
            val cosA = cos(angle)
            val sinA = sin(angle)
            moveTo(tip.first, tip.second)
            lineTo(
                tip.first - headLength * (ux * cosA - uy * sinA),
                tip.second - headLength * (uy * cosA + ux * sinA),
            )
        }
    }
}

private fun distance(a: Pair<Float, Float>, b: Pair<Float, Float>): Float =
    hypot(a.first - b.first, a.second - b.second)

private fun toward(from: Pair<Float, Float>, to: Pair<Float, Float>, by: Float): Pair<Float, Float> {
    val length = distance(from, to)
    if (length < 0.001f) return from
    val ratio = by / length
    return (from.first + (to.first - from.first) * ratio) to (from.second + (to.second - from.second) * ratio)
}
