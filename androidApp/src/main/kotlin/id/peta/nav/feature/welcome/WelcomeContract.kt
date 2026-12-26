package id.peta.nav.feature.welcome

import androidx.compose.runtime.Immutable
import id.peta.nav.core.ui.component.WatchHudPreviewUi
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.model.ManeuverCode

private val DefaultHeroPreview = WatchHudPreviewUi(
    maneuver = ManeuverCode.TURN_RIGHT,
    distanceText = "150 m",
    streetName = "Jl. Sudirman",
    etaText = "7 mnt · 2,4 km",
)

@Immutable
data class WelcomeUiState(
    val locale: AppLocale = AppLocale.ID,
    val hero: WatchHudPreviewUi = DefaultHeroPreview,
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): WelcomeUiState =
            WelcomeUiState(locale = locale)
    }
}

sealed interface WelcomeUiAction {
    data object ConnectWatch : WelcomeUiAction
    data object PickOtherBrand : WelcomeUiAction
    data object OpenReposter : WelcomeUiAction
    data object OpenDemo : WelcomeUiAction
}

sealed interface WelcomeUiEvent {
    data object OpenNearbyWatches : WelcomeUiEvent
    data object OpenWatchBrand : WelcomeUiEvent
    data object OpenReposterSettings : WelcomeUiEvent
    data object OpenDemoMode : WelcomeUiEvent
}
