package com.floatingisland.app.events

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.floatingisland.app.FloatingIslandApp

/**
 * System entry point for notification access. Delegates every callback to [AppGraph], which does the
 * filtering, grouping and mapping to island models. Declared in the manifest with
 * BIND_NOTIFICATION_LISTENER_SERVICE; the user enables it in "Notification access" (or via adb
 * `cmd notification allow_listener`).
 */
class IslandNotificationListenerService : NotificationListenerService() {

    private val graph: AppGraph get() = (application as FloatingIslandApp).graph

    override fun onListenerConnected() {
        super.onListenerConnected()
        graph.onListenerConnected(this)
    }

    override fun onListenerDisconnected() {
        graph.onListenerDisconnected()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn != null) graph.onNotificationPosted(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn != null) graph.onNotificationRemoved(sbn)
    }

    override fun onInterruptionFilterChanged(interruptionFilter: Int) {
        super.onInterruptionFilterChanged(interruptionFilter)
        graph.onInterruptionFilterChanged(interruptionFilter)
    }

    override fun onDestroy() {
        graph.onListenerDisconnected()
        super.onDestroy()
    }
}
