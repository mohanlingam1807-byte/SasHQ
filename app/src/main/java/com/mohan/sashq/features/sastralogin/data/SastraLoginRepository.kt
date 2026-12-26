
package com.mohan.sashq.features.sastralogin.data

import com.mohan.sashq.features.sastralogin.models.SastraCaptcha
import com.mohan.sashq.features.sastralogin.models.SastraStudent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.FormBody
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.jsoup.Jsoup

class SastraLoginRepository {

    companion object {
        private const val BASE_URL =
            "https://webstream.sastra.edu/sastrapwi/"

        private const val DASHBOARD_URL =
            "https://webstream.sastra.edu/sastrapwi/resource/dashboard.jsp"
    }

    private val client = SastraSessionManager.client

    // ------------------------------------------------
    // FETCH CAPTCHA
    // ------------------------------------------------

    suspend fun fetchCaptcha(): Result<SastraCaptcha> =
        withContext(Dispatchers.IO) {

            try {
                val pageRequest = Request.Builder()
                    .url(BASE_URL)
                    .header("User-Agent", "Mozilla/5.0")
                    .header("Cache-Control", "no-cache")
                    .get()
                    .build()

                val html = client.newCall(pageRequest)
                    .execute()
                    .use { response ->

                        if (!response.isSuccessful) {
                            throw Exception(
                                "Portal returned HTTP ${response.code}"
                            )
                        }

                        response.body?.string()
                            ?: throw Exception("Empty portal response")
                    }

                val document = Jsoup.parse(html, BASE_URL)

                val captchaElement =
                    document.selectFirst("#imgCaptcha")
                        ?: throw Exception("CAPTCHA element not found")

                val imageUrl = captchaElement.absUrl("src")

                if (imageUrl.isBlank()) {
                    throw Exception("Invalid CAPTCHA image URL")
                }

                val imageHttpUrl = imageUrl.toHttpUrl()
                    .newBuilder()
                    .setQueryParameter(
                        "ms",
                        System.currentTimeMillis().toString()
                    )
                    .build()

                val imageRequest = Request.Builder()
                    .url(imageHttpUrl)
                    .header("User-Agent", "Mozilla/5.0")
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .get()
                    .build()

                val captcha = client.newCall(imageRequest)
                    .execute()
                    .use { response ->

                        if (!response.isSuccessful) {
                            throw Exception(
                                "CAPTCHA request failed: HTTP ${response.code}"
                            )
                        }

                        val contentType =
                            response.header("Content-Type").orEmpty()

                        if (!contentType.startsWith("image/")) {
                            throw Exception(
                                "Unexpected CAPTCHA response type"
                            )
                        }

                        val imageBytes =
                            response.body?.bytes()
                                ?: throw Exception("Empty CAPTCHA image")

                        SastraCaptcha(
                            imageBytes = imageBytes,
                            imageUrl = imageHttpUrl.toString()
                        )
                    }

                Result.success(captcha)

            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    // ------------------------------------------------
    // ACTUAL SASTRA LOGIN
    // ------------------------------------------------

    suspend fun login(
        registerNumber: String,
        password: String,
        captcha: String
    ): Result<Unit> = withContext(Dispatchers.IO) {

        try {

            if (
                registerNumber.isBlank() ||
                password.isBlank() ||
                captcha.isBlank()
            ) {
                throw Exception("Please fill in all login fields")
            }

            // Submit login form.

            val formBody = FormBody.Builder()
                .add("txtRegNumber", registerNumber)
                .add("txtPwd", password)
                .add("txtPA", "1")
                .add("answer", captcha)
                .build()

            val loginRequest = Request.Builder()
                .url(BASE_URL)
                .header("User-Agent", "Mozilla/5.0")
                .header("Referer", BASE_URL)
                .header("Origin", "https://webstream.sastra.edu")
                .post(formBody)
                .build()

            // Receive login redirect.

            val loginResponse = client.newCall(loginRequest)
                .execute()
                .use { response ->

                    val location = response.header("Location")

                    if (
                        response.code != 302 &&
                        response.code != 303
                    ) {
                        throw Exception(
                            "Login rejected. Check CAPTCHA and credentials."
                        )
                    }

                    location
                        ?: throw Exception("Login redirect was not received")
                }

            // Follow redirect using the same authenticated session.

            val redirectUrl = BASE_URL.toHttpUrl()
                .resolve(loginResponse)
                ?: throw Exception("Invalid login redirect")

            SastraSessionManager.setAuthenticatedLandingPage(
                redirectUrl.toString()
            )

            val redirectRequest = Request.Builder()
                .url(redirectUrl)
                .header("User-Agent", "Mozilla/5.0")
                .header("Referer", BASE_URL)
                .get()
                .build()

            client.newCall(redirectRequest)
                .execute()
                .use { response ->

                    if (!response.isSuccessful) {
                        throw Exception(
                            "Unable to open SASTRA dashboard"
                        )
                    }

                    response.body?.string()
                        ?: throw Exception("Empty dashboard response")
                }

            // Verify authenticated dashboard.

            val dashboardRequest = Request.Builder()
                .url(DASHBOARD_URL)
                .header("User-Agent", "Mozilla/5.0")
                .header("Referer", redirectUrl.toString())
                .get()
                .build()

            val dashboardHtml =
                client.newCall(dashboardRequest)
                    .execute()
                    .use { response ->

                        if (!response.isSuccessful) {
                            throw Exception(
                                "Dashboard verification failed"
                            )
                        }

                        response.body?.string()
                            ?: throw Exception("Empty dashboard page")
                    }

            val dashboard = Jsoup.parse(dashboardHtml)

            val hasStudentProfile =
                dashboard.selectFirst(".profile-text-bold") != null

            val hasAcademicInformation =
                dashboard.selectFirst("#divAcademic") != null

            val stillOnLoginPage =
                dashboard.selectFirst("input[name=txtRegNumber]") != null

            if (
                stillOnLoginPage ||
                (!hasStudentProfile && !hasAcademicInformation)
            ) {
                throw Exception(
                    "SASTRA login unsuccessful. Check CAPTCHA and credentials."
                )
            }

            // ------------------------------------------------
            // LOGIN SUCCESS EVENT
            // ------------------------------------------------

            // This is called only after successful server verification.
            // Every successful CAPTCHA login increments loginSuccessVersion.
            // DashboardScreen observes that event and fetches student details.

            SastraSessionManager.markAuthenticated(
                redirectUrl.toString()
            )

            Result.success(Unit)

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    // ------------------------------------------------
    // FETCH STUDENT DASHBOARD
    // ------------------------------------------------

    suspend fun fetchStudentProfile(): Result<SastraStudent> =
        withContext(Dispatchers.IO) {

            try {

                val request = Request.Builder()
                    .url(DASHBOARD_URL)
                    .header("User-Agent", "Mozilla/5.0")
                    .header(
                        "Referer",
                        SastraSessionManager.getAuthenticatedLandingPage()
                            ?: BASE_URL
                    )
                    .get()
                    .build()

                val html = client.newCall(request)
                    .execute()
                    .use { response ->

                        if (!response.isSuccessful) {
                            throw Exception(
                                "Dashboard request failed: HTTP ${response.code}"
                            )
                        }

                        response.body?.string()
                            ?: throw Exception("Empty dashboard response")
                    }

                val document = Jsoup.parse(html, DASHBOARD_URL)

                // Student name.

                val name = document
                    .selectFirst(".profile-text-bold")
                    ?.text()
                    ?.trim()
                    ?: throw Exception("Student name not found")

                // Student profile details.

                val profileDetails = document
                    .select(".profile-text")
                    .map { it.text().trim() }
                    .filter { it.isNotBlank() }

                if (profileDetails.isEmpty()) {
                    throw Exception("Student details not found")
                }

                // Academic information.

                val academicElement = document
                    .selectFirst("#divAcademic")
                    ?: throw Exception("Academic information not found")

                val cgpa = academicElement
                    .attr("data-text")
                    .trim()
                    .ifBlank {
                        academicElement.text().trim()
                    }

                if (cgpa.isBlank()) {
                    throw Exception("CGPA not found")
                }

                // Profile image.

                val profileImage = document
                    .selectFirst("img[src*=SImage]")
                    ?.absUrl("src")
                    ?.takeIf { it.isNotBlank() }

                // Build student model.

                val student = SastraStudent(
                    name = name,
                    registerNumber = profileDetails.getOrNull(0) ?: "",
                    degree = profileDetails.getOrNull(1) ?: "",
                    semester = profileDetails.getOrNull(2) ?: "",
                    cgpa = cgpa,
                    profileImageUrl = profileImage
                )

                Result.success(student)

            } catch (e: Exception) {

                Result.failure(e)
            }
        }

    // ------------------------------------------------
    // CLEAR SESSION
    // ------------------------------------------------

    fun clearSession() {
        SastraSessionManager.clearSession()
    }
}
