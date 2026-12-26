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
    NAV_TAB_HOME,
    NAV_TAB_CONNECTION,
    NAV_TAB_SETTINGS,
    COMMON_OK,
    COMMON_NEEDS_SETUP,
    COMMON_CANCEL,
    COMMON_SKIP,
    COMMON_LATER,
    COMMON_CLOSE,
    COMMON_BACK,
    COMMON_SAVE,
    COMMON_RETRY,
    DISCLOSURE_NOTIF_TITLE,
    DISCLOSURE_NOTIF_BODY,
    DISCLOSURE_NOTIF_ACCEPT,
    WELCOME_TITLE,
    WELCOME_SUBTITLE,
    WELCOME_CTA_CONNECT,
    WELCOME_OPTIONS_BRAND_TITLE,
    WELCOME_OPTIONS_REPOSTER_TITLE,
    WELCOME_OPTIONS_REPOSTER_SUBTITLE,
    WELCOME_DEMO_CTA,
    WEAR_HUD_READY,
    WEAR_HUD_WAITING,
    COMMON_COMING_SOON,
}

object LangProvider {
    fun get(key: LangKeys, locale: AppLocale = AppLocale.ID): String = when (locale) {
        AppLocale.ID -> idStrings(key)
        AppLocale.EN -> enStrings(key)
    }
}
