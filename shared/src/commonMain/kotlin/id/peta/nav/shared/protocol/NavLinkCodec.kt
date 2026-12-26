package id.peta.nav.shared.protocol

import id.peta.nav.shared.model.CanonicalNavState
import id.peta.nav.shared.model.HapticCode
import id.peta.nav.shared.model.ManeuverCode

object Crc16Ccitt {
    fun compute(data: ByteArray, length: Int = data.size): UShort {
        var crc = 0xFFFF
        for (i in 0 until length) {
            crc = crc xor ((data[i].toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) (crc shl 1) xor 0x1021 else crc shl 1
                crc = crc and 0xFFFF
            }
        }
        return crc.toUShort()
    }
}

object NavLinkOpcode {
    const val FULL_NAV: UByte = 0x01u
    const val DIST_TICK: UByte = 0x02u
    const val STATUS_EVENT: UByte = 0x03u
    const val PING_TEST: UByte = 0x04u
}

sealed interface NavLinkFrame {
    data class DistTick(
        val maneuver: ManeuverCode,
        val distToTurnMeters: UInt,
        val remainingDistMeters: UInt,
        val etaMinutes: UShort,
    ) : NavLinkFrame

    data class FullNav(
        val maneuver: ManeuverCode,
        val distToTurnMeters: UInt,
        val remainingDistMeters: UInt,
        val etaMinutes: UShort,
        val haptic: HapticCode,
        val flags: UByte,
        val streetName: String,
    ) : NavLinkFrame

    data class StatusEvent(
        val flags: UByte,
        val haptic: HapticCode,
    ) : NavLinkFrame

    data class PingTest(
        val nonce: UShort,
        val maneuver: ManeuverCode,
        val haptic: HapticCode,
    ) : NavLinkFrame
}

/**
 * NavLink Binary v1.1 codec (Little-Endian + CRC16-CCITT).
 * - FULL_NAV: 17..40B inner (2–3 chunks @ MTU 20B, UTF-8 code-point-safe streetName <= 23B).
 * - DIST_TICK: 14B inner (16B w/ 2B chunk hdr -> 1 Garmin MTU 20B packet).
 * - STATUS_EVENT: 5B inner (7B w/ 2B chunk hdr).
 * - PING_TEST: 7B inner (9B w/ 2B chunk hdr).
 */
object NavLinkCodec {
    const val PROTOCOL_VERSION: Int = 1
    const val MAX_STREET_BYTES: Int = 23
    const val STATUS_EVENT_SIZE: Int = 5
    const val PING_TEST_SIZE: Int = 7
    const val DIST_TICK_SIZE: Int = 14
    const val FULL_NAV_MIN_SIZE: Int = 17

    fun encodeDistTick(state: CanonicalNavState): ByteArray {
        val out = ByteArray(DIST_TICK_SIZE)
        out[0] = NavLinkOpcode.DIST_TICK.toByte()
        out[1] = state.maneuver.code.toByte()
        writeUIntLE(out, 2, state.distToTurnMeters)
        writeUIntLE(out, 6, state.remainingDistMeters)
        writeUShortLE(out, 10, state.etaMinutes)
        writeUShortLE(out, 12, Crc16Ccitt.compute(out, 12))
        return out
    }

    fun encodeFullNav(state: CanonicalNavState): ByteArray {
        val streetBytes = truncateUtf8Safe(sanitizeStreet(state.streetName), MAX_STREET_BYTES)
        val out = ByteArray(FULL_NAV_MIN_SIZE + streetBytes.size)
        out[0] = NavLinkOpcode.FULL_NAV.toByte()
        out[1] = state.maneuver.code.toByte()
        writeUIntLE(out, 2, state.distToTurnMeters)
        writeUIntLE(out, 6, state.remainingDistMeters)
        writeUShortLE(out, 10, state.etaMinutes)
        out[12] = state.haptic.code.toByte()
        out[13] = state.flags.toByte()
        out[14] = streetBytes.size.toByte()
        streetBytes.copyInto(out, destinationOffset = 15)
        val crcOffset = 15 + streetBytes.size
        writeUShortLE(out, crcOffset, Crc16Ccitt.compute(out, crcOffset))
        return out
    }

    fun encodeStatusEvent(flags: UByte, haptic: HapticCode = HapticCode.NONE): ByteArray {
        val out = ByteArray(STATUS_EVENT_SIZE)
        out[0] = NavLinkOpcode.STATUS_EVENT.toByte()
        out[1] = flags.toByte()
        out[2] = haptic.code.toByte()
        writeUShortLE(out, 3, Crc16Ccitt.compute(out, 3))
        return out
    }

    fun encodePingTest(nonce: UShort, maneuver: ManeuverCode, haptic: HapticCode): ByteArray {
        val out = ByteArray(PING_TEST_SIZE)
        out[0] = NavLinkOpcode.PING_TEST.toByte()
        writeUShortLE(out, 1, nonce)
        out[3] = maneuver.code.toByte()
        out[4] = haptic.code.toByte()
        writeUShortLE(out, 5, Crc16Ccitt.compute(out, 5))
        return out
    }

    fun decode(bytes: ByteArray): NavLinkFrame? {
        if (bytes.size < STATUS_EVENT_SIZE) return null
        val crcOffset = bytes.size - 2
        val expectedCrc = readUShortLE(bytes, crcOffset)
        if (Crc16Ccitt.compute(bytes, crcOffset) != expectedCrc) return null

        return when (bytes[0].toUByte()) {
            NavLinkOpcode.DIST_TICK -> {
                if (bytes.size != DIST_TICK_SIZE) return null
                NavLinkFrame.DistTick(
                    maneuver = ManeuverCode.fromCode(bytes[1].toUByte()),
                    distToTurnMeters = readUIntLE(bytes, 2),
                    remainingDistMeters = readUIntLE(bytes, 6),
                    etaMinutes = readUShortLE(bytes, 10),
                )
            }
            NavLinkOpcode.FULL_NAV -> {
                if (bytes.size < FULL_NAV_MIN_SIZE) return null
                val streetLen = bytes[14].toInt() and 0xFF
                if (streetLen > MAX_STREET_BYTES || bytes.size != FULL_NAV_MIN_SIZE + streetLen) return null
                val street = bytes.copyOfRange(15, 15 + streetLen).decodeToString()
                NavLinkFrame.FullNav(
                    maneuver = ManeuverCode.fromCode(bytes[1].toUByte()),
                    distToTurnMeters = readUIntLE(bytes, 2),
                    remainingDistMeters = readUIntLE(bytes, 6),
                    etaMinutes = readUShortLE(bytes, 10),
                    haptic = HapticCode.fromCode(bytes[12].toUByte()),
                    flags = bytes[13].toUByte(),
                    streetName = street,
                )
            }
            NavLinkOpcode.STATUS_EVENT -> {
                if (bytes.size != STATUS_EVENT_SIZE) return null
                NavLinkFrame.StatusEvent(
                    flags = bytes[1].toUByte(),
                    haptic = HapticCode.fromCode(bytes[2].toUByte()),
                )
            }
            NavLinkOpcode.PING_TEST -> {
                if (bytes.size != PING_TEST_SIZE) return null
                NavLinkFrame.PingTest(
                    nonce = readUShortLE(bytes, 1),
                    maneuver = ManeuverCode.fromCode(bytes[3].toUByte()),
                    haptic = HapticCode.fromCode(bytes[4].toUByte()),
                )
            }
            else -> null
        }
    }

    internal fun truncateUtf8Safe(input: String, maxBytes: Int): ByteArray {
        val sb = StringBuilder()
        var usedBytes = 0
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            val codePointStr = if (ch.isHighSurrogate() && i + 1 < input.length && input[i + 1].isLowSurrogate()) {
                i++
                "$ch${input[i]}"
            } else {
                ch.toString()
            }
            val size = codePointStr.encodeToByteArray().size
            if (usedBytes + size > maxBytes) break
            sb.append(codePointStr)
            usedBytes += size
            i++
        }
        return sb.toString().encodeToByteArray()
    }

    private fun sanitizeStreet(raw: String): String =
        raw.filter { it >= ' ' && it != '\u007F' }.trim()

    private fun writeUShortLE(target: ByteArray, offset: Int, value: UShort) {
        val v = value.toInt()
        target[offset] = (v and 0xFF).toByte()
        target[offset + 1] = ((v ushr 8) and 0xFF).toByte()
    }

    private fun readUShortLE(source: ByteArray, offset: Int): UShort {
        val lo = source[offset].toInt() and 0xFF
        val hi = source[offset + 1].toInt() and 0xFF
        return ((hi shl 8) or lo).toUShort()
    }

    private fun writeUIntLE(target: ByteArray, offset: Int, value: UInt) {
        val v = value.toLong()
        target[offset] = (v and 0xFF).toByte()
        target[offset + 1] = ((v ushr 8) and 0xFF).toByte()
        target[offset + 2] = ((v ushr 16) and 0xFF).toByte()
        target[offset + 3] = ((v ushr 24) and 0xFF).toByte()
    }

    private fun readUIntLE(source: ByteArray, offset: Int): UInt {
        val b0 = source[offset].toLong() and 0xFF
        val b1 = (source[offset + 1].toLong() and 0xFF) shl 8
        val b2 = (source[offset + 2].toLong() and 0xFF) shl 16
        val b3 = (source[offset + 3].toLong() and 0xFF) shl 24
        return (b0 or b1 or b2 or b3).toUInt()
    }
}

/**
 * 2-byte BLE chunk header for narrow MTU transports (e.g. Garmin MTU 20B -> 18B payload/chunk).
 * Byte 0: [ver:2][frameType:2][msgId:4], Byte 1: [chunkIdx:4][totalChunks:4]
 */
object NavLinkChunker {
    const val CHUNK_HEADER_SIZE: Int = 2
    const val DEFAULT_MTU: Int = 20
    private const val MAX_CHUNKS = 15

    fun chunk(innerFrame: ByteArray, msgId: Int, mtu: Int = DEFAULT_MTU): List<ByteArray> {
        val maxPayload = mtu - CHUNK_HEADER_SIZE
        require(maxPayload > 0) { "MTU must be > $CHUNK_HEADER_SIZE" }
        val totalChunks = (innerFrame.size + maxPayload - 1) / maxPayload
        require(totalChunks in 1..MAX_CHUNKS) { "Frame requires $totalChunks chunks (max $MAX_CHUNKS)" }

        val maskedMsgId = msgId and 0x0F
        return List(totalChunks) { idx ->
            val start = idx * maxPayload
            val end = minOf(start + maxPayload, innerFrame.size)
            val frameType = when {
                totalChunks == 1 -> 0b00
                idx == 0 -> 0b01
                idx == totalChunks - 1 -> 0b11
                else -> 0b10
            }
            val out = ByteArray(CHUNK_HEADER_SIZE + (end - start))
            out[0] = ((NavLinkCodec.PROTOCOL_VERSION shl 6) or (frameType shl 4) or maskedMsgId).toByte()
            out[1] = ((idx shl 4) or totalChunks).toByte()
            innerFrame.copyInto(out, destinationOffset = CHUNK_HEADER_SIZE, startIndex = start, endIndex = end)
            out
        }
    }
}

/**
 * Latest-wins single-slot reassembler: a new msgId immediately discards any stale incomplete buffer.
 */
class NavLinkReassembler(private val timeoutMs: Long = 1_500L) {
    private var activeMsgId: Int = -1
    private var totalChunks: Int = 0
    private var receivedMask: Int = 0
    private var startedAtMs: Long = 0L
    private var chunks: Array<ByteArray?> = emptyArray()

    fun accept(packet: ByteArray, nowMonoMs: Long): ByteArray? {
        if (packet.size < NavLinkChunker.CHUNK_HEADER_SIZE) return null
        val b0 = packet[0].toInt() and 0xFF
        val b1 = packet[1].toInt() and 0xFF
        val ver = (b0 ushr 6) and 0x03
        if (ver != NavLinkCodec.PROTOCOL_VERSION) return null

        val msgId = b0 and 0x0F
        val idx = (b1 ushr 4) and 0x0F
        val total = b1 and 0x0F
        if (total == 0 || idx >= total) return null

        if (activeMsgId != -1 && nowMonoMs - startedAtMs > timeoutMs) {
            reset()
        }

        if (msgId != activeMsgId || total != totalChunks) {
            activeMsgId = msgId
            totalChunks = total
            receivedMask = 0
            startedAtMs = nowMonoMs
            chunks = arrayOfNulls(total)
        }

        chunks[idx] = packet.copyOfRange(NavLinkChunker.CHUNK_HEADER_SIZE, packet.size)
        receivedMask = receivedMask or (1 shl idx)

        val expectedMask = (1 shl total) - 1
        if (receivedMask != expectedMask) return null

        val totalSize = chunks.sumOf { it?.size ?: 0 }
        val result = ByteArray(totalSize)
        var offset = 0
        for (part in chunks) {
            val bytes = part ?: return null
            bytes.copyInto(result, destinationOffset = offset)
            offset += bytes.size
        }
        reset()
        return result
    }

    private fun reset() {
        activeMsgId = -1
        totalChunks = 0
        receivedMask = 0
        startedAtMs = 0L
        chunks = emptyArray()
    }
}
