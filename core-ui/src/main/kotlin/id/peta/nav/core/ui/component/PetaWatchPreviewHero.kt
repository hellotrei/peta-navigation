package id.peta.nav.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaHudTypography
import id.peta.nav.shared.model.ManeuverCode

/** Display-only HUD data for the mobile watch preview (no navigation session). */
data class WatchHudPreviewUi(
    val maneuver: ManeuverCode,
    val distanceText: String,
    val streetName: String,
    val etaText: String,
)

private const val SCREEN_RATIO = 166f / 184f
private const val CROWN_LEFT_RATIO = 0.966f
private const val CROWN_TOP_RATIO = 0.337f
private const val CROWN_WIDTH_RATIO = 0.066f
private const val CROWN_HEIGHT_RATIO = 0.152f
private const val SIDE_BUTTON_WIDTH_RATIO = 0.044f
private const val SIDE_BUTTON_TOP_RATIO = 0.587f
private const val SIDE_BUTTON_HEIGHT_RATIO = 0.109f
private const val ROUTE_GLOW_ALPHA = 0.18f
private const val RIDER_HALO_ALPHA = 0.24f

/**
 * OLED watch bezel mockup rendered from [preview]: live turn arrow, distance,
 * street, ETA, route curve and an optional stop action on the screen.
 */
@Composable
fun PetaWatchPreviewHero(
    preview: WatchHudPreviewUi,
    modifier: Modifier = Modifier,
    onStopClick: (() -> Unit)? = null,
    stopContentDescription: String? = null,
) {
    Box(modifier = modifier.size(PetaDp.watchHero)) {
        WatchBezelCanvas(modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(PetaDp.watchHeroScreen)
                .clip(CircleShape),
        ) {
            WatchHudOverlay(
                preview = preview,
                onStopClick = onStopClick,
                stopContentDescription = stopContentDescription,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun WatchHudOverlay(
    preview: WatchHudPreviewUi,
    onStopClick: (() -> Unit)?,
    stopContentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        if (onStopClick != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = PetaDp.xs, end = PetaDp.sm)
                    .size(PetaDp.touchMin)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onStopClick),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(PetaDp.watchHeroStop)
                        .clip(CircleShape)
                        .background(PetaColor.StopSurface)
                        .border(PetaDp.border, PetaColor.StopBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = PetaIcons.Close,
                        contentDescription = stopContentDescription,
                        tint = PetaColor.TextPrimary,
                        modifier = Modifier.size(PetaDp.sm),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = PetaDp.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = PetaDp.sm),
            ) {
                PetaHudArrow(
                    maneuverCode = preview.maneuver,
                    isAmbient = false,
                    color = PetaColor.TextPrimary,
                )
                Text(
                    text = preview.distanceText,
                    style = PetaHudTypography.heroDistance,
                    maxLines = 1,
                    modifier = Modifier.padding(start = PetaDp.xs),
                )
            }
            Text(
                text = preview.streetName,
                style = PetaHudTypography.heroStreet,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = preview.etaText,
                style = PetaHudTypography.heroEta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WatchBezelCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val hero = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f
        val bezelRadius = hero / 2f
        val screenRadius = bezelRadius * SCREEN_RATIO
        val borderStroke = PetaDp.border.toPx()

        drawRoundRect(
            color = PetaColor.WatchCrown,
            topLeft = Offset(cx + hero * (CROWN_LEFT_RATIO - 0.5f), cy + hero * (CROWN_TOP_RATIO - 0.5f)),
            size = Size(hero * CROWN_WIDTH_RATIO, hero * CROWN_HEIGHT_RATIO),
            cornerRadius = CornerRadius(hero * 0.022f),
        )
        drawRoundRect(
            color = PetaColor.WatchCrownBorder,
            topLeft = Offset(cx + hero * (CROWN_LEFT_RATIO - 0.5f), cy + hero * (CROWN_TOP_RATIO - 0.5f)),
            size = Size(hero * CROWN_WIDTH_RATIO, hero * CROWN_HEIGHT_RATIO),
            cornerRadius = CornerRadius(hero * 0.022f),
            style = Stroke(width = borderStroke),
        )
        drawRoundRect(
            color = PetaColor.WatchSideButton,
            topLeft = Offset(cx + hero * (CROWN_LEFT_RATIO - 0.5f), cy + hero * (SIDE_BUTTON_TOP_RATIO - 0.5f)),
            size = Size(hero * SIDE_BUTTON_WIDTH_RATIO, hero * SIDE_BUTTON_HEIGHT_RATIO),
            cornerRadius = CornerRadius(hero * 0.016f),
        )
        drawCircle(
            color = PetaColor.WatchBezel,
            radius = bezelRadius - borderStroke,
            center = Offset(cx, cy),
            style = Stroke(width = borderStroke * 2f),
        )

        val screenBounds = Rect(
            center = Offset(cx, cy),
            radius = screenRadius,
        )
        val screenPath = Path().apply { addOval(screenBounds) }
        clipPath(screenPath) {
            drawRect(color = PetaColor.WatchScreen, topLeft = screenBounds.topLeft, size = screenBounds.size)
            drawRoads(cx, cy, screenRadius)
            drawRoute(cx, cy, screenRadius)
        }
        drawPath(
            path = screenPath,
            color = PetaColor.WatchScreenBorder,
            style = Stroke(width = borderStroke),
        )
    }
}

private fun DrawScope.drawRoads(
    cx: Float,
    cy: Float,
    screenRadius: Float,
) {
    val top = cy - screenRadius
    val bottom = cy + screenRadius
    val left = cx - screenRadius
    val right = cx + screenRadius
    drawLine(
        color = PetaColor.WatchRoad,
        start = Offset(cx - screenRadius * 0.49f, top),
        end = Offset(cx - screenRadius * 0.49f, bottom),
        strokeWidth = screenRadius * 0.14f,
    )
    drawLine(
        color = PetaColor.WatchRoadAlt,
        start = Offset(cx + screenRadius * 0.35f, top),
        end = Offset(cx + screenRadius * 0.35f, bottom),
        strokeWidth = screenRadius * 0.10f,
    )
    drawLine(
        color = PetaColor.WatchRoad,
        start = Offset(left, cy - screenRadius * 0.45f),
        end = Offset(right, cy - screenRadius * 0.45f),
        strokeWidth = screenRadius * 0.16f,
    )
    drawLine(
        color = PetaColor.WatchRoadAlt,
        start = Offset(left, cy + screenRadius * 0.18f),
        end = Offset(right, cy + screenRadius * 0.18f),
        strokeWidth = screenRadius * 0.10f,
    )
}

private fun DrawScope.drawRoute(
    cx: Float,
    cy: Float,
    screenRadius: Float,
) {
    val route = Path().apply {
        moveTo(cx - screenRadius * 0.05f, cy + screenRadius * 0.70f)
        cubicTo(
            cx - screenRadius * 0.05f,
            cy + screenRadius * 0.20f,
            cx + screenRadius * 0.20f,
            cy + screenRadius * 0.05f,
            cx + screenRadius * 0.05f,
            cy - screenRadius * 0.40f,
        )
    }
    val routeStroke = screenRadius * 0.13f
    drawPath(
        path = route,
        color = PetaColor.Accent.copy(alpha = ROUTE_GLOW_ALPHA),
        style = Stroke(width = routeStroke * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = route,
        color = PetaColor.Accent,
        style = Stroke(width = routeStroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    val rider = Offset(cx + screenRadius * 0.08f, cy - screenRadius * 0.06f)
    drawCircle(
        color = PetaColor.Accent.copy(alpha = RIDER_HALO_ALPHA),
        radius = screenRadius * 0.145f,
        center = rider,
    )
    drawCircle(color = PetaColor.WatchScreen, radius = screenRadius * 0.085f, center = rider)
    drawCircle(color = PetaColor.Accent, radius = screenRadius * 0.072f, center = rider)
}
