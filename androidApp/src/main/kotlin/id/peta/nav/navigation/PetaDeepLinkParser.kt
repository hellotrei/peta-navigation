package id.peta.nav.navigation

import androidx.navigation3.runtime.NavKey
import id.peta.nav.feature.demo.api.DemoModeRoute
import id.peta.nav.shared.i18n.AppLocale

/**
 * Pure Kotlin deep-link mapper converting `peta://nav/...` URIs to deterministic synthetic stacks.
 * Zero-PII: only accepts static screen paths and an optional locale query param (no street/coords).
 */
object PetaDeepLinkParser {
    private const val PREFIX = "peta://nav"

    fun parse(uri: String?): List<NavKey>? {
        val raw = uri?.trim().orEmpty()
        if (!raw.startsWith(PREFIX)) return null
        val afterPrefix = raw.removePrefix(PREFIX)
        if (afterPrefix.isNotEmpty() && !afterPrefix.startsWith("/") && !afterPrefix.startsWith("?")) {
            return null
        }
        val path = afterPrefix.substringBefore("?").trimEnd('/')
        val query = afterPrefix.substringAfter("?", missingDelimiterValue = "")
        return when (path) {
            "", "/home" -> listOf(HomeRoute)
            "/connection" -> listOf(ConnectionRoute)
            "/settings" -> listOf(SettingsRoute)
            "/settings/language" -> listOf(SettingsRoute, LanguageSettingsRoute)
            "/settings/guidance" -> listOf(SettingsRoute, GuidanceSettingsRoute)
            "/settings/watch-display" -> listOf(SettingsRoute, WatchDisplaySettingsRoute)
            "/settings/watch-display/text-color" -> listOf(SettingsRoute, WatchDisplaySettingsRoute, TextColorSettingsRoute)
            "/settings/watch-display/screen-info" -> listOf(SettingsRoute, WatchDisplaySettingsRoute, ScreenInfoSettingsRoute)
            "/settings/watch-display/map-mode" -> listOf(SettingsRoute, WatchDisplaySettingsRoute, MapModeSettingsRoute)
            "/settings/watch-display/preview" -> listOf(SettingsRoute, WatchDisplaySettingsRoute, FullWatchPreviewRoute)
            "/settings/reposter" -> listOf(SettingsRoute, ReposterSettingsRoute)
            "/settings/privacy" -> listOf(SettingsRoute, PrivacySettingsRoute)
            "/settings/updates" -> listOf(SettingsRoute, OtaUpdatesRoute)
            "/settings/about" -> listOf(SettingsRoute, AboutRoute)
            "/diagnostics" -> listOf(HomeRoute, DiagnosticsRoute)
            "/trip/start" -> listOf(HomeRoute, TripStartRoute)
            "/recovery" -> listOf(ConnectionRoute, RecoveryStatusRoute)
            "/guide" -> listOf(ConnectionRoute, IllustratedGuideRoute)
            "/paywall" -> listOf(SettingsRoute, PaywallRoute)
            "/demo" -> listOf(HomeRoute, DemoModeRoute(localeFrom(query).name))
            else -> null
        }
    }

    private fun localeFrom(query: String): AppLocale {
        val code = query.split("&")
            .firstOrNull { it.startsWith("locale=") }
            ?.removePrefix("locale=")
            ?.uppercase()
        return when (code) {
            AppLocale.EN.name -> AppLocale.EN
            else -> AppLocale.ID
        }
    }
}
