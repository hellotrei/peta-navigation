package id.peta.nav.core.platform

import android.Manifest
import android.os.Build

/**
 * Pure JVM-testable Phase 1A runtime permission policy.
 * Never requests ACCESS_FINE_LOCATION, ACCESS_BACKGROUND_LOCATION, SYSTEM_ALERT_WINDOW,
 * or REQUEST_IGNORE_BATTERY_OPTIMIZATIONS.
 */
object RuntimePermissions {
    const val API_AUTO_REVOKE: Int = Build.VERSION_CODES.R
    const val API_BLUETOOTH_RUNTIME: Int = Build.VERSION_CODES.S
    const val API_POST_NOTIFICATIONS: Int = Build.VERSION_CODES.TIRAMISU
    const val API_PROMOTED_NOTIFICATIONS: Int = Build.VERSION_CODES.BAKLAVA
    const val PACKAGE_GOOGLE_MAPS: String = "com.google.android.apps.maps"

    fun bluetoothPermissions(sdkInt: Int = Build.VERSION.SDK_INT): List<String> =
        if (sdkInt >= API_BLUETOOTH_RUNTIME) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
            )
        } else {
            emptyList()
        }

    fun notificationPermissions(sdkInt: Int = Build.VERSION.SDK_INT): List<String> =
        if (sdkInt >= API_POST_NOTIFICATIONS) {
            listOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyList()
        }

    fun missingPermissions(
        required: List<String>,
        isGranted: (String) -> Boolean,
    ): List<String> = required.filterNot(isGranted)

    fun areAllGranted(
        required: List<String>,
        isGranted: (String) -> Boolean,
    ): Boolean = required.all(isGranted)
}
