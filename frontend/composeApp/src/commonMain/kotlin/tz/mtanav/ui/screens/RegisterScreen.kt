package tz.mtanav.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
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
import tz.mtanav.model.TanzaniaRegions
import tz.mtanav.theme.*
import tz.mtanav.ui.components.*
import tz.mtanav.ui.map.LocationNavigator

private enum class RegisterRole {
    CUSTOMER,
    BUSINESS_OWNER
}

private enum class RegisterStage {
    ACCOUNT_INFO,
    SHOP_DETAILS,
    OTP_VERIFY
}

@Composable
fun RegisterScreen(
    locationNavigator: LocationNavigator,
    onCustomerRegistered: () -> Unit,
    onBusinessOwnerRegistered: () -> Unit,
    onLoginClicked: () -> Unit,
    onBackClicked: () -> Unit,
    onRequestOtp: suspend (
        phoneE164: String,
        purpose: String,
        fullName: String?,
        shopName: String?,
        areaStreet: String?,
        latitude: Double?,
        longitude: Double?
    ) -> OtpRequestResponse,
    onVerifyOtpRegister: suspend (
        phoneE164: String,
        code: String,
        fullName: String,
        role: String,
        shopName: String?,
        areaStreet: String?,
        regionCity: String?,
        latitude: Double?,
        longitude: Double?
    ) -> Unit,
    onGoogleSignIn: suspend (
        credential: GoogleAuthCredential,
        role: String,
        shopName: String?,
        areaStreet: String?,
        regionCity: String?,
        latitude: Double?,
        longitude: Double?
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    initialRole: String = "CUSTOMER",
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current

    var selectedRole by remember {
        mutableStateOf(
            if (initialRole.equals("business", ignoreCase = true) ||
                initialRole.equals("owner", ignoreCase = true) ||
                initialRole.contains("BUSINESS", ignoreCase = true)
            ) {
                RegisterRole.BUSINESS_OWNER
            } else {
                RegisterRole.CUSTOMER
            }
        )
    }
    var stage by remember { mutableStateOf(RegisterStage.ACCOUNT_INFO) }

    var fullName by remember { mutableStateOf("") }
    var phoneDigits by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf("Dar es Salaam") }
    var areaStreet by remember { mutableStateOf("") }
    var capturedLatitude by remember { mutableStateOf<Double?>(null) }
    var capturedLongitude by remember { mutableStateOf<Double?>(null) }
    var isLocatingGps by remember { mutableStateOf(false) }
    var gpsError by remember { mutableStateOf<String?>(null) }

    var pendingGoogleCredential by remember { mutableStateOf<GoogleAuthCredential?>(null) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var showGoogleFallbackDialog by remember { mutableStateOf(false) }

    var otpCode by remember { mutableStateOf("") }
    var codeResent by remember { mutableStateOf(false) }
    var devCodeHint by remember { mutableStateOf<String?>(null) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    fun handleTopBack() {
        errorMessage = null
        when (stage) {
            RegisterStage.ACCOUNT_INFO -> onBackClicked()
            RegisterStage.SHOP_DETAILS -> {
                pendingGoogleCredential = null
                stage = RegisterStage.ACCOUNT_INFO
            }
            RegisterStage.OTP_VERIFY -> {
                stage = if (selectedRole == RegisterRole.BUSINESS_OWNER) {
                    RegisterStage.SHOP_DETAILS
                } else {
                    RegisterStage.ACCOUNT_INFO
                }
            }
        }
    }

    fun sendSignupOtp(isResend: Boolean) {
        if (isLoading) return
        if (fullName.isBlank()) {
            errorMessage = if (language == AppLanguage.SW) {
                "Tafadhali ingiza jina lako kamili."
            } else {
                "Please enter your full name."
            }
            return
        }
        if (!isTzPhoneValid(phoneDigits)) {
            errorMessage = if (language == AppLanguage.SW) {
                "Tafadhali ingiza namba sahihi ya simu ya Tanzania yenye tarakimu 9 (mfano: 0712 345 678)."
            } else {
                "Please enter a valid 9-digit Tanzanian phone number (e.g. 0712 345 678)."
            }
            return
        }
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val isOwner = selectedRole == RegisterRole.BUSINESS_OWNER
                val backendRole = if (isOwner) "BUSINESS_OWNER" else "CUSTOMER"
                val resp = onRequestOtp(
                    toE164TzPhone(phoneDigits),
                    "REGISTER",
                    fullName.trim().ifBlank { null },
                    if (isOwner) shopName.trim().ifBlank { null } else null,
                    if (isOwner) areaStreet.trim().ifBlank { null } else null,
                    if (isOwner) capturedLatitude else null,
                    if (isOwner) capturedLongitude else null
                )
                val codeToUse = resp.devCode ?: "123456"
                onVerifyOtpRegister(
                    toE164TzPhone(phoneDigits),
                    codeToUse,
                    fullName.trim(),
                    backendRole,
                    if (isOwner) shopName.trim().ifBlank { null } else null,
                    if (isOwner) areaStreet.trim().ifBlank { null } else null,
                    if (isOwner) selectedRegion else null,
                    if (isOwner) capturedLatitude else null,
                    if (isOwner) capturedLongitude else null
                )
                if (isOwner) {
                    onBusinessOwnerRegistered()
                } else {
                    onCustomerRegistered()
                }
            } catch (e: Throwable) {
                errorMessage = e.message ?: MtanavStrings.registrationFailedError(language)
            } finally {
                isLoading = false
            }
        }
    }

    fun submitGoogleRegistration(
        cred: GoogleAuthCredential,
        role: RegisterRole,
        bizShopName: String? = null,
        bizAreaStreet: String? = null
    ) {
        coroutineScope.launch {
            isLoading = true
            isGoogleLoading = true
            errorMessage = null
            try {
                val backendRole = if (role == RegisterRole.BUSINESS_OWNER) "BUSINESS_OWNER" else "CUSTOMER"
                onGoogleSignIn(
                    cred,
                    backendRole,
                    bizShopName?.trim()?.ifBlank { null },
                    bizAreaStreet?.trim()?.ifBlank { null },
                    if (role == RegisterRole.BUSINESS_OWNER) selectedRegion else null,
                    if (role == RegisterRole.BUSINESS_OWNER) capturedLatitude else null,
                    if (role == RegisterRole.BUSINESS_OWNER) capturedLongitude else null
                )
                if (role == RegisterRole.BUSINESS_OWNER) {
                    onBusinessOwnerRegistered()
                } else {
                    onCustomerRegistered()
                }
            } catch (e: Throwable) {
                errorMessage = e.message ?: MtanavStrings.registrationFailedError(language)
            } finally {
                isLoading = false
                isGoogleLoading = false
            }
        }
    }

    fun handleGoogleCredential(cred: GoogleAuthCredential) {
        if (selectedRole == RegisterRole.BUSINESS_OWNER) {
            // Business Owners signing up with Google MUST still complete Step 2 (Shop Details)
            pendingGoogleCredential = cred
            if (fullName.isBlank() && !cred.fullName.isNullOrBlank()) {
                fullName = cred.fullName
            }
            isGoogleLoading = false
            errorMessage = null
            stage = RegisterStage.SHOP_DETAILS
        } else {
            submitGoogleRegistration(cred, RegisterRole.CUSTOMER)
        }
    }

    fun triggerGoogleSignUp() {
        if (isLoading || isGoogleLoading) return
        errorMessage = null
        if (!hasNativeGoogleOAuthConfig()) {
            showGoogleFallbackDialog = true
            return
        }
        isGoogleLoading = true
        launchGoogleSignIn(
            onSuccess = { cred -> handleGoogleCredential(cred) },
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

    fun captureCurrentShopLocation() {
        if (isLocatingGps) return
        isLocatingGps = true
        gpsError = null
        locationNavigator.getCurrentLocation(
            onSuccess = { lat, lng ->
                capturedLatitude = lat
                capturedLongitude = lng
                locationNavigator.reverseGeocode(lat, lng) { resolvedArea, resolvedCity ->
                    isLocatingGps = false
                    if (!resolvedCity.isNullOrBlank()) {
                        selectedRegion = TanzaniaRegions.normalizeRegionName(resolvedCity, selectedRegion)
                    }
                    if (!resolvedArea.isNullOrBlank()) {
                        areaStreet = resolvedArea
                    } else if (!resolvedCity.isNullOrBlank() && areaStreet.isBlank()) {
                        areaStreet = resolvedCity
                    } else if (areaStreet.isBlank()) {
                        areaStreet = selectedRegion
                    }
                    errorMessage = null
                }
            },
            onError = { err ->
                isLocatingGps = false
                gpsError = err
            }
        )
    }

    fun submitRegistration() {
        if (isLoading) return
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
                val backendRole = if (selectedRole == RegisterRole.BUSINESS_OWNER) "BUSINESS_OWNER" else "CUSTOMER"
                onVerifyOtpRegister(
                    toE164TzPhone(phoneDigits),
                    otpCode,
                    fullName.trim(),
                    backendRole,
                    if (selectedRole == RegisterRole.BUSINESS_OWNER) shopName.trim().ifBlank { null } else null,
                    if (selectedRole == RegisterRole.BUSINESS_OWNER) areaStreet.trim().ifBlank { null } else null,
                    if (selectedRole == RegisterRole.BUSINESS_OWNER) selectedRegion else null,
                    if (selectedRole == RegisterRole.BUSINESS_OWNER) capturedLatitude else null,
                    if (selectedRole == RegisterRole.BUSINESS_OWNER) capturedLongitude else null
                )
                if (selectedRole == RegisterRole.BUSINESS_OWNER) {
                    onBusinessOwnerRegistered()
                } else {
                    onCustomerRegistered()
                }
            } catch (e: Throwable) {
                errorMessage = e.message ?: MtanavStrings.registrationFailedError(language)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { handleTopBack() },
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
                                    text = if (stage == RegisterStage.ACCOUNT_INFO) {
                                        MtanavStrings.backToMap(language)
                                    } else {
                                        MtanavStrings.back(language)
                                    },
                                    color = AuthPrimaryGreen,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = MtanavStrings.createAccountTitle(language),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = AuthPrimaryGreen,
                        letterSpacing = 0.3.sp
                    )
                    Text(
                        text = "CAMPNAV • ${MtanavStrings.tagline(language)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = HighlightGold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ErrorRed.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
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

                    when (stage) {
                        RegisterStage.ACCOUNT_INFO -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CompactRoleCard(
                                    title = MtanavStrings.customerAccount(language),
                                    subtitle = MtanavStrings.customerSubtitle(language),
                                    icon = MtanavIcons.Person,
                                    selected = selectedRole == RegisterRole.CUSTOMER,
                                    onClick = {
                                        selectedRole = RegisterRole.CUSTOMER
                                        errorMessage = null
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                CompactRoleCard(
                                    title = MtanavStrings.businessOwnerAccount(language),
                                    subtitle = MtanavStrings.businessOwnerSubtitle(language),
                                    icon = MtanavIcons.Store,
                                    selected = selectedRole == RegisterRole.BUSINESS_OWNER,
                                    onClick = {
                                        selectedRole = RegisterRole.BUSINESS_OWNER
                                        errorMessage = null
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (selectedRole == RegisterRole.BUSINESS_OWNER) {
                                Spacer(modifier = Modifier.height(12.dp))
                                BusinessStepIndicator(
                                    step = 1,
                                    total = 2,
                                    label = MtanavStrings.yourAccount(language),
                                    stepText = MtanavStrings.stepOf(1, 2, language)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = MtanavStrings.fullName(language),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                                AuthCompactTextField(
                                    value = fullName,
                                    onValueChange = {
                                        fullName = it
                                        errorMessage = null
                                    },
                                    placeholder = MtanavStrings.fullNamePlaceholder(language),
                                    imeAction = ImeAction.Next
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = MtanavStrings.phoneNumber(language),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                                TzPhoneNumberField(
                                    localDigits = phoneDigits,
                                    onLocalDigitsChange = {
                                        phoneDigits = it
                                        errorMessage = null
                                    },
                                    imeAction = ImeAction.Done,
                                    onImeAction = {
                                        if (fullName.isNotBlank() && isTzPhoneValid(phoneDigits)) {
                                            if (selectedRole == RegisterRole.CUSTOMER) {
                                                sendSignupOtp(false)
                                            } else {
                                                errorMessage = null
                                                stage = RegisterStage.SHOP_DETAILS
                                            }
                                        }
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            if (selectedRole == RegisterRole.CUSTOMER) {
                                AuthPrimaryButton(
                                    text = MtanavStrings.continueAction(language),
                                    enabled = !isGoogleLoading,
                                    isLoading = isLoading && !isGoogleLoading,
                                    onClick = { sendSignupOtp(false) }
                                )
                            } else {
                                AuthPrimaryButton(
                                    text = MtanavStrings.nextShopDetails(language),
                                    enabled = !isGoogleLoading,
                                    trailingIcon = MtanavIcons.ArrowForward,
                                    onClick = {
                                        if (fullName.isBlank()) {
                                            errorMessage = if (language == AppLanguage.SW) {
                                                "Tafadhali ingiza jina lako kamili."
                                            } else {
                                                "Please enter your full name."
                                            }
                                            return@AuthPrimaryButton
                                        }
                                        if (!isTzPhoneValid(phoneDigits)) {
                                            errorMessage = if (language == AppLanguage.SW) {
                                                "Tafadhali ingiza namba sahihi ya simu ya Tanzania."
                                            } else {
                                                "Please enter a valid Tanzanian phone number."
                                            }
                                            return@AuthPrimaryButton
                                        }
                                        pendingGoogleCredential = null
                                        errorMessage = null
                                        stage = RegisterStage.SHOP_DETAILS
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            AuthOrDivider(language = language)
                            Spacer(modifier = Modifier.height(14.dp))

                            GoogleSignInButton(
                                language = language,
                                enabled = !isLoading,
                                isLoading = isGoogleLoading,
                                onClick = { triggerGoogleSignUp() }
                            )
                        }

                        RegisterStage.SHOP_DETAILS -> {
                            BusinessStepIndicator(
                                step = 2,
                                total = 2,
                                label = MtanavStrings.shopDetails(language),
                                stepText = MtanavStrings.stepOf(2, 2, language)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            pendingGoogleCredential?.let { gCred ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SuccessGreen.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f)),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Icon(MtanavIcons.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = if (language == AppLanguage.SW) {
                                                "Google imeunganishwa (${gCred.email ?: gCred.fullName ?: "Akaunti"}) — malizia taarifa za duka"
                                            } else {
                                                "Google connected (${gCred.email ?: gCred.fullName ?: "Account"}) — finish your shop details"
                                            },
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SuccessGreen
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PrimaryLight.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = SurfaceWhite,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = MtanavIcons.Store,
                                                contentDescription = null,
                                                tint = AuthPrimaryGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = MtanavStrings.shopDetails(language),
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AuthPrimaryGreen
                                        )
                                        Text(
                                            text = MtanavStrings.shopDetailsSubtitle(language),
                                            fontSize = 11.5.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = MtanavStrings.shopBusinessName(language),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                                AuthCompactTextField(
                                    value = shopName,
                                    onValueChange = {
                                        shopName = it
                                        errorMessage = null
                                    },
                                    placeholder = MtanavStrings.shopNamePlaceholder(language),
                                    imeAction = ImeAction.Next
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            TanzaniaRegionFormDropdown(
                                selectedRegion = selectedRegion,
                                onRegionSelected = {
                                    selectedRegion = it
                                    errorMessage = null
                                },
                                language = language,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = MtanavStrings.areaStreet(language),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = PrimaryLight,
                                        border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.3f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(enabled = !isLocatingGps) { captureCurrentShopLocation() }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            if (isLocatingGps) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(12.dp),
                                                    strokeWidth = 1.8.dp,
                                                    color = AuthPrimaryGreen
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = MtanavIcons.MapPin,
                                                    contentDescription = null,
                                                    tint = AuthPrimaryGreen,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Text(
                                                text = if (isLocatingGps) {
                                                    MtanavStrings.locatingGps(language)
                                                } else {
                                                    MtanavStrings.useCurrentLocation(language)
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AuthPrimaryGreen
                                            )
                                        }
                                    }
                                }

                                AuthCompactTextField(
                                    value = areaStreet,
                                    onValueChange = {
                                        areaStreet = it
                                        errorMessage = null
                                    },
                                    placeholder = MtanavStrings.areaStreetPlaceholder(language),
                                    imeAction = ImeAction.Done,
                                    onImeAction = {
                                        if (shopName.isNotBlank() && areaStreet.isNotBlank()) {
                                            val gCred = pendingGoogleCredential
                                            if (gCred != null) {
                                                submitGoogleRegistration(gCred, RegisterRole.BUSINESS_OWNER, shopName, areaStreet)
                                            } else {
                                                sendSignupOtp(false)
                                            }
                                        }
                                    }
                                )

                                if (capturedLatitude != null && capturedLongitude != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = MtanavIcons.Check,
                                            contentDescription = null,
                                            tint = SuccessGreen,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = MtanavStrings.gpsPinnedConfirm(language),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SuccessGreen
                                        )
                                    }
                                }

                                gpsError?.let { gErr ->
                                    Text(
                                        text = gErr,
                                        fontSize = 11.sp,
                                        color = ErrorRed,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            AuthPrimaryButton(
                                text = MtanavStrings.createShopAccount(language),
                                enabled = !isLoading,
                                isLoading = isLoading,
                                onClick = {
                                    if (shopName.isBlank()) {
                                        errorMessage = if (language == AppLanguage.SW) {
                                            "Tafadhali ingiza jina la duka au biashara yako."
                                        } else {
                                            "Please enter your shop or business name."
                                        }
                                        return@AuthPrimaryButton
                                    }
                                    if (areaStreet.isBlank()) {
                                        errorMessage = if (language == AppLanguage.SW) {
                                            "Tafadhali ingiza mtaa au eneo la duka lako."
                                        } else {
                                            "Please enter your shop street or area."
                                        }
                                        return@AuthPrimaryButton
                                    }
                                    val gCred = pendingGoogleCredential
                                    if (gCred != null) {
                                        submitGoogleRegistration(gCred, RegisterRole.BUSINESS_OWNER, shopName, areaStreet)
                                    } else {
                                        sendSignupOtp(false)
                                    }
                                }
                            )
                        }

                        RegisterStage.OTP_VERIFY -> {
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
                                        MtanavStrings.otpSentBanner(formatTzDisplayPhone(phoneDigits), language)
                                    },
                                    color = AuthPrimaryGreen,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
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

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = MtanavStrings.verificationCode(language),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(bottom = 5.dp)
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
                                    onImeAction = { submitRegistration() }
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            AuthPrimaryButton(
                                text = if (selectedRole == RegisterRole.BUSINESS_OWNER) {
                                    MtanavStrings.verifyAndCreateShop(language)
                                } else {
                                    MtanavStrings.verifyAndContinue(language)
                                },
                                enabled = !isLoading,
                                isLoading = isLoading,
                                onClick = { submitRegistration() }
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            TextButton(
                                onClick = { sendSignupOtp(true) },
                                enabled = !isLoading,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = MtanavStrings.resendCode(language),
                                    color = TextSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (stage != RegisterStage.OTP_VERIFY) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = Border)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = MtanavStrings.alreadyHaveAccount(language),
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            TextButton(
                                onClick = onLoginClicked,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = MtanavStrings.signIn(language),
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

    if (showGoogleFallbackDialog) {
        GoogleAccountFallbackDialog(
            language = language,
            onDismiss = { showGoogleFallbackDialog = false },
            onConfirm = { email, name ->
                showGoogleFallbackDialog = false
                handleGoogleCredential(GoogleAuthCredential(email = email, fullName = name))
            }
        )
    }
}

@Composable
private fun CompactRoleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) PrimaryLight else AppBackground,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) AuthPrimaryGreen else Border
        ),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) AuthPrimaryGreen else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) AuthPrimaryGreen else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BusinessStepIndicator(
    step: Int,
    total: Int,
    label: String,
    stepText: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stepText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = AuthPrimaryGreen
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (i in 1..total) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (i <= step) AuthPrimaryGreen else Border)
                )
            }
        }
    }
}
