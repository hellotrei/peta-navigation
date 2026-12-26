package id.peta.nav.feature.settings.privacy

import androidx.compose.runtime.Immutable
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.engine.BundledParserRuleset
import id.peta.nav.shared.i18n.AppLocale

@Immutable
data class PrivacySettingsUiState(
    val locale: AppLocale = AppLocale.ID,
    val telemetryOptIn: Boolean = false,
    val localDataCleared: Boolean = false,
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): PrivacySettingsUiState =
            PrivacySettingsUiState(locale = locale)
    }
}

internal fun UiSessionState.toPrivacySettingsUiState(
    localDataCleared: Boolean = false,
): PrivacySettingsUiState = PrivacySettingsUiState(
    locale = preferences.locale,
    telemetryOptIn = preferences.telemetryOptIn,
    localDataCleared = localDataCleared,
)

sealed interface PrivacySettingsUiAction {
    data class SetTelemetryOptIn(val enabled: Boolean) : PrivacySettingsUiAction
    data object ClearLocalData : PrivacySettingsUiAction
    data object Dismiss : PrivacySettingsUiAction
}

sealed interface PrivacySettingsUiEvent {
    data object Dismiss : PrivacySettingsUiEvent
}

@Immutable
data class OtaUpdatesUiState(
    val locale: AppLocale = AppLocale.ID,
    val packVersion: Int = BundledParserRuleset.default().rulesetVersion,
    val packHealthy: Boolean = true,
    val checked: Boolean = false,
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): OtaUpdatesUiState =
            OtaUpdatesUiState(locale = locale)
    }
}

sealed interface OtaUpdatesUiAction {
    data object CheckUpdate : OtaUpdatesUiAction
    data object Dismiss : OtaUpdatesUiAction
}

sealed interface OtaUpdatesUiEvent {
    data object Dismiss : OtaUpdatesUiEvent
}

@Immutable
data class AboutUiState(
    val locale: AppLocale = AppLocale.ID,
    val versionName: String = APP_VERSION,
) {
    companion object {
        // ponytail: mirror androidApp versionName until buildConfig is enabled
        const val APP_VERSION = "0.1.0"

        fun placeholder(locale: AppLocale = AppLocale.ID): AboutUiState =
            AboutUiState(locale = locale)
    }
}

sealed interface AboutUiAction {
    data object Dismiss : AboutUiAction
}

sealed interface AboutUiEvent {
    data object Dismiss : AboutUiEvent
}
