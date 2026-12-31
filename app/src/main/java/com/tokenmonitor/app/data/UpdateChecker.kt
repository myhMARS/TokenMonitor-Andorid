package com.tokenmonitor.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

data class UpdateCheckResult(
    val currentVersion: String = "",
    val latestVersion: String = "",
    val releaseName: String = "",
    val releaseNotes: String = "",
    val releaseUrl: String = "",
    val apkUrl: String? = null,
    val hasUpdate: Boolean = false,
    val error: String? = null
)

object UpdateChecker {

    private const val RELEASES_URL =
        "https://api.github.com/repos/myhMARS/TokenMonitor-Andorid/releases/latest"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun check(currentVersion: String): UpdateCheckResult {
        val connection = (URL(RELEASES_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "TokenMonitor-Android")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val errorBody = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException(
                    "HTTP $code" + if (errorBody.isNotBlank()) " ${errorBody.take(120)}" else ""
                )
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val release = json.decodeFromString(ReleasePayload.serializer(), body)
            val latest = release.tagName.trim().removePrefix("v").removePrefix("V")
            val apkUrl = release.assets
                .firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?.downloadUrl
                ?.takeIf { it.isNotBlank() }
            return UpdateCheckResult(
                currentVersion = currentVersion,
                latestVersion = latest.ifBlank { release.tagName },
                releaseName = release.name.ifBlank { release.tagName },
                releaseNotes = release.body,
                releaseUrl = release.htmlUrl,
                apkUrl = apkUrl,
                hasUpdate = isNewer(latest, currentVersion)
            )
        } finally {
            connection.disconnect()
        }
    }

    internal fun isNewer(latest: String, current: String): Boolean {
        val latestParts = parseVersion(latest) ?: return false
        val currentParts = parseVersion(current) ?: return false
        val size = maxOf(latestParts.size, currentParts.size)
        for (index in 0 until size) {
            val a = latestParts.getOrElse(index) { 0 }
            val b = currentParts.getOrElse(index) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    private fun parseVersion(value: String): List<Int>? {
        val core = value.trim().removePrefix("v").removePrefix("V").substringBefore('-')
        if (core.isEmpty()) return null
        val parts = core.split('.').map { segment ->
            val digits = segment.takeWhile { it.isDigit() }
            if (digits.isEmpty()) return null
            digits.toIntOrNull() ?: return null
        }
        return parts
    }

    @Serializable
    private data class ReleasePayload(
        @SerialName("tag_name") val tagName: String = "",
        val name: String = "",
        val body: String = "",
        @SerialName("html_url") val htmlUrl: String = "",
        val assets: List<ReleaseAsset> = emptyList()
    )

    @Serializable
    private data class ReleaseAsset(
        val name: String = "",
        @SerialName("browser_download_url") val downloadUrl: String = ""
    )
}
