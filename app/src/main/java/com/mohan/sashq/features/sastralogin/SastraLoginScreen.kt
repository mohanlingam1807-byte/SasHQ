package com.mohan.sashq.features.sastralogin
import androidx.compose.foundation.ExperimentalFoundationApi
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohan.sashq.features.sastralogin.data.SastraLoginRepository
import com.mohan.sashq.features.sastralogin.data.SastraCredentialStore
import com.mohan.sashq.ui.theme.SasHQPalette
import kotlinx.coroutines.launch

@Composable
fun SastraLoginScreen(
    colors: SasHQPalette,
    credentialsVerified: Boolean = false,
    onVerifyCredentials: (String, String, String) -> Unit = { _, _, _ -> },
    onLogin: (String) -> Unit = {},
    onRefreshCaptcha: () -> Unit = {},
    onClose: () -> Unit = {}
) {
    var credentialsExpanded by rememberSaveable {
        mutableStateOf(!credentialsVerified)
    }

    val context = LocalContext.current
    val credentialStore = remember(context) {
        SastraCredentialStore(context)
    }

    var registerNumber by rememberSaveable {
        mutableStateOf("")
    }

    // Password is intentionally not stored in saved instance state.
    var password by remember {
        mutableStateOf("")
    }

    var captcha by rememberSaveable {
        mutableStateOf("")
    }

    // Prevent the same completed CAPTCHA from triggering submission twice.
    var lastSubmittedCaptcha by remember { mutableStateOf<String?>(null) }
    val registerFocusRequester = remember { FocusRequester() }
    val passwordFocusRequester = remember { FocusRequester() }
    val captchaFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val cursorTransition = rememberInfiniteTransition(label = "captcha_cursor")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "captcha_cursor_alpha"
    )

    var passwordVisible by rememberSaveable {
        mutableStateOf(false)
    }

    val repository = remember {
        SastraLoginRepository()
    }

    val scope = rememberCoroutineScope()

    var captchaBitmap by remember {
        mutableStateOf<ImageBitmap?>(null)
    }

    var captchaLoading by remember {
        mutableStateOf(false)
    }

    var captchaError by remember {
        mutableStateOf<String?>(null)
    }

    fun loadCaptcha() {
        if (captchaLoading) return

        scope.launch {
            captchaLoading = true
            captchaError = null
            captcha = ""
            lastSubmittedCaptcha = null
            captchaBitmap = null

            repository.fetchCaptcha().fold(
                onSuccess = { result ->
                    val bitmap = BitmapFactory.decodeByteArray(
                        result.imageBytes,
                        0,
                        result.imageBytes.size
                    )

                    if (bitmap != null) {
                        captchaBitmap = bitmap.asImageBitmap()
                    } else {
                        captchaError = "Unable to decode CAPTCHA"
                    }
                },
                onFailure = { error ->
                    captchaError = error.message
                        ?: "Unable to connect to SASTRA"
                }
            )

            captchaLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadCaptcha()
    }

    // Automatically submit as soon as the fifth CAPTCHA character is entered.
    LaunchedEffect(captcha, registerNumber, password, credentialsExpanded) {
        if (captcha.length == 5 && lastSubmittedCaptcha != captcha) {
            if (credentialsExpanded && (registerNumber.isBlank() || password.isBlank())) {
                captchaError = "Enter your credentials"
            } else {
                lastSubmittedCaptcha = captcha
                keyboardController?.hide()
                if (credentialsExpanded) {
                    onVerifyCredentials(registerNumber.trim(), password, captcha)
                } else {
                    onLogin(captcha)
                }
            }
        } else if (captcha.length < 5) {
            lastSubmittedCaptcha = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .imePadding()
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = colors.primary,
                spotColor = colors.primaryGlow
            )
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.surfaceHighlight,
                        colors.surface,
                        colors.background
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        colors.primaryGlow,
                        colors.border,
                        colors.primary
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(18.dp)
    ) {


        Spacer(modifier = Modifier.height(16.dp))

        // CREDENTIALS SECTION

        AnimatedVisibility(
            visible = credentialsExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {

                // REGISTER NUMBER

                Text(
                    text = "Register Number",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(7.dp))

                LoginInputField(
                    value = registerNumber,
                    onValueChange = {
                        registerNumber = it
                    },
                    placeholder = "Enter your Register Number",
                    colors = colors,
                    focusRequester = registerFocusRequester,
                    imeAction = ImeAction.Next,
                    onImeAction = { passwordFocusRequester.requestFocus() }
                )

                Spacer(modifier = Modifier.height(17.dp))

                // PASSWORD

                Text(
                    text = "Password",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(7.dp))

                LoginInputField(
                    value = password,
                    onValueChange = {
                        password = it
                    },
                    placeholder = "Enter your Password",
                    colors = colors,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onPasswordVisibilityChange = {
                        passwordVisible = !passwordVisible
                    },
                    focusRequester = passwordFocusRequester,
                    imeAction = ImeAction.Next,
                    onImeAction = { captchaFocusRequester.requestFocus() }
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        // Keep the divider with the credential section.
        // It is hidden together with Register Number and Password after credentials are saved.
        AnimatedVisibility(
            visible = credentialsExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.border.copy(alpha = 0.5f))
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        // CAPTCHA HEADER

        Text(
            text = "♢  CAPTCHA",
            color = colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        // CAPTCHA IMAGE

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(55.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .border(
                        1.dp,
                        colors.primary,
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {

                when {

                    captchaLoading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = colors.primary,
                            strokeWidth = 2.dp
                        )
                    }

                    captchaBitmap != null -> {
                        Image(
                            bitmap = captchaBitmap!!,
                            contentDescription = "SASTRA CAPTCHA",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    else -> {
                        Text(
                            text = captchaError ?: "CAPTCHA unavailable",
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // REFRESH CAPTCHA

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceHighlight)
                    .border(
                        1.dp,
                        colors.border,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable {
                        loadCaptcha()
                        onRefreshCaptcha()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (captchaLoading) "..." else "↻",
                    color = colors.primaryGlow,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CAPTCHA INPUT

        Text(
            text = "Enter CAPTCHA",
            color = colors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(10.dp))

        BasicTextField(
            value = captcha,
            onValueChange = {
                captchaError = null
                captcha = it
                    .filter { char -> char.isLetterOrDigit() }
                    .take(5)
                    .uppercase()
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done
            ),
            textStyle = androidx.compose.ui.text.TextStyle(
                color = Color.Transparent,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            ),
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(captchaFocusRequester),
            decorationBox = { innerTextField ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            captchaFocusRequester.requestFocus()
                            keyboardController?.show()
                        }
                ) {
                    repeat(5) { index ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.surfaceHighlight)
                                .border(
                                    width = if (index == captcha.length) 1.5.dp else 1.dp,
                                    color = if (index == captcha.length)
                                        colors.primaryGlow
                                    else
                                        colors.primary,
                                    shape = RoundedCornerShape(9.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val character = captcha.getOrNull(index)
                            if (character != null) {
                                Text(
                                    text = character.toString(),
                                    color = colors.textPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else if (index == captcha.length) {
                                // Custom blinking caret in the next empty CAPTCHA box.
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(23.dp)
                                        .background(
                                            colors.primaryGlow.copy(alpha = cursorAlpha)
                                        )
                                )
                            } else {
                                Text(
                                    text = "–",
                                    color = colors.textSecondary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Keeps the real text input active while the boxes render each character.
                    Box(modifier = Modifier.size(1.dp)) {
                        innerTextField()
                    }
                }
            }
        )

        // Edit Credentials link stays directly below the CAPTCHA input boxes.
        // Tapping it expands the Register Number and Password fields above the CAPTCHA.
        if (credentialsVerified && !credentialsExpanded) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "✎  Edit Credentials",
                color = colors.primaryGlow,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable {
                        registerNumber = credentialStore.load()?.registerNumber.orEmpty()
                        password = ""
                        credentialsExpanded = true
                        loadCaptcha()
                    }
                    .padding(vertical = 4.dp)
            )
        }

        // Automatically focus the CAPTCHA field when the CAPTCHA is ready.
        LaunchedEffect(captchaLoading, captchaBitmap, credentialsExpanded) {
            // When credentials are already saved, focus CAPTCHA directly.
            // During first-time credential entry, focus advances Register Number -> Password -> CAPTCHA.
            if (!credentialsExpanded && !captchaLoading && captchaBitmap != null) {
                captchaFocusRequester.requestFocus()
            }
        }

        if (captchaError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = captchaError.orEmpty(),
                color = colors.textSecondary,
                fontSize = 12.sp
            )
        }

        // CANCEL EDITING

        AnimatedVisibility(
            visible = credentialsExpanded && credentialsVerified,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column {

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(43.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            1.dp,
                            colors.border,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            credentialsExpanded = false
                            password = ""
                            captcha = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cancel Editing",
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        }


    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LoginInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    colors: SasHQPalette,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onPasswordVisibilityChange: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {}
) {

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val fieldScope = rememberCoroutineScope()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceHighlight)
            .border(
                1.dp,
                colors.border,
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier.weight(1f)
        ) {

            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = colors.textSecondary,
                    fontSize = 13.sp
                )
            }

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = colors.textPrimary,
                    fontSize = 14.sp
                ),
                visualTransformation = if (isPassword && !passwordVisible)
                    PasswordVisualTransformation()
                else
                    VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text,
                    imeAction = imeAction
                ),
                keyboardActions = KeyboardActions(
                    onNext = { onImeAction() },
                    onDone = { onImeAction() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(bringIntoViewRequester)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            fieldScope.launch { bringIntoViewRequester.bringIntoView() }
                        }
                    }
                    .then(
                        if (focusRequester != null) Modifier.focusRequester(focusRequester)
                        else Modifier
                    )
            )
        }

        if (isPassword) {
            Text(
                text = if (passwordVisible) "◉" else "◎",
                color = colors.textSecondary,
                modifier = Modifier.clickable {
                    onPasswordVisibilityChange()
                },
                fontSize = 18.sp
            )
        }
    }
}