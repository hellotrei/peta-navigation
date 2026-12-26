package id.peta.nav.feature.disclosure

import androidx.compose.runtime.Immutable
import id.peta.nav.shared.i18n.AppLocale

@Immutable
data class DisclosureUiState(
    val locale: AppLocale = AppLocale.ID,
    val acknowledged: Boolean = false,
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): DisclosureUiState =
            DisclosureUiState(locale = locale)
    }
}

sealed interface DisclosureUiAction {
    data object Accept : DisclosureUiAction
    data object Dismiss : DisclosureUiAction
}

sealed interface DisclosureUiEvent {
    data object OpenConnection : DisclosureUiEvent
    data object Dismiss : DisclosureUiEvent
}
