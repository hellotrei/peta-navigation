package id.peta.nav.shared.engine

import id.peta.nav.shared.model.CanonicalNavState
import id.peta.nav.shared.model.HapticCode
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.NavStateFlags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WatchSessionStateMachineTest {

    private fun nav(
        monoMs: Long,
        maneuver: ManeuverCode = ManeuverCode.TURN_LEFT,
        flags: UByte = NavStateFlags.ACTIVE,
        street: String = "Jl. Jend. Sudirman",
        dist: UInt = 240u,
    ) = CanonicalNavState(
        sessionId = 7u,
        seq = 1u,
        maneuver = maneuver,
        distToTurnMeters = dist,
        remainingDistMeters = 1_800u,
        etaMinutes = 6u,
        streetName = street,
        haptic = HapticCode.LEFT,
        flags = flags,
        monoTimestampMs = monoMs,
    )

    private fun ready(machine: WatchSessionStateMachine, epoch: Int = 1, monoMs: Long = 1_000L) {
        machine.dispatch(SessionEvent.TransportConnected(monoMs))
        machine.dispatch(SessionEvent.HandshakeAck(epoch, monoMs + 100L))
    }

    private fun navigating(machine: WatchSessionStateMachine, epoch: Int = 1, monoMs: Long = 2_000L) {
        machine.dispatch(SessionEvent.TransportConnected(monoMs - 1_000L))
        machine.dispatch(SessionEvent.HandshakeAck(epoch, monoMs - 500L))
        machine.dispatch(SessionEvent.SessionStarted(epoch, monoMs))
        machine.dispatch(SessionEvent.NavigationUpdated(epoch, nav(monoMs + 100L)))
    }

    @Test
    fun `full happy path visits every lifecycle state`() {
        val machine = WatchSessionStateMachine()
        assertEquals(WatchSessionState.DISCONNECTED, machine.current().state)

        machine.dispatch(SessionEvent.TransportConnected(1_000L))
        assertEquals(WatchSessionState.HANDSHAKING, machine.current().state)
        assertEquals(1, machine.current().connectionEpoch)

        machine.dispatch(SessionEvent.HandshakeAck(1, 1_100L))
        assertEquals(WatchSessionState.READY, machine.current().state)

        machine.dispatch(SessionEvent.SessionStarted(1, 2_000L))
        assertEquals(WatchSessionState.SESSION_STARTED, machine.current().state)
        assertEquals(NavGateState.NO_ACTIVE_ROUTE, machine.current().navGate)
        assertEquals(2_000L, machine.current().startedMonoMs)

        machine.dispatch(SessionEvent.NavigationUpdated(1, nav(2_100L)))
        assertEquals(WatchSessionState.NAVIGATING, machine.current().state)
        assertNull(machine.current().navGate)

        machine.dispatch(SessionEvent.SessionPaused(1, 3_000L))
        assertEquals(WatchSessionState.SESSION_PAUSED, machine.current().state)
        assertEquals(NavGateState.NOT_NAVIGATING, machine.current().navGate)

        machine.dispatch(SessionEvent.SessionResumed(1, 4_000L))
        assertEquals(WatchSessionState.NAVIGATING, machine.current().state)
        assertNull(machine.current().navGate)

        machine.dispatch(SessionEvent.Arrived(1, 5_000L))
        assertEquals(WatchSessionState.ARRIVED, machine.current().state)
        assertEquals(NavGateState.AT_DESTINATION_GATE, machine.current().navGate)

        machine.dispatch(SessionEvent.StopRequested(1, StoppedBy.ARRIVED, 5_100L))
        assertEquals(WatchSessionState.SESSION_ENDED, machine.current().state)
        assertEquals(StoppedBy.ARRIVED, machine.current().stoppedBy)
    }

    @Test
    fun `reconnect increments connectionEpoch and resets to handshaking`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)
        val epochBefore = machine.current().connectionEpoch

        machine.dispatch(SessionEvent.TransportConnected(9_000L))
        assertEquals(epochBefore + 1, machine.current().connectionEpoch)
        assertEquals(WatchSessionState.HANDSHAKING, machine.current().state)
    }

    @Test
    fun `stale epoch handshake and session events are dropped`() {
        val machine = WatchSessionStateMachine()
        ready(machine)
        machine.dispatch(SessionEvent.TransportConnected(5_000L)) // epoch -> 2
        val before = machine.current()

        val afterStaleHandshake = machine.dispatch(SessionEvent.HandshakeAck(1, 5_100L))
        assertEquals(before, afterStaleHandshake)
        assertEquals(WatchSessionState.HANDSHAKING, afterStaleHandshake.state)

        val afterStaleStart = machine.dispatch(SessionEvent.SessionStarted(1, 5_200L))
        assertEquals(before, afterStaleStart)
        assertEquals(2, afterStaleStart.connectionEpoch)
    }

    @Test
    fun `stale epoch navigation update does not mutate snapshot`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)
        val before = machine.current()

        val result = machine.dispatch(
            SessionEvent.NavigationUpdated(99, nav(3_000L, street = "Jl. Lapangan Banteng")),
        )
        assertEquals(before, result)
        assertEquals(before.revision, result.revision)
        assertEquals("Jl. Jend. Sudirman", result.nav?.streetName)
    }

    @Test
    fun `stale epoch stop request cannot end active session`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)

        machine.dispatch(SessionEvent.StopRequested(0, StoppedBy.WATCH, 3_000L))
        assertEquals(WatchSessionState.NAVIGATING, machine.current().state)
        assertNotNull(machine.current().nav)
    }

    @Test
    fun `reroute request sets in-flight gate and blocks duplicates`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)

        val first = machine.dispatch(SessionEvent.RerouteRequested(1, 3_000L))
        assertEquals(NavGateState.REROUTE_IN_FLIGHT, first.navGate)
        val firstRevision = first.revision

        val duplicate = machine.dispatch(SessionEvent.RerouteRequested(1, 3_100L))
        assertEquals(firstRevision, duplicate.revision)
        assertEquals(NavGateState.REROUTE_IN_FLIGHT, duplicate.navGate)

        val completed = machine.dispatch(SessionEvent.RerouteCompleted(1, 3_500L))
        assertNull(completed.navGate)
    }

    @Test
    fun `arrived state uses destination gate and rejects late reroute`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)
        machine.dispatch(SessionEvent.Arrived(1, 4_000L))
        val before = machine.current()

        val result = machine.dispatch(SessionEvent.RerouteRequested(1, 4_100L))
        assertEquals(before, result)
        assertEquals(NavGateState.AT_DESTINATION_GATE, result.navGate)
    }

    @Test
    fun `canonical arrived flag maps to destination gate`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)
        val arrivedFlags = (NavStateFlags.ACTIVE.toInt() or NavStateFlags.ARRIVED.toInt()).toUByte()

        val result = machine.dispatch(
            SessionEvent.NavigationUpdated(
                1,
                nav(3_000L, maneuver = ManeuverCode.ARRIVED, flags = arrivedFlags, dist = 0u),
            ),
        )
        assertEquals(WatchSessionState.NAVIGATING, result.state)
        assertEquals(NavGateState.AT_DESTINATION_GATE, result.navGate)
        assertEquals(result, machine.dispatch(SessionEvent.RerouteRequested(1, 3_100L)))
    }

    @Test
    fun `canonical rerouting flag maps to in-flight gate`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)
        val reroutingFlags = (NavStateFlags.ACTIVE.toInt() or NavStateFlags.REROUTING.toInt()).toUByte()

        val result = machine.dispatch(
            SessionEvent.NavigationUpdated(1, nav(3_000L, flags = reroutingFlags)),
        )
        assertEquals(NavGateState.REROUTE_IN_FLIGHT, result.navGate)
    }

    @Test
    fun `stop from phone clears streetName and evicts nav from RAM`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)
        assertEquals("Jl. Jend. Sudirman", machine.current().nav?.streetName)

        val ended = machine.dispatch(SessionEvent.StopRequested(1, StoppedBy.PHONE, 4_000L))
        assertEquals(WatchSessionState.SESSION_ENDED, ended.state)
        assertEquals(StoppedBy.PHONE, ended.stoppedBy)
        assertNull(ended.nav)
        assertNull(ended.startedMonoMs)
        assertEquals(NavGateState.NOT_NAVIGATING, ended.navGate)
    }

    @Test
    fun `stop from watch clears streetName and evicts nav from RAM`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)

        val ended = machine.dispatch(SessionEvent.StopRequested(1, StoppedBy.WATCH, 4_200L))
        assertEquals(WatchSessionState.SESSION_ENDED, ended.state)
        assertEquals(StoppedBy.WATCH, ended.stoppedBy)
        assertNull(ended.nav)
        assertTrue(ended.clearPiiOnEnd().nav == null)
    }

    @Test
    fun `out of order navigation timestamp is dropped`() {
        val machine = WatchSessionStateMachine()
        navigating(machine, monoMs = 2_000L)
        val before = machine.current()

        val stale = machine.dispatch(SessionEvent.NavigationUpdated(1, nav(1_900L, street = "Jl. Thamrin")))
        assertEquals(before, stale)
        assertEquals("Jl. Jend. Sudirman", stale.nav?.streetName)
    }

    @Test
    fun `paused session rejects reroute and resume restores gate`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)
        machine.dispatch(SessionEvent.SessionPaused(1, 3_000L))
        val paused = machine.current()

        val rejected = machine.dispatch(SessionEvent.RerouteRequested(1, 3_100L))
        assertEquals(paused, rejected)
        assertEquals(NavGateState.NOT_NAVIGATING, rejected.navGate)

        val resumed = machine.dispatch(SessionEvent.SessionResumed(1, 3_500L))
        assertEquals(WatchSessionState.NAVIGATING, resumed.state)
        assertNull(resumed.navGate)
    }

    @Test
    fun `error state evicts PII and ends navigation`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)

        val errored = machine.dispatch(SessionEvent.Error(1, 5_000L))
        assertEquals(WatchSessionState.ERROR, errored.state)
        assertNull(errored.nav)
        assertEquals(NavGateState.NOT_NAVIGATING, errored.navGate)
    }

    @Test
    fun `disconnect resets state and new session can restart after end`() {
        val machine = WatchSessionStateMachine()
        navigating(machine)
        machine.dispatch(SessionEvent.Disconnected(6_000L))
        assertEquals(WatchSessionState.DISCONNECTED, machine.current().state)

        machine.dispatch(SessionEvent.StopRequested(1, StoppedBy.PHONE, 6_100L))
        assertEquals(WatchSessionState.DISCONNECTED, machine.current().state)

        ready(machine, epoch = 2, monoMs = 7_000L)
        machine.dispatch(SessionEvent.SessionStarted(2, 7_500L))
        machine.dispatch(SessionEvent.StopRequested(2, StoppedBy.SOURCE_ENDED, 8_000L))
        assertEquals(StoppedBy.SOURCE_ENDED, machine.current().stoppedBy)

        val restart = machine.dispatch(SessionEvent.SessionStarted(2, 9_000L))
        assertEquals(WatchSessionState.SESSION_STARTED, restart.state)
        assertNull(restart.stoppedBy)
        assertEquals(NavGateState.NO_ACTIVE_ROUTE, restart.navGate)
    }
}
