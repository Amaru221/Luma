package com.floatingisland.app.onboarding

/** The three accesses Luma needs to work over any app, in the order shown by the onboarding checklist. */
enum class PermissionStep {
    Overlay,
    NotificationAccess,
    Notifications,
}

/** Live permission facts read from Android (pure data so the checklist logic is JVM-testable). */
data class PermissionStatus(
    val overlayGranted: Boolean = false,
    val notificationAccessGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    /** POST_NOTIFICATIONS only exists from Android 13 (API 33); older versions do not need it. */
    val notificationsRequired: Boolean = true,
)

data class PermissionChecklistItem(
    val step: PermissionStep,
    val done: Boolean,
    val required: Boolean = true,
)

data class PermissionChecklistState(
    val items: List<PermissionChecklistItem>,
    val completed: Boolean,
    val nextStep: PermissionStep?,
    val doneCount: Int,
    val requiredCount: Int,
) {
    fun item(step: PermissionStep): PermissionChecklistItem =
        items.first { it.step == step }

    fun isDone(step: PermissionStep): Boolean = item(step).done
}

/**
 * Pure onboarding checklist: which of the three accesses are ready, how many required steps are done
 * and which one comes next (Overlay -> Notification access -> Notification permission). On Android < 13
 * the notification permission step is marked done/optional and does not block completion.
 */
object PermissionChecklist {
    fun evaluate(status: PermissionStatus): PermissionChecklistState {
        val items = PermissionStep.entries.map { step ->
            when (step) {
                PermissionStep.Overlay -> PermissionChecklistItem(
                    step = step,
                    done = status.overlayGranted,
                    required = true,
                )
                PermissionStep.NotificationAccess -> PermissionChecklistItem(
                    step = step,
                    done = status.notificationAccessGranted,
                    required = true,
                )
                PermissionStep.Notifications -> PermissionChecklistItem(
                    step = step,
                    done = !status.notificationsRequired || status.notificationsGranted,
                    required = status.notificationsRequired,
                )
            }
        }
        val requiredItems = items.filter { it.required }
        val doneCount = requiredItems.count { it.done }
        val nextStep = requiredItems.firstOrNull { !it.done }?.step
        return PermissionChecklistState(
            items = items,
            completed = nextStep == null,
            nextStep = nextStep,
            doneCount = doneCount,
            requiredCount = requiredItems.size,
        )
    }
}

/** Pure persistence/upgrade policy for the first-run onboarding (no Android imports). */
object OnboardingPolicy {
    const val UPDATE_THRESHOLD_MS = 5_000L

    /**
     * True when the package was installed and later updated (an existing user), so the first-run
     * welcome must not be shown again. A clean install has equal install/update timestamps.
     */
    fun looksLikeExistingInstall(
        firstInstallTime: Long,
        lastUpdateTime: Long,
        thresholdMs: Long = UPDATE_THRESHOLD_MS,
    ): Boolean = firstInstallTime > 0L && lastUpdateTime > 0L && lastUpdateTime - firstInstallTime > thresholdMs
}
