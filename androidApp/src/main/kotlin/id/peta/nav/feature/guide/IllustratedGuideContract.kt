package id.peta.nav.feature.guide

import androidx.compose.runtime.Immutable
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.model.GuideOemBrand

@Immutable
data class GuideStepCopy(
    val titleKey: LangKeys,
    val bodyKey: LangKeys,
    val tipKey: LangKeys,
)

@Immutable
data class IllustratedGuideUiState(
    val locale: AppLocale = AppLocale.ID,
    val selectedBrand: GuideOemBrand = GuideOemBrand.XIAOMI,
    val stepIndex: Int = 0,
) {
    val totalSteps: Int get() = STEPS.size
    val isLastStep: Boolean get() = stepIndex >= STEPS.lastIndex
    val currentStep: GuideStepCopy get() = STEPS[stepIndex.coerceIn(0, STEPS.lastIndex)]

    companion object {
        val STEPS: List<GuideStepCopy> = listOf(
            GuideStepCopy(LangKeys.GUIDE_STEP1_TITLE, LangKeys.GUIDE_STEP1_BODY, LangKeys.GUIDE_STEP1_TIP),
            GuideStepCopy(LangKeys.GUIDE_STEP2_TITLE, LangKeys.GUIDE_STEP2_BODY, LangKeys.GUIDE_STEP2_TIP),
            GuideStepCopy(LangKeys.GUIDE_STEP3_TITLE, LangKeys.GUIDE_STEP3_BODY, LangKeys.GUIDE_STEP3_TIP),
        )

        fun placeholder(locale: AppLocale = AppLocale.ID): IllustratedGuideUiState =
            IllustratedGuideUiState(locale = locale)
    }
}

sealed interface IllustratedGuideUiAction {
    data class SelectBrand(val brand: GuideOemBrand) : IllustratedGuideUiAction
    data object NextStep : IllustratedGuideUiAction
    data object Skip : IllustratedGuideUiAction
    data object Dismiss : IllustratedGuideUiAction
}

sealed interface IllustratedGuideUiEvent {
    data object Finished : IllustratedGuideUiEvent
    data object Dismiss : IllustratedGuideUiEvent
}
