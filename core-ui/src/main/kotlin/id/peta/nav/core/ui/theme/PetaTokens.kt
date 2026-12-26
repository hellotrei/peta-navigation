package id.peta.nav.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object PetaColor {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF111418)
    val SurfaceElevated = Color(0xFF1A1F26)
    val ModalSurface = Color(0xFF181D24)
    val TonalSurface = Color(0xFF232B36)
    val Border = Color(0xFF2B323D)
    val BorderSoft = Color(0xFF202731)
    val Accent = Color(0xFF00E676)
    val OnAccent = Color(0xFF00210E)
    val AccentSoft = Color(0xFF112B20)
    val AccentMid = Color(0xFF173A2B)
    val AccentBorder = Color(0xFF1F5038)
    val WarnSoft = Color(0xFF2B2410)
    val WarnBorder = Color(0xFF383016)
    val ErrorSoft = Color(0xFF2E1518)
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xFFA0AAB8)
    val TextMuted = Color(0xFF6E7A8A)
    val StatusOk = Color(0xFF00E676)
    val StatusWarn = Color(0xFFFFC400)
    val StatusError = Color(0xFFFF5252)
    val BadgeBlue = Color(0xFF5B9CFF)
    val BadgeIndigo = Color(0xFF8B8CFF)
    val BadgeGreen = Color(0xFF00E676)
    val BadgeTeal = Color(0xFF2DD4BF)
    val BadgeAmber = Color(0xFFFFC400)
    val BadgeRose = Color(0xFFFF6B8A)
    val BadgePurple = Color(0xFFC084FC)
    val BadgeCyan = Color(0xFF38D9E8)
    val BadgeSlate = Color(0xFFA0AAB8)
    val TrackOff = Color(0xFF3A424D)
}

object PetaDp {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val border = 1.dp
    val icon = 24.dp
    val iconStroke = 2.dp
    val badge = 34.dp
    val touchMin = 48.dp
    val bottomNavHeight = 66.dp
    val switchTrackWidth = 44.dp
    val switchTrackHeight = 26.dp
    val switchThumb = 20.dp
    val switchThumbInset = 3.dp
    val switchThumbTravel = switchTrackWidth - switchThumb - switchThumbInset * 2
}

object PetaShapes {
    val card = RoundedCornerShape(PetaDp.lg)
    val cardLarge = RoundedCornerShape(20.dp)
    val sheet = RoundedCornerShape(28.dp)
    val chip = RoundedCornerShape(13.dp)
    val button = RoundedCornerShape(PetaDp.md)
    val pill = RoundedCornerShape(percent = 50)
}

val PetaTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        color = PetaColor.TextPrimary,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = PetaColor.TextPrimary,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        color = PetaColor.TextSecondary,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelSmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
)

/** HUD-only styles: wear App cannot use the mobile `PetaTypography` scale. */
object PetaHudTypography {
    val hudDistance = TextStyle(
        fontSize = 48.sp,
        lineHeight = 52.sp,
        fontWeight = FontWeight.Bold,
        color = PetaColor.Accent,
    )
}

private val PetaDarkColorScheme = darkColorScheme(
    primary = PetaColor.Accent,
    onPrimary = PetaColor.OnAccent,
    background = PetaColor.Background,
    onBackground = PetaColor.TextPrimary,
    surface = PetaColor.Surface,
    onSurface = PetaColor.TextPrimary,
    surfaceVariant = PetaColor.SurfaceElevated,
    onSurfaceVariant = PetaColor.TextSecondary,
    outline = PetaColor.Border,
    error = PetaColor.StatusError,
)

@Composable
fun PetaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PetaDarkColorScheme,
        typography = PetaTypography,
        shapes = Shapes(
            small = PetaShapes.button,
            medium = PetaShapes.card,
            large = PetaShapes.card,
        ),
        content = content,
    )
}
