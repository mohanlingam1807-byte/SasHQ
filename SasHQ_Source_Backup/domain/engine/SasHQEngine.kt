
package com.mohan.sashq.domain.engine

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import com.mohan.sashq.features.fetcher.models.FetchLog
import com.mohan.sashq.features.fetcher.models.FetchEventType
import com.mohan.sashq.features.fetcher.models.FetcherReportState
import com.mohan.sashq.features.fetcher.models.FetcherStatus
import com.mohan.sashq.features.fetcher.models.MonitoringSchedule

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

import okhttp3.OkHttpClient
import okhttp3.Request

import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

import java.io.IOException
import java.net.URI
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.TimeUnit

private val Context.sasHQDataStore by preferencesDataStore(
    name = "sashq_engine_preferences"
)

// =========================================================
// DATA MODELS
// =========================================================

data class AcademicUpdate(
    val title: String,
    val url: String
)

enum class FetchResult {
    FIRST_FETCH,
    NEW_UPDATE,
    NO_CHANGE,
    FETCH_FAILED,
    NO_ANNOUNCEMENT,
    ENGINE_DISABLED,
    OUTSIDE_ACTIVE_WINDOW
}

data class EngineCycleOutcome(
    val result: FetchResult,
    val update: AcademicUpdate? = null,
    val checkedAt: String = "Never",
    val message: String = ""
)

data class EngineStatusSnapshot(
    val enabled: Boolean = false,
    val lastTitle: String = "",
    val lastUrl: String = "",
    val lastAttemptedCheck: String = "Never",
    val lastSuccessfulFetch: String = "Never",
    val lastResult: FetchResult? = null,
    val lastMessage: String = ""
)

// =========================================================
// MAIN ENGINE
// =========================================================

class SasHQEngine private constructor(
    context: Context
) {

    companion object {

        private const val WEBSITE_URL =
            "https://www.sastra.edu/"

        private const val NOTIFICATION_CHANNEL_ID =
    "sashq_updates_v3"

        private const val UPDATE_NOTIFICATION_ID = 2001
        private const val FETCH_CONFIRMATION_CHANNEL_ID =
    "sashq_fetch_confirmation_v2"

private const val FETCH_CONFIRMATION_NOTIFICATION_ID = 2002
        private const val ACTIVE_START_HOUR = 9
        private const val ACTIVE_END_HOUR = 19

        private const val FETCH_INTERVAL_MINUTES = 10L

        private const val MAX_LOG_ENTRIES = 200

        private val IST =
            ZoneId.of("Asia/Kolkata")

        private val TIME_FORMATTER =
            DateTimeFormatter.ofPattern(
                "dd MMM yyyy, hh:mm:ss a"
            )

        @Volatile
        private var INSTANCE: SasHQEngine? = null

        fun getInstance(context: Context): SasHQEngine {

            return INSTANCE ?: synchronized(this) {

                INSTANCE ?: SasHQEngine(
                    context.applicationContext
                ).also {
                    INSTANCE = it
                }
            }
        }
    }

    private val appContext = context.applicationContext

    private val preferences =
        appContext.sasHQDataStore

    private val fetchMutex = Mutex()

    private val httpClient =
        OkHttpClient.Builder()
            .connectTimeout(50, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    // =====================================================
// CLEAR ALL FETCH LOGS
// =====================================================

suspend fun clearAllLogs() {

    withContext(Dispatchers.IO) {

        preferences.edit { prefs ->
            prefs[Keys.FETCH_LOGS] = "[]"
        }
    }
}
    // =====================================================
    // PREFERENCES
    // =====================================================

    private object Keys {

        val MASTER_ENABLED =
            booleanPreferencesKey("master_enabled")

        val LAST_TITLE =
            stringPreferencesKey("last_title")

        val LAST_URL =
            stringPreferencesKey("last_url")

        val LAST_ATTEMPTED_CHECK =
            stringPreferencesKey("last_attempted_check")

        val LAST_SUCCESSFUL_FETCH =
            stringPreferencesKey("last_successful_fetch")

        val FETCH_LOGS =
            stringPreferencesKey("fetch_logs")

        val LAST_MONITORING_MODE =
            stringPreferencesKey("last_monitoring_mode")
    }

    // =====================================================
    // ENGINE STATE
    // =====================================================

    private val _lastResult =
        MutableStateFlow<FetchResult?>(null)

    private val _lastMessage =
        MutableStateFlow("Engine initialized")

    val lastResult: StateFlow<FetchResult?> =
        _lastResult.asStateFlow()

    val lastMessage: StateFlow<String> =
        _lastMessage.asStateFlow()

    // =====================================================
    // ENGINE ENABLED FLOW
    // =====================================================

    val isEngineEnabled: Flow<Boolean> =
        preferences.data.map { prefs ->
            prefs[Keys.MASTER_ENABLED] ?: false
        }

    // =====================================================
    // FETCH LOG FLOW
    // =====================================================

    val fetchLogs: Flow<List<FetchLog>> =
        preferences.data.map { prefs ->

            decodeLogs(
                prefs[Keys.FETCH_LOGS].orEmpty()
            )
        }

    // =====================================================
    // ENGINE STATUS FLOW
    // =====================================================

    val engineStatus: Flow<EngineStatusSnapshot> =
        preferences.data.map { prefs ->

            EngineStatusSnapshot(

                enabled =
                    prefs[Keys.MASTER_ENABLED] ?: false,

                lastTitle =
                    prefs[Keys.LAST_TITLE] ?: "",

                lastUrl =
                    prefs[Keys.LAST_URL] ?: "",

                lastAttemptedCheck =
                    prefs[Keys.LAST_ATTEMPTED_CHECK] ?: "Never",

                lastSuccessfulFetch =
                    prefs[Keys.LAST_SUCCESSFUL_FETCH] ?: "Never",

                lastResult =
                    _lastResult.value,

                lastMessage =
                    _lastMessage.value
            )
        }

    // =====================================================
    // COMPLETE FETCHER REPORT FLOW
    // =====================================================

    val fetcherReport: Flow<FetcherReportState> =

        combine(
            isEngineEnabled,
            fetchLogs,
            lastResult
        ) { enabled, logs, result ->

            val now = nowIst()

            val withinWorkingHours =
                isWithinActiveWindow(now)

            val status = when {

                !enabled ->
                    FetcherStatus.DISABLED

                !withinWorkingHours ->
                    FetcherStatus.SLEEP_MODE

                result == FetchResult.FETCH_FAILED ||
                    result == FetchResult.NO_ANNOUNCEMENT ->
                    FetcherStatus.FAILED

                else ->
                    FetcherStatus.ACTIVE
            }

            val nextFetchTime =

                if (
                    enabled &&
                    status == FetcherStatus.ACTIVE
                ) {

                    formatIstTime(
                        nextAlignedTriggerIst(now)
                    )

                } else {
                    null
                }

            FetcherReportState(

                logs = logs,

                status = status,

                nextFetchTimeIst = nextFetchTime,

                schedule = MonitoringSchedule(
                    workingStart = "09:00 AM",
                    workingEnd = "07:00 AM",
                    sleepStart = "07:00 AM",
                    sleepEnd = "09:00 AM"
                )
            )
        }

    // =====================================================
    // MASTER CONTROL
    // =====================================================

    suspend fun setMasterEnabled(
        enabled: Boolean
    ) {

        val oldState = isEngineEnabled()

        if (oldState == enabled) return

        preferences.edit { prefs ->

            prefs[Keys.MASTER_ENABLED] = enabled

            prefs[Keys.LAST_MONITORING_MODE] =
                if (enabled) "ACTIVE" else "DISABLED"
        }

        if (enabled) {

            appendLog(
                FetchEventType.ENGINE_ON,
                "Academic monitoring enabled"
            )

        } else {

            appendLog(
                FetchEventType.ENGINE_OFF,
                "Academic monitoring disabled"
            )
        }

        _lastMessage.value =
            if (enabled) {
                "Monitoring enabled"
            } else {
                "Monitoring disabled"
            }

        _lastResult.value = null
    }

    suspend fun isEngineEnabled(): Boolean {

        val prefs = preferences.data.first()

        return prefs[Keys.MASTER_ENABLED] ?: false
    }

    // =====================================================
    // SYSTEM EVENT RECORDING
    // =====================================================

    suspend fun recordSleepMode() {

        if (!isEngineEnabled()) return

        val currentMode =
            preferences.data.first()[
                Keys.LAST_MONITORING_MODE
            ]

        if (currentMode == "SLEEP") return

        preferences.edit { prefs ->

            prefs[Keys.LAST_MONITORING_MODE] = "SLEEP"
        }

        appendLog(
            FetchEventType.SLEEP_MODE,
            "Fetcher entered sleep mode"
        )
    }

    suspend fun recordMonitoringResumed() {

        if (!isEngineEnabled()) return

        val currentMode =
            preferences.data.first()[
                Keys.LAST_MONITORING_MODE
            ]

        if (currentMode == "ACTIVE") return

        preferences.edit { prefs ->

            prefs[Keys.LAST_MONITORING_MODE] = "ACTIVE"
        }

        appendLog(
            FetchEventType.MONITORING_RESUMED,
            "Fetcher resumed monitoring"
        )
    }

    // =====================================================
    // PERSISTENT FETCH LOG STORAGE
    // =====================================================

    private suspend fun appendLog(
        eventType: FetchEventType,
        message: String
    ) {

        val newLog = FetchLog(

            id = UUID.randomUUID().toString(),

            timestamp = System.currentTimeMillis(),

            eventType = eventType,

            message = message
        )

        preferences.edit { prefs ->

            val existingLogs =
                decodeLogs(
                    prefs[Keys.FETCH_LOGS].orEmpty()
                )

            val updatedLogs =
                (existingLogs + newLog)
                    .takeLast(MAX_LOG_ENTRIES)

            prefs[Keys.FETCH_LOGS] =
                encodeLogs(updatedLogs)
        }
    }

    private fun encodeLogs(
        logs: List<FetchLog>
    ): String {

        val array = JSONArray()

        logs.forEach { log ->

            val item = JSONObject().apply {

                put("id", log.id)

                put("timestamp", log.timestamp)

                put("eventType", log.eventType.name)

                put("message", log.message)
            }

            array.put(item)
        }

        return array.toString()
    }

    private fun decodeLogs(
        json: String
    ): List<FetchLog> {

        if (json.isBlank()) return emptyList()

        return try {

            val array = JSONArray(json)

            buildList {

                for (index in 0 until array.length()) {

                    val item =
                        array.optJSONObject(index)
                            ?: continue

                    val eventType = try {

                        FetchEventType.valueOf(
                            item.optString("eventType")
                        )

                    } catch (_: Exception) {
                        continue
                    }

                    add(
                        FetchLog(

                            id = item.optString("id"),

                            timestamp =
                                item.optLong("timestamp"),

                            eventType = eventType,

                            message =
                                item.optString("message")
                        )
                    )
                }
            }

        } catch (_: Exception) {

            emptyList()
        }
    }

    // =====================================================
    // TIME AND SCHEDULING
    // =====================================================

    fun nowIst(): ZonedDateTime {
        return ZonedDateTime.now(IST)
    }

    fun formatIstTime(
        time: ZonedDateTime = nowIst()
    ): String {

        return time
            .withZoneSameInstant(IST)
            .format(TIME_FORMATTER)
    }

    
fun isWithinActiveWindow(
    time: ZonedDateTime = nowIst()
): Boolean {

    val localTime =
        time.withZoneSameInstant(IST).toLocalTime()

    val start =
        LocalTime.of(ACTIVE_START_HOUR, 0)

    if (ACTIVE_END_HOUR == 24) {
        return !localTime.isBefore(start)
    }

    val end =
        LocalTime.of(ACTIVE_END_HOUR, 0)

    return !localTime.isBefore(start) &&
        localTime.isBefore(end)
}


    fun nextAlignedTriggerIst(
        time: ZonedDateTime = nowIst()
    ): ZonedDateTime {

        val current =
            time.withZoneSameInstant(IST)

        val todayStart =
            current.toLocalDate()
                .atTime(ACTIVE_START_HOUR, 0)
                .atZone(IST)

        // LocalTime accepts hours 0..23 only. Treat 24 as
        // the start of the following day (midnight).
        val todayEnd =
            if (ACTIVE_END_HOUR == 24) {
                current.toLocalDate()
                    .plusDays(1)
                    .atStartOfDay(IST)
            } else {
                current.toLocalDate()
                    .atTime(ACTIVE_END_HOUR, 0)
                    .atZone(IST)
            }

        if (current.isBefore(todayStart)) {
            return todayStart
        }

        if (!current.isBefore(todayEnd)) {

            return current.toLocalDate()
                .plusDays(1)
                .atTime(ACTIVE_START_HOUR, 0)
                .atZone(IST)
        }

        val elapsedMinutes =
            Duration.between(
                todayStart,
                current
            ).toMinutes()

        val nextSlot =
            (
                elapsedMinutes / FETCH_INTERVAL_MINUTES + 1
            ) * FETCH_INTERVAL_MINUTES

        val next =
            todayStart.plusMinutes(nextSlot)

        return if (next.isBefore(todayEnd)) {

            next

        } else {

            current.toLocalDate()
                .plusDays(1)
                .atTime(ACTIVE_START_HOUR, 0)
                .atZone(IST)
        }
    }

    fun millisUntilNextAlignedTrigger(
        time: ZonedDateTime = nowIst()
    ): Long {

        return Duration.between(
            time.withZoneSameInstant(IST),
            nextAlignedTriggerIst(time)
        ).toMillis().coerceAtLeast(0L)
    }

    // =====================================================
    // URL NORMALIZATION
    // =====================================================

    fun normalizeUrl(
        rawUrl: String
    ): String {

        val trimmed = rawUrl.trim()

        if (trimmed.isBlank()) return ""

        return try {

            val uri = URI(trimmed).normalize()

            val scheme =
                uri.scheme?.lowercase() ?: return ""

            val authority =
                uri.rawAuthority?.lowercase() ?: return ""

            val path =
                uri.rawPath
                    ?.replace(Regex("/+$"), "")
                    .orEmpty()
                    .ifBlank { "/" }

            val query =
                uri.rawQuery?.let { "?$it" } ?: ""

            "$scheme://$authority$path$query"

        } catch (_: Exception) {

            trimmed
                .substringBefore("#")
                .removeSuffix("/")
        }
    }

    private fun makeAbsoluteUrl(
        href: String
    ): String {

        return try {

            URI(WEBSITE_URL)
                .resolve(href.trim())
                .toString()

        } catch (_: Exception) {

            ""
        }
    }

    // =====================================================
    // HTTP FETCHER
    // =====================================================

    private suspend fun fetchHomepage(): String =
        withContext(Dispatchers.IO) {

            val request =
                Request.Builder()
                    .url(WEBSITE_URL)
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Android; SasHQ)"
                    )
                    .header(
                        "Accept",
                        "text/html,application/xhtml+xml"
                    )
                    .build()

            httpClient.newCall(request)
                .execute()
                .use { response ->

                    if (!response.isSuccessful) {

                        throw IOException(
                            "HTTP error: ${response.code}"
                        )
                    }

                    response.body?.string()
                        ?: throw IOException(
                            "Empty website response"
                        )
                }
        }

    // =====================================================
    // ACADEMIC UPDATES PARSER
    // =====================================================

    private fun parseAcademicUpdate(
        html: String
    ): AcademicUpdate? {

        val document =
            Jsoup.parse(
                html,
                WEBSITE_URL
            )

        val knownSection =
            document
                .select("div.newseventcontent")
                .firstOrNull { section ->

                    section.selectFirst("h1")
                        ?.text()
                        ?.trim()
                        ?.equals(
                            "Academic Updates",
                            ignoreCase = true
                        ) == true
                }

        val knownLink =
            knownSection?.selectFirst(
                "div.acdmar ul.category-module.mod-list > li:first-child a.mod-articles-category-title"
            )

        if (knownLink != null) {

            return academicUpdateFromLink(knownLink)
        }

        val heading =
            document
                .select("h1, h2, h3, h4, h5, h6")
                .firstOrNull {

                    it.text()
                        .trim()
                        .equals(
                            "Academic Updates",
                            ignoreCase = true
                        )
                } ?: return null

        val section =
            findAnnouncementSection(heading)
                ?: heading.parent()

        val firstLink =
            section?.selectFirst(
                "ul li a[href], ol li a[href]"
            )

        return firstLink?.let {
            academicUpdateFromLink(it)
        }
    }

    private fun findAnnouncementSection(
        heading: Element
    ): Element? {

        var current: Element? = heading

        repeat(5) {

            current = current?.parent()

            val candidate =
                current ?: return null

            val hasAnnouncementList =
                candidate.selectFirst(
                    "ul li a[href]"
                ) != null ||
                candidate.selectFirst(
                    "ol li a[href]"
                ) != null

            if (hasAnnouncementList) {
                return candidate
            }
        }

        return null
    }

    private fun academicUpdateFromLink(
        link: Element
    ): AcademicUpdate? {

        val title =
            link.text().trim()

        val href =
            link.attr("href").trim()

        if (title.isBlank() || href.isBlank()) {
            return null
        }

        val absoluteUrl =
            makeAbsoluteUrl(href)

        if (absoluteUrl.isBlank()) {
            return null
        }

        return AcademicUpdate(
            title = title,
            url = absoluteUrl
        )
    }

    // =====================================================
    // LIVE FETCH DIAGNOSTIC
    // =====================================================

    suspend fun testLiveAcademicUpdate(): String =
        withContext(Dispatchers.IO) {

            try {

                android.util.Log.i(
                    "SasHQ_FETCH_TEST",
                    "Starting live SASTRA homepage request..."
                )

                val html = fetchHomepage()

                android.util.Log.i(
                    "SasHQ_FETCH_TEST",
                    "Homepage downloaded. HTML size: ${html.length}"
                )

                val update =
                    parseAcademicUpdate(html)

                if (update == null) {
    android.util.Log.e(
        "SasHQ_FETCH_TEST",
        "Academic Updates announcement not found"
    )

    return@withContext "Parser failed: No announcement found."
}

                val result = """
                    LIVE FETCH SUCCESS

                    Title: ${update.title}

                    URL: ${update.url}

                    Normalized URL: ${normalizeUrl(update.url)}
                """.trimIndent()

                android.util.Log.i(
                    "SasHQ_FETCH_TEST",
                    result
                )

                result

            } catch (e: Exception) {

                val error =
                    "FETCH FAILED: ${e.javaClass.simpleName}: ${e.message}"

                android.util.Log.e(
                    "SasHQ_FETCH_TEST",
                    error,
                    e
                )

                error
            }
        }

    // =====================================================
    // FETCH CYCLE
    // =====================================================

    suspend fun executeCheckCycle(
        ignoreTimeWindow: Boolean = false
    ): EngineCycleOutcome = fetchMutex.withLock {

        val checkedAt =
            formatIstTime()

        // MASTER OFF

        if (!isEngineEnabled()) {

            return@withLock finish(
                result = FetchResult.ENGINE_DISABLED,
                checkedAt = checkedAt,
                message = "Monitoring is disabled"
            )
        }

        // WORKING HOURS

        if (
            !ignoreTimeWindow &&
            !isWithinActiveWindow()
        ) {

            return@withLock finish(
                result = FetchResult.OUTSIDE_ACTIVE_WINDOW,
                checkedAt = checkedAt,
                message = "Outside monitoring hours"
            )
        }

        // SAVE ATTEMPT TIME

        preferences.edit { prefs ->

            prefs[Keys.LAST_ATTEMPTED_CHECK] =
                checkedAt
        }

        try {

            // DOWNLOAD WEBSITE

            val html =
                fetchHomepage()

            // PARSE ANNOUNCEMENT

            val update =
                parseAcademicUpdate(html)

            if (update == null) {

                appendLog(
                    FetchEventType.FAILED,
                    "Academic Updates announcement not found"
                )

                return@withLock finish(
                    result = FetchResult.NO_ANNOUNCEMENT,
                    checkedAt = checkedAt,
                    message = "Academic Updates announcement not found"
                )
            }

            // NORMALIZE URL

            val normalizedNewUrl =
                normalizeUrl(update.url)

            if (normalizedNewUrl.isBlank()) {

                appendLog(
                    FetchEventType.FAILED,
                    "Announcement URL is invalid"
                )

                return@withLock finish(
                    result = FetchResult.FETCH_FAILED,
                    checkedAt = checkedAt,
                    message = "Announcement URL is invalid"
                )
            }

            // GET PREVIOUS DATA

            val oldPreferences =
                preferences.data.first()

            val previousUrl =
                oldPreferences[Keys.LAST_URL].orEmpty()

            val normalizedPreviousUrl =
                normalizeUrl(previousUrl)

            // COMPARE ANNOUNCEMENTS

            val result =
                when {

                    normalizedPreviousUrl.isBlank() ->
                        FetchResult.FIRST_FETCH

                    normalizedPreviousUrl != normalizedNewUrl ->
                        FetchResult.NEW_UPDATE

                    else ->
                        FetchResult.NO_CHANGE
                }

            // SAVE SUCCESSFUL FETCH

            preferences.edit { prefs ->

                prefs[Keys.LAST_TITLE] =
                    update.title

                prefs[Keys.LAST_URL] =
                    normalizedNewUrl

                prefs[Keys.LAST_SUCCESSFUL_FETCH] =
                    checkedAt
            }

            // RECORD EVENT

            val message =
                when (result) {

                    FetchResult.FIRST_FETCH ->
                        "Initial announcement saved as baseline: ${update.title}"

                    FetchResult.NEW_UPDATE ->
                        "New academic announcement detected: ${update.title}"

                    FetchResult.NO_CHANGE ->
                        "Fetch successful. No new announcement."

                    else ->
                        ""
                }

            when (result) {

                FetchResult.FIRST_FETCH -> {

                    appendLog(
                        FetchEventType.SUCCESS,
                        message
                    )
                }

                FetchResult.NEW_UPDATE -> {

                    appendLog(
                        FetchEventType.UPDATED,
                        message
                    )
                }

                FetchResult.NO_CHANGE -> {

                    appendLog(
                        FetchEventType.SUCCESS,
                        message
                    )
                }

                else -> Unit
            }

            // UPDATE ENGINE STATE

            val outcome =
                finish(
                    result = result,
                    checkedAt = checkedAt,
                    update = update,
                    message = message
                )

            // Only a genuinely new announcement creates an alert.
// The initial baseline and unchanged fetches stay silent.
            if (result == FetchResult.NEW_UPDATE) {
                showNewUpdateNotification(update)
            }

            outcome

        } catch (exception: Exception) {

            val errorMessage =
                exception.message ?: "Unknown fetch error"

            appendLog(
                FetchEventType.FAILED,
                errorMessage
            )

            finish(
                result = FetchResult.FETCH_FAILED,
                checkedAt = checkedAt,
                message = errorMessage
            )
        }
    }

    // =====================================================
    // RESULT HANDLER
    // =====================================================

    private fun finish(
        result: FetchResult,
        checkedAt: String,
        update: AcademicUpdate? = null,
        message: String
    ): EngineCycleOutcome {

        _lastResult.value = result

        _lastMessage.value = message

        return EngineCycleOutcome(
            result = result,
            update = update,
            checkedAt = checkedAt,
            message = message
        )
    }

    // =====================================================
    // PERSISTED STATUS
    // =====================================================

    suspend fun getCurrentStatus(): EngineStatusSnapshot {

        val prefs =
            preferences.data.first()

        return EngineStatusSnapshot(

            enabled =
                prefs[Keys.MASTER_ENABLED] ?: false,

            lastTitle =
                prefs[Keys.LAST_TITLE] ?: "",

            lastUrl =
                prefs[Keys.LAST_URL] ?: "",

            lastAttemptedCheck =
                prefs[Keys.LAST_ATTEMPTED_CHECK] ?: "Never",

            lastSuccessfulFetch =
                prefs[Keys.LAST_SUCCESSFUL_FETCH] ?: "Never",

            lastResult =
                _lastResult.value,

            lastMessage =
                _lastMessage.value
        )
    }

    // =====================================================
    // NOTIFICATION CHANNEL
    // =====================================================

    fun createNotificationChannel() {

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

        val manager =
            appContext.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            "SasHQ Academic Updates",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {

            description =
                "Alerts for new SASTRA academic announcements"

            // Default Android notification sound
            setSound(
                android.provider.Settings.System.DEFAULT_NOTIFICATION_URI,
                android.media.AudioAttributes.Builder()
                    .setUsage(
                        android.media.AudioAttributes.USAGE_NOTIFICATION
                    )
                    .setContentType(
                        android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION
                    )
                    .build()
            )

            enableVibration(true)

            // Request approximately 60 seconds of vibration:
            // 40 cycles of 1000 ms vibration + 500 ms pause.
            // Android/OEM settings may shorten or suppress it.
            vibrationPattern = LongArray(81) { index ->
                when {
                    index == 0 -> 0L
                    index % 2 == 1 -> 1000L
                    else -> 500L
                }
            }

            setShowBadge(true)
        }

        manager.createNotificationChannel(channel)
    }
}


    private fun canPostNotifications(): Boolean {

        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {

            return ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }

        return true
    }

    // =========================================================
    // FETCH CONFIRMATION NOTIFICATION
    // =========================================================

    private fun createFetchConfirmationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            val channel = NotificationChannel(
                FETCH_CONFIRMATION_CHANNEL_ID,
                "SasHQ Fetch Confirmation",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description =
                    "Strong vibration confirmation after every successful SASTRA check"

                // Silent channel with a stronger multi-pulse vibration.
                setSound(null, null)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 100, 300, 100, 500)
                setShowBadge(false)
            }

            manager.createNotificationChannel(channel)
        }
    }

    private fun showFetchConfirmationNotification() {
        if (!canPostNotifications()) return

        createFetchConfirmationChannel()

        val manager = appContext.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        // Replace the previous confirmation so each successful check
        // can alert again.
        manager.cancel(FETCH_CONFIRMATION_NOTIFICATION_ID)

        val notification = NotificationCompat.Builder(
            appContext,
            FETCH_CONFIRMATION_CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_popup_sync)
            .setContentTitle("SasHQ â€¢ Fetch complete")
            .setContentText("SASTRA checked successfully. No new update.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOngoing(true)
            .setAutoCancel(false)
            // Allow the next successful fetch to vibrate again.
            .setOnlyAlertOnce(false)
            .build()

        manager.notify(
            FETCH_CONFIRMATION_NOTIFICATION_ID,
            notification
        )
    }

    // =====================================================
    // NEW UPDATE NOTIFICATION
    // =====================================================

    private fun showNewUpdateNotification(
        update: AcademicUpdate
    ) {
        if (!canPostNotifications()) return

        createNotificationChannel()

        val manager = appContext.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        // Tapping this alert opens the announcement in the
        // phone's default browser. The URL is not displayed.
        val openUrlIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(update.url)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val pendingIntent = PendingIntent.getActivity(
            appContext,
            UPDATE_NOTIFICATION_ID,
            openUrlIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            appContext,
            NOTIFICATION_CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("ðŸŽ“ NEW SASTRA ANNOUNCEMENT")
            .setContentText("New academic update detected!")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(update.title)
            )
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .build()

        manager.notify(
            UPDATE_NOTIFICATION_ID,
            notification
        )
    }
    
}

