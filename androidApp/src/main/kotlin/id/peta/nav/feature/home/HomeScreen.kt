package id.peta.nav.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaWatchPreviewHero
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaShapes
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onAction: (HomeUiAction) -> Unit,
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HomeHeaderRow(
                t = t,
                allReady = uiState.allReady,
                pendingCount = uiState.pendingCount,
                onBellClick = { onAction(HomeUiAction.OpenDiagnostics) },
            )

            PetaWatchPreviewHero(preview = uiState.hero)

            AutoStartCard(
                title = t(LangKeys.HOME_AUTO_START_TITLE),
                checked = uiState.autoStartMirroring,
                onCheckedChange = { enabled -> onAction(HomeUiAction.SetAutoStart(enabled)) },
            )

            QuickStartCard(
                prompt = t(LangKeys.HOME_QUICK_START_PROMPT),
                title = t(LangKeys.HOME_QUICK_START_TITLE),
                subtitle = t(LangKeys.HOME_QUICK_START_SUBTITLE),
                onClick = { onAction(HomeUiAction.StartTrip) },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PetaDp.md),
            ) {
                HomeStatCard(
                    modifier = Modifier.weight(1f),
                    icon = PetaIcons.Watch,
                    badgeColor = PetaColor.BadgeIndigo,
                    label = t(LangKeys.HOME_DEVICE_CARD_LABEL),
                    value = uiState.watchName ?: t(LangKeys.HOME_DEVICE_CARD_EMPTY),
                    valueColor = PetaColor.TextPrimary,
                    onClick = { onAction(HomeUiAction.OpenDevice) },
                )
                HomeStatCard(
                    modifier = Modifier.weight(1f),
                    icon = PetaIcons.ShieldCheck,
                    badgeColor = PetaColor.Accent,
                    label = t(LangKeys.HOME_DIAG_CARD_LABEL),
                    value = "${uiState.diagReadyCount}/${uiState.diagTotalCount} " +
                        t(homeDiagStatusKey(uiState.allReady)),
                    valueColor = if (uiState.allReady) PetaColor.Accent else PetaColor.StatusWarn,
                    onClick = { onAction(HomeUiAction.OpenDiagnostics) },
                )
            }

            MirroringCard(
                title = t(LangKeys.HOME_MIRROR_TITLE),
                subtitle = t(
                    if (uiState.notificationAccess) {
                        LangKeys.HOME_MIRROR_SUBTITLE_ON
                    } else {
                        LangKeys.HOME_MIRROR_SUBTITLE_OFF
                    },
                ),
                onClick = { onAction(HomeUiAction.OpenMirroring) },
            )
        }
    }
}

internal fun homeDiagStatusKey(allReady: Boolean): LangKeys =
    if (allReady) LangKeys.HOME_DIAG_CARD_READY else LangKeys.HOME_DIAG_CARD_NEEDS_FIX

@Composable
private fun HomeHeaderRow(
    t: (LangKeys) -> String,
    allReady: Boolean,
    pendingCount: Int,
    onBellClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = t(LangKeys.APP_NAME),
                style = MaterialTheme.typography.headlineSmall,
                color = PetaColor.TextPrimary,
            )
            Box(
                modifier = Modifier
                    .padding(start = PetaDp.xs, top = PetaDp.sm)
                    .size(PetaDp.xs)
                    .clip(PetaShapes.pill)
                    .background(PetaColor.Accent),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PetaDp.sm),
        ) {
            HomeBellButton(
                pendingCount = pendingCount,
                contentDescription = t(LangKeys.HOME_WATCH_SECTION_TITLE),
                onClick = onBellClick,
            )
            WatchStatusPill(
                label = t(LangKeys.HOME_HEADER_WATCH_PILL_LABEL),
                status = t(if (allReady) LangKeys.HOME_HEADER_STATUS_READY else LangKeys.HOME_HEADER_STATUS_NEEDS_SETUP),
                version = t(LangKeys.HOME_HEADER_WATCH_VERSION),
                isReady = allReady,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    PetaTheme {
        HomeScreen(
            uiState = HomeUiState.placeholder(),
            onAction = {},
        )
    }
}
