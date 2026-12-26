package id.peta.nav.feature.settings.language

import androidx.compose.runtime.Immutable
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys

@Immutable
data class LanguageOptionUi(
    val locale: AppLocale,
    val titleKey: LangKeys,
    val subtitleKey: LangKeys,
)

@Immutable
data class LanguageSettingsUiState(
    val locale: AppLocale = AppLocale.ID,
    val options: List<LanguageOptionUi> = defaultLanguageOptions(),
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): LanguageSettingsUiState =
            LanguageSettingsUiState(locale = locale)
    }
}

/** Only the two locked Phase 1A locales; language names stay self-named in both dictionaries. */
internal fun defaultLanguageOptions(): List<LanguageOptionUi> = listOf(
    LanguageOptionUi(
        locale = AppLocale.ID,
        titleKey = LangKeys.LANGUAGE_OPTION_ID_TITLE,
        subtitleKey = LangKeys.LANGUAGE_OPTION_ID_SUBTITLE,
    ),
    LanguageOptionUi(
        locale = AppLocale.EN,
        titleKey = LangKeys.LANGUAGE_OPTION_EN_TITLE,
        subtitleKey = LangKeys.LANGUAGE_OPTION_EN_SUBTITLE,
    ),
)

internal fun UiSessionState.toLanguageSettingsUiState(): LanguageSettingsUiState =
    LanguageSettingsUiState(locale = preferences.locale)

sealed interface LanguageSettingsUiAction {
    data class SelectLocale(val locale: AppLocale) : LanguageSettingsUiAction
    data object Dismiss : LanguageSettingsUiAction
}

sealed interface LanguageSettingsUiEvent {
    data object Dismiss : LanguageSettingsUiEvent
}
