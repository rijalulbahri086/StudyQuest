package com.studyquest.app.updater

import com.google.gson.JsonParser
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

data class AppUpdateInfo(
    val latestVersion: String,
    val isUpdateAvailable: Boolean,
    val releaseNotes: String,
    val downloadUrl: String
)

/**
 * Checks GitHub Releases for newer APK versions so StudyQuest can be updated smoothly
 * whenever new features are released.
 */
object AppUpdateChecker {

    const val CURRENT_APP_VERSION = "2.0.1"

    fun checkLatestRelease(githubRepo: String): Result<AppUpdateInfo> = runCatching {
        val cleanRepo = githubRepo.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .trim('/')
        require(cleanRepo.contains("/")) {
            "Format repo harus owner/nama-repo (contoh: username/StudyQuest)."
        }

        val url = URL("https://api.github.com/repos/$cleanRepo/releases/latest")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 15000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "StudyQuest-Android/$CURRENT_APP_VERSION")
        }

        val code = conn.responseCode
        if (code == 404) {
            error("Belum ada Release di GitHub repo $cleanRepo.")
        }
        val body = conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        val json = JsonParser.parseString(body).asJsonObject
        val tag = json.get("tag_name")?.asString?.removePrefix("v") ?: CURRENT_APP_VERSION
        val notes = json.get("body")?.takeIf { !it.isJsonNull }?.asString ?: "Pembaruan fitur baru tersedia."
        val htmlUrl = json.get("html_url")?.asString ?: "https://github.com/$cleanRepo/releases"

        val apkAssetUrl = json.getAsJsonArray("assets")
            ?.firstOrNull { asset ->
                asset.asJsonObject.get("name")?.asString?.endsWith(".apk", ignoreCase = true) == true
            }?.asJsonObject?.get("browser_download_url")?.asString

        AppUpdateInfo(
            latestVersion = tag,
            isUpdateAvailable = isNewerVersion(tag, CURRENT_APP_VERSION),
            releaseNotes = notes,
            downloadUrl = apkAssetUrl ?: htmlUrl
        )
    }

    internal fun isNewerVersion(latest: String, current: String): Boolean {
        val lParts = latest.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(lParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val l = lParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }
}
