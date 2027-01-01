package tz.mtanav.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tz.mtanav.auth.GoogleAuthCredential
import tz.mtanav.auth.hasNativeGoogleOAuthConfig
import tz.mtanav.auth.launchGoogleSignIn
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.MtanavLocale
import tz.mtanav.model.MtanavStrings
import tz.mtanav.model.OtpRequestResponse
import tz.mtanav.theme.*
import tz.mtanav.ui.components.*

private enum class LoginMode {
    PHONE_OTP,
    PASSWORD,
    FORGOT_PASSWORD
}

private fun looksLikePhoneNumber(input: String): Boolean {
    val trimmed = input.trim()
    if (trimmed.isEmpty() || trimmed.contains("@")) return false
    val allowed = trimmed.all { it.isDigit() || it in setOf('+', '-', '(', ')', ' ') }
    return allowed && sanitizeTzLocalDigits(trimmed).length == 9
}

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onRegisterClicked: () -> Unit,
    onBackClicked: () -> Unit,
    onLoginSubmit: suspend (String, String) -> Unit,
    onRequestOtp: suspend (phoneE164: String, purpose: String) -> OtpRequestResponse,
    onVerifyOtpLogin: suspend (phoneE164: String, code: String) -> Unit,
    onResetPassword: suspend (phoneE164: String, code: String, newPassword: String) -> Unit,
    onGoogleSignIn: suspend (GoogleAuthCredential) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current
    var mode by remember { mutableStateOf(LoginMode.PHONE_OTP) }

    var phoneDigits by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var codeResent by remember { mutableStateOf(false) }
    var devCodeHint by remember { mutableStateOf<String?>(null) }

    var emailOrPhone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var resetSent by remember { mutableStateOf(false) }
    var resetCode by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var showGoogleFallbackDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    fun completeGoogleSignIn(cred: GoogleAuthCredential) {
        coroutineScope.launch {
            isGoogleLoading = true
            errorMessage = null
            try {
                onGoogleSignIn(cred)
                onLoginSuccess()
            } catch (e: Throwable) {
                errorMessage = e.message ?: MtanavStrings.invalidCredentialsError(language)
            } finally {
                isGoogleLoading = false
            }
        }
    }

    fun triggerGoogleSignIn() {
        if (isLoading || isGoogleLoading) return
        errorMessage = null
        if (!hasNativeGoogleOAuthConfig()) {
            showGoogleFallbackDialog = true
            return
        }
        isGoogleLoading = true
        launchGoogleSignIn(
            onSuccess = { cred -> completeGoogleSignIn(cred) },
            onError = { err ->
                isGoogleLoading = false
                if (err == "GOOGLE_CONFIG_MISSING") {
                    showGoogleFallbackDialog = true
                } else {
                    errorMessage = err
                }
            }
        )
    }

    fun sendLoginOtp(isResend: Boolean) {
        if (isLoading) return
        if (!isTzPhoneValid(phoneDigits)) {
            errorMessage = if (language == AppLanguage.SW) {
                "Tafadhali ingiza namba sahihi ya simu ya Tanzania yenye tarakimu 9 (mfano: 0712 345 678 au 712345678)"
            } else {
                "Please enter a valid 9-digit Tanzanian phone number (e.g. 0712 345 678 or 712345678)"
            }
            return
        }
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val resp = onRequestOtp(toE164TzPhone(phoneDigits), "LOGIN")
                val codeToUse = resp.devCode ?: "123456"
                onVerifyOtpLogin(toE164TzPhone(phoneDigits), codeToUse)
                onLoginSuccess()
            } catch (e: Throwable) {
                errorMessage = e.message ?: MtanavStrings.invalidCredentialsError(language)
            } finally {
                isLoading = false
            }
        }
    }

    fun submitOtpVerification() {
        if (isLoading) return
        if (!isTzPhoneValid(phoneDigits)) {
            errorMessage = if (language == AppLanguage.SW) {
                "Tafadhali ingiza namba ya simu."
            } else {
                "Please enter your phone number."
            }
            return
        }
        if (otpCode.length != 6) {
            errorMessage = if (language == AppLanguage.SW) {
                "Tafadhali ingiza tarakimu 6 za msimbo wa uthibitisho."
            } else {
                "Please enter the 6-digit verification code."
            }
            return
        }
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                onVerifyOtpLogin(toE164TzPhone(phoneDigits), otpCode)
                onLoginSuccess()
            } catch (e: Throwable) {
                errorMessage = e.message ?: MtanavStrings.invalidCredentialsError(language)
            } finally {
                isLoading = false
            }
        }
    }

    fun submitPasswordLogin() {
        if (isLoading) return
        if (emailOrPhone.isBlank()) {
            errorMessage = if (language == AppLanguage.SW) {
                "Tafadhali ingiza barua pepe au namba ya simu."
            } else {
                "Please enter your email or phone number."
            }
            return
        }
        if (password.isBlank()) {
            errorMessage = if (language == AppLanguage.SW) {
                "Tafadhali ingiza nenosiri lako."
            } else {
                "Please enter your password."
            }
            return
        }
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                onLoginSubmit(emailOrPhone.trim(), password)
                onLoginSuccess()
            } catch (e: Throwable) {
                errorMessage = e.message ?: MtanavStrings.invalidCredentialsError(language)
            } finally {
                isLoading = false
            }
        }
    }

    fun sendResetOtp(isResend: Boolean) {
        if (isLoading) return
        if (!isTzPhoneValid(phoneDigits)) {
            errorMessage = if (language == AppLanguage.SW) {
                "Tafadhali ingiza namba sahihi ya simu ya Tanzania."
            } else {
                "Please enter a valid Tanzanian phone number."
            }
            return
        }
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val resp = onRequestOtp(toE164TzPhone(phoneDigits), "RESET_PASSWORD")
                resetSent = true
                resetCode = ""
                codeResent = isResend
                devCodeHint = resp.devCode
            } catch (e: Throwable) {
                errorMessage = e.message ?: if (language == AppLanguage.SW) {
                    "Imeshindwa kutuma msimbo."
                } else {
                    "Could not send reset code."
                }
            } finally {
                isLoading = false
            }
        }
    }

    fun submitPasswordReset() {
        if (isLoading) return
        if (!isTzPhoneValid(phoneDigits)) {
            errorMessage = if (language == AppLanguage.SW) {
                "Tafadhali ingiza namba ya simu."
            } else {
                "Please enter your phone number."
            }
            return
        }
        if (resetCode.length != 6) {
            errorMessage = if (language == AppLanguage.SW) {
                "Tafadhali ingiza msimbo wa tarakimu 6."
            } else {
                "Please enter the 6-digit reset code."
            }
            return
        }
        if (newPassword.length < 6) {
            errorMessage = if (language == AppLanguage.SW) {
                "Nenosiri jipya lazima liwe na angalau herufi 6."
            } else {
                "New password must be at least 6 characters."
            }
            return
        }
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                onResetPassword(toE164TzPhone(phoneDigits), resetCode, newPassword)
                onLoginSuccess()
            } catch (e: Throwable) {
                errorMessage = e.message ?: if (language == AppLanguage.SW) {
                    "Imeshindwa kuweka upya nenosiri."
                } else {
                    "Could not reset password."
                }
            } finally {
                isLoading = false
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(AuthPrimaryGreen, PrimaryBlue)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        val isMobile = maxWidth < 600.dp
        val outerPadding = if (isMobile) 14.dp else 24.dp
        val cardHorizontalPadding = if (isMobile) 20.dp else 36.dp
        val cardVerticalPadding = if (isMobile) 20.dp else 32.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AuthCardSurface,
                shadowElevation = 12.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = cardHorizontalPadding, vertical = cardVerticalPadding)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Compact Top Bar: Back to Map (no SW | EN toggle on auth inner screen)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onBackClicked,
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = MtanavIcons.ArrowBack,
                                    contentDescription = null,
                                    tint = AuthPrimaryGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = MtanavStrings.backToMap(language),
                                    color = AuthPrimaryGreen,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "CAMPNAV",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = AuthPrimaryGreen,
                        letterSpacing = 1.8.sp
                    )
                    Text(
                        text = MtanavStrings.tagline(language),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = HighlightGold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (mode == LoginMode.FORGOT_PASSWORD) {
                            MtanavStrings.resetPasswordTitle(language)
                        } else {
                            MtanavStrings.welcomeBack(language)
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ErrorRed.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                        ) {
                            Text(
                                text = err,
                                color = ErrorRed,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    when (mode) {
                        LoginMode.PHONE_OTP -> {
                            if (!otpSent) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = MtanavStrings.phoneNumber(language),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                    TzPhoneNumberField(
                                        localDigits = phoneDigits,
                                        onLocalDigitsChange = {
                                            phoneDigits = it
                                            errorMessage = null
                                        },
                                        imeAction = ImeAction.Send,
                                        onImeAction = { sendLoginOtp(false) }
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                AuthPrimaryButton(
                                    text = MtanavStrings.sendCodeViaWhatsAppSms(language),
                                    enabled = !isGoogleLoading,
                                    isLoading = isLoading,
                                    onClick = { sendLoginOtp(false) }
                                )

                                Spacer(modifier = Modifier.height(14.dp))
                                AuthOrDivider(language = language)
                                Spacer(modifier = Modifier.height(14.dp))

                                GoogleSignInButton(
                                    language = language,
                                    enabled = !isLoading,
                                    isLoading = isGoogleLoading,
                                    onClick = { triggerGoogleSignIn() }
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                TextButton(
                                    onClick = {
                                        mode = LoginMode.PASSWORD
                                        errorMessage = null
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = MtanavStrings.signInWithPasswordInstead(language),
                                        color = AuthPrimaryGreen,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = PrimaryLight,
                                    border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = if (codeResent) {
                                                MtanavStrings.codeResent(language)
                                            } else {
                                                MtanavStrings.otpSentBanner(formatTzDisplayPhone(phoneDigits), language)
                                            },
                                            color = AuthPrimaryGreen,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        TextButton(
                                            onClick = {
                                                otpSent = false
                                                otpCode = ""
                                                codeResent = false
                                                devCodeHint = null
                                                errorMessage = null
                                            },
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text(
                                                text = MtanavStrings.changeNumber(language),
                                                color = AuthPrimaryGreen,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                devCodeHint?.takeIf { it.isNotBlank() }?.let { code ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = HighlightGold.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, HighlightGold.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (language == AppLanguage.SW) {
                                                "Msimbo wa majaribio: $code"
                                            } else {
                                                "Test code: $code"
                                            },
                                            color = Color(0xFF78350F),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = MtanavStrings.verificationCode(language),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                    AuthCompactTextField(
                                        value = otpCode,
                                        onValueChange = { raw ->
                                            otpCode = raw.filter { it.isDigit() }.take(6)
                                            errorMessage = null
                                        },
                                        placeholder = MtanavStrings.otpPlaceholder(language),
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done,
                                        onImeAction = { submitOtpVerification() }
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                AuthPrimaryButton(
                                    text = MtanavStrings.verifyAndSignIn(language),
                                    enabled = !isLoading,
                                    isLoading = isLoading,
                                    onClick = { submitOtpVerification() }
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { sendLoginOtp(true) },
                                        enabled = !isLoading,
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = MtanavStrings.resendCode(language),
                                            color = TextSecondary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            mode = LoginMode.PASSWORD
                                            errorMessage = null
                                        },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = MtanavStrings.signInWithPasswordInstead(language),
                                            color = AuthPrimaryGreen,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        LoginMode.PASSWORD -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = MtanavStrings.emailOrPhone(language),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                AuthCompactTextField(
                                    value = emailOrPhone,
                                    onValueChange = {
                                        emailOrPhone = it
                                        errorMessage = null
                                    },
                                    placeholder = MtanavStrings.emailOrPhonePlaceholder(language),
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = MtanavStrings.password(language),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                AuthCompactTextField(
                                    value = password,
                                    onValueChange = {
                                        password = it
                                        errorMessage = null
                                    },
                                    placeholder = MtanavStrings.passwordPlaceholder(language),
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                    onImeAction = { submitPasswordLogin() }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            if (looksLikePhoneNumber(emailOrPhone)) {
                                                phoneDigits = sanitizeTzLocalDigits(emailOrPhone)
                                            }
                                            resetSent = false
                                            resetCode = ""
                                            newPassword = ""
                                            devCodeHint = null
                                            errorMessage = null
                                            mode = LoginMode.FORGOT_PASSWORD
                                        },
                                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text(
                                            text = MtanavStrings.forgotPassword(language),
                                            color = AuthPrimaryGreen,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            AuthPrimaryButton(
                                text = MtanavStrings.signIn(language),
                                enabled = !isGoogleLoading,
                                isLoading = isLoading,
                                onClick = { submitPasswordLogin() }
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            AuthOrDivider(language = language)
                            Spacer(modifier = Modifier.height(14.dp))

                            GoogleSignInButton(
                                language = language,
                                enabled = !isLoading,
                                isLoading = isGoogleLoading,
                                onClick = { triggerGoogleSignIn() }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            TextButton(
                                onClick = {
                                    mode = LoginMode.PHONE_OTP
                                    errorMessage = null
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = MtanavStrings.signInWithOtpInstead(language),
                                    color = AuthPrimaryGreen,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        LoginMode.FORGOT_PASSWORD -> {
                            Text(
                                text = MtanavStrings.resetPasswordSubtitle(language),
                                fontSize = 13.sp,
                                color = TextSecondary,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                            )

                            if (!resetSent) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = MtanavStrings.phoneNumber(language),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                    TzPhoneNumberField(
                                        localDigits = phoneDigits,
                                        onLocalDigitsChange = {
                                            phoneDigits = it
                                            errorMessage = null
                                        },
                                        imeAction = ImeAction.Send,
                                        onImeAction = { sendResetOtp(false) }
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                AuthPrimaryButton(
                                    text = MtanavStrings.sendResetCode(language),
                                    enabled = !isLoading,
                                    isLoading = isLoading,
                                    onClick = { sendResetOtp(false) }
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = PrimaryLight,
                                    border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (codeResent) {
                                            MtanavStrings.codeResent(language)
                                        } else {
                                            MtanavStrings.resetCodeSent(formatTzDisplayPhone(phoneDigits), language)
                                        },
                                        color = AuthPrimaryGreen,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }

                                devCodeHint?.takeIf { it.isNotBlank() }?.let { code ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = HighlightGold.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, HighlightGold.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (language == AppLanguage.SW) {
                                                "Msimbo wa majaribio: $code"
                                            } else {
                                                "Test code: $code"
                                            },
                                            color = Color(0xFF78350F),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = MtanavStrings.verificationCode(language),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    )
                                    AuthCompactTextField(
                                        value = resetCode,
                                        onValueChange = { raw ->
                                            resetCode = raw.filter { it.isDigit() }.take(6)
                                            errorMessage = null
                                        },
                                        placeholder = MtanavStrings.otpPlaceholder(language),
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = if (language == AppLanguage.SW) "Nenosiri Jipya (angalau herufi 6)" else "New Password (min 6 chars)",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    )
                                    AuthCompactTextField(
                                        value = newPassword,
                                        onValueChange = {
                                            newPassword = it
                                            errorMessage = null
                                        },
                                        placeholder = MtanavStrings.passwordPlaceholder(language),
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done,
                                        onImeAction = { submitPasswordReset() }
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                AuthPrimaryButton(
                                    text = if (language == AppLanguage.SW) "Weka Upya & Ingia" else "Reset & Sign In",
                                    enabled = !isLoading,
                                    isLoading = isLoading,
                                    onClick = { submitPasswordReset() }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(
                                        onClick = { sendResetOtp(true) },
                                        enabled = !isLoading,
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = MtanavStrings.resendCode(language),
                                            color = TextSecondary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            otpSent = false
                                            otpCode = ""
                                            devCodeHint = null
                                            errorMessage = null
                                            mode = LoginMode.PHONE_OTP
                                        },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = MtanavStrings.signInWithCodeNow(language),
                                            color = AuthPrimaryGreen,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            TextButton(
                                onClick = {
                                    resetSent = false
                                    resetCode = ""
                                    newPassword = ""
                                    devCodeHint = null
                                    errorMessage = null
                                    mode = LoginMode.PASSWORD
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = MtanavStrings.backToPasswordLogin(language),
                                    color = AuthPrimaryGreen,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Border)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = MtanavStrings.dontHaveAccount(language),
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        TextButton(
                            onClick = onRegisterClicked,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = MtanavStrings.createAccountLink(language),
                                color = AuthPrimaryGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGoogleFallbackDialog) {
        GoogleAccountFallbackDialog(
            language = language,
            onDismiss = { showGoogleFallbackDialog = false },
            onConfirm = { email, fullName ->
                showGoogleFallbackDialog = false
                completeGoogleSignIn(GoogleAuthCredential(email = email, fullName = fullName))
            }
        )
    }
}
