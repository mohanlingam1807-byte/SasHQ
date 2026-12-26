
package com.mohan.sashq.service

import kotlinx.coroutines.CancellationException
// Android notification classes
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service

// Android context and intent
import android.content.Context
import android.content.Intent

// Foreground service information
import android.content.pm.ServiceInfo

// URL handling
import android.net.Uri

// Android system classes
import android.os.Build
import android.os.IBinder
import android.os.PowerManager

// Logging
import android.util.Log

// Notification compatibility library
import androidx.core.app.NotificationCompat

// Our existing fetch engine
import com.mohan.sashq.domain.engine.FetchResult
import com.mohan.sashq.domain.engine.SasHQEngine

// Kotlin coroutines
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

import java.time.Duration

class SasHQForegroundService : Service() {

companion object {

// Action to start website monitoring
const val ACTION_START =
"com.mohan.sashq.action.START_MONITORING"

// Action to stop website monitoring
const val ACTION_STOP =
"com.mohan.sashq.action.STOP_MONITORING"

// Kept for compatibility with any existing callers.
// It no longer represents an AlarmManager trigger.
const val ACTION_RUN_CHECK =
"com.mohan.sashq.action.RUN_CHECK"

// Foreground notification channel
private const val CHANNEL_ID =
"sashq_monitoring_service"

// Foreground notification ID
private const val NOTIFICATION_ID = 1001

// Website fetching interval: 10 minutes
private const val FETCH_INTERVAL_MS =
10 * 60 * 1000L

// Maximum time to hold CPU awake during one fetch
private const val WAKELOCK_TIMEOUT_MS =
45_000L

// ------------------------------------------------
// START SERVICE
// ------------------------------------------------

fun start(context: Context) {

val intent = Intent(
context,
SasHQForegroundService::class.java
).apply {

action = ACTION_START
}

// Android 8+ requires startForegroundService()
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

context.startForegroundService(intent)

} else {

context.startService(intent)
}
}

// ------------------------------------------------
// STOP SERVICE
// ------------------------------------------------

fun stop(context: Context) {

val intent = Intent(
context,
SasHQForegroundService::class.java
).apply {

action = ACTION_STOP
}

context.startService(intent)
}
}

// ----------------------------------------------------
// COROUTINE SCOPE
// ----------------------------------------------------

// SupervisorJob prevents one failed coroutine from
// automatically cancelling unrelated service work.
//
// Dispatchers.IO is suitable for network operations.

private val serviceScope =
CoroutineScope(
SupervisorJob() + Dispatchers.IO
)

// ----------------------------------------------------
// EXISTING ENGINE
// ----------------------------------------------------

private lateinit var engine: SasHQEngine

private lateinit var notificationManager: NotificationManager

private lateinit var powerManager: PowerManager

// Latest announcement URL
private var latestAnnouncementUrl: String? = null

// This job runs our entire monitoring loop.
// Unlike the old checkJob, it remains active
// between individual fetch operations.
private var monitoringJob: Job? = null

// Number of consecutive fetch failures
private var consecutiveFetchFailures = 0

// ----------------------------------------------------
// SERVICE CREATION
// ----------------------------------------------------

override fun onCreate() {

super.onCreate()

Log.d(
"SasHQ_SERVICE",
"Foreground service created"
)

// Initialise existing website fetch engine
engine = SasHQEngine.getInstance(
applicationContext
)

// Initialise notification manager
notificationManager =
getSystemService(
Context.NOTIFICATION_SERVICE
) as NotificationManager

// Initialise power manager
powerManager =
getSystemService(
Context.POWER_SERVICE
) as PowerManager

// Create foreground notification channel
createNotificationChannel()

}

// ----------------------------------------------------
// SERVICE START COMMAND
// ----------------------------------------------------

override fun onStartCommand(
intent: Intent?,
flags: Int,
startId: Int
): Int {

Log.d(
"SasHQ_SERVICE",
"Service command: ${intent?.action}"
)

when (intent?.action) {

// User requested monitoring to stop
ACTION_STOP -> {

stopMonitoring()

return START_NOT_STICKY
}

// Start monitoring.
//
// ACTION_RUN_CHECK is accepted for compatibility,
// but no AlarmManager uses it anymore.
ACTION_START,
ACTION_RUN_CHECK,
null -> {

// Display persistent foreground notification
promoteToForeground(
status = "Starting monitoring...",
lastFetch = "Loading status...",
nextFetch = "Calculating..."
)

// Start continuous monitoring loop
startMonitoringLoop()
}
}

// Ask Android to recreate the service after
// process termination where system policy permits.
return START_STICKY
}

// ----------------------------------------------------
// FOREGROUND SERVICE
// ----------------------------------------------------

private fun promoteToForeground(
status: String,
lastFetch: String,
nextFetch: String
) {

val notification = buildNotification(
status,
lastFetch,
nextFetch
)

// Android 10+ supports specifying the service type.
// Keep this aligned with AndroidManifest.xml.
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

startForeground(
NOTIFICATION_ID,
notification,
ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
)

} else {

startForeground(
NOTIFICATION_ID,
notification
)
}
}

// ----------------------------------------------------
// CONTINUOUS MONITORING LOOP
// ----------------------------------------------------

private fun startMonitoringLoop() {

// Prevent multiple monitoring loops from starting
if (monitoringJob?.isActive == true) {

Log.d(
"SasHQ_SERVICE",
"Monitoring loop already active"
)

return
}

monitoringJob = serviceScope.launch {

Log.d(
"SasHQ_SERVICE",
"Continuous monitoring loop started"
)

// Keep running until the service is stopped
while (currentCoroutineContext().isActive) {

// ----------------------------------------
// CHECK ENGINE STATUS
// ----------------------------------------

if (!engine.isEngineEnabled()) {

Log.d(
"SasHQ_SERVICE",
"Engine disabled. Stopping monitoring."
)

stopForeground(STOP_FOREGROUND_REMOVE)

stopSelf()

break
}

// ----------------------------------------
// CHECK CURRENT IST TIME
// ----------------------------------------

val now = engine.nowIst()

// ----------------------------------------
// ACTIVE WINDOW CHECK
// ----------------------------------------

if (!engine.isWithinActiveWindow(now)) {

consecutiveFetchFailures = 0

// Find the next valid monitoring time.
// This uses the existing engine's
// 09:00-20:00 scheduling logic.
val next = engine.nextAlignedTriggerIst()

updateNotification(
status = "Sleep mode • Monitoring paused",
lastFetch = getLastFetchText(),
nextFetch = engine.formatIstTime(next)
)

// Calculate how long to wait until
// the next scheduled monitoring time.
val waitMillis = Duration.between(
now,
next
).toMillis().coerceAtLeast(1_000L)

Log.d(
"SasHQ_SERVICE",
"Outside monitoring window. " +
"Sleeping for ${waitMillis / 1000} seconds"
)

// No AlarmManager.
// The coroutine waits internally.
delay(waitMillis)

continue
}

// ----------------------------------------
// UPDATE FOREGROUND NOTIFICATION
// ----------------------------------------

updateNotification(
status = "Fetching SASTRA website...",
lastFetch = getLastFetchText(),
nextFetch = "Checking..."
)

Log.d(
"SasHQ_SERVICE",
"Executing website fetch"
)

// ----------------------------------------
// EXECUTE WEBSITE FETCH
// ----------------------------------------

try {

// Obtain a partial wake lock only while
// the fetch operation is running.
//
// This attempts to keep the CPU awake
// during an individual fetch.
val wakeLock =
powerManager.newWakeLock(
PowerManager.PARTIAL_WAKE_LOCK,
"SasHQ::FetchWakeLock"
).apply {

setReferenceCounted(false)

acquire(WAKELOCK_TIMEOUT_MS)
}

val outcome = try {

// Existing fetch engine.
// No changes to parsing or comparison.
engine.executeCheckCycle()

} finally {

// Always release the wake lock.
// This also happens when fetching fails.
if (wakeLock.isHeld) {

wakeLock.release()
}
}

// ------------------------------------
// REFRESH LATEST ANNOUNCEMENT URL
// ------------------------------------

latestAnnouncementUrl =
engine.getCurrentStatus()
.lastUrl
.takeIf { it.isNotBlank() }

// ------------------------------------
// INTERPRET FETCH RESULT
// ------------------------------------

val statusText = when (outcome.result) {

FetchResult.FIRST_FETCH ->
"Monitoring • Baseline saved"

FetchResult.NEW_UPDATE ->
"New academic update detected"

FetchResult.NO_CHANGE ->
"Monitoring • No new updates"

FetchResult.FETCH_FAILED ->
"Fetch failed"

FetchResult.NO_ANNOUNCEMENT ->
"Announcement not found"

FetchResult.ENGINE_DISABLED ->
"Monitoring disabled"

FetchResult.OUTSIDE_ACTIVE_WINDOW ->
"Outside monitoring hours"
}

Log.d(
"SasHQ_SERVICE",
"Fetch result: ${outcome.result}"
)

// ------------------------------------
// DETERMINE NEXT FETCH INTERVAL
// ------------------------------------

var nextDelay = FETCH_INTERVAL_MS

when (outcome.result) {

// --------------------------------
// SUCCESSFUL FETCH
// --------------------------------

FetchResult.FIRST_FETCH,
FetchResult.NEW_UPDATE,
FetchResult.NO_CHANGE -> {

consecutiveFetchFailures = 0

nextDelay = FETCH_INTERVAL_MS
}

// --------------------------------
// FAILED FETCH
// --------------------------------

FetchResult.FETCH_FAILED,
FetchResult.NO_ANNOUNCEMENT -> {

consecutiveFetchFailures++

// Retry progressively:
//
// Failure 1 -> 1 minute
// Failure 2 -> 2 minutes
// Failure 3 -> 5 minutes
// Further failures -> 10 minutes

nextDelay = when (
consecutiveFetchFailures
) {

1 -> 60_000L

2 -> 120_000L

3 -> 300_000L

else -> FETCH_INTERVAL_MS
}

Log.w(
"SasHQ_SERVICE",
"Fetch failure #$consecutiveFetchFailures. " +
"Retrying in ${nextDelay / 60_000} minutes"
)
}

// --------------------------------
// ENGINE DISABLED
// --------------------------------

FetchResult.ENGINE_DISABLED -> {

stopForeground(
STOP_FOREGROUND_REMOVE
)

stopSelf()

break
}

// --------------------------------
// OUTSIDE ACTIVE WINDOW
// --------------------------------

FetchResult.OUTSIDE_ACTIVE_WINDOW -> {

consecutiveFetchFailures = 0

nextDelay = FETCH_INTERVAL_MS
}
}

// ------------------------------------
// CALCULATE NEXT FETCH TIME
// ------------------------------------

val nextFetchTime =
engine.nowIst().plusMinutes(
nextDelay / 60_000L
)

// If the next retry would fall outside
// monitoring hours, use the next valid
// monitoring trigger instead.
val finalNextFetch =

if (
engine.isWithinActiveWindow(
nextFetchTime
)
) {

nextFetchTime

} else {

engine.nextAlignedTriggerIst()
}

// Calculate actual waiting duration.
val actualWait = Duration.between(
engine.nowIst(),
finalNextFetch
).toMillis().coerceAtLeast(1_000L)

// ------------------------------------
// UPDATE SERVICE NOTIFICATION
// ------------------------------------

updateNotification(
status = statusText,
lastFetch = getLastFetchText(),
nextFetch = engine.formatIstTime(
finalNextFetch
)
)

Log.d(
"SasHQ_SERVICE",
"Next fetch in ${actualWait / 1000} seconds"
)
Log.d(
    "SasHQ_HEARTBEAT",
    "Entering wait. Current time: ${engine.formatIstTime(engine.nowIst())} | " +
        "Next fetch: ${engine.formatIstTime(finalNextFetch)}"
)
// ------------------------------------
// WAIT FOR NEXT FETCH
// ------------------------------------

// IMPORTANT:
//
// This replaces AlarmManager.
//
// The same coroutine remains alive,
// waits and executes the next fetch.
delay(actualWait)
Log.d(
    "SasHQ_HEARTBEAT",
    "Wait completed. Current time: ${engine.formatIstTime(engine.nowIst())}"
)
} catch (e: CancellationException) {
    // Cancellation is expected when the service is stopping.
    // Rethrow it so the coroutine can terminate cleanly.
    throw e

} catch (e: Exception) {
    Log.e(
        "SasHQ_SERVICE",
        "Unexpected monitoring error",
        e
    )

    // Retry after 10 minutes following an unexpected exception.
    val next = engine.nowIst().plusMinutes(10)

    updateNotification(
        status = "Error • Monitoring will resume",
        lastFetch = getLastFetchText(),
        nextFetch = engine.formatIstTime(next)
    )

    delay(FETCH_INTERVAL_MS)
}
}
}
}

private fun createNotificationPendingIntent(): PendingIntent {

    // The persistent monitoring notification always opens SasHQ.
    // It must never open the announcement URL.
    val intent = packageManager.getLaunchIntentForPackage(
        packageName
    ) ?: Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        setPackage(packageName)
    }

    intent.addFlags(
        Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP
    )

    return PendingIntent.getActivity(
        this,
        NOTIFICATION_ID,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or
            PendingIntent.FLAG_IMMUTABLE
    )
}

// ----------------------------------------------------
// LAST FETCH INFORMATION
// ----------------------------------------------------

private suspend fun getLastFetchText(): String {

    val snapshot = engine.getCurrentStatus()

    return if (snapshot.lastTitle.isNotBlank()) {

        """
        Last successful fetch: ${snapshot.lastSuccessfulFetch}

        Latest Academic Update:
        ${snapshot.lastTitle}
        """.trimIndent()

    } else {

        """
        Last successful fetch: ${snapshot.lastSuccessfulFetch}

        No announcement data saved yet.
        """.trimIndent()
    }
}

// ----------------------------------------------------
// STOP MONITORING
// ----------------------------------------------------

private fun stopMonitoring() {

Log.d(
"SasHQ_SERVICE",
"Stopping monitoring"
)

// Cancel continuous monitoring coroutine
monitoringJob?.cancel()

monitoringJob = null

// Remove persistent foreground notification
stopForeground(STOP_FOREGROUND_REMOVE)

// Stop Android service
stopSelf()
}

// ----------------------------------------------------
// NOTIFICATION CHANNEL
// ----------------------------------------------------

private fun createNotificationChannel() {

if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

val channel = NotificationChannel(
CHANNEL_ID,
"SasHQ Monitoring",
NotificationManager.IMPORTANCE_LOW
).apply {

description =
"Persistent notification while SasHQ monitors SASTRA"

setShowBadge(false)
}

notificationManager.createNotificationChannel(
channel
)
}
}

// ----------------------------------------------------
// BUILD FOREGROUND NOTIFICATION
// ----------------------------------------------------

private fun buildNotification(
status: String,
lastFetch: String,
nextFetch: String
): Notification {

val notificationText = """
$status

$lastFetch

Next planned fetch: $nextFetch
""".trimIndent()

return NotificationCompat.Builder(
this,
CHANNEL_ID
)

.setSmallIcon(
android.R.drawable.ic_popup_sync
)

.setContentTitle(
"SasHQ • Academic Monitor"
)

.setContentText(status)

.setContentIntent(
createNotificationPendingIntent()
)

.setAutoCancel(false)

.setStyle(
NotificationCompat.BigTextStyle()
.bigText(notificationText)
)

.setOngoing(true)

.setOnlyAlertOnce(true)

.setPriority(
NotificationCompat.PRIORITY_LOW
)

.setCategory(
NotificationCompat.CATEGORY_SERVICE
)

.build()
}

// ----------------------------------------------------
// UPDATE FOREGROUND NOTIFICATION
// ----------------------------------------------------

private fun updateNotification(
status: String,
lastFetch: String,
nextFetch: String
) {

notificationManager.notify(
NOTIFICATION_ID,
buildNotification(
status,
lastFetch,
nextFetch
)
)
}

// ----------------------------------------------------
// SERVICE DESTROYED
// ----------------------------------------------------

override fun onDestroy() {

Log.d(
"SasHQ_SERVICE",
"Foreground service destroyed"
)

// Cancel monitoring coroutine
monitoringJob?.cancel()

monitoringJob = null

// Cancel remaining coroutine work
serviceScope.cancel()

super.onDestroy()
}

// ----------------------------------------------------
// BOUND SERVICE
// ----------------------------------------------------

override fun onBind(intent: Intent?): IBinder? {

// SasHQ uses a started service, not a bound service.
return null
}
}

