
package com.mohan.sashq.features.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mohan.sashq.features.dashboard.data.SastraDashboardRepository
import com.mohan.sashq.features.dashboard.data.StudentDataStore
import com.mohan.sashq.features.sastralogin.data.SastraSessionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SastraDashboardRepository()
    private val studentDataStore = StudentDataStore(application.applicationContext)

    // Load previously saved student data immediately.
    private val savedStudent = studentDataStore.getStudent()

    private val _state = MutableStateFlow(
        DashboardState(
            student = savedStudent,
            studentName = savedStudent?.name,
            isLoading = false,
            errorMessage = null
        )
    )

    val state = _state.asStateFlow()

    // True whenever valid student data exists locally.
    val hasStudentData: Boolean
        get() = studentDataStore.hasStudentData()

    private var fetchJob: Job? = null

    fun fetchStudent() {

        // A real SASTRA session is required for a fresh network fetch.
        if (!SastraSessionManager.isAuthenticated.value) return

        fetchJob?.cancel()

        fetchJob = viewModelScope.launch {

            // Keep the existing student data visible while refreshing.
            _state.value = _state.value.copy(
                isLoading = true,
                errorMessage = null
            )

            repository.fetchStudent().fold(

                onSuccess = { student ->

                    // Save only after a successful fetch.
                    studentDataStore.saveStudent(student)

                    _state.value = DashboardState(
                        student = student,
                        studentName = student.name,
                        isLoading = false,
                        errorMessage = null
                    )
                },

                onFailure = { exception ->

                    // Preserve previously saved student data.
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = exception.message
                            ?: "Unable to refresh student details"
                    )
                }
            )
        }
    }

    fun retry() {
        fetchStudent()
    }
}