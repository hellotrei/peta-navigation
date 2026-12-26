package id.peta.nav.wear

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

/**
 * Starter Wear OS HUD (<= 4 elements, pure #000000 OLED background, zero marquee).
 * Replace placeholder status with Live NavLink v1.1 + OngoingActivity in Phase 1A.
 */
@Composable
fun WearHudScreen(
    locale: AppLocale,
    isConnected: Boolean,
    isAmbient: Boolean,
    modifier: Modifier = Modifier,
) {
    val statusKey = if (isConnected) LangKeys.WEAR_HUD_READY else LangKeys.WEAR_HUD_WAITING
    val accent = if (isAmbient) PetaColor.TextSecondary else PetaColor.Accent

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PetaColor.Background)
            .padding(PetaDp.xl),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PetaDp.sm),
        ) {
            Text(
                text = LangProvider.get(LangKeys.APP_NAME, locale),
                color = accent,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = LangProvider.get(statusKey, locale),
                color = PetaColor.TextPrimary,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun WearHudScreenPreview() {
    WearHudScreen(
        locale = AppLocale.ID,
        isConnected = false,
        isAmbient = false,
    )
}
