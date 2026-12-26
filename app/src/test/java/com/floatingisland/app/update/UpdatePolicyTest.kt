package com.floatingisland.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {

    private val digest = "0123456789abcdef".repeat(4)

    private fun apk(name: String, size: Long = 1_665_215L, sha: String? = digest, url: String = "https://github.com/Amaru221/Luma/releases/download/v/ $name".replace(" ", "")) =
        """
        {
          "name": "$name",
          "size": $size,
          "digest": ${if (sha == null) "null" else "\"sha256:$sha\""},
          "browser_download_url": "$url"
        }
        """.trimIndent()

    private fun release(
        tag: String,
        name: String = "Luma $tag",
        draft: Boolean = false,
        prerelease: Boolean = false,
        body: String = "Notas de $tag",
        assets: List<String> = emptyList(),
    ) =
        """
        {
          "tag_name": "$tag",
          "name": "$name",
          "draft": $draft,
          "prerelease": $prerelease,
          "body": "$body",
          "html_url": "https://github.com/Amaru221/Luma/releases/tag/$tag",
          "published_at": "2026-12-26T16:00:00Z",
          "assets": [${assets.joinToString(",")}]
        }
        """.trimIndent()

    @Test
    fun `parses dotted versions from tags and asset names`() {
        assertEquals(listOf(1, 2, 3), UpdatePolicy.parseVersion("v1.2.3"))
        assertEquals(listOf(1, 2, 3), UpdatePolicy.parseVersion("Luma 1.2.3"))
        assertEquals(listOf(1, 10, 0), UpdatePolicy.parseVersion("luma-1.10.0.apk"))
        assertEquals(listOf(2, 0), UpdatePolicy.parseVersion("release-2.0"))
        assertNull(UpdatePolicy.parseVersion("latest"))
        assertNull(UpdatePolicy.parseVersion(""))
        assertNull(UpdatePolicy.parseVersion(null))
    }

    @Test
    fun `compares versions numerically, not as text`() {
        assertTrue(UpdatePolicy.isNewer("1.1.3", "1.1.2"))
        assertTrue(UpdatePolicy.isNewer("1.10.0", "1.9.9"))
        assertTrue(UpdatePolicy.isNewer("2.0", "1.9.9"))
        assertTrue(UpdatePolicy.isNewer("1.2.1", "1.2"))
        assertFalse(UpdatePolicy.isNewer("1.1.2", "1.1.2"))
        assertFalse(UpdatePolicy.isNewer("1.1.0", "1.1.2"))
        assertFalse(UpdatePolicy.isNewer("1.9.9", "1.10.0"))
        assertEquals(0, UpdatePolicy.compareVersions("1.2", "1.2.0"))
        assertEquals(0, UpdatePolicy.compareVersions("v1.2.3", "1.2.3"))
    }

    @Test
    fun `parses installable releases, skips drafts, prereleases and releases without apk`() {
        val json = """
            [
              ${release("v1.0.0", assets = listOf(apk("luma-1.0.0.apk")))},
              ${release("v1.2.0", draft = true, assets = listOf(apk("luma-1.2.0.apk")))},
              ${release("v1.3.0", prerelease = true, assets = listOf(apk("luma-1.3.0.apk")))},
              ${release("v1.4.0", assets = listOf("""{"name": "notes.txt", "browser_download_url": "https://example.com/notes.txt"}"""))},
              ${release("v1.5.0", assets = listOf(apk("luma-1.5.0.apk", size = 1_700_000L)))}
            ]
        """.trimIndent()

        val releases = UpdatePolicy.parseReleases(json)
        assertEquals(listOf("1.0.0", "1.5.0"), releases.map { it.versionName })
        val latest = releases.last()
        assertEquals("v1.5.0", latest.tagName)
        assertEquals("Luma v1.5.0", latest.title)
        assertEquals("Notas de v1.5.0", latest.notes)
        assertEquals("https://github.com/Amaru221/Luma/releases/tag/v1.5.0", latest.htmlUrl)
        assertEquals("2026-12-26T16:00:00Z", latest.publishedAt)
        assertEquals(1_700_000L, latest.apkSize)
        assertEquals(digest, latest.apkSha256)
        assertEquals("https://github.com/Amaru221/Luma/releases/download/v/luma-1.5.0.apk", latest.apkUrl)
        assertEquals("v1.5.0", latest.versionLabel)
    }

    @Test
    fun `picks the asset whose version matches the tag and ignores invalid digests`() {
        val json = """
            [
              ${release(
                  "v1.6.0",
                  assets = listOf(
                      apk("helper-0.9.apk", sha = null, url = "https://example.com/helper.apk"),
                      apk("luma-1.6.0.apk", sha = "not-a-sha", url = "https://example.com/luma-1.6.0.apk"),
                      apk("luma-1.6.0-arm64.apk", sha = null, url = "https://example.com/luma-1.6.0-arm64.apk"),
                  ),
              )}
            ]
        """.trimIndent()
        val release = UpdatePolicy.parseReleases(json).single()
        assertEquals("1.6.0", release.versionName)
        assertEquals("https://example.com/luma-1.6.0.apk", release.apkUrl)
        assertNull(release.apkSha256)
    }

    @Test
    fun `check always hooks the newest published release regardless of json order`() {
        // GitHub returns releases newest-first by creation date, but we sort by version ourselves so a
        // release published later with a lower tag never hides a higher one (and vice versa).
        val json = """
            [
              ${release("v1.2.0", assets = listOf(apk("luma-1.2.0.apk")))},
              ${release("v1.10.0", assets = listOf(apk("luma-1.10.0.apk")))},
              ${release("v1.3.0", assets = listOf(apk("luma-1.3.0.apk")))}
            ]
        """.trimIndent()

        val available = UpdatePolicy.check(json, "1.1.2")
        assertTrue(available is UpdateCheck.UpdateAvailable)
        assertEquals("1.10.0", (available as UpdateCheck.UpdateAvailable).release.versionName)

        val upToDate = UpdatePolicy.check(json, "1.10.0")
        assertTrue(upToDate is UpdateCheck.UpToDate)
        assertEquals("1.10.0", (upToDate as UpdateCheck.UpToDate).latestVersion)

        // A local build newer than anything published is also "up to date" (no downgrade is offered).
        val ahead = UpdatePolicy.check(json, "1.11.0")
        assertTrue(ahead is UpdateCheck.UpToDate)
        assertEquals("1.10.0", (ahead as UpdateCheck.UpToDate).latestVersion)
    }

    @Test
    fun `no usable releases or invalid json means no update`() {
        assertTrue(UpdatePolicy.check("[]", "1.1.2") is UpdateCheck.NoReleases)
        assertTrue(UpdatePolicy.check("not json", "1.1.2") is UpdateCheck.NoReleases)
        assertTrue(UpdatePolicy.check("""{"message":"Not Found"}""", "1.1.2") is UpdateCheck.NoReleases)
        val onlyDrafts = """[${release("v9.9.9", draft = true, assets = listOf(apk("luma-9.9.9.apk")))}]"""
        assertTrue(UpdatePolicy.check(onlyDrafts, "1.1.2") is UpdateCheck.NoReleases)
        // A published release older than the installed app does not offer a downgrade.
        val older = """[${release("v1.1.2", assets = listOf(apk("luma-1.1.2.apk")))}]"""
        val check = UpdatePolicy.check(older, "1.1.3")
        assertTrue(check is UpdateCheck.UpToDate)
        assertEquals("1.1.2", (check as UpdateCheck.UpToDate).latestVersion)
    }

    @Test
    fun `bestRelease only returns strictly newer versions`() {
        val r12 = RemoteRelease("v1.2.0", "1.2.0", "Luma", "", "", "", "https://e/1.2.0.apk", 1, null)
        val r13 = RemoteRelease("v1.3.0", "1.3.0", "Luma", "", "", "", "https://e/1.3.0.apk", 1, null)
        val r11 = RemoteRelease("v1.1.0", "1.1.0", "Luma", "", "", "", "https://e/1.1.0.apk", 1, null)
        assertEquals(r13, UpdatePolicy.bestRelease(listOf(r11, r12, r13), "1.1.3"))
        assertEquals(r12, UpdatePolicy.bestRelease(listOf(r11, r12), "1.1.3"))
        assertEquals(r13, UpdatePolicy.bestRelease(listOf(r11, r12, r13), "1.2.5"))
        assertNull(UpdatePolicy.bestRelease(listOf(r11, r12, r13), "1.3.0"))
        assertNotNull(UpdatePolicy.bestRelease(listOf(r13), "1.2.9"))
    }
}
