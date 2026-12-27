package id.peta.nav.core.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import id.peta.nav.core.ui.theme.PetaDp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hand-authored 24x24 vector glyphs. Every glyph is centered on (12, 12) per
 * docs/ARCHITECTURE.md §7.4 and carries no color of its own (tinted at call site),
 * so `:core-ui` stays free of any icon-pack dependency.
 */
object PetaIcons {
    val Watch = icon("PetaWatch") {
        ring(12f, 12f, 5.4f)
        moveTo(9.3f, 4.4f); lineTo(14.7f, 4.4f)
        moveTo(9.3f, 19.6f); lineTo(14.7f, 19.6f)
    }

    val Bell = icon("PetaBell") {
        moveTo(6.4f, 16.0f); lineTo(17.6f, 16.0f)
        moveTo(8.3f, 16.0f)
        lineTo(8.3f, 10.4f)
        curveTo(8.3f, 7.2f, 9.8f, 4.4f, 12f, 4.4f)
        curveTo(14.2f, 4.4f, 15.7f, 7.2f, 15.7f, 10.4f)
        lineTo(15.7f, 16.0f)
        moveTo(10.3f, 18.9f); quadTo(12f, 20.2f, 13.7f, 18.9f)
    }

    val Home = icon("PetaHome") {
        moveTo(4.4f, 11.0f); lineTo(12f, 4.0f); lineTo(19.6f, 11.0f)
        moveTo(6.4f, 9.6f); lineTo(6.4f, 20.0f); lineTo(17.6f, 20.0f); lineTo(17.6f, 9.6f)
    }

    val Signal = icon("PetaSignal") {
        moveTo(4.8f, 7.6f); lineTo(10.8f, 7.6f); lineTo(10.8f, 16.4f); lineTo(4.8f, 16.4f); close()
        moveTo(6.2f, 5.2f); lineTo(9.4f, 5.2f)
        moveTo(6.2f, 18.8f); lineTo(9.4f, 18.8f)
        moveTo(13.8f, 9.2f); quadTo(16.4f, 12f, 13.8f, 14.8f)
        moveTo(16.8f, 6.8f); quadTo(21.2f, 12f, 16.8f, 17.2f)
    }

    val Gear = icon("PetaGear") {
        ring(12f, 12f, 3.4f)
        for (degree in 0 until 360 step 45) {
            val angle = degree * DEG_TO_RAD
            moveTo(12f + 5.0f * cos(angle), 12f + 5.0f * sin(angle))
            lineTo(12f + 7.4f * cos(angle), 12f + 7.4f * sin(angle))
        }
    }

    val ChevronRight = icon("PetaChevronRight") {
        moveTo(9.0f, 5.4f); lineTo(15.0f, 12f); lineTo(9.0f, 18.6f)
    }

    val Close = icon("PetaClose") {
        moveTo(5.8f, 5.8f); lineTo(18.2f, 18.2f)
        moveTo(18.2f, 5.8f); lineTo(5.8f, 18.2f)
    }

    val NavArrow = icon("PetaNavArrow", filled = true) {
        moveTo(12f, 3.4f)
        lineTo(19.2f, 20.6f)
        lineTo(12f, 16.4f)
        lineTo(4.8f, 20.6f)
        close()
    }

    val RouteSign = icon("PetaRouteSign") {
        moveTo(12f, 3.6f); lineTo(20.4f, 12f); lineTo(12f, 20.4f); lineTo(3.6f, 12f); close()
        moveTo(10.2f, 15.2f); lineTo(10.2f, 10.6f); lineTo(14.6f, 10.6f)
        moveTo(12.8f, 8.8f); lineTo(14.6f, 10.6f); lineTo(12.8f, 12.4f)
    }

    val ShieldCheck = icon("PetaShieldCheck") {
        moveTo(12f, 3.4f)
        lineTo(19.2f, 5.9f)
        lineTo(19.2f, 11.4f)
        curveTo(19.2f, 15.6f, 16.2f, 19.2f, 12f, 20.6f)
        curveTo(7.8f, 19.2f, 4.8f, 15.6f, 4.8f, 11.4f)
        lineTo(4.8f, 5.9f)
        close()
        moveTo(8.9f, 12.1f); lineTo(11.2f, 14.4f); lineTo(15.3f, 10.1f)
    }

    val Lock = icon("PetaLock") {
        moveTo(5.6f, 10.6f); lineTo(18.4f, 10.6f); lineTo(18.4f, 20.4f); lineTo(5.6f, 20.4f); close()
        moveTo(8.6f, 10.6f); lineTo(8.6f, 7.6f)
        curveTo(8.6f, 5.5f, 10.1f, 3.8f, 12f, 3.8f)
        curveTo(13.9f, 3.8f, 15.4f, 5.5f, 15.4f, 7.6f)
        lineTo(15.4f, 10.6f)
        ring(12f, 15.3f, 1.3f)
    }

    val Star = icon("PetaStar") {
        for (index in 0 until 10) {
            val radius = if (index % 2 == 0) 8.2f else 3.8f
            val angle = (-90f + index * 36f) * DEG_TO_RAD
            val x = 12f + radius * cos(angle)
            val y = 12f + radius * sin(angle)
            if (index == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    val Globe = icon("PetaGlobe") {
        ring(12f, 12f, 8.2f)
        moveTo(12f, 3.8f); arcTo(3.6f, 8.2f, 0f, false, true, 12f, 20.2f)
        arcTo(3.6f, 8.2f, 0f, false, true, 12f, 3.8f)
        moveTo(3.8f, 12f); lineTo(20.2f, 12f)
    }

    val Refresh = icon("PetaRefresh") {
        moveTo(19.4f, 12f)
        curveTo(19.4f, 16.09f, 16.09f, 19.4f, 12f, 19.4f)
        curveTo(7.91f, 19.4f, 4.6f, 16.09f, 4.6f, 12f)
        curveTo(4.6f, 7.91f, 7.91f, 4.6f, 12f, 4.6f)
        moveTo(9.2f, 2.0f); lineTo(12f, 4.6f); lineTo(9.2f, 7.2f)
    }

    val Info = icon("PetaInfo") {
        ring(12f, 12f, 8.2f)
        moveTo(12f, 10.6f); lineTo(12f, 16.4f)
        moveTo(12f, 7.5f); lineTo(12f, 7.7f)
    }

    val Search = icon("PetaSearch") {
        ring(10.6f, 10.6f, 6.2f)
        moveTo(15.0f, 15.0f); lineTo(19.4f, 19.4f)
    }

    /** Canonical 16-glyph roster, used by galleries and guard tests. */
    val all: List<ImageVector>
        get() = listOf(
            Watch, Bell, Home, Signal, Gear, ChevronRight, Close, NavArrow,
            RouteSign, ShieldCheck, Lock, Star, Globe, Refresh, Info, Search,
        )
}

internal const val ICON_VIEWPORT = 24f
internal const val ICON_CENTER = 12f
private const val ICON_STROKE = 2f
internal const val DEG_TO_RAD = (PI / 180.0).toFloat()

private fun icon(name: String, filled: Boolean = false, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = PetaDp.icon,
        defaultHeight = PetaDp.icon,
        viewportWidth = ICON_VIEWPORT,
        viewportHeight = ICON_VIEWPORT,
    ).addPath(
        pathData = PathBuilder().apply(block).nodes,
        fill = if (filled) SolidColor(Color.Black) else null,
        stroke = if (filled) null else SolidColor(Color.Black),
        strokeLineWidth = ICON_STROKE,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()

/** Two 180-degree arcs; sweep direction does not matter for a closed ring. */
internal fun PathBuilder.ring(cx: Float, cy: Float, radius: Float) {
    moveTo(cx, cy - radius)
    arcToRelative(radius, radius, 0f, true, true, 0f, radius * 2f)
    arcToRelative(radius, radius, 0f, true, true, 0f, -radius * 2f)
}
