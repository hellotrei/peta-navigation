package id.peta.nav.shared

import id.peta.nav.shared.model.CanonicalNavState
import id.peta.nav.shared.model.HapticCode
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.NavStateFlags
import id.peta.nav.shared.protocol.NavLinkChunker
import id.peta.nav.shared.protocol.NavLinkCodec
import id.peta.nav.shared.protocol.NavLinkFrame
import id.peta.nav.shared.protocol.NavLinkReassembler
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavLinkCodecTest {

    private fun sampleState(
        distToTurn: UInt = 150u,
        streetName: String = "Jl. Sudirman",
    ) = CanonicalNavState(
        sessionId = 1u,
        seq = 7u,
        maneuver = ManeuverCode.TURN_LEFT,
        distToTurnMeters = distToTurn,
        remainingDistMeters = 4_200u,
        etaMinutes = 12u,
        streetName = streetName,
        haptic = HapticCode.LEFT,
        flags = NavStateFlags.ACTIVE,
        monoTimestampMs = 1_000L,
    )

    @Test
    fun `dist tick fits single Garmin MTU 20B packet`() {
        val inner = NavLinkCodec.encodeDistTick(sampleState(distToTurn = 120_000u))
        assertEquals(14, inner.size)

        val chunks = NavLinkChunker.chunk(inner, msgId = 3, mtu = 20)
        assertEquals(1, chunks.size)
        assertTrue(chunks[0].size <= 20)

        val decoded = assertIs<NavLinkFrame.DistTick>(NavLinkCodec.decode(inner))
        assertEquals(ManeuverCode.TURN_LEFT, decoded.maneuver)
        assertEquals(120_000u, decoded.distToTurnMeters)
        assertEquals(4_200u, decoded.remainingDistMeters)
        assertEquals(12u.toUShort(), decoded.etaMinutes)
    }

    @Test
    fun `full nav round trips across MTU 20B chunks`() {
        val inner = NavLinkCodec.encodeFullNav(sampleState(streetName = "Jl. Jenderal Sudirman No. 99"))
        val chunks = NavLinkChunker.chunk(inner, msgId = 5, mtu = 20)
        assertTrue(chunks.size in 2..3)

        val reassembler = NavLinkReassembler()
        var assembled: ByteArray? = null
        chunks.forEachIndexed { idx, packet ->
            assembled = reassembler.accept(packet, nowMonoMs = 100L + idx * 10L)
        }
        assertNotNull(assembled)

        val decoded = assertIs<NavLinkFrame.FullNav>(NavLinkCodec.decode(assembled))
        assertEquals(HapticCode.LEFT, decoded.haptic)
        assertEquals(NavStateFlags.ACTIVE, decoded.flags)
        assertTrue(decoded.streetName.encodeToByteArray().size <= NavLinkCodec.MAX_STREET_BYTES)
    }

    @Test
    fun `corrupted CRC returns null`() {
        val inner = NavLinkCodec.encodeDistTick(sampleState())
        inner[3] = (inner[3].toInt() xor 0xFF).toByte()
        assertNull(NavLinkCodec.decode(inner))
    }

    @Test
    fun `new msgId discards stale incomplete frame`() {
        val frameA = NavLinkChunker.chunk(NavLinkCodec.encodeFullNav(sampleState(streetName = "Jalan Panjang Pertama Sekali")), msgId = 1, mtu = 20)
        val frameB = NavLinkChunker.chunk(NavLinkCodec.encodeDistTick(sampleState(distToTurn = 80u)), msgId = 2, mtu = 20)
        val reassembler = NavLinkReassembler()

        assertNull(reassembler.accept(frameA[0], nowMonoMs = 0L))
        val completed = reassembler.accept(frameB[0], nowMonoMs = 50L)
        assertNotNull(completed)
        val decoded = assertIs<NavLinkFrame.DistTick>(NavLinkCodec.decode(completed))
        assertEquals(80u, decoded.distToTurnMeters)
    }

    @Test
    fun `utf8 truncation never splits multi-byte code point`() {
        val multiByte = "Jalan 路路路路路路路路路"
        val inner = NavLinkCodec.encodeFullNav(sampleState(streetName = multiByte))
        val decoded = assertIs<NavLinkFrame.FullNav>(NavLinkCodec.decode(inner))
        assertTrue(decoded.streetName.encodeToByteArray().size <= NavLinkCodec.MAX_STREET_BYTES)
        assertTrue(decoded.streetName.all { it != '\uFFFD' })
    }

    @Test
    fun `status event and ping test round trip in single chunk`() {
        val statusBytes = NavLinkCodec.encodeStatusEvent(NavStateFlags.REROUTING, HapticCode.NONE)
        assertEquals(NavLinkCodec.STATUS_EVENT_SIZE, statusBytes.size)
        val statusChunks = NavLinkChunker.chunk(statusBytes, msgId = 13, mtu = 20)
        assertEquals(1, statusChunks.size)
        val status = assertIs<NavLinkFrame.StatusEvent>(NavLinkCodec.decode(statusBytes))
        assertEquals(NavStateFlags.REROUTING, status.flags)
        assertEquals(HapticCode.NONE, status.haptic)

        val pingBytes = NavLinkCodec.encodePingTest(nonce = 42u, maneuver = ManeuverCode.TURN_RIGHT, haptic = HapticCode.RIGHT)
        assertEquals(NavLinkCodec.PING_TEST_SIZE, pingBytes.size)
        val pingChunks = NavLinkChunker.chunk(pingBytes, msgId = 15, mtu = 20)
        assertEquals(1, pingChunks.size)
        val ping = assertIs<NavLinkFrame.PingTest>(NavLinkCodec.decode(pingBytes))
        assertEquals(42u.toUShort(), ping.nonce)
        assertEquals(ManeuverCode.TURN_RIGHT, ping.maneuver)
        assertEquals(HapticCode.RIGHT, ping.haptic)
    }

    @Test
    fun `short or unknown opcode frame returns null`() {
        assertNull(NavLinkCodec.decode(byteArrayOf(0x03, 0x01, 0x00, 0x00)))
        val unknown = byteArrayOf(0x7F, 0x00, 0x00, 0x00, 0x00)
        assertNull(NavLinkCodec.decode(unknown))
    }

    @Test
    fun `reassembler discards stale chunks after monotonic timeout`() {
        val chunks = NavLinkChunker.chunk(NavLinkCodec.encodeFullNav(sampleState(streetName = "Jl. Jenderal Sudirman 1")), msgId = 7, mtu = 20)
        assertEquals(3, chunks.size)
        val reassembler = NavLinkReassembler(timeoutMs = 1_500L)

        assertNull(reassembler.accept(chunks[0], nowMonoMs = 0L))
        assertNull(reassembler.accept(chunks[1], nowMonoMs = 200L))
        // Exceed 1500ms timeout before last chunk arrives -> must reset and stay incomplete
        assertNull(reassembler.accept(chunks[2], nowMonoMs = 2_000L))
    }
}
