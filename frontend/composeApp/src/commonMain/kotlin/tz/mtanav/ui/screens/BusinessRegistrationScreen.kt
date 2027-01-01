package tz.mtanav.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.CategoryDto
import tz.mtanav.model.CreateBusinessRequest
import tz.mtanav.model.MtanavLocale
import tz.mtanav.model.MtanavStrings
import tz.mtanav.model.TanzaniaRegions
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
import tz.mtanav.ui.components.*
import tz.mtanav.ui.map.LocationNavigator

@Composable
fun BusinessRegistrationScreen(
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onSubmittedSuccess: () -> Unit,
    onBackClicked: () -> Unit,
    initialBusinessType: String = "Shop / Products",
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current
    var step by remember { mutableStateOf(1) } // 1: Shop Info, 2: Location, 3: Photos & Confirm

    var businessName by remember { mutableStateOf("") }
    var businessType by remember(initialBusinessType) { mutableStateOf(initialBusinessType) }
    var description by remember { mutableStateOf("") }
    var phoneDigits by remember { mutableStateOf("") }
    var supportsDelivery by remember { mutableStateOf(true) }
    var supportsPickup by remember { mutableStateOf(true) }
    var shipsNationwide by remember { mutableStateOf(false) }

    // Lazy-loaded cascading taxonomy category picker state
    val taxonomyEntityType = when (businessType) {
        "Service Provider" -> "SERVICE"
        "Public Place" -> "PUBLIC"
        else -> "PRODUCT"
    }
    var majorCategories by remember { mutableStateOf<List<CategoryDto>>(emptyList()) }
    var typeCategories by remember { mutableStateOf<List<CategoryDto>>(emptyList()) }
    var subtypeCategories by remember { mutableStateOf<List<CategoryDto>>(emptyList()) }
    var selectedMajor by remember { mutableStateOf<CategoryDto?>(null) }
    var selectedType by remember { mutableStateOf<CategoryDto?>(null) }
    var selectedSubtype by remember { mutableStateOf<CategoryDto?>(null) }
    var majorMenuExpanded by remember { mutableStateOf(false) }
    var typeMenuExpanded by remember { mutableStateOf(false) }
    var subtypeMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(taxonomyEntityType) {
        majorCategories = repository.getCategoryRoots(taxonomyEntityType)
        selectedMajor = null
        selectedType = null
        selectedSubtype = null
        typeCategories = emptyList()
        subtypeCategories = emptyList()
    }
    LaunchedEffect(selectedMajor?.id) {
        val majorId = selectedMajor?.id
        typeCategories = if (majorId != null) repository.getCategoryChildren(majorId) else emptyList()
        selectedType = null
        selectedSubtype = null
        subtypeCategories = emptyList()
    }
    LaunchedEffect(selectedType?.id) {
        val typeId = selectedType?.id
        subtypeCategories = if (typeId != null) repository.getCategoryChildren(typeId) else emptyList()
        selectedSubtype = null
    }

    var region by remember { mutableStateOf("Dar es Salaam") }
    var district by remember { mutableStateOf("Ilala") }
    var ward by remember { mutableStateOf("Kariakoo") }
    var street by remember { mutableStateOf("") }
    var buildingName by remember { mutableStateOf("") }
    var shopNumber by remember { mutableStateOf("") }
    var capturedLatitude by remember { mutableStateOf<Double?>(null) }
    var capturedLongitude by remember { mutableStateOf<Double?>(null) }
    var isLocatingGps by remember { mutableStateOf(false) }
    var gpsError by remember { mutableStateOf<String?>(null) }

    var uploadedPhotos by remember { mutableStateOf<List<PickedPhoto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitted by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(colors = listOf(AuthPrimaryGreen, PrimaryBlue))
            ),
        contentAlignment = Alignment.Center
    ) {
        val isMobile = maxWidth < 600.dp
        val outerPadding = if (isMobile) 12.dp else 24.dp
        val cardInnerPadding = if (isMobile) 18.dp else 32.dp

        Box(
            modifier = Modifier.fillMaxSize().padding(outerPadding),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AuthCardSurface,
                shadowElevation = 12.dp,
                tonalElevation = 0.dp,
                modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(cardInnerPadding)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onBackClicked, contentPadding = PaddingValues(0.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = MtanavIcons.ArrowBack,
                                    contentDescription = null,
                                    tint = AuthPrimaryGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = MtanavStrings.back(language),
                                    color = AuthPrimaryGreen,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!isSubmitted) {
                                Text(
                                    text = MtanavStrings.stepOf(step, 3, language),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AuthPrimaryGreen
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (isSubmitted) {
                            if (language == AppLanguage.SW) "Duka Lako Limefunguliwa" else "Your Shop Is Ready"
                        } else {
                            if (language == AppLanguage.SW) "Sajili Duka au Huduma" else "Add Your Shop or Service"
                        },
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = AuthPrimaryGreen
                    )
                    Text(
                        text = if (language == AppLanguage.SW) {
                            "Weka taarifa muhimu ili wateja wakupate kwenye ramani ya CAMPNAV."
                        } else {
                            "Share a few details so nearby customers can find you on CAMPNAV."
                        },
                        fontSize = 13.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                    )

                    if (!isSubmitted) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (i in 1..3) {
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

                    errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ErrorRed.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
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

                    if (isSubmitted) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PrimaryLight,
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = MtanavIcons.CheckCircle,
                                        contentDescription = null,
                                        tint = AuthPrimaryGreen,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (language == AppLanguage.SW) {
                                    "Duka lako linaanza kama Halijathibitishwa"
                                } else {
                                    "Shop created as Unverified"
                                },
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black,
                                color = AuthPrimaryGreen,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (language == AppLanguage.SW) {
                                    "Unaweza kuongeza bidhaa mara moja. Ili kupata alama ya Uthibitisho, pakia NIDA/TIN au picha ya mbele ya duka kupitia Wasifu wa Duka > Uthibitisho."
                                } else {
                                    "You can add products right away. To earn the Verified badge, submit NIDA/TIN or a shop-front photo under Shop Profile > Verification."
                                },
                                fontSize = 13.5.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            AuthPrimaryButton(
                                text = if (language == AppLanguage.SW) "Fungua Duka Langu" else "Open My Shop",
                                onClick = onSubmittedSuccess
                            )
                        }
                    } else {
                        when (step) {
                            1 -> {
                                Text(
                                    text = if (language == AppLanguage.SW) "Taarifa za Duka" else "Shop Information",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = businessName,
                                    onValueChange = { businessName = it; errorMessage = null },
                                    label = {
                                        Text(
                                            if (language == AppLanguage.SW) "Jina la Duka / Biashara *" else "Shop / Business Name *"
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = if (language == AppLanguage.SW) "Aina ya Biashara" else "Business Type",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                val typeOptions = listOf(
                                    "Shop / Products" to (if (language == AppLanguage.SW) "Bidhaa" else "Products"),
                                    "Service Provider" to (if (language == AppLanguage.SW) "Huduma" else "Services"),
                                    "Both Shop & Service" to (if (language == AppLanguage.SW) "Zote Mbili" else "Both"),
                                    "Public Place" to MtanavStrings.publicShort(language)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    typeOptions.chunked(2).forEach { rowItems ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            rowItems.forEach { (key, label) ->
                                                val isSelected = businessType == key
                                                Button(
                                                    onClick = { businessType = key },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (isSelected) AuthPrimaryGreen else AppBackground,
                                                        contentColor = if (isSelected) SurfaceWhite else TextPrimary
                                                    ),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Lazy-loaded 3-level Tanzania Taxonomy Category Picker
                                Text(
                                    text = if (language == AppLanguage.SW) "Kundi Kuu (Category)" else "Category",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { majorMenuExpanded = true },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = selectedMajor?.label(language)
                                                    ?: if (language == AppLanguage.SW) "Chagua kundi..." else "Select major category...",
                                                color = if (selectedMajor != null) TextPrimary else TextSecondary,
                                                fontSize = 13.sp,
                                                fontWeight = if (selectedMajor != null) FontWeight.Bold else FontWeight.Normal
                                            )
                                            Icon(MtanavIcons.FilterList, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = majorMenuExpanded,
                                        onDismissRequest = { majorMenuExpanded = false }
                                    ) {
                                        majorCategories.forEach { cat ->
                                            DropdownMenuItem(
                                                text = { Text(cat.label(language), fontWeight = FontWeight.Medium) },
                                                onClick = {
                                                    selectedMajor = cat
                                                    majorMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                if (selectedMajor != null && typeCategories.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { typeMenuExpanded = true },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, Border),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = selectedType?.label(language) ?: MtanavStrings.subcategoryLabel(language),
                                                    color = if (selectedType != null) TextPrimary else TextSecondary,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (selectedType != null) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                                Icon(MtanavIcons.FilterList, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = typeMenuExpanded,
                                            onDismissRequest = { typeMenuExpanded = false }
                                        ) {
                                            typeCategories.forEach { cat ->
                                                DropdownMenuItem(
                                                    text = { Text(cat.label(language)) },
                                                    onClick = {
                                                        selectedType = cat
                                                        typeMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (selectedType != null && subtypeCategories.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { subtypeMenuExpanded = true },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, Border),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = selectedSubtype?.label(language) ?: MtanavStrings.subtypeLabel(language),
                                                    color = if (selectedSubtype != null) TextPrimary else TextSecondary,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (selectedSubtype != null) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                                Icon(MtanavIcons.FilterList, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = subtypeMenuExpanded,
                                            onDismissRequest = { subtypeMenuExpanded = false }
                                        ) {
                                            subtypeCategories.forEach { cat ->
                                                DropdownMenuItem(
                                                    text = { Text(cat.label(language)) },
                                                    onClick = {
                                                        selectedSubtype = cat
                                                        subtypeMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = if (language == AppLanguage.SW) "Namba ya Simu / WhatsApp *" else "Phone / WhatsApp Number *",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                                TzPhoneNumberField(
                                    localDigits = phoneDigits,
                                    onLocalDigitsChange = { phoneDigits = it; errorMessage = null }
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = description,
                                    onValueChange = { description = it },
                                    label = {
                                        Text(
                                            if (language == AppLanguage.SW) "Maelezo mafupi (hiari)" else "Short description (optional)"
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    maxLines = 3
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = supportsDelivery,
                                            onCheckedChange = { supportsDelivery = it },
                                            colors = CheckboxDefaults.colors(checkedColor = AuthPrimaryGreen)
                                        )
                                        Text(
                                            if (language == AppLanguage.SW) "Usafirishaji" else "Delivery",
                                            fontSize = 13.sp,
                                            color = TextPrimary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = supportsPickup,
                                            onCheckedChange = { supportsPickup = it },
                                            colors = CheckboxDefaults.colors(checkedColor = AuthPrimaryGreen)
                                        )
                                        Text(
                                            if (language == AppLanguage.SW) "Kuchukua Dukani" else "Pickup",
                                            fontSize = 13.sp,
                                            color = TextPrimary
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = shipsNationwide,
                                        onCheckedChange = { shipsNationwide = it },
                                        colors = CheckboxDefaults.colors(checkedColor = AuthPrimaryGreen)
                                    )
                                    Text(
                                        MtanavStrings.shipsNationwideToggle(language),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AuthPrimaryGreen
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                AuthPrimaryButton(
                                    text = if (language == AppLanguage.SW) "Endelea: Eneo" else "Next: Location",
                                    enabled = businessName.isNotBlank() && isTzPhoneValid(phoneDigits),
                                    trailingIcon = MtanavIcons.ArrowForward,
                                    onClick = {
                                        errorMessage = null
                                        step = 2
                                    }
                                )
                            }

                            2 -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (language == AppLanguage.SW) "Eneo la Duka" else "Shop Location",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            if (isLocatingGps) return@OutlinedButton
                                            isLocatingGps = true
                                            gpsError = null
                                            locationNavigator.getCurrentLocation(
                                                onSuccess = { lat, lng ->
                                                    capturedLatitude = lat
                                                    capturedLongitude = lng
                                                    locationNavigator.reverseGeocode(lat, lng) { resolvedArea, resolvedCity ->
                                                        isLocatingGps = false
                                                        if (!resolvedArea.isNullOrBlank()) street = resolvedArea
                                                        if (!resolvedCity.isNullOrBlank()) {
                                                            val norm = TanzaniaRegions.normalizeRegionName(resolvedCity, region)
                                                            region = norm
                                                            val dList = TanzaniaRegions.districtsFor(norm)
                                                            if (district !in dList) district = dList.firstOrNull().orEmpty()
                                                        }
                                                    }
                                                },
                                                onError = { err ->
                                                    isLocatingGps = false
                                                    gpsError = err
                                                }
                                            )
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.35f)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Icon(MtanavIcons.MapPin, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (isLocatingGps) MtanavStrings.locatingGps(language) else MtanavStrings.useCurrentLocation(language),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AuthPrimaryGreen
                                        )
                                    }
                                }
                                if (capturedLatitude != null && capturedLongitude != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        Icon(MtanavIcons.Check, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(13.dp))
                                        Text(MtanavStrings.gpsPinnedConfirm(language), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SuccessGreen)
                                    }
                                }
                                gpsError?.let { Text(it, fontSize = 11.sp, color = ErrorRed, modifier = Modifier.padding(top = 4.dp)) }
                                Text(
                                    text = if (language == AppLanguage.SW) {
                                        "Andika mtaa na alama karibu ili wateja wafike kirahisi."
                                    } else {
                                        "Add street and landmark details so customers can find you easily."
                                    },
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    TanzaniaRegionFormDropdown(
                                        selectedRegion = region,
                                        onRegionSelected = { nextRegion ->
                                            region = nextRegion
                                            val dList = TanzaniaRegions.districtsFor(nextRegion)
                                            if (district !in dList) {
                                                district = dList.firstOrNull().orEmpty()
                                            }
                                        },
                                        language = language,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TanzaniaDistrictFormDropdown(
                                        regionName = region,
                                        selectedDistrict = district,
                                        onDistrictSelected = { district = it },
                                        language = language,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = ward,
                                        onValueChange = { ward = it },
                                        label = { Text(if (language == AppLanguage.SW) "Kata / Eneo" else "Ward / Area") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    OutlinedTextField(
                                        value = street,
                                        onValueChange = { street = it; errorMessage = null },
                                        label = { Text(if (language == AppLanguage.SW) "Mtaa *" else "Street *") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = buildingName,
                                        onValueChange = { buildingName = it; errorMessage = null },
                                        label = { Text(if (language == AppLanguage.SW) "Jengo / Alama" else "Building / Landmark") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    OutlinedTextField(
                                        value = shopNumber,
                                        onValueChange = { shopNumber = it },
                                        label = { Text(if (language == AppLanguage.SW) "Namba ya Duka" else "Shop Number") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(22.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OutlinedButton(
                                        onClick = { step = 1 },
                                        modifier = Modifier.weight(0.42f).height(50.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(MtanavIcons.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp), tint = AuthPrimaryGreen)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(MtanavStrings.back(language), fontWeight = FontWeight.Bold, color = AuthPrimaryGreen)
                                    }
                                    Box(modifier = Modifier.weight(0.58f)) {
                                        AuthPrimaryButton(
                                            text = if (language == AppLanguage.SW) "Endelea: Picha" else "Next: Photos",
                                            enabled = street.isNotBlank() || buildingName.isNotBlank(),
                                            trailingIcon = MtanavIcons.ArrowForward,
                                            onClick = {
                                                errorMessage = null
                                                step = 3
                                            }
                                        )
                                    }
                                }
                            }

                            3 -> {
                                Text(
                                    text = if (language == AppLanguage.SW) "Picha ya Duka & Hakiki" else "Shop Photo & Confirm",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (language == AppLanguage.SW) {
                                        "Pakia hadi picha 5 bure moja kwa moja kutoka simu au kompyuta."
                                    } else {
                                        "Upload up to 5 free photos directly from your phone or computer."
                                    },
                                    fontSize = 12.sp,
                                    color = AuthPrimaryGreen
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                PhotoUploadField(
                                    photoUrl = uploadedPhotos.firstOrNull()?.dataUrl,
                                    onPhotoPicked = { picked ->
                                        if (uploadedPhotos.size < 5) {
                                            uploadedPhotos = uploadedPhotos + picked
                                        }
                                    },
                                    onRemovePhoto = if (uploadedPhotos.isNotEmpty()) {
                                        { uploadedPhotos = uploadedPhotos.drop(1) }
                                    } else null,
                                    label = if (language == AppLanguage.SW) "Picha Kuu ya Duka (hiari)" else "Main Shop Photo (optional)",
                                    sizeKb = uploadedPhotos.firstOrNull()?.sizeKb,
                                    language = language
                                )

                                if (uploadedPhotos.size > 1) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (language == AppLanguage.SW) {
                                            "Picha zilizochaguliwa: ${uploadedPhotos.size} / 5"
                                        } else {
                                            "Selected photos: ${uploadedPhotos.size} / 5"
                                        },
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Spacer(modifier = Modifier.height(22.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OutlinedButton(
                                        onClick = { step = 2 },
                                        modifier = Modifier.weight(0.42f).height(50.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(MtanavIcons.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp), tint = AuthPrimaryGreen)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(MtanavStrings.back(language), fontWeight = FontWeight.Bold, color = AuthPrimaryGreen)
                                    }
                                    Box(modifier = Modifier.weight(0.58f)) {
                                        AuthPrimaryButton(
                                            text = if (language == AppLanguage.SW) "Fungua Duka" else "Create Shop",
                                            isLoading = isLoading,
                                            onClick = {
                                                coroutineScope.launch {
                                                    isLoading = true
                                                    errorMessage = null
                                                    try {
                                                        val addressParts = listOf(buildingName, street, ward, district)
                                                            .map { it.trim() }
                                                            .filter { it.isNotBlank() }
                                                            .joinToString(", ")
                                                        val e164Phone = toE164TzPhone(phoneDigits)
                                                        val regionCenter = TanzaniaRegions.findByName(region)
                                                        val taxonomySummary = listOfNotNull(selectedMajor?.nameEn, selectedType?.nameEn, selectedSubtype?.nameEn)
                                                            .joinToString(" > ")
                                                        val fullDescription = listOfNotNull(
                                                            description.trim().ifBlank { null },
                                                            taxonomySummary.takeIf { it.isNotBlank() }?.let { "Category: $it" }
                                                        ).joinToString(" • ").ifBlank { null }
                                                        val req = CreateBusinessRequest(
                                                            name = businessName.trim(),
                                                            description = fullDescription,
                                                            phone = e164Phone,
                                                            email = null,
                                                            supportsDelivery = supportsDelivery,
                                                            supportsPickup = supportsPickup,
                                                            shipsNationwide = shipsNationwide,
                                                            latitude = capturedLatitude ?: regionCenter?.latitude ?: -6.8182,
                                                            longitude = capturedLongitude ?: regionCenter?.longitude ?: 39.2874,
                                                            address = addressParts.ifBlank { "$ward, $district" },
                                                            city = region.trim(),
                                                            region = district.trim(),
                                                            buildingName = buildingName.trim().ifBlank { null },
                                                            floor = null,
                                                            shopNumber = shopNumber.trim().ifBlank { null },
                                                            street = street.trim().ifBlank { null },
                                                            landmark = ward.trim().ifBlank { null },
                                                            logoUrl = uploadedPhotos.firstOrNull()?.dataUrl
                                                        )
                                                        val created = repository.createBusiness(req)
                                                        uploadedPhotos.drop(1).forEach { p ->
                                                            try {
                                                                repository.addBusinessPhoto(created.id, p.dataUrl)
                                                            } catch (_: Throwable) {}
                                                        }
                                                        isSubmitted = true
                                                    } catch (e: Throwable) {
                                                        errorMessage = e.message ?: if (language == AppLanguage.SW) {
                                                            "Imeshindwa kufungua duka. Tafadhali jaribu tena."
                                                        } else {
                                                            "Failed to create shop. Please try again."
                                                        }
                                                    } finally {
                                                        isLoading = false
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
