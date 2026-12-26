package id.peta.nav.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaBadgeIcon
import id.peta.nav.core.ui.component.PetaStatusBadge
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.WatchBrand

@Composable
fun WatchBrandScreen(
    uiState: WatchBrandUiState,
    onAction: (WatchBrandUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PetaColor.Background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(PetaDp.lg),
            verticalArrangement = Arrangement.spacedBy(PetaDp.lg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
                Text(text = t(LangKeys.BRAND_TITLE), style = MaterialTheme.typography.headlineSmall)
                Text(text = t(LangKeys.BRAND_SUBTITLE), style = MaterialTheme.typography.bodyMedium)
            }

            Column(verticalArrangement = Arrangement.spacedBy(PetaDp.sm)) {
                uiState.brands.forEach { row ->
                    WatchBrandRow(
                        row = row,
                        selected = row.brand == uiState.selectedBrand,
                        name = t(row.nameKey),
                        description = t(row.descriptionKey),
                        modeLabel = t(row.mode.labelKey()),
                        recommendedLabel = t(LangKeys.BRAND_RECOMMENDED),
                        onSelect = { onAction(WatchBrandUiAction.SelectBrand(row.brand)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchBrandRow(
    row: WatchBrandUi,
    selected: Boolean,
    name: String,
    description: String,
    modeLabel: String,
    recommendedLabel: String,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PetaShapes.card)
            .background(PetaColor.Surface)
            .border(
                PetaDp.border,
                if (selected) PetaColor.AccentBorder else PetaColor.Border,
                PetaShapes.card,
            )
            .clickable(role = Role.Button, onClick = onSelect)
            .padding(PetaDp.lg),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
    ) {
        PetaBadgeIcon(
            icon = row.brand.badgeGlyph(),
            backgroundColor = row.brand.badgeBg(),
            iconTint = row.brand.badgeTint(),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
        ) {
            Text(text = name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
                PetaStatusBadge(text = modeLabel, color = row.mode.chipColor())
                if (row.recommended) {
                    PetaStatusBadge(text = recommendedLabel, color = PetaColor.Accent)
                }
            }
        }
    }
}

private fun BrandConnectionMode.labelKey(): LangKeys = when (this) {
    BrandConnectionMode.DIRECT_SDK -> LangKeys.BRAND_CHIP_DIRECT
    BrandConnectionMode.RE_POSTER -> LangKeys.BRAND_CHIP_REPOSTER
}

private fun BrandConnectionMode.chipColor(): Color = when (this) {
    BrandConnectionMode.DIRECT_SDK -> PetaColor.Accent
    BrandConnectionMode.RE_POSTER -> PetaColor.BadgeAmber
}

private fun WatchBrand.badgeGlyph(): ImageVector = when (this) {
    WatchBrand.WEAR_OS -> PetaIcons.Watch
    WatchBrand.GARMIN -> PetaIcons.Signal
    WatchBrand.HUAWEI -> PetaIcons.Gear
    WatchBrand.AMAZFIT -> PetaIcons.Globe
    else -> PetaIcons.Bell
}

private fun WatchBrand.badgeBg(): Color = when (this) {
    WatchBrand.WEAR_OS -> PetaColor.AccentSoft
    WatchBrand.GARMIN -> PetaColor.TonalSurface
    WatchBrand.HUAWEI -> PetaColor.TonalSurface
    WatchBrand.AMAZFIT -> PetaColor.TonalSurface
    else -> PetaColor.WarnSoft
}

private fun WatchBrand.badgeTint(): Color = when (this) {
    WatchBrand.WEAR_OS -> PetaColor.Accent
    WatchBrand.GARMIN -> PetaColor.BadgeBlue
    WatchBrand.HUAWEI -> PetaColor.BadgeRose
    WatchBrand.AMAZFIT -> PetaColor.BadgePurple
    else -> PetaColor.BadgeAmber
}

@Preview(showBackground = true)
@Composable
private fun WatchBrandScreenPreview() {
    PetaTheme {
        WatchBrandScreen(
            uiState = WatchBrandUiState.placeholder(),
            onAction = {},
        )
    }
}
