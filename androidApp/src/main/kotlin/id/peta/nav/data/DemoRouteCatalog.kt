package id.peta.nav.data

import id.peta.nav.shared.model.HapticCode
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.NavStateFlags

/** One simulated navigation step; street names stay in RAM only. */
data class DemoRouteStep(
    val maneuver: ManeuverCode,
    val distToTurnMeters: UInt,
    val remainingDistMeters: UInt,
    val etaMinutes: UShort,
    val streetName: String,
    val haptic: HapticCode = HapticCode.NONE,
    val flags: UByte = NavStateFlags.ACTIVE,
)

data class DemoRoute(
    val id: String,
    val steps: List<DemoRouteStep>,
)

/** Built-in short Jakarta demo routes for code-first end-to-end UI flow without watch hardware. */
object DemoRouteCatalog {

    const val SUDIRMAN_ROUNDABOUT = "sudirman_roundabout"
    const val CITY_MULTI_TURN = "city_multi_turn"

    private val ARRIVED_FLAGS: UByte =
        (NavStateFlags.ACTIVE.toInt() or NavStateFlags.ARRIVED.toInt()).toUByte()

    val routes: List<DemoRoute> = listOf(
        DemoRoute(
            id = SUDIRMAN_ROUNDABOUT,
            steps = listOf(
                DemoRouteStep(
                    maneuver = ManeuverCode.ROUNDABOUT_EXIT_1,
                    distToTurnMeters = 420u,
                    remainingDistMeters = 1_950u,
                    etaMinutes = 6u,
                    streetName = "Jl. Jend. Sudirman",
                    haptic = HapticCode.UTURN,
                ),
                DemoRouteStep(
                    maneuver = ManeuverCode.TURN_LEFT,
                    distToTurnMeters = 180u,
                    remainingDistMeters = 1_200u,
                    etaMinutes = 4u,
                    streetName = "Bundaran HI",
                    haptic = HapticCode.LEFT,
                ),
                DemoRouteStep(
                    maneuver = ManeuverCode.STRAIGHT,
                    distToTurnMeters = 95u,
                    remainingDistMeters = 620u,
                    etaMinutes = 2u,
                    streetName = "Jl. M.H. Thamrin",
                ),
                DemoRouteStep(
                    maneuver = ManeuverCode.ARRIVED,
                    distToTurnMeters = 0u,
                    remainingDistMeters = 0u,
                    etaMinutes = 0u,
                    streetName = "",
                    haptic = HapticCode.ARRIVED,
                    flags = ARRIVED_FLAGS,
                ),
            ),
        ),
        DemoRoute(
            id = CITY_MULTI_TURN,
            steps = listOf(
                DemoRouteStep(
                    maneuver = ManeuverCode.SLIGHT_LEFT,
                    distToTurnMeters = 510u,
                    remainingDistMeters = 3_400u,
                    etaMinutes = 11u,
                    streetName = "Jl. Gatot Subroto",
                    haptic = HapticCode.LEFT,
                ),
                DemoRouteStep(
                    maneuver = ManeuverCode.UTURN_RIGHT,
                    distToTurnMeters = 260u,
                    remainingDistMeters = 2_150u,
                    etaMinutes = 8u,
                    streetName = "Jl. HR Rasuna Said",
                    haptic = HapticCode.UTURN,
                ),
                DemoRouteStep(
                    maneuver = ManeuverCode.TURN_RIGHT,
                    distToTurnMeters = 140u,
                    remainingDistMeters = 980u,
                    etaMinutes = 5u,
                    streetName = "Jl. Casablanca",
                    haptic = HapticCode.RIGHT,
                ),
                DemoRouteStep(
                    maneuver = ManeuverCode.TURN_LEFT,
                    distToTurnMeters = 70u,
                    remainingDistMeters = 310u,
                    etaMinutes = 2u,
                    streetName = "Jl. Kebon Sirih",
                    haptic = HapticCode.LEFT,
                ),
                DemoRouteStep(
                    maneuver = ManeuverCode.ARRIVED,
                    distToTurnMeters = 0u,
                    remainingDistMeters = 0u,
                    etaMinutes = 0u,
                    streetName = "",
                    haptic = HapticCode.ARRIVED,
                    flags = ARRIVED_FLAGS,
                ),
            ),
        ),
    )

    fun find(id: String): DemoRoute? = routes.firstOrNull { it.id == id }
}
