package com.mohan.sashq.features.updater.models

import com.mohan.sashq.domain.updater.UpdateInfo

sealed interface UpdateUiState {

    data object Idle : UpdateUiState

    data object Checking : UpdateUiState

    data object UpToDate : UpdateUiState

    data class Available(
        val updateInfo: UpdateInfo
    ) : UpdateUiState

    data class Downloading(
        val progress: Int
    ) : UpdateUiState

    data class Downloaded(
        val apkPath: String
    ) : UpdateUiState

    data object Installing : UpdateUiState

    data class Error(
        val message: String
    ) : UpdateUiState
}
