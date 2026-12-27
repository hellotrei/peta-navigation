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
    val Divider = Color(0xFF1E2530)
    val AccentOutlineSurface = Color(0xFF0D1914)
    val NavBarSurface = Color(0xFF13181F)
    val NavBarBorder = Color(0xFF2B3442)
    val SheetBorder = Color(0xFF2E3847)
    val SheetGrabber = Color(0xFF3D4859)
    val WatchBezel = Color(0xFF627082)
    val WatchScreen = Color(0xFF05080B)
    val WatchScreenBorder = Color(0xFF1B232D)
    val WatchCrown = Color(0xFF333D4A)
    val WatchCrownBorder = Color(0xFF4A5666)
    val WatchSideButton = Color(0xFF262F3A)
    val WatchRoad = Color(0xFF151D27)
    val WatchRoadAlt = Color(0xFF19222E)
    val StopSurface = Color(0xFF1D242E)
    val StopBorder = Color(0xFF384352)
    val HudCyanLight = Color(0xFF7DD3FC)
    val HudLaneSurface = Color(0xFF0B1F16)
    val HudDialTrack = Color(0xFF1A242F)
    val HudProgressTrack = Color(0xFF1B2823)
    val HudBadgeCyanSurface = Color(0xFF11222A)
    val HudBadgeWarnSurface = Color(0xFF261F10)
    val HudHapticSurface = Color(0xFF172420)
    val SegmentSurface = Color(0xFF141920)
    val SegmentActive = Color(0xFF26303D)
    val SegmentActiveBorder = Color(0xFF364457)
    val WatchSelectorSurface = Color(0xFF181F28)
    val WatchSelectorBorder = Color(0xFF2C3644)
    val CapsuleSurface = Color(0xFF12171E)
    val CapsuleBorder = Color(0xFF25303C)
    val CapsuleHeroSurface = Color(0xFF0B1813)
    val CapsuleHeroBorder = Color(0xFF1F5C3F)
    val BezelTop = Color(0xFF384352)
    val BezelBottom = Color(0xFF0A0E13)
    val BezelStroke = Color(0xFF4B5869)
    val ModalActionSurface = Color(0xFF252E3A)
    val ModalActionBorder = Color(0xFF334052)
    val InfoCardBg = Color(0xFF0F181D)
    val InfoCardBorder = Color(0xFF1F3E4A)
    val InfoBadgeBg = Color(0xFF122B35)
    val WarnCardBg = Color(0xFF161611)
    val WarnCardBorder = Color(0xFF3D3418)
    val ErrorCardBg = Color(0xFF1B1214)
    val ErrorCardBorder = Color(0xFF4A2126)
    val ErrorButtonBg = Color(0xFF3B1A1F)
    val StageBg = Color(0xFF080B0F)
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
    val bottomNavInset = 6.dp
    val bottomNavMargin = 20.dp
    val sheetGrabberWidth = 40.dp
    val sheetGrabberHeight = 4.dp
    val watchHero = 184.dp
    val watchHeroScreen = 166.dp
    val watchHeroStop = 20.dp
    val ring = 96.dp
    val ringStroke = 6.dp
    val switchTrackWidth = 44.dp
    val switchTrackHeight = 26.dp
    val switchThumb = 20.dp
    val switchThumbInset = 3.dp
    val switchThumbTravel = switchTrackWidth - switchThumb - switchThumbInset * 2
    val hudArrow = 160.dp
    val hudArrowAmbient = 128.dp
    val hudMargin = 22.dp
    val watchPreviewRound = 204.dp
    val watchPreviewSquareW = 176.dp
    val watchPreviewSquareH = 200.dp
    val watchPreviewInset = 8.dp
    val watchCloseBtn = 40.dp
    val segmentTopHeight = 46.dp
    val segmentHeight = 38.dp
    val segmentSubHeight = 36.dp
    val watchPillHeight = 36.dp
    val watchShapeDot = 13.dp
    val tileBadge = 38.dp
    val tileHeight = 98.dp
    val hapticBadge = 36.dp
    val hudCapsuleW = 44.dp
    val hudCapsuleH = 78.dp
    val hudCapsuleHeroW = 64.dp
    val hudCapsuleHeroH = 104.dp
    val dialBadgeW = 34.dp
    val dialBadgeH = 32.dp
    val modalRowHeight = 46.dp
    val modalScrollHint = 30.dp
    val modalBackdropAlpha = 0.6f
    val smallArrow = 30.dp
    val heroArrow = 42.dp
    val microClose = 18.dp
    val microCloseIcon = 8.dp
    val progressBarW = 24.dp
    val progressBarH = 5.dp
    val dialOuterStroke = 3.dp
    val dialProgressStroke = 6.dp
    val hairline = 1.dp
    val swatchOuter = 52.dp
    val swatchInner = 42.dp
    val miniWatch = 164.dp
    val fullWatch = 244.dp
    val guidePhoneW = 166.dp
    val guidePhoneH = 228.dp
    val guideDotActiveW = 22.dp
    val guideDotSize = 6.dp
    val thumbCardH = 72.dp
    val emptyBadge = 54.dp
    val radioDot = 16.dp
    val radioInner = 8.dp
    val tapRing = 22.dp
    val tapDot = 10.dp
    val miniSquareW = 30.dp
    val miniSquareH = 36.dp
}

object PetaShapes {
    val card = RoundedCornerShape(PetaDp.lg)
    val cardLarge = RoundedCornerShape(20.dp)
    val cardPreview = RoundedCornerShape(26.dp)
    val sheet = RoundedCornerShape(28.dp)
    val chip = RoundedCornerShape(13.dp)
    val button = RoundedCornerShape(PetaDp.md)
    val tile = RoundedCornerShape(20.dp)
    val watchSquare = RoundedCornerShape(42.dp)
    val watchSquareInner = RoundedCornerShape(35.dp)
    val capsule = RoundedCornerShape(22.dp)
    val capsuleHero = RoundedCornerShape(28.dp)
    val dialBadge = RoundedCornerShape(12.dp)
    val pill = RoundedCornerShape(percent = 50)
}

val PetaTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        color = PetaColor.TextPrimary,
    ),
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
    val hudStreet = TextStyle(
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = PetaColor.TextPrimary,
    )
    val hudEta = TextStyle(
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        color = PetaColor.TextSecondary,
    )
    val hudStatus = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = PetaColor.TextSecondary,
    )

    /** Mobile preview hero styles, scaled down from the 384px watch HUD. */
    val heroDistance = TextStyle(
        fontSize = 18.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold,
        color = PetaColor.Accent,
    )
    val heroStreet = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = PetaColor.TextPrimary,
    )
    val heroEta = TextStyle(
        fontSize = 10.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.Normal,
        color = PetaColor.TextSecondary,
    )
    val watchBadgeValue = TextStyle(
        fontSize = 10.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Bold,
        color = PetaColor.TextPrimary,
    )
    val watchBadgeLabel = TextStyle(
        fontSize = 8.sp,
        lineHeight = 10.sp,
        fontWeight = FontWeight.Medium,
        color = PetaColor.TextSecondary,
    )
    val watchMeta = TextStyle(
        fontSize = 9.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = PetaColor.HudCyanLight,
    )
    val watchCompactDistance = TextStyle(
        fontSize = 20.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold,
        color = PetaColor.Accent,
    )
    val wearCapsuleDistance = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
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
