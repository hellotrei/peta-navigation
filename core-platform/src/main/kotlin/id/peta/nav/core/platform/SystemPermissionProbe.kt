package id.peta.nav.core.platform

import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

data class PermissionSnapshot(
    val notificationAccess: Boolean,
    val postNotificationsGranted: Boolean,
    val promotedNotificationsAllowed: Boolean,
    val bluetoothGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val appNotPaused: Boolean,
    val mapsInstalled: Boolean,
) {
    val liveUpdatesReady: Boolean
        get() = postNotificationsGranted && promotedNotificationsAllowed
}

interface SystemPermissionProbe {
    fun snapshot(): PermissionSnapshot
    fun isGranted(permission: String): Boolean
    fun missingBluetoothPermissions(): List<String>
    fun missingNotificationPermissions(): List<String>
}

/** Live read-only OS readiness probe requiring zero restricted Play Store permissions. */
class AndroidPermissionProbe(
    private val context: Context,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
) : SystemPermissionProbe {

    override fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    override fun missingBluetoothPermissions(): List<String> =
        RuntimePermissions.missingPermissions(
            required = RuntimePermissions.bluetoothPermissions(sdkInt),
            isGranted = ::isGranted,
        )

    override fun missingNotificationPermissions(): List<String> =
        RuntimePermissions.missingPermissions(
            required = RuntimePermissions.notificationPermissions(sdkInt),
            isGranted = ::isGranted,
        )

    override fun snapshot(): PermissionSnapshot {
        val notificationAccess = runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        }.getOrDefault(false)

        val postNotificationsGranted = missingNotificationPermissions().isEmpty()

        val promotedNotificationsAllowed = if (
            sdkInt >= RuntimePermissions.API_PROMOTED_NOTIFICATIONS &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA
        ) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.canPostPromotedNotifications() ?: false
            }.getOrDefault(false)
        } else {
            true
        }

        val bluetoothGranted = missingBluetoothPermissions().isEmpty()

        val batteryUnrestricted = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        }.getOrDefault(false)

        val appNotPaused = if (
            sdkInt >= RuntimePermissions.API_AUTO_REVOKE &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        ) {
            runCatching { context.packageManager.isAutoRevokeWhitelisted }.getOrDefault(false)
        } else {
            true
        }

        val mapsInstalled = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    RuntimePermissions.PACKAGE_GOOGLE_MAPS,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(RuntimePermissions.PACKAGE_GOOGLE_MAPS, 0)
            }
        }.isSuccess

        return PermissionSnapshot(
            notificationAccess = notificationAccess,
            postNotificationsGranted = postNotificationsGranted,
            promotedNotificationsAllowed = promotedNotificationsAllowed,
            bluetoothGranted = bluetoothGranted,
            batteryUnrestricted = batteryUnrestricted,
            appNotPaused = appNotPaused,
            mapsInstalled = mapsInstalled,
        )
    }
}
