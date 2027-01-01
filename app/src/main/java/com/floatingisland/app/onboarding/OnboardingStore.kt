package com.floatingisland.app.onboarding

import android.content.Context

/**
 * Persists whether the first-run onboarding was already completed or skipped. Kept in its own
 * SharedPreferences file (not in the settings DataStore) so "Reset defaults" never brings the welcome
 * back. Existing installs updated from an older version are treated as completed using the package
 * install/update timestamps, mirroring the post-update what's-new gate.
 */
object OnboardingStore {
    private const val PREFS = "luma_onboarding"
    private const val KEY_COMPLETED = "completed"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isCompleted(context: Context): Boolean {
        val prefs = prefs(context)
        if (prefs.contains(KEY_COMPLETED)) return prefs.getBoolean(KEY_COMPLETED, false)
        val info = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val existingInstall = info != null &&
            OnboardingPolicy.looksLikeExistingInstall(info.firstInstallTime, info.lastUpdateTime)
        if (existingInstall) prefs.edit().putBoolean(KEY_COMPLETED, true).apply()
        return existingInstall
    }

    fun markCompleted(context: Context) {
        prefs(context).edit().putBoolean(KEY_COMPLETED, true).apply()
    }
}
