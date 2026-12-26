package id.peta.nav.shared.i18n

enum class AppLocale {
    ID,
    EN,
}

/**
 * Single source of truth for UI localization keys across Android, Wear OS, iOS, and watchOS.
 * Notification matching keywords belong in OTA ParserRuleset, NOT here.
 */
enum class LangKeys {
    APP_NAME,
    HOME_TITLE,
    HOME_SUBTITLE,
    HOME_STATUS_READY,
    HOME_WATCH_SECTION_TITLE,
    HOME_DIAG_NOTIF_ACCESS,
    HOME_DIAG_BATTERY_OPT,
    HOME_DIAG_WATCH_LINK,
    HOME_CTA_RUN_PING,
    HOME_CTA_OPEN_WIZARD,
    HOME_PING_SENT_MSG,
    HOME_WIZARD_PLACEHOLDER_MSG,
    COMMON_OK,
    COMMON_NEEDS_SETUP,
    COMMON_CANCEL,
    DISCLOSURE_NOTIF_TITLE,
    DISCLOSURE_NOTIF_BODY,
    DISCLOSURE_NOTIF_ACCEPT,
    WEAR_HUD_READY,
    WEAR_HUD_WAITING,
}

object LangProvider {
    fun get(key: LangKeys, locale: AppLocale = AppLocale.ID): String = when (locale) {
        AppLocale.ID -> id(key)
        AppLocale.EN -> en(key)
    }

    private fun id(key: LangKeys): String = when (key) {
        LangKeys.APP_NAME -> "Peta"
        LangKeys.HOME_TITLE -> "Peta Navigasi Jam"
        LangKeys.HOME_SUBTITLE -> "Navigasi pocket-locked hemat baterai & tahan layar mati."
        LangKeys.HOME_STATUS_READY -> "Siap Uji Koneksi"
        LangKeys.HOME_WATCH_SECTION_TITLE -> "Diagnostik Kesiapan"
        LangKeys.HOME_DIAG_NOTIF_ACCESS -> "Akses Notifikasi Google Maps"
        LangKeys.HOME_DIAG_BATTERY_OPT -> "Pengecualian Optimasi Baterai"
        LangKeys.HOME_DIAG_WATCH_LINK -> "Koneksi Smartwatch"
        LangKeys.HOME_CTA_RUN_PING -> "Uji Ping Kunci Layar"
        LangKeys.HOME_CTA_OPEN_WIZARD -> "Panduan Baterai OEM"
        LangKeys.HOME_PING_SENT_MSG -> "Sinyal uji ping terkirim ke adapter."
        LangKeys.HOME_WIZARD_PLACEHOLDER_MSG -> "Wizard baterai OEM disiapkan di Fase 1A."
        LangKeys.COMMON_OK -> "Aktif"
        LangKeys.COMMON_NEEDS_SETUP -> "Perlu Setup"
        LangKeys.COMMON_CANCEL -> "Batal"
        LangKeys.DISCLOSURE_NOTIF_TITLE -> "Izin Akses Notifikasi"
        LangKeys.DISCLOSURE_NOTIF_BODY -> "Peta hanya membaca notifikasi navigasi aktif di RAM lokal untuk dikirim ke jam. Tidak ada nama jalan atau alamat yang disimpan maupun diunggah."
        LangKeys.DISCLOSURE_NOTIF_ACCEPT -> "Lanjutkan"
        LangKeys.WEAR_HUD_READY -> "Siap Navigasi"
        LangKeys.WEAR_HUD_WAITING -> "Menunggu Rute"
    }

    private fun en(key: LangKeys): String = when (key) {
        LangKeys.APP_NAME -> "Peta"
        LangKeys.HOME_TITLE -> "Peta Watch Navigation"
        LangKeys.HOME_SUBTITLE -> "Battery-friendly pocket-locked turn-by-turn navigation."
        LangKeys.HOME_STATUS_READY -> "Ready for Connection Test"
        LangKeys.HOME_WATCH_SECTION_TITLE -> "Readiness Diagnostics"
        LangKeys.HOME_DIAG_NOTIF_ACCESS -> "Google Maps Notification Access"
        LangKeys.HOME_DIAG_BATTERY_OPT -> "Battery Optimization Exemption"
        LangKeys.HOME_DIAG_WATCH_LINK -> "Smartwatch Connection"
        LangKeys.HOME_CTA_RUN_PING -> "Run Pocket Lock Ping"
        LangKeys.HOME_CTA_OPEN_WIZARD -> "OEM Battery Wizard"
        LangKeys.HOME_PING_SENT_MSG -> "Test ping dispatched to transport adapter."
        LangKeys.HOME_WIZARD_PLACEHOLDER_MSG -> "OEM battery wizard ships in Phase 1A."
        LangKeys.COMMON_OK -> "OK"
        LangKeys.COMMON_NEEDS_SETUP -> "Setup Needed"
        LangKeys.COMMON_CANCEL -> "Cancel"
        LangKeys.DISCLOSURE_NOTIF_TITLE -> "Notification Access Disclosure"
        LangKeys.DISCLOSURE_NOTIF_BODY -> "Peta reads active turn-by-turn notifications strictly in local RAM to mirror to your watch. No street names or addresses are stored or uploaded."
        LangKeys.DISCLOSURE_NOTIF_ACCEPT -> "Continue"
        LangKeys.WEAR_HUD_READY -> "Nav Ready"
        LangKeys.WEAR_HUD_WAITING -> "Waiting for Route"
    }
}
