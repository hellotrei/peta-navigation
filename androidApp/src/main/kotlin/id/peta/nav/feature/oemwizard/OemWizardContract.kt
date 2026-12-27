package id.peta.nav.feature.oemwizard

import androidx.compose.runtime.Immutable
import id.peta.nav.core.platform.OemManufacturer
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys

@Immutable
data class OemTabUi(
    val oem: OemManufacturer,
    val labelKey: LangKeys,
)

@Immutable
data class OemStepUi(
    val id: Int,
    val titleKey: LangKeys,
    val bodyKey: LangKeys,
    val checked: Boolean = false,
)

@Immutable
data class OemWizardUiState(
    val locale: AppLocale = AppLocale.ID,
    val tabs: List<OemTabUi> = OemWizardContent.tabs,
    val selectedOem: OemManufacturer = OemManufacturer.OTHER,
    val steps: List<OemStepUi> = emptyList(),
    val completed: Boolean = false,
    val systemBatteryExempt: Boolean = false,
) {
    companion object {
        fun placeholder(
            oem: OemManufacturer = OemManufacturer.XIAOMI,
            locale: AppLocale = AppLocale.ID,
            checked: Set<Int> = emptySet(),
        ): OemWizardUiState = OemWizardUiState(
            locale = locale,
            selectedOem = oem,
            steps = OemWizardContent.stepsFor(oem, checked),
            completed = checked.size == OemWizardContent.STEP_COUNT,
        )
    }
}

sealed interface OemWizardUiAction {
    data class SelectOem(val oem: OemManufacturer) : OemWizardUiAction
    data class ToggleStep(val stepId: Int) : OemWizardUiAction
    data object OpenSystemSettings : OemWizardUiAction
}

sealed interface OemWizardUiEvent {
    data class OpenBatterySettings(val oem: OemManufacturer) : OemWizardUiEvent
}

/** Static OEM tab + step copy mapping paired with safe OEM battery settings launch intents. */
internal object OemWizardContent {
    const val STEP_COUNT = 3

    val tabs: List<OemTabUi> = listOf(
        OemTabUi(OemManufacturer.XIAOMI, LangKeys.OEM_WIZARD_TAB_XIAOMI),
        OemTabUi(OemManufacturer.SAMSUNG, LangKeys.OEM_WIZARD_TAB_SAMSUNG),
        OemTabUi(OemManufacturer.OPPO_REALME, LangKeys.OEM_WIZARD_TAB_OPPO),
        OemTabUi(OemManufacturer.VIVO, LangKeys.OEM_WIZARD_TAB_VIVO),
        OemTabUi(OemManufacturer.HUAWEI, LangKeys.OEM_WIZARD_TAB_HUAWEI),
        OemTabUi(OemManufacturer.OTHER, LangKeys.OEM_WIZARD_TAB_GENERIC),
    )

    fun stepsFor(oem: OemManufacturer, checked: Set<Int>): List<OemStepUi> =
        stepKeys(oem).mapIndexed { index, (title, body) ->
            OemStepUi(
                id = index,
                titleKey = title,
                bodyKey = body,
                checked = index in checked,
            )
        }

    private fun stepKeys(oem: OemManufacturer): List<Pair<LangKeys, LangKeys>> = when (oem) {
        OemManufacturer.XIAOMI -> listOf(
            LangKeys.OEM_WIZARD_XIAOMI_STEP1_TITLE to LangKeys.OEM_WIZARD_XIAOMI_STEP1_BODY,
            LangKeys.OEM_WIZARD_XIAOMI_STEP2_TITLE to LangKeys.OEM_WIZARD_XIAOMI_STEP2_BODY,
            LangKeys.OEM_WIZARD_XIAOMI_STEP3_TITLE to LangKeys.OEM_WIZARD_XIAOMI_STEP3_BODY,
        )
        OemManufacturer.SAMSUNG -> listOf(
            LangKeys.OEM_WIZARD_SAMSUNG_STEP1_TITLE to LangKeys.OEM_WIZARD_SAMSUNG_STEP1_BODY,
            LangKeys.OEM_WIZARD_SAMSUNG_STEP2_TITLE to LangKeys.OEM_WIZARD_SAMSUNG_STEP2_BODY,
            LangKeys.OEM_WIZARD_SAMSUNG_STEP3_TITLE to LangKeys.OEM_WIZARD_SAMSUNG_STEP3_BODY,
        )
        OemManufacturer.OPPO_REALME -> listOf(
            LangKeys.OEM_WIZARD_OPPO_STEP1_TITLE to LangKeys.OEM_WIZARD_OPPO_STEP1_BODY,
            LangKeys.OEM_WIZARD_OPPO_STEP2_TITLE to LangKeys.OEM_WIZARD_OPPO_STEP2_BODY,
            LangKeys.OEM_WIZARD_OPPO_STEP3_TITLE to LangKeys.OEM_WIZARD_OPPO_STEP3_BODY,
        )
        OemManufacturer.VIVO -> listOf(
            LangKeys.OEM_WIZARD_VIVO_STEP1_TITLE to LangKeys.OEM_WIZARD_VIVO_STEP1_BODY,
            LangKeys.OEM_WIZARD_VIVO_STEP2_TITLE to LangKeys.OEM_WIZARD_VIVO_STEP2_BODY,
            LangKeys.OEM_WIZARD_VIVO_STEP3_TITLE to LangKeys.OEM_WIZARD_VIVO_STEP3_BODY,
        )
        OemManufacturer.HUAWEI -> listOf(
            LangKeys.OEM_WIZARD_HUAWEI_STEP1_TITLE to LangKeys.OEM_WIZARD_HUAWEI_STEP1_BODY,
            LangKeys.OEM_WIZARD_HUAWEI_STEP2_TITLE to LangKeys.OEM_WIZARD_HUAWEI_STEP2_BODY,
            LangKeys.OEM_WIZARD_HUAWEI_STEP3_TITLE to LangKeys.OEM_WIZARD_HUAWEI_STEP3_BODY,
        )
        OemManufacturer.OTHER -> listOf(
            LangKeys.OEM_WIZARD_GENERIC_STEP1_TITLE to LangKeys.OEM_WIZARD_GENERIC_STEP1_BODY,
            LangKeys.OEM_WIZARD_GENERIC_STEP2_TITLE to LangKeys.OEM_WIZARD_GENERIC_STEP2_BODY,
            LangKeys.OEM_WIZARD_GENERIC_STEP3_TITLE to LangKeys.OEM_WIZARD_GENERIC_STEP3_BODY,
        )
    }
}
