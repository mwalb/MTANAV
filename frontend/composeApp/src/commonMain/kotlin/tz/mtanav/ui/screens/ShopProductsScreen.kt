package tz.mtanav.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.BusinessDto
import tz.mtanav.model.BusinessProductDto
import tz.mtanav.model.BusinessServiceDto
import tz.mtanav.model.MtanavLocale
import tz.mtanav.model.MtanavStrings
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
import tz.mtanav.ui.components.AppImage
import tz.mtanav.ui.components.MtanavIcons
import tz.mtanav.ui.map.LocationNavigator
import tz.mtanav.util.FormattingUtils
import tz.mtanav.util.ProductSpecsHelper

private val StoreWhatsAppGreen = Color(0xFF25D366)

private fun getProductFallbackIcon(productName: String): String {
    val name = productName.lowercase()
    return when {
        name.contains("laptop") || name.contains("elitebook") || name.contains("macbook") -> "💻"
        name.contains("spoon") -> "🥄"
        name.contains("rice") -> "🍚"
        name.contains("charger") -> "🔌"
        name.contains("phone") || name.contains("galaxy") || name.contains("iphone") -> "📱"
        name.contains("shoe") || name.contains("sneaker") || name.contains("oxford") -> "👟"
        name.contains("chair") || name.contains("table") -> "🪑"
        name.contains("cloth") || name.contains("shirt") -> "👕"
        else -> "📦"
    }
}

@Composable
fun ShopProductsScreen(
    businessId: Long,
    selectedProductId: Long? = null,
    selectedServiceId: Long? = null,
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onBackClicked: () -> Unit,
    onProductSelected: (BusinessProductDto) -> Unit,
    onMessageShopOwnerClicked: (Long) -> Unit = {},
    isOwnerPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current
    val coroutineScope = rememberCoroutineScope()
    var allProducts by remember { mutableStateOf<List<BusinessProductDto>>(emptyList()) }
    var allServices by remember { mutableStateOf<List<BusinessServiceDto>>(emptyList()) }
    var businessInfo by remember { mutableStateOf<BusinessDto?>(null) }
    var shopPhone by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var showAllItems by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryPill by remember { mutableStateOf("ALL") }

    LaunchedEffect(businessId, isOwnerPreview) {
        isLoading = true
        allProducts = repository.getBusinessProducts(businessId, includeDrafts = isOwnerPreview)
            .map(ProductSpecsHelper::enrichProductForDisplay)
        allServices = repository.getBusinessServices(businessId)
        val fetched = repository.getBusiness(businessId)
            ?: repository.getMyBusinesses().firstOrNull { it.id == businessId }
        businessInfo = fetched
        shopPhone = fetched?.phone?.takeIf { it.isNotBlank() }
            ?: repository.getBusinessPhone(businessId).orEmpty()
        if (!isOwnerPreview) {
            repository.trackBusinessEvent(businessId, "VIEW")
        }
        isLoading = false
    }

    val baseProducts = if (selectedProductId != null && !showAllItems) {
        val exact = allProducts.filter { it.productId == selectedProductId || it.id == selectedProductId }
        if (exact.isNotEmpty()) exact else allProducts
    } else {
        allProducts
    }

    val baseServices = if (selectedServiceId != null && !showAllItems) {
        val exact = allServices.filter { it.serviceId == selectedServiceId || it.id == selectedServiceId }
        if (exact.isNotEmpty()) exact else allServices
    } else {
        allServices
    }

    val productCategories = remember(baseProducts) {
        baseProducts.map(ProductSpecsHelper::deriveShopCategoryLabel).distinct()
    }

    val categoryPills = remember(productCategories, baseServices, baseProducts, language) {
        buildList {
            add("ALL" to "${if (language == AppLanguage.SW) "Zote" else "All"} (${baseProducts.size + baseServices.size})")
            productCategories.forEach { cat -> add(cat to cat) }
            if (baseServices.isNotEmpty()) {
                add("SERVICES" to (if (language == AppLanguage.SW) "Huduma" else "Services"))
            }
        }
    }

    val queryTrimmed = searchQuery.trim().lowercase()

    val filteredProducts = remember(baseProducts, selectedCategoryPill, queryTrimmed) {
        if (selectedCategoryPill == "SERVICES") {
            emptyList()
        } else {
            baseProducts.filter { p ->
                val matchesCat = selectedCategoryPill == "ALL" ||
                    ProductSpecsHelper.deriveShopCategoryLabel(p).equals(selectedCategoryPill, ignoreCase = true)
                val matchesQuery = queryTrimmed.isEmpty() ||
                    p.productName.lowercase().contains(queryTrimmed) ||
                    (p.productDescription?.lowercase()?.contains(queryTrimmed) == true) ||
                    (p.category?.lowercase()?.contains(queryTrimmed) == true) ||
                    (p.condition?.lowercase()?.contains(queryTrimmed) == true) ||
                    p.specs.any {
                        it.key.lowercase().contains(queryTrimmed) || it.value.lowercase().contains(queryTrimmed)
                    }
                matchesCat && matchesQuery
            }
        }
    }

    val filteredServices = remember(baseServices, selectedCategoryPill, queryTrimmed) {
        if (selectedCategoryPill != "ALL" && selectedCategoryPill != "SERVICES") {
            emptyList()
        } else {
            baseServices.filter { s ->
                queryTrimmed.isEmpty() ||
                    s.serviceName.lowercase().contains(queryTrimmed) ||
                    (s.serviceDescription?.lowercase()?.contains(queryTrimmed) == true) ||
                    (s.category?.lowercase()?.contains(queryTrimmed) == true)
            }
        }
    }

    val shopName = businessInfo?.name?.takeIf { it.isNotBlank() }
        ?: allProducts.firstOrNull()?.businessName?.takeIf { it.isNotBlank() }
        ?: allServices.firstOrNull()?.businessName?.takeIf { it.isNotBlank() }
        ?: if (isLoading) "Loading shop..." else "Shop #$businessId"

    val shopLandmarkLine = remember(businessInfo) {
        businessInfo?.let { b ->
            listOfNotNull(
                b.landmark?.takeIf { it.isNotBlank() },
                b.address.takeIf { it.isNotBlank() },
                b.buildingName?.takeIf { it.isNotBlank() },
                b.shopNumber?.takeIf { it.isNotBlank() }?.let { "Shop $it" },
                b.city.takeIf { it.isNotBlank() }
            ).distinct().joinToString(" • ")
        }.orEmpty()
    }

    val shopHours = businessInfo?.openingHours?.takeIf { it.isNotBlank() }
        ?: "Open • Mon–Sat 08:00–20:00"
    val rating = businessInfo?.rating ?: 0.0
    val reviewCount = businessInfo?.reviewCount ?: 0
    val isVerified = businessInfo?.verificationStatus?.equals("VERIFIED", ignoreCase = true) == true
    val isShopDraft = businessInfo?.isPublished == false
    val supportsDelivery = businessInfo?.supportsDelivery ?: false
    val supportsPickup = businessInfo?.supportsPickup ?: true
    val whatsappNumber = businessInfo?.whatsapp?.takeIf { it.isNotBlank() } ?: shopPhone
    val coverPhotoUrl = businessInfo?.imageUrls?.firstOrNull { it.isNotBlank() }
        ?: businessInfo?.logoUrl?.takeIf { it.isNotBlank() }

    val sendWhatsAppInquiry: () -> Unit = {
        if (whatsappNumber.isNotBlank()) {
            if (!isOwnerPreview) {
                coroutineScope.launch { repository.trackBusinessEvent(businessId, "WHATSAPP_LEAD") }
            }
            val activeItem = filteredProducts.firstOrNull()?.productName
                ?: filteredServices.firstOrNull()?.serviceName
            val msg = MtanavStrings.whatsappInquiryMessage(shopName, activeItem, language)
            locationNavigator.openWhatsApp(whatsappNumber, msg)
        }
    }

    val launchNavigate: () -> Unit = {
        locationNavigator.launchGoogleMapsNavigation(
            latitude = businessInfo?.latitude,
            longitude = businessInfo?.longitude,
            businessName = shopName,
            area = shopLandmarkLine
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        val isWide = maxWidth >= 840.dp
        val columns = if (isWide) 3 else 2
        val horizontalPad = if (isWide) 24.dp else 12.dp
        val productRows = remember(filteredProducts, columns) {
            filteredProducts.chunked(columns)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Top Storefront Navigation Bar
            Surface(
                color = PrimaryDark,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClicked, modifier = Modifier.size(36.dp)) {
                        Icon(MtanavIcons.ArrowBack, contentDescription = "Back", tint = SurfaceWhite)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = shopName,
                        fontSize = if (isWide) 17.sp else 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SurfaceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isOwnerPreview && isShopDraft) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BrandGold,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = "DRAFT",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = PrimaryDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (rating > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BrandGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(MtanavIcons.Star, contentDescription = null, tint = BrandGold, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$rating ($reviewCount)",
                                    color = BrandGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = 14.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Compact Shop Header Card + Single Action Row (WhatsApp | Call | Navigate)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, Border),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Compact Cover Photo Banner
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isWide) 164.dp else 132.dp)
                                    .background(PrimaryLight)
                            ) {
                                AppImage(
                                    imageUrl = coverPhotoUrl,
                                    fallbackIcon = "shop",
                                    categoryType = "BUSINESS",
                                    contentDescription = shopName,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Black.copy(alpha = 0.08f),
                                                    Color.Black.copy(alpha = 0.62f)
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = shopName,
                                            fontSize = if (isWide) 22.sp else 18.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isVerified) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = BrandGold
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = MtanavIcons.CheckCircle,
                                                        contentDescription = null,
                                                        tint = PrimaryDark,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = MtanavStrings.verifiedBadge(language),
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = PrimaryDark
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (shopLandmarkLine.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = MtanavIcons.LocationOn,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.9f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = shopLandmarkLine,
                                                fontSize = 11.5.sp,
                                                color = Color.White.copy(alpha = 0.92f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Hours & Fulfillment Strip
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = PrimaryLight,
                                        border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.2f))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(SuccessGreen)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = shopHours,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AuthPrimaryGreen
                                            )
                                        }
                                    }
                                    if (supportsDelivery) {
                                        Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFF3F4F6)) {
                                            Text(
                                                text = if (language == AppLanguage.SW) "Usafirishaji" else "Delivery",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (supportsPickup) {
                                        Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFF3F4F6)) {
                                            Text(
                                                text = if (language == AppLanguage.SW) "Kuchukua Dukani" else "Store Pickup",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    businessInfo?.websiteUrl?.takeIf { it.isNotBlank() }?.let { webUrl ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color(0xFFF3F4F6),
                                            modifier = Modifier.clip(RoundedCornerShape(999.dp))
                                                .clickable { locationNavigator.openWebsite(webUrl) }
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Icon(MtanavIcons.Language, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (language == AppLanguage.SW) "Tovuti" else "Website",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AuthPrimaryGreen
                                                )
                                            }
                                        }
                                    }
                                }

                                // Single Row of Action Buttons: WhatsApp | Call | Navigate
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = sendWhatsAppInquiry,
                                        enabled = whatsappNumber.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = StoreWhatsAppGreen),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(1f).height(42.dp)
                                    ) {
                                        Icon(MtanavIcons.WhatsAppOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "WhatsApp",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }

                                    Button(
                                        onClick = { if (shopPhone.isNotBlank()) locationNavigator.openPhoneCall(shopPhone) },
                                        enabled = shopPhone.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(1f).height(42.dp)
                                    ) {
                                        Icon(MtanavIcons.PhoneOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = MtanavStrings.call(language),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }

                                    Button(
                                        onClick = launchNavigate,
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(1f).height(42.dp)
                                    ) {
                                        Icon(MtanavIcons.Navigation, contentDescription = null, tint = PrimaryDark, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (language == AppLanguage.SW) "Nenda" else "Navigate",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black,
                                            color = PrimaryDark,
                                            maxLines = 1
                                        )
                                    }
                                }

                                // Optional subtle In-App Message link
                                if (!isOwnerPreview) {
                                    Text(
                                        text = if (language == AppLanguage.SW) "Au tuma ujumbe ndani ya CAMPNAV →" else "Or send an in-app message →",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AuthPrimaryGreen,
                                        modifier = Modifier.clickable { onMessageShopOwnerClicked(businessId) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Compact In-Shop Search + Horizontal Category Pills
                item {
                    Column(
                        modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if ((selectedProductId != null || selectedServiceId != null) && !showAllItems) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (language == AppLanguage.SW) "Bidhaa Iliyochaguliwa" else "Showing selected item",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary
                                )
                                TextButton(onClick = { showAllItems = true }) {
                                    Text(
                                        text = if (language == AppLanguage.SW) "Onyesha bidhaa zote" else "View all shop items",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AuthPrimaryGreen
                                    )
                                }
                            }
                        }

                        val searchInteraction = remember { MutableInteractionSource() }
                        val searchFocused by searchInteraction.collectIsFocusedAsState()
                        val searchShape = RoundedCornerShape(12.dp)

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            interactionSource = searchInteraction,
                            textStyle = TextStyle(
                                color = TextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(AuthPrimaryGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(searchShape)
                                .background(SurfaceWhite)
                                .border(
                                    width = if (searchFocused) 1.5.dp else 1.dp,
                                    color = if (searchFocused) AuthPrimaryGreen else Border,
                                    shape = searchShape
                                ),
                            decorationBox = { inner ->
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = MtanavIcons.Search,
                                        contentDescription = null,
                                        tint = if (searchFocused) AuthPrimaryGreen else TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = if (language == AppLanguage.SW) {
                                                    "Tafuta bidhaa au sifa ndani ya duka hili..."
                                                } else {
                                                    "Search products or specs in this shop..."
                                                },
                                                fontSize = 13.sp,
                                                color = TextSecondary
                                            )
                                        }
                                        inner()
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = MtanavIcons.Close,
                                                contentDescription = "Clear search",
                                                tint = TextSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            categoryPills.forEach { (key, label) ->
                                val isSelected = selectedCategoryPill == key
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isSelected) AuthPrimaryGreen else SurfaceWhite,
                                    border = if (!isSelected) BorderStroke(1.dp, Border) else null,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { selectedCategoryPill = key }
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else TextPrimary,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Loading State
                if (isLoading) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = AuthPrimaryGreen)
                        }
                    }
                } else if (filteredProducts.isEmpty() && filteredServices.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            border = BorderStroke(1.dp, Border),
                            modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(MtanavIcons.ShoppingBag, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(34.dp))
                                Text(
                                    text = if (language == AppLanguage.SW) "Hakuna bidhaa zilizopatikana" else "No matching items found",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                if (searchQuery.isNotBlank() || selectedCategoryPill != "ALL") {
                                    TextButton(onClick = {
                                        searchQuery = ""
                                        selectedCategoryPill = "ALL"
                                    }) {
                                        Text(
                                            text = if (language == AppLanguage.SW) "Futa vichujio" else "Clear filters",
                                            color = AuthPrimaryGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // 3. Scannable Product Grid (2 cols on mobile, 3 cols on desktop)
                    if (filteredProducts.isNotEmpty()) {
                        item {
                            Box(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                                Text(
                                    text = if (language == AppLanguage.SW) "BIDHAA (${filteredProducts.size})" else "PRODUCTS (${filteredProducts.size})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = TextSecondary,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }

                        items(productRows) { rowItems ->
                            Row(
                                modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(if (isWide) 14.dp else 10.dp)
                            ) {
                                rowItems.forEach { product ->
                                    ShopProductGridCard(
                                        product = product,
                                        isWide = isWide,
                                        isOwnerPreview = isOwnerPreview,
                                        language = language,
                                        onClick = { onProductSelected(product) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Services Section
                    if (filteredServices.isNotEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 1120.dp)
                                    .fillMaxWidth()
                                    .padding(top = if (filteredProducts.isNotEmpty()) 6.dp else 0.dp)
                            ) {
                                Text(
                                    text = if (language == AppLanguage.SW) "HUDUMA (${filteredServices.size})" else "SERVICES (${filteredServices.size})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = TextSecondary,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }
                        items(filteredServices) { service ->
                            Box(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                                ServiceCard(
                                    service = service,
                                    shopName = shopName,
                                    shopPhone = whatsappNumber,
                                    language = language,
                                    locationNavigator = locationNavigator
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopProductGridCard(
    product: BusinessProductDto,
    isWide: Boolean,
    isOwnerPreview: Boolean,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enriched = remember(product) { ProductSpecsHelper.enrichProductForDisplay(product) }
    val specChips = remember(enriched) { ProductSpecsHelper.cardSpecChips(enriched, maxChips = 3) }
    val basePrice = enriched.salePrice?.takeIf { it > 0.0 && it < enriched.price } ?: enriched.price
    val hasSalePrice = enriched.salePrice != null && enriched.salePrice > 0.0 && enriched.salePrice < enriched.price
    val hasWholesale = enriched.variants.any { it.quantity > 1 }
    val prodImageUrl = enriched.imageUrl?.takeIf { it.isNotBlank() }
        ?: enriched.imageUrls.firstOrNull { it.isNotBlank() }

    val badgeLabel = when {
        enriched.availableQuantity <= 0 || enriched.availabilityStatus == "OUT_OF_STOCK" ->
            if (language == AppLanguage.SW) "Imeisha" else "Out of Stock"
        !enriched.condition.isNullOrBlank() -> enriched.condition
        else -> if (language == AppLanguage.SW) "Ipo" else "In Stock"
    }
    val badgeBg = when {
        enriched.availableQuantity <= 0 || enriched.availabilityStatus == "OUT_OF_STOCK" -> ErrorRed
        enriched.condition.equals("Used", ignoreCase = true) -> Color(0xFF334155)
        else -> AuthPrimaryGreen
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, if (isOwnerPreview && !enriched.isPublished) BrandGold else Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Real product photo (object-cover) + condition / stock badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isWide) 162.dp else 132.dp)
                    .background(PrimaryLight.copy(alpha = 0.6f))
            ) {
                AppImage(
                    imageUrl = prodImageUrl,
                    fallbackIcon = getProductFallbackIcon(enriched.productName),
                    categoryType = "PRODUCT",
                    contentDescription = enriched.productName,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeBg.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (isOwnerPreview && !enriched.isPublished) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BrandGold,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "DRAFT",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            color = PrimaryDark,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isWide) 12.dp else 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // 2. Specific Product Title
                Text(
                    text = enriched.productName,
                    fontSize = if (isWide) 14.5.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 2,
                    minLines = 2,
                    lineHeight = 17.sp,
                    overflow = TextOverflow.Ellipsis
                )

                // 3. 2–3 Key Spec Chips
                if (specChips.isNotEmpty()) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        specChips.forEach { chipText ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFEEF5F2),
                                border = BorderStroke(0.8.dp, Color(0xFFD5E5DE))
                            ) {
                                Text(
                                    text = chipText,
                                    fontSize = 9.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AuthPrimaryGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // 4. Bold TSh Price + Bei ya Maelewano / Wholesale Tag
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = FormattingUtils.formatTsh(basePrice),
                            fontSize = if (isWide) 15.5.sp else 14.sp,
                            fontWeight = FontWeight.Black,
                            color = AuthPrimaryGreen,
                            maxLines = 1
                        )
                        if (hasSalePrice) {
                            Text(
                                text = FormattingUtils.formatTsh(enriched.price),
                                fontSize = 10.5.sp,
                                color = TextSecondary,
                                textDecoration = TextDecoration.LineThrough,
                                maxLines = 1
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (enriched.isNegotiable) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = Color(0xFFFEF3C7)
                            ) {
                                Text(
                                    text = if (language == AppLanguage.SW) "Bei ya Maelewano" else "Maelewano",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (hasWholesale) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = PrimaryLight
                            ) {
                                Text(
                                    text = if (language == AppLanguage.SW) "Jumla" else "Wholesale",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AuthPrimaryGreen,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceCard(
    service: BusinessServiceDto,
    shopName: String,
    shopPhone: String,
    language: AppLanguage,
    locationNavigator: LocationNavigator
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppImage(
                imageUrl = service.imageUrl?.takeIf { it.isNotBlank() } ?: service.serviceIcon,
                fallbackIcon = "wrench",
                categoryType = "SERVICE",
                contentDescription = service.serviceName,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(56.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = service.serviceName,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                service.serviceDescription?.takeIf { it.isNotBlank() }?.let { desc ->
                    Text(desc, fontSize = 12.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${service.durationMinutes} min",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ActionTeal
                    )
                    if (service.isNegotiable) {
                        Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFFEF3C7)) {
                            Text(
                                text = if (language == AppLanguage.SW) "Maelewano" else "Negotiable",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF92400E),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = FormattingUtils.formatTsh(service.price),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Black,
                    color = AuthPrimaryGreen
                )
                Button(
                    onClick = {
                        if (shopPhone.isNotBlank()) {
                            val msg = if (service.isNegotiable) {
                                "Habari $shopName, nimeona huduma ya ${service.serviceName} (${FormattingUtils.formatTsh(service.price)}) kwenye CAMPNAV. Tunaweza kuzungumza bei?"
                            } else {
                                "Habari $shopName, ningependa kuweka nafasi ya huduma: ${service.serviceName} (${FormattingUtils.formatTsh(service.price)}) kupitia CAMPNAV."
                            }
                            locationNavigator.openWhatsApp(shopPhone, msg)
                        }
                    },
                    enabled = shopPhone.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (service.isNegotiable) Color(0xFFFEF3C7) else PrimaryLight
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (service.isNegotiable) MtanavStrings.makeOfferWhatsApp(language) else MtanavStrings.bookNow(language),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (service.isNegotiable) Color(0xFF92400E) else AuthPrimaryGreen
                    )
                }
            }
        }
    }
}
