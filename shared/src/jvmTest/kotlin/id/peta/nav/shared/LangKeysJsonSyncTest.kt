package id.peta.nav.shared

import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class LangKeysJsonSyncTest {

    private fun loadDictionary(locale: AppLocale): Map<String, String> {
        val path = "/i18n/${locale.name.lowercase()}.json"
        val stream = javaClass.getResourceAsStream(path)
        assertNotNull(stream, "Missing resource $path")
        val text = stream.bufferedReader().use { it.readText() }
        return Json.parseToJsonElement(text).jsonObject.mapValues { it.value.jsonPrimitive.content }
    }

    @Test
    fun `json dictionaries match LangKeys enum and LangProvider exactly`() {
        val enumKeys = LangKeys.entries.map { it.name }.toSet()
        AppLocale.entries.forEach { locale ->
            val dict = loadDictionary(locale)
            assertEquals(enumKeys, dict.keys, "Key mismatch in ${locale.name.lowercase()}.json")
            LangKeys.entries.forEach { key ->
                assertEquals(
                    LangProvider.get(key, locale),
                    dict[key.name],
                    "Value mismatch for $key in $locale",
                )
            }
        }
    }
}
