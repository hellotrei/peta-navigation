package id.peta.nav.feature.trip

import androidx.compose.runtime.Immutable
import id.peta.nav.data.DemoRouteCatalog
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys

/** Vehicle mode pills shown on the trip start sheet. */
enum class VehicleMode {
    MOTOR,
    CAR,
    BICYCLE,
    WALK,
}

/** One simulated route option; copy resolves through [LangKeys] so no literals live here. */
@Immutable
data class TripStartRouteUi(
    val id: String,
    val titleKey: LangKeys,
    val subtitleKey: LangKeys,
)

@Immutable
data class TripStartUiState(
    val locale: AppLocale = AppLocale.ID,
    val selectedMode: VehicleMode = VehicleMode.MOTOR,
    val routes: List<TripStartRouteUi> = DEFAULT_ROUTES,
) {
    companion object {
        val DEFAULT_ROUTES: List<TripStartRouteUi> = listOf(
            TripStartRouteUi(
                id = DemoRouteCatalog.SUDIRMAN_ROUNDABOUT,
                titleKey = LangKeys.TRIP_START_ROUTE_SUDIRMAN_TITLE,
                subtitleKey = LangKeys.TRIP_START_ROUTE_SUDIRMAN_SUBTITLE,
            ),
            TripStartRouteUi(
                id = DemoRouteCatalog.CITY_MULTI_TURN,
                titleKey = LangKeys.TRIP_START_ROUTE_CITY_TITLE,
                subtitleKey = LangKeys.TRIP_START_ROUTE_CITY_SUBTITLE,
            ),
        )

        fun placeholder(locale: AppLocale = AppLocale.ID): TripStartUiState =
            TripStartUiState(locale = locale)
    }
}

internal fun modeKey(mode: VehicleMode): LangKeys = when (mode) {
    VehicleMode.MOTOR -> LangKeys.TRIP_START_MODE_MOTOR
    VehicleMode.CAR -> LangKeys.TRIP_START_MODE_CAR
    VehicleMode.BICYCLE -> LangKeys.TRIP_START_MODE_BICYCLE
    VehicleMode.WALK -> LangKeys.TRIP_START_MODE_WALK
}

sealed interface TripStartUiAction {
    data class SelectMode(val mode: VehicleMode) : TripStartUiAction
    data object OpenMapsHandoff : TripStartUiAction
    data class StartRoute(val routeId: String) : TripStartUiAction
}

sealed interface TripStartUiEvent {
    data object LaunchMapsHandoff : TripStartUiEvent
    data object OpenActiveTrip : TripStartUiEvent
}
