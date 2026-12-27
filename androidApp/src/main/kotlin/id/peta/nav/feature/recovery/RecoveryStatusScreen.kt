package id.peta.nav.feature.recovery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaBadgeIcon
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.component.PetaCircleIconButton
import id.peta.nav.core.ui.component.PetaStatusBadge
import id.peta.nav.core.ui.component.PetaTonalButton
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

/** Screen 17: Edge-case recovery alerts and empty watch state with plain user actions. */
@Composable
fun RecoveryStatusScreen(
    uiState: RecoveryStatusUiState,
    onAction: (RecoveryStatusUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t: (LangKeys) -> String = { key -> LangProvider.get(key, uiState.locale) }

    Scaffold(modifier = modifier.fillMaxSize(), containerColor = PetaColor.Background) { innerPadding ->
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
            ) {
                PetaCircleIconButton(
                    icon = PetaIcons.ChevronLeft,
                    contentDescription = t(LangKeys.COMMON_BACK),
                    onClick = { onAction(RecoveryStatusUiAction.Dismiss) },
                )
                Text(text = t(LangKeys.RECOVERY_TITLE), style = MaterialTheme.typography.headlineSmall)
            }

            Text(text = t(LangKeys.RECOVERY_SUBTITLE), style = MaterialTheme.typography.bodyMedium)

            if (uiState.notificationMissing) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = PetaShapes.cardLarge,
                    color = PetaColor.WarnCardBg,
                    border = BorderStroke(PetaDp.hairline, PetaColor.WarnCardBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(PetaDp.lg),
                        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                    ) {
                        PetaBadgeIcon(PetaIcons.Bell, PetaColor.WarnSoft, iconTint = PetaColor.StatusWarn)
                        Column(verticalArrangement = Arrangement.spacedBy(PetaDp.sm)) {
                            Text(text = t(LangKeys.RECOVERY_NOTIF_TITLE), style = MaterialTheme.typography.titleMedium)
                            Text(text = t(LangKeys.RECOVERY_NOTIF_BODY), style = MaterialTheme.typography.bodyMedium)
                            Button(
                                onClick = { onAction(RecoveryStatusUiAction.EnableNotifications) },
                                shape = PetaShapes.pill,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PetaColor.StatusWarn,
                                    contentColor = PetaColor.OnAccent,
                                ),
                            ) {
                                Text(text = t(LangKeys.RECOVERY_NOTIF_CTA), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (uiState.linkDropped) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = PetaShapes.cardLarge,
                    color = PetaColor.ErrorCardBg,
                    border = BorderStroke(PetaDp.hairline, PetaColor.ErrorCardBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(PetaDp.lg),
                        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                    ) {
                        PetaBadgeIcon(PetaIcons.Signal, PetaColor.ErrorSoft, iconTint = PetaColor.StatusError)
                        Column(verticalArrangement = Arrangement.spacedBy(PetaDp.sm)) {
                            Text(text = t(LangKeys.RECOVERY_LINK_TITLE), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = t(LangKeys.RECOVERY_LINK_BODY_FMT).format(uiState.pairedWatchName.orEmpty()),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            OutlinedButton(
                                onClick = { onAction(RecoveryStatusUiAction.ReconnectWatch) },
                                shape = PetaShapes.pill,
                                border = BorderStroke(PetaDp.hairline, PetaColor.StatusError),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = PetaColor.ErrorButtonBg,
                                    contentColor = PetaColor.TextPrimary,
                                ),
                            ) {
                                Text(text = t(LangKeys.RECOVERY_LINK_CTA), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (uiState.rulesetRolledBack) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = PetaShapes.cardLarge,
                    color = PetaColor.InfoCardBg,
                    border = BorderStroke(PetaDp.hairline, PetaColor.InfoCardBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(PetaDp.lg),
                        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                    ) {
                        PetaBadgeIcon(PetaIcons.Refresh, PetaColor.InfoBadgeBg, iconTint = PetaColor.BadgeCyan)
                        Column(verticalArrangement = Arrangement.spacedBy(PetaDp.sm)) {
                            Text(text = t(LangKeys.RECOVERY_ROLLBACK_TITLE), style = MaterialTheme.typography.titleMedium)
                            Text(text = t(LangKeys.RECOVERY_ROLLBACK_BODY), style = MaterialTheme.typography.bodyMedium)
                            PetaStatusBadge(text = t(LangKeys.RECOVERY_ROLLBACK_BADGE), color = PetaColor.BadgeCyan)
                        }
                    }
                }
            }

            if (uiState.noWatchPaired) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = PetaShapes.cardLarge,
                    color = PetaColor.Surface,
                    border = BorderStroke(PetaDp.hairline, PetaColor.BorderSoft),
                ) {
                    Column(
                        modifier = Modifier.padding(PetaDp.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(PetaDp.md),
                    ) {
                        PetaBadgeIcon(
                            icon = PetaIcons.Watch,
                            backgroundColor = PetaColor.SurfaceElevated,
                            size = PetaDp.emptyBadge,
                            iconTint = PetaColor.TextSecondary,
                        )
                        Text(text = t(LangKeys.RECOVERY_EMPTY_TITLE), style = MaterialTheme.typography.titleMedium)
                        Text(text = t(LangKeys.RECOVERY_EMPTY_BODY), style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                        ) {
                            PetaButton(
                                text = t(LangKeys.RECOVERY_EMPTY_CONNECT),
                                onClick = { onAction(RecoveryStatusUiAction.ConnectWatch) },
                                modifier = Modifier.weight(1f),
                            )
                            PetaTonalButton(
                                text = t(LangKeys.RECOVERY_EMPTY_DEMO),
                                onClick = { onAction(RecoveryStatusUiAction.OpenDemo) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            if (uiState.allHealthy) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = PetaShapes.cardLarge,
                    color = PetaColor.AccentOutlineSurface,
                    border = BorderStroke(PetaDp.hairline, PetaColor.AccentBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(PetaDp.lg),
                        horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PetaBadgeIcon(PetaIcons.ShieldCheck, PetaColor.AccentMid, iconTint = PetaColor.Accent)
                        Column(verticalArrangement = Arrangement.spacedBy(PetaDp.xs)) {
                            Text(text = t(LangKeys.RECOVERY_ALL_OK_TITLE), style = MaterialTheme.typography.titleMedium)
                            Text(text = t(LangKeys.RECOVERY_ALL_OK_BODY), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RecoveryStatusScreenPreview() {
    PetaTheme {
        RecoveryStatusScreen(uiState = RecoveryStatusUiState.placeholder(), onAction = {})
    }
}
