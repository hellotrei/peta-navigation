package id.peta.nav.shared

import id.peta.nav.shared.engine.DeltaThrottler
import id.peta.nav.shared.engine.EmitDecision
import id.peta.nav.shared.engine.HapticPolicyEngine
import id.peta.nav.shared.model.CanonicalNavState
import id.peta.nav.shared.model.HapticCode
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.NavStateFlags
import kotlin.test.Test
import kotlin.test.assertEquals

class DeltaThrottlerTest {

    private fun state(dist: UInt, tMs: Long, maneuver: ManeuverCode = ManeuverCode.TURN_LEFT) = CanonicalNavState(
        sessionId = 1u,
        seq = 0u,
        maneuver = maneuver,
        distToTurnMeters = dist,
        remainingDistMeters = 2_000u,
        etaMinutes = 8u,
        streetName = "Jl. Gatot Subroto",
        haptic = HapticCode.NONE,
        flags = NavStateFlags.ACTIVE,
        monoTimestampMs = tMs,
    )

    @Test
    fun `adaptive distance thresholds and heartbeat`() {
        val throttler = DeltaThrottler(heartbeatIntervalMs = 30_000L)
        assertEquals(EmitDecision.FULL_NAV, throttler.evaluate(state(650u, 0L)))
        assertEquals(EmitDecision.SKIP, throttler.evaluate(state(580u, 2_000L)))
        assertEquals(EmitDecision.DIST_TICK, throttler.evaluate(state(540u, 4_000L)))
        assertEquals(EmitDecision.SKIP, throttler.evaluate(state(510u, 5_000L)))
        assertEquals(EmitDecision.HEARTBEAT, throttler.evaluate(state(510u, 35_000L)))
        assertEquals(EmitDecision.SKIP, throttler.evaluate(state(470u, 36_000L)))
        assertEquals(EmitDecision.DIST_TICK, throttler.evaluate(state(450u, 37_000L)))
        assertEquals(EmitDecision.DIST_TICK, throttler.evaluate(state(140u, 38_000L)))
        assertEquals(EmitDecision.SKIP, throttler.evaluate(state(135u, 39_000L)))
        assertEquals(EmitDecision.DIST_TICK, throttler.evaluate(state(128u, 40_000L)))
    }

    @Test
    fun `haptic hysteresis ignores GPS jitter`() {
        val policy = HapticPolicyEngine()
        assertEquals(HapticCode.LEFT, policy.evaluate(state(148u, 1_000L)))
        assertEquals(HapticCode.NONE, policy.evaluate(state(152u, 2_000L)))
        assertEquals(HapticCode.NONE, policy.evaluate(state(145u, 3_000L)))
        assertEquals(HapticCode.LEFT, policy.evaluate(state(39u, 4_000L)))
        assertEquals(HapticCode.NONE, policy.evaluate(state(42u, 5_000L)))
        assertEquals(HapticCode.NONE, policy.evaluate(state(38u, 6_000L)))
    }
}
