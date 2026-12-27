package id.peta.nav.shared.model

/** Active navigation data source shown in the Watch Display customizer. */
enum class WatchSourceMode {
    MIRRORING_MAPS,
    PETA_ROUTE,
}

/** Watch face layout mode (MAP is available on Turn-by-Turn route mode). */
enum class WatchDisplayMode {
    COMPACT,
    MAP,
    HUD,
    AOD,
}

/** Sub-style for the HUD layout; every metric comes strictly from CanonicalNavState. */
enum class WatchHudStyle {
    LANE,
    CAPSULE,
    DIAL,
}

/** Physical bezel geometry of the target smartwatch. */
enum class WatchShape {
    ROUND,
    SQUARE,
}

/** Supported watch model entry for the multi-brand picker modal. */
data class WatchModelOption(
    val id: String,
    val brand: WatchBrand,
    val displayName: String,
    val shape: WatchShape,
)

/** Canonical multi-brand model catalog backing Screen 12 (non-PII static metadata). */
object WatchModelCatalog {
    val options: List<WatchModelOption> = listOf(
        WatchModelOption("watch-wear-7", WatchBrand.WEAR_OS, "Galaxy Watch 7", WatchShape.ROUND),
        WatchModelOption("watch-pixel-3", WatchBrand.WEAR_OS, "Pixel Watch 3", WatchShape.ROUND),
        WatchModelOption("watch-garmin-f7", WatchBrand.GARMIN, "Garmin Fenix 7", WatchShape.ROUND),
        WatchModelOption("watch-garmin-vsq", WatchBrand.GARMIN, "Garmin Venu Sq", WatchShape.SQUARE),
        WatchModelOption("watch-huawei-gt5", WatchBrand.HUAWEI, "HUAWEI Watch GT 5", WatchShape.ROUND),
        WatchModelOption("watch-huawei-fit3", WatchBrand.HUAWEI, "HUAWEI Watch Fit 3", WatchShape.SQUARE),
        WatchModelOption("watch-amazfit-bal", WatchBrand.AMAZFIT, "Amazfit Balance", WatchShape.ROUND),
    )

    val default: WatchModelOption get() = options.first()

    fun find(id: String): WatchModelOption = options.firstOrNull { it.id == id } ?: default
}

/** Text scale preference for the watch HUD (Screen 13). */
enum class WatchTextSize {
    NORMAL,
    LARGE,
}

/** High-contrast primary accent palette for OLED watch faces (Screen 13). */
enum class WatchAccentColor {
    EMERALD,
    CYAN,
    AMBER,
    WHITE,
}

/** Map orientation mode for Fase 1B Turn-by-Turn route display (Screen 15). */
enum class MapOrientation {
    HEADING_UP,
    NORTH_UP,
}

/** Map zoom preset for Fase 1B Turn-by-Turn route display (Screen 15). */
enum class MapZoomLevel {
    FAR,
    MEDIUM,
    NEAR,
}

/** Vector map color profile for Fase 1B Turn-by-Turn route display (Screen 15). */
enum class MapStyleMode {
    DARK,
    CONTRAST,
    SAVER,
}

/** OEM brands featured in the 3-step illustrated battery guide (Screen 16). */
enum class GuideOemBrand {
    XIAOMI,
    SAMSUNG,
    OPPO,
    VIVO,
}
