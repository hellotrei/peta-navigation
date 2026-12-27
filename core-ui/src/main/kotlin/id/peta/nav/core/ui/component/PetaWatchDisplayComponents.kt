package id.peta.nav.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes

/**
 * Reusable 2- or 3-segment pill selector mirroring the locked Page 4 design kit.
 * Set [accentActive] for the top dual-mode switcher (`Mirroring Maps | Rute Peta`).
 */
@Composable
fun PetaSegmentedPill(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = PetaDp.segmentHeight,
    accentActive: Boolean = false,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = PetaShapes.pill,
        color = PetaColor.SegmentSurface,
        border = BorderStroke(PetaDp.hairline, PetaColor.BorderSoft),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(PetaDp.xs)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val bg = when {
                    !selected -> Color.Transparent
                    accentActive -> PetaColor.AccentSoft
                    else -> PetaColor.SegmentActive
                }
                val border = when {
                    !selected -> null
                    accentActive -> PetaColor.AccentBorder
                    else -> PetaColor.SegmentActiveBorder
                }
                val textColor = when {
                    !selected -> PetaColor.TextSecondary
                    accentActive -> PetaColor.Accent
                    else -> PetaColor.TextPrimary
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(PetaShapes.pill)
                        .background(bg)
                        .then(
                            if (border != null) {
                                Modifier.border(PetaDp.hairline, border, PetaShapes.pill)
                            } else {
                                Modifier
                            },
                        )
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Centered watch selector pill showing bezel shape glyph, model name, and dropdown chevron. */
@Composable
fun PetaWatchModelPill(
    label: String,
    isSquare: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(PetaDp.watchPillHeight)
            .clip(PetaShapes.pill)
            .clickable(role = Role.Button, onClick = onClick),
        shape = PetaShapes.pill,
        color = PetaColor.WatchSelectorSurface,
        border = BorderStroke(PetaDp.hairline, PetaColor.WatchSelectorBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = PetaDp.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(PetaDp.watchShapeDot)
                    .border(
                        width = PetaDp.iconStroke,
                        color = PetaColor.Accent,
                        shape = if (isSquare) PetaShapes.chip else CircleShape,
                    ),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = PetaIcons.ChevronDown,
                contentDescription = null,
                tint = PetaColor.TextSecondary,
                modifier = Modifier.size(PetaDp.lg),
            )
        }
    }
}

/** Compact 2-column customization card with centered circular icon badge and chevron. */
@Composable
fun PetaCustomiseTile(
    badgeColor: Color,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = PetaColor.TextPrimary,
) {
    Surface(
        modifier = modifier
            .height(PetaDp.tileHeight)
            .clip(PetaShapes.tile)
            .clickable(role = Role.Button, onClick = onClick),
        shape = PetaShapes.tile,
        color = PetaColor.Surface,
        border = BorderStroke(PetaDp.hairline, PetaColor.BorderSoft),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(PetaDp.md),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                PetaBadgeIcon(
                    icon = icon,
                    backgroundColor = badgeColor,
                    size = PetaDp.tileBadge,
                    iconTint = iconTint,
                )
                Icon(
                    imageVector = PetaIcons.ChevronRight,
                    contentDescription = null,
                    tint = PetaColor.TextMuted,
                    modifier = Modifier.size(PetaDp.lg),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = PetaColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Round or squircle OLED bezel wrapper shared across Watch Display preview modes. */
@Composable
fun PetaWatchBezel(
    isSquare: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val bezelShape = if (isSquare) PetaShapes.watchSquare else CircleShape
    val screenShape = if (isSquare) PetaShapes.watchSquareInner else CircleShape
    val bezelBrush = Brush.verticalGradient(listOf(PetaColor.BezelTop, PetaColor.BezelBottom))
    Box(
        modifier = modifier
            .then(
                if (isSquare) {
                    Modifier
                        .width(PetaDp.watchPreviewSquareW)
                        .height(PetaDp.watchPreviewSquareH)
                } else {
                    Modifier.size(PetaDp.watchPreviewRound)
                },
            )
            .clip(bezelShape)
            .background(bezelBrush)
            .border(PetaDp.hairline, PetaColor.BezelStroke, bezelShape)
            .padding(PetaDp.watchPreviewInset),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(screenShape)
                .background(PetaColor.Background)
                .border(PetaDp.hairline, PetaColor.WatchScreenBorder, screenShape),
            content = content,
        )
    }
}

/** Circular 40dp icon action button used by Watch Display top bar and modal close. */
@Composable
fun PetaCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = PetaColor.SurfaceElevated,
    borderColor: Color = PetaColor.Border,
) {
    Box(
        modifier = modifier
            .size(PetaDp.watchCloseBtn)
            .clip(CircleShape)
            .background(containerColor)
            .border(PetaDp.hairline, borderColor, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = PetaColor.TextPrimary,
            modifier = Modifier.size(PetaDp.icon),
        )
    }
}
