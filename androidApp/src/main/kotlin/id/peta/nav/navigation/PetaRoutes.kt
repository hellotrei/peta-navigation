package id.peta.nav.navigation

import androidx.navigation3.runtime.NavKey
import id.peta.nav.core.ui.component.PetaTab
import kotlinx.serialization.Serializable

@Serializable
data object WelcomeRoute : NavKey

@Serializable
data object NearbyWatchesRoute : NavKey

@Serializable
data object WatchBrandRoute : NavKey

@Serializable
data object DisclosureRoute : NavKey

@Serializable
data object HomeRoute : NavKey

@Serializable
data object ConnectionRoute : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data object OemWizardRoute : NavKey

@Serializable
data object DiagnosticsRoute : NavKey

@Serializable
data object PocketTestRoute : NavKey

@Serializable
data object TripStartRoute : NavKey

@Serializable
data object ActiveTripRoute : NavKey

@Serializable
data object ArrivalSummaryRoute : NavKey

@Serializable
data object PaywallRoute : NavKey

@Serializable
data object GuidanceSettingsRoute : NavKey

@Serializable
data object WatchDisplaySettingsRoute : NavKey

@Serializable
data object ReposterSettingsRoute : NavKey

@Serializable
data object LanguageSettingsRoute : NavKey

@Serializable
data object PrivacySettingsRoute : NavKey

@Serializable
data object OtaUpdatesRoute : NavKey

@Serializable
data object AboutRoute : NavKey

@Serializable
data object TextColorSettingsRoute : NavKey

@Serializable
data object ScreenInfoSettingsRoute : NavKey

@Serializable
data object MapModeSettingsRoute : NavKey

@Serializable
data object IllustratedGuideRoute : NavKey

@Serializable
data object RecoveryStatusRoute : NavKey

@Serializable
data object FullWatchPreviewRoute : NavKey

/** Pure Nav3 route helpers shared by the NavDisplay host, deep link parser, and unit tests. */
object PetaRoutes {
    val topLevelRoutes: Set<NavKey> = linkedSetOf(HomeRoute, ConnectionRoute, SettingsRoute)

    /** First launch opens onboarding; a paired watch lands on the home dashboard. */
    fun startDestination(hasPairedWatch: Boolean): NavKey = if (hasPairedWatch) HomeRoute else WelcomeRoute

    /** Routes mirroring taps to disclosure, an active trip, or trip start when idle. */
    fun mirroringDestination(notificationAccess: Boolean, hasActiveTrip: Boolean): NavKey = when {
        !notificationAccess -> DisclosureRoute
        hasActiveTrip -> ActiveTripRoute
        else -> TripStartRoute
    }

    /** Floating bottom nav is visible only on the three top-level tabs. */
    fun topLevelTab(route: NavKey?): PetaTab? = when (route) {
        HomeRoute -> PetaTab.HOME
        ConnectionRoute -> PetaTab.CONNECTION
        SettingsRoute -> PetaTab.SETTINGS
        else -> null
    }

    fun routeForTab(tab: PetaTab): NavKey = when (tab) {
        PetaTab.HOME -> HomeRoute
        PetaTab.CONNECTION -> ConnectionRoute
        PetaTab.SETTINGS -> SettingsRoute
    }
}
