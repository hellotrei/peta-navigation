package id.peta.nav.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes

private const val BADGE_SOFT_ALPHA = 0.16f

/** Secondary filled action: tonal surface, no accent fill. */
@Composable
fun PetaTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = PetaShapes.button,
        colors = ButtonDefaults.buttonColors(
            containerColor = PetaColor.TonalSurface,
            contentColor = PetaColor.TextPrimary,
        ),
        contentPadding = PaddingValues(vertical = PetaDp.md, horizontal = PetaDp.lg),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Accent-tinted outline action used for the low-emphasis third slot. */
@Composable
fun PetaAccentOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = PetaShapes.button,
        border = BorderStroke(PetaDp.border, PetaColor.AccentBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = PetaColor.AccentOutlineSurface,
            contentColor = PetaColor.Accent,
        ),
        contentPadding = PaddingValues(vertical = PetaDp.md, horizontal = PetaDp.lg),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Compact pill badge; [color] carries the status hue. */
@Composable
fun PetaStatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = modifier
            .clip(PetaShapes.pill)
            .background(color.copy(alpha = BADGE_SOFT_ALPHA))
            .padding(horizontal = PetaDp.sm, vertical = PetaDp.xs),
    )
}

/** Settings list row: colored icon badge, title, optional subtitle, chevron. */
@Composable
fun PetaSettingsRow(
    badgeColor: Color,
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = PetaDp.touchMin)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = PetaDp.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
    ) {
        PetaBadgeIcon(icon = icon, backgroundColor = badgeColor)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PetaColor.TextPrimary,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PetaColor.TextSecondary,
                )
            }
        }
        Icon(
            imageVector = PetaIcons.ChevronRight,
            contentDescription = null,
            tint = PetaColor.TextMuted,
            modifier = Modifier.size(PetaDp.icon),
        )
    }
}
