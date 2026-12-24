
package com.mohan.sashq

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log

import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat

import com.mohan.sashq.domain.engine.SasHQEngine
import com.mohan.sashq.service.SasHQForegroundService

class MainActivity : ComponentActivity() {

    private lateinit var sasHQEngine: SasHQEngine

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            Log.d(
                "SasHQ_STARTUP",
                "Notification permission granted: $granted"
            )
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Log.d("SasHQ_STARTUP", "MainActivity created")

        sasHQEngine = SasHQEngine.getInstance(
            applicationContext
        )

        requestNotificationPermission()

        setContent {
            SasHQApp(
                engine = sasHQEngine,

                startMonitoring = {
                    Log.d(
                        "SasHQ_STARTUP",
                        "Requesting foreground service start"
                    )
                    SasHQForegroundService.start(this)
                },

                stopMonitoring = {
                    Log.d(
                        "SasHQ_STARTUP",
                        "Requesting foreground service stop"
                    )
                    SasHQForegroundService.stop(this)
                }
            )
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }
}

