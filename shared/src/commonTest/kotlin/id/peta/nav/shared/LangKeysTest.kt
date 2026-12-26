package id.peta.nav.shared

import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.i18n.LangProvider
import kotlin.test.Test
import kotlin.test.assertTrue

class LangKeysTest {
    @Test
    fun `all lang keys resolve non blank for ID and EN`() {
        AppLocale.entries.forEach { locale ->
            LangKeys.entries.forEach { key ->
                assertTrue(LangProvider.get(key, locale).isNotBlank(), "Missing $key for $locale")
            }
        }
    }
}
