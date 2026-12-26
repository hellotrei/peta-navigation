package id.peta.nav.shared.engine

import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.NavStateFlags
import kotlinx.serialization.json.Json
import kotlin.math.roundToLong

data class RawNotificationInput(
    val title: String,
    val text: String,
    val subText: String = "",
    val bigText: String = "",
    val arrowHint: ManeuverCode = ManeuverCode.UNKNOWN,
    val arrowConfidence: Float = 0f,
)

data class ParsedNavData(
    val maneuver: ManeuverCode,
    val distToTurnMeters: UInt,
    val remainingDistMeters: UInt,
    val etaMinutes: UShort,
    val streetName: String,
    val flags: UByte,
    val usedKeywordFallback: Boolean,
)

enum class ParseFailReason {
    EMPTY_INPUT,
    DISTANCE_NOT_FOUND,
}

sealed interface ParseOutcome {
    data class Success(val data: ParsedNavData) : ParseOutcome
    data class Failed(val reason: ParseFailReason) : ParseOutcome
}

sealed interface RulesetApplyResult {
    data class Applied(val version: Int) : RulesetApplyResult
    data class Blacklisted(val version: Int) : RulesetApplyResult
    data class Rejected(val reason: String) : RulesetApplyResult
}

/**
 * Pure KMP notification parser driven by validated ParserRuleset (bundled or signed OTA).
 * Enforces input clamping (anti-ReDoS), pre-compiled regexes, and automatic rollback after
 * repeated consecutive parse failures on an OTA ruleset.
 */
class ParserRuleEngine(
    private val bundledRuleset: ParserRuleset = BundledParserRuleset.default(),
    private val appVersionCode: Int = 1,
    private val maxConsecutiveFailures: Int = 5,
    private val arrowConfidenceThreshold: Float = 0.82f,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val blacklist = mutableSetOf<Int>()

    private var activeRuleset: ParserRuleset = bundledRuleset
    private var compiled: CompiledRuleset = compile(bundledRuleset)
    private var consecutiveFailures: Int = 0

    var rollbackCount: Int = 0
        private set

    val activeRulesetVersion: Int
        get() = activeRuleset.rulesetVersion

    val blacklistedVersions: Set<Int>
        get() = blacklist.toSet()

    fun applyOtaRulesetJson(rawJson: String): RulesetApplyResult {
        val parsed = runCatching { json.decodeFromString<ParserRuleset>(rawJson) }
            .getOrElse { return RulesetApplyResult.Rejected("INVALID_JSON") }

        if (parsed.rulesetVersion in blacklist) {
            return RulesetApplyResult.Blacklisted(parsed.rulesetVersion)
        }
        RulesetValidator.validate(parsed, appVersionCode)?.let { error ->
            return RulesetApplyResult.Rejected(error.reason)
        }
        val nextCompiled = runCatching { compile(parsed) }
            .getOrElse { return RulesetApplyResult.Rejected("REGEX_COMPILE_FAILED") }

        activeRuleset = parsed
        compiled = nextCompiled
        consecutiveFailures = 0
        return RulesetApplyResult.Applied(parsed.rulesetVersion)
    }

    fun parse(input: RawNotificationInput): ParseOutcome {
        val title = sanitize(input.title)
        val text = sanitize(input.text)
        val subText = sanitize(input.subText)
        val bigText = sanitize(input.bigText)

        if (title.isEmpty() && text.isEmpty() && subText.isEmpty() && bigText.isEmpty()) {
            return ParseOutcome.Failed(ParseFailReason.EMPTY_INPUT)
        }

        val combinedLower = "$title $text $bigText".lowercase()

        if (compiled.reroutingKeywords.any { it in combinedLower }) {
            consecutiveFailures = 0
            return ParseOutcome.Success(
                ParsedNavData(
                    maneuver = resolveManeuver(input, combinedLower).first,
                    distToTurnMeters = 0u,
                    remainingDistMeters = 0u,
                    etaMinutes = 0u,
                    streetName = cleanStreetName(text.ifEmpty { title }),
                    flags = NavStateFlags.REROUTING,
                    usedKeywordFallback = input.arrowHint == ManeuverCode.UNKNOWN,
                ),
            )
        }

        if (compiled.arrivedKeywords.any { it in combinedLower }) {
            consecutiveFailures = 0
            return ParseOutcome.Success(
                ParsedNavData(
                    maneuver = ManeuverCode.ARRIVED,
                    distToTurnMeters = 0u,
                    remainingDistMeters = 0u,
                    etaMinutes = 0u,
                    streetName = cleanStreetName(text.ifEmpty { title }),
                    flags = NavStateFlags.ARRIVED,
                    usedKeywordFallback = false,
                ),
            )
        }

        val distToTurn = extractDistanceMeters(title)
            ?: extractDistanceMeters(text)
            ?: extractDistanceMeters(bigText)
            ?: run {
                recordFailure()
                return ParseOutcome.Failed(ParseFailReason.DISTANCE_NOT_FOUND)
            }

        consecutiveFailures = 0

        val progressSource = subText.ifEmpty { text.ifEmpty { bigText } }
        val etaMinutes = extractEtaMinutes(progressSource)
            ?: extractEtaMinutes(text)
            ?: 0u
        val remainingDist = if (subText.isNotEmpty()) {
            extractDistanceMeters(subText) ?: distToTurn
        } else {
            extractSecondaryDistanceMeters(text, distToTurn) ?: distToTurn
        }

        val (maneuver, usedFallback) = resolveManeuver(input, combinedLower)
        val street = cleanStreetName(if (text.isNotEmpty()) text else title)

        return ParseOutcome.Success(
            ParsedNavData(
                maneuver = maneuver,
                distToTurnMeters = distToTurn,
                remainingDistMeters = remainingDist,
                etaMinutes = etaMinutes,
                streetName = street,
                flags = NavStateFlags.ACTIVE,
                usedKeywordFallback = usedFallback,
            ),
        )
    }

    private fun resolveManeuver(input: RawNotificationInput, combinedLower: String): Pair<ManeuverCode, Boolean> {
        if (input.arrowHint != ManeuverCode.UNKNOWN && input.arrowConfidence >= arrowConfidenceThreshold) {
            return input.arrowHint to false
        }
        val matched = compiled.maneuverKeywords.firstOrNull { (_, keywords) ->
            keywords.any { it in combinedLower }
        }?.first ?: ManeuverCode.UNKNOWN
        return matched to true
    }

    private fun extractDistanceMeters(source: String): UInt? {
        if (source.isEmpty()) return null
        for ((regex, unit) in compiled.distanceRules) {
            val match = regex.find(source) ?: continue
            val rawNum = match.groupValues[1].replace(',', '.')
            val value = rawNum.toDoubleOrNull() ?: continue
            val meters = (value * unit.toMetersFactor).roundToLong()
            if (meters >= 0L) return meters.coerceAtMost(UInt.MAX_VALUE.toLong()).toUInt()
        }
        return null
    }

    private fun extractSecondaryDistanceMeters(source: String, primary: UInt): UInt? {
        val matches = compiled.distanceRules.flatMap { (regex, unit) ->
            regex.findAll(source).mapNotNull { m ->
                val v = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
                val meters = (v * unit.toMetersFactor).roundToLong().coerceAtMost(UInt.MAX_VALUE.toLong()).toUInt()
                m.range.first to meters
            }
        }.sortedBy { it.first }
        return matches.lastOrNull()?.second?.takeIf { matches.size > 1 && it != primary }
    }

    private fun extractEtaMinutes(source: String): UShort? {
        if (source.isEmpty()) return null
        for ((regex, kind) in compiled.etaRules) {
            val match = regex.find(source) ?: continue
            val minutes = when (kind) {
                EtaKind.HOURS_MINUTES -> {
                    val h = match.groupValues[1].toIntOrNull() ?: continue
                    val m = match.groupValues[2].toIntOrNull() ?: continue
                    h * 60 + m
                }
                EtaKind.HOURS_ONLY -> (match.groupValues[1].toIntOrNull() ?: continue) * 60
                EtaKind.MINUTES_ONLY -> match.groupValues[1].toIntOrNull() ?: continue
            }
            return minutes.coerceIn(0, UShort.MAX_VALUE.toInt()).toUShort()
        }
        return null
    }

    private fun cleanStreetName(raw: String): String {
        val stripped = raw
            .replace(STREET_PREFIX_REGEX, "")
            .trim()
            .trimStart('-', '·', '•', ',')
            .trim()
        return stripped.ifEmpty { raw.trim() }
    }

    private fun sanitize(raw: String): String =
        raw.take(MAX_INPUT_CHARS).filter { it >= ' ' && it != '\u007F' }.trim()

    private fun recordFailure() {
        consecutiveFailures++
        if (activeRuleset.rulesetVersion != bundledRuleset.rulesetVersion &&
            consecutiveFailures >= maxConsecutiveFailures
        ) {
            blacklist.add(activeRuleset.rulesetVersion)
            activeRuleset = bundledRuleset
            compiled = compile(bundledRuleset)
            consecutiveFailures = 0
            rollbackCount++
        }
    }

    private fun compile(ruleset: ParserRuleset): CompiledRuleset = CompiledRuleset(
        distanceRules = ruleset.distancePatterns.map { Regex(it.pattern, RegexOption.IGNORE_CASE) to it.unit },
        etaRules = ruleset.etaPatterns.map { Regex(it.pattern, RegexOption.IGNORE_CASE) to it.kind },
        maneuverKeywords = ruleset.maneuverKeywords.map {
            ManeuverCode.valueOf(it.maneuver) to it.keywords.map { kw -> kw.lowercase() }
        },
        reroutingKeywords = ruleset.reroutingKeywords.map { it.lowercase() },
        arrivedKeywords = ruleset.arrivedKeywords.map { it.lowercase() },
    )

    private class CompiledRuleset(
        val distanceRules: List<Pair<Regex, DistanceUnit>>,
        val etaRules: List<Pair<Regex, EtaKind>>,
        val maneuverKeywords: List<Pair<ManeuverCode, List<String>>>,
        val reroutingKeywords: List<String>,
        val arrivedKeywords: List<String>,
    )

    private companion object {
        const val MAX_INPUT_CHARS = 256
        val STREET_PREFIX_REGEX = Regex(
            """^\d{1,5}(?:[.,]\d{1,2})?\s*(?:km|mi|ft|m)\s*(?:[-–·•]\s*)?""",
            RegexOption.IGNORE_CASE,
        )
    }
}
