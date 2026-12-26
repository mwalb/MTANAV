package tz.mtanav.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import tz.mtanav.ui.components.AuthCompactTextField
import tz.mtanav.ui.components.MtanavIcons
import tz.mtanav.ui.map.LocationNavigator
import tz.mtanav.util.FormattingUtils
import tz.mtanav.util.UrgencyLevel

private val JOB_FILTER_CATEGORIES = listOf(
    "All" to null,
    "Delivery" to "Delivery",
    "Shop Assistant" to "Shop Assistant",
    "Casual / Vibarua" to "Casual / Vibarua",
    "Repairs & Fundi" to "Repairs & Fundi",
    "Hospitality" to "Hospitality",
    "Tech" to "Tech",
    "Office" to "Office"
)

private val QUICK_AREAS = listOf("Kariakoo", "Sinza", "Posta", "Mikocheni", "Kinondoni", "Ubungo", "Mlimani")

@Composable
fun LocalJobsScreen(
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onBackClicked: () -> Unit,
    onJobSelected: (JobDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current

    var jobs by remember { mutableStateOf<List<JobDto>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedEmploymentType by remember { mutableStateOf<String?>(null) }
    var selectedPayFrequency by remember { mutableStateOf<String?>(null) }
    var locationQuery by remember { mutableStateOf("") }
    var showFilterDrawer by remember { mutableStateOf(false) }
    var showClosedSection by remember { mutableStateOf(false) }

    var userLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()

    val activeDrawerFilterCount = remember(locationQuery, selectedEmploymentType, selectedPayFrequency) {
        var count = 0
        if (locationQuery.isNotBlank()) count++
        if (selectedEmploymentType != null) count++
        if (selectedPayFrequency != null) count++
        count
    }

    fun fetchJobs(
        q: String = searchQuery,
        cat: String? = selectedCategory,
        empType: String? = selectedEmploymentType,
        loc: String = locationQuery,
        payFreq: String? = selectedPayFrequency
    ) {
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                jobs = repository.getJobs(
                    query = q.trim().ifBlank { null },
                    category = cat,
                    employmentType = empType,
                    location = loc.trim().ifBlank { null },
                    payFrequency = payFreq,
                    includeExpired = false
                )
            } catch (_: Throwable) {
                errorMessage = if (language == AppLanguage.SW) {
                    "Imeshindwa kupakia kazi. Tafadhali angalia mtandao na ujaribu tena."
                } else {
                    "Failed to load local jobs. Please check connection and retry."
                }
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        locationNavigator.getCurrentLocation(
            onSuccess = { lat, lng -> userLocation = lat to lng },
            onError = { userLocation = null }
        )
        fetchJobs()
    }

    // Separate active vs expired using the single source of truth getJobStatusInfo
    val (activeJobs, closedJobs) = remember(jobs) {
        val active = mutableListOf<JobDto>()
        val closed = mutableListOf<JobDto>()
        jobs.forEach { j ->
            val statusInfo = FormattingUtils.getJobStatusInfo(j)
            if (statusInfo.isExpired) closed.add(j) else active.add(j)
        }
        val sortedActive = active.sortedWith(
            compareBy<JobDto> { !FormattingUtils.getJobStatusInfo(it).startsToday }
                .thenBy { !FormattingUtils.getJobStatusInfo(it).isUrgent }
        )
        sortedActive to closed
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // TOP APP BAR (Dark Green #0F4C3A + Gold #D4AF37, no redundant SW | EN toggle)
        Surface(
            color = Primary,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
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
                        Text(MtanavStrings.back(language), color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (language == AppLanguage.SW) "KAZI ZA KARIBU" else "LOCAL JOBS",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        color = Surface,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = if (language == AppLanguage.SW) {
                            "Ungana na waajiri wa karibu — WhatsApp, Piga Simu au Omba"
                        } else {
                            "Connect with local employers — WhatsApp, Call or Quick Apply"
                        },
                        fontSize = 11.5.sp,
                        color = Surface.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // COMPACT MOBILE-FIRST FILTER HEADER (2 rows: Search+Filter, then single category strip)
        Surface(
            color = Surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // ROW 1: Single unified search bar + compact Filter button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, AuthInputBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = MtanavIcons.Search,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = MtanavStrings.searchJobsPlaceholder(language),
                                        fontSize = 13.sp,
                                        color = TextSecondary.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                androidx.compose.foundation.text.BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
                                    ),
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { fetchJobs() }),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        searchQuery = ""
                                        fetchJobs(q = "")
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = MtanavIcons.Close,
                                        contentDescription = "Clear",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Compact Search trigger on desktop / Filter button
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeDrawerFilterCount > 0) Primary else PrimaryLight,
                        border = BorderStroke(1.dp, if (activeDrawerFilterCount > 0) Primary else Primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showFilterDrawer = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = MtanavIcons.SlidersOutline,
                                contentDescription = MtanavStrings.filter(language),
                                tint = if (activeDrawerFilterCount > 0) Accent else Primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = MtanavStrings.filter(language),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (activeDrawerFilterCount > 0) SurfaceWhite else Primary
                            )
                            if (activeDrawerFilterCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = Accent
                                ) {
                                    Text(
                                        text = "$activeDrawerFilterCount",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = PrimaryDark,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // ROW 2: Single horizontal scrollable row of concise category pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    JOB_FILTER_CATEGORIES.forEach { (label, catValue) ->
                        val isSelected = selectedCategory == catValue
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) Primary else Background,
                            border = BorderStroke(1.dp, if (isSelected) Primary else Border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    selectedCategory = catValue
                                    fetchJobs(cat = catValue)
                                }
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) SurfaceWhite else TextPrimary,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // ACTIVE DRAWER FILTER SUMMARY CHIPS (only when drawer filters are applied)
        if (activeDrawerFilterCount > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (locationQuery.isNotBlank()) {
                    ActiveFilterChip(label = locationQuery) {
                        locationQuery = ""
                        fetchJobs(loc = "")
                    }
                }
                selectedEmploymentType?.let { emp ->
                    ActiveFilterChip(label = emp.replace("_", " ")) {
                        selectedEmploymentType = null
                        fetchJobs(empType = null)
                    }
                }
                selectedPayFrequency?.let { pf ->
                    val pfLabel = if (pf == "DAILY") "Daily Pay / Malipo ya Siku" else "Monthly Pay"
                    ActiveFilterChip(label = pfLabel) {
                        selectedPayFrequency = null
                        fetchJobs(payFreq = null)
                    }
                }
                TextButton(
                    onClick = {
                        locationQuery = ""
                        selectedEmploymentType = null
                        selectedPayFrequency = null
                        selectedCategory = null
                        searchQuery = ""
                        fetchJobs(q = "", cat = null, empType = null, loc = "", payFreq = null)
                    },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = MtanavStrings.clear(language),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ErrorRed
                    )
                }
            }
        }

        // RESULTS LIST / GRID
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            val isDesktop = maxWidth >= 1024.dp

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Primary)
                }
            } else if (errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(errorMessage ?: "", color = ErrorRed, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(onClick = { fetchJobs() }, colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)) {
                            Text(MtanavStrings.retry(language), fontSize = 12.sp)
                        }
                    }
                }
            } else if (activeJobs.isEmpty() && closedJobs.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Surface),
                    border = BorderStroke(1.dp, Border),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(MtanavIcons.Work, contentDescription = null, tint = Primary, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (language == AppLanguage.SW) "Hakuna kazi zinazolingana na utafutaji wako." else "No active jobs found matching your criteria.",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (language == AppLanguage.SW) "Jaribu kubadilisha kundi au kufuta vichujio." else "Try adjusting your search terms or clearing filters.",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isDesktop) 2 else 1),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (language == AppLanguage.SW) {
                                    "Kazi ${activeJobs.size} zinazopatikana sasa"
                                } else {
                                    "${activeJobs.size} active local job${if (activeJobs.size == 1) "" else "s"} available"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary
                            )
                            if (searchQuery.isNotBlank()) {
                                TextButton(
                                    onClick = { fetchJobs() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (language == AppLanguage.SW) "Tafuta sasa" else "Search now",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Primary
                                    )
                                }
                            }
                        }
                    }

                    items(activeJobs, key = { it.id }) { job ->
                        val distanceKm = remember(userLocation, job.businessLatitude, job.businessLongitude) {
                            val loc = userLocation
                            val jLat = job.businessLatitude
                            val jLng = job.businessLongitude
                            if (loc != null && jLat != null && jLng != null && (jLat != 0.0 || jLng != 0.0)) {
                                FormattingUtils.calculateDistanceKm(loc.first, loc.second, jLat, jLng)
                            } else null
                        }
                        JobCardItem(
                            job = job,
                            language = language,
                            distanceKm = distanceKm,
                            onViewDetails = { onJobSelected(job) },
                            onWhatsAppClicked = { phone ->
                                locationNavigator.openWhatsApp(
                                    MtanavStrings.normalizeTzPhone(phone),
                                    MtanavStrings.jobWhatsAppMessage(job.title)
                                )
                            },
                            onCallClicked = { phone ->
                                locationNavigator.openPhoneCall(MtanavStrings.normalizeTzPhone(phone))
                            }
                        )
                    }

                    // MUTED CLOSED SECTION (if any expired jobs exist)
                    if (closedJobs.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                HorizontalDivider(color = Border)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showClosedSection = !showClosedSection }
                                        .padding(vertical = 6.dp, horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = "${MtanavStrings.closedJobsLabel(language)} (${closedJobs.size})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = if (showClosedSection) {
                                            if (language == AppLanguage.SW) "Ficha" else "Hide"
                                        } else {
                                            if (language == AppLanguage.SW) "Onyesha" else "Show"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Primary
                                    )
                                }
                            }
                        }

                        if (showClosedSection) {
                            items(closedJobs, key = { "closed_${it.id}" }) { job ->
                                JobCardItem(
                                    job = job,
                                    language = language,
                                    distanceKm = null,
                                    onViewDetails = { onJobSelected(job) },
                                    onWhatsAppClicked = {},
                                    onCallClicked = {}
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // FILTER DRAWER DIALOG (Location / Area, Job Type, Pay Frequency)
    if (showFilterDrawer) {
        JobFilterDrawerDialog(
            language = language,
            initialLocation = locationQuery,
            initialJobType = selectedEmploymentType,
            initialPayFrequency = selectedPayFrequency,
            onDismiss = { showFilterDrawer = false },
            onClear = {
                locationQuery = ""
                selectedEmploymentType = null
                selectedPayFrequency = null
                showFilterDrawer = false
                fetchJobs(loc = "", empType = null, payFreq = null)
            },
            onApply = { loc, empType, payFreq ->
                locationQuery = loc
                selectedEmploymentType = empType
                selectedPayFrequency = payFreq
                showFilterDrawer = false
                fetchJobs(loc = loc, empType = empType, payFreq = payFreq)
            }
        )
    }
}

@Composable
private fun ActiveFilterChip(
    label: String,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = PrimaryLight,
        border = BorderStroke(1.dp, Primary.copy(alpha = 0.25f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(onClick = onRemove)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimaryDark)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(MtanavIcons.Close, contentDescription = "Remove", tint = PrimaryDark, modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
private fun JobCardItem(
    job: JobDto,
    language: AppLanguage,
    distanceKm: Double?,
    onViewDetails: () -> Unit,
    onWhatsAppClicked: (String) -> Unit,
    onCallClicked: (String) -> Unit
) {
    val statusInfo = FormattingUtils.getJobStatusInfo(job)
    val isExpired = statusInfo.isExpired
    val compensationStr = FormattingUtils.formatJobCompensation(job)
    val isDailyPay = job.payFrequency.equals("DAILY", ignoreCase = true) || job.payType.equals("DAILY", ignoreCase = true)
    val directPhone = job.businessPhone?.trim()?.takeIf { it.isNotBlank() }
    val canDirectContact = !isExpired && job.allowDirectContact && directPhone != null

    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpired) 0.dp else 2.dp),
        border = BorderStroke(
            width = if (statusInfo.startsToday || statusInfo.isUrgent) 1.5.dp else 1.dp,
            color = when {
                isExpired -> Border
                statusInfo.startsToday || statusInfo.isUrgent -> Accent.copy(alpha = 0.75f)
                else -> Border
            }
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isExpired) 0.65f else 1f)
            .clickable(enabled = !isExpired, onClick = onViewDetails)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // BADGES ROW: Urgent/Starts Today gold badge + Daily Pay + Job Type
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp)
            ) {
                if (!isExpired && (statusInfo.startsToday || statusInfo.isUrgent)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Accent
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = MtanavIcons.ZapOutline,
                                contentDescription = null,
                                tint = PrimaryDark,
                                modifier = Modifier.size(12.dp)
                            )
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

                if (isDailyPay && !isExpired) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = PrimaryLight,
                        border = BorderStroke(1.dp, Primary.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = if (language == AppLanguage.SW) "MALIPO YA SIKU" else "DAILY PAY",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Background,
                    border = BorderStroke(1.dp, Border)
                ) {
                    Text(
                        text = job.employmentType.replace("_", " "),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                statusInfo.urgencyTag?.let { tag ->
                    val (badgeBg, badgeFg) = when (tag.level) {
                        UrgencyLevel.EXPIRED -> Pair(ErrorRed.copy(alpha = 0.14f), ErrorRed)
                        UrgencyLevel.URGENT -> Pair(Accent.copy(alpha = 0.22f), Warning)
                        UrgencyLevel.NORMAL -> Pair(PrimaryLight, PrimaryDark)
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                        Text(
                            text = tag.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // TITLE & EMPLOYER (Single Source of Truth)
            Text(
                text = job.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(top = 3.dp)
            ) {
                Text(
                    text = job.businessName ?: "Employer #${job.posterId}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (job.businessVerified) {
                    Icon(
                        imageVector = MtanavIcons.CheckCircle,
                        contentDescription = "Verified",
                        tint = SuccessGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "VERIFIED",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = SuccessGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // PROMINENT SALARY HIGHLIGHT BAR
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = PrimaryLight.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, Primary.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = MtanavIcons.Monetization,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = compensationStr,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black,
                        color = PrimaryDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // LOCATION + GPS DISTANCE AWAY (outline MapPin SVG icon)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = MtanavIcons.MapPin,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = job.location,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (distanceKm != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Background,
                        border = BorderStroke(1.dp, Border)
                    ) {
                        Text(
                            text = FormattingUtils.formatDistanceAway(distanceKm, language == AppLanguage.SW),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 2-LINE DESCRIPTION
            Text(
                text = job.description,
                fontSize = 12.sp,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Border, modifier = Modifier.padding(bottom = 10.dp))

            // ACTION ROW: WhatsApp + Call + View & Apply (or disabled Closed button)
            if (isExpired) {
                Button(
                    onClick = {},
                    enabled = false,
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        disabledContainerColor = Border,
                        disabledContentColor = TextSecondary
                    ),
                    modifier = Modifier.fillMaxWidth().height(38.dp)
                ) {
                    Text(
                        text = if (language == AppLanguage.SW) "Nafasi Imefungwa" else "Closed",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (canDirectContact && directPhone != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { onWhatsAppClicked(directPhone) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppActionGreen,
                            contentColor = SurfaceWhite
                        ),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(
                            imageVector = MtanavIcons.WhatsAppOutline,
                            contentDescription = "WhatsApp",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("WhatsApp", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { onCallClicked(directPhone) },
                        border = BorderStroke(1.2.dp, Primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = SurfaceWhite,
                            contentColor = Primary
                        ),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(
                            imageVector = MtanavIcons.PhoneOutline,
                            contentDescription = MtanavStrings.call(language),
                            tint = Primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(MtanavStrings.call(language), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = onViewDetails,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary,
                            contentColor = SurfaceWhite
                        ),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text(
                            text = if (language == AppLanguage.SW) "Omba" else "Apply",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            } else {
                Button(
                    onClick = onViewDetails,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Primary,
                        contentColor = SurfaceWhite
                    ),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth().height(38.dp)
                ) {
                    Text(
                        text = if (language == AppLanguage.SW) "Angalia & Omba" else "View & Apply",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun JobFilterDrawerDialog(
    language: AppLanguage,
    initialLocation: String,
    initialJobType: String?,
    initialPayFrequency: String?,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onApply: (location: String, jobType: String?, payFrequency: String?) -> Unit
) {
    var locInput by remember { mutableStateOf(initialLocation) }
    var jobType by remember { mutableStateOf(initialJobType) }
    var payFreq by remember { mutableStateOf(initialPayFrequency) }

    val jobTypes = listOf(
        (if (language == AppLanguage.SW) "Zote" else "All") to null,
        "Full-time" to "FULL_TIME",
        "Part-time" to "PART_TIME",
        "Casual" to "CASUAL",
        "Contract" to "CONTRACT"
    )

    val payFrequencies = listOf(
        (if (language == AppLanguage.SW) "Zote" else "All") to null,
        "Daily Pay / Malipo ya Siku" to "DAILY",
        (if (language == AppLanguage.SW) "Mshahara wa Mwezi" else "Monthly Pay") to "MONTHLY"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(MtanavIcons.SlidersOutline, contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (language == AppLanguage.SW) "Chuja Kazi" else "Filter Jobs",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Primary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(MtanavIcons.Close, contentDescription = "Close", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // 1. Location / Area
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (language == AppLanguage.SW) "Eneo / Mtaa" else "Location / Area",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    AuthCompactTextField(
                        value = locInput,
                        onValueChange = { locInput = it },
                        placeholder = if (language == AppLanguage.SW) "Mf. Kariakoo, Sinza, Posta..." else "e.g., Kariakoo, Sinza, Posta...",
                        imeAction = ImeAction.Done
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        QUICK_AREAS.forEach { area ->
                            val selected = locInput.equals(area, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) Primary else Background,
                                border = BorderStroke(1.dp, if (selected) Primary else Border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { locInput = if (selected) "" else area }
                            ) {
                                Text(
                                    text = area,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) SurfaceWhite else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = Border)

                // 2. Job Type
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (language == AppLanguage.SW) "Aina ya Kazi" else "Job Type",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        jobTypes.forEach { (label, value) ->
                            val selected = jobType == value
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) Primary else SurfaceWhite,
                                border = BorderStroke(1.dp, if (selected) Primary else AuthInputBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { jobType = value }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) SurfaceWhite else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = Border)

                // 3. Pay Frequency (Daily Pay vs Monthly Pay)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (language == AppLanguage.SW) "Muda wa Malipo" else "Pay Frequency",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        payFrequencies.forEach { (label, value) ->
                            val selected = payFreq == value
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) PrimaryLight else SurfaceWhite,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) Primary else AuthInputBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable { payFreq = value }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) PrimaryDark else TextPrimary
                                    )
                                    if (selected) {
                                        Icon(MtanavIcons.CheckCircle, contentDescription = null, tint = Primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(locInput.trim(), jobType, payFreq) },
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(MtanavStrings.apply(language), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onClear) {
                Text(MtanavStrings.clear(language), color = TextSecondary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
