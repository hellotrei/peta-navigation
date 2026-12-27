package id.peta.nav.wear

import androidx.compose.runtime.Immutable
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.CanonicalNavState
import id.peta.nav.shared.model.HapticCode
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.NavStateFlags
import id.peta.nav.shared.model.WatchHudStyle

/** HUD phases the watch renders off the last NavLink frame (docs/ARCHITECTURE.md §7.3). */
enum class WearHudPhase {
    WAITING,
    NAVIGATING,
    RECONNECTING,
    ARRIVED,
}

/** Control command the watch sends back to the phone (ARCHITECTURE §1.4). */
enum class WearWatchCommand {
    STOP_NAVIGATION,
}

@Immutable
data class WearHudUiState(
    val locale: AppLocale = AppLocale.ID,
    val phase: WearHudPhase = WearHudPhase.WAITING,
    val maneuver: ManeuverCode = ManeuverCode.STRAIGHT,
    val distanceText: String = "",
    val streetName: String = "",
    val etaText: String = "",
    val ambient: Boolean = false,
    val hudStyle: WatchHudStyle = WatchHudStyle.LANE,
) {
    val hasRoute: Boolean get() = phase != WearHudPhase.WAITING
    val showsStop: Boolean get() = phase == WearHudPhase.NAVIGATING || phase == WearHudPhase.RECONNECTING

    companion object {
        fun placeholder(
            locale: AppLocale = AppLocale.ID,
            phase: WearHudPhase = WearHudPhase.NAVIGATING,
            ambient: Boolean = false,
            hudStyle: WatchHudStyle = WatchHudStyle.LANE,
        ): WearHudUiState = from(nav = SampleNav, phase = phase, locale = locale, ambient = ambient, hudStyle = hudStyle)

        fun from(
            nav: CanonicalNavState,
            phase: WearHudPhase,
            locale: AppLocale = AppLocale.ID,
            ambient: Boolean = false,
            hudStyle: WatchHudStyle = WatchHudStyle.LANE,
        ): WearHudUiState = when (phase) {
            WearHudPhase.WAITING -> WearHudUiState(locale = locale, phase = phase, ambient = ambient, hudStyle = hudStyle)
            WearHudPhase.ARRIVED -> WearHudUiState(
                locale = locale,
                phase = phase,
                maneuver = ManeuverCode.ARRIVED,
                distanceText = LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_ARRIVED, locale),
                streetName = nav.streetName,
                ambient = ambient,
                hudStyle = hudStyle,
            )
            WearHudPhase.NAVIGATING, WearHudPhase.RECONNECTING -> WearHudUiState(
                locale = locale,
                phase = phase,
                maneuver = nav.maneuver,
                distanceText = formatHudDistance(nav.distToTurnMeters, locale),
                streetName = nav.streetName,
                etaText = formatHudEta(nav.etaMinutes, nav.remainingDistMeters, locale),
                ambient = ambient,
                hudStyle = hudStyle,
            )
        }
    }
}

/** RAM-only demo frame backing `placeholder()` and the Compose previews. */
internal val SampleNav = CanonicalNavState(
    sessionId = 1u,
    seq = 0u,
    maneuver = ManeuverCode.TURN_LEFT,
    distToTurnMeters = 150u,
    remainingDistMeters = 2400u,
    etaMinutes = 7u,
    streetName = "Jl. Jend. Sudirman",
    haptic = HapticCode.LEFT,
    flags = NavStateFlags.ACTIVE,
    monoTimestampMs = 0L,
)

// ponytail: mirrors feature/trip formatDistance/formatEta; lift into :shared once a third caller appears.
internal fun formatHudDistance(meters: UInt, locale: AppLocale): String {
    if (meters < 1000u) {
        return LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_DISTANCE_M, locale).format(meters.toLong())
    }
    val tenths = (meters + 50u) / 100u
    return LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_KM, locale)
        .format((tenths / 10u).toLong(), (tenths % 10u).toLong())
}

internal fun formatHudEta(etaMinutes: UShort, remainingMeters: UInt, locale: AppLocale): String =
    LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_ETA, locale)
        .format(etaMinutes.toLong(), formatHudDistance(remainingMeters, locale))

sealed interface WearHudUiAction {
    data object StopNavigation : WearHudUiAction
}

sealed interface WearHudUiEvent {
    data class SendWatchCommand(val command: WearWatchCommand) : WearHudUiEvent
}

internal fun WearHudUiState.reduce(action: WearHudUiAction): WearHudUiState = when (action) {
    WearHudUiAction.StopNavigation -> copy(
        phase = WearHudPhase.WAITING,
        distanceText = "",
        streetName = "",
        etaText = "",
    )
}

internal fun WearHudUiAction.toEvent(): WearHudUiEvent = when (this) {
    WearHudUiAction.StopNavigation -> WearHudUiEvent.SendWatchCommand(WearWatchCommand.STOP_NAVIGATION)
}
