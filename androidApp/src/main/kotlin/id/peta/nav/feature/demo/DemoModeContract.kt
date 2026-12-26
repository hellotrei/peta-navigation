package id.peta.nav.feature.demo

import androidx.compose.runtime.Immutable
import id.peta.nav.core.ui.component.WatchHudPreviewUi
import id.peta.nav.data.DemoRouteCatalog
import id.peta.nav.data.DemoRouteStep
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider

/** Anonymous arrival numbers shown after the last simulated step. */
@Immutable
data class DemoArrivalUi(
    val turnCount: Int = 0,
    val distanceText: String = "",
)

@Immutable
data class DemoModeUiState(
    val locale: AppLocale = AppLocale.ID,
    val hero: WatchHudPreviewUi = demoHero(DemoRouteCatalog.routes.first().steps.first(), false, AppLocale.ID),
    val stepIndex: Int = 0,
    val stepCount: Int = DemoRouteCatalog.routes.first().steps.size,
    val playing: Boolean = false,
    val paused: Boolean = false,
    val ambient: Boolean = false,
    val arrived: Boolean = false,
    val arrival: DemoArrivalUi? = null,
) {
    val statusKey: LangKeys
        get() = when {
            arrived -> LangKeys.DEMO_STATUS_ARRIVED
            paused -> LangKeys.DEMO_STATUS_PAUSED
            playing -> LangKeys.DEMO_STATUS_PLAYING
            else -> LangKeys.DEMO_STATUS_IDLE
        }

    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): DemoModeUiState {
            val route = DemoRouteCatalog.routes.first()
            return DemoModeUiState(
                locale = locale,
                hero = demoHero(route.steps.first(), arrived = false, locale = locale),
                stepCount = route.steps.size,
            )
        }
    }
}

sealed interface DemoModeUiAction {
    data object Play : DemoModeUiAction
    data object Pause : DemoModeUiAction
    data object NextTurn : DemoModeUiAction
    data object Stop : DemoModeUiAction
    data object ToggleAmbient : DemoModeUiAction
    data object Reset : DemoModeUiAction
}

sealed interface DemoModeUiEvent {
    data object Dismiss : DemoModeUiEvent
}

/** HUD copy for one demo step; street names stay RAM-only. */
internal fun demoHero(step: DemoRouteStep, arrived: Boolean, locale: AppLocale): WatchHudPreviewUi =
    WatchHudPreviewUi(
        maneuver = step.maneuver,
        distanceText = if (arrived) {
            LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_ARRIVED, locale)
        } else {
            demoDistanceText(step.distToTurnMeters, locale)
        },
        streetName = if (arrived) "" else step.streetName,
        etaText = if (arrived) {
            ""
        } else {
            LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_ETA, locale)
                .format(step.etaMinutes.toLong(), demoDistanceText(step.remainingDistMeters, locale))
        },
    )

internal fun demoDistanceText(meters: UInt, locale: AppLocale): String {
    if (meters < 1000u) {
        return LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_DISTANCE_M, locale).format(meters.toLong())
    }
    val tenths = (meters + 50u) / 100u
    return LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_KM, locale)
        .format((tenths / 10u).toLong(), (tenths % 10u).toLong())
}
