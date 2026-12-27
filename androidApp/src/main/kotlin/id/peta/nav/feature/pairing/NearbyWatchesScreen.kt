package id.peta.nav.feature.pairing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaBadgeIcon
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaTonalButton
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun NearbyWatchesScreen(
    uiState: NearbyWatchesUiState,
    onAction: (NearbyWatchesUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PetaColor.Background)
            .padding(PetaDp.lg),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = PetaShapes.sheet,
            color = PetaColor.ModalSurface,
            border = BorderStroke(PetaDp.border, PetaColor.SheetBorder),
        ) {
            Column(
                modifier = Modifier.padding(PetaDp.xl),
                verticalArrangement = Arrangement.spacedBy(PetaDp.lg),
            ) {
                NearbyWatchesHeader(
                    title = t(LangKeys.PAIRING_TITLE),
                    subtitle = t(LangKeys.PAIRING_SUBTITLE),
                    closeContentDescription = t(LangKeys.COMMON_CLOSE),
                    onClose = { onAction(NearbyWatchesUiAction.Close) },
                )

                Column(verticalArrangement = Arrangement.spacedBy(PetaDp.sm)) {
                    uiState.watches.forEach { watch ->
                        NearbyWatchRow(
                            watch = watch,
                            selected = watch.id == uiState.selectedId,
                            title = t(watch.nameKey),
                            subtitle = watchSubtitle(watch, t),
                            onSelect = { onAction(NearbyWatchesUiAction.SelectWatch(watch.id)) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                ) {
                    PetaTonalButton(
                        text = t(LangKeys.COMMON_SKIP),
                        onClick = { onAction(NearbyWatchesUiAction.Skip) },
                        modifier = Modifier.weight(1f),
                    )
                    if (uiState.bluetoothPermissionRequired) {
                        PetaButton(
                            text = t(LangKeys.PAIRING_BT_PERM_CTA),
                            onClick = { onAction(NearbyWatchesUiAction.Rescan) },
                            modifier = Modifier.weight(1f),
                        )
                    } else if (uiState.scanning) {
                        ScanningPill(
                            text = t(LangKeys.PAIRING_SCANNING),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private fun watchSubtitle(watch: NearbyWatchUi, t: (LangKeys) -> String): String =
    if (watch.companionSupported) {
        "${t(LangKeys.PAIRING_ROW_LINKED)} · ${t(watch.platformKey)} · ${watch.maskedAddress}"
    } else {
        "${t(LangKeys.PAIRING_ROW_REPOSTER)} · ${watch.maskedAddress}"
    }

@Composable
private fun NearbyWatchesHeader(
    title: String,
    subtitle: String,
    closeContentDescription: String,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(PetaDp.touchMin)
                .clip(PetaShapes.pill)
                .clickable(role = Role.Button, onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(PetaDp.badge)
                    .clip(PetaShapes.pill)
                    .background(PetaColor.TonalSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PetaIcons.Close,
                    contentDescription = closeContentDescription,
                    tint = PetaColor.TextPrimary,
                    modifier = Modifier.size(PetaDp.icon),
                )
            }
        }
    }
}

@Composable
private fun NearbyWatchRow(
    watch: NearbyWatchUi,
    selected: Boolean,
    title: String,
    subtitle: String,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PetaShapes.card)
            .background(PetaColor.SurfaceElevated)
            .border(
                PetaDp.border,
                if (selected) PetaColor.AccentBorder else PetaColor.Border,
                PetaShapes.card,
            )
            .clickable(role = Role.Button, onClick = onSelect)
            .padding(PetaDp.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
    ) {
        PetaBadgeIcon(
            icon = PetaIcons.Watch,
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(PetaDp.sm)
                .clip(PetaShapes.pill)
                .background(if (watch.companionSupported) PetaColor.StatusOk else PetaColor.TextMuted),
        )
    }
}

@Composable
private fun ScanningPill(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(PetaShapes.pill)
            .background(PetaColor.AccentSoft)
            .border(PetaDp.border, PetaColor.AccentBorder, PetaShapes.pill)
            .padding(horizontal = PetaDp.md, vertical = PetaDp.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(PetaDp.sm)
                .clip(PetaShapes.pill)
                .background(PetaColor.Accent),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = PetaColor.Accent,
            modifier = Modifier.padding(start = PetaDp.sm),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun NearbyWatchesScreenPreview() {
    PetaTheme {
        NearbyWatchesScreen(
            uiState = NearbyWatchesUiState.placeholder(),
            onAction = {},
        )
    }
}
