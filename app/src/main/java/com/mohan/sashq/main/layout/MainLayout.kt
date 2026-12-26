
package com.mohan.sashq.main.layout

import android.util.Log
import android.widget.Toast

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator

import com.mohan.sashq.features.sastralogin.SastraLoginScreen
import com.mohan.sashq.features.sastralogin.data.SastraCredentialStore
import com.mohan.sashq.features.sastralogin.data.SastraCredentials
import com.mohan.sashq.features.sastralogin.data.SastraLoginRepository

import com.mohan.sashq.features.sastralogin.components.SastraPullDownIndicator
import com.mohan.sashq.features.sastralogin.components.rememberSastraPullDownState
import com.mohan.sashq.features.sastralogin.components.sastraPullDownGesture
import com.mohan.sashq.features.sastralogin.components.sastraPullDownOnStaticPage

import com.mohan.sashq.main.components.TopFloatingBar
import com.mohan.sashq.main.components.BottomFloatingBar

import com.mohan.sashq.ui.theme.SasHQColors

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
fun MainLayout(
    engineEnabled: Boolean,
    selectedPage: String,
    onEngineToggle: () -> Unit,
    onSettingsClick: () -> Unit,
    onLoginClick: () -> Unit,
    showLoginPanel: Boolean,
    onLoginDismiss: () -> Unit,
    onPageSelected: (String) -> Unit,
    onSastraLoginSuccess: () -> Unit,
    content: @Composable () -> Unit
) {

    // GLOBAL PULL-DOWN GESTURE STATE

    val pullDownState = rememberSastraPullDownState()

    val colors = SasHQColors.Dark
    val context = LocalContext.current
    val scope = rememberCoroutineScope()


    // CREDENTIAL STORAGE

    val credentialStore = remember {
        SastraCredentialStore(context)
    }


    // SASTRA LOGIN REPOSITORY

    val repository = remember {
        SastraLoginRepository()
    }


    // SAVED CREDENTIALS

    var savedCredentials by remember {
        mutableStateOf<SastraCredentials?>(null)
    }

    var credentialsLoaded by remember {
        mutableStateOf(false)
    }

    var hasSavedCredentials by remember {
        mutableStateOf(false)
    }


    // LOGIN LOADING STATE

    var loginLoading by remember {
        mutableStateOf(false)
    }


    // LOAD SAVED CREDENTIALS

    LaunchedEffect(Unit) {

        Log.d(
            "SasHQ_AUTH",
            "Checking saved SASTRA credentials..."
        )

        try {

            val loadedCredentials = withContext(Dispatchers.IO) {
                credentialStore.load()
            }

            savedCredentials = loadedCredentials
            hasSavedCredentials = loadedCredentials != null

            Log.d(
                "SasHQ_AUTH",
                "Credentials found: $hasSavedCredentials"
            )

        } catch (e: Exception) {

            Log.e(
                "SasHQ_AUTH",
                "Unable to load credentials",
                e
            )

            savedCredentials = null
            hasSavedCredentials = false

        } finally {

            credentialsLoaded = true
        }
    }


    // SHOW LOGIN UNTIL CREDENTIALS ARE SAVED

    LaunchedEffect(credentialsLoaded, hasSavedCredentials) {

        if (!credentialsLoaded) return@LaunchedEffect

        if (!hasSavedCredentials) {

            Log.d(
                "SasHQ_AUTH",
                "No saved credentials. Showing the optional login popup."
            )

            onLoginClick()

        } else {

            Log.d(
                "SasHQ_AUTH",
                "Saved credentials detected. Skipping entry login popup."
            )
        }
    }


    // RESET GESTURE WHEN LOGIN OPENS

    LaunchedEffect(showLoginPanel) {

        if (showLoginPanel) {
            pullDownState.reset()
        }
    }


    // AUTHENTICATION FUNCTION

    fun authenticate(
        registerNumber: String,
        password: String,
        captcha: String,
        saveCredentialsAfterSuccess: Boolean
    ) {

        if (loginLoading) return

        scope.launch {

            loginLoading = true

            try {

                // STEP 1: AUTHENTICATE WITH SASTRA

                val result = withContext(Dispatchers.IO) {

                    repository.login(
                        registerNumber = registerNumber.trim(),
                        password = password,
                        captcha = captcha
                    )
                }


                if (result.isSuccess) {

                    // STEP 2: SAVE ONLY AFTER SUCCESSFUL LOGIN

                    if (saveCredentialsAfterSuccess) {

                        val credentials = SastraCredentials(
                            registerNumber = registerNumber.trim(),
                            password = password
                        )

                        try {

                            withContext(Dispatchers.IO) {
                                credentialStore.save(credentials)
                            }

                            savedCredentials = credentials
                            hasSavedCredentials = true

                            Toast.makeText(
                                context,
                                "Login successful! Credentials saved.",
                                Toast.LENGTH_LONG
                            ).show()

                            Log.d(
                                "SasHQ_AUTH",
                                "Credentials saved successfully."
                            )

                        } catch (storageError: Exception) {

                            Toast.makeText(
                                context,
                                "Login successful, but credentials could not be saved.",
                                Toast.LENGTH_LONG
                            ).show()

                            Log.e(
                                "SasHQ_AUTH",
                                "Credential storage failed",
                                storageError
                            )

                            return@launch
                        }

                    } else {

                        Toast.makeText(
                            context,
                            "SASTRA login successful",
                            Toast.LENGTH_SHORT
                        ).show()
                    }


                    // STEP 3: LOGIN SUCCESS CALLBACK

                    Log.d(
                        "SasHQ_AUTH",
                        "SASTRA authentication successful"
                    )

                    onSastraLoginSuccess()


                    // STEP 4: CLOSE LOGIN POPUP

                    onLoginDismiss()

                } else {

                    // AUTHENTICATION FAILED

                    val error = result.exceptionOrNull()

                    Toast.makeText(
                        context,
                        error?.message
                            ?: "SASTRA login failed. Check your credentials and CAPTCHA.",
                        Toast.LENGTH_LONG
                    ).show()

                    Log.e(
                        "SasHQ_AUTH",
                        "SASTRA authentication failed",
                        error
                    )
                }

            } catch (e: Exception) {

                Toast.makeText(
                    context,
                    e.message ?: "Unable to connect to SASTRA",
                    Toast.LENGTH_LONG
                ).show()

                Log.e(
                    "SasHQ_AUTH",
                    "Authentication error",
                    e
                )

            } finally {

                loginLoading = false
            }
        }
    }


    // APPLICATION LAYOUT

    MaterialTheme {

        Box(
            modifier = Modifier
                .fillMaxSize()

                .sastraPullDownGesture(
                    state = pullDownState,
                    enabled = !showLoginPanel,
                    onLoginRequest = onLoginClick
                )

                .background(colors.background)

                .drawBehind {

                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.backgroundGlow.copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            center = Offset(
                                size.width * 0.5f,
                                0f
                            ),
                            radius = size.width * 1.1f
                        )
                    )

                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(
                                size.width,
                                size.height
                            ),
                            radius = size.width * 0.9f
                        )
                    )
                }

        ) {

            // MAIN APPLICATION CONTENT

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(
                        horizontal = 14.dp,
                        vertical = 10.dp
                    )
                    .blur(
                        radius = if (showLoginPanel) 12.dp else 0.dp
                    ),

                verticalArrangement = Arrangement.SpaceBetween

            ) {

                // TOP BAR - ENGINE TOGGLE REMOVED

                TopFloatingBar(
                    colors = colors,
                    onSettingsClick = onSettingsClick,
                    onLoginClick = onLoginClick
                )


                // CURRENT PAGE CONTENT

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)

                        .sastraPullDownOnStaticPage(
                            state = pullDownState,
                            enabled = !showLoginPanel &&
                                selectedPage in setOf(
                                    "Home",
                                    "Updates",
                                    "Fetch"
                                ),
                            onLoginRequest = onLoginClick
                        )

                ) {

                    content()
                }


                // BOTTOM BAR

                BottomFloatingBar(
                    colors = colors,
                    selectedPage = selectedPage,
                    onPageSelected = onPageSelected
                )
            }


            // SASTRA LOGIN POPUP

            AnimatedVisibility(
                visible = showLoginPanel,

                enter = fadeIn() +
                    scaleIn(initialScale = 0.92f),

                exit = fadeOut() +
                    scaleOut(targetScale = 0.92f),

                modifier = Modifier.fillMaxSize()

            ) {

                Box(
                    modifier = Modifier
                        .fillMaxSize()

                        .sastraPullDownOnStaticPage(
                            state = pullDownState,
                            enabled = showLoginPanel,
                            onLoginRequest = onLoginClick
                        )

                        .background(
                            Color.Black.copy(alpha = 0.48f)
                        )

                        .clickable {

                            if (!loginLoading) {
                                onLoginDismiss()
                            }
                        },

                    contentAlignment = Alignment.Center

                ) {

                    // LOGIN CARD

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(
                                indication = null,
                                interactionSource = null
                            ) {}
                    ) {

                        if (credentialsLoaded) {

                            key(savedCredentials != null) {

                                SastraLoginScreen(
                                    colors = colors,

                                    credentialsVerified =
                                        savedCredentials != null,

                                    // FIRST-TIME LOGIN

                                    onVerifyCredentials = {
                                        registerNumber,
                                        password,
                                        captcha ->

                                        authenticate(
                                            registerNumber = registerNumber,
                                            password = password,
                                            captcha = captcha,
                                            saveCredentialsAfterSuccess = true
                                        )
                                    },

                                    // LOGIN USING SAVED CREDENTIALS

                                    onLogin = { captcha ->

                                        val credentials = savedCredentials

                                        if (credentials == null) {

                                            Toast.makeText(
                                                context,
                                                "Please enter your credentials first",
                                                Toast.LENGTH_SHORT
                                            ).show()

                                        } else {

                                            authenticate(
                                                registerNumber =
                                                    credentials.registerNumber,

                                                password =
                                                    credentials.password,

                                                captcha = captcha,

                                                saveCredentialsAfterSuccess = false
                                            )
                                        }
                                    },

                                    onRefreshCaptcha = {},

                                    // CLOSE LOGIN POPUP

                                    onClose = {
                                        if (!loginLoading) {
                                            onLoginDismiss()
                                        }
                                    }
                                )
                            }

                        } else {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(30.dp),

                                contentAlignment = Alignment.Center

                            ) {

                                CircularProgressIndicator(
                                    color = colors.primary
                                )
                            }
                        }
                    }
                }
            }


            // GLOBAL PULL-DOWN INDICATOR

            SastraPullDownIndicator(
                state = pullDownState,
                colors = colors,
                modifier = Modifier.align(
                    Alignment.TopCenter
                )
            )
        }
    }
}
