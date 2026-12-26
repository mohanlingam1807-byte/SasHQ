
package com.mohan.sashq.features.dashboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohan.sashq.features.dashboard.DashboardViewModel
import com.mohan.sashq.features.sastralogin.data.SastraSessionManager

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    dashboardViewModel: DashboardViewModel = viewModel()
) {

    val state by dashboardViewModel.state.collectAsState()

    val isAuthenticated by
        SastraSessionManager.isAuthenticated.collectAsState()

    val loginVersion by
        SastraSessionManager.loginSuccessVersion.collectAsState()

    LaunchedEffect(loginVersion) {
        if (loginVersion > 0 && isAuthenticated) {
            dashboardViewModel.fetchStudent()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        when {

            !isAuthenticated -> {
                // Demo message is now displayed in TopFloatingBar.
            }

            state.isLoading -> {
                CircularProgressIndicator()
            }

            state.student != null -> {

                val student = state.student!!

                Text(
                    text = student.degree,
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Semester: ${student.semester}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            state.errorMessage != null -> {

                Text(
                    text = "Unable to load student details",
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = state.errorMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.error
                )

                TextButton(
                    onClick = {
                        dashboardViewModel.retry()
                    }
                ) {
                    Text("Retry")
                }
            }

            else -> {
                Text("Your student details will appear here.")
            }
        }
    }
}
