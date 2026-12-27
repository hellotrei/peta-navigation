package id.peta.nav.core.platform

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.SafeLogger

data class ComponentTarget(
    val packageName: String,
    val className: String,
)

/** OEM-specific battery & autostart settings targets; falls back to standard Android settings. */
object OemSettingsTargets {
    fun batteryTargets(oem: OemManufacturer): List<ComponentTarget> = when (oem) {
        OemManufacturer.XIAOMI -> listOf(
            ComponentTarget(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity",
            ),
            ComponentTarget(
                "com.miui.securitycenter",
                "com.miui.powercenter.PowerSettings",
            ),
        )
        OemManufacturer.SAMSUNG -> listOf(
            ComponentTarget(
                "com.samsung.android.lool",
                "com.samsung.android.sm.battery.ui.BatteryActivity",
            ),
            ComponentTarget(
                "com.samsung.android.lool",
                "com.samsung.android.sm.ui.battery.BatteryActivity",
            ),
            ComponentTarget(
                "com.samsung.android.sm_cn",
                "com.samsung.android.sm.ui.ram.AutoRunActivity",
            ),
        )
        OemManufacturer.OPPO_REALME -> listOf(
            ComponentTarget(
                "com.oplus.battery",
                "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity",
            ),
            ComponentTarget(
                "com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            ),
            ComponentTarget(
                "com.oneplus.security",
                "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity",
            ),
        )
        OemManufacturer.VIVO -> listOf(
            ComponentTarget(
                "com.iqoo.secure",
                "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity",
            ),
            ComponentTarget(
                "com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            ),
        )
        OemManufacturer.HUAWEI -> listOf(
            ComponentTarget(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            ),
            ComponentTarget(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.optimize.process.ProtectActivity",
            ),
        )
        OemManufacturer.OTHER -> emptyList()
    }
}

interface SystemSettingsLauncher {
    fun openNotificationListenerSettings(): Boolean
    fun openBatterySettings(oem: OemManufacturer): Boolean
    fun openAppNotificationSettings(packageName: String? = null): Boolean
    fun openPromotedNotificationSettings(): Boolean
    fun openAppDetails(packageName: String? = null): Boolean
}

/** Play-Store-safe settings intents with graceful fallbacks (never uses ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS). */
object SystemSettingsIntents {
    @SuppressLint("QueryPermissionsNeeded")
    private fun canResolve(context: Context, intent: Intent): Boolean =
        intent.resolveActivity(context.packageManager) != null

    fun notificationListenerIntent(
        context: Context,
        listenerComponent: ComponentName? = null,
    ): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && listenerComponent != null) {
            val detailIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    listenerComponent.flattenToString(),
                )
            if (canResolve(context, detailIntent)) return detailIntent
        }
        val listIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        return if (canResolve(context, listIntent)) listIntent else appDetailsIntent(context)
    }

    fun batterySettingsIntent(context: Context, oem: OemManufacturer): Intent {
        OemSettingsTargets.batteryTargets(oem).forEach { target ->
            val oemIntent = Intent().setComponent(ComponentName(target.packageName, target.className))
            if (canResolve(context, oemIntent)) return oemIntent
        }
        val batteryListIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        return if (canResolve(context, batteryListIntent)) batteryListIntent else appDetailsIntent(context)
    }

    fun appNotificationSettingsIntent(
        context: Context,
        packageName: String = context.packageName,
    ): Intent {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        return if (canResolve(context, intent)) intent else appDetailsIntent(context, packageName)
    }

    fun promotedNotificationSettingsIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            val promoIntent = Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            if (canResolve(context, promoIntent)) return promoIntent
        }
        return appNotificationSettingsIntent(context)
    }

    fun appDetailsIntent(
        context: Context,
        packageName: String = context.packageName,
    ): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    )

    fun safeStartActivity(context: Context, intent: Intent, logger: SafeLogger): Boolean {
        val launchIntent = withNewTaskFlagIfNeeded(context, intent)
        val started = startOrNull(context, launchIntent)
        if (started) return true

        if (intent.action != Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
            val fallback = withNewTaskFlagIfNeeded(context, appDetailsIntent(context))
            if (startOrNull(context, fallback)) return true
        }
        logger.event(LogCategory.LIFECYCLE, "SETTINGS_LAUNCH_FAILED")
        return false
    }

    private fun withNewTaskFlagIfNeeded(context: Context, intent: Intent): Intent {
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return intent
    }

    private fun startOrNull(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

class AndroidSystemSettingsLauncher(
    private val context: Context,
    private val listenerComponent: ComponentName?,
    private val logger: SafeLogger,
) : SystemSettingsLauncher {
    override fun openNotificationListenerSettings(): Boolean =
        SystemSettingsIntents.safeStartActivity(
            context = context,
            intent = SystemSettingsIntents.notificationListenerIntent(context, listenerComponent),
            logger = logger,
        )

    override fun openBatterySettings(oem: OemManufacturer): Boolean =
        SystemSettingsIntents.safeStartActivity(
            context = context,
            intent = SystemSettingsIntents.batterySettingsIntent(context, oem),
            logger = logger,
        )

    override fun openAppNotificationSettings(packageName: String?): Boolean =
        SystemSettingsIntents.safeStartActivity(
            context = context,
            intent = SystemSettingsIntents.appNotificationSettingsIntent(
                context = context,
                packageName = packageName ?: context.packageName,
            ),
            logger = logger,
        )

    override fun openPromotedNotificationSettings(): Boolean =
        SystemSettingsIntents.safeStartActivity(
            context = context,
            intent = SystemSettingsIntents.promotedNotificationSettingsIntent(context),
            logger = logger,
        )

    override fun openAppDetails(packageName: String?): Boolean =
        SystemSettingsIntents.safeStartActivity(
            context = context,
            intent = SystemSettingsIntents.appDetailsIntent(
                context = context,
                packageName = packageName ?: context.packageName,
            ),
            logger = logger,
        )
}
