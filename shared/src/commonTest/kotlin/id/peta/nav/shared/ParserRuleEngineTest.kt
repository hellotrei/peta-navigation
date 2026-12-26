package id.peta.nav.shared

import id.peta.nav.shared.engine.BundledParserRuleset
import id.peta.nav.shared.engine.ParseFailReason
import id.peta.nav.shared.engine.ParseOutcome
import id.peta.nav.shared.engine.ParserRuleEngine
import id.peta.nav.shared.engine.RawNotificationInput
import id.peta.nav.shared.engine.RulesetApplyResult
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.NavStateFlags
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ParserRuleEngineTest {

    private data class Scenario(
        val label: String,
        val title: String,
        val text: String,
        val subText: String = "",
        val expectedManeuver: ManeuverCode,
        val expectedDistMeters: UInt,
        val expectedEtaMinutes: UShort = 0u,
        val expectedFlags: UByte = NavStateFlags.ACTIVE,
        val expectedRemMeters: UInt? = null,
    )

    private val scenarios = listOf(
        // Indonesian distance & maneuver matrix
        Scenario("id_turn_left_m", "150 m", "Belok kiri ke Jl. Sudirman", "12 mnt (4,2 km)", ManeuverCode.TURN_LEFT, 150u, 12u, expectedRemMeters = 4_200u),
        Scenario("id_turn_right_m", "80 m", "Belok kanan ke Jl. Thamrin", "8 mnt (2,1 km)", ManeuverCode.TURN_RIGHT, 80u, 8u, expectedRemMeters = 2_100u),
        Scenario("id_turn_left_ke", "200 m", "Belok ke kiri menuju Jl. Rasuna", "15 mnt (5 km)", ManeuverCode.TURN_LEFT, 200u, 15u, expectedRemMeters = 5_000u),
        Scenario("id_turn_right_ke", "300 m", "Belok ke kanan menuju Jl. Kuningan", "10 mnt (3,5 km)", ManeuverCode.TURN_RIGHT, 300u, 10u, expectedRemMeters = 3_500u),
        Scenario("id_sharp_left", "40 m", "Belok tajam ke kiri", "4 mnt (900 m)", ManeuverCode.SHARP_LEFT, 40u, 4u, expectedRemMeters = 900u),
        Scenario("id_sharp_right", "55 m", "Belok tajam ke kanan", "5 mnt (1,1 km)", ManeuverCode.SHARP_RIGHT, 55u, 5u, expectedRemMeters = 1_100u),
        Scenario("id_slight_left", "400 m", "Agak ke kiri ke Tol Dalam Kota", "20 mnt (11 km)", ManeuverCode.SLIGHT_LEFT, 400u, 20u),
        Scenario("id_slight_right", "350 m", "Agak ke kanan menuju flyover", "18 mnt (9,4 km)", ManeuverCode.SLIGHT_RIGHT, 350u, 18u),
        Scenario("id_keep_left_lane", "500 m", "Ambil lajur kiri ke Jl. Gatot", "22 mnt (10 km)", ManeuverCode.SLIGHT_LEFT, 500u, 22u),
        Scenario("id_keep_right_lane", "600 m", "Tetap di kanan di simpang", "25 mnt (12 km)", ManeuverCode.SLIGHT_RIGHT, 600u, 25u),
        Scenario("id_uturn_generic", "120 m", "Putar balik di depan", "6 mnt (1,5 km)", ManeuverCode.UTURN_LEFT, 120u, 6u),
        Scenario("id_uturn_left", "90 m", "Putar balik ke kiri", "7 mnt (1,8 km)", ManeuverCode.UTURN_LEFT, 90u, 7u),
        Scenario("id_uturn_right", "95 m", "Putar balik ke kanan", "7 mnt (1,9 km)", ManeuverCode.UTURN_RIGHT, 95u, 7u),
        Scenario("id_roundabout_1", "100 m", "Ambil jalan keluar ke-1 ke Jl. Asia Afrika", "9 mnt (2,3 km)", ManeuverCode.ROUNDABOUT_EXIT_1, 100u, 9u),
        Scenario("id_roundabout_2", "110 m", "Ambil keluar ke-2 ke Bundaran HI", "11 mnt (3 km)", ManeuverCode.ROUNDABOUT_EXIT_2, 110u, 11u),
        Scenario("id_roundabout_3", "130 m", "Ambil jalan keluar ke-3", "13 mnt (3,8 km)", ManeuverCode.ROUNDABOUT_EXIT_3, 130u, 13u),
        Scenario("id_roundabout_4", "140 m", "Ambil keluar ke-4 menuju Jl. Senayan", "14 mnt (4,4 km)", ManeuverCode.ROUNDABOUT_EXIT_4, 140u, 14u),
        Scenario("id_merge", "750 m", "Bergabung ke Tol Jagorawi", "45 mnt (38,5 km)", ManeuverCode.MERGE, 750u, 45u),
        Scenario("id_ferry", "1,2 km", "Naik feri Merak - Bakauheni", "2 jam 15 mnt (85 km)", ManeuverCode.FERRY, 1_200u, 135u),
        Scenario("id_straight", "2,5 km", "Terus lurus di Jl. Sudirman", "19 mnt (8,2 km)", ManeuverCode.STRAIGHT, 2_500u, 19u),
        Scenario("id_straight_alt", "3,4 km", "Lurus terus mengikuti jalur", "1 jam (48 km)", ManeuverCode.STRAIGHT, 3_400u, 60u),
        Scenario("id_continue_straight", "900 m", "Lanjutkan lurus", "3 mnt (900 m)", ManeuverCode.STRAIGHT, 900u, 3u),
        Scenario("id_highway_120km", "120 km", "Terus lurus di Tol Trans Jawa", "2 jam (145 km)", ManeuverCode.STRAIGHT, 120_000u, 120u, expectedRemMeters = 145_000u),
        Scenario("id_km_comma_2dec", "1,25 km", "Belok kiri ke Jl. Merdeka", "1 jam 5 mnt (15 km)", ManeuverCode.TURN_LEFT, 1_250u, 65u),
        Scenario("id_km_dot_decimal", "4.5 km", "Belok kanan ke Jl. Braga", "1 j 20 mnt (40 km)", ManeuverCode.TURN_RIGHT, 4_500u, 80u),
        Scenario("id_eta_menit_word", "250 m", "Belok kiri", "17 menit (6,1 km)", ManeuverCode.TURN_LEFT, 250u, 17u),
        Scenario("id_rerouting", "Mencari ulang rute", "Menuju Jl. Sudirman", "", ManeuverCode.UNKNOWN, 0u, 0u, expectedFlags = NavStateFlags.REROUTING),
        Scenario("id_recalculating", "Menghitung ulang rute", "", "", ManeuverCode.UNKNOWN, 0u, 0u, expectedFlags = NavStateFlags.REROUTING),
        Scenario("id_arrived_1", "Anda telah tiba", "Kantor Pusat", "", ManeuverCode.ARRIVED, 0u, 0u, expectedFlags = NavStateFlags.ARRIVED),
        Scenario("id_arrived_2", "Telah tiba di tujuan", "Stasiun Gambir", "", ManeuverCode.ARRIVED, 0u, 0u, expectedFlags = NavStateFlags.ARRIVED),
        Scenario("id_arrived_3", "Tujuan Anda ada di sebelah kiri", "", "", ManeuverCode.ARRIVED, 0u, 0u, expectedFlags = NavStateFlags.ARRIVED),
        Scenario("id_inline_prefix", "Belok kiri", "150 m - Jl. Diponegoro", "6 mnt (1,7 km)", ManeuverCode.TURN_LEFT, 150u, 6u),
        // English distance & maneuver matrix
        Scenario("en_turn_left_m", "150 m", "Turn left onto Market St", "12 min (4.2 km)", ManeuverCode.TURN_LEFT, 150u, 12u, expectedRemMeters = 4_200u),
        Scenario("en_turn_right_m", "200 m", "Turn right onto Main St", "9 min (3.1 km)", ManeuverCode.TURN_RIGHT, 200u, 9u, expectedRemMeters = 3_100u),
        Scenario("en_turn_left_ft", "500 ft", "Turn left onto 5th Ave", "11 min (2.5 mi)", ManeuverCode.TURN_LEFT, 152u, 11u),
        Scenario("en_turn_right_mi", "1.5 mi", "Turn right onto Broadway", "1 hr 5 min (12.4 mi)", ManeuverCode.TURN_RIGHT, 2_414u, 65u),
        Scenario("en_sharp_left", "100 ft", "Sharp left toward exit", "4 min (0.8 mi)", ManeuverCode.SHARP_LEFT, 30u, 4u),
        Scenario("en_sharp_right", "150 ft", "Sharp right onto ramp", "3 min (0.6 mi)", ManeuverCode.SHARP_RIGHT, 46u, 3u),
        Scenario("en_slight_left", "0.3 mi", "Slight left onto I-95", "28 min (21 mi)", ManeuverCode.SLIGHT_LEFT, 483u, 28u),
        Scenario("en_slight_right", "0.5 mi", "Slight right toward airport", "32 min (18 mi)", ManeuverCode.SLIGHT_RIGHT, 805u, 32u),
        Scenario("en_keep_left", "800 m", "Keep left at the fork", "16 min (7.5 km)", ManeuverCode.SLIGHT_LEFT, 800u, 16u),
        Scenario("en_keep_right", "650 m", "Keep right to stay on A1", "14 min (6.0 km)", ManeuverCode.SLIGHT_RIGHT, 650u, 14u),
        Scenario("en_uturn_generic", "300 ft", "Make a U-turn", "6 min (1.2 mi)", ManeuverCode.UTURN_LEFT, 91u, 6u),
        Scenario("en_uturn_right", "250 ft", "U-turn right at light", "7 min (1.3 mi)", ManeuverCode.UTURN_RIGHT, 76u, 7u),
        Scenario("en_roundabout_1", "100 m", "Take the 1st exit", "5 min (1.1 km)", ManeuverCode.ROUNDABOUT_EXIT_1, 100u, 5u),
        Scenario("en_roundabout_2", "120 m", "Take the 2nd exit", "6 min (1.4 km)", ManeuverCode.ROUNDABOUT_EXIT_2, 120u, 6u),
        Scenario("en_roundabout_3", "130 m", "Take the 3rd exit", "7 min (1.6 km)", ManeuverCode.ROUNDABOUT_EXIT_3, 130u, 7u),
        Scenario("en_roundabout_4", "140 m", "Take the 4th exit", "8 min (1.9 km)", ManeuverCode.ROUNDABOUT_EXIT_4, 140u, 8u),
        Scenario("en_merge", "0.2 mi", "Merge onto Highway 101", "2 hr (95 mi)", ManeuverCode.MERGE, 322u, 120u),
        Scenario("en_ferry", "2.0 mi", "Take the ferry", "1 hr 30 mins (25 mi)", ManeuverCode.FERRY, 3_219u, 90u),
        Scenario("en_continue_straight", "1.0 km", "Continue straight", "10 mins (4.0 km)", ManeuverCode.STRAIGHT, 1_000u, 10u),
        Scenario("en_go_straight", "700 m", "Go straight ahead", "45 min · 3.8 km", ManeuverCode.STRAIGHT, 700u, 45u),
        Scenario("en_head_north", "500 m", "Head north on Pine St", "1 hr (30 km)", ManeuverCode.STRAIGHT, 500u, 60u),
        Scenario("en_rerouting", "Rerouting...", "", "", ManeuverCode.UNKNOWN, 0u, 0u, expectedFlags = NavStateFlags.REROUTING),
        Scenario("en_arrived", "You have arrived", "Destination", "", ManeuverCode.ARRIVED, 0u, 0u, expectedFlags = NavStateFlags.ARRIVED),
        Scenario("en_zero_dist", "0 m", "Belok kiri", "1 mnt (50 m)", ManeuverCode.TURN_LEFT, 0u, 1u),
    )

    @Test
    fun `parses 55 plus ID and EN navigation scenarios accurately`() {
        assertTrue(scenarios.size >= 55, "Expected >= 55 scenarios, got ${scenarios.size}")
        val engine = ParserRuleEngine()
        scenarios.forEach { s ->
            val outcome = engine.parse(RawNotificationInput(title = s.title, text = s.text, subText = s.subText))
            val parsed = assertIs<ParseOutcome.Success>(outcome, "Failed scenario ${s.label}").data
            assertEquals(s.expectedManeuver, parsed.maneuver, "maneuver mismatch: ${s.label}")
            assertEquals(s.expectedDistMeters, parsed.distToTurnMeters, "dist mismatch: ${s.label}")
            assertEquals(s.expectedEtaMinutes, parsed.etaMinutes, "eta mismatch: ${s.label}")
            assertEquals(s.expectedFlags, parsed.flags, "flags mismatch: ${s.label}")
            s.expectedRemMeters?.let { assertEquals(it, parsed.remainingDistMeters, "remDist mismatch: ${s.label}") }
        }
    }

    @Test
    fun `arrow hint takes precedence when confidence meets threshold`() {
        val engine = ParserRuleEngine()
        val highConf = assertIs<ParseOutcome.Success>(
            engine.parse(
                RawNotificationInput(
                    title = "150 m",
                    text = "Jl. Sudirman",
                    subText = "10 mnt (3 km)",
                    arrowHint = ManeuverCode.SHARP_RIGHT,
                    arrowConfidence = 0.90f,
                ),
            ),
        ).data
        assertEquals(ManeuverCode.SHARP_RIGHT, highConf.maneuver)
        assertFalse(highConf.usedKeywordFallback)

        val lowConf = assertIs<ParseOutcome.Success>(
            engine.parse(
                RawNotificationInput(
                    title = "150 m",
                    text = "Belok kiri ke Jl. Sudirman",
                    subText = "10 mnt (3 km)",
                    arrowHint = ManeuverCode.SHARP_RIGHT,
                    arrowConfidence = 0.70f,
                ),
            ),
        ).data
        assertEquals(ManeuverCode.TURN_LEFT, lowConf.maneuver)
        assertTrue(lowConf.usedKeywordFallback)
    }

    @Test
    fun `malformed adversarial inputs and empty text fail safely`() {
        val engine = ParserRuleEngine()
        assertEquals(
            ParseOutcome.Failed(ParseFailReason.EMPTY_INPUT),
            engine.parse(RawNotificationInput(title = "   ", text = "\n\t")),
        )
        assertEquals(
            ParseOutcome.Failed(ParseFailReason.DISTANCE_NOT_FOUND),
            engine.parse(RawNotificationInput(title = "Review restoran Anda", text = "Berikan bintang 5")),
        )
        val huge = "x".repeat(10_000)
        assertEquals(
            ParseOutcome.Failed(ParseFailReason.DISTANCE_NOT_FOUND),
            engine.parse(RawNotificationInput(title = huge, text = huge)),
        )
    }

    @Test
    fun `ota ruleset rejects invalid json, unsafe regex, bad schema, and newer minAppVersion`() {
        val engine = ParserRuleEngine(appVersionCode = 5)
        val base = BundledParserRuleset.default()

        assertIs<RulesetApplyResult.Rejected>(engine.applyOtaRulesetJson("{not-json"))

        val badSchema = Json.encodeToString(base.copy(schemaVersion = 99, rulesetVersion = 2))
        assertIs<RulesetApplyResult.Rejected>(engine.applyOtaRulesetJson(badSchema))

        val tooNew = Json.encodeToString(base.copy(minAppVersionCode = 10, rulesetVersion = 3))
        assertIs<RulesetApplyResult.Rejected>(engine.applyOtaRulesetJson(tooNew))

        val redos = Json.encodeToString(
            base.copy(
                rulesetVersion = 4,
                distancePatterns = base.distancePatterns.mapIndexed { idx, r ->
                    if (idx == 0) r.copy(pattern = "(a+)+$") else r
                },
            ),
        )
        val redosResult = assertIs<RulesetApplyResult.Rejected>(engine.applyOtaRulesetJson(redos))
        assertEquals("UNSAFE_NESTED_QUANTIFIER", redosResult.reason)
        assertEquals(1, engine.activeRulesetVersion)
    }

    @Test
    fun `broken ota ruleset auto-rolls back and gets blacklisted after 5 consecutive failures`() {
        val engine = ParserRuleEngine(maxConsecutiveFailures = 5)
        val brokenOta = BundledParserRuleset.default().copy(
            rulesetVersion = 2,
            distancePatterns = listOf(
                BundledParserRuleset.default().distancePatterns.first().copy(pattern = """NO_MATCH_(\d+)"""),
            ),
        )
        assertIs<RulesetApplyResult.Applied>(engine.applyOtaRulesetJson(Json.encodeToString(brokenOta)))
        assertEquals(2, engine.activeRulesetVersion)

        repeat(4) {
            assertEquals(
                ParseOutcome.Failed(ParseFailReason.DISTANCE_NOT_FOUND),
                engine.parse(RawNotificationInput(title = "150 m", text = "Belok kiri")),
            )
            assertEquals(2, engine.activeRulesetVersion)
        }

        // 5th consecutive failure trips circuit breaker -> rollback to bundled v1 & blacklist v2
        assertEquals(
            ParseOutcome.Failed(ParseFailReason.DISTANCE_NOT_FOUND),
            engine.parse(RawNotificationInput(title = "150 m", text = "Belok kiri")),
        )
        assertEquals(1, engine.activeRulesetVersion)
        assertEquals(1, engine.rollbackCount)
        assertTrue(2 in engine.blacklistedVersions)
        assertIs<RulesetApplyResult.Blacklisted>(engine.applyOtaRulesetJson(Json.encodeToString(brokenOta)))

        // Bundled v1 parses normally again
        val recovered = assertIs<ParseOutcome.Success>(
            engine.parse(RawNotificationInput(title = "150 m", text = "Belok kiri")),
        )
        assertEquals(150u, recovered.data.distToTurnMeters)
    }
}
