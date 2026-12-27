package id.peta.nav.navigation

import id.peta.nav.core.ui.component.PetaTab
import kotlinx.serialization.Serializable

@Serializable
data object WelcomeRoute

@Serializable
data object NearbyWatchesRoute

@Serializable
data object WatchBrandRoute

@Serializable
data object DisclosureRoute

@Serializable
data object HomeRoute

@Serializable
data object ConnectionRoute

@Serializable
data object SettingsRoute

@Serializable
data object OemWizardRoute

@Serializable
data object DiagnosticsRoute

@Serializable
data object PocketTestRoute

@Serializable
data object TripStartRoute

@Serializable
data object ActiveTripRoute

@Serializable
data object ArrivalSummaryRoute

@Serializable
data object PaywallRoute

@Serializable
data object GuidanceSettingsRoute

@Serializable
data object WatchDisplaySettingsRoute

@Serializable
data object ReposterSettingsRoute

@Serializable
data object LanguageSettingsRoute

@Serializable
data object PrivacySettingsRoute

@Serializable
data object OtaUpdatesRoute

@Serializable
data object AboutRoute

@Serializable
data object DemoModeRoute

@Serializable
data object TextColorSettingsRoute

@Serializable
data object ScreenInfoSettingsRoute

@Serializable
data object MapModeSettingsRoute

@Serializable
data object IllustratedGuideRoute

@Serializable
data object RecoveryStatusRoute

@Serializable
data object FullWatchPreviewRoute

/** Pure route helpers shared by the nav graph and unit tests. */
object PetaRoutes {
    /** First launch opens onboarding; a paired watch lands on the home dashboard. */
    fun startDestination(hasPairedWatch: Boolean): Any = if (hasPairedWatch) HomeRoute else WelcomeRoute

    /** Routes mirroring taps to disclosure, an active trip, or trip start when idle. */
    fun mirroringDestination(notificationAccess: Boolean, hasActiveTrip: Boolean): Any = when {
        !notificationAccess -> DisclosureRoute
        hasActiveTrip -> ActiveTripRoute
        else -> TripStartRoute
    }

    /** Floating bottom nav is visible only on the three top-level tabs. */
    fun topLevelTab(route: Any?): PetaTab? = when (route) {
        HomeRoute -> PetaTab.HOME
        ConnectionRoute -> PetaTab.CONNECTION
        SettingsRoute -> PetaTab.SETTINGS
        else -> null
    }

    fun routeForTab(tab: PetaTab): Any = when (tab) {
        PetaTab.HOME -> HomeRoute
        PetaTab.CONNECTION -> ConnectionRoute
        PetaTab.SETTINGS -> SettingsRoute
    }
}
