package id.peta.nav.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import id.peta.nav.core.ui.component.PetaBadgeIcon
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaToggleSwitch
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes

@Composable
internal fun HomeBellButton(
    pendingCount: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(PetaDp.touchMin)
            .clip(PetaShapes.pill)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(PetaDp.badge)
                    .clip(PetaShapes.pill)
                    .background(PetaColor.Surface)
                    .border(PetaDp.border, PetaColor.Border, PetaShapes.pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PetaIcons.Bell,
                    contentDescription = contentDescription,
                    tint = PetaColor.TextPrimary,
                    modifier = Modifier.size(PetaDp.icon),
                )
            }
            if (pendingCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(PetaDp.lg)
                        .clip(PetaShapes.pill)
                        .background(PetaColor.Accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = pendingCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = PetaColor.OnAccent,
                    )
                }
            }
        }
    }
}

@Composable
internal fun WatchStatusPill(
    label: String,
    status: String,
    version: String,
    isReady: Boolean,
) {
    Surface(
        shape = PetaShapes.pill,
        color = PetaColor.AccentOutlineSurface,
        border = BorderStroke(PetaDp.border, PetaColor.AccentBorder),
    ) {
        Row(
            modifier = Modifier.padding(end = PetaDp.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
        ) {
            PetaBadgeIcon(
                icon = PetaIcons.NavArrow,
                backgroundColor = PetaColor.AccentSoft,
                iconTint = PetaColor.Accent,
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = PetaColor.TextPrimary,
                )
                Text(
                    text = "$status · $version",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isReady) PetaColor.Accent else PetaColor.StatusWarn,
                )
            }
        }
    }
}

@Composable
internal fun AutoStartCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    PetaCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PetaColor.TextPrimary,
                )
                Icon(
                    imageVector = PetaIcons.Info,
                    contentDescription = null,
                    tint = PetaColor.Accent,
                    modifier = Modifier.size(PetaDp.lg),
                )
            }
            PetaToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
internal fun QuickStartCard(
    prompt: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    PetaCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(PetaShapes.chip)
                .background(PetaColor.TonalSurface)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(PetaDp.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
        ) {
            Icon(
                imageVector = PetaIcons.NavArrow,
                contentDescription = null,
                tint = PetaColor.Accent,
                modifier = Modifier.size(PetaDp.icon),
            )
            Text(
                text = prompt,
                style = MaterialTheme.typography.bodyMedium,
                color = PetaColor.TextPrimary,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
        ) {
            PetaBadgeIcon(
                icon = PetaIcons.ShieldCheck,
                backgroundColor = PetaColor.AccentSoft,
                iconTint = PetaColor.Accent,
            )
            Column(verticalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PetaColor.TextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = PetaColor.TextSecondary,
                )
            }
        }
    }
}

@Composable
internal fun HomeStatCard(
    icon: ImageVector,
    badgeColor: Color,
    label: String,
    value: String,
    valueColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PetaCard(
        modifier = modifier
            .clip(PetaShapes.card)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PetaBadgeIcon(icon = icon, backgroundColor = badgeColor)
            Icon(
                imageVector = PetaIcons.ChevronRight,
                contentDescription = null,
                tint = PetaColor.TextMuted,
                modifier = Modifier.size(PetaDp.icon),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextSecondary,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = valueColor,
            )
        }
    }
}

@Composable
internal fun MirroringCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    PetaCard(
        modifier = Modifier
            .clip(PetaShapes.card)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
        ) {
            PetaBadgeIcon(
                icon = PetaIcons.NavArrow,
                backgroundColor = PetaColor.AccentSoft,
                iconTint = PetaColor.Accent,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PetaColor.TextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = PetaColor.TextSecondary,
                )
            }
            Icon(
                imageVector = PetaIcons.ChevronRight,
                contentDescription = null,
                tint = PetaColor.TextMuted,
                modifier = Modifier.size(PetaDp.icon),
            )
        }
    }
}
