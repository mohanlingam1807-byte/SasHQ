package com.mohan.sashq.domain.updater

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class UpdateChecker {

    companion object {
        private const val RELEASE_API =
            "https://api.github.com/repos/mohanlingam1807-byte/SasHQ/releases/latest"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdate(
        currentVersionCode: Int
    ): UpdateInfo? = withContext(Dispatchers.IO) {

        val request = Request.Builder()
            .url(RELEASE_API)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .build()

        client.newCall(request).execute().use { response ->

            if (!response.isSuccessful) {
                throw Exception(
                    "GitHub API error: ${response.code}"
                )
            }

            val responseBody = response.body?.string()
                ?: throw Exception("Empty GitHub response")

            val release = JSONObject(responseBody)

            if (release.optBoolean("draft", false) ||
                release.optBoolean("prerelease", false)
            ) {
                return@withContext null
            }

            val notes = release.optString("body", "")

            val versionCodeMatch =
                Regex("""versionCode:\s*(\d+)""")
                    .find(notes)
                    ?: throw Exception(
                        "Release versionCode is missing"
                    )

            val latestVersionCode =
                versionCodeMatch.groupValues[1].toInt()

            if (latestVersionCode <= currentVersionCode) {
                return@withContext null
            }

            val versionNameMatch =
                Regex("""versionName:\s*(\S+)""")
                    .find(notes)

            val versionName =
                versionNameMatch?.groupValues?.get(1)
                    ?: release.optString("tag_name")

            val assets = release.getJSONArray("assets")

            var apkUrl: String? = null

            for (index in 0 until assets.length()) {
                val asset = assets.getJSONObject(index)
                val name = asset.optString("name")

                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url")
                    break
                }
            }

            val downloadUrl = apkUrl
                ?: throw Exception("No APK found in GitHub release")

            UpdateInfo(
                versionCode = latestVersionCode,
                versionName = versionName,
                releaseNotes = notes,
                apkDownloadUrl = downloadUrl,
                releaseUrl = release.optString("html_url")
            )
        }
    }
}