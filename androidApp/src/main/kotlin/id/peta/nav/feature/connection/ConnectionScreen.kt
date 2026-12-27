package id.peta.nav.feature.connection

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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaAccentOutlineButton
import id.peta.nav.core.ui.component.PetaBadgeIcon
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaStatusRow
import id.peta.nav.core.ui.component.PetaToggleSwitch
import id.peta.nav.core.ui.component.PetaTonalButton
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun ConnectionScreen(
    uiState: ConnectionUiState,
    onAction: (ConnectionUiAction) -> Unit,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
                    Text(
                        text = t(LangKeys.CONN_TITLE),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = t(LangKeys.CONN_SUBTITLE),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                TextButton(onClick = { onAction(ConnectionUiAction.OpenWatchPicker) }) {
                    Text(text = t(LangKeys.CONN_CTA_CHANGE_WATCH), color = PetaColor.Accent)
                }
            }

            PetaCard {
                PetaStatusRow(
                    label = t(LangKeys.CONN_PHONE_LABEL),
                    statusText = t(statusKey(uiState.phoneReady)),
                    isHealthy = uiState.phoneReady,
                )
                PetaStatusRow(
                    label = uiState.watchName ?: t(LangKeys.CONN_WATCH_LABEL),
                    statusText = t(statusKey(uiState.watchReady)),
                    isHealthy = uiState.watchReady,
                )
            }

            if (!uiState.phoneReady) {
                ConnectionNoticeCard(
                    title = t(LangKeys.CONN_PHONE_WARNING_TITLE),
                    body = t(LangKeys.CONN_PHONE_WARNING_BODY),
                    accent = PetaColor.StatusWarn,
                    onClick = { onAction(ConnectionUiAction.OpenRecovery) },
                )
            }
            if (uiState.linkDropped) {
                ConnectionNoticeCard(
                    title = t(LangKeys.CONN_LINK_DROPPED_TITLE),
                    body = t(LangKeys.CONN_LINK_DROPPED_BODY),
                    accent = PetaColor.StatusError,
                    onClick = { onAction(ConnectionUiAction.OpenRecovery) },
                )
            }

            PetaCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                ) {
                    PetaBadgeIcon(
                        icon = PetaIcons.NavArrow,
                        backgroundColor = PetaColor.AccentSoft,
                        iconTint = PetaColor.Accent,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
                        Text(
                            text = t(LangKeys.CONN_NAVLINK_TITLE),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = t(LangKeys.CONN_NAVLINK_SUBTITLE),
                            style = MaterialTheme.typography.labelSmall,
                            color = PetaColor.TextSecondary,
                        )
                    }
                }
                Text(
                    text = t(LangKeys.CONN_NAVLINK_BODY),
                    style = MaterialTheme.typography.bodyMedium,
                )
                PetaTonalButton(
                    text = t(LangKeys.CONN_NAVLINK_CTA_WIZARD),
                    onClick = { onAction(ConnectionUiAction.OpenOemWizard) },
                )
                PetaAccentOutlineButton(
                    text = t(LangKeys.CONN_NAVLINK_CTA_GUIDE),
                    onClick = { onAction(ConnectionUiAction.OpenIllustratedGuide) },
                )
            }

            PetaButton(
                text = t(LangKeys.CONN_CTA_PING),
                onClick = { onAction(ConnectionUiAction.RunPocketPing) },
            )

            Text(
                text = t(LangKeys.CONN_SECTION_OTHER_WATCHES),
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextMuted,
            )

            PetaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(PetaDp.xs),
                    ) {
                        Text(
                            text = t(LangKeys.CONN_REPOSTER_TITLE),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = t(LangKeys.CONN_REPOSTER_SUBTITLE),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    PetaToggleSwitch(
                        checked = uiState.reposterEnabled,
                        onCheckedChange = { enabled ->
                            onAction(ConnectionUiAction.SetReposterEnabled(enabled))
                        },
                    )
                }
            }
        }
    }
}

private fun statusKey(ready: Boolean): LangKeys =
    if (ready) LangKeys.CONN_STATUS_READY else LangKeys.CONN_STATUS_NEEDS_SETUP

@Composable
private fun ConnectionNoticeCard(
    title: String,
    body: String,
    accent: Color,
    onClick: () -> Unit,
) {
    PetaCard(modifier = Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ConnectionScreenPreview() {
    PetaTheme {
        ConnectionScreen(
            uiState = ConnectionUiState.placeholder(),
            onAction = {},
        )
    }
}
