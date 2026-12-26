package id.peta.nav.feature.settings.guidance

import androidx.compose.runtime.Immutable
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.model.HapticCode

@Immutable
data class GuidancePatternUi(
    val haptic: HapticCode,
    val labelKey: LangKeys,
)

@Immutable
data class GuidanceThresholdUi(
    val labelKey: LangKeys,
    val valueKey: LangKeys,
)

@Immutable
data class GuidanceSettingsUiState(
    val locale: AppLocale = AppLocale.ID,
    val hapticEnabled: Boolean = true,
    val patterns: List<GuidancePatternUi> = defaultGuidancePatterns(),
    val thresholds: List<GuidanceThresholdUi> = defaultGuidanceThresholds(),
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): GuidanceSettingsUiState =
            GuidanceSettingsUiState(locale = locale)
    }
}

internal fun defaultGuidancePatterns(): List<GuidancePatternUi> = listOf(
    GuidancePatternUi(HapticCode.LEFT, LangKeys.GUIDANCE_PATTERN_LEFT),
    GuidancePatternUi(HapticCode.RIGHT, LangKeys.GUIDANCE_PATTERN_RIGHT),
    GuidancePatternUi(HapticCode.UTURN, LangKeys.GUIDANCE_PATTERN_UTURN),
    GuidancePatternUi(HapticCode.ARRIVED, LangKeys.GUIDANCE_PATTERN_ARRIVED),
)

/** Fixed Fase 1A zero-GPS reminder stages: PRE_150M and FINAL_40M. */
internal fun defaultGuidanceThresholds(): List<GuidanceThresholdUi> = listOf(
    GuidanceThresholdUi(LangKeys.GUIDANCE_THRESHOLD_EARLY_LABEL, LangKeys.GUIDANCE_THRESHOLD_EARLY_VALUE),
    GuidanceThresholdUi(LangKeys.GUIDANCE_THRESHOLD_FINAL_LABEL, LangKeys.GUIDANCE_THRESHOLD_FINAL_VALUE),
)

internal fun UiSessionState.toGuidanceSettingsUiState(): GuidanceSettingsUiState =
    GuidanceSettingsUiState(
        locale = preferences.locale,
        hapticEnabled = preferences.hapticEnabled,
    )

sealed interface GuidanceSettingsUiAction {
    data class SetHapticEnabled(val enabled: Boolean) : GuidanceSettingsUiAction
    data class TestPattern(val haptic: HapticCode) : GuidanceSettingsUiAction
    data object Dismiss : GuidanceSettingsUiAction
}

sealed interface GuidanceSettingsUiEvent {
    data class Vibrate(val haptic: HapticCode) : GuidanceSettingsUiEvent
    data object Dismiss : GuidanceSettingsUiEvent
}
