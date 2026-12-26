package com.floatingisland.app.update

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** GitHub repository whose Releases are the update source of Luma. */
object UpdateSource {
    const val OWNER = "Amaru221"
    const val REPO = "Luma"

    /** Releases list (GitHub already excludes drafts and returns newest first; we still sort by version). */
    const val RELEASES_API = "https://api.github.com/repos/$OWNER/$REPO/releases?per_page=30"
    const val RELEASES_PAGE = "https://github.com/$OWNER/$REPO/releases"
}

/** One installable GitHub release of Luma (never a draft or a prerelease). */
data class RemoteRelease(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkUrl: String,
    val apkSize: Long,
    val apkSha256: String?,
) {
    /** Version as shown in the UI, e.g. "v1.1.3". */
    val versionLabel: String get() = "v$versionName"
}

/** Result of comparing the installed Luma with the GitHub releases. */
sealed interface UpdateCheck {
    data class UpdateAvailable(val release: RemoteRelease) : UpdateCheck
    data class UpToDate(val currentVersion: String, val latestVersion: String?) : UpdateCheck
    data class NoReleases(val currentVersion: String) : UpdateCheck
}

/**
 * Pure update policy (JVM-testable, only `org.json` + stdlib): parsing of the GitHub releases JSON,
 * dotted-version comparison and selection of the best installable release. The Android side
 * ([UpdateManager]) only downloads and installs what this policy picks.
 *
 * Naming contract for every Luma release we publish on GitHub:
 *  - tag: `v<versionName>` (e.g. `v1.1.3`), matching `versionName` in `app/build.gradle.kts`;
 *  - asset: `luma-<versionName>.apk` (e.g. `luma-1.1.3.apk`).
 * [parseReleases] tolerates any other tag/asset naming as long as both carry a dotted version, and picks
 * the asset whose version matches the tag when a release has several APKs.
 */
object UpdatePolicy {

    private val VERSION_REGEX = Regex("""(?i)(\d+(?:\.\d+){1,3})""")
    private val HEX_64 = Regex("""^[0-9a-fA-F]{64}$""")

    /** "v1.2.3" / "Luma 1.2.3" / "luma-1.2.3.apk" → [1, 2, 3]; null when there is no dotted version. */
    fun parseVersion(text: String?): List<Int>? {
        val match = VERSION_REGEX.find(text ?: return null) ?: return null
        return match.groupValues[1].split('.').mapNotNull { it.toIntOrNull() }.takeIf { it.isNotEmpty() }
    }

    /** Numeric dotted-version comparison (missing parts count as 0): >0 if [a] is newer than [b]. */
    fun compareVersions(a: String, b: String): Int {
        val va = parseVersion(a) ?: return 0
        val vb = parseVersion(b) ?: return 0
        for (i in 0 until maxOf(va.size, vb.size)) {
            val x = va.getOrElse(i) { 0 }
            val y = vb.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    /** True when [candidate] is strictly newer than [current] (semantic numeric comparison). */
    fun isNewer(candidate: String, current: String): Boolean = compareVersions(candidate, current) > 0

    /** Version of a release: the tag's dotted version, or the APK asset name as a fallback. */
    private fun versionOf(tag: String, assetName: String): List<Int>? =
        parseVersion(tag) ?: parseVersion(assetName)

    /**
     * Parses the JSON array returned by GitHub's "list releases" endpoint into installable releases:
     * drafts and prereleases are skipped, a `.apk` asset is required, the asset whose version matches the
     * tag is preferred, and the SHA-256 `digest` (when GitHub provides it) is kept for verification.
     */
    fun parseReleases(json: String): List<RemoteRelease> {
        val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        val out = ArrayList<RemoteRelease>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) continue
            val assets = obj.optJSONArray("assets") ?: continue
            val tag = obj.optString("tag_name").trim()
            var chosen: JSONObject? = null
            var fallback: JSONObject? = null
            for (j in 0 until assets.length()) {
                val asset = assets.optJSONObject(j) ?: continue
                val name = asset.optString("name").trim()
                if (!name.endsWith(".apk", ignoreCase = true)) continue
                if (fallback == null) fallback = asset
                val tagVersion = parseVersion(tag)
                val nameVersion = parseVersion(name)
                if (tagVersion != null && nameVersion != null && compareVersions(nameVersion.joinToString("."), tagVersion.joinToString(".")) == 0) {
                    chosen = asset
                    break
                }
            }
            val asset = chosen ?: fallback ?: continue
            val assetName = asset.optString("name").trim()
            val version = versionOf(tag, assetName) ?: continue
            val url = asset.optString("browser_download_url").trim()
            if (url.isEmpty()) continue
            val versionName = version.joinToString(".")
            val digest = asset.optString("digest", "").trim()
                .removePrefix("sha256:")
                .takeIf { HEX_64.matches(it) }
                ?.lowercase(Locale.US)
            out.add(
                RemoteRelease(
                    tagName = tag,
                    versionName = versionName,
                    title = obj.optString("name").trim().ifEmpty { "Luma $versionName" },
                    notes = obj.optString("body", ""),
                    htmlUrl = obj.optString("html_url").trim(),
                    publishedAt = obj.optString("published_at").trim(),
                    apkUrl = url,
                    apkSize = asset.optLong("size", 0L),
                    apkSha256 = digest,
                )
            )
        }
        return out
    }

    /** Highest-version installable release that is newer than [currentVersion]; null when none. */
    fun bestRelease(releases: List<RemoteRelease>, currentVersion: String): RemoteRelease? =
        releases.filter { isNewer(it.versionName, currentVersion) }
            .maxWithOrNull { a, b -> compareVersions(a.versionName, b.versionName) }

    /**
     * Full check used by the updater: picks the newest published release (sorted by version, never by
     * the order GitHub returns them, so a newly published release is always hooked) and compares it with
     * [currentVersion].
     */
    fun check(json: String, currentVersion: String): UpdateCheck {
        val releases = parseReleases(json)
        val newest = releases.maxWithOrNull { a, b -> compareVersions(a.versionName, b.versionName) }
            ?: return UpdateCheck.NoReleases(currentVersion)
        val newer = bestRelease(releases, currentVersion)
        return if (newer != null) {
            UpdateCheck.UpdateAvailable(newer)
        } else {
            UpdateCheck.UpToDate(currentVersion, newest.versionName)
        }
    }
}
