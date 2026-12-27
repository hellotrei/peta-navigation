package id.peta.nav.data

import id.peta.nav.core.platform.PermissionSnapshot
import id.peta.nav.shared.engine.StoppedBy
import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.model.CanonicalNavState
import id.peta.nav.shared.model.DemoRoute
import id.peta.nav.shared.model.DemoRouteCatalog
import id.peta.nav.shared.model.GuideOemBrand
import id.peta.nav.shared.model.MapOrientation
import id.peta.nav.shared.model.MapStyleMode
import id.peta.nav.shared.model.MapZoomLevel
import id.peta.nav.shared.model.PairedDevice
import id.peta.nav.shared.model.WatchAccentColor
import id.peta.nav.shared.model.WatchBrand
import id.peta.nav.shared.model.WatchDisplayMode
import id.peta.nav.shared.model.WatchHudStyle
import id.peta.nav.shared.model.WatchModelCatalog
import id.peta.nav.shared.model.WatchSourceMode
import id.peta.nav.shared.model.WatchTextSize
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT,
}

/** Simulated plan switch until Play Billing lands. */
enum class PaywallPlan {
    FREE,
    PRO_MONTHLY,
    PRO_ANNUAL,
    MIRRORING_PASS,
}

/** Non-PII readiness toggles for the home diagnostics checklist. */
data class SessionReadiness(
    val notificationAccess: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val watchLinked: Boolean = false,
    val mapsChannelReady: Boolean = false,
    val appNotPaused: Boolean = false,
    val liveUpdatesReady: Boolean = false,
    val pocketTestPassed: Boolean = false,
    val bluetoothPermissionsGranted: Boolean = false,
)

data class SessionPreferences(
    val reposterEnabled: Boolean = true,
    val asciiMode: Boolean = false,
    val hapticEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val locale: AppLocale = AppLocale.ID,
    val watchAmbient: Boolean = false,
    val streetTwoLines: Boolean = true,
    val useMiles: Boolean = false,
    val telemetryOptIn: Boolean = false,
    val watchSourceMode: WatchSourceMode = WatchSourceMode.MIRRORING_MAPS,
    val watchDisplayMode: WatchDisplayMode = WatchDisplayMode.COMPACT,
    val watchHudStyle: WatchHudStyle = WatchHudStyle.LANE,
    val showCenterEta: Boolean = true,
    val showRingProgress: Boolean = true,
    val showStreetBottom: Boolean = true,
    val selectedWatchModelId: String = WatchModelCatalog.default.id,
    val watchTextSize: WatchTextSize = WatchTextSize.NORMAL,
    val watchAccentColor: WatchAccentColor = WatchAccentColor.EMERALD,
    val boldDistance: Boolean = true,
    val showClock: Boolean = true,
    val showEta: Boolean = true,
    val showRemainingDistance: Boolean = true,
    val showStepIndex: Boolean = false,
    val showHapticBadge: Boolean = true,
    val mapOrientation: MapOrientation = MapOrientation.HEADING_UP,
    val mapZoomLevel: MapZoomLevel = MapZoomLevel.MEDIUM,
    val mapStyleMode: MapStyleMode = MapStyleMode.DARK,
    val autoAodOnMap: Boolean = true,
    val hideSmallLabels: Boolean = true,
    val guideOemBrand: GuideOemBrand = GuideOemBrand.XIAOMI,
    val rulesetRolledBack: Boolean = false,
)

/** Active demo trip step plus its canonical nav state (RAM-only). */
data class DemoNavSnapshot(
    val routeId: String,
    val stepIndex: Int,
    val stepCount: Int,
    val nav: CanonicalNavState,
    val startedMonoMs: Long = 0L,
)

/** Anonymous end-of-trip metrics kept after the route steps leave RAM. */
data class TripSummary(
    val durationMs: Long,
    val distanceMeters: UInt,
    val turnCount: Int,
    val stoppedBy: StoppedBy,
)

data class UiSessionState(
    val pairedWatch: PairedDevice? = null,
    val selectedBrand: WatchBrand? = null,
    val readiness: SessionReadiness = SessionReadiness(),
    val preferences: SessionPreferences = SessionPreferences(),
    val activeDemo: DemoNavSnapshot? = null,
    val tripSummary: TripSummary? = null,
    val entitlement: PaywallPlan = PaywallPlan.FREE,
)

/**
 * RAM-only StateFlow store for Android UI previews/demo flow.
 * ponytail: in-memory only (no SQLDelight/prefs), swap in persistence when onboarding APIs land.
 */
class UiSessionStore(
    private val clock: MonotonicClock,
    private val logger: SafeLogger,
    private val demoSessionId: UShort = 1u,
) {

    private val _state = MutableStateFlow(UiSessionState())
    val state: StateFlow<UiSessionState> = _state.asStateFlow()

    private var seq: UByte = 0u

    fun pairWatch(
        id: String,
        brand: WatchBrand,
        displayName: String,
        negotiatedMtu: Int,
        watchAppVersion: String? = null,
    ) {
        _state.update {
            it.copy(
                pairedWatch = PairedDevice(
                    id = id,
                    brand = brand,
                    displayName = displayName,
                    negotiatedMtu = negotiatedMtu,
                    watchAppVersion = watchAppVersion,
                ),
                readiness = it.readiness.copy(watchLinked = true),
            )
        }
        logger.event(
            LogCategory.LIFECYCLE,
            "WATCH_PAIRED",
            mapOf("brand" to brand.ordinal.toLong(), "mtu" to negotiatedMtu.toLong()),
        )
    }

    fun unpairWatch() {
        _state.update {
            it.copy(
                pairedWatch = null,
                readiness = it.readiness.copy(watchLinked = false),
            )
        }
        logger.event(LogCategory.LIFECYCLE, "WATCH_UNPAIRED")
    }

    /** Records the picked watch family; only the universal re-poster brand turns re-poster on. */
    fun selectBrand(brand: WatchBrand) {
        _state.update {
            it.copy(
                selectedBrand = brand,
                preferences = it.preferences.copy(
                    reposterEnabled = brand == WatchBrand.UNIVERSAL_REPOSTER,
                ),
            )
        }
        logger.event(
            LogCategory.LIFECYCLE,
            "BRAND_SELECTED",
            mapOf("brand" to brand.ordinal.toLong()),
        )
    }

    fun setNotificationAccess(granted: Boolean) {
        _state.update { it.copy(readiness = it.readiness.copy(notificationAccess = granted)) }
    }

    fun setBatteryUnrestricted(granted: Boolean) {
        _state.update { it.copy(readiness = it.readiness.copy(batteryUnrestricted = granted)) }
    }

    fun setWatchLinked(linked: Boolean) {
        _state.update { it.copy(readiness = it.readiness.copy(watchLinked = linked)) }
    }

    fun setBluetoothPermissionsGranted(granted: Boolean) {
        _state.update { it.copy(readiness = it.readiness.copy(bluetoothPermissionsGranted = granted)) }
    }

    /** Syncs readiness indicators from a live read-only OS [PermissionSnapshot]. */
    fun syncFromSystem(snapshot: PermissionSnapshot) {
        _state.update {
            it.copy(
                readiness = it.readiness.copy(
                    notificationAccess = snapshot.notificationAccess,
                    batteryUnrestricted = snapshot.batteryUnrestricted,
                    mapsChannelReady = snapshot.mapsInstalled,
                    appNotPaused = snapshot.appNotPaused,
                    liveUpdatesReady = snapshot.liveUpdatesReady,
                    bluetoothPermissionsGranted = snapshot.bluetoothGranted,
                ),
            )
        }
        logger.event(
            LogCategory.DIAGNOSTICS,
            "SYSTEM_READINESS_SYNCED",
            mapOf(
                "notif" to if (snapshot.notificationAccess) 1L else 0L,
                "battery" to if (snapshot.batteryUnrestricted) 1L else 0L,
                "bt" to if (snapshot.bluetoothGranted) 1L else 0L,
                "live" to if (snapshot.liveUpdatesReady) 1L else 0L,
            ),
        )
    }

    /** Marks the 10-second pocket lock test as passed; setup is complete once true. */
    fun setPocketTestPassed(passed: Boolean) {
        _state.update { it.copy(readiness = it.readiness.copy(pocketTestPassed = passed)) }
    }

    /** Simulated readiness checks for UI preview until real system probes land. */
    fun updateReadiness(transform: (SessionReadiness) -> SessionReadiness) {
        _state.update { it.copy(readiness = transform(it.readiness)) }
    }

    /**
     * Non-blocking onResume probe: logs an anonymous event when a paired watch
     * is no longer reported linked. Safe before pairing.
     */
    fun onAppResumed() {
        val current = _state.value
        if (current.pairedWatch != null && !current.readiness.watchLinked) {
            logger.event(
                LogCategory.LIFECYCLE,
                "WATCH_LINK_DROPPED",
                mapOf("mono_ms" to clock.nowMs()),
            )
        }
    }

    /** Simulated entitlement badge toggle; real Play Billing replaces this later. */
    fun setEntitlement(plan: PaywallPlan) {
        _state.update { it.copy(entitlement = plan) }
        logger.event(
            LogCategory.LIFECYCLE,
            "ENTITLEMENT_SIMULATED",
            mapOf("plan" to plan.ordinal.toLong()),
        )
    }

    fun updatePreferences(transform: (SessionPreferences) -> SessionPreferences) {
        _state.update { it.copy(preferences = transform(it.preferences)) }
    }

    /** Starts simulated navigation for a catalog route; returns false for unknown route ids. */
    fun startDemo(routeId: String): Boolean {
        val route = DemoRouteCatalog.find(routeId) ?: return false
        seq = 0u
        val startedAt = clock.nowMs()
        _state.update {
            it.copy(activeDemo = snapshot(route, stepIndex = 0, seqValue = seq, startedMonoMs = startedAt))
        }
        logger.event(
            LogCategory.LIFECYCLE,
            "DEMO_STARTED",
            mapOf("steps" to route.steps.size.toLong()),
        )
        return true
    }

    /** Advances one demo step; returns false when no trip is active or arrival is reached. */
    fun advanceDemo(): Boolean {
        val active = _state.value.activeDemo ?: return false
        val route = DemoRouteCatalog.find(active.routeId) ?: return false
        val nextIndex = active.stepIndex + 1
        if (nextIndex >= route.steps.size) return false
        seq = (seq + 1u).toUByte()
        _state.update {
            it.copy(
                activeDemo = snapshot(
                    route = route,
                    stepIndex = nextIndex,
                    seqValue = seq,
                    startedMonoMs = active.startedMonoMs,
                ),
            )
        }
        logger.event(
            LogCategory.LIFECYCLE,
            "DEMO_ADVANCED",
            mapOf("step" to nextIndex.toLong()),
        )
        return true
    }

    /** Zero-PII RAM eviction of the active demo route snapshot. */
    fun stopDemo() {
        val hadTrip = _state.value.activeDemo != null
        _state.update { it.copy(activeDemo = null) }
        if (hadTrip) {
            logger.event(LogCategory.LIFECYCLE, "DEMO_STOPPED")
        }
    }

    /**
     * Aggregates anonymous trip metrics (duration, distance, turn count, stop reason)
     * then evicts every street name / route step from RAM. Returns the stored summary.
     */
    fun finishDemo(stoppedBy: StoppedBy): TripSummary? {
        val active = _state.value.activeDemo
        val route = active?.let { DemoRouteCatalog.find(it.routeId) }
        if (active != null && route != null) {
            val summary = TripSummary(
                durationMs = (clock.nowMs() - active.startedMonoMs).coerceAtLeast(0L),
                distanceMeters = route.steps.first().remainingDistMeters,
                turnCount = route.steps.size,
                stoppedBy = stoppedBy,
            )
            _state.update { it.copy(activeDemo = null, tripSummary = summary) }
            logger.event(
                LogCategory.LIFECYCLE,
                "DEMO_FINISHED",
                mapOf("turns" to summary.turnCount.toLong()),
            )
        } else if (active != null) {
            _state.update { it.copy(activeDemo = null) }
        }
        return _state.value.tripSummary
    }

    private fun snapshot(
        route: DemoRoute,
        stepIndex: Int,
        seqValue: UByte,
        startedMonoMs: Long,
    ): DemoNavSnapshot {
        val step = route.steps[stepIndex]
        return DemoNavSnapshot(
            routeId = route.id,
            stepIndex = stepIndex,
            stepCount = route.steps.size,
            nav = CanonicalNavState(
                sessionId = demoSessionId,
                seq = seqValue,
                maneuver = step.maneuver,
                distToTurnMeters = step.distToTurnMeters,
                remainingDistMeters = step.remainingDistMeters,
                etaMinutes = step.etaMinutes,
                streetName = step.streetName,
                haptic = step.haptic,
                flags = step.flags,
                monoTimestampMs = clock.nowMs(),
            ),
            startedMonoMs = startedMonoMs,
        )
    }
}
