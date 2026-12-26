package id.peta.nav.feature.disclosure

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaBadgeIcon
import id.peta.nav.core.ui.component.PetaBottomSheetContainer
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaTonalButton
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun DisclosureScreen(
    uiState: DisclosureUiState,
    onAction: (DisclosureUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PetaColor.Background),
        contentAlignment = Alignment.BottomCenter,
    ) {
        PetaBottomSheetContainer {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PetaDp.sm, vertical = PetaDp.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PetaDp.md),
            ) {
                PetaBadgeIcon(
                    icon = PetaIcons.ShieldCheck,
                    backgroundColor = PetaColor.AccentSoft,
                    iconTint = PetaColor.Accent,
                )
                Text(
                    text = t(LangKeys.DISCLOSURE_NOTIF_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = t(LangKeys.DISCLOSURE_NOTIF_BODY),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
                PetaButton(
                    text = t(LangKeys.DISCLOSURE_NOTIF_ACCEPT),
                    onClick = { onAction(DisclosureUiAction.Accept) },
                )
                PetaTonalButton(
                    text = t(LangKeys.DISCLOSURE_NOTIF_DISMISS),
                    onClick = { onAction(DisclosureUiAction.Dismiss) },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DisclosureScreenPreview() {
    PetaTheme {
        DisclosureScreen(
            uiState = DisclosureUiState.placeholder(),
            onAction = {},
        )
    }
}
