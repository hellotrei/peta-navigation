package id.peta.nav.shared

import id.peta.nav.shared.engine.BundledParserRuleset
import id.peta.nav.shared.engine.ParserRuleset
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ParserRulesetJsonSyncTest {

    @Test
    fun `bundled_ruleset json matches BundledParserRuleset default exactly`() {
        val stream = javaClass.getResourceAsStream("/parser/bundled_ruleset.json")
        assertNotNull(stream, "Missing /parser/bundled_ruleset.json")
        val text = stream.bufferedReader().use { it.readText() }
        val decoded = Json.decodeFromString<ParserRuleset>(text)
        assertEquals(BundledParserRuleset.default(), decoded)
    }
}
