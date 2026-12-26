package id.peta.nav.feature.trip

import androidx.compose.runtime.Immutable
import id.peta.nav.core.ui.component.WatchHudPreviewUi
import id.peta.nav.data.DemoRouteCatalog
import id.peta.nav.shared.engine.NavGateState
import id.peta.nav.shared.engine.SessionSnapshot
import id.peta.nav.shared.engine.WatchSessionState
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import id.peta.nav.shared.model.CanonicalNavState
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.protocol.NavLinkCodec

/** Anonymous packet size + CRC health for the active step; carries no street or session secrets. */
@Immutable
data class ActiveTripTelemetryUi(
    val distTickBytes: Int = NavLinkCodec.DIST_TICK_SIZE,
    val fullNavBytes: Int = NavLinkCodec.FULL_NAV_MIN_SIZE,
    val crcOk: Boolean = true,
    val epoch: Int = 0,
    val seq: Int = 0,
)

/** Two-stage reconnect banner: burst [300, 1_000] ms then [2_000, 4_000] ms (ARCHITECTURE §1.3). */
@Immutable
data class ActiveTripReconnectUi(
    val active: Boolean = false,
    val attempt: Int = 0,
    val retryInMs: Long = 0L,
)

/** Deterministic backoff ladder; the last entry is the retry ceiling. */
internal object ReconnectBackoff {
    private val STAGES_MS = longArrayOf(300L, 1_000L, 2_000L, 4_000L)
    val finalAttempt: Int get() = STAGES_MS.lastIndex

    fun delayMs(attempt: Int): Long = STAGES_MS[attempt.coerceIn(0, STAGES_MS.lastIndex)]
}

/** Opcode carried by a `WATCH_COMMAND` frame from the watch (ARCHITECTURE §1.4). */
enum class WatchCommand {
    STOP_NAVIGATION,
}

@Immutable
data class ActiveTripUiState(
    val locale: AppLocale = AppLocale.ID,
    val hero: WatchHudPreviewUi = sampleHero(),
    val stepIndex: Int = 0,
    val stepCount: Int = 0,
    val telemetry: ActiveTripTelemetryUi = ActiveTripTelemetryUi(),
    val paused: Boolean = false,
    val rerouteInFlight: Boolean = false,
    val arrived: Boolean = false,
    val reconnect: ActiveTripReconnectUi = ActiveTripReconnectUi(),
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): ActiveTripUiState = activeTripUi(
            nav = sampleNav(),
            snapshot = SessionSnapshot(state = WatchSessionState.NAVIGATING, connectionEpoch = 1),
            locale = locale,
            stepIndex = 0,
            stepCount = DemoRouteCatalog.routes.first().steps.size,
        )
    }
}

/** First step of the built-in demo catalog; RAM-only sample used by placeholder and previews. */
internal fun sampleNav(): CanonicalNavState {
    val step = DemoRouteCatalog.routes.first().steps.first()
    return CanonicalNavState(
        sessionId = 1u,
        seq = 0u,
        maneuver = step.maneuver,
        distToTurnMeters = step.distToTurnMeters,
        remainingDistMeters = step.remainingDistMeters,
        etaMinutes = step.etaMinutes,
        streetName = step.streetName,
        haptic = step.haptic,
        flags = step.flags,
        monoTimestampMs = 0L,
    )
}

internal fun sampleHero(locale: AppLocale = AppLocale.ID): WatchHudPreviewUi {
    val nav = sampleNav()
    return heroFor(nav, arrived = false, locale = locale)
}

private fun heroFor(nav: CanonicalNavState, arrived: Boolean, locale: AppLocale): WatchHudPreviewUi =
    WatchHudPreviewUi(
        maneuver = nav.maneuver,
        distanceText = if (arrived) {
            LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_ARRIVED, locale)
        } else {
            formatDistance(nav.distToTurnMeters, locale)
        },
        streetName = nav.streetName,
        etaText = if (arrived) "" else formatEta(nav.etaMinutes, nav.remainingDistMeters, locale),
    )

/** Builds the screen state for one step; [NavLinkCodec] runs only to measure anonymous byte size. */
internal fun activeTripUi(
    nav: CanonicalNavState,
    snapshot: SessionSnapshot,
    locale: AppLocale,
    stepIndex: Int,
    stepCount: Int,
    reconnect: ActiveTripReconnectUi = ActiveTripReconnectUi(),
): ActiveTripUiState {
    val distTick = NavLinkCodec.encodeDistTick(nav)
    val fullNav = NavLinkCodec.encodeFullNav(nav)
    val arrived = nav.maneuver == ManeuverCode.ARRIVED ||
        snapshot.navGate == NavGateState.AT_DESTINATION_GATE
    return ActiveTripUiState(
        locale = locale,
        hero = heroFor(nav, arrived, locale),
        stepIndex = stepIndex,
        stepCount = stepCount,
        telemetry = ActiveTripTelemetryUi(
            distTickBytes = distTick.size,
            fullNavBytes = fullNav.size,
            crcOk = NavLinkCodec.decode(distTick) != null && NavLinkCodec.decode(fullNav) != null,
            epoch = snapshot.connectionEpoch,
            seq = nav.seq.toInt(),
        ),
        paused = snapshot.state == WatchSessionState.SESSION_PAUSED,
        rerouteInFlight = snapshot.navGate == NavGateState.REROUTE_IN_FLIGHT,
        arrived = arrived,
        reconnect = reconnect,
    )
}

internal fun formatDistance(meters: UInt, locale: AppLocale): String {
    if (meters < 1000u) {
        return LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_DISTANCE_M, locale).format(meters.toLong())
    }
    val tenths = (meters + 50u) / 100u
    return LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_KM, locale)
        .format((tenths / 10u).toLong(), (tenths % 10u).toLong())
}

internal fun formatEta(etaMinutes: UShort, remainingMeters: UInt, locale: AppLocale): String =
    LangProvider.get(LangKeys.TRIP_ACTIVE_HERO_ETA, locale)
        .format(etaMinutes.toLong(), formatDistance(remainingMeters, locale))

sealed interface ActiveTripUiAction {
    data object NextStep : ActiveTripUiAction
    data object TogglePause : ActiveTripUiAction
    data object SimulateReroute : ActiveTripUiAction
    data object EndTrip : ActiveTripUiAction
    data object SimulateLinkDrop : ActiveTripUiAction
    data object RetryReconnect : ActiveTripUiAction
    data object SimulateWatchStop : ActiveTripUiAction
}

sealed interface ActiveTripUiEvent {
    data object ArrivalSummary : ActiveTripUiEvent
    data object TripEnded : ActiveTripUiEvent
}
