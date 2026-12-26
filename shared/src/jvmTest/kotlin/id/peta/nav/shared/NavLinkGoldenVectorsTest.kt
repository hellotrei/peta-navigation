package id.peta.nav.shared

import id.peta.nav.shared.model.CanonicalNavState
import id.peta.nav.shared.model.HapticCode
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.NavStateFlags
import id.peta.nav.shared.protocol.NavLinkChunker
import id.peta.nav.shared.protocol.NavLinkCodec
import id.peta.nav.shared.protocol.NavLinkReassembler
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class NavLinkGoldenVectorsTest {

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    @Test
    fun `codec and chunker match cross-language golden vectors byte-for-byte`() {
        val stream = javaClass.getResourceAsStream("/navlink_golden_vectors.json")
        assertNotNull(stream, "Missing /navlink_golden_vectors.json")
        val vectors = Json.parseToJsonElement(stream.bufferedReader().use { it.readText() }).jsonArray

        vectors.forEach { elem ->
            val obj = elem.jsonObject
            val name = obj["name"]!!.jsonPrimitive.content
            val kind = obj["kind"]!!.jsonPrimitive.content
            val msgId = obj["msgId"]!!.jsonPrimitive.int
            val state = CanonicalNavState(
                sessionId = 1u,
                seq = 0u,
                maneuver = ManeuverCode.valueOf(obj["maneuver"]!!.jsonPrimitive.content),
                distToTurnMeters = obj["distToTurnMeters"]!!.jsonPrimitive.int.toUInt(),
                remainingDistMeters = obj["remainingDistMeters"]!!.jsonPrimitive.int.toUInt(),
                etaMinutes = obj["etaMinutes"]!!.jsonPrimitive.int.toUShort(),
                streetName = obj["streetName"]?.jsonPrimitive?.content ?: "",
                haptic = HapticCode.valueOf(obj["haptic"]?.jsonPrimitive?.content ?: "NONE"),
                flags = (obj["flags"]?.jsonPrimitive?.int ?: NavStateFlags.ACTIVE.toInt()).toUByte(),
                monoTimestampMs = 0L,
            )

            val inner = when (kind) {
                "DIST_TICK" -> NavLinkCodec.encodeDistTick(state)
                "FULL_NAV" -> NavLinkCodec.encodeFullNav(state)
                else -> error("Unknown vector kind: $kind")
            }

            assertEquals(obj["expectedInnerHex"]!!.jsonPrimitive.content, inner.toHex(), "inner mismatch: $name")

            val chunks = NavLinkChunker.chunk(inner, msgId = msgId, mtu = 20)
            val expectedChunks = obj["expectedChunksHex"]!!.jsonArray.map { it.jsonPrimitive.content }
            assertEquals(expectedChunks, chunks.map { it.toHex() }, "chunks mismatch: $name")

            val reassembler = NavLinkReassembler()
            var assembled: ByteArray? = null
            chunks.forEachIndexed { idx, chunk -> assembled = reassembler.accept(chunk, nowMonoMs = idx * 10L) }
            assertNotNull(assembled, "reassembly failed: $name")
            assertEquals(inner.toHex(), assembled.toHex(), "reassembled mismatch: $name")
        }
    }
}
