package com.mohan.sashq.domain.updater

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val releaseUrl: String
)