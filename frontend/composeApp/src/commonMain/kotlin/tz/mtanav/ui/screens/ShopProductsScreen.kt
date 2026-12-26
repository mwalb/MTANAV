package tz.mtanav.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.BusinessDto
import tz.mtanav.model.BusinessProductDto
import tz.mtanav.model.BusinessServiceDto
import tz.mtanav.model.MtanavLocale
import tz.mtanav.model.MtanavStrings
import tz.mtanav.model.ProductVariantDto
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
import tz.mtanav.ui.components.AppThumbnail
import tz.mtanav.ui.components.MtanavIcons
import tz.mtanav.ui.map.LocationNavigator
import tz.mtanav.util.FormattingUtils

private fun getProductFallbackIcon(productName: String): String {
    val name = productName.lowercase()
    return when {
        name.contains("spoon") -> "🥄"
        name.contains("rice") -> "🍚"
        name.contains("charger") -> "🔌"
        name.contains("phone") -> "📱"
        name.contains("shoe") -> "👟"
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
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current
    val coroutineScope = rememberCoroutineScope()
    var allProducts by remember { mutableStateOf<List<BusinessProductDto>>(emptyList()) }
    var allServices by remember { mutableStateOf<List<BusinessServiceDto>>(emptyList()) }
    var businessInfo by remember { mutableStateOf<BusinessDto?>(null) }
    var shopPhone by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var showAllProducts by remember { mutableStateOf(false) }

    LaunchedEffect(businessId) {
        isLoading = true
        allProducts = repository.getBusinessProducts(businessId)
        allServices = repository.getBusinessServices(businessId)
        val fetched = repository.getBusiness(businessId)
            ?: repository.getMyBusinesses().firstOrNull { it.id == businessId }
        businessInfo = fetched
        shopPhone = fetched?.phone?.takeIf { it.isNotBlank() }
            ?: repository.getBusinessPhone(businessId).orEmpty()
        repository.trackBusinessEvent(businessId, "VIEW")
        isLoading = false
    }

    val displayedProducts = if (selectedProductId != null && !showAllProducts) {
        val filtered = allProducts.filter { it.productId == selectedProductId }
        if (filtered.isNotEmpty()) filtered else allProducts
    } else {
        allProducts
    }

    val displayedServices = if (selectedServiceId != null && !showAllProducts) {
        val filtered = allServices.filter { it.serviceId == selectedServiceId }
        if (filtered.isNotEmpty()) filtered else allServices
    } else {
        allServices
    }

    val shopName = businessInfo?.name?.takeIf { it.isNotBlank() }
        ?: allProducts.firstOrNull()?.businessName?.takeIf { it.isNotBlank() }
        ?: allServices.firstOrNull()?.businessName?.takeIf { it.isNotBlank() }
        ?: if (isLoading) "Loading shop..." else "Shop #$businessId"
    val shopAddress = businessInfo?.let {
        listOfNotNull(it.address.takeIf { a -> a.isNotBlank() }, it.city.takeIf { c -> c.isNotBlank() }).joinToString(", ")
    }.orEmpty()
    val shopBuilding = businessInfo?.let {
        listOfNotNull(it.buildingName?.takeIf { b -> b.isNotBlank() }, it.floor?.takeIf { f -> f.isNotBlank() }?.let { f -> "Floor $f" }, it.shopNumber?.takeIf { s -> s.isNotBlank() }?.let { s -> "Shop $s" }).joinToString(", ")
    }.orEmpty()
    val rating = businessInfo?.rating ?: 0.0
    val reviewCount = businessInfo?.reviewCount ?: 0
    val isVerified = businessInfo?.verificationStatus == "VERIFIED"
    val supportsDelivery = businessInfo?.supportsDelivery ?: false
    val supportsPickup = businessInfo?.supportsPickup ?: true

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        val isDesktop = maxWidth >= 1024.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // TOP STOREFRONT NAVIGATION BAR
            Surface(
                color = PrimaryDark,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClicked) {
                        Icon(MtanavIcons.ArrowBack, contentDescription = "Back", tint = SurfaceWhite)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = shopName,
                                fontSize = if (isDesktop) 20.sp else 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = SurfaceWhite
                            )
                            if (isVerified) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Action
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(MtanavIcons.CheckCircle, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(11.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = MtanavStrings.verifiedBadge(language),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SurfaceWhite
                                        )
                                    }
                                }
                            }
                        }
                        if (shopAddress.isNotBlank() || shopBuilding.isNotBlank()) {
                            val locText = if (shopBuilding.isNotBlank() && shopAddress.isNotBlank()) {
                                "$shopAddress ($shopBuilding)"
                            } else shopAddress.ifBlank { shopBuilding }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(MtanavIcons.LocationOn, contentDescription = null, tint = SurfaceWhite.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = locText,
                                    fontSize = 11.sp,
                                    color = SurfaceWhite.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    // Rating Badge
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = HighlightGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, HighlightGold.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(MtanavIcons.Star, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("$rating ($reviewCount)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                        }
                    }
                }
            }

            if (isDesktop) {
                // DESKTOP TWO-COLUMN LAYOUT (65% Left Catalogue, 35% Right Sticky Shop Info & Actions)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // LEFT COLUMN: Product & Wholesale Catalogue
                    Column(
                        modifier = Modifier
                            .weight(0.65f)
                            .fillMaxHeight()
                    ) {
                        CatalogueHeader(
                            selectedProductId = selectedProductId,
                            selectedServiceId = selectedServiceId,
                            showAllProducts = showAllProducts,
                            onShowAllClicked = { showAllProducts = true }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Render Services if available
                            if (displayedServices.isNotEmpty()) {
                                item {
                                    Text("SERVICES OFFERED", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 1.sp)
                                }
                                items(displayedServices) { service ->
                                    ServiceCard(
                                        service = service,
                                        shopName = shopName,
                                        shopPhone = shopPhone,
                                        locationNavigator = locationNavigator
                                    )
                                }
                            }

                            // Render Products with wholesale & retail variants
                            if (displayedProducts.isNotEmpty()) {
                                item {
                                    Text("PRODUCTS & WHOLESALE BULK PACKS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 1.sp)
                                }
                                items(displayedProducts) { product ->
                                    ProductWholesaleCard(
                                        product = product,
                                        isFeatured = selectedProductId == product.productId,
                                        isDesktop = true,
                                        onProductSelected = onProductSelected
                                    )
                                }
                            }
                        }
                    }

                    // RIGHT COLUMN: Sticky Shop Trust & Action Card
                    Column(
                        modifier = Modifier
                            .weight(0.35f)
                            .fillMaxHeight()
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text("SHOP INFORMATION", fontSize = 13.sp, fontWeight = FontWeight.Black, color = PrimaryDark, letterSpacing = 1.sp)
                                Spacer(modifier = Modifier.height(12.dp))

                                // Shop Front Photo Banner (real image with object-cover, clean icon fallback if none)
                                val storefrontPhotoUrl = businessInfo?.imageUrls?.firstOrNull { it.isNotBlank() }
                                    ?: businessInfo?.logoUrl?.takeIf { it.isNotBlank() }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(PrimaryLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    tz.mtanav.ui.components.AppImage(
                                        imageUrl = storefrontPhotoUrl,
                                        fallbackIcon = "shop",
                                        categoryType = "BUSINESS",
                                        contentDescription = shopName,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Column {
                                    Text(shopName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text(shopAddress, fontSize = 12.sp, color = TextSecondary)
                                    Text(shopBuilding, fontSize = 11.sp, color = PrimaryDark)
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider(color = Border)
                                Spacer(modifier = Modifier.height(12.dp))

                                Text("FULFILLMENT & DELIVERY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (supportsDelivery) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Action.copy(alpha = 0.12f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Icon(MtanavIcons.LocalShipping, contentDescription = null, tint = Action, modifier = Modifier.size(13.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (language == AppLanguage.SW) "Usafirishaji" else "Delivery", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Action)
                                            }
                                        }
                                    }
                                    if (supportsPickup) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Primary.copy(alpha = 0.12f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Icon(MtanavIcons.Store, contentDescription = null, tint = Primary, modifier = Modifier.size(13.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (language == AppLanguage.SW) "Kuchukua Dukani" else "Store Pickup", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Primary)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))
                                Text("DIRECT CONTACT ACTIONS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                Spacer(modifier = Modifier.height(8.dp))

                                // Contact Actions Column for Desktop
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    businessInfo?.websiteUrl?.ifBlank { null }?.let { webUrl ->
                                        Button(
                                            onClick = { locationNavigator.openWebsite(webUrl) },
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = tz.mtanav.ui.components.MtanavIcons.Language,
                                                    contentDescription = null,
                                                    tint = SurfaceWhite,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("VISIT WEBSITE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = { if (shopPhone.isNotBlank()) locationNavigator.openPhoneCall(shopPhone) },
                                        enabled = shopPhone.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(MtanavIcons.Phone, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (shopPhone.isNotBlank()) "${MtanavStrings.call(language)} ($shopPhone)" else MtanavStrings.call(language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (shopPhone.isNotBlank()) {
                                                coroutineScope.launch { repository.trackBusinessEvent(businessId, "WHATSAPP_LEAD") }
                                                val activeItemName = displayedProducts.firstOrNull()?.productName
                                                    ?: displayedServices.firstOrNull()?.serviceName
                                                val msg = MtanavStrings.whatsappInquiryMessage(shopName, activeItemName, language)
                                                locationNavigator.openWhatsApp(shopPhone, msg)
                                            }
                                        },
                                        enabled = shopPhone.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = MtanavIcons.Chat,
                                                contentDescription = null,
                                                tint = SurfaceWhite,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("CHAT ON WHATSAPP", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            locationNavigator.launchGoogleMapsNavigation(
                                                latitude = businessInfo?.latitude,
                                                longitude = businessInfo?.longitude,
                                                businessName = shopName,
                                                area = shopAddress
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = HighlightGold),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(MtanavIcons.Navigation, contentDescription = null, tint = PrimaryDeepBlue, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(MtanavStrings.navigateToShop(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                                        }
                                    }

                                    Button(
                                        onClick = { onMessageShopOwnerClicked(businessId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(MtanavIcons.Email, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (language == AppLanguage.SW) "Ujumbe Ndani ya App" else "IN-APP MESSAGE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // MOBILE LAYOUT (< 1024.dp) WITH STICKY FIXED BOTTOM CONTACT BAR
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 16.dp, start = 12.dp, end = 12.dp, bottom = 90.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            CatalogueHeader(
                                selectedProductId = selectedProductId,
                                selectedServiceId = selectedServiceId,
                                showAllProducts = showAllProducts,
                                onShowAllClicked = { showAllProducts = true }
                            )
                        }

                        // Display Services
                        if (displayedServices.isNotEmpty()) {
                            item {
                                Text("SERVICES OFFERED", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 1.sp)
                            }
                            items(displayedServices) { service ->
                                ServiceCard(
                                    service = service,
                                    shopName = shopName,
                                    shopPhone = shopPhone,
                                    locationNavigator = locationNavigator
                                )
                            }
                        }

                        // Display Products with Featured first, then secondary accordion
                        if (displayedProducts.isNotEmpty()) {
                            item {
                                Text("PRODUCTS & WHOLESALE VARIANTS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 1.sp)
                            }
                            items(displayedProducts) { product ->
                                ProductWholesaleCard(
                                    product = product,
                                    isFeatured = selectedProductId == product.productId || product == displayedProducts.first(),
                                    isDesktop = false,
                                    onProductSelected = onProductSelected
                                )
                            }
                        }
                    }

                    // FIXED BOTTOM ACTION BAR (4 Clear Action Buttons)
                    Surface(
                        color = SurfaceWhite,
                        shadowElevation = 16.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // 1. CALL
                            Button(
                                onClick = { if (shopPhone.isNotBlank()) locationNavigator.openPhoneCall(shopPhone) },
                                enabled = shopPhone.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 10.dp, horizontal = 2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(MtanavIcons.Phone, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(MtanavStrings.call(language), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // 2. WHATSAPP
                            Button(
                                onClick = {
                                    if (shopPhone.isNotBlank()) {
                                        coroutineScope.launch { repository.trackBusinessEvent(businessId, "WHATSAPP_LEAD") }
                                        val activeItemName = displayedProducts.firstOrNull()?.productName
                                            ?: displayedServices.firstOrNull()?.serviceName
                                        val msg = MtanavStrings.whatsappInquiryMessage(shopName, activeItemName, language)
                                        locationNavigator.openWhatsApp(shopPhone, msg)
                                    }
                                },
                                enabled = shopPhone.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 10.dp, horizontal = 2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = MtanavIcons.Chat,
                                        contentDescription = null,
                                        tint = SurfaceWhite,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("WA", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // 3. NAVIGATE
                            Button(
                                onClick = {
                                    locationNavigator.launchGoogleMapsNavigation(
                                        latitude = businessInfo?.latitude,
                                        longitude = businessInfo?.longitude,
                                        businessName = shopName,
                                        area = shopAddress
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = HighlightGold),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 10.dp, horizontal = 2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(MtanavIcons.Navigation, contentDescription = null, tint = PrimaryDeepBlue, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("MAP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                                }
                            }

                            // 4. MESSAGE
                            Button(
                                onClick = { onMessageShopOwnerClicked(businessId) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 10.dp, horizontal = 2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(MtanavIcons.Email, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("MSG", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // 5. WEBSITE (IF AVAILABLE)
                            businessInfo?.websiteUrl?.ifBlank { null }?.let { webUrl ->
                                Button(
                                    onClick = { locationNavigator.openWebsite(webUrl) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 2.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(MtanavIcons.Language, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("WEB", fontSize = 10.sp, fontWeight = FontWeight.Bold)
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

@Composable
private fun CatalogueHeader(
    selectedProductId: Long?,
    selectedServiceId: Long?,
    showAllProducts: Boolean,
    onShowAllClicked: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val label = when {
            selectedProductId != null && !showAllProducts -> "SELECTED PRODUCT & VARIANTS"
            selectedServiceId != null && !showAllProducts -> "SELECTED SERVICE DETAILS"
            else -> "FULL SHOP CATALOGUE"
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            color = PrimaryDark,
            letterSpacing = 1.sp
        )

        if ((selectedProductId != null || selectedServiceId != null) && !showAllProducts) {
            Button(
                onClick = onShowAllClicked,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryLight),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("VIEW ALL SHOP ITEMS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PrimaryDark)
            }
        }
    }
}

@Composable
private fun ServiceCard(
    service: BusinessServiceDto,
    shopName: String,
    shopPhone: String,
    locationNavigator: LocationNavigator
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                AppThumbnail(
                    imageUrl = service.imageUrl ?: service.serviceIcon,
                    fallbackIcon = "",
                    categoryType = "SERVICE",
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(service.serviceName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    service.serviceDescription?.let { Text(it, fontSize = 11.sp, color = TextSecondary) }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Duration: ${service.durationMinutes} mins", fontSize = 11.sp, color = Action)
                        if (service.isNegotiable) {
                            Surface(shape = RoundedCornerShape(4.dp), color = HighlightGold.copy(alpha = 0.2f)) {
                                Text(
                                    text = "Maelewano",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Warning,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(FormattingUtils.formatTsh(service.price), fontSize = 15.sp, fontWeight = FontWeight.Black, color = Action)
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        if (shopPhone.isNotBlank()) {
                            val msg = if (service.isNegotiable) {
                                "Hello $shopName, I would like to make an offer for service: ${service.serviceName} (${FormattingUtils.formatTsh(service.price)}) via MTANAV."
                            } else {
                                "Hello $shopName, I would like to book service: ${service.serviceName} (${FormattingUtils.formatTsh(service.price)}) via MTANAV."
                            }
                            locationNavigator.openWhatsApp(shopPhone, msg)
                        }
                    },
                    enabled = shopPhone.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (service.isNegotiable) HighlightGold.copy(alpha = 0.24f) else Action.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (service.isNegotiable) MtanavStrings.makeOfferWhatsApp() else MtanavStrings.bookNow(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (service.isNegotiable) Warning else Action
                    )
                }
            }
        }
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
private fun ProductWholesaleCard(
    product: BusinessProductDto,
    isFeatured: Boolean,
    isDesktop: Boolean,
    onProductSelected: (BusinessProductDto) -> Unit
) {
    val fallbackIcon = getProductFallbackIcon(product.productName)
    val basePrice = product.salePrice?.takeIf { it > 0.0 && it < product.price } ?: product.price
    val prodImageUrl = product.imageUrl?.takeIf { it.isNotBlank() }
        ?: product.imageUrls.firstOrNull { it.isNotBlank() }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onProductSelected(product) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isFeatured) 4.dp else 2.dp),
        border = if (isFeatured) BorderStroke(1.5.dp, Primary.copy(alpha = 0.4f)) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Main Product Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                AppThumbnail(
                    imageUrl = prodImageUrl,
                    fallbackIcon = fallbackIcon,
                    categoryType = "PRODUCT",
                    contentDescription = product.productName,
                    modifier = Modifier.size(if (isFeatured) 72.dp else 60.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = product.productName,
                            fontSize = if (isFeatured) 18.sp else 16.sp,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (product.availabilityStatus == "IN_STOCK") Action.copy(alpha = 0.15f) else Accent.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (product.availabilityStatus == "IN_STOCK") "In Stock" else "Available",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (product.availabilityStatus == "IN_STOCK") Action else PrimaryDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    product.productDescription?.let { desc ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = desc,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            maxLines = 2
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "From ${FormattingUtils.formatTsh(basePrice)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Action
                            )
                            if (product.isNegotiable) {
                                Surface(shape = RoundedCornerShape(4.dp), color = HighlightGold.copy(alpha = 0.2f)) {
                                    Text(
                                        text = "Negotiable (Maelewano)",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Warning,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onProductSelected(product) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (product.isNegotiable) HighlightGold else Primary
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (product.isNegotiable) "Make Offer" else MtanavStrings.orderNow(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = if (product.isNegotiable) AuthPrimaryGreen else SurfaceWhite
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = MtanavIcons.ArrowForward,
                                    contentDescription = null,
                                    tint = if (product.isNegotiable) AuthPrimaryGreen else SurfaceWhite,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
