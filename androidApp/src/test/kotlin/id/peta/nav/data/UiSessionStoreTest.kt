package id.peta.nav.data

import id.peta.nav.core.platform.PermissionSnapshot
import id.peta.nav.shared.model.DemoRouteCatalog

import id.peta.nav.shared.i18n.AppLocale
import id.peta.nav.shared.model.HapticCode
import id.peta.nav.shared.model.ManeuverCode
import id.peta.nav.shared.model.WatchBrand
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiSessionStoreTest {

    private class FakeClock(var now: Long = 1_000L) : MonotonicClock {
        override fun nowMs(): Long = now
    }

    private data class LogRecord(val category: LogCategory, val code: String, val metrics: Map<String, Long>)

    private class FakeLogger : SafeLogger {
        val records = mutableListOf<LogRecord>()
        override fun event(category: LogCategory, code: String, metrics: Map<String, Long>) {
            records.add(LogRecord(category, code, metrics))
        }
    }

    private fun store(clock: FakeClock = FakeClock(), logger: FakeLogger = FakeLogger()) =
        UiSessionStore(clock = clock, logger = logger)

    @Test
    fun `store starts empty with default preferences`() {
        val state = store().state.value
        assertNull(state.pairedWatch)
        assertNull(state.activeDemo)
        assertFalse(state.readiness.watchLinked)
        assertEquals(SessionPreferences(), state.preferences)
        assertEquals(AppLocale.ID, state.preferences.locale)
    }

    @Test
    fun `pair watch stores metadata and marks watch linked`() {
        val logger = FakeLogger()
        val store = store(logger = logger)

        store.pairWatch(
            id = "watch-01",
            brand = WatchBrand.WEAR_OS,
            displayName = "Jam Pintar",
            negotiatedMtu = 247,
            watchAppVersion = "0.1.0",
        )

        val state = store.state.value
        assertEquals("watch-01", state.pairedWatch?.id)
        assertEquals(WatchBrand.WEAR_OS, state.pairedWatch?.brand)
        assertEquals(247, state.pairedWatch?.negotiatedMtu)
        assertEquals("0.1.0", state.pairedWatch?.watchAppVersion)
        assertTrue(state.readiness.watchLinked)
        assertEquals("WATCH_PAIRED", logger.records.last().code)
        assertFalse(logger.records.last().metrics.containsKey("streetName"))
    }

    @Test
    fun `unpair watch clears metadata and link flag`() {
        val store = store()
        store.pairWatch("watch-01", WatchBrand.GARMIN, "Jam", 20)

        store.unpairWatch()

        assertNull(store.state.value.pairedWatch)
        assertFalse(store.state.value.readiness.watchLinked)
    }

    @Test
    fun `readiness toggles update independently`() {
        val store = store()

        store.setNotificationAccess(true)
        store.setBatteryUnrestricted(true)
        store.setWatchLinked(true)
        store.setNotificationAccess(false)

        val readiness = store.state.value.readiness
        assertFalse(readiness.notificationAccess)
        assertTrue(readiness.batteryUnrestricted)
        assertTrue(readiness.watchLinked)
    }

    @Test
    fun `preferences transform updates reposter ascii haptic theme locale`() {
        val store = store()

        store.updatePreferences {
            it.copy(
                reposterEnabled = false,
                asciiMode = true,
                hapticEnabled = false,
                themeMode = ThemeMode.LIGHT,
                locale = AppLocale.EN,
            )
        }

        val prefs = store.state.value.preferences
        assertFalse(prefs.reposterEnabled)
        assertTrue(prefs.asciiMode)
        assertFalse(prefs.hapticEnabled)
        assertEquals(ThemeMode.LIGHT, prefs.themeMode)
        assertEquals(AppLocale.EN, prefs.locale)
    }

    @Test
    fun `unknown demo route id is rejected`() {
        val store = store()
        assertFalse(store.startDemo("tidak_ada"))
        assertNull(store.state.value.activeDemo)
    }

    @Test
    fun `demo route catalog exposes two jakarta routes`() {
        assertEquals(2, DemoRouteCatalog.routes.size)
        DemoRouteCatalog.routes.forEach { route ->
            assertTrue(route.steps.size >= 3)
            assertEquals(ManeuverCode.ARRIVED, route.steps.last().maneuver)
        }
        assertNotNull(DemoRouteCatalog.find(DemoRouteCatalog.SUDIRMAN_ROUNDABOUT))
        assertNotNull(DemoRouteCatalog.find(DemoRouteCatalog.CITY_MULTI_TURN))
    }

    @Test
    fun `start demo uses monotonic timestamp and first step`() {
        val clock = FakeClock(now = 4_500L)
        val store = store(clock = clock)

        assertTrue(store.startDemo(DemoRouteCatalog.SUDIRMAN_ROUNDABOUT))

        val active = store.state.value.activeDemo
        assertNotNull(active)
        assertEquals(0, active?.stepIndex)
        assertEquals(4, active?.stepCount)
        assertEquals(ManeuverCode.ROUNDABOUT_EXIT_1, active?.nav?.maneuver)
        assertEquals(HapticCode.UTURN, active?.nav?.haptic)
        assertEquals("Jl. Jend. Sudirman", active?.nav?.streetName)
        assertEquals(4_500L, active?.nav?.monoTimestampMs)
        assertEquals(0u.toUByte(), active?.nav?.seq)
    }

    @Test
    fun `advance demo walks steps, increments seq and stops at arrival`() {
        val clock = FakeClock(now = 1_000L)
        val store = store(clock = clock)
        store.startDemo(DemoRouteCatalog.SUDIRMAN_ROUNDABOUT)

        clock.now = 2_000L
        assertTrue(store.advanceDemo())
        var active = store.state.value.activeDemo
        assertEquals(1, active?.stepIndex)
        assertEquals(1u.toUByte(), active?.nav?.seq)
        assertEquals(2_000L, active?.nav?.monoTimestampMs)

        clock.now = 3_000L
        assertTrue(store.advanceDemo())
        clock.now = 4_000L
        assertTrue(store.advanceDemo())
        active = store.state.value.activeDemo
        assertEquals(ManeuverCode.ARRIVED, active?.nav?.maneuver)
        assertEquals(3u.toUByte(), active?.nav?.seq)

        assertFalse(store.advanceDemo())
        assertEquals(3, store.state.value.activeDemo?.stepIndex)
    }

    @Test
    fun `advance demo without active trip is a no-op`() {
        val store = store()
        assertFalse(store.advanceDemo())
        assertNull(store.state.value.activeDemo)
    }

    @Test
    fun `stop demo evicts canonical nav state from RAM but keeps non-PII watch`() {
        val logger = FakeLogger()
        val store = store(logger = logger)
        store.pairWatch("watch-01", WatchBrand.WEAR_OS, "Jam", 247)
        store.startDemo(DemoRouteCatalog.CITY_MULTI_TURN)

        store.stopDemo()

        assertNull(store.state.value.activeDemo)
        assertNotNull(store.state.value.pairedWatch)
        assertEquals("DEMO_STOPPED", logger.records.last().code)
        assertFalse(logger.records.last().metrics.containsKey("streetName"))
    }

    @Test
    fun `on app resumed is a no-op before pairing`() {
        val logger = FakeLogger()
        val store = store(logger = logger)

        store.onAppResumed()

        assertTrue(logger.records.isEmpty())
    }

    @Test
    fun `on app resumed logs watch link dropped for unlinked paired watch`() {
        val logger = FakeLogger()
        val store = store(logger = logger)
        store.pairWatch("watch-01", WatchBrand.WEAR_OS, "Jam", 247)
        store.setWatchLinked(false)
        logger.records.clear()

        store.onAppResumed()

        assertEquals(1, logger.records.size)
        assertEquals("WATCH_LINK_DROPPED", logger.records.single().code)
        assertEquals(LogCategory.LIFECYCLE, logger.records.single().category)
    }

    @Test
    fun `on app resumed stays quiet while paired watch stays linked`() {
        val logger = FakeLogger()
        val store = store(logger = logger)
        store.pairWatch("watch-01", WatchBrand.WEAR_OS, "Jam", 247)
        logger.records.clear()

        store.onAppResumed()

        assertTrue(logger.records.isEmpty())
    }

    @Test
    fun `restart demo resets step index and sequence`() {
        val store = store()
        store.startDemo(DemoRouteCatalog.CITY_MULTI_TURN)
        store.advanceDemo()
        store.advanceDemo()

        store.startDemo(DemoRouteCatalog.SUDIRMAN_ROUNDABOUT)

        val active = store.state.value.activeDemo
        assertEquals(DemoRouteCatalog.SUDIRMAN_ROUNDABOUT, active?.routeId)
        assertEquals(0, active?.stepIndex)
        assertEquals(0u.toUByte(), active?.nav?.seq)
    }

    @Test
    fun `set bluetooth permissions granted updates readiness flag`() {
        val store = store()
        assertFalse(store.state.value.readiness.bluetoothPermissionsGranted)

        store.setBluetoothPermissionsGranted(true)
        assertTrue(store.state.value.readiness.bluetoothPermissionsGranted)

        store.setBluetoothPermissionsGranted(false)
        assertFalse(store.state.value.readiness.bluetoothPermissionsGranted)
    }

    @Test
    fun `sync from system updates all readiness fields and logs anonymized metrics`() {
        val logger = FakeLogger()
        val store = store(logger = logger)

        store.syncFromSystem(
            PermissionSnapshot(
                notificationAccess = true,
                postNotificationsGranted = true,
                promotedNotificationsAllowed = true,
                bluetoothGranted = true,
                batteryUnrestricted = true,
                appNotPaused = true,
                mapsInstalled = true,
            ),
        )

        val readiness = store.state.value.readiness
        assertTrue(readiness.notificationAccess)
        assertTrue(readiness.batteryUnrestricted)
        assertTrue(readiness.mapsChannelReady)
        assertTrue(readiness.appNotPaused)
        assertTrue(readiness.liveUpdatesReady)
        assertTrue(readiness.bluetoothPermissionsGranted)
        val record = logger.records.last()
        assertEquals(LogCategory.DIAGNOSTICS, record.category)
        assertEquals("SYSTEM_READINESS_SYNCED", record.code)
        assertEquals(mapOf("notif" to 1L, "battery" to 1L, "bt" to 1L, "live" to 1L), record.metrics)
        assertFalse(record.metrics.containsKey("streetName"))
    }
}
