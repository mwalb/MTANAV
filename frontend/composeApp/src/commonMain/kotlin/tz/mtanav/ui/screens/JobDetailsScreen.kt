package tz.mtanav.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.JobDto
import tz.mtanav.model.MtanavLocale
import tz.mtanav.model.MtanavStrings
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
import tz.mtanav.ui.components.*
import tz.mtanav.ui.map.LocationNavigator
import tz.mtanav.util.FormattingUtils
import tz.mtanav.util.UrgencyLevel

@Composable
fun JobDetailsScreen(
    jobId: Long,
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onBackClicked: () -> Unit,
    onAuthRequested: () -> Unit,
    onApplicationSubmitted: () -> Unit,
    initialJob: JobDto? = null,
    onViewShopClicked: ((Long) -> Unit)? = null,
    onViewShopOnMap: ((businessId: Long, lat: Double?, lng: Double?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current

    var job by remember(jobId) { mutableStateOf(initialJob) }
    var isLoading by remember { mutableStateOf(initialJob == null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var userLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    // 1-Tap Quick Apply Modal state
    var showApplyDialog by remember { mutableStateOf(false) }
    var applicantName by remember { mutableStateOf(repository.currentUser?.fullName ?: "") }
    var applicantPhoneDigits by remember { mutableStateOf(sanitizeTzLocalDigits(repository.currentUser?.phoneNumber ?: "")) }
    var applicantArea by remember { mutableStateOf("") }
    var oneLineNote by remember { mutableStateOf("") }
    var optionalCvLink by remember { mutableStateOf("") }
    var showOptionalCvField by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }
    var submitSuccessMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()

    fun openQuickApply() {
        val user = repository.currentUser
        if (user == null) {
            onAuthRequested()
            return
        }
        if (applicantName.isBlank()) applicantName = user.fullName
        if (applicantPhoneDigits.isBlank()) applicantPhoneDigits = sanitizeTzLocalDigits(user.phoneNumber ?: "")
        submitError = null
        showApplyDialog = true
    }

    fun loadJob() {
        coroutineScope.launch {
            if (job == null) isLoading = true
            errorMessage = null
            try {
                job = repository.getJobDetails(jobId)
            } catch (_: Throwable) {
                if (job == null) {
                    errorMessage = if (language == AppLanguage.SW) {
                        "Imeshindwa kupakia maelezo ya kazi."
                    } else {
                        "Failed to load job details."
                    }
                }
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(jobId) {
        locationNavigator.getCurrentLocation(
            onSuccess = { lat, lng -> userLocation = lat to lng },
            onError = { userLocation = null }
        )
        loadJob()
    }

    fun submitQuickApplication() {
        val trimmedName = applicantName.trim()
        val trimmedArea = applicantArea.trim()
        if (trimmedName.isBlank()) {
            submitError = if (language == AppLanguage.SW) "Tafadhali weka jina lako kamili." else "Please enter your full name."
            return
        }
        if (!isTzPhoneValid(applicantPhoneDigits)) {
            submitError = if (language == AppLanguage.SW) "Weka namba sahihi ya simu ya Tanzania (+255)." else "Enter a valid Tanzanian phone number."
            return
        }
        if (trimmedArea.isBlank()) {
            submitError = if (language == AppLanguage.SW) "Weka mtaa au eneo unaloishi (mf. Sinza)." else "Please enter your area / neighbourhood (e.g., Sinza)."
            return
        }

        coroutineScope.launch {
            isSubmitting = true
            submitError = null
            try {
                repository.applyForJob(
                    jobId = jobId,
                    proposedRate = job?.budgetAmount,
                    coverNote = oneLineNote.trim(),
                    applicantName = trimmedName,
                    applicantPhone = toE164TzPhone(applicantPhoneDigits),
                    applicantArea = trimmedArea,
                    cvUrl = optionalCvLink.trim().ifBlank { null }
                )
                submitSuccessMessage = if (language == AppLanguage.SW) {
                    "Maombi yako yametumwa! Fuatilia hali kwenye Akaunti Yangu."
                } else {
                    "Application submitted successfully! Track status in My Account."
                }
                showApplyDialog = false
                onApplicationSubmitted()
            } catch (e: Throwable) {
                submitError = e.message ?: if (language == AppLanguage.SW) {
                    "Imeshindwa kutuma maombi."
                } else {
                    "Failed to submit application."
                }
            } finally {
                isSubmitting = false
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        val isDesktop = maxWidth >= 1024.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // HEADER (Dark Green #0F4C3A + Gold #D4AF37, no SW | EN toggle on inner sub-screen)
            Surface(color = Primary, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    TextButton(
                        onClick = onBackClicked,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(MtanavIcons.ArrowBack, contentDescription = "Back", tint = Accent, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (language == AppLanguage.SW) "Rudi Kwenye Kazi" else "Back to Jobs",
                                color = Accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (language == AppLanguage.SW) "MAELEZO YA KAZI" else "JOB DETAILS",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        color = Surface,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Primary)
                }
            } else if (errorMessage != null) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(errorMessage ?: "", color = ErrorRed, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { loadJob() }, colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
                            Text(MtanavStrings.retry(language))
                        }
                    }
                }
            } else job?.let { j ->
                val statusInfo = FormattingUtils.getJobStatusInfo(j)
                val isExpired = statusInfo.isExpired
                val compensationStr = FormattingUtils.formatJobCompensation(j)
                val deadlineDateStr = FormattingUtils.formatDateReadable(j.applicationDeadline, fallback = "Open until filled")
                val postedDateStr = FormattingUtils.formatDateReadable(j.createdAt, fallback = "Recently")
                val directPhone = j.businessPhone?.trim()?.takeIf { it.isNotBlank() }
                val canDirectContact = !isExpired && j.allowDirectContact && directPhone != null
                val distanceKm = remember(userLocation, j.businessLatitude, j.businessLongitude) {
                    val loc = userLocation
                    val jLat = j.businessLatitude
                    val jLng = j.businessLongitude
                    if (loc != null && jLat != null && jLng != null && (jLat != 0.0 || jLng != 0.0)) {
                        FormattingUtils.calculateDistanceKm(loc.first, loc.second, jLat, jLng)
                    } else null
                }

                Column(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(if (isDesktop) 24.dp else 16.dp)
                    ) {
                        submitSuccessMessage?.let { msg ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.14f)),
                                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(MtanavIcons.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(msg, color = SuccessGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (isExpired) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ErrorRed.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                            ) {
                                Text(
                                    text = if (language == AppLanguage.SW) {
                                        "Tangazo hili la kazi limefungwa au muda wake umepita."
                                    } else {
                                        "This job opening has closed and is no longer accepting applications."
                                    },
                                    color = ErrorRed,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (isDesktop) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                // LEFT COLUMN (65%)
                                Column(
                                    modifier = Modifier.weight(0.65f),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    JobHeaderCard(
                                        job = j,
                                        language = language,
                                        statusInfo = statusInfo,
                                        postedDateStr = postedDateStr,
                                        distanceKm = distanceKm
                                    )
                                    JobBodyDetailsCard(job = j, language = language)
                                }

                                // RIGHT COLUMN (35%): Summary + Map + Direct Contact + Apply
                                Column(
                                    modifier = Modifier.weight(0.35f),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    JobSummaryActionCard(
                                        job = j,
                                        language = language,
                                        statusInfo = statusInfo,
                                        compensationStr = compensationStr,
                                        deadlineDateStr = deadlineDateStr,
                                        distanceKm = distanceKm,
                                        isLoggedIn = repository.currentUser != null,
                                        canDirectContact = canDirectContact,
                                        directPhone = directPhone,
                                        onApplyClicked = { openQuickApply() },
                                        onAuthRequested = onAuthRequested,
                                        onWhatsAppClicked = { phone ->
                                            locationNavigator.openWhatsApp(
                                                MtanavStrings.normalizeTzPhone(phone),
                                                MtanavStrings.jobWhatsAppMessage(j.title)
                                            )
                                        },
                                        onCallClicked = { phone ->
                                            locationNavigator.openPhoneCall(MtanavStrings.normalizeTzPhone(phone))
                                        },
                                        onViewShopOnMap = onViewShopOnMap,
                                        onViewShopClicked = onViewShopClicked
                                    )
                                }
                            }
                        } else {
                            // MOBILE SINGLE COLUMN
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                JobHeaderCard(
                                    job = j,
                                    language = language,
                                    statusInfo = statusInfo,
                                    postedDateStr = postedDateStr,
                                    distanceKm = distanceKm
                                )
                                JobSummaryActionCard(
                                    job = j,
                                    language = language,
                                    statusInfo = statusInfo,
                                    compensationStr = compensationStr,
                                    deadlineDateStr = deadlineDateStr,
                                    distanceKm = distanceKm,
                                    isLoggedIn = repository.currentUser != null,
                                    canDirectContact = false, // Shown in sticky bottom bar on mobile
                                    directPhone = directPhone,
                                    showPrimaryApplyButton = false, // Shown in sticky bottom bar on mobile
                                    onApplyClicked = { openQuickApply() },
                                    onAuthRequested = onAuthRequested,
                                    onWhatsAppClicked = {},
                                    onCallClicked = {},
                                    onViewShopOnMap = onViewShopOnMap,
                                    onViewShopClicked = onViewShopClicked
                                )
                                JobBodyDetailsCard(job = j, language = language)
                            }
                        }
                    }

                    // STICKY MOBILE ACTION BAR (<1024px)
                    if (!isDesktop) {
                        Surface(
                            shadowElevation = 10.dp,
                            color = Surface,
                            border = BorderStroke(1.dp, Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isExpired) {
                                    Button(
                                        onClick = {},
                                        enabled = false,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            disabledContainerColor = Border,
                                            disabledContentColor = TextSecondary
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(46.dp)
                                    ) {
                                        Text(
                                            text = if (language == AppLanguage.SW) "Nafasi Imefungwa" else "Position Closed",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                } else {
                                    if (canDirectContact && directPhone != null) {
                                        Button(
                                            onClick = {
                                                locationNavigator.openWhatsApp(
                                                    MtanavStrings.normalizeTzPhone(directPhone),
                                                    MtanavStrings.jobWhatsAppMessage(j.title)
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = WhatsAppActionGreen,
                                                contentColor = SurfaceWhite
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier.weight(1f).height(46.dp)
                                        ) {
                                            Icon(MtanavIcons.WhatsAppOutline, contentDescription = "WhatsApp", tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("WhatsApp", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                locationNavigator.openPhoneCall(MtanavStrings.normalizeTzPhone(directPhone))
                                            },
                                            border = BorderStroke(1.2.dp, Primary),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = SurfaceWhite,
                                                contentColor = Primary
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier.height(46.dp)
                                        ) {
                                            Icon(MtanavIcons.PhoneOutline, contentDescription = MtanavStrings.call(language), tint = Primary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(MtanavStrings.call(language), fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                                        }
                                    }

                                    Button(
                                        onClick = { openQuickApply() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Text(
                                            text = if (repository.currentUser == null) {
                                                if (language == AppLanguage.SW) "Ingia & Omba" else "Sign In to Apply"
                                            } else {
                                                if (language == AppLanguage.SW) "Omba Sasa" else "Apply"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1-TAP QUICK APPLY MODAL (No mandatory CV for casual/trade roles)
        if (showApplyDialog) {
            AlertDialog(
                onDismissRequest = { if (!isSubmitting) showApplyDialog = false },
                containerColor = SurfaceWhite,
                title = {
                    Column {
                        Text(
                            text = MtanavStrings.quickApplyTitle(language),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            color = Primary
                        )
                        job?.title?.let { t ->
                            Text(
                                text = t,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        submitError?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ErrorRed.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(err, color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(10.dp))
                            }
                        }

                        // 1. Full Name
                        Column {
                            Text(
                                text = if (language == AppLanguage.SW) "Jina Kamili *" else "Full Name *",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            AuthCompactTextField(
                                value = applicantName,
                                onValueChange = { applicantName = it; submitError = null },
                                placeholder = if (language == AppLanguage.SW) "Mf. Juma Hamisi" else "e.g., Juma Hamisi",
                                imeAction = ImeAction.Next
                            )
                        }

                        // 2. Phone Number (pre-filled from account)
                        Column {
                            Text(
                                text = if (language == AppLanguage.SW) "Namba ya Simu *" else "Phone Number *",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            TzPhoneNumberField(
                                localDigits = applicantPhoneDigits,
                                onLocalDigitsChange = { applicantPhoneDigits = it; submitError = null },
                                imeAction = ImeAction.Next
                            )
                        }

                        // 3. Area / Neighbourhood
                        Column {
                            Text(
                                text = "${MtanavStrings.areaNeighbourhoodLabel(language)} *",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            AuthCompactTextField(
                                value = applicantArea,
                                onValueChange = { applicantArea = it; submitError = null },
                                placeholder = if (language == AppLanguage.SW) "Mf. Sinza, Kariakoo, Kinondoni" else "e.g., Sinza, Kariakoo, Kinondoni",
                                imeAction = ImeAction.Next
                            )
                        }

                        // 4. Optional 1-line note
                        Column {
                            Text(
                                text = MtanavStrings.optionalNoteLabel(language),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            AuthCompactTextField(
                                value = oneLineNote,
                                onValueChange = { oneLineNote = it },
                                placeholder = "Nina leseni ya pikipiki na uzoefu miaka 2",
                                imeAction = ImeAction.Done
                            )
                        }

                        // 5. Strictly Optional CV link (collapsed by default so casual/trade roles stay 1-tap!)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showOptionalCvField = !showOptionalCvField }
                                .padding(vertical = 4.dp)
                        ) {
                            Icon(MtanavIcons.PaperclipOutline, contentDescription = null, tint = Primary, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (showOptionalCvField) {
                                    if (language == AppLanguage.SW) "Ficha sehemu ya CV (Si lazima)" else "Hide CV field (Optional)"
                                } else {
                                    if (language == AppLanguage.SW) "+ Ongeza CV (Si lazima kwa vibarua/ufundi)" else "+ Add CV link (Strictly optional)"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Primary
                            )
                        }

                        if (showOptionalCvField) {
                            AuthCompactTextField(
                                value = optionalCvLink,
                                onValueChange = { optionalCvLink = it },
                                placeholder = "https://... (Optional)",
                                imeAction = ImeAction.Done
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { submitQuickApplication() },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(color = Surface, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = if (language == AppLanguage.SW) "TUMA MAOMBI" else "SUBMIT APPLICATION",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showApplyDialog = false },
                        enabled = !isSubmitting
                    ) {
                        Text(MtanavStrings.cancelAction(language), color = TextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun JobHeaderCard(
    job: JobDto,
    language: AppLanguage,
    statusInfo: tz.mtanav.util.JobStatusInfo,
    postedDateStr: String,
    distanceKm: Double?
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, Border),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Badges row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                if (!statusInfo.isExpired && (statusInfo.startsToday || statusInfo.isUrgent)) {
                    Surface(shape = RoundedCornerShape(6.dp), color = Accent) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(MtanavIcons.ZapOutline, contentDescription = null, tint = PrimaryDark, modifier = Modifier.size(12.dp))
                            Text(
                                text = if (statusInfo.startsToday) {
                                    MtanavStrings.startsTodayLabel(language).uppercase()
                                } else {
                                    MtanavStrings.urgentLabel(language).uppercase()
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = PrimaryDark
                            )
                        }
                    }
                }

                Surface(shape = RoundedCornerShape(6.dp), color = PrimaryLight) {
                    Text(
                        text = job.employmentType.replace("_", " "),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDark,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                statusInfo.urgencyTag?.let { tag ->
                    val (bg, fg) = when (tag.level) {
                        UrgencyLevel.EXPIRED -> Pair(ErrorRed.copy(alpha = 0.14f), ErrorRed)
                        UrgencyLevel.URGENT -> Pair(Accent.copy(alpha = 0.22f), Warning)
                        UrgencyLevel.NORMAL -> Pair(PrimaryLight, PrimaryDark)
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
                        Text(
                            text = tag.label,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(job.title, fontSize = 21.sp, fontWeight = FontWeight.Black, color = TextPrimary)

            // Employer name + Verified badge (single source of truth)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 5.dp)
            ) {
                Text(
                    text = job.businessName ?: "Employer #${job.posterId}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
                if (job.businessVerified) {
                    Icon(
                        imageVector = MtanavIcons.CheckCircle,
                        contentDescription = "Verified Employer",
                        tint = SuccessGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("VERIFIED", fontSize = 10.sp, fontWeight = FontWeight.Black, color = SuccessGreen)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Clean Outline MapPin SVG icon next to Location + Distance away
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = MtanavIcons.MapPin,
                    contentDescription = "Location",
                    tint = Primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (language == AppLanguage.SW) "Eneo: ${job.location}" else "Location: ${job.location}",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
                if (distanceKm != null) {
                    Surface(shape = RoundedCornerShape(999.dp), color = PrimaryLight) {
                        Text(
                            text = FormattingUtils.formatDistanceAway(distanceKm, language == AppLanguage.SW),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Clean Outline Calendar SVG icon next to Posted
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = MtanavIcons.Calendar,
                    contentDescription = "Posted",
                    tint = TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (language == AppLanguage.SW) "Imechapishwa: $postedDateStr" else "Posted: $postedDateStr",
                    fontSize = 12.5.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun JobSummaryActionCard(
    job: JobDto,
    language: AppLanguage,
    statusInfo: tz.mtanav.util.JobStatusInfo,
    compensationStr: String,
    deadlineDateStr: String,
    distanceKm: Double?,
    isLoggedIn: Boolean,
    canDirectContact: Boolean,
    directPhone: String?,
    showPrimaryApplyButton: Boolean = true,
    onApplyClicked: () -> Unit,
    onAuthRequested: () -> Unit,
    onWhatsAppClicked: (String) -> Unit,
    onCallClicked: (String) -> Unit,
    onViewShopOnMap: ((businessId: Long, lat: Double?, lng: Double?) -> Unit)?,
    onViewShopClicked: ((Long) -> Unit)?
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, Border),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = if (language == AppLanguage.SW) "Malipo & Muhtasari" else "Pay & Job Summary",
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = TextPrimary
            )

            // Prominent TSh Compensation Box
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PrimaryLight,
                border = BorderStroke(1.dp, Primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = if (language == AppLanguage.SW) "MALIPO" else "COMPENSATION",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = compensationStr,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        color = PrimaryDark
                    )
                }
            }

            // Application Deadline (consistent with statusInfo)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (language == AppLanguage.SW) "MWISHO WA MAOMBI" else "APPLICATION DEADLINE",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    Text(deadlineDateStr, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
                statusInfo.urgencyTag?.let { tag ->
                    val (bg, fg) = when (tag.level) {
                        UrgencyLevel.EXPIRED -> Pair(ErrorRed.copy(alpha = 0.14f), ErrorRed)
                        UrgencyLevel.URGENT -> Pair(Accent.copy(alpha = 0.22f), Warning)
                        UrgencyLevel.NORMAL -> Pair(PrimaryLight, PrimaryDark)
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
                        Text(
                            text = tag.label,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // View Shop on Map button
            job.businessId?.let { busId ->
                if (onViewShopOnMap != null) {
                    OutlinedButton(
                        onClick = { onViewShopOnMap(busId, job.businessLatitude, job.businessLongitude) },
                        border = BorderStroke(1.2.dp, Primary),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = SurfaceWhite,
                            contentColor = Primary
                        ),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Icon(MtanavIcons.MapOutline, contentDescription = null, tint = Primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = MtanavStrings.viewShopOnMap(language),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                    }
                }
                if (onViewShopClicked != null) {
                    TextButton(
                        onClick = { onViewShopClicked(busId) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (language == AppLanguage.SW) "Angalia Duka la Mwajiri" else "View Employer Shop",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Action
                        )
                    }
                }
            }

            if (canDirectContact && directPhone != null) {
                HorizontalDivider(color = Border)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { onWhatsAppClicked(directPhone) },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppActionGreen, contentColor = SurfaceWhite),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(MtanavIcons.WhatsAppOutline, contentDescription = "WhatsApp", tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WhatsApp", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onCallClicked(directPhone) },
                        border = BorderStroke(1.2.dp, Primary),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = Primary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(0.8f).height(44.dp)
                    ) {
                        Icon(MtanavIcons.PhoneOutline, contentDescription = MtanavStrings.call(language), tint = Primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(MtanavStrings.call(language), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (showPrimaryApplyButton) {
                if (statusInfo.isExpired) {
                    Button(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = Border,
                            disabledContentColor = TextSecondary
                        ),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(
                            text = if (language == AppLanguage.SW) "Nafasi Imefungwa" else "Position Closed",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }
                } else if (!isLoggedIn) {
                    Button(
                        onClick = onAuthRequested,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(
                            text = if (language == AppLanguage.SW) "Ingia au Jisajili Kuomba" else "Sign In or Register to Apply",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    Button(
                        onClick = onApplyClicked,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(
                            text = if (language == AppLanguage.SW) "OMBA KAZI HII" else "APPLY FOR THIS JOB",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JobBodyDetailsCard(
    job: JobDto,
    language: AppLanguage
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, Border),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column {
                Text(
                    text = if (language == AppLanguage.SW) "Maelezo ya Kazi" else "Job Overview & Description",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(job.description, fontSize = 13.5.sp, color = TextPrimary, lineHeight = 20.sp)
            }

            job.responsibilities?.takeIf { it.isNotBlank() }?.let { resp ->
                HorizontalDivider(color = Border)
                Column {
                    Text(
                        text = if (language == AppLanguage.SW) "Majukumu Makuu" else "Key Responsibilities",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(resp, fontSize = 13.5.sp, color = TextPrimary, lineHeight = 20.sp)
                }
            }

            job.qualifications?.takeIf { it.isNotBlank() }?.let { qual ->
                HorizontalDivider(color = Border)
                Column {
                    Text(
                        text = if (language == AppLanguage.SW) "Sifa & Mahitaji" else "Qualifications & Requirements",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(qual, fontSize = 13.5.sp, color = TextPrimary, lineHeight = 20.sp)
                }
            }

            job.contactInstructions?.takeIf { it.isNotBlank() }?.let { contact ->
                HorizontalDivider(color = Border)
                Column {
                    Text(
                        text = if (language == AppLanguage.SW) "Maelekezo ya Mawasiliano" else "Contact & Application Instructions",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(contact, fontSize = 13.sp, color = TextSecondary, lineHeight = 20.sp)
                }
            }
        }
    }
}
