package id.peta.nav.shared.engine

import id.peta.nav.shared.model.CanonicalNavState
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.NavStateFlags
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Deterministic end-to-end session lifecycle states (docs/ARCHITECTURE.md §1.4). */
enum class WatchSessionState {
    DISCONNECTED,
    HANDSHAKING,
    READY,
    SESSION_STARTED,
    NAVIGATING,
    SESSION_PAUSED,
    ARRIVED,
    SESSION_ENDED,
    ERROR,
}

/**
 * Explicit gate evaluated before triggering a reroute or closing the session.
 * `null` in [SessionSnapshot.navGate] means the gate is clear (reroute allowed).
 */
enum class NavGateState {
    NOT_NAVIGATING,
    NO_ACTIVE_ROUTE,
    REROUTE_IN_FLIGHT,
    AT_DESTINATION_GATE,
}

/** Anonymous stop trigger only; never carries user identifiers. */
enum class StoppedBy {
    PHONE,
    WATCH,
    ARRIVED,
    SOURCE_ENDED,
}

/** Immutable session snapshot. `nav` is strict RAM-only and evicted on session end/error. */
data class SessionSnapshot(
    val state: WatchSessionState = WatchSessionState.DISCONNECTED,
    val connectionEpoch: Int = 0,
    val nav: CanonicalNavState? = null,
    val navGate: NavGateState? = null,
    val stoppedBy: StoppedBy? = null,
    val startedMonoMs: Long? = null,
    val updatedMonoMs: Long = 0L,
    val revision: Long = 0L,
) {
    /** Zero-PII RAM eviction: drops canonical nav state (streetName included) and closes the gate. */
    fun clearPiiOnEnd(): SessionSnapshot = copy(
        nav = null,
        navGate = NavGateState.NOT_NAVIGATING,
    )
}

sealed interface SessionEvent {
    val monoMs: Long

    data class TransportConnected(override val monoMs: Long) : SessionEvent
    data class Disconnected(override val monoMs: Long) : SessionEvent
    data class HandshakeAck(val epoch: Int, override val monoMs: Long) : SessionEvent
    data class SessionStarted(val epoch: Int, override val monoMs: Long) : SessionEvent
    data class NavigationUpdated(val epoch: Int, val nav: CanonicalNavState) : SessionEvent {
        override val monoMs: Long get() = nav.monoTimestampMs
    }
    data class SessionPaused(val epoch: Int, override val monoMs: Long) : SessionEvent
    data class SessionResumed(val epoch: Int, override val monoMs: Long) : SessionEvent
    data class Arrived(val epoch: Int, override val monoMs: Long) : SessionEvent
    data class StopRequested(
        val epoch: Int,
        val stoppedBy: StoppedBy,
        override val monoMs: Long,
    ) : SessionEvent
    data class RerouteRequested(val epoch: Int, override val monoMs: Long) : SessionEvent
    data class RerouteCompleted(val epoch: Int, override val monoMs: Long) : SessionEvent
    data class Error(val epoch: Int, override val monoMs: Long) : SessionEvent
}

/**
 * Pure in-memory session FSM with connectionEpoch guard, monotonic timestamps,
 * deterministic navigation gate and bidirectional stop handling.
 */
class WatchSessionStateMachine(initialEpoch: Int = 0) {

    private val _snapshot = MutableStateFlow(SessionSnapshot(connectionEpoch = initialEpoch))
    val snapshot: StateFlow<SessionSnapshot> = _snapshot.asStateFlow()

    fun current(): SessionSnapshot = _snapshot.value

    fun dispatch(event: SessionEvent): SessionSnapshot {
        val current = _snapshot.value
        val next = reduce(current, event) ?: return current
        _snapshot.value = next
        return next
    }

    private fun reduce(cur: SessionSnapshot, event: SessionEvent): SessionSnapshot? = when (event) {
        is SessionEvent.TransportConnected -> cur.copy(
            state = WatchSessionState.HANDSHAKING,
            connectionEpoch = cur.connectionEpoch + 1,
            navGate = null,
            stoppedBy = null,
            updatedMonoMs = event.monoMs,
            revision = cur.revision + 1,
        )

        is SessionEvent.Disconnected -> if (cur.state == WatchSessionState.DISCONNECTED) {
            null
        } else {
            cur.copy(
                state = WatchSessionState.DISCONNECTED,
                navGate = null,
                updatedMonoMs = event.monoMs,
                revision = cur.revision + 1,
            )
        }

        is SessionEvent.HandshakeAck -> if (
            event.epoch == cur.connectionEpoch &&
            cur.state == WatchSessionState.HANDSHAKING
        ) {
            cur.copy(
                state = WatchSessionState.READY,
                updatedMonoMs = event.monoMs,
                revision = cur.revision + 1,
            )
        } else {
            null
        }

        is SessionEvent.SessionStarted -> if (
            event.epoch == cur.connectionEpoch &&
            (cur.state == WatchSessionState.READY || cur.state == WatchSessionState.SESSION_ENDED)
        ) {
            cur.clearPiiOnEnd().copy(
                state = WatchSessionState.SESSION_STARTED,
                navGate = NavGateState.NO_ACTIVE_ROUTE,
                stoppedBy = null,
                startedMonoMs = event.monoMs,
                updatedMonoMs = event.monoMs,
                revision = cur.revision + 1,
            )
        } else {
            null
        }

        is SessionEvent.NavigationUpdated -> when {
            event.epoch != cur.connectionEpoch -> null
            cur.state !in ACTIVE_NAV_STATES -> null
            event.nav.monoTimestampMs < cur.updatedMonoMs -> null
            else -> cur.copy(
                state = WatchSessionState.NAVIGATING,
                nav = event.nav,
                navGate = gateFor(event.nav),
                updatedMonoMs = event.nav.monoTimestampMs,
                revision = cur.revision + 1,
            )
        }

        is SessionEvent.SessionPaused -> if (
            event.epoch == cur.connectionEpoch &&
            cur.state == WatchSessionState.NAVIGATING
        ) {
            cur.copy(
                state = WatchSessionState.SESSION_PAUSED,
                navGate = NavGateState.NOT_NAVIGATING,
                updatedMonoMs = event.monoMs,
                revision = cur.revision + 1,
            )
        } else {
            null
        }

        is SessionEvent.SessionResumed -> if (
            event.epoch == cur.connectionEpoch &&
            cur.state == WatchSessionState.SESSION_PAUSED
        ) {
            cur.copy(
                state = WatchSessionState.NAVIGATING,
                navGate = gateFor(cur.nav),
                updatedMonoMs = event.monoMs,
                revision = cur.revision + 1,
            )
        } else {
            null
        }

        is SessionEvent.Arrived -> if (
            event.epoch == cur.connectionEpoch &&
            (cur.state == WatchSessionState.NAVIGATING || cur.state == WatchSessionState.SESSION_PAUSED)
        ) {
            cur.copy(
                state = WatchSessionState.ARRIVED,
                navGate = NavGateState.AT_DESTINATION_GATE,
                updatedMonoMs = event.monoMs,
                revision = cur.revision + 1,
            )
        } else {
            null
        }

        is SessionEvent.StopRequested -> if (
            event.epoch == cur.connectionEpoch &&
            cur.state in STOPPABLE_STATES
        ) {
            cur.clearPiiOnEnd().copy(
                state = WatchSessionState.SESSION_ENDED,
                stoppedBy = event.stoppedBy,
                startedMonoMs = null,
                updatedMonoMs = event.monoMs,
                revision = cur.revision + 1,
            )
        } else {
            null
        }

        is SessionEvent.RerouteRequested -> if (
            event.epoch == cur.connectionEpoch &&
            cur.state == WatchSessionState.NAVIGATING &&
            cur.nav != null &&
            cur.navGate == null
        ) {
            cur.copy(
                navGate = NavGateState.REROUTE_IN_FLIGHT,
                updatedMonoMs = event.monoMs,
                revision = cur.revision + 1,
            )
        } else {
            null
        }

        is SessionEvent.RerouteCompleted -> if (
            event.epoch == cur.connectionEpoch &&
            cur.navGate == NavGateState.REROUTE_IN_FLIGHT
        ) {
            cur.copy(
                navGate = gateFor(cur.nav),
                updatedMonoMs = event.monoMs,
                revision = cur.revision + 1,
            )
        } else {
            null
        }

        is SessionEvent.Error -> if (event.epoch == cur.connectionEpoch) {
            cur.clearPiiOnEnd().copy(
                state = WatchSessionState.ERROR,
                startedMonoMs = null,
                updatedMonoMs = event.monoMs,
                revision = cur.revision + 1,
            )
        } else {
            null
        }
    }

    private fun gateFor(nav: CanonicalNavState?): NavGateState? {
        if (nav == null) return NavGateState.NO_ACTIVE_ROUTE
        val flags = nav.flags.toInt()
        return when {
            nav.maneuver == ManeuverCode.ARRIVED ||
                flags and NavStateFlags.ARRIVED.toInt() != 0 -> NavGateState.AT_DESTINATION_GATE
            flags and NavStateFlags.REROUTING.toInt() != 0 -> NavGateState.REROUTE_IN_FLIGHT
            flags and NavStateFlags.ACTIVE.toInt() == 0 -> NavGateState.NO_ACTIVE_ROUTE
            else -> null
        }
    }

    private companion object {
        val ACTIVE_NAV_STATES = setOf(
            WatchSessionState.SESSION_STARTED,
            WatchSessionState.NAVIGATING,
            WatchSessionState.SESSION_PAUSED,
        )
        val STOPPABLE_STATES = setOf(
            WatchSessionState.SESSION_STARTED,
            WatchSessionState.NAVIGATING,
            WatchSessionState.SESSION_PAUSED,
            WatchSessionState.ARRIVED,
        )
    }
}
