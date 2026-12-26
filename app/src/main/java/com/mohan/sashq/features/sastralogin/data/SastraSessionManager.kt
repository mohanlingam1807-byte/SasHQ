
package com.mohan.sashq.features.sastralogin.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class SastraCookieJar : CookieJar {

    private val cookies = mutableListOf<Cookie>()

    @Synchronized
    override fun saveFromResponse(
        url: HttpUrl,
        cookies: List<Cookie>
    ) {
        cookies.forEach { newCookie ->
            this.cookies.removeAll {
                it.name == newCookie.name &&
                it.domain == newCookie.domain &&
                it.path == newCookie.path
            }

            if (newCookie.expiresAt > System.currentTimeMillis()) {
                this.cookies.add(newCookie)
            }
        }
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()

        cookies.removeAll {
            it.expiresAt <= now
        }

        return cookies.filter {
            it.matches(url)
        }
    }

    @Synchronized
    fun getCookies(url: HttpUrl): List<Cookie> {
        return loadForRequest(url)
    }

    @Synchronized
    fun clear() {
        cookies.clear()
    }
}

object SastraSessionManager {

    private val cookieJar = SastraCookieJar()

    @Volatile
    private var authenticatedLandingPage: String? = null

    private val _isAuthenticated = MutableStateFlow(false)
    val isAuthenticated: StateFlow<Boolean> =
        _isAuthenticated.asStateFlow()

    private val _loginSuccessVersion = MutableStateFlow(0)
    val loginSuccessVersion: StateFlow<Int> =
        _loginSuccessVersion.asStateFlow()

    val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
    
    fun setAuthenticatedLandingPage(url: String) {
        authenticatedLandingPage = url
    }

    fun getAuthenticatedLandingPage(): String? {
        return authenticatedLandingPage
    }

    /**
     * Call this only after CAPTCHA login has been
     * successfully verified by the server.
     *
     * The version increments after EVERY successful login,
     * even if the user was already authenticated.
     */
    @Synchronized
    fun markAuthenticated(landingPage: String? = null) {

        if (!landingPage.isNullOrBlank()) {
            authenticatedLandingPage = landingPage
        }

        _isAuthenticated.value = true

        _loginSuccessVersion.value =
            _loginSuccessVersion.value + 1
    }

    fun getSessionCookies(): List<Cookie> {
        val url = "https://webstream.sastra.edu/sastrapwi/".toHttpUrl()
        return cookieJar.getCookies(url)
    }

    @Synchronized
    fun clearSession() {
        cookieJar.clear()
        authenticatedLandingPage = null
        _isAuthenticated.value = false
    }
}
