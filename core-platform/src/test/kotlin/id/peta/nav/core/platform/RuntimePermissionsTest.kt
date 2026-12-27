package id.peta.nav.core.platform

import android.Manifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuntimePermissionsTest {

    @Test
    fun `bluetooth permissions follow API 31 split with zero restricted permissions`() {
        assertTrue(RuntimePermissions.bluetoothPermissions(26).isEmpty())
        assertTrue(RuntimePermissions.bluetoothPermissions(30).isEmpty())

        listOf(31, 33, 36, 37).forEach { sdk ->
            val perms = RuntimePermissions.bluetoothPermissions(sdk)
            assertEquals(
                listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT),
                perms,
            )
            assertFalse(Manifest.permission.ACCESS_FINE_LOCATION in perms)
            assertFalse(Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS in perms)
        }
    }

    @Test
    fun `notification permissions follow API 33 split with zero restricted permissions`() {
        assertTrue(RuntimePermissions.notificationPermissions(26).isEmpty())
        assertTrue(RuntimePermissions.notificationPermissions(32).isEmpty())

        listOf(33, 36, 37).forEach { sdk ->
            val perms = RuntimePermissions.notificationPermissions(sdk)
            assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), perms)
            assertFalse(Manifest.permission.ACCESS_FINE_LOCATION in perms)
            assertFalse(Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS in perms)
        }
    }

    @Test
    fun `missingPermissions and areAllGranted evaluate predicate cleanly`() {
        val required = listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)

        assertEquals(
            listOf(Manifest.permission.BLUETOOTH_SCAN),
            RuntimePermissions.missingPermissions(required) { it == Manifest.permission.BLUETOOTH_CONNECT },
        )
        assertFalse(
            RuntimePermissions.areAllGranted(required) { it == Manifest.permission.BLUETOOTH_CONNECT },
        )
        assertTrue(RuntimePermissions.missingPermissions(required) { true }.isEmpty())
        assertTrue(RuntimePermissions.areAllGranted(required) { true })
    }

    @Test
    fun `liveUpdatesReady requires both post notifications and promoted notifications`() {
        fun snap(post: Boolean, promoted: Boolean) = PermissionSnapshot(
            notificationAccess = false,
            postNotificationsGranted = post,
            promotedNotificationsAllowed = promoted,
            bluetoothGranted = false,
            batteryUnrestricted = false,
            appNotPaused = false,
            mapsInstalled = false,
        )

        assertFalse(snap(post = false, promoted = false).liveUpdatesReady)
        assertFalse(snap(post = true, promoted = false).liveUpdatesReady)
        assertFalse(snap(post = false, promoted = true).liveUpdatesReady)
        assertTrue(snap(post = true, promoted = true).liveUpdatesReady)
    }
}
