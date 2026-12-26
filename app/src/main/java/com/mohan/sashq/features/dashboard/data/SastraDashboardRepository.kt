
package com.mohan.sashq.features.dashboard.data

import android.util.Log
import com.mohan.sashq.features.dashboard.models.DashboardStudent
import com.mohan.sashq.features.sastralogin.data.SastraSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.jsoup.Jsoup

class SastraDashboardRepository {

    companion object {
        private const val TAG = "SasHQ_DASHBOARD"

        private const val DASHBOARD_URL =
            "https://webstream.sastra.edu/sastrapwi/resource/dashboard.jsp"

        private const val HOME_URL =
            "https://webstream.sastra.edu/sastrapwi/usermanager/home.jsp"
    }

    private val client = SastraSessionManager.client

    suspend fun fetchStudent(): Result<DashboardStudent> =
        withContext(Dispatchers.IO) {

            try {
                Log.d(TAG, "fetchStudent() CALLED")

                val referer =
                    SastraSessionManager.getAuthenticatedLandingPage()
                        ?: HOME_URL

                Log.d(TAG, "Preparing dashboard request")
                Log.d(TAG, "Referer: $referer")

                val request = Request.Builder()
                    .url(DASHBOARD_URL)
                    .header("User-Agent", "Mozilla/5.0")
                    .header("Referer", referer)
                    .header(
                        "Accept",
                        "text/html, */*; q=0.01"
                    )
                    .get()
                    .build()

                Log.d(TAG, "Request URL: ${request.url}")

                val html = client.newCall(request)
                    .execute()
                    .use { response ->

                        Log.d(TAG, "HTTP CODE: ${response.code}")
                        Log.d(TAG, "REQUEST URL: ${response.request.url}")
                        Log.d(TAG, "CONTENT TYPE: ${response.header("Content-Type")}")
                        Log.d(TAG, "LOCATION: ${response.header("Location")}")

                        if (!response.isSuccessful) {
                            throw Exception(
                                "Dashboard request failed: HTTP ${response.code}"
                            )
                        }

                        response.body?.string()
                            ?: throw Exception("Empty dashboard response")
                    }

                Log.d(TAG, "Dashboard HTML received: ${html.length} characters")

                val document = Jsoup.parse(
                    html,
                    DASHBOARD_URL
                )

                Log.d(TAG, "Parsing student information")

                val name = document
                    .selectFirst(".profile-text-bold")
                    ?.text()
                    ?.trim()
                    ?: throw Exception("Student name not found")

                val details = document
                    .select(".profile-text")
                    .map { it.text().trim() }
                    .filter { it.isNotBlank() }

                Log.d(TAG, "Profile details found: ${details.size}")

                val degree = details.getOrNull(1)
                    ?: throw Exception("Degree not found")

                val semester = details.getOrNull(2)
                    ?: throw Exception("Semester not found")

                val student = DashboardStudent(
                    name = name,
                    degree = degree,
                    semester = semester
                )

                Log.d(TAG, "Student fetched successfully: $name")

                Result.success(student)

            } catch (e: Exception) {

                Log.e(
                    TAG,
                    "Student fetch failed: ${e.message}",
                    e
                )

                Result.failure(e)
            }
        }
}
