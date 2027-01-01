package com.floatingisland.app.data

import android.content.Context
import android.content.Intent
import com.floatingisland.core.model.AppDrawer
import com.floatingisland.core.model.AppDrawerEntry
import com.floatingisland.core.model.AppDrawerTool
import java.text.Collator
import java.util.Locale

/** One launchable app installed on the device (for the drawer picker). */
data class InstalledApp(
    val packageName: String,
    val label: String,
)

/**
 * Resolves the persisted drawer selection into concrete [AppDrawerEntry]s (built-in tools or installed
 * launchable apps) and launches selected apps. Tools keep their Spanish source label so the UI i18n
 * catalog translates them in ES/EN/FR/PT; installed app labels come from the package manager as-is.
 */
object AppDrawerRepository {

    fun toolLabel(tool: AppDrawerTool): String = when (tool) {
        AppDrawerTool.Flashlight -> "Linterna"
        AppDrawerTool.Recorder -> "Grabadora"
        AppDrawerTool.Stopwatch -> "Cronómetro"
    }

    fun toolDescription(tool: AppDrawerTool): String = when (tool) {
        AppDrawerTool.Flashlight -> "Enciende la linterna y abre su widget"
        AppDrawerTool.Recorder -> "Graba audio desde el micrófono"
        AppDrawerTool.Stopwatch -> "Mide el tiempo con pausa y reinicio"
    }

    fun toolEntry(tool: AppDrawerTool): AppDrawerEntry =
        AppDrawerEntry(id = AppDrawer.toolId(tool), label = toolLabel(tool), tool = tool)

    /** Concrete entries for the persisted ids, preserving selection order and skipping missing apps/tools. */
    fun entriesForSelection(context: Context, ids: List<String>): List<AppDrawerEntry> =
        AppDrawerSelection.normalize(ids).mapNotNull { resolveEntry(context, it) }

    fun resolveEntry(context: Context, id: String): AppDrawerEntry? = when {
        id.startsWith(AppDrawer.TOOL_PREFIX) -> AppDrawerTool.entries
            .firstOrNull { AppDrawer.toolId(it) == id }
            ?.let(::toolEntry)

        id.startsWith(AppDrawer.APP_PREFIX) -> appEntry(context, id.removePrefix(AppDrawer.APP_PREFIX))
        else -> null
    }

    fun appEntry(context: Context, packageName: String): AppDrawerEntry? {
        if (packageName.isBlank()) return null
        val pm = context.packageManager
        if (runCatching { pm.getLaunchIntentForPackage(packageName) }.getOrNull() == null) return null
        val label = runCatching {
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
            ?: packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        return AppDrawerEntry(
            id = AppDrawer.appId(packageName),
            label = label,
            packageName = packageName,
        )
    }

    /** Launches the main activity of [packageName]; false when the app is missing or cannot start. */
    fun launchApp(context: Context, packageName: String): Boolean {
        val intent = runCatching { context.packageManager.getLaunchIntentForPackage(packageName) }.getOrNull()
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    /** Every launcher app installed on the device, excluding Luma itself, sorted by localized label. */
    fun loadInstalledApps(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        val labels = LinkedHashMap<String, String>()
        for (activity in activities) {
            val pkg = activity.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || pkg in labels) continue
            val label = runCatching { activity.loadLabel(pm).toString() }.getOrNull()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: pkg
            labels[pkg] = label
        }
        val collator = Collator.getInstance(Locale.getDefault())
        return labels.map { (pkg, label) -> InstalledApp(pkg, label) }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
    }
}
