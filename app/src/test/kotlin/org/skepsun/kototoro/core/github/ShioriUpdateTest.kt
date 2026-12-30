package org.skepsun.kototoro.core.github

import org.json.JSONArray
import org.json.JSONObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShioriUpdateTest {
    private val repo = "example/releases"
    private fun asset(name: String) = JSONObject()
        .put("name", name).put("size", 4096)
        .put("digest", "sha256:" + "a".repeat(64))
        .put("browser_download_url", "https://github.com/$repo/releases/download/v2.7.2/$name")

    private fun parse(vararg assets: JSONObject, draft: Boolean = false): List<AppVersion> {
        val json = JSONObject().put("name", "Shiori public release").put("tag_name", "v2.7.2")
            .put("draft", draft).put("prerelease", true).put("assets", JSONArray(assets.toList()))
        return parseUpdateReleases(JSONArray().put(json), AppUpdateSource.GITHUB,
            repo, listOf("arm64-v8a"), "perf")
    }

    @Test fun selectsChannelAndAbiFromTag() {
        val version = parse(asset("Shiori-2.7.2-release-arm64.apk"),
            asset("Shiori-2.7.2-perf-universal.apk"), asset("Shiori-2.7.2-perf-arm64.apk")).single()
        assertEquals("2.7.2", version.name)
        assertTrue(version.apkUrl.endsWith("-perf-arm64.apk"))
        assertTrue(version.preview)
        assertTrue(version.versionId > VersionId("2.7.1"))
    }

    @Test fun rejectsIncompatibleReleases() {
        val name = "Shiori-2.7.2-perf-arm64.apk"
        assertTrue(parse(asset(name), draft = true).isEmpty())
        assertTrue(parse(asset(name).put("digest", "")).isEmpty())
        assertTrue(parse(asset(name).put("browser_download_url", "https://example.org/x.apk")).isEmpty())
        assertTrue(parse(asset("Shiori-2.7.2-perf-x86.apk")).isEmpty())
        assertTrue(parse(asset("Shiori-2.7.2-release-arm64.apk")).isEmpty())
    }
}
