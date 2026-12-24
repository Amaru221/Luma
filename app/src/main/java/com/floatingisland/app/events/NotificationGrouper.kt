package com.floatingisland.app.events

/**
 * Pure grouping of active notifications per app. Latest notification (by [GroupedNotification.postedAt],
 * ties broken by arrival order) becomes the visible card; [NotificationGroup.count] is the number of active
 * notifications of that app. When the last one goes away the group is reported as removed.
 *
 * Android-free on purpose: unit tested in `app/src/test`.
 */
class NotificationGrouper {

    data class Removed(val packageName: String, val remaining: NotificationGroup?)

    private val byPackage = LinkedHashMap<String, MutableList<GroupedNotification>>()
    private val packageByKey = HashMap<String, String>()

    fun onPosted(notification: GroupedNotification): NotificationGroup {
        val list = byPackage.getOrPut(notification.packageName) { mutableListOf() }
        packageByKey[notification.key] = notification.packageName
        val existing = list.indexOfFirst { it.key == notification.key }
        if (existing >= 0) list[existing] = notification else list.add(notification)
        return groupOf(notification.packageName, list)
    }

    /** Removes the notification identified by [notificationKey] (a StatusBarNotification key). */
    fun onRemoved(notificationKey: String): Removed? {
        val packageName = packageByKey.remove(notificationKey) ?: return null
        val list = byPackage[packageName] ?: return null
        list.removeAll { it.key == notificationKey }
        if (list.isEmpty()) {
            byPackage.remove(packageName)
            return Removed(packageName, null)
        }
        return Removed(packageName, groupOf(packageName, list))
    }

    /** Drops every active notification of [packageName] (used when a group is dismissed from the island). */
    fun clearPackage(packageName: String): List<String> {
        val list = byPackage.remove(packageName) ?: return emptyList()
        list.forEach { packageByKey.remove(it.key) }
        return list.map { it.key }
    }

    fun snapshot(): List<NotificationGroup> =
        byPackage.map { (packageName, list) -> groupOf(packageName, list) }

    fun activeKeys(packageName: String): List<String> = byPackage[packageName]?.map { it.key }.orEmpty()

    fun clear() {
        byPackage.clear()
        packageByKey.clear()
    }

    private fun groupOf(packageName: String, list: List<GroupedNotification>): NotificationGroup {
        var latest = list.first()
        for (item in list) {
            if (item.postedAt >= latest.postedAt) latest = item
        }
        return NotificationGroup(
            packageName = packageName,
            appLabel = latest.appLabel,
            latest = latest,
            count = list.size,
        )
    }
}
