package id.peta.nav.feature.pairing

import androidx.compose.runtime.Immutable
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys
import id.peta.nav.shared.model.WatchBrand

/**
 * Simulated nearby discovery row. Non-PII only: model key, platform key, masked address suffix.
 * `ponytail: simulated discovery list, swap for CompanionDeviceManager scan results when BLE lands`
 */
@Immutable
data class NearbyWatchUi(
    val id: String,
    val nameKey: LangKeys,
    val platformKey: LangKeys,
    val maskedAddress: String,
    val brand: WatchBrand,
    val negotiatedMtu: Int,
    val companionSupported: Boolean,
)

@Immutable
data class NearbyWatchesUiState(
    val locale: AppLocale = AppLocale.ID,
    val watches: List<NearbyWatchUi> = defaultWatches,
    val scanning: Boolean = true,
    val selectedId: String? = null,
    val bluetoothPermissionRequired: Boolean = false,
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): NearbyWatchesUiState =
            NearbyWatchesUiState(locale = locale)
    }
}

private val defaultWatches: List<NearbyWatchUi> = listOf(
    NearbyWatchUi(
        id = "watch-wear",
        nameKey = LangKeys.PAIRING_DEVICE_WEAR,
        platformKey = LangKeys.PAIRING_PLATFORM_WEAR_OS,
        maskedAddress = "…BE:00",
        brand = WatchBrand.WEAR_OS,
        negotiatedMtu = 247,
        companionSupported = true,
    ),
    NearbyWatchUi(
        id = "watch-sport",
        nameKey = LangKeys.PAIRING_DEVICE_SPORT,
        platformKey = LangKeys.PAIRING_PLATFORM_BLE,
        maskedAddress = "…9D:F7",
        brand = WatchBrand.GARMIN,
        negotiatedMtu = 20,
        companionSupported = true,
    ),
    NearbyWatchUi(
        id = "watch-round",
        nameKey = LangKeys.PAIRING_DEVICE_ROUND,
        platformKey = LangKeys.PAIRING_PLATFORM_BLE,
        maskedAddress = "…FD:F5",
        brand = WatchBrand.HUAWEI,
        negotiatedMtu = 20,
        companionSupported = true,
    ),
    NearbyWatchUi(
        id = "watch-square",
        nameKey = LangKeys.PAIRING_DEVICE_SQUARE,
        platformKey = LangKeys.PAIRING_PLATFORM_BLE,
        maskedAddress = "…79:A9",
        brand = WatchBrand.AMAZFIT,
        negotiatedMtu = 20,
        companionSupported = false,
    ),
    NearbyWatchUi(
        id = "watch-lite",
        nameKey = LangKeys.PAIRING_DEVICE_LITE,
        platformKey = LangKeys.PAIRING_PLATFORM_BLE,
        maskedAddress = "…4B:8A",
        brand = WatchBrand.UNIVERSAL_REPOSTER,
        negotiatedMtu = 20,
        companionSupported = false,
    ),
)

sealed interface NearbyWatchesUiAction {
    data class SelectWatch(val watchId: String) : NearbyWatchesUiAction
    data class PermissionResult(val allGranted: Boolean) : NearbyWatchesUiAction
    data object Rescan : NearbyWatchesUiAction
    data object Skip : NearbyWatchesUiAction
    data object Close : NearbyWatchesUiAction
}

sealed interface NearbyWatchesUiEvent {
    data class RequestBluetoothPermissions(val permissions: List<String>) : NearbyWatchesUiEvent
}
