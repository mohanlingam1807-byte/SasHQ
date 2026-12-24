
package com.mohan.sashq.features.fetcher.models

enum class FetchEventType {
    UPDATED,
    SUCCESS,
    FAILED,
    SLEEP_MODE,
    ENGINE_OFF,
    ENGINE_ON,
    MONITORING_RESUMED
}

data class FetchLog(
    val id: String,
    val timestamp: Long,
    val eventType: FetchEventType,
    val message: String
)

enum class FetcherStatus {
    ACTIVE,
    SLEEP_MODE,
    DISABLED,
    FAILED
}

data class MonitoringSchedule(
    val workingStart: String,
    val workingEnd: String,
    val sleepStart: String,
    val sleepEnd: String
)

data class FetcherReportState(
    val status: FetcherStatus? = null,
    val nextFetchTimeIst: String? = null,
    val logs: List<FetchLog> = emptyList(),
    val schedule: MonitoringSchedule? = null
)

