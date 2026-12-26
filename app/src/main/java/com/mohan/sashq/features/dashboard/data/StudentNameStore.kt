
package com.mohan.sashq.features.dashboard.data

import android.content.Context
import com.mohan.sashq.features.dashboard.models.DashboardStudent

class StudentNameStore(context: Context) {

    private val preferences = context.getSharedPreferences(
        "sashq_student_profile",
        Context.MODE_PRIVATE
    )

    fun getStudent(): DashboardStudent? {
        val name = preferences.getString(KEY_NAME, null)
            ?: return null

        return DashboardStudent(
            name = name,
            degree = preferences.getString(KEY_DEGREE, "") ?: "",
            semester = preferences.getString(KEY_SEMESTER, "") ?: ""
        )
    }

    fun saveStudent(student: DashboardStudent) {
        preferences.edit()
            .putString(KEY_NAME, student.name)
            .putString(KEY_DEGREE, student.degree)
            .putString(KEY_SEMESTER, student.semester)
            .apply()
    }

    fun clearStudent() {
        preferences.edit().clear().apply()
    }

    companion object {
        private const val KEY_NAME = "student_name"
        private const val KEY_DEGREE = "student_degree"
        private const val KEY_SEMESTER = "student_semester"
    }
}
