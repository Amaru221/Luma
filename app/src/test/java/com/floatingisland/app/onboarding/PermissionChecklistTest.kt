package com.floatingisland.app.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionChecklistTest {

    @Test
    fun `fresh install with nothing granted starts at the overlay step`() {
        val state = PermissionChecklist.evaluate(PermissionStatus())
        assertEquals(listOf(PermissionStep.Overlay, PermissionStep.NotificationAccess, PermissionStep.Notifications), state.items.map { it.step })
        assertEquals(0, state.doneCount)
        assertEquals(3, state.requiredCount)
        assertEquals(PermissionStep.Overlay, state.nextStep)
        assertFalse(state.completed)
        assertTrue(state.items.all { !it.done && it.required })
    }

    @Test
    fun `next step advances in order as each access is granted`() {
        val overlayOnly = PermissionChecklist.evaluate(PermissionStatus(overlayGranted = true))
        assertEquals(1, overlayOnly.doneCount)
        assertEquals(PermissionStep.NotificationAccess, overlayOnly.nextStep)
        assertTrue(overlayOnly.isDone(PermissionStep.Overlay))
        assertFalse(overlayOnly.isDone(PermissionStep.NotificationAccess))

        val overlayAndAccess = PermissionChecklist.evaluate(
            PermissionStatus(overlayGranted = true, notificationAccessGranted = true)
        )
        assertEquals(2, overlayAndAccess.doneCount)
        assertEquals(PermissionStep.Notifications, overlayAndAccess.nextStep)
        assertFalse(overlayAndAccess.completed)

        val all = PermissionChecklist.evaluate(
            PermissionStatus(
                overlayGranted = true,
                notificationAccessGranted = true,
                notificationsGranted = true,
            )
        )
        assertEquals(3, all.doneCount)
        assertEquals(3, all.requiredCount)
        assertNull(all.nextStep)
        assertTrue(all.completed)
        assertTrue(all.items.all { it.done })
    }

    @Test
    fun `out of order grants still report the first missing access`() {
        val state = PermissionChecklist.evaluate(
            PermissionStatus(notificationAccessGranted = true, notificationsGranted = true)
        )
        assertEquals(2, state.doneCount)
        assertEquals(PermissionStep.Overlay, state.nextStep)
        assertFalse(state.completed)
        assertTrue(state.isDone(PermissionStep.Notifications))
        assertFalse(state.isDone(PermissionStep.Overlay))
    }

    @Test
    fun `android 12 and older do not require the notification permission`() {
        val pending = PermissionChecklist.evaluate(
            PermissionStatus(notificationsRequired = false)
        )
        assertEquals(2, pending.requiredCount)
        assertEquals(0, pending.doneCount)
        assertEquals(PermissionStep.Overlay, pending.nextStep)
        assertTrue(pending.item(PermissionStep.Notifications).done)
        assertFalse(pending.item(PermissionStep.Notifications).required)

        val complete = PermissionChecklist.evaluate(
            PermissionStatus(
                overlayGranted = true,
                notificationAccessGranted = true,
                notificationsGranted = false,
                notificationsRequired = false,
            )
        )
        assertTrue(complete.completed)
        assertEquals(2, complete.doneCount)
        assertEquals(2, complete.requiredCount)
        assertNull(complete.nextStep)
    }

    @Test
    fun `existing install with a clean install timestamp pair is not treated as an update`() {
        assertFalse(OnboardingPolicy.looksLikeExistingInstall(firstInstallTime = 0L, lastUpdateTime = 0L))
        assertFalse(OnboardingPolicy.looksLikeExistingInstall(firstInstallTime = 1_000L, lastUpdateTime = 1_000L))
        assertFalse(OnboardingPolicy.looksLikeExistingInstall(firstInstallTime = 1_000L, lastUpdateTime = 4_000L))
        assertTrue(OnboardingPolicy.looksLikeExistingInstall(firstInstallTime = 1_000L, lastUpdateTime = 7_000L))
        assertTrue(OnboardingPolicy.looksLikeExistingInstall(1_000L, 3_000L, thresholdMs = 1_000L))
        // Negative / corrupt timestamps never look like an existing install.
        assertFalse(OnboardingPolicy.looksLikeExistingInstall(firstInstallTime = -5L, lastUpdateTime = 10_000L))
    }
}
