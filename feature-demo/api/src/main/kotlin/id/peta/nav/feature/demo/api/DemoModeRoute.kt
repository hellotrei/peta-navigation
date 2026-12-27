package id.peta.nav.feature.demo.api

import androidx.navigation3.runtime.NavKey
import id.peta.nav.shared.i18n.AppLocale
import kotlinx.serialization.Serializable

/** Public Nav3 route contract for the isolated Demo Mode simulator feature. */
@Serializable
data class DemoModeRoute(
    val localeName: String = AppLocale.ID.name,
) : NavKey {
    val appLocale: AppLocale
        get() = AppLocale.entries.firstOrNull { it.name == localeName } ?: AppLocale.ID
}
