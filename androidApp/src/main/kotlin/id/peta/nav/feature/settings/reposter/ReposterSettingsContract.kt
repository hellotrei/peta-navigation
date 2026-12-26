package id.peta.nav.feature.settings.reposter

import androidx.compose.runtime.Immutable
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys

@Immutable
data class ReposterSettingsUiState(
    val locale: AppLocale = AppLocale.ID,
    val reposterEnabled: Boolean = true,
    val asciiMode: Boolean = false,
) {
    /** Live preview sample: symbol arrow for most watches, plain ASCII when a watch drops glyphs. */
    val previewArrowKey: LangKeys
        get() = if (asciiMode) LangKeys.REPOSTER_PREVIEW_ASCII else LangKeys.REPOSTER_PREVIEW_UNICODE

    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): ReposterSettingsUiState =
            ReposterSettingsUiState(locale = locale)
    }
}

internal fun UiSessionState.toReposterSettingsUiState(): ReposterSettingsUiState =
    ReposterSettingsUiState(
        locale = preferences.locale,
        reposterEnabled = preferences.reposterEnabled,
        asciiMode = preferences.asciiMode,
    )

sealed interface ReposterSettingsUiAction {
    data class SetReposterEnabled(val enabled: Boolean) : ReposterSettingsUiAction
    data class SetAsciiMode(val enabled: Boolean) : ReposterSettingsUiAction
    data object Dismiss : ReposterSettingsUiAction
}

sealed interface ReposterSettingsUiEvent {
    data object Dismiss : ReposterSettingsUiEvent
}
