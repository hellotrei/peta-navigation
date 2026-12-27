package id.peta.nav.service

import android.service.notification.NotificationListenerService
import id.peta.nav.PetaApplication
import id.peta.nav.shared.port.LogCategory

/**
 * Minimal zero-PII NotificationListenerService skeleton so Peta appears in Android's
 * Notification Access settings list and syncs live readiness on connect/disconnect.
 */
class PetaNotificationListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        val container = (application as? PetaApplication)?.appContainer ?: return
        container.logger.event(LogCategory.LIFECYCLE, "LISTENER_CONNECTED")
        container.syncSystemReadiness()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        val container = (application as? PetaApplication)?.appContainer ?: return
        container.logger.event(LogCategory.LIFECYCLE, "LISTENER_DISCONNECTED")
        container.syncSystemReadiness()
    }
}
