package id.peta.nav.shared.model

enum class ManeuverCode(val code: UByte) {
    UNKNOWN(0x00u),
    STRAIGHT(0x01u),
    SLIGHT_LEFT(0x02u),
    TURN_LEFT(0x03u),
    SHARP_LEFT(0x04u),
    SLIGHT_RIGHT(0x05u),
    TURN_RIGHT(0x06u),
    SHARP_RIGHT(0x07u),
    UTURN_LEFT(0x08u),
    UTURN_RIGHT(0x09u),
    ROUNDABOUT_EXIT_1(0x0Au),
    ROUNDABOUT_EXIT_2(0x0Bu),
    ROUNDABOUT_EXIT_3(0x0Cu),
    ROUNDABOUT_EXIT_4(0x0Du),
    MERGE(0x0Eu),
    FERRY(0x0Fu),
    ARRIVED(0x10u);

    companion object {
        private val byCode = entries.associateBy { it.code }
        fun fromCode(code: UByte): ManeuverCode = byCode[code] ?: UNKNOWN
    }
}

enum class HapticCode(val code: UByte) {
    NONE(0x00u),
    LEFT(0x01u),
    RIGHT(0x02u),
    UTURN(0x03u),
    ARRIVED(0x04u);

    companion object {
        private val byCode = entries.associateBy { it.code }
        fun fromCode(code: UByte): HapticCode = byCode[code] ?: NONE
    }
}

object NavStateFlags {
    const val ACTIVE: UByte = 0x01u
    const val REROUTING: UByte = 0x02u
    const val ARRIVED: UByte = 0x04u
    const val NAV_ENDED: UByte = 0x08u
    const val PING_TEST: UByte = 0x10u
}

/**
 * Strict RAM-only canonical navigation state shared by Android Mirroring and iOS Ferrostar.
 * Never persist or log streetName or session details to disk/analytics.
 */
data class CanonicalNavState(
    val sessionId: UShort,
    val seq: UByte,
    val maneuver: ManeuverCode,
    val distToTurnMeters: UInt,
    val remainingDistMeters: UInt,
    val etaMinutes: UShort,
    val streetName: String,
    val haptic: HapticCode,
    val flags: UByte,
    val monoTimestampMs: Long,
)

enum class WatchBrand {
    WEAR_OS,
    GARMIN,
    HUAWEI,
    AMAZFIT,
    APPLE_WATCH,
    UNIVERSAL_REPOSTER,
}

enum class EntitlementTier {
    FREE,
    ANDROID_PASS,
    PRO_MONTHLY,
    PRO_YEARLY,
}

data class PairedDevice(
    val id: String,
    val brand: WatchBrand,
    val displayName: String,
    val negotiatedMtu: Int,
    val watchAppVersion: String?,
)
