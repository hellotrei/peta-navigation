package id.peta.nav.shared.engine

import id.peta.nav.shared.model.ManeuverCode
import kotlinx.serialization.Serializable

@Serializable
enum class DistanceUnit(val toMetersFactor: Double) {
    METERS(1.0),
    KILOMETERS(1_000.0),
    FEET(0.3048),
    MILES(1_609.344),
}

@Serializable
enum class EtaKind {
    HOURS_MINUTES,
    HOURS_ONLY,
    MINUTES_ONLY,
}

@Serializable
data class DistanceRule(
    val pattern: String,
    val unit: DistanceUnit,
)

@Serializable
data class EtaRule(
    val pattern: String,
    val kind: EtaKind,
)

@Serializable
data class ManeuverKeywordRule(
    val maneuver: String,
    val keywords: List<String>,
)

@Serializable
data class ParserRuleset(
    val schemaVersion: Int,
    val rulesetVersion: Int,
    val minAppVersionCode: Int,
    val distancePatterns: List<DistanceRule>,
    val etaPatterns: List<EtaRule>,
    val maneuverKeywords: List<ManeuverKeywordRule>,
    val reroutingKeywords: List<String>,
    val arrivedKeywords: List<String>,
)

data class RulesetValidationError(val reason: String)

object RulesetValidator {
    const val SUPPORTED_SCHEMA_VERSION = 1
    const val MAX_PATTERN_LENGTH = 120

    private val nestedQuantifierRegex = Regex("""\([^)]*[+*][^)]*\)[+*{]""")
    private val lookbehindOrBackrefRegex = Regex("""\(\?<[=!]|\(\?<!|\\[1-9]""")
    private val validManeuverNames = ManeuverCode.entries.map { it.name }.toSet()

    fun validate(ruleset: ParserRuleset, appVersionCode: Int): RulesetValidationError? {
        if (ruleset.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            return RulesetValidationError("UNSUPPORTED_SCHEMA_${ruleset.schemaVersion}")
        }
        if (ruleset.rulesetVersion <= 0) {
            return RulesetValidationError("INVALID_RULESET_VERSION")
        }
        if (ruleset.minAppVersionCode > appVersionCode) {
            return RulesetValidationError("APP_VERSION_TOO_OLD")
        }
        if (ruleset.distancePatterns.isEmpty() || ruleset.etaPatterns.isEmpty()) {
            return RulesetValidationError("EMPTY_REQUIRED_PATTERNS")
        }
        ruleset.distancePatterns.forEach { rule ->
            checkPattern(rule.pattern)?.let { return it }
        }
        ruleset.etaPatterns.forEach { rule ->
            checkPattern(rule.pattern)?.let { return it }
        }
        ruleset.maneuverKeywords.forEach { rule ->
            if (rule.maneuver !in validManeuverNames) {
                return RulesetValidationError("UNKNOWN_MANEUVER_${rule.maneuver}")
            }
            if (rule.keywords.isEmpty()) {
                return RulesetValidationError("EMPTY_KEYWORDS_${rule.maneuver}")
            }
        }
        return null
    }

    internal fun checkPattern(pattern: String): RulesetValidationError? {
        if (pattern.isBlank() || pattern.length > MAX_PATTERN_LENGTH) {
            return RulesetValidationError("INVALID_PATTERN_LENGTH")
        }
        if (nestedQuantifierRegex.containsMatchIn(pattern)) {
            return RulesetValidationError("UNSAFE_NESTED_QUANTIFIER")
        }
        if (lookbehindOrBackrefRegex.containsMatchIn(pattern)) {
            return RulesetValidationError("UNSAFE_REGEX_FEATURE")
        }
        return null
    }
}

object BundledParserRuleset {
    fun default(): ParserRuleset = ParserRuleset(
        schemaVersion = RulesetValidator.SUPPORTED_SCHEMA_VERSION,
        rulesetVersion = 1,
        minAppVersionCode = 1,
        distancePatterns = listOf(
            DistanceRule("""(\d{1,4}(?:[.,]\d{1,2})?)\s*km\b""", DistanceUnit.KILOMETERS),
            DistanceRule("""(\d{1,4}(?:[.,]\d{1,2})?)\s*mi\b""", DistanceUnit.MILES),
            DistanceRule("""(\d{1,5})\s*ft\b""", DistanceUnit.FEET),
            DistanceRule("""(\d{1,5})\s*m\b""", DistanceUnit.METERS),
        ),
        etaPatterns = listOf(
            EtaRule("""(\d{1,2})\s*(?:jam|j|hrs?|h)\s+(\d{1,2})\s*(?:menit|mnt|mins?|m)\b""", EtaKind.HOURS_MINUTES),
            EtaRule("""(\d{1,2})\s*(?:jam|hrs?|h)\b""", EtaKind.HOURS_ONLY),
            EtaRule("""(\d{1,3})\s*(?:menit|mnt|mins?|m)\b""", EtaKind.MINUTES_ONLY),
        ),
        maneuverKeywords = listOf(
            ManeuverKeywordRule(
                maneuver = "ROUNDABOUT_EXIT_4",
                keywords = listOf("jalan keluar ke-4", "keluar ke-4", "4th exit"),
            ),
            ManeuverKeywordRule(
                maneuver = "ROUNDABOUT_EXIT_3",
                keywords = listOf("jalan keluar ke-3", "keluar ke-3", "3rd exit"),
            ),
            ManeuverKeywordRule(
                maneuver = "ROUNDABOUT_EXIT_2",
                keywords = listOf("jalan keluar ke-2", "keluar ke-2", "2nd exit"),
            ),
            ManeuverKeywordRule(
                maneuver = "ROUNDABOUT_EXIT_1",
                keywords = listOf("jalan keluar ke-1", "keluar ke-1", "1st exit"),
            ),
            ManeuverKeywordRule(
                maneuver = "UTURN_LEFT",
                keywords = listOf("putar balik ke kiri", "make a u-turn left", "u-turn left"),
            ),
            ManeuverKeywordRule(
                maneuver = "UTURN_RIGHT",
                keywords = listOf("putar balik ke kanan", "make a u-turn right", "u-turn right"),
            ),
            ManeuverKeywordRule(
                maneuver = "UTURN_LEFT",
                keywords = listOf("putar balik", "make a u-turn", "u-turn"),
            ),
            ManeuverKeywordRule(
                maneuver = "SHARP_LEFT",
                keywords = listOf("belok tajam ke kiri", "sharp left"),
            ),
            ManeuverKeywordRule(
                maneuver = "SHARP_RIGHT",
                keywords = listOf("belok tajam ke kanan", "sharp right"),
            ),
            ManeuverKeywordRule(
                maneuver = "SLIGHT_LEFT",
                keywords = listOf("agak ke kiri", "ambil lajur kiri", "tetap di kiri", "slight left", "keep left"),
            ),
            ManeuverKeywordRule(
                maneuver = "SLIGHT_RIGHT",
                keywords = listOf("agak ke kanan", "ambil lajur kanan", "tetap di kanan", "slight right", "keep right"),
            ),
            ManeuverKeywordRule(
                maneuver = "TURN_LEFT",
                keywords = listOf("belok kiri", "belok ke kiri", "turn left"),
            ),
            ManeuverKeywordRule(
                maneuver = "TURN_RIGHT",
                keywords = listOf("belok kanan", "belok ke kanan", "turn right"),
            ),
            ManeuverKeywordRule(
                maneuver = "MERGE",
                keywords = listOf("bergabung", "merge"),
            ),
            ManeuverKeywordRule(
                maneuver = "FERRY",
                keywords = listOf("naik feri", "take the ferry", "ferry"),
            ),
            ManeuverKeywordRule(
                maneuver = "STRAIGHT",
                keywords = listOf("terus lurus", "lurus terus", "lanjutkan lurus", "head ", "continue straight", "go straight"),
            ),
        ),
        reroutingKeywords = listOf("mencari ulang rute", "menghitung ulang", "rerouting", "recalculating"),
        arrivedKeywords = listOf("anda telah tiba", "telah tiba di tujuan", "tujuan anda ada di", "you have arrived", "arrived at"),
    )
}
