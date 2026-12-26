package id.peta.nav.feature.onboarding

import androidx.compose.runtime.Immutable
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.model.WatchBrand

/** How a watch family receives navigation: direct watch SDK or notification re-posting. */
enum class BrandConnectionMode {
    DIRECT_SDK,
    RE_POSTER,
}

@Immutable
data class WatchBrandUi(
    val brand: WatchBrand,
    val nameKey: LangKeys,
    val descriptionKey: LangKeys,
    val mode: BrandConnectionMode,
    val recommended: Boolean = false,
)

@Immutable
data class WatchBrandUiState(
    val locale: AppLocale = AppLocale.ID,
    val brands: List<WatchBrandUi> = defaultBrands,
    val selectedBrand: WatchBrand? = null,
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): WatchBrandUiState =
            WatchBrandUiState(locale = locale)
    }
}

private val defaultBrands: List<WatchBrandUi> = listOf(
    WatchBrandUi(
        brand = WatchBrand.WEAR_OS,
        nameKey = LangKeys.BRAND_WEAR_NAME,
        descriptionKey = LangKeys.BRAND_WEAR_DESC,
        mode = BrandConnectionMode.DIRECT_SDK,
        recommended = true,
    ),
    WatchBrandUi(
        brand = WatchBrand.GARMIN,
        nameKey = LangKeys.BRAND_GARMIN_NAME,
        descriptionKey = LangKeys.BRAND_GARMIN_DESC,
        mode = BrandConnectionMode.DIRECT_SDK,
    ),
    WatchBrandUi(
        brand = WatchBrand.HUAWEI,
        nameKey = LangKeys.BRAND_HUAWEI_NAME,
        descriptionKey = LangKeys.BRAND_HUAWEI_DESC,
        mode = BrandConnectionMode.DIRECT_SDK,
    ),
    WatchBrandUi(
        brand = WatchBrand.AMAZFIT,
        nameKey = LangKeys.BRAND_AMAZFIT_NAME,
        descriptionKey = LangKeys.BRAND_AMAZFIT_DESC,
        mode = BrandConnectionMode.DIRECT_SDK,
    ),
    WatchBrandUi(
        brand = WatchBrand.UNIVERSAL_REPOSTER,
        nameKey = LangKeys.BRAND_LITE_NAME,
        descriptionKey = LangKeys.BRAND_LITE_DESC,
        mode = BrandConnectionMode.RE_POSTER,
    ),
)

sealed interface WatchBrandUiAction {
    data class SelectBrand(val brand: WatchBrand) : WatchBrandUiAction
}

sealed interface WatchBrandUiEvent {
    data object OpenNearbyWatches : WatchBrandUiEvent
    data object OpenConnection : WatchBrandUiEvent
}
