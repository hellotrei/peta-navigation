package id.peta.nav.feature.home

import androidx.compose.runtime.Immutable
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys

@Immutable
data class DiagnosticRowUi(
    val id: String,
    val labelKey: LangKeys,
    val isHealthy: Boolean,
)

@Immutable
data class HomeUiState(
    val locale: AppLocale,
    val oemLabel: String,
    val diagnostics: List<DiagnosticRowUi>,
    val showDisclosure: Boolean = false,
) {
    companion object {
        fun placeholder(
            locale: AppLocale = AppLocale.ID,
            oemLabel: String = "ANDROID",
        ): HomeUiState = HomeUiState(
            locale = locale,
            oemLabel = oemLabel,
            diagnostics = listOf(
                DiagnosticRowUi(id = "notif", labelKey = LangKeys.HOME_DIAG_NOTIF_ACCESS, isHealthy = false),
                DiagnosticRowUi(id = "battery", labelKey = LangKeys.HOME_DIAG_BATTERY_OPT, isHealthy = false),
                DiagnosticRowUi(id = "watch", labelKey = LangKeys.HOME_DIAG_WATCH_LINK, isHealthy = false),
            ),
        )
    }
}

sealed interface HomeUiAction {
    data object RunPocketPing : HomeUiAction
    data object OpenOemWizard : HomeUiAction
    data object ToggleLocale : HomeUiAction
    data object RequestNotifDisclosure : HomeUiAction
    data object DismissDisclosure : HomeUiAction
    data object AcceptDisclosure : HomeUiAction
}

sealed interface HomeUiEvent {
    data class ShowMessage(val key: LangKeys) : HomeUiEvent
}
