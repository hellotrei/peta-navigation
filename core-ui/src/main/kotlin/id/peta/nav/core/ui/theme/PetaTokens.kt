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
    val Border = Color(0xFF2B323D)
    val Accent = Color(0xFF00E676)
    val OnAccent = Color(0xFF00210E)
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xFFA0AAB8)
    val StatusOk = Color(0xFF00E676)
    val StatusWarn = Color(0xFFFFC400)
    val StatusError = Color(0xFFFF5252)
}

object PetaDp {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val border = 1.dp
}

object PetaShapes {
    val card = RoundedCornerShape(PetaDp.lg)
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
