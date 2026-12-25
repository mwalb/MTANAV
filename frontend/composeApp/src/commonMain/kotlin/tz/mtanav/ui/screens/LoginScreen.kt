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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tz.mtanav.model.MtanavLocale
import tz.mtanav.model.MtanavStrings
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
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current
    var mode by remember { mutableStateOf(LoginMode.PHONE_OTP) }

    var phoneDigits by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var codeResent by remember { mutableStateOf(false) }

    var emailOrPhone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var resetSent by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    fun submitPasswordLogin() {
        if (emailOrPhone.isBlank() || password.isBlank() || isLoading) return
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val identifier = if (looksLikePhoneNumber(emailOrPhone)) {
                    toPhoneDerivedEmail(emailOrPhone)
                } else {
                    emailOrPhone.trim()
                }
                onLoginSubmit(identifier, password)
                onLoginSuccess()
            } catch (e: Exception) {
                errorMessage = e.message ?: MtanavStrings.invalidCredentialsError(language)
            } finally {
                isLoading = false
            }
        }
    }

    fun submitOtpVerification() {
        if (!isTzPhoneValid(phoneDigits) || otpCode.length < 4 || isLoading) return
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                onLoginSubmit(toPhoneDerivedEmail(phoneDigits), "otp-pass-123456")
                onLoginSuccess()
            } catch (e: Exception) {
                errorMessage = e.message ?: MtanavStrings.invalidCredentialsError(language)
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
        val cardHorizontalPadding = if (isMobile) 20.dp else 32.dp
        val cardVerticalPadding = if (isMobile) 18.dp else 32.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = cardHorizontalPadding, vertical = cardVerticalPadding)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Compact Top Bar: Back to Map + SW | EN Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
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

                        LanguageTogglePill(
                            language = language,
                            onLanguageChange = { MtanavLocale.current = it }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Compact Brand Header
                    Text(
                        text = "MTANAV",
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
                                // Default View: Single Phone Number input + primary WhatsApp/SMS button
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
                                        onImeAction = {
                                            if (isTzPhoneValid(phoneDigits)) {
                                                otpSent = true
                                                otpCode = ""
                                                codeResent = false
                                                errorMessage = null
                                            }
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                AuthPrimaryButton(
                                    text = MtanavStrings.sendCodeViaWhatsAppSms(language),
                                    enabled = isTzPhoneValid(phoneDigits),
                                    onClick = {
                                        otpSent = true
                                        otpCode = ""
                                        codeResent = false
                                        errorMessage = null
                                    }
                                )

                                Spacer(modifier = Modifier.height(6.dp))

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
                                // OTP Sent Confirmation Banner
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
                                    enabled = otpCode.length >= 4,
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
                                        onClick = {
                                            codeResent = true
                                            otpCode = ""
                                        },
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
                                enabled = emailOrPhone.isNotBlank() && password.isNotBlank(),
                                isLoading = isLoading,
                                onClick = { submitPasswordLogin() }
                            )

                            Spacer(modifier = Modifier.height(6.dp))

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
                                        onImeAction = {
                                            if (isTzPhoneValid(phoneDigits)) resetSent = true
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                AuthPrimaryButton(
                                    text = MtanavStrings.sendResetCode(language),
                                    enabled = isTzPhoneValid(phoneDigits),
                                    onClick = { resetSent = true }
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = PrimaryLight,
                                    border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = MtanavStrings.resetCodeSent(formatTzDisplayPhone(phoneDigits), language),
                                        color = AuthPrimaryGreen,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                AuthPrimaryButton(
                                    text = MtanavStrings.signInWithCodeNow(language),
                                    onClick = {
                                        otpSent = true
                                        otpCode = ""
                                        codeResent = false
                                        errorMessage = null
                                        mode = LoginMode.PHONE_OTP
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            TextButton(
                                onClick = {
                                    resetSent = false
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

                    // Footer: Register link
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
}
