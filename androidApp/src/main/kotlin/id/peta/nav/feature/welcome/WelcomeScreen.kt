package id.peta.nav.feature.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaHudArrow
import id.peta.nav.core.ui.component.PetaSettingsRow
import id.peta.nav.core.ui.component.PetaWatchPreviewHero
import id.peta.nav.core.ui.component.WatchHudPreviewUi
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaHudTypography
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun WelcomeScreen(
    uiState: WelcomeUiState,
    onAction: (WelcomeUiAction) -> Unit,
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PetaDp.lg),
        ) {
            WelcomeBrandPill(label = t(LangKeys.APP_NAME))

            Row(
                horizontalArrangement = Arrangement.spacedBy(-PetaDp.xl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PetaWatchPreviewHero(preview = uiState.hero)
                SquircleWatchPreview(preview = uiState.hero)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
            ) {
                Text(
                    text = t(LangKeys.WELCOME_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = t(LangKeys.WELCOME_SUBTITLE),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }

            PetaButton(
                text = t(LangKeys.WELCOME_CTA_CONNECT),
                onClick = { onAction(WelcomeUiAction.ConnectWatch) },
            )

            PetaCard {
                PetaSettingsRow(
                    badgeColor = PetaColor.BadgeTeal,
                    icon = PetaIcons.Watch,
                    title = t(LangKeys.WELCOME_OPTIONS_BRAND_TITLE),
                    onClick = { onAction(WelcomeUiAction.PickOtherBrand) },
                )
                PetaSettingsRow(
                    badgeColor = PetaColor.BadgeAmber,
                    icon = PetaIcons.Bell,
                    title = t(LangKeys.WELCOME_OPTIONS_REPOSTER_TITLE),
                    subtitle = t(LangKeys.WELCOME_OPTIONS_REPOSTER_SUBTITLE),
                    onClick = { onAction(WelcomeUiAction.OpenReposter) },
                )
            }

            TextButton(onClick = { onAction(WelcomeUiAction.OpenDemo) }) {
                Text(
                    text = t(LangKeys.WELCOME_DEMO_CTA),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun WelcomeBrandPill(label: String) {
    Row(
        modifier = Modifier
            .clip(PetaShapes.pill)
            .background(PetaColor.Surface)
            .border(PetaDp.border, PetaColor.Border, PetaShapes.pill)
            .padding(horizontal = PetaDp.md, vertical = PetaDp.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PetaDp.xs),
    ) {
        Box(
            modifier = Modifier
                .size(PetaDp.xs)
                .clip(PetaShapes.pill)
                .background(PetaColor.Accent),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PetaColor.TextPrimary,
        )
    }
}

@Composable
private fun SquircleWatchPreview(preview: WatchHudPreviewUi) {
    Box(
        modifier = Modifier
            .size(PetaDp.watchHero)
            .clip(PetaShapes.cardLarge)
            .background(PetaColor.WatchScreen)
            .border(PetaDp.border, PetaColor.WatchBezel, PetaShapes.cardLarge),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(PetaDp.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
        ) {
            PetaHudArrow(
                maneuverCode = preview.maneuver,
                isAmbient = false,
                color = PetaColor.TextPrimary,
            )
            Text(text = preview.distanceText, style = PetaHudTypography.heroDistance, maxLines = 1)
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

@Preview(showBackground = true)
@Composable
private fun WelcomeScreenPreview() {
    PetaTheme {
        WelcomeScreen(
            uiState = WelcomeUiState.placeholder(),
            onAction = {},
        )
    }
}
