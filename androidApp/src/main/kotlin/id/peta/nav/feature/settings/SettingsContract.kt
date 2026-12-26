package id.peta.nav.feature.settings

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import id.peta.nav.core.ui.icon.PetaIcons
import id.peta.nav.core.ui.theme.PetaColor
import id.peta.nav.data.UiSessionState
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.i18n.LangKeys

/** Stable row identity; order matches the locked Screen 05 layout. */
enum class SettingsRowId {
    PRO,
    GUIDANCE,
    WATCH_DISPLAY,
    REPOSTER,
    STABILITY,
    LANGUAGE,
    PRIVACY,
    UPDATE,
    ABOUT,
}

@Immutable
data class SettingsRowUi(
    val id: SettingsRowId,
    val icon: ImageVector,
    val badgeColor: Color,
    val titleKey: LangKeys,
    val subtitleKey: LangKeys? = null,
)

@Immutable
data class SettingsGroupUi(
    val titleKey: LangKeys,
    val rows: List<SettingsRowUi>,
)

@Immutable
data class SettingsUiState(
    val locale: AppLocale = AppLocale.ID,
    val groups: List<SettingsGroupUi> = defaultSettingsGroups(),
) {
    companion object {
        fun placeholder(locale: AppLocale = AppLocale.ID): SettingsUiState =
            SettingsUiState(locale = locale)
    }
}

/** Nine distinct glyphs, one per row, per docs/ARCHITECTURE.md §7.4. */
internal fun defaultSettingsGroups(): List<SettingsGroupUi> = listOf(
    SettingsGroupUi(
        titleKey = LangKeys.SETTINGS_GROUP_PLAN,
        rows = listOf(
            SettingsRowUi(
                id = SettingsRowId.PRO,
                icon = PetaIcons.Star,
                badgeColor = PetaColor.BadgeAmber,
                titleKey = LangKeys.SETTINGS_ROW_PRO_TITLE,
                subtitleKey = LangKeys.SETTINGS_ROW_PRO_SUBTITLE,
            ),
        ),
    ),
    SettingsGroupUi(
        titleKey = LangKeys.SETTINGS_GROUP_WATCH,
        rows = listOf(
            SettingsRowUi(
                id = SettingsRowId.GUIDANCE,
                icon = PetaIcons.RouteSign,
                badgeColor = PetaColor.BadgeBlue,
                titleKey = LangKeys.SETTINGS_ROW_GUIDANCE_TITLE,
            ),
            SettingsRowUi(
                id = SettingsRowId.WATCH_DISPLAY,
                icon = PetaIcons.Watch,
                badgeColor = PetaColor.BadgeIndigo,
                titleKey = LangKeys.SETTINGS_ROW_WATCH_DISPLAY_TITLE,
            ),
            SettingsRowUi(
                id = SettingsRowId.REPOSTER,
                icon = PetaIcons.Bell,
                badgeColor = PetaColor.BadgeGreen,
                titleKey = LangKeys.SETTINGS_ROW_REPOSTER_TITLE,
            ),
            SettingsRowUi(
                id = SettingsRowId.STABILITY,
                icon = PetaIcons.ShieldCheck,
                badgeColor = PetaColor.BadgeTeal,
                titleKey = LangKeys.SETTINGS_ROW_STABILITY_TITLE,
            ),
        ),
    ),
    SettingsGroupUi(
        titleKey = LangKeys.SETTINGS_GROUP_APP,
        rows = listOf(
            SettingsRowUi(
                id = SettingsRowId.LANGUAGE,
                icon = PetaIcons.Globe,
                badgeColor = PetaColor.BadgeRose,
                titleKey = LangKeys.SETTINGS_ROW_LANGUAGE_TITLE,
            ),
            SettingsRowUi(
                id = SettingsRowId.PRIVACY,
                icon = PetaIcons.Lock,
                badgeColor = PetaColor.BadgePurple,
                titleKey = LangKeys.SETTINGS_ROW_PRIVACY_TITLE,
            ),
            SettingsRowUi(
                id = SettingsRowId.UPDATE,
                icon = PetaIcons.Refresh,
                badgeColor = PetaColor.BadgeCyan,
                titleKey = LangKeys.SETTINGS_ROW_UPDATE_TITLE,
            ),
            SettingsRowUi(
                id = SettingsRowId.ABOUT,
                icon = PetaIcons.Info,
                badgeColor = PetaColor.BadgeSlate,
                titleKey = LangKeys.SETTINGS_ROW_ABOUT_TITLE,
            ),
        ),
    ),
)

internal fun UiSessionState.toSettingsUiState(): SettingsUiState =
    SettingsUiState(locale = preferences.locale)

sealed interface SettingsUiAction {
    data class OpenRow(val id: SettingsRowId) : SettingsUiAction
}

sealed interface SettingsUiEvent {
    data object OpenPaywall : SettingsUiEvent
    data object OpenGuidance : SettingsUiEvent
    data object OpenWatchDisplay : SettingsUiEvent
    data object OpenReposter : SettingsUiEvent
    data object OpenStability : SettingsUiEvent
    data object OpenLanguage : SettingsUiEvent
    data object OpenPrivacy : SettingsUiEvent
    data object OpenUpdates : SettingsUiEvent
    data object OpenAbout : SettingsUiEvent
}
