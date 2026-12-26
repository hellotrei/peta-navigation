package id.peta.nav.feature.pockettest

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import id.peta.nav.core.ui.component.PetaCard
import id.peta.nav.core.ui.component.PetaOutlineButton
import id.peta.nav.core.ui.component.PetaStatusRow
import id.peta.nav.core.ui.component.PetaWatchPreviewHero
import id.peta.nav.core.ui.component.PetaButton
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.core.ui.theme.PetaDp
import id.peta.nav.core.ui.theme.PetaTheme
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

private const val FULL_CIRCLE_DEG = 360f
private const val RING_START_DEG = -90f

@Composable
fun PocketLockTestScreen(
    uiState: PocketTestUiState,
    onAction: (PocketTestUiAction) -> Unit,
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
                Text(
                    text = t(LangKeys.POCKET_TEST_TITLE),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = t(LangKeys.POCKET_TEST_SUBTITLE),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                PetaWatchPreviewHero(preview = uiState.hero)
            }

            PetaCard {
                PetaStatusRow(
                    label = t(LangKeys.POCKET_TEST_STATUS_LABEL),
                    statusText = t(statusKey(uiState.phase)),
                    isHealthy = uiState.isPassed,
                )
            }

            when {
                uiState.isRunning -> RunningSection(
                    uiState = uiState,
                    unit = t(LangKeys.POCKET_TEST_COUNTDOWN_UNIT),
                    onCancel = { onAction(PocketTestUiAction.CancelTest) },
                )
                uiState.isPassed -> PassedSection(
                    title = t(LangKeys.POCKET_TEST_PASSED_TITLE),
                    body = t(LangKeys.POCKET_TEST_PASSED_BODY),
                    finishLabel = t(LangKeys.POCKET_TEST_FINISH_CTA),
                    retryLabel = t(LangKeys.COMMON_RETRY),
                    onFinish = { onAction(PocketTestUiAction.Finish) },
                    onRetry = { onAction(PocketTestUiAction.RetryTest) },
                )
                else -> IdleSection(
                    hint = t(LangKeys.POCKET_TEST_IDLE_HINT),
                    startLabel = t(LangKeys.POCKET_TEST_START_CTA),
                    retryLabel = t(LangKeys.COMMON_RETRY),
                    showRetry = uiState.phase == PocketTestPhase.CANCELLED,
                    onStart = { onAction(PocketTestUiAction.StartTest) },
                    onRetry = { onAction(PocketTestUiAction.RetryTest) },
                )
            }
        }
    }
}

private fun statusKey(phase: PocketTestPhase): LangKeys = when (phase) {
    PocketTestPhase.IDLE -> LangKeys.POCKET_TEST_STATUS_IDLE
    PocketTestPhase.COUNTDOWN -> LangKeys.POCKET_TEST_STATUS_COUNTDOWN
    PocketTestPhase.SENDING_TURN_1 -> LangKeys.POCKET_TEST_STATUS_TURN_1
    PocketTestPhase.SENDING_TURN_2 -> LangKeys.POCKET_TEST_STATUS_TURN_2
    PocketTestPhase.PASSED -> LangKeys.POCKET_TEST_STATUS_PASSED
    PocketTestPhase.CANCELLED -> LangKeys.POCKET_TEST_STATUS_CANCELLED
}

@Composable
private fun IdleSection(
    hint: String,
    startLabel: String,
    retryLabel: String,
    showRetry: Boolean,
    onStart: () -> Unit,
    onRetry: () -> Unit,
) {
    Text(
        text = hint,
        style = MaterialTheme.typography.bodyMedium,
    )
    if (showRetry) {
        PetaOutlineButton(text = retryLabel, onClick = onRetry)
    } else {
        PetaButton(text = startLabel, onClick = onStart)
    }
}

@Composable
private fun RunningSection(
    uiState: PocketTestUiState,
    unit: String,
    onCancel: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        CountdownRing(seconds = uiState.countdownSeconds, unit = unit)
    }
    PetaOutlineButton(
        text = LangProvider.get(LangKeys.COMMON_CANCEL, uiState.locale),
        onClick = onCancel,
    )
}

@Composable
private fun PassedSection(
    title: String,
    body: String,
    finishLabel: String,
    retryLabel: String,
    onFinish: () -> Unit,
    onRetry: () -> Unit,
) {
    PetaCard {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = PetaColor.Accent,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    PetaButton(text = finishLabel, onClick = onFinish)
    PetaOutlineButton(text = retryLabel, onClick = onRetry)
}

@Composable
private fun CountdownRing(seconds: Int, unit: String) {
    Box(
        modifier = Modifier.size(PetaDp.ring),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = PetaDp.ringStroke.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = PetaColor.Border,
                startAngle = RING_START_DEG,
                sweepAngle = FULL_CIRCLE_DEG,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            val fraction = (seconds.toFloat() / PocketTestUiState.COUNTDOWN_START).coerceIn(0f, 1f)
            drawArc(
                color = PetaColor.Accent,
                startAngle = RING_START_DEG,
                sweepAngle = FULL_CIRCLE_DEG * fraction,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = seconds.toString(),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = PetaColor.TextSecondary,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PocketLockTestScreenPreview() {
    PetaTheme {
        PocketLockTestScreen(
            uiState = PocketTestUiState.placeholder(),
            onAction = {},
        )
    }
}
