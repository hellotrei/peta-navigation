package id.peta.nav.feature.pockettest

import androidx.compose.runtime.Immutable
import id.peta.nav.core.ui.component.WatchHudPreviewUi
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.ManeuverCode

enum class PocketTestPhase {
    IDLE,
    COUNTDOWN,
    SENDING_TURN_1,
    SENDING_TURN_2,
    PASSED,
    CANCELLED,
}

@Immutable
data class PocketTestUiState(
    val locale: AppLocale = AppLocale.ID,
    val phase: PocketTestPhase = PocketTestPhase.IDLE,
    val countdownSeconds: Int = COUNTDOWN_START,
    val hero: WatchHudPreviewUi = pocketTestHero(PocketTestPhase.IDLE, AppLocale.ID),
) {
    val isRunning: Boolean
        get() = phase == PocketTestPhase.COUNTDOWN ||
            phase == PocketTestPhase.SENDING_TURN_1 ||
            phase == PocketTestPhase.SENDING_TURN_2

    val isPassed: Boolean get() = phase == PocketTestPhase.PASSED

    companion object {
        const val COUNTDOWN_START = 10

        fun placeholder(locale: AppLocale = AppLocale.ID): PocketTestUiState = PocketTestUiState(
            locale = locale,
            hero = pocketTestHero(PocketTestPhase.IDLE, locale),
        )
    }
}

/** Watch HUD preview for each phase: turn 1 while counting, turn 2 while the second signal is sent. */
internal fun pocketTestHero(phase: PocketTestPhase, locale: AppLocale): WatchHudPreviewUi =
    when (phase) {
        PocketTestPhase.SENDING_TURN_2, PocketTestPhase.PASSED -> turnHero(
            maneuver = ManeuverCode.STRAIGHT,
            distanceKey = LangKeys.POCKET_TEST_TURN2_DISTANCE,
            streetKey = LangKeys.POCKET_TEST_TURN2_STREET,
            stepKey = LangKeys.POCKET_TEST_STEP_TURN_2,
            locale = locale,
        )
        else -> turnHero(
            maneuver = ManeuverCode.TURN_LEFT,
            distanceKey = LangKeys.POCKET_TEST_TURN1_DISTANCE,
            streetKey = LangKeys.POCKET_TEST_TURN1_STREET,
            stepKey = LangKeys.POCKET_TEST_STEP_TURN_1,
            locale = locale,
        )
    }

private fun turnHero(
    maneuver: ManeuverCode,
    distanceKey: LangKeys,
    streetKey: LangKeys,
    stepKey: LangKeys,
    locale: AppLocale,
): WatchHudPreviewUi = WatchHudPreviewUi(
    maneuver = maneuver,
    distanceText = LangProvider.get(distanceKey, locale),
    streetName = LangProvider.get(streetKey, locale),
    etaText = LangProvider.get(stepKey, locale),
)

sealed interface PocketTestUiAction {
    data object StartTest : PocketTestUiAction
    data object CancelTest : PocketTestUiAction
    data object RetryTest : PocketTestUiAction
    data object Finish : PocketTestUiAction
}

sealed interface PocketTestUiEvent {
    data object OpenHome : PocketTestUiEvent
}
