package com.mohan.sashq.features.dashboard

import com.mohan.sashq.features.dashboard.models.DashboardStudent

data class DashboardState(
    val student: DashboardStudent? = null,
    val studentName: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)