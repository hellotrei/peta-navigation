package id.peta.nav.shared.engine

import id.peta.nav.shared.model.CanonicalNavState
import id.peta.nav.shared.model.HapticCode
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.NavStateFlags
import kotlin.math.abs

enum class EmitDecision {
    SKIP,
    FULL_NAV,
    DIST_TICK,
    HEARTBEAT,
}

/**
 * Pure monotonic-clock delta throttler to prevent BLE queue flooding and battery drain.
 */
class DeltaThrottler(
    private val heartbeatIntervalMs: Long = 30_000L,
) {
    private var lastEmitted: CanonicalNavState? = null

    fun evaluate(current: CanonicalNavState): EmitDecision {
        val prev = lastEmitted
        if (prev == null ||
            prev.sessionId != current.sessionId ||
            prev.maneuver != current.maneuver ||
            prev.streetName != current.streetName ||
            prev.flags != current.flags ||
            prev.haptic != current.haptic
        ) {
            lastEmitted = current
            return EmitDecision.FULL_NAV
        }

        val elapsed = current.monoTimestampMs - prev.monoTimestampMs
        val deltaMeters = abs(current.distToTurnMeters.toLong() - prev.distToTurnMeters.toLong())
        val thresholdMeters = when {
            current.distToTurnMeters > 500u -> 100L
            current.distToTurnMeters > 150u -> 50L
            else -> 10L
        }

        return when {
            deltaMeters >= thresholdMeters -> {
                lastEmitted = current
                EmitDecision.DIST_TICK
            }
            elapsed >= heartbeatIntervalMs -> {
                lastEmitted = current
                EmitDecision.HEARTBEAT
            }
            else -> EmitDecision.SKIP
        }
    }

    fun reset() {
        lastEmitted = null
    }
}

enum class HapticStage {
    PRE_WARN_150M,
    FINAL_40M,
    ARRIVED_25M,
}

/**
 * Prevents repeated vibration caused by GPS bounce around turn trigger thresholds.
 */
class HapticPolicyEngine {
    private val triggered = mutableSetOf<Pair<Int, HapticStage>>()

    fun evaluate(state: CanonicalNavState): HapticCode {
        val maneuverKey = state.sessionId.toInt() * 31 + state.maneuver.code.toInt()
        val isArrived = (state.flags.toInt() and NavStateFlags.ARRIVED.toInt()) != 0 ||
            state.maneuver == ManeuverCode.ARRIVED

        if (isArrived && state.distToTurnMeters <= 25u) {
            return if (triggered.add(maneuverKey to HapticStage.ARRIVED_25M)) HapticCode.ARRIVED else HapticCode.NONE
        }

        val baseHaptic = when (state.maneuver) {
            ManeuverCode.SLIGHT_LEFT, ManeuverCode.TURN_LEFT, ManeuverCode.SHARP_LEFT -> HapticCode.LEFT
            ManeuverCode.SLIGHT_RIGHT, ManeuverCode.TURN_RIGHT, ManeuverCode.SHARP_RIGHT -> HapticCode.RIGHT
            ManeuverCode.UTURN_LEFT, ManeuverCode.UTURN_RIGHT,
            ManeuverCode.ROUNDABOUT_EXIT_1, ManeuverCode.ROUNDABOUT_EXIT_2,
            ManeuverCode.ROUNDABOUT_EXIT_3, ManeuverCode.ROUNDABOUT_EXIT_4,
            -> HapticCode.UTURN
            else -> HapticCode.NONE
        }
        if (baseHaptic == HapticCode.NONE) return HapticCode.NONE

        val stage = when {
            state.distToTurnMeters <= 40u -> HapticStage.FINAL_40M
            state.distToTurnMeters <= 150u -> HapticStage.PRE_WARN_150M
            else -> return HapticCode.NONE
        }

        return if (triggered.add(maneuverKey to stage)) baseHaptic else HapticCode.NONE
    }

    fun reset() {
        triggered.clear()
    }
}
