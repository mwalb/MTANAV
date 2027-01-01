package tz.mtanav.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import tz.mtanav.model.*
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
import tz.mtanav.ui.components.AnimatedScaleButton
import tz.mtanav.ui.components.AnimatedScaleOutlinedButton
import tz.mtanav.ui.components.AppImage
import tz.mtanav.ui.components.CompactAnimatedTextField
import tz.mtanav.ui.components.CompactCoverPhotoCard
import tz.mtanav.ui.components.LanguageTogglePill
import tz.mtanav.ui.components.MtanavIcons
import tz.mtanav.ui.components.PhotoUploadField
import tz.mtanav.ui.components.TanzaniaDistrictFormDropdown
import tz.mtanav.ui.components.TanzaniaRegionFormDropdown
import tz.mtanav.ui.components.rememberPhotoPicker
import tz.mtanav.ui.map.LocationNavigator
import tz.mtanav.util.FormattingUtils
import tz.mtanav.util.ProductSpecsHelper

private val OwnerWhatsAppGreen = Color(0xFF25D366)

enum class OwnerSection {
    Home,
    ProductsAndServices,
    OrdersAndBookings,
    Messages,
    GrowAndJobs,
    ShopProfileAndSettings
}

enum class GrowSubTab {
    Promotions,
    LocalJobs
}

enum class ShopProfileSubTab {
    Profile,
    Verification,
    Payments,
    Settings
}

private fun ownerSectionLabel(section: OwnerSection, lang: AppLanguage): String = when (section) {
    OwnerSection.Home -> MtanavStrings.ownerTabHome(lang)
    OwnerSection.ProductsAndServices -> MtanavStrings.ownerTabProducts(lang)
    OwnerSection.OrdersAndBookings -> MtanavStrings.tabOrdersBookings(lang)
    OwnerSection.Messages -> MtanavStrings.tabMessages(lang)
    OwnerSection.GrowAndJobs -> MtanavStrings.ownerTabGrowAndJobs(lang)
    OwnerSection.ShopProfileAndSettings -> MtanavStrings.ownerTabShopProfile(lang)
}

private fun ownerSectionIcon(section: OwnerSection): ImageVector = when (section) {
    OwnerSection.Home -> MtanavIcons.Storefront
    OwnerSection.ProductsAndServices -> MtanavIcons.ShoppingBag
    OwnerSection.OrdersAndBookings -> MtanavIcons.ShoppingCart
    OwnerSection.Messages -> MtanavIcons.Chat
    OwnerSection.GrowAndJobs -> MtanavIcons.LocalOffer
    OwnerSection.ShopProfileAndSettings -> MtanavIcons.Settings
}

private fun buildShopPublicLink(business: BusinessDto?): String {
    val id = business?.id ?: 1L
    return "https://mtanav.co.tz/shop/$id"
}

private fun buildWhatsAppDirectLink(rawPhone: String?): String {
    val normalized = MtanavStrings.normalizeTzPhone(rawPhone ?: "+255711000001")
    val digits = normalized.filter { it.isDigit() }
    return "https://wa.me/$digits"
}

@Composable
fun OwnerPortalScreen(
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    initialSection: OwnerSection = OwnerSection.Home,
    targetConversationId: Long? = null,
    onNavigateToPublicMap: () -> Unit,
    onOpenPublicShop: ((Long) -> Unit)? = null,
    onLogoutClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current

    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    var activeGrowSubTab by remember { mutableStateOf(GrowSubTab.Promotions) }
    var activeShopSubTab by remember { mutableStateOf(ShopProfileSubTab.Profile) }

    var openAddProductRequestToken by remember { mutableStateOf(0) }
    var hasSharedShopOnWhatsApp by remember { mutableStateOf(false) }
    var showChecklistForSession by remember { mutableStateOf(false) }

    var myBusinesses by remember { mutableStateOf<List<BusinessDto>>(emptyList()) }
    var selectedBusiness by remember { mutableStateOf<BusinessDto?>(null) }
    var photoUsage by remember { mutableStateOf<PhotoUsageDto?>(null) }
    var orders by remember { mutableStateOf<List<OrderDto>>(emptyList()) }
    var bookings by remember { mutableStateOf<List<BookingDto>>(emptyList()) }
    var products by remember { mutableStateOf<List<BusinessProductDto>>(emptyList()) }
    var services by remember { mutableStateOf<List<BusinessServiceDto>>(emptyList()) }
    var conversations by remember { mutableStateOf<List<ConversationDto>>(emptyList()) }
    var promotions by remember { mutableStateOf<List<PromotionDto>>(emptyList()) }

    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Storefront preview state
    var showStorefrontPreview by remember { mutableStateOf(false) }
    var previewViewportIsMobile by remember { mutableStateOf(false) }
    var previewSelectedProduct by remember { mutableStateOf<BusinessProductDto?>(null) }
    var isPublishingShop by remember { mutableStateOf(false) }
    var showMobileOverflowMenu by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    fun loadOwnerData() {
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val bizList = repository.getMyBusinesses()
                myBusinesses = bizList
                val currentBiz = bizList.firstOrNull()
                selectedBusiness = currentBiz

                if (currentBiz != null) {
                    photoUsage = repository.getPhotoUsage(currentBiz.id)
                    orders = repository.getOwnerOrders(currentBiz.id)
                    bookings = repository.getOwnerBookings(currentBiz.id)
                    products = repository.getBusinessProducts(currentBiz.id, includeDrafts = true)
                    services = repository.getBusinessServices(currentBiz.id)
                    conversations = repository.getConversations()
                    if (products.isEmpty() && services.isEmpty()) {
                        showChecklistForSession = true
                    }
                    try {
                        promotions = repository.getOwnerPromotions()
                    } catch (_: Exception) {
                        promotions = emptyList()
                    }
                }
            } catch (_: Exception) {
                errorMessage = if (language == AppLanguage.SW) {
                    "Imeshindwa kupakia taarifa za duka lako."
                } else {
                    "Failed to load your shop data."
                }
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadOwnerData()
    }

    val unreadMessagesCount = conversations.sumOf { it.unreadCount.toInt() }
    val pendingOrdersCount = orders.count { it.orderStatus == "PENDING" || it.orderStatus == "PROCESSING" }
    val pendingBookingsCount = bookings.count { it.bookingStatus == "PENDING" || it.bookingStatus == "UPCOMING" || it.bookingStatus == "CONFIRMED" }
    val stockAlertsCount = products.count { it.availableQuantity <= 5 || it.availabilityStatus == "OUT_OF_STOCK" }

    fun shareShopViaWhatsApp() {
        val shopLink = buildShopPublicLink(selectedBusiness)
        val shareText = MtanavStrings.shopWhatsAppShareMessage(
            shopLink = shopLink,
            shopName = selectedBusiness?.name ?: "",
            lang = language
        )
        locationNavigator.openWhatsApp("", shareText)
        hasSharedShopOnWhatsApp = true
        message = if (language == AppLanguage.SW) {
            "Inafungua WhatsApp kushiriki duka lako!"
        } else {
            "Opening WhatsApp to share your shop!"
        }
    }

    fun triggerAddProductOrService() {
        activeSection = OwnerSection.ProductsAndServices
        openAddProductRequestToken += 1
        message = null
    }

    fun triggerPreviewShop() {
        val biz = selectedBusiness
        if (biz != null) {
            previewSelectedProduct = null
            showStorefrontPreview = true
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        val isDesktop = maxWidth >= 840.dp

        if (isDesktop) {
            Row(modifier = Modifier.fillMaxSize()) {
                OwnerSidebar(
                    activeSection = activeSection,
                    business = selectedBusiness,
                    language = language,
                    onLanguageChange = { MtanavLocale.current = it },
                    unreadMessagesCount = unreadMessagesCount,
                    pendingOrdersCount = pendingOrdersCount,
                    pendingBookingsCount = pendingBookingsCount,
                    stockAlertsCount = stockAlertsCount,
                    onSectionSelected = {
                        activeSection = it
                        message = null
                    },
                    onNavigateToPublicMap = onNavigateToPublicMap,
                    onLogoutClicked = onLogoutClicked,
                    modifier = Modifier.width(264.dp)
                )

                VerticalDivider(color = Border, modifier = Modifier.fillMaxHeight().width(1.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(AppBackground)
                ) {
                    // Desktop Top Header Bar
                    Surface(
                        color = SurfaceWhite,
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ownerSectionLabel(activeSection, language),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = AuthPrimaryGreen
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    selectedBusiness?.name?.let {
                                        Text(text = it, fontSize = 12.sp, color = TextSecondary)
                                    }
                                    selectedBusiness?.let { biz ->
                                        val isLive = biz.isPublished
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isLive) SuccessGreen.copy(alpha = 0.14f) else Color(0xFFFEF3C7),
                                            border = BorderStroke(1.dp, if (isLive) SuccessGreen.copy(alpha = 0.35f) else BrandGold)
                                        ) {
                                            Text(
                                                text = if (isLive) {
                                                    if (language == AppLanguage.SW) "HEWANI (LIVE)" else "LIVE"
                                                } else {
                                                    if (language == AppLanguage.SW) "RASIMU — Imefichwa" else "DRAFT — Hidden from map"
                                                },
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Black,
                                                color = if (isLive) SuccessGreen else Color(0xFF92400E),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 48.dp)
                            ) {
                                AnimatedScaleOutlinedButton(
                                    onClick = { triggerPreviewShop() },
                                    shape = RoundedCornerShape(10.dp),
                                    borderColor = AuthPrimaryGreen,
                                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = MtanavIcons.Storefront,
                                        contentDescription = null,
                                        tint = AuthPrimaryGreen,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = MtanavStrings.previewShop(language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AuthPrimaryGreen
                                    )
                                }
                            }
                        }
                    }

                    // Desktop Main Scrollable Body
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OwnerStatusBanners(
                            message = message,
                            errorMessage = errorMessage,
                            onDismissMessage = { message = null }
                        )

                        RenderOwnerSectionContent(
                            activeSection = activeSection,
                            activeGrowSubTab = activeGrowSubTab,
                            onGrowSubTabChange = { activeGrowSubTab = it },
                            activeShopSubTab = activeShopSubTab,
                            onShopSubTabChange = { activeShopSubTab = it },
                            selectedBusiness = selectedBusiness,
                            photoUsage = photoUsage,
                            orders = orders,
                            bookings = bookings,
                            products = products,
                            services = services,
                            promotions = promotions,
                            unreadMessagesCount = unreadMessagesCount,
                            pendingOrdersCount = pendingOrdersCount,
                            pendingBookingsCount = pendingBookingsCount,
                            openAddProductRequestToken = openAddProductRequestToken,
                            hasSharedShopOnWhatsApp = hasSharedShopOnWhatsApp,
                            showChecklistForSession = showChecklistForSession,
                            language = language,
                            repository = repository,
                            locationNavigator = locationNavigator,
                            targetConversationId = targetConversationId,
                            onSectionChange = {
                                activeSection = it
                                message = null
                            },
                            onOpenShopSubTab = { subTab ->
                                activeShopSubTab = subTab
                                activeSection = OwnerSection.ShopProfileAndSettings
                                message = null
                            },
                            onAddProductRequested = { triggerAddProductOrService() },
                            onShareShopWhatsApp = { shareShopViaWhatsApp() },
                            onPreviewShop = { triggerPreviewShop() },
                            onRefreshData = { loadOwnerData() },
                            onMessageChanged = { msg -> message = msg },
                            onLogoutClicked = onLogoutClicked
                        )

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        } else {
            // =====================================================
            // MOBILE-FIRST LAYOUT: Dark Green Header + 4-Tab Bottom Bar
            // =====================================================
            Column(modifier = Modifier.fillMaxSize()) {
                // Mobile Dark Green Branded Top Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(AuthPrimaryGreen, PrimaryBlue)
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = MtanavStrings.myShopHeader(language),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = HighlightGold,
                                    letterSpacing = 1.sp
                                )
                                if (selectedBusiness?.verificationStatus?.equals("VERIFIED", ignoreCase = true) == true) {
                                    Icon(
                                        imageVector = MtanavIcons.Verified,
                                        contentDescription = null,
                                        tint = HighlightGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                selectedBusiness?.let { biz ->
                                    if (!biz.isPublished) {
                                        Surface(shape = RoundedCornerShape(999.dp), color = BrandGold) {
                                            Text(
                                                text = "DRAFT",
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Black,
                                                color = PrimaryDark,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = selectedBusiness?.name ?: ownerSectionLabel(activeSection, language),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SurfaceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SurfaceWhite.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, HighlightGold.copy(alpha = 0.8f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { triggerPreviewShop() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(MtanavIcons.Storefront, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (language == AppLanguage.SW) "Hakiki" else "Preview",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SurfaceWhite
                                    )
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { showMobileOverflowMenu = true },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box {
                                        Icon(
                                            imageVector = MtanavIcons.Menu,
                                            contentDescription = "More Menu",
                                            tint = SurfaceWhite,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        if (unreadMessagesCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .align(Alignment.TopEnd)
                                                    .clip(CircleShape)
                                                    .background(HighlightGold)
                                            )
                                        }
                                    }
                                }

                                DropdownMenu(
                                    expanded = showMobileOverflowMenu,
                                    onDismissRequest = { showMobileOverflowMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = MtanavStrings.tabMessages(language),
                                                    fontWeight = if (activeSection == OwnerSection.Messages) FontWeight.Bold else FontWeight.Medium
                                                )
                                                if (unreadMessagesCount > 0) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Surface(shape = CircleShape, color = AuthPrimaryGreen) {
                                                        Text(
                                                            text = "$unreadMessagesCount",
                                                            color = SurfaceWhite,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(MtanavIcons.Chat, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showMobileOverflowMenu = false
                                            activeSection = OwnerSection.Messages
                                            message = null
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = MtanavStrings.ownerTabGrowAndJobs(language),
                                                fontWeight = if (activeSection == OwnerSection.GrowAndJobs) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(MtanavIcons.LocalOffer, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showMobileOverflowMenu = false
                                            activeSection = OwnerSection.GrowAndJobs
                                            message = null
                                        }
                                    )
                                    HorizontalDivider(color = Border)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = MtanavStrings.backToMapWithArrow(language),
                                                fontWeight = FontWeight.Bold,
                                                color = AuthPrimaryGreen
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(MtanavIcons.Map, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showMobileOverflowMenu = false
                                            onNavigateToPublicMap()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (language == AppLanguage.SW) "Ondoka" else "Sign Out",
                                                color = ErrorRed,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(MtanavIcons.ExitToApp, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showMobileOverflowMenu = false
                                            onLogoutClicked()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Mobile Scrollable Content Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OwnerStatusBanners(
                        message = message,
                        errorMessage = errorMessage,
                        onDismissMessage = { message = null }
                    )

                    RenderOwnerSectionContent(
                        activeSection = activeSection,
                        activeGrowSubTab = activeGrowSubTab,
                        onGrowSubTabChange = { activeGrowSubTab = it },
                        activeShopSubTab = activeShopSubTab,
                        onShopSubTabChange = { activeShopSubTab = it },
                        selectedBusiness = selectedBusiness,
                        photoUsage = photoUsage,
                        orders = orders,
                        bookings = bookings,
                        products = products,
                        services = services,
                        promotions = promotions,
                        unreadMessagesCount = unreadMessagesCount,
                        pendingOrdersCount = pendingOrdersCount,
                        pendingBookingsCount = pendingBookingsCount,
                        openAddProductRequestToken = openAddProductRequestToken,
                        hasSharedShopOnWhatsApp = hasSharedShopOnWhatsApp,
                        showChecklistForSession = showChecklistForSession,
                        language = language,
                        repository = repository,
                        locationNavigator = locationNavigator,
                        targetConversationId = targetConversationId,
                        onSectionChange = {
                            activeSection = it
                            message = null
                        },
                        onOpenShopSubTab = { subTab ->
                            activeShopSubTab = subTab
                            activeSection = OwnerSection.ShopProfileAndSettings
                            message = null
                        },
                        onAddProductRequested = { triggerAddProductOrService() },
                        onShareShopWhatsApp = { shareShopViaWhatsApp() },
                        onPreviewShop = { triggerPreviewShop() },
                        onRefreshData = { loadOwnerData() },
                        onMessageChanged = { msg -> message = msg },
                        onLogoutClicked = onLogoutClicked
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Mobile 4-Tab Bottom Navigation Bar: Home | Products | Orders | Shop
                OwnerMobileBottomBar(
                    activeSection = activeSection,
                    pendingCount = pendingOrdersCount + pendingBookingsCount,
                    language = language,
                    onSelect = { section ->
                        activeSection = section
                        message = null
                    }
                )
            }
        }

        // FULL-SCREEN CUSTOMER PREVIEW MODE WITH STICKY GOLD BANNER
        if (showStorefrontPreview && selectedBusiness != null) {
            val previewBiz = selectedBusiness!!
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F1F1A))
                    .zIndex(100f)
            ) {
                val canToggleViewport = maxWidth >= 700.dp
                Column(modifier = Modifier.fillMaxSize()) {
                    // Sticky Gold Preview Banner
                    Surface(
                        color = BrandGold,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = PrimaryDark
                                    ) {
                                        Icon(
                                            imageVector = MtanavIcons.Storefront,
                                            contentDescription = null,
                                            tint = BrandGold,
                                            modifier = Modifier.padding(5.dp).size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = "PREVIEW MODE — This is how customers see your shop",
                                        color = PrimaryDark,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (canToggleViewport) 13.sp else 11.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Mobile | Desktop Segmented Viewport Toggle
                                    if (canToggleViewport) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = PrimaryDark.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, PrimaryDark.copy(alpha = 0.35f))
                                        ) {
                                            Row(modifier = Modifier.padding(2.dp)) {
                                                listOf(true to "Mobile", false to "Desktop").forEach { (isMob, label) ->
                                                    val active = previewViewportIsMobile == isMob
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (active) PrimaryDark else Color.Transparent,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { previewViewportIsMobile = isMob }
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isMob) MtanavIcons.SmartphoneOutline else MtanavIcons.DesktopOutline,
                                                                contentDescription = null,
                                                                tint = if (active) BrandGold else PrimaryDark,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = label,
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (active) Color.White else PrimaryDark
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // ← Back to Edit
                                    AnimatedScaleOutlinedButton(
                                        onClick = {
                                            previewSelectedProduct = null
                                            showStorefrontPreview = false
                                        },
                                        borderColor = PrimaryDark,
                                        containerColor = Color.White,
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 5.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text(
                                            text = "← Back to Edit",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryDark
                                        )
                                    }

                                    // Publish Shop (shown when shop is currently in Draft)
                                    if (!previewBiz.isPublished) {
                                        AnimatedScaleButton(
                                            onClick = {
                                                if (!isPublishingShop) {
                                                    isPublishingShop = true
                                                    coroutineScope.launch {
                                                        try {
                                                            val published = repository.setBusinessPublished(previewBiz.id, previewBiz, true)
                                                            selectedBusiness = published
                                                            message = if (language == AppLanguage.SW) {
                                                                "Duka lako sasa lipo hewani kwenye ramani ya CAMPNAV!"
                                                            } else {
                                                                "Your shop is now published and live on the CAMPNAV map!"
                                                            }
                                                            loadOwnerData()
                                                        } catch (_: Throwable) {
                                                            errorMessage = "Could not publish shop right now."
                                                        } finally {
                                                            isPublishingShop = false
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = !isPublishingShop,
                                            containerColor = AuthPrimaryGreen,
                                            shape = RoundedCornerShape(9.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Text(
                                                text = if (isPublishingShop) "Publishing..." else "Publish Shop",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Storefront Preview Stage
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (previewViewportIsMobile && canToggleViewport) 16.dp else 0.dp,
                                vertical = if (previewViewportIsMobile && canToggleViewport) 16.dp else 0.dp
                            ),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val useMobileFrame = previewViewportIsMobile && canToggleViewport
                        Surface(
                            modifier = if (useMobileFrame) {
                                Modifier.width(390.dp).fillMaxHeight()
                            } else {
                                Modifier.fillMaxSize()
                            },
                            shape = RoundedCornerShape(if (useMobileFrame) 24.dp else 0.dp),
                            border = if (useMobileFrame) BorderStroke(4.dp, Color(0xFF2B3D36)) else null,
                            shadowElevation = if (useMobileFrame) 18.dp else 0.dp,
                            color = AppBackground
                        ) {
                            val activePreviewProd = previewSelectedProduct
                            if (activePreviewProd != null) {
                                ProductDetailsScreen(
                                    product = activePreviewProd,
                                    locationNavigator = locationNavigator,
                                    repository = repository,
                                    onBackClicked = { previewSelectedProduct = null },
                                    onAddToCartClicked = {
                                        message = "Preview mode: customers can add ${activePreviewProd.productName} to cart here."
                                    },
                                    onMessageShopClicked = { _, _ -> }
                                )
                            } else {
                                ShopProductsScreen(
                                    businessId = previewBiz.id,
                                    repository = repository,
                                    locationNavigator = locationNavigator,
                                    isOwnerPreview = true,
                                    onBackClicked = {
                                        previewSelectedProduct = null
                                        showStorefrontPreview = false
                                    },
                                    onProductSelected = { clickedProd ->
                                        previewSelectedProduct = clickedProd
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

@Composable
private fun OwnerStatusBanners(
    message: String?,
    errorMessage: String?,
    onDismissMessage: () -> Unit
) {
    message?.let { msg ->
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SuccessGreen.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(msg, color = SuccessGreen, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismissMessage, modifier = Modifier.size(22.dp)) {
                    Icon(MtanavIcons.Close, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                }
            }
        }
    }

    errorMessage?.let { err ->
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = ErrorRed.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(err, color = ErrorRed, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun OwnerMobileBottomBar(
    activeSection: OwnerSection,
    pendingCount: Int,
    language: AppLanguage,
    onSelect: (OwnerSection) -> Unit
) {
    val navItems = listOf(
        Triple(OwnerSection.Home, MtanavStrings.ownerTabHome(language), MtanavIcons.Storefront),
        Triple(OwnerSection.ProductsAndServices, MtanavStrings.ownerTabProductsShort(language), MtanavIcons.ShoppingBag),
        Triple(OwnerSection.OrdersAndBookings, MtanavStrings.ownerTabOrdersShort(language), MtanavIcons.ShoppingCart),
        Triple(OwnerSection.ShopProfileAndSettings, MtanavStrings.ownerTabShopShort(language), MtanavIcons.Settings)
    )

    Surface(
        color = SurfaceWhite,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEach { (section, label, icon) ->
                val isSelected = activeSection == section
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) PrimaryLight else Color.Transparent)
                        .clickable { onSelect(section) }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                ) {
                    Box {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (isSelected) AuthPrimaryGreen else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        if (section == OwnerSection.OrdersAndBookings && pendingCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = HighlightGold,
                                modifier = Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp)
                            ) {
                                Text(
                                    text = if (pendingCount > 9) "9+" else "$pendingCount",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = AuthPrimaryGreen,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) AuthPrimaryGreen else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnerSubTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) AuthPrimaryGreen else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelect(idx) }
                ) {
                    Text(
                        text = label,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (selected) SurfaceWhite else TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RenderOwnerSectionContent(
    activeSection: OwnerSection,
    activeGrowSubTab: GrowSubTab,
    onGrowSubTabChange: (GrowSubTab) -> Unit,
    activeShopSubTab: ShopProfileSubTab,
    onShopSubTabChange: (ShopProfileSubTab) -> Unit,
    selectedBusiness: BusinessDto?,
    photoUsage: PhotoUsageDto?,
    orders: List<OrderDto>,
    bookings: List<BookingDto>,
    products: List<BusinessProductDto>,
    services: List<BusinessServiceDto>,
    promotions: List<PromotionDto>,
    unreadMessagesCount: Int,
    pendingOrdersCount: Int,
    pendingBookingsCount: Int,
    openAddProductRequestToken: Int,
    hasSharedShopOnWhatsApp: Boolean,
    showChecklistForSession: Boolean,
    language: AppLanguage,
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    targetConversationId: Long?,
    onSectionChange: (OwnerSection) -> Unit,
    onOpenShopSubTab: (ShopProfileSubTab) -> Unit,
    onAddProductRequested: () -> Unit,
    onShareShopWhatsApp: () -> Unit,
    onPreviewShop: () -> Unit,
    onRefreshData: () -> Unit,
    onMessageChanged: (String?) -> Unit,
    onLogoutClicked: () -> Unit
) {
    when (activeSection) {
        OwnerSection.Home -> OwnerHomeDashboardContent(
            business = selectedBusiness,
            products = products,
            services = services,
            orders = orders,
            bookings = bookings,
            unreadMessagesCount = unreadMessagesCount,
            pendingOrdersCount = pendingOrdersCount,
            pendingBookingsCount = pendingBookingsCount,
            hasSharedShopOnWhatsApp = hasSharedShopOnWhatsApp,
            showChecklistForSession = showChecklistForSession,
            language = language,
            onNavigateSection = onSectionChange,
            onOpenShopSubTab = onOpenShopSubTab,
            onAddProductRequested = onAddProductRequested,
            onShareShopWhatsApp = onShareShopWhatsApp,
            onPreviewShop = onPreviewShop
        )

        OwnerSection.ProductsAndServices -> OwnerProductsAndServicesContent(
            products = products,
            services = services,
            business = selectedBusiness,
            openAddRequestToken = openAddProductRequestToken,
            language = language,
            repository = repository,
            onRefreshData = onRefreshData,
            onMessageChanged = onMessageChanged
        )

        OwnerSection.OrdersAndBookings -> OwnerOrdersAndBookingsContent(
            orders = orders,
            bookings = bookings,
            language = language,
            repository = repository,
            locationNavigator = locationNavigator,
            onStatusChanged = onRefreshData,
            onMessageChanged = onMessageChanged
        )

        OwnerSection.Messages -> OwnerMessagesContent(
            repository = repository,
            targetConversationId = targetConversationId,
            language = language
        )

        OwnerSection.GrowAndJobs -> OwnerGrowAndJobsContent(
            activeSubTab = activeGrowSubTab,
            onSubTabChange = onGrowSubTabChange,
            business = selectedBusiness,
            products = products,
            services = services,
            promotions = promotions,
            language = language,
            repository = repository,
            locationNavigator = locationNavigator,
            onRefreshData = onRefreshData,
            onMessageChanged = onMessageChanged
        )

        OwnerSection.ShopProfileAndSettings -> OwnerShopProfileAndSettingsContent(
            activeSubTab = activeShopSubTab,
            onSubTabChange = onShopSubTabChange,
            business = selectedBusiness,
            photoUsage = photoUsage,
            orders = orders,
            bookings = bookings,
            language = language,
            locationNavigator = locationNavigator,
            repository = repository,
            onRefreshData = onRefreshData,
            onMessageChanged = onMessageChanged,
            onLogoutClicked = onLogoutClicked
        )
    }
}

// ==========================================
// DESKTOP SIDEBAR (6 CLEAN TABS)
// ==========================================

@Composable
private fun OwnerSidebar(
    activeSection: OwnerSection,
    business: BusinessDto?,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    unreadMessagesCount: Int = 0,
    pendingOrdersCount: Int = 0,
    pendingBookingsCount: Int = 0,
    stockAlertsCount: Int = 0,
    onSectionSelected: (OwnerSection) -> Unit,
    onNavigateToPublicMap: () -> Unit,
    onLogoutClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(SurfaceWhite)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = Brush.verticalGradient(colors = listOf(AuthPrimaryGreen, PrimaryBlue)))
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CAMPNAV",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = SurfaceWhite,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = MtanavStrings.myShopHeader(language),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = HighlightGold,
                        letterSpacing = 1.2.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            business?.let { biz ->
                Surface(shape = RoundedCornerShape(8.dp), color = SurfaceWhite.copy(alpha = 0.15f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = MtanavIcons.Storefront,
                            contentDescription = null,
                            tint = HighlightGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = biz.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OwnerSection.entries.forEach { section ->
                val isSelected = activeSection == section
                val badgeCount = when (section) {
                    OwnerSection.Messages -> unreadMessagesCount
                    OwnerSection.OrdersAndBookings -> pendingOrdersCount + pendingBookingsCount
                    OwnerSection.ProductsAndServices -> stockAlertsCount
                    else -> 0
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) AuthPrimaryGreen else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSectionSelected(section) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = ownerSectionIcon(section),
                                contentDescription = null,
                                tint = if (isSelected) HighlightGold else TextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = ownerSectionLabel(section, language),
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) SurfaceWhite else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (badgeCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(percent = 50),
                                color = if (isSelected) HighlightGold else if (section == OwnerSection.ProductsAndServices && stockAlertsCount > 0) ErrorRed else PrimaryBlue
                            ) {
                                Text(
                                    text = badgeCount.toString(),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) AuthPrimaryGreen else SurfaceWhite,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = Border, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))

        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onNavigateToPublicMap,
                modifier = Modifier.fillMaxWidth().height(42.dp),
                border = BorderStroke(1.dp, AuthPrimaryGreen),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(MtanavIcons.ArrowBack, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = MtanavStrings.backToMapWithArrow(language),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AuthPrimaryGreen
                    )
                }
            }

            TextButton(onClick = onLogoutClicked, modifier = Modifier.fillMaxWidth().height(38.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = MtanavIcons.ExitToApp,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (language == AppLanguage.SW) "Ondoka" else "Sign Out",
                        color = ErrorRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ==========================================
// 1. HOME DASHBOARD — ACTION-FIRST
// ==========================================

@Composable
private fun OwnerHomeDashboardContent(
    business: BusinessDto?,
    products: List<BusinessProductDto>,
    services: List<BusinessServiceDto>,
    orders: List<OrderDto>,
    bookings: List<BookingDto>,
    unreadMessagesCount: Int,
    pendingOrdersCount: Int,
    pendingBookingsCount: Int,
    hasSharedShopOnWhatsApp: Boolean,
    showChecklistForSession: Boolean,
    language: AppLanguage,
    onNavigateSection: (OwnerSection) -> Unit,
    onOpenShopSubTab: (ShopProfileSubTab) -> Unit,
    onAddProductRequested: () -> Unit,
    onShareShopWhatsApp: () -> Unit,
    onPreviewShop: () -> Unit
) {
    val totalSales = orders.filter { it.orderStatus != "CANCELLED" }.sumOf { it.totalAmount } +
            bookings.filter { it.bookingStatus != "CANCELLED" }.sumOf { it.price }

    val shopViews = business?.shopViews ?: 0
    val mapClicks = business?.mapClicks ?: 0
    val whatsappLeads = business?.whatsappLeads ?: 0

    val hasShopPhoto = !business?.logoUrl.isNullOrBlank() || !business?.imageUrls.isNullOrEmpty()
    val hasFirstItem = products.isNotEmpty() || services.isNotEmpty()
    val allChecklistDone = hasShopPhoto && hasFirstItem && hasSharedShopOnWhatsApp
    val shouldShowChecklist = (!hasFirstItem || showChecklistForSession) && !allChecklistDone

    val lowStockItems = products.filter { it.availableQuantity <= 5 }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {

        // 1. Quick Actions (Action-First at top!)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Border),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = MtanavStrings.quickActions(language),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = AuthPrimaryGreen
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val wideActions = maxWidth >= 600.dp
                    if (wideActions) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onAddProductRequested,
                                colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Icon(MtanavIcons.Add, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = MtanavStrings.addProductOrService(language),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = onShareShopWhatsApp,
                                colors = ButtonDefaults.buttonColors(containerColor = OwnerWhatsAppGreen),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Icon(MtanavIcons.Share, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = MtanavStrings.shareShopOnWhatsApp(language),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SurfaceWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onAddProductRequested,
                                colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Icon(MtanavIcons.Add, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = MtanavStrings.addProductOrService(language),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = onShareShopWhatsApp,
                                colors = ButtonDefaults.buttonColors(containerColor = OwnerWhatsAppGreen),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Icon(MtanavIcons.Share, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = MtanavStrings.shareShopOnWhatsApp(language),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SurfaceWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Shop Setup Checklist Card (shown for new shops with 0 items, hidden once all 3 steps are done)
        if (shouldShowChecklist) {
            ShopSetupChecklistCard(
                hasShopPhoto = hasShopPhoto,
                hasFirstProduct = hasFirstItem,
                hasSharedWhatsApp = hasSharedShopOnWhatsApp,
                language = language,
                onAddPhotoClick = { onOpenShopSubTab(ShopProfileSubTab.Profile) },
                onAddFirstProductClick = onAddProductRequested,
                onShareWhatsAppClick = onShareShopWhatsApp
            )
        }

        // 3. Four Compact Stat Cards (2x2 on mobile, 4-across on desktop)
        val viewsSubtitle = if (language == AppLanguage.SW) {
            "$mapClicks Ramani • $whatsappLeads WhatsApp"
        } else {
            "$mapClicks Map Clicks • $whatsappLeads WhatsApp Leads"
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isFourCol = maxWidth >= 900.dp
            if (isFourCol) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OwnerCompactStatCard(
                        title = MtanavStrings.statPendingOrders(language),
                        value = "${pendingOrdersCount + pendingBookingsCount}",
                        subtitle = if (language == AppLanguage.SW) "$pendingOrdersCount oda • $pendingBookingsCount miadi" else "$pendingOrdersCount orders • $pendingBookingsCount bookings",
                        accentColor = HighlightGold,
                        onClick = { onNavigateSection(OwnerSection.OrdersAndBookings) },
                        modifier = Modifier.weight(1f)
                    )
                    OwnerCompactStatCard(
                        title = MtanavStrings.statUnreadMessages(language),
                        value = "$unreadMessagesCount",
                        subtitle = if (language == AppLanguage.SW) "Maswali ya wateja" else "Customer chats",
                        accentColor = PrimaryBlue,
                        onClick = { onNavigateSection(OwnerSection.Messages) },
                        modifier = Modifier.weight(1f)
                    )
                    OwnerCompactStatCard(
                        title = MtanavStrings.statTotalSales(language),
                        value = FormattingUtils.formatTsh(totalSales),
                        subtitle = if (language == AppLanguage.SW) "Jumla ya mauzo" else "Confirmed & pending",
                        accentColor = ActionTeal,
                        onClick = { onOpenShopSubTab(ShopProfileSubTab.Payments) },
                        modifier = Modifier.weight(1f)
                    )
                    OwnerCompactStatCard(
                        title = MtanavStrings.statShopViews(language),
                        value = "$shopViews",
                        subtitle = viewsSubtitle,
                        accentColor = AuthPrimaryGreen,
                        onClick = onPreviewShop,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OwnerCompactStatCard(
                            title = MtanavStrings.statPendingOrders(language),
                            value = "${pendingOrdersCount + pendingBookingsCount}",
                            subtitle = if (language == AppLanguage.SW) "$pendingOrdersCount oda • $pendingBookingsCount miadi" else "$pendingOrdersCount orders • $pendingBookingsCount bookings",
                            accentColor = HighlightGold,
                            onClick = { onNavigateSection(OwnerSection.OrdersAndBookings) },
                            modifier = Modifier.weight(1f)
                        )
                        OwnerCompactStatCard(
                            title = MtanavStrings.statUnreadMessages(language),
                            value = "$unreadMessagesCount",
                            subtitle = if (language == AppLanguage.SW) "Maswali ya wateja" else "Customer chats",
                            accentColor = PrimaryBlue,
                            onClick = { onNavigateSection(OwnerSection.Messages) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OwnerCompactStatCard(
                            title = MtanavStrings.statTotalSales(language),
                            value = FormattingUtils.formatTsh(totalSales),
                            subtitle = if (language == AppLanguage.SW) "Jumla ya mauzo" else "Orders & bookings",
                            accentColor = ActionTeal,
                            onClick = { onOpenShopSubTab(ShopProfileSubTab.Payments) },
                            modifier = Modifier.weight(1f)
                        )
                        OwnerCompactStatCard(
                            title = MtanavStrings.statShopViews(language),
                            value = "$shopViews",
                            subtitle = viewsSubtitle,
                            accentColor = AuthPrimaryGreen,
                            onClick = onPreviewShop,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 4. Recent Activity Summary
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (language == AppLanguage.SW) "Shughuli za Hivi Karibuni" else "Recent Activity",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AuthPrimaryGreen
                )

                if (orders.isEmpty() && bookings.isEmpty() && lowStockItems.isEmpty()) {
                    Text(
                        text = if (language == AppLanguage.SW) {
                            "Hakuna oda au tahadhari za hivi karibuni bado. Shiriki duka lako WhatsApp upate wateja!"
                        } else {
                            "No recent orders or alerts yet. Share your shop on WhatsApp to bring in your first customers!"
                        },
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    orders.take(3).forEach { order ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${if (language == AppLanguage.SW) "Oda" else "Order"} #${order.id} • ${order.customerName}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${FormattingUtils.formatTsh(order.totalAmount)} • ${order.orderStatus}",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                            TextButton(onClick = { onNavigateSection(OwnerSection.OrdersAndBookings) }) {
                                Text(
                                    text = if (language == AppLanguage.SW) "Fungua" else "View",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AuthPrimaryGreen
                                )
                            }
                        }
                        HorizontalDivider(color = Border)
                    }

                    lowStockItems.take(3).forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${if (language == AppLanguage.SW) "Stoo Ndogo" else "Low Stock"}: ${item.productName}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = ErrorRed
                                )
                                Text(
                                    text = if (language == AppLanguage.SW) "Zimebaki ${item.availableQuantity} tu" else "Only ${item.availableQuantity} left",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                            TextButton(onClick = { onNavigateSection(OwnerSection.ProductsAndServices) }) {
                                Text(
                                    text = if (language == AppLanguage.SW) "Ongeza" else "Restock",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AuthPrimaryGreen
                                )
                            }
                        }
                        HorizontalDivider(color = Border)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopSetupChecklistCard(
    hasShopPhoto: Boolean,
    hasFirstProduct: Boolean,
    hasSharedWhatsApp: Boolean,
    language: AppLanguage,
    onAddPhotoClick: () -> Unit,
    onAddFirstProductClick: () -> Unit,
    onShareWhatsAppClick: () -> Unit
) {
    val completedCount = listOf(hasShopPhoto, hasFirstProduct, hasSharedWhatsApp).count { it }
    val progress = completedCount / 3f

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.5.dp, HighlightGold.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = MtanavStrings.shopSetupChecklist(language),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = AuthPrimaryGreen
                )
                Surface(shape = RoundedCornerShape(999.dp), color = HighlightGold.copy(alpha = 0.22f)) {
                    Text(
                        text = "$completedCount / 3",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Warning,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = AuthPrimaryGreen,
                trackColor = PrimaryLight,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
            )

            ChecklistStepRow(
                title = MtanavStrings.checklistStepPhoto(language),
                done = hasShopPhoto,
                actionLabel = if (language == AppLanguage.SW) "Weka" else "Add",
                onClick = onAddPhotoClick
            )
            ChecklistStepRow(
                title = MtanavStrings.checklistStepFirstProduct(language),
                done = hasFirstProduct,
                actionLabel = if (language == AppLanguage.SW) "Ongeza" else "Add",
                onClick = onAddFirstProductClick
            )
            ChecklistStepRow(
                title = MtanavStrings.checklistStepShareWhatsApp(language),
                done = hasSharedWhatsApp,
                actionLabel = if (language == AppLanguage.SW) "Shiriki" else "Share",
                onClick = onShareWhatsAppClick
            )
        }
    }
}

@Composable
private fun ChecklistStepRow(
    title: String,
    done: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (done) SuccessGreen.copy(alpha = 0.08f) else AppBackground,
        border = BorderStroke(1.dp, if (done) SuccessGreen.copy(alpha = 0.3f) else Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !done) { onClick() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (done) MtanavIcons.CheckCircle else MtanavIcons.ArrowForward,
                    contentDescription = null,
                    tint = if (done) SuccessGreen else AuthPrimaryGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = if (done) FontWeight.SemiBold else FontWeight.Bold,
                    color = if (done) SuccessGreen else TextPrimary
                )
            }

            if (!done) {
                Surface(shape = RoundedCornerShape(8.dp), color = AuthPrimaryGreen) {
                    Text(
                        text = actionLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SurfaceWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnerCompactStatCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accentColor))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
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

// ==========================================
// 2. PRODUCTS & SERVICES + ULTRA-FAST 10-SECOND ADD FORM
// ==========================================

@Composable
private fun OwnerProductsAndServicesContent(
    products: List<BusinessProductDto>,
    services: List<BusinessServiceDto>,
    business: BusinessDto?,
    openAddRequestToken: Int,
    language: AppLanguage,
    repository: MtanavRepository,
    onRefreshData: () -> Unit,
    onMessageChanged: (String?) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showCreateModal by remember { mutableStateOf(false) }
    var editingProductId by remember { mutableStateOf<Long?>(null) }
    var editingServiceId by remember { mutableStateOf<Long?>(null) }
    var defaultNegotiableSetting by remember { mutableStateOf(false) }

    // Mark as Sold modal state (negotiable items ledger accuracy)
    var markSoldProduct by remember { mutableStateOf<BusinessProductDto?>(null) }
    var markSoldService by remember { mutableStateOf<BusinessServiceDto?>(null) }
    var markSoldFinalPrice by remember { mutableStateOf("") }
    var markSoldError by remember { mutableStateOf<String?>(null) }

    // 10-Second Form Essentials
    var listingType by remember { mutableStateOf("PRODUCT") }
    var photoDataUrl by remember { mutableStateOf<String?>(null) }
    var photoSizeKb by remember { mutableStateOf<Int?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var priceInput by remember { mutableStateOf("") }
    var negotiableInput by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(MtanavTaxonomy.BroadProductCategories.first().nameEn) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var taxonomyRoots by remember { mutableStateOf<List<CategoryDto>>(emptyList()) }
    var taxonomyTypes by remember { mutableStateOf<List<CategoryDto>>(emptyList()) }
    var taxonomySubtypes by remember { mutableStateOf<List<CategoryDto>>(emptyList()) }
    var selectedMajorDto by remember { mutableStateOf<CategoryDto?>(null) }
    var selectedTypeDto by remember { mutableStateOf<CategoryDto?>(null) }
    var selectedSubtypeDto by remember { mutableStateOf<CategoryDto?>(null) }
    var typeMenuExpanded by remember { mutableStateOf(false) }
    var subtypeMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(showCreateModal, listingType) {
        if (showCreateModal) {
            val roots = repository.getCategoryRoots(listingType)
            taxonomyRoots = roots
            val matched = roots.firstOrNull { it.nameEn.equals(selectedCategory, ignoreCase = true) }
            selectedMajorDto = matched
            if (matched != null) {
                taxonomyTypes = repository.getCategoryChildren(matched.id)
            } else {
                taxonomyTypes = emptyList()
                taxonomySubtypes = emptyList()
                selectedTypeDto = null
                selectedSubtypeDto = null
            }
        }
    }
    LaunchedEffect(selectedMajorDto?.id) {
        val majorId = selectedMajorDto?.id
        taxonomyTypes = if (majorId != null) repository.getCategoryChildren(majorId) else emptyList()
        selectedTypeDto = null
        selectedSubtypeDto = null
        taxonomySubtypes = emptyList()
    }
    LaunchedEffect(selectedTypeDto?.id) {
        val typeId = selectedTypeDto?.id
        taxonomySubtypes = if (typeId != null) repository.getCategoryChildren(typeId) else emptyList()
        selectedSubtypeDto = null
    }

    // Smart Key Specs (Optional)
    var conditionSpec by remember { mutableStateOf("New") }
    var specField1 by remember { mutableStateOf("") }
    var specField2 by remember { mutableStateOf("") }
    var specField3 by remember { mutableStateOf("") }
    var customSpecs by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    // Collapsible More Details (Optional)
    var showMoreDetails by remember { mutableStateOf(false) }
    var stockQtyInput by remember { mutableStateOf("50") }
    var durationMinutesInput by remember { mutableStateOf("60") }
    var descInput by remember { mutableStateOf("") }
    var deliveryFeeInput by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(business?.id) {
        val bid = business?.id ?: return@LaunchedEffect
        try {
            defaultNegotiableSetting = repository.getBusinessSettings(bid).defaultNegotiable
        } catch (_: Throwable) {}
    }

    fun categorySpecSchema(cat: String): List<Pair<String, String>> {
        val lower = cat.lowercase()
        return when {
            lower.contains("electronic") || lower.contains("phone") || lower.contains("mobile") || lower.contains("tech") || lower.contains("computer") -> listOf(
                "Storage" to "e.g. 512GB SSD",
                "RAM" to "e.g. 16GB",
                "Warranty" to "e.g. 1 Year"
            )
            lower.contains("fashion") || lower.contains("shoe") || lower.contains("apparel") || lower.contains("cloth") || lower.contains("beauty") -> listOf(
                "Size" to "e.g. 40–44",
                "Color" to "e.g. Black",
                "Material" to "e.g. Genuine Leather"
            )
            else -> listOf(
                "Brand" to "e.g. Bosch / Samsung",
                "Size / Weight" to "e.g. 5kg / 12mm"
            )
        }
    }

    fun resetAndOpenCreateModal() {
        editingProductId = null
        editingServiceId = null
        listingType = "PRODUCT"
        photoDataUrl = null
        photoSizeKb = null
        nameInput = ""
        priceInput = ""
        negotiableInput = defaultNegotiableSetting
        selectedCategory = MtanavTaxonomy.BroadProductCategories.first().nameEn
        conditionSpec = "New"
        specField1 = ""
        specField2 = ""
        specField3 = ""
        customSpecs = emptyList()
        showMoreDetails = false
        stockQtyInput = "50"
        durationMinutesInput = "60"
        descInput = ""
        deliveryFeeInput = ""
        formError = null
        showCreateModal = true
    }

    fun openEditProductModal(p: BusinessProductDto) {
        editingProductId = p.id
        editingServiceId = null
        listingType = "PRODUCT"
        photoDataUrl = p.imageUrl
        photoSizeKb = null
        nameInput = p.productName
        priceInput = p.price.toLong().toString()
        negotiableInput = p.isNegotiable
        val cat = p.category?.takeIf { it.isNotBlank() } ?: MtanavTaxonomy.BroadProductCategories.first().nameEn
        selectedCategory = cat
        conditionSpec = p.condition ?: ""
        val schemaKeys = categorySpecSchema(cat).map { it.first }
        specField1 = schemaKeys.getOrNull(0)?.let { k -> p.specs.firstOrNull { it.key.equals(k, true) }?.value }.orEmpty()
        specField2 = schemaKeys.getOrNull(1)?.let { k -> p.specs.firstOrNull { it.key.equals(k, true) }?.value }.orEmpty()
        specField3 = schemaKeys.getOrNull(2)?.let { k -> p.specs.firstOrNull { it.key.equals(k, true) }?.value }.orEmpty()
        val matchedKeys = schemaKeys.map { it.lowercase() }.toSet()
        customSpecs = p.specs
            .filter { it.key.lowercase() !in matchedKeys && !it.key.equals("Condition", true) }
            .map { it.key to it.value }
        showMoreDetails = false
        stockQtyInput = p.availableQuantity.toString()
        descInput = p.productDescription ?: ""
        deliveryFeeInput = p.deliveryFee?.toLong()?.toString() ?: ""
        formError = null
        showCreateModal = true
    }

    fun openEditServiceModal(s: BusinessServiceDto) {
        editingProductId = null
        editingServiceId = s.id
        listingType = "SERVICE"
        photoDataUrl = s.imageUrl ?: s.serviceIcon
        photoSizeKb = null
        nameInput = s.serviceName
        priceInput = s.price.toLong().toString()
        negotiableInput = s.isNegotiable
        selectedCategory = s.category?.takeIf { it.isNotBlank() } ?: MtanavTaxonomy.BroadServiceCategories.first().nameEn
        conditionSpec = ""
        specField1 = ""
        specField2 = ""
        specField3 = ""
        customSpecs = emptyList()
        showMoreDetails = false
        durationMinutesInput = s.durationMinutes.toString()
        descInput = s.serviceDescription ?: ""
        formError = null
        showCreateModal = true
    }

    LaunchedEffect(openAddRequestToken) {
        if (openAddRequestToken > 0) {
            resetAndOpenCreateModal()
        }
    }

    val draftProductsCount = products.count { !it.isPublished }

    val filteredProducts = when (selectedFilter) {
        "PRODUCTS" -> products
        "DRAFTS" -> products.filter { !it.isPublished }
        "LOW_STOCK" -> products.filter { it.availableQuantity in 1..5 && it.availabilityStatus != "OUT_OF_STOCK" }
        "OUT_OF_STOCK" -> products.filter { it.availableQuantity <= 0 || it.availabilityStatus == "OUT_OF_STOCK" }
        "SERVICES" -> emptyList()
        else -> products
    }

    val filteredServices = when (selectedFilter) {
        "SERVICES" -> services
        "PRODUCTS", "DRAFTS", "LOW_STOCK", "OUT_OF_STOCK" -> emptyList()
        else -> services
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = MtanavStrings.myProductsAndServices(language),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = AuthPrimaryGreen
                )
                Text(
                    text = if (language == AppLanguage.SW) {
                        "Bidhaa ${products.size} • Huduma ${services.size}"
                    } else {
                        "${products.size} Products • ${services.size} Services"
                    },
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }

            Button(
                onClick = { resetAndOpenCreateModal() },
                colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(MtanavIcons.Add, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = MtanavStrings.addProductOrService(language),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }

        // Scrollable mobile-friendly filter pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            buildList {
                add("ALL" to (if (language == AppLanguage.SW) "Zote (${products.size + services.size})" else "All (${products.size + services.size})"))
                add("PRODUCTS" to (if (language == AppLanguage.SW) "Bidhaa (${products.size})" else "Products (${products.size})"))
                add("SERVICES" to (if (language == AppLanguage.SW) "Huduma (${services.size})" else "Services (${services.size})"))
                if (draftProductsCount > 0) {
                    add("DRAFTS" to (if (language == AppLanguage.SW) "Rasimu ($draftProductsCount)" else "Drafts ($draftProductsCount)"))
                }
                add("LOW_STOCK" to (if (language == AppLanguage.SW) "Stoo Ndogo (${products.count { it.availableQuantity in 1..5 }})" else "Low Stock (${products.count { it.availableQuantity in 1..5 }})"))
                add("OUT_OF_STOCK" to (if (language == AppLanguage.SW) "Zimeisha (${products.count { it.availableQuantity <= 0 }})" else "Out of Stock (${products.count { it.availableQuantity <= 0 }})"))
            }.forEach { (tabKey, tabLabel) ->
                val isSelected = selectedFilter == tabKey
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) AuthPrimaryGreen else SurfaceWhite,
                    border = if (!isSelected) BorderStroke(1.dp, Border) else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { selectedFilter = tabKey }
                ) {
                    Text(
                        text = tabLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) SurfaceWhite else TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (products.isEmpty() && services.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(28.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(MtanavIcons.ShoppingBag, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (language == AppLanguage.SW) "Bado hujaongeza bidhaa au huduma" else "No products or services yet",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (language == AppLanguage.SW) {
                            "Ongeza bidhaa yako ya kwanza ndani ya sekunde 10 wateja wakuone kwenye ramani."
                        } else {
                            "Add your first item in 10 seconds so nearby customers can find your shop."
                        },
                        fontSize = 12.5.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { resetAndOpenCreateModal() },
                        colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(MtanavIcons.Add, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(MtanavStrings.addProductOrService(language), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            filteredProducts.forEach { p ->
                val isOutOfStock = p.availableQuantity <= 0 || p.availabilityStatus == "OUT_OF_STOCK"
                val isLowStock = p.availableQuantity in 1..5 && !isOutOfStock
                val statusLabel = when {
                    isOutOfStock -> if (language == AppLanguage.SW) "IMEISHA" else "OUT OF STOCK"
                    isLowStock -> if (language == AppLanguage.SW) "ZIMEBAKI ${p.availableQuantity}" else "LOW (${p.availableQuantity})"
                    else -> if (language == AppLanguage.SW) "INAPATIKANA (${p.availableQuantity})" else "IN STOCK (${p.availableQuantity})"
                }
                val statusColor = when {
                    isOutOfStock -> ErrorRed
                    isLowStock -> Warning
                    else -> SuccessGreen
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppImage(
                                imageUrl = p.imageUrl,
                                fallbackIcon = "📦",
                                categoryType = "PRODUCT",
                                modifier = Modifier.size(56.dp),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = p.productName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (!p.isPublished) {
                                        Surface(shape = RoundedCornerShape(5.dp), color = BrandGold) {
                                            Text(
                                                text = "DRAFT",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                color = PrimaryDark,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = FormattingUtils.formatTsh(p.price),
                                        fontWeight = FontWeight.Black,
                                        color = ActionTeal,
                                        fontSize = 14.5.sp
                                    )
                                    if (p.isNegotiable) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = HighlightGold.copy(alpha = 0.2f)) {
                                            Text(
                                                text = if (language == AppLanguage.SW) "Maelewano" else "Negotiable",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Warning,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                val previewChips = remember(p) { ProductSpecsHelper.cardSpecChips(p, maxChips = 3) }
                                if (previewChips.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        previewChips.forEach { chip ->
                                            Surface(shape = RoundedCornerShape(5.dp), color = Color(0xFFEEF5F2)) {
                                                Text(
                                                    text = chip,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AuthPrimaryGreen,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    p.category?.takeIf { it.isNotBlank() }?.let { cat ->
                                        Text(cat, fontSize = 11.5.sp, color = TextSecondary)
                                    }
                                }
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.14f)) {
                                Text(
                                    text = statusLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    coroutineScope.launch {
                                        val nextPublished = !p.isPublished
                                        repository.updateProduct(
                                            productId = p.id,
                                            name = p.productName,
                                            description = p.productDescription ?: "",
                                            price = p.price,
                                            stock = p.availableQuantity,
                                            variants = p.variants,
                                            isNegotiable = p.isNegotiable,
                                            imageUrl = p.imageUrl,
                                            businessId = business?.id ?: p.businessId,
                                            category = p.category,
                                            deliveryFee = p.deliveryFee,
                                            isPublished = nextPublished,
                                            condition = p.condition,
                                            specs = p.specs
                                        )
                                        onMessageChanged(
                                            if (nextPublished) "\"${p.productName}\" is now live!"
                                            else "\"${p.productName}\" moved to Draft."
                                        )
                                        onRefreshData()
                                    }
                                },
                                border = BorderStroke(1.dp, if (p.isPublished) Border else BrandGold),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(
                                    text = if (p.isPublished) (if (language == AppLanguage.SW) "Weka Rasimu" else "Unpublish")
                                    else (if (language == AppLanguage.SW) "Chapisha" else "Publish"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (p.isPublished) TextSecondary else AuthPrimaryGreen
                                )
                            }

                            if (p.isNegotiable) {
                                Button(
                                    onClick = {
                                        markSoldProduct = p
                                        markSoldService = null
                                        markSoldFinalPrice = p.price.toLong().toString()
                                        markSoldError = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = HighlightGold, contentColor = AuthPrimaryGreen),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(
                                        text = if (language == AppLanguage.SW) "Weka Imeuzwa" else "Mark as Sold",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { openEditProductModal(p) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(MtanavIcons.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(if (language == AppLanguage.SW) "Hariri" else "Edit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    coroutineScope.launch {
                                        val newQty = (p.availableQuantity - 1).coerceAtLeast(0)
                                        repository.updateProduct(
                                            productId = p.id,
                                            name = p.productName,
                                            description = p.productDescription ?: "",
                                            price = p.price,
                                            stock = newQty,
                                            variants = p.variants,
                                            isNegotiable = p.isNegotiable,
                                            imageUrl = p.imageUrl,
                                            businessId = business?.id ?: p.businessId,
                                            category = p.category,
                                            deliveryFee = p.deliveryFee
                                        )
                                        onRefreshData()
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) { Text("-1", fontSize = 11.sp, fontWeight = FontWeight.Bold) }

                            OutlinedButton(
                                onClick = {
                                    coroutineScope.launch {
                                        val newQty = p.availableQuantity + 1
                                        repository.updateProduct(
                                            productId = p.id,
                                            name = p.productName,
                                            description = p.productDescription ?: "",
                                            price = p.price,
                                            stock = newQty,
                                            variants = p.variants,
                                            isNegotiable = p.isNegotiable,
                                            imageUrl = p.imageUrl,
                                            businessId = business?.id ?: p.businessId,
                                            category = p.category,
                                            deliveryFee = p.deliveryFee
                                        )
                                        onRefreshData()
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) { Text("+1", fontSize = 11.sp, fontWeight = FontWeight.Bold) }

                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        repository.deleteProduct(p.id, business?.id ?: p.businessId)
                                        onRefreshData()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) { Text(if (language == AppLanguage.SW) "Futa" else "Delete", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }

            filteredServices.forEach { s ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppImage(
                                imageUrl = s.imageUrl ?: s.serviceIcon,
                                fallbackIcon = "",
                                categoryType = "SERVICE",
                                modifier = Modifier.size(56.dp),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.serviceName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(FormattingUtils.formatTsh(s.price), fontWeight = FontWeight.Black, color = ActionTeal, fontSize = 14.5.sp)
                                    if (s.isNegotiable) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = HighlightGold.copy(alpha = 0.2f)) {
                                            Text(
                                                text = if (language == AppLanguage.SW) "Maelewano" else "Negotiable",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Warning,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (language == AppLanguage.SW) "Huduma • Dakika ${s.durationMinutes}" else "Service • ${s.durationMinutes} mins",
                                    fontSize = 11.5.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                        ) {
                            if (s.isNegotiable) {
                                Button(
                                    onClick = {
                                        markSoldProduct = null
                                        markSoldService = s
                                        markSoldFinalPrice = s.price.toLong().toString()
                                        markSoldError = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = HighlightGold, contentColor = AuthPrimaryGreen),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(
                                        text = if (language == AppLanguage.SW) "Weka Imeuzwa" else "Mark as Sold",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { openEditServiceModal(s) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(MtanavIcons.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(if (language == AppLanguage.SW) "Hariri" else "Edit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        repository.deleteService(s.id, business?.id ?: s.businessId)
                                        onRefreshData()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) { Text(if (language == AppLanguage.SW) "Futa" else "Delete", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }

        // MARK AS SOLD MODAL (Records negotiated final price into Total Sales ledger)
        if (markSoldProduct != null || markSoldService != null) {
            val itemName = markSoldProduct?.productName ?: markSoldService?.serviceName ?: ""
            AlertDialog(
                onDismissRequest = {
                    markSoldProduct = null
                    markSoldService = null
                },
                title = {
                    Text(
                        text = MtanavStrings.markAsSoldFinalPrice(language),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = AuthPrimaryGreen
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(itemName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        OutlinedTextField(
                            value = markSoldFinalPrice,
                            onValueChange = { if (it.isEmpty() || it.all { c -> c.isDigit() || c == ',' }) markSoldFinalPrice = it },
                            label = { Text(if (language == AppLanguage.SW) "Bei ya Mwisho (TSh)" else "Final Agreed Price (TSh)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        markSoldError?.let { err ->
                            Text(err, color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val finalAmt = markSoldFinalPrice.replace(",", "").toDoubleOrNull()
                            val bid = business?.id
                            if (bid == null || finalAmt == null || finalAmt <= 0.0) {
                                markSoldError = if (language == AppLanguage.SW) "Weka bei sahihi." else "Enter a valid final price."
                                return@Button
                            }
                            coroutineScope.launch {
                                try {
                                    repository.recordManualSale(
                                        ManualSaleRequest(
                                            businessId = bid,
                                            businessProductId = markSoldProduct?.id,
                                            businessServiceId = markSoldService?.id,
                                            itemName = itemName,
                                            finalPrice = finalAmt,
                                            quantity = 1,
                                            paymentMethod = "Pay on Delivery"
                                        )
                                    )
                                    markSoldProduct = null
                                    markSoldService = null
                                    onMessageChanged(
                                        if (language == AppLanguage.SW) {
                                            "Mauzo yamerekodiwa: ${FormattingUtils.formatTsh(finalAmt)}"
                                        } else {
                                            "Sale recorded: ${FormattingUtils.formatTsh(finalAmt)}"
                                        }
                                    )
                                    onRefreshData()
                                } catch (e: Throwable) {
                                    markSoldError = e.message ?: "Could not record sale."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen)
                    ) {
                        Text(if (language == AppLanguage.SW) "Rekodi Mauzo" else "Record Sale", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        markSoldProduct = null
                        markSoldService = null
                    }) {
                        Text(MtanavStrings.cancelAction(language))
                    }
                }
            )
        }

        // ULTRA-FAST 10-SECOND ADD PRODUCT / SERVICE MODAL
        if (showCreateModal) {
            val categoryOptions = if (listingType == "PRODUCT") {
                MtanavTaxonomy.BroadProductCategories
            } else {
                MtanavTaxonomy.BroadServiceCategories
            }

            AlertDialog(
                onDismissRequest = { showCreateModal = false },
                title = {
                    val isEditing = editingProductId != null || editingServiceId != null
                    Text(
                        text = if (isEditing) {
                            if (language == AppLanguage.SW) "Hariri Bidhaa / Huduma" else "Edit Product / Service"
                        } else {
                            MtanavStrings.addProductOrService(language)
                        },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        color = AuthPrimaryGreen
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    ) {
                        // Product / Service quick switch (hidden while editing existing item)
                        if (editingProductId == null && editingServiceId == null) {
                            OwnerSubTabBar(
                                tabs = listOf(
                                    MtanavStrings.products(language),
                                    MtanavStrings.services(language)
                                ),
                                selectedIndex = if (listingType == "PRODUCT") 0 else 1,
                                onSelect = { idx ->
                                    val nextType = if (idx == 0) "PRODUCT" else "SERVICE"
                                    if (nextType != listingType) {
                                        listingType = nextType
                                        selectedCategory = if (nextType == "PRODUCT") {
                                            MtanavTaxonomy.BroadProductCategories.first().nameEn
                                        } else {
                                            MtanavTaxonomy.BroadServiceCategories.first().nameEn
                                        }
                                    }
                                }
                            )
                        }

                        // 1. Photo (Camera / Gallery upload with instant preview & compression)
                        PhotoUploadField(
                            photoUrl = photoDataUrl,
                            sizeKb = photoSizeKb,
                            label = if (language == AppLanguage.SW) "1. Picha" else "1. Photo",
                            language = language,
                            onPhotoPicked = { picked ->
                                photoDataUrl = picked.dataUrl
                                photoSizeKb = picked.sizeKb
                            },
                            onRemovePhoto = {
                                photoDataUrl = null
                                photoSizeKb = null
                            }
                        )

                        // 2. Name
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = {
                                nameInput = it
                                formError = null
                            },
                            label = { Text(if (language == AppLanguage.SW) "2. Jina la Bidhaa / Huduma" else "2. Name") },
                            placeholder = {
                                Text(
                                    if (listingType == "PRODUCT") {
                                        if (language == AppLanguage.SW) "mf. Chaja ya iPhone 13" else "e.g. iPhone 13 Charger"
                                    } else {
                                        if (language == AppLanguage.SW) "mf. Kuosha Gari Kamili" else "e.g. Full Car Wash"
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 3. Price (TSh) + Quick Negotiable toggle
                        OutlinedTextField(
                            value = priceInput,
                            onValueChange = { raw ->
                                if (raw.isEmpty() || raw.all { it.isDigit() || it == ',' }) {
                                    priceInput = raw
                                    formError = null
                                }
                            },
                            label = { Text(if (language == AppLanguage.SW) "3. Bei (TSh)" else "3. Price (TSh)") },
                            placeholder = { Text("e.g. 25,000") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (negotiableInput) HighlightGold.copy(alpha = 0.16f) else AppBackground,
                            border = BorderStroke(1.dp, if (negotiableInput) HighlightGold else Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { negotiableInput = !negotiableInput }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = MtanavStrings.negotiablePriceLabel(language),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = negotiableInput,
                                    onCheckedChange = { negotiableInput = it }
                                )
                            }
                        }

                        // 4. Category (Lazy-loaded 3-level Tanzania Taxonomy Picker)
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val selectedDisplay = selectedMajorDto?.label(language)
                                ?: categoryOptions.firstOrNull { it.nameEn == selectedCategory }?.label(language)
                                ?: selectedCategory
                            OutlinedButton(
                                onClick = { categoryMenuExpanded = true },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Border),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (language == AppLanguage.SW) "4. Kundi (Category)" else "4. Category",
                                            fontSize = 11.sp,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = selectedDisplay,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                    }
                                    Icon(MtanavIcons.FilterList, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(18.dp))
                                }
                            }

                            DropdownMenu(
                                expanded = categoryMenuExpanded,
                                onDismissRequest = { categoryMenuExpanded = false }
                            ) {
                                if (taxonomyRoots.isNotEmpty()) {
                                    taxonomyRoots.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat.label(language), fontWeight = FontWeight.Medium) },
                                            onClick = {
                                                selectedMajorDto = cat
                                                selectedCategory = cat.nameEn
                                                categoryMenuExpanded = false
                                            }
                                        )
                                    }
                                } else {
                                    categoryOptions.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat.label(language), fontWeight = FontWeight.Medium) },
                                            onClick = {
                                                selectedCategory = cat.nameEn
                                                categoryMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (taxonomyTypes.isNotEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { typeMenuExpanded = true },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Border),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = selectedTypeDto?.label(language) ?: MtanavStrings.subcategoryLabel(language),
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selectedTypeDto != null) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedTypeDto != null) TextPrimary else TextSecondary
                                        )
                                        Icon(MtanavIcons.FilterList, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(16.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = typeMenuExpanded,
                                    onDismissRequest = { typeMenuExpanded = false }
                                ) {
                                    taxonomyTypes.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat.label(language)) },
                                            onClick = {
                                                selectedTypeDto = cat
                                                typeMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (taxonomySubtypes.isNotEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { subtypeMenuExpanded = true },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Border),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = selectedSubtypeDto?.label(language) ?: MtanavStrings.subtypeLabel(language),
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selectedSubtypeDto != null) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedSubtypeDto != null) TextPrimary else TextSecondary
                                        )
                                        Icon(MtanavIcons.FilterList, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(16.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = subtypeMenuExpanded,
                                    onDismissRequest = { subtypeMenuExpanded = false }
                                ) {
                                    taxonomySubtypes.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat.label(language)) },
                                            onClick = {
                                                selectedSubtypeDto = cat
                                                subtypeMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Smart Category-Aware "Key Specs (Optional)" section (Products only)
                        if (listingType == "PRODUCT") {
                            val schema = categorySpecSchema(selectedCategory)
                            val showConditionChips = !selectedCategory.lowercase().let {
                                it.contains("fashion") || it.contains("shoe") || it.contains("apparel") || it.contains("cloth") || it.contains("beauty")
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF9FAFB),
                                border = BorderStroke(1.dp, Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (language == AppLanguage.SW) "Sifa Muhimu (Si Lazima)" else "Key Specs (Optional)",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = AuthPrimaryGreen
                                        )
                                        Text(
                                            text = selectedCategory.substringBefore("&").trim(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF92400E)
                                        )
                                    }

                                    if (showConditionChips) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (language == AppLanguage.SW) "Hali:" else "Condition:",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextSecondary
                                            )
                                            listOf("New", "Used").forEach { cond ->
                                                val active = conditionSpec.equals(cond, ignoreCase = true)
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (active) AuthPrimaryGreen else Color.White,
                                                    border = if (!active) BorderStroke(1.dp, Border) else null,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable { conditionSpec = if (active) "" else cond }
                                                ) {
                                                    Text(
                                                        text = cond,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (active) Color.White else TextPrimary,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    schema.forEachIndexed { idx, (label, placeholder) ->
                                        val currentVal = when (idx) {
                                            0 -> specField1
                                            1 -> specField2
                                            else -> specField3
                                        }
                                        OutlinedTextField(
                                            value = currentVal,
                                            onValueChange = { next ->
                                                when (idx) {
                                                    0 -> specField1 = next
                                                    1 -> specField2 = next
                                                    else -> specField3 = next
                                                }
                                            },
                                            label = { Text(label, fontSize = 12.sp) },
                                            placeholder = { Text(placeholder, fontSize = 12.sp) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    customSpecs.forEachIndexed { idx, pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = pair.first,
                                                onValueChange = { k ->
                                                    customSpecs = customSpecs.toMutableList().also { it[idx] = k to pair.second }
                                                },
                                                label = { Text("Spec", fontSize = 11.sp) },
                                                singleLine = true,
                                                modifier = Modifier.weight(0.45f)
                                            )
                                            OutlinedTextField(
                                                value = pair.second,
                                                onValueChange = { v ->
                                                    customSpecs = customSpecs.toMutableList().also { it[idx] = pair.first to v }
                                                },
                                                label = { Text("Value", fontSize = 11.sp) },
                                                singleLine = true,
                                                modifier = Modifier.weight(0.55f)
                                            )
                                            IconButton(
                                                onClick = { customSpecs = customSpecs.toMutableList().also { it.removeAt(idx) } },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(MtanavIcons.Close, contentDescription = "Remove spec", tint = ErrorRed, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { customSpecs = customSpecs + ("" to "") },
                                        border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(MtanavIcons.Add, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (language == AppLanguage.SW) "+ Ongeza Sifa Nyingine" else "+ Add Custom Spec",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AuthPrimaryGreen
                                        )
                                    }
                                }
                            }
                        }

                        // Collapsible "More Details (Optional)" toggle
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PrimaryLight.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showMoreDetails = !showMoreDetails }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = MtanavStrings.moreDetailsOptional(language),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AuthPrimaryGreen
                                )
                                Icon(
                                    imageVector = if (showMoreDetails) MtanavIcons.ExpandLess else MtanavIcons.ExpandMore,
                                    contentDescription = null,
                                    tint = AuthPrimaryGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (showMoreDetails) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (listingType == "PRODUCT") {
                                    OutlinedTextField(
                                        value = stockQtyInput,
                                        onValueChange = { if (it.isEmpty() || it.all { c -> c.isDigit() }) stockQtyInput = it },
                                        label = { Text(if (language == AppLanguage.SW) "Idadi Stooni (Stock)" else "Stock Count") },
                                        placeholder = { Text("50") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = deliveryFeeInput,
                                        onValueChange = { if (it.isEmpty() || it.all { c -> c.isDigit() || c == ',' }) deliveryFeeInput = it },
                                        label = { Text(if (language == AppLanguage.SW) "Gharama ya Usafiri (TSh)" else "Delivery Fee (TSh)") },
                                        placeholder = { Text("e.g. 3,000") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    OutlinedTextField(
                                        value = durationMinutesInput,
                                        onValueChange = { if (it.isEmpty() || it.all { c -> c.isDigit() }) durationMinutesInput = it },
                                        label = { Text(if (language == AppLanguage.SW) "Muda wa Huduma (Dakika)" else "Estimated Duration (Minutes)") },
                                        placeholder = { Text("60") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                OutlinedTextField(
                                    value = descInput,
                                    onValueChange = { descInput = it },
                                    label = { Text(if (language == AppLanguage.SW) "Maelezo Mafupi" else "Description") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        formError?.let { err ->
                            Text(err, fontSize = 12.sp, color = ErrorRed, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {
                    val saveItem: (Boolean) -> Unit = { publishNow ->
                        val trimmedName = nameInput.trim()
                        val parsedPrice = priceInput.replace(",", "").toDoubleOrNull()
                        if (trimmedName.isBlank()) {
                            formError = if (language == AppLanguage.SW) "Tafadhali weka jina." else "Please enter a name."
                        } else if (parsedPrice == null || parsedPrice <= 0.0) {
                            formError = if (language == AppLanguage.SW) "Tafadhali weka bei sahihi (TSh)." else "Please enter a valid price (TSh)."
                        } else {
                            val schema = categorySpecSchema(selectedCategory)
                            val assembledSpecs = buildList {
                                schema.getOrNull(0)?.first?.let { k -> if (specField1.isNotBlank()) add(ProductSpecDto(k, specField1.trim())) }
                                schema.getOrNull(1)?.first?.let { k -> if (specField2.isNotBlank()) add(ProductSpecDto(k, specField2.trim())) }
                                schema.getOrNull(2)?.first?.let { k -> if (specField3.isNotBlank()) add(ProductSpecDto(k, specField3.trim())) }
                                customSpecs.forEach { (k, v) ->
                                    if (k.isNotBlank() && v.isNotBlank()) add(ProductSpecDto(k.trim(), v.trim()))
                                }
                            }
                            coroutineScope.launch {
                                business?.let { b ->
                                    val chosenSubcategory = selectedSubtypeDto?.nameEn ?: selectedTypeDto?.nameEn
                                    if (listingType == "PRODUCT") {
                                        val editId = editingProductId
                                        if (editId != null) {
                                            repository.updateProduct(
                                                productId = editId,
                                                name = trimmedName,
                                                description = descInput.trim(),
                                                price = parsedPrice,
                                                stock = stockQtyInput.toIntOrNull() ?: 50,
                                                variants = emptyList(),
                                                isNegotiable = negotiableInput,
                                                imageUrl = photoDataUrl,
                                                businessId = b.id,
                                                category = selectedCategory,
                                                deliveryFee = deliveryFeeInput.replace(",", "").toDoubleOrNull(),
                                                isPublished = publishNow,
                                                condition = conditionSpec.ifBlank { null },
                                                specs = assembledSpecs,
                                                subcategory = chosenSubcategory
                                            )
                                        } else {
                                            repository.createProduct(
                                                businessId = b.id,
                                                businessName = b.name,
                                                name = trimmedName,
                                                description = descInput.trim(),
                                                price = parsedPrice,
                                                stock = stockQtyInput.toIntOrNull() ?: 50,
                                                variants = emptyList(),
                                                isNegotiable = negotiableInput,
                                                imageUrl = photoDataUrl,
                                                category = selectedCategory,
                                                deliveryFee = deliveryFeeInput.replace(",", "").toDoubleOrNull(),
                                                subcategory = chosenSubcategory,
                                                isPublished = publishNow,
                                                condition = conditionSpec.ifBlank { null },
                                                specs = assembledSpecs
                                            )
                                        }
                                    } else {
                                        val editId = editingServiceId
                                        if (editId != null) {
                                            repository.updateService(
                                                serviceId = editId,
                                                name = trimmedName,
                                                description = descInput.trim(),
                                                price = parsedPrice,
                                                durationMinutes = durationMinutesInput.toIntOrNull() ?: 60,
                                                serviceIcon = photoDataUrl,
                                                businessId = b.id,
                                                isNegotiable = negotiableInput,
                                                category = selectedCategory,
                                                imageUrl = photoDataUrl,
                                                subcategory = chosenSubcategory
                                            )
                                        } else {
                                            repository.createService(
                                                businessId = b.id,
                                                businessName = b.name,
                                                name = trimmedName,
                                                description = descInput.trim(),
                                                price = parsedPrice,
                                                durationMinutes = durationMinutesInput.toIntOrNull() ?: 60,
                                                serviceIcon = photoDataUrl,
                                                isNegotiable = negotiableInput,
                                                category = selectedCategory,
                                                imageUrl = photoDataUrl,
                                                subcategory = chosenSubcategory
                                            )
                                        }
                                    }
                                    showCreateModal = false
                                    val wasEdit = editingProductId != null || editingServiceId != null
                                    editingProductId = null
                                    editingServiceId = null
                                    onMessageChanged(
                                        when {
                                            !publishNow -> if (language == AppLanguage.SW) "\"$trimmedName\" imehifadhiwa kama rasimu!" else "\"$trimmedName\" saved as draft!"
                                            wasEdit -> if (language == AppLanguage.SW) "\"$trimmedName\" imesasishwa!" else "\"$trimmedName\" updated!"
                                            else -> if (language == AppLanguage.SW) "\"$trimmedName\" imeongezwa dukani!" else "\"$trimmedName\" published to your shop!"
                                        }
                                    )
                                    onRefreshData()
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (listingType == "PRODUCT") {
                            OutlinedButton(
                                onClick = { saveItem(false) },
                                border = BorderStroke(1.dp, AuthPrimaryGreen),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (language == AppLanguage.SW) "Hifadhi Rasimu" else "Save as Draft",
                                    fontWeight = FontWeight.Bold,
                                    color = AuthPrimaryGreen,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Button(
                            onClick = { saveItem(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (language == AppLanguage.SW) "Hifadhi" else "Save & Publish",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateModal = false }) {
                        Text(MtanavStrings.cancelAction(language))
                    }
                }
            )
        }
    }
}

// ==========================================
// 3. ORDERS & BOOKINGS (ONE-TAP WHATSAPP, CALL & SIMPLE STATUS)
// ==========================================

@Composable
private fun OwnerOrdersAndBookingsContent(
    orders: List<OrderDto>,
    bookings: List<BookingDto>,
    language: AppLanguage,
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onStatusChanged: () -> Unit,
    onMessageChanged: (String?) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val coroutineScope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OwnerSubTabBar(
            tabs = listOf(
                "${MtanavStrings.subTabOrders(language)} (${orders.size})",
                "${MtanavStrings.subTabBookings(language)} (${bookings.size})"
            ),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it }
        )

        if (selectedTab == 0) {
            if (orders.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(32.dp).fillMaxWidth()) {
                        Text(
                            text = if (language == AppLanguage.SW) "Hakuna oda za wateja bado." else "No customer orders yet.",
                            color = TextSecondary,
                            fontSize = 13.5.sp
                        )
                    }
                }
            } else {
                orders.forEach { ord ->
                    val rawCustomerPhone = ord.customerPhone?.takeIf { it.isNotBlank() }
                    val customerPhone = rawCustomerPhone?.let { MtanavStrings.normalizeTzPhone(it) } ?: ""
                    val statusUpper = ord.orderStatus.uppercase()
                    val isFinal = statusUpper == "COMPLETED" || statusUpper == "DELIVERED" || statusUpper == "CANCELLED"
                    val isPending = statusUpper == "PENDING"

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, Border),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (language == AppLanguage.SW) "Oda" else "Order"} #${ord.id} • ${ord.customerName}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = TextPrimary
                                    )
                                    ord.itemsSummary?.let {
                                        Text(it, fontSize = 12.5.sp, color = TextSecondary)
                                    }
                                    ord.deliveryAddress?.takeIf { it.isNotBlank() }?.let { addr ->
                                        Text(
                                            text = "${ord.orderType} • $addr",
                                            fontSize = 12.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = FormattingUtils.formatTsh(ord.totalAmount),
                                        fontWeight = FontWeight.Black,
                                        color = ActionTeal,
                                        fontSize = 15.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OwnerStatusBadge(statusUpper)
                                }
                            }

                            // One-Tap WhatsApp Customer & Call Customer Buttons
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        if (customerPhone.isNotBlank()) {
                                            val msg = MtanavStrings.ownerOrderWhatsAppMessage(
                                                customerName = ord.customerName,
                                                orderId = ord.id,
                                                shopName = ord.businessName,
                                                lang = language
                                            )
                                            locationNavigator.openWhatsApp(customerPhone, msg)
                                        }
                                    },
                                    enabled = customerPhone.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = OwnerWhatsAppGreen),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.weight(1f).height(40.dp)
                                ) {
                                    Icon(MtanavIcons.Chat, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = MtanavStrings.whatsappCustomer(language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SurfaceWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = { if (customerPhone.isNotBlank()) locationNavigator.openPhoneCall(customerPhone) },
                                    enabled = customerPhone.isNotBlank(),
                                    border = BorderStroke(1.dp, AuthPrimaryGreen),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.weight(1f).height(40.dp)
                                ) {
                                    Icon(MtanavIcons.Phone, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = MtanavStrings.callCustomer(language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AuthPrimaryGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Status Buttons: Accept | Ready | Complete | Cancel
                            if (!isFinal) {
                                HorizontalDivider(color = Border)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (isPending) {
                                        Button(
                                            onClick = {
                                                coroutineScope.launch {
                                                    repository.updateOrderStatus(ord.id, "CONFIRMED")
                                                    onMessageChanged(if (language == AppLanguage.SW) "Oda #${ord.id} imekubaliwa." else "Order #${ord.id} accepted.")
                                                    onStatusChanged()
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            modifier = Modifier.weight(1f).height(36.dp)
                                        ) {
                                            Text(MtanavStrings.acceptAction(language), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }

                                    if (statusUpper != "READY_FOR_PICKUP") {
                                        Button(
                                            onClick = {
                                                coroutineScope.launch {
                                                    repository.updateOrderStatus(ord.id, "READY_FOR_PICKUP")
                                                    onMessageChanged(if (language == AppLanguage.SW) "Oda #${ord.id} iko tayari!" else "Order #${ord.id} marked ready.")
                                                    onStatusChanged()
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = ActionTeal),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            modifier = Modifier.weight(1f).height(36.dp)
                                        ) {
                                            Text(MtanavStrings.readyAction(language), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                coroutineScope.launch {
                                                    repository.updateOrderStatus(ord.id, "COMPLETED")
                                                    onMessageChanged(if (language == AppLanguage.SW) "Oda #${ord.id} imekamilika!" else "Order #${ord.id} completed.")
                                                    onStatusChanged()
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            modifier = Modifier.weight(1f).height(36.dp)
                                        ) {
                                            Text(MtanavStrings.completeAction(language), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                repository.updateOrderStatus(ord.id, "CANCELLED")
                                                onMessageChanged(if (language == AppLanguage.SW) "Oda #${ord.id} imeghairiwa." else "Order #${ord.id} cancelled.")
                                                onStatusChanged()
                                            }
                                        },
                                        border = BorderStroke(1.dp, ErrorRed),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(0.9f).height(36.dp)
                                    ) {
                                        Text(MtanavStrings.cancelAction(language), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = ErrorRed, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (bookings.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(32.dp).fillMaxWidth()) {
                        Text(
                            text = if (language == AppLanguage.SW) "Hakuna miadi ya huduma bado." else "No service bookings yet.",
                            color = TextSecondary,
                            fontSize = 13.5.sp
                        )
                    }
                }
            } else {
                bookings.forEach { b ->
                    val rawCustomerPhone = b.customerPhone?.takeIf { it.isNotBlank() }
                    val customerPhone = rawCustomerPhone?.let { MtanavStrings.normalizeTzPhone(it) } ?: ""
                    val statusUpper = b.bookingStatus.uppercase()
                    val isFinal = statusUpper == "COMPLETED" || statusUpper == "CANCELLED"
                    val isPending = statusUpper == "PENDING" || statusUpper == "UPCOMING"

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, Border),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${b.serviceName} • ${b.customerName}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                    Text("${b.bookingDate} • ${b.bookingTime}", fontSize = 12.5.sp, color = TextSecondary)
                                    b.notes?.takeIf { it.isNotBlank() }?.let { note ->
                                        Text(note, fontSize = 12.sp, color = TextSecondary)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(FormattingUtils.formatTsh(b.price), fontWeight = FontWeight.Black, color = ActionTeal, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OwnerStatusBadge(statusUpper)
                                }
                            }

                            // One-Tap WhatsApp Customer & Call Customer Buttons
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        if (customerPhone.isNotBlank()) {
                                            val msg = MtanavStrings.ownerBookingWhatsAppMessage(
                                                customerName = b.customerName,
                                                serviceName = b.serviceName,
                                                date = b.bookingDate,
                                                time = b.bookingTime,
                                                shopName = b.businessName,
                                                lang = language
                                            )
                                            locationNavigator.openWhatsApp(customerPhone, msg)
                                        }
                                    },
                                    enabled = customerPhone.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = OwnerWhatsAppGreen),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.weight(1f).height(40.dp)
                                ) {
                                    Icon(MtanavIcons.Chat, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = MtanavStrings.whatsappCustomer(language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SurfaceWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = { if (customerPhone.isNotBlank()) locationNavigator.openPhoneCall(customerPhone) },
                                    enabled = customerPhone.isNotBlank(),
                                    border = BorderStroke(1.dp, AuthPrimaryGreen),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.weight(1f).height(40.dp)
                                ) {
                                    Icon(MtanavIcons.Phone, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = MtanavStrings.callCustomer(language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AuthPrimaryGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (!isFinal) {
                                HorizontalDivider(color = Border)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (isPending) {
                                        Button(
                                            onClick = {
                                                coroutineScope.launch {
                                                    repository.updateBookingStatus(b.id, "CONFIRMED")
                                                    onMessageChanged(if (language == AppLanguage.SW) "Miadi #${b.id} imekubaliwa." else "Booking #${b.id} accepted.")
                                                    onStatusChanged()
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier.weight(1f).height(36.dp)
                                        ) {
                                            Text(MtanavStrings.acceptAction(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            coroutineScope.launch {
                                                repository.updateBookingStatus(b.id, "COMPLETED")
                                                onMessageChanged(if (language == AppLanguage.SW) "Miadi #${b.id} imekamilika!" else "Booking #${b.id} marked ready / completed.")
                                                onStatusChanged()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ActionTeal),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(1.2f).height(36.dp)
                                    ) {
                                        Text(MtanavStrings.completeAction(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                repository.updateBookingStatus(b.id, "CANCELLED")
                                                onMessageChanged(if (language == AppLanguage.SW) "Miadi #${b.id} imeghairiwa." else "Booking #${b.id} cancelled.")
                                                onStatusChanged()
                                            }
                                        },
                                        border = BorderStroke(1.dp, ErrorRed),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(0.9f).height(36.dp)
                                    ) {
                                        Text(MtanavStrings.cancelAction(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ErrorRed, maxLines = 1)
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
private fun OwnerStatusBadge(status: String) {
    val upper = status.uppercase()
    val (bg, fg) = when (upper) {
        "COMPLETED", "DELIVERED", "CONFIRMED", "VERIFIED" -> SuccessGreen.copy(alpha = 0.14f) to SuccessGreen
        "CANCELLED", "REJECTED" -> ErrorRed.copy(alpha = 0.13f) to ErrorRed
        "PENDING", "UPCOMING" -> HighlightGold.copy(alpha = 0.22f) to Warning
        else -> PrimaryLight to AuthPrimaryGreen
    }
    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
        Text(
            text = upper,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

// ==========================================
// 4. MESSAGES (CUSTOMER CHATS & REPLIES)
// ==========================================

@Composable
private fun OwnerMessagesContent(
    repository: MtanavRepository,
    targetConversationId: Long?,
    language: AppLanguage
) {
    var conversations by remember { mutableStateOf<List<ConversationDto>>(emptyList()) }
    var selectedConversation by remember { mutableStateOf<ConversationDto?>(null) }
    var messages by remember { mutableStateOf<List<MessageDto>>(emptyList()) }
    var replyText by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    fun loadConversations() {
        coroutineScope.launch {
            try {
                val list = repository.getConversations()
                conversations = list
                if (targetConversationId != null) {
                    selectedConversation = list.firstOrNull { it.id == targetConversationId }
                } else if (list.isNotEmpty() && selectedConversation == null) {
                    selectedConversation = list.first()
                }
            } catch (_: Exception) { /* ignored */ }
        }
    }

    LaunchedEffect(Unit) { loadConversations() }

    LaunchedEffect(selectedConversation) {
        selectedConversation?.let { conv ->
            try {
                messages = repository.getMessages(conv.id)
                repository.markConversationRead(conv.id)
            } catch (_: Exception) { /* ignored */ }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${MtanavStrings.tabMessages(language)} (${conversations.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = AuthPrimaryGreen
                )

                if (conversations.isEmpty()) {
                    Text(
                        text = if (language == AppLanguage.SW) "Hakuna ujumbe wa wateja bado." else "No customer messages yet.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                } else {
                    conversations.forEach { conv ->
                        val isSelected = selectedConversation?.id == conv.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) PrimaryLight else AppBackground,
                            border = BorderStroke(1.dp, if (isSelected) AuthPrimaryGreen else Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedConversation = conv }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = conv.customerName ?: "Customer #${conv.customerId}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = conv.lastMessageContent ?: "",
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (conv.unreadCount > 0) {
                                    Surface(shape = CircleShape, color = AuthPrimaryGreen) {
                                        Text(
                                            text = "${conv.unreadCount}",
                                            color = SurfaceWhite,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        selectedConversation?.let { conv ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = conv.customerName ?: "Customer #${conv.customerId}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = AuthPrimaryGreen
                    )
                    HorizontalDivider(color = Border)

                    if (messages.isEmpty()) {
                        Text(
                            text = if (language == AppLanguage.SW) "Anza mazungumzo hapa chini." else "Start replying below.",
                            fontSize = 12.5.sp,
                            color = TextSecondary
                        )
                    } else {
                        messages.forEach { msg ->
                            val fromOwner = msg.senderRole.equals("SHOP_OWNER", ignoreCase = true)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (fromOwner) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (fromOwner) AuthPrimaryGreen else AppBackground,
                                    modifier = Modifier.widthIn(max = 280.dp)
                                ) {
                                    Text(
                                        text = msg.content,
                                        color = if (fromOwner) SurfaceWhite else TextPrimary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            placeholder = { Text(MtanavStrings.typeMessagePlaceholder(language)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val text = replyText.trim()
                                if (text.isNotEmpty()) {
                                    coroutineScope.launch {
                                        try {
                                            repository.sendMessage(conv.id, text)
                                            replyText = ""
                                            messages = repository.getMessages(conv.id)
                                        } catch (_: Exception) { /* ignored */ }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(MtanavIcons.Send, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. GROW & JOBS (SUB-TABS: PROMOTIONS | LOCAL JOBS)
// ==========================================

@Composable
private fun OwnerGrowAndJobsContent(
    activeSubTab: GrowSubTab,
    onSubTabChange: (GrowSubTab) -> Unit,
    business: BusinessDto?,
    products: List<BusinessProductDto>,
    services: List<BusinessServiceDto>,
    promotions: List<PromotionDto>,
    language: AppLanguage,
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onRefreshData: () -> Unit,
    onMessageChanged: (String?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OwnerSubTabBar(
            tabs = listOf(
                MtanavStrings.promotions(language),
                MtanavStrings.localJobs(language)
            ),
            selectedIndex = activeSubTab.ordinal,
            onSelect = { idx -> onSubTabChange(GrowSubTab.entries[idx]) }
        )

        when (activeSubTab) {
            GrowSubTab.Promotions -> OwnerPromotionsSubContent(
                business = business,
                products = products,
                services = services,
                promotions = promotions,
                language = language,
                repository = repository,
                onRefreshData = onRefreshData,
                onMessageChanged = onMessageChanged
            )

            GrowSubTab.LocalJobs -> OwnerJobsSubContent(
                business = business,
                language = language,
                repository = repository,
                locationNavigator = locationNavigator,
                onMessageChanged = onMessageChanged
            )
        }
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
private fun OwnerPromotionsSubContent(
    business: BusinessDto?,
    products: List<BusinessProductDto>,
    services: List<BusinessServiceDto>,
    promotions: List<PromotionDto>,
    language: AppLanguage,
    repository: MtanavRepository,
    onRefreshData: () -> Unit,
    onMessageChanged: (String?) -> Unit
) {
    var showCreateModal by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("General") }
    var originalPriceInput by remember { mutableStateOf("") }
    var promoPriceInput by remember { mutableStateOf("") }
    var termsInput by remember { mutableStateOf("") }
    var bannerPhotoUrl by remember { mutableStateOf<String?>(null) }
    var bannerSizeKb by remember { mutableStateOf<Int?>(null) }

    val coroutineScope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (language == AppLanguage.SW) "Ofa & Matangazo" else "Promotions",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = AuthPrimaryGreen
                )
                Text(
                    text = if (language == AppLanguage.SW) "Ofa ${promotions.size} zinazoendelea" else "${promotions.size} active offers",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }

            Button(
                onClick = { showCreateModal = true },
                colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(MtanavIcons.Add, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (language == AppLanguage.SW) "Weka Ofa" else "Create Promotion",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        if (promotions.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(28.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(MtanavIcons.LocalOffer, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (language == AppLanguage.SW) "Hakuna ofa zinazoendelea bado" else "No promotions running yet",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (language == AppLanguage.SW) {
                            "Tangaza punguzo la bei ili wateja wa karibu waone duka lako haraka."
                        } else {
                            "Post a discount or special offer to attract nearby buyers on the map."
                        },
                        fontSize = 12.5.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { showCreateModal = true },
                        colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(MtanavIcons.Add, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(if (language == AppLanguage.SW) "Weka Ofa ya Kwanza" else "Create First Promotion", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            promotions.forEach { promo ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(promo.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                Text(promo.description, fontSize = 12.sp, color = TextSecondary)
                            }
                            OwnerStatusBadge(promo.status)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (language == AppLanguage.SW) "Bei ya Ofa" else "Offer Price"}: ${FormattingUtils.formatTsh(promo.promotionalPrice ?: 0.0)}",
                                fontWeight = FontWeight.Black,
                                color = ActionTeal,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "${promo.impressionsCount} views • ${promo.clicksCount} clicks",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        if (showCreateModal) {
            AlertDialog(
                onDismissRequest = { showCreateModal = false },
                title = {
                    Text(
                        text = if (language == AppLanguage.SW) "Weka Ofa Mpya" else "Create Promotion",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = AuthPrimaryGreen
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        PhotoUploadField(
                            photoUrl = bannerPhotoUrl,
                            sizeKb = bannerSizeKb,
                            label = if (language == AppLanguage.SW) "Picha ya Ofa" else "Offer Photo",
                            language = language,
                            onPhotoPicked = {
                                bannerPhotoUrl = it.dataUrl
                                bannerSizeKb = it.sizeKb
                            },
                            onRemovePhoto = {
                                bannerPhotoUrl = null
                                bannerSizeKb = null
                            }
                        )
                        OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text(if (language == AppLanguage.SW) "Kichwa cha Ofa" else "Offer Title") }, placeholder = { Text("e.g. Weekend 20% Off") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = descInput, onValueChange = { descInput = it }, label = { Text(if (language == AppLanguage.SW) "Maelezo" else "Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(value = originalPriceInput, onValueChange = { originalPriceInput = it }, label = { Text(if (language == AppLanguage.SW) "Bei ya Awali (TSh)" else "Original (TSh)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = promoPriceInput, onValueChange = { promoPriceInput = it }, label = { Text(if (language == AppLanguage.SW) "Bei ya Ofa (TSh)" else "Offer (TSh)") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = termsInput, onValueChange = { termsInput = it }, label = { Text(if (language == AppLanguage.SW) "Masharti (Si Lazima)" else "Terms (Optional)") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                business?.let { b ->
                                    repository.createPromotion(
                                        CreatePromotionRequest(
                                            businessId = b.id,
                                            title = titleInput.trim(),
                                            description = descInput.trim(),
                                            category = categoryInput,
                                            originalPrice = originalPriceInput.replace(",", "").toDoubleOrNull(),
                                            promotionalPrice = promoPriceInput.replace(",", "").toDoubleOrNull(),
                                            termsAndConditions = termsInput.trim(),
                                            imageUrl = bannerPhotoUrl
                                        )
                                    )
                                    showCreateModal = false
                                    onMessageChanged(if (language == AppLanguage.SW) "Ofa imechapishwa!" else "Promotion published!")
                                    onRefreshData()
                                }
                            }
                        },
                        enabled = titleInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen)
                    ) { Text(if (language == AppLanguage.SW) "Chapisha Ofa" else "Publish Offer", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateModal = false }) { Text(MtanavStrings.cancelAction(language)) }
                }
            )
        }
    }
}

@Composable
private fun OwnerJobsSubContent(
    business: BusinessDto?,
    language: AppLanguage,
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onMessageChanged: (String?) -> Unit
) {
    var ownerJobs by remember { mutableStateOf<List<JobDto>>(emptyList()) }
    var showCreateDialog by remember { mutableStateOf(false) }

    var titleInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("Delivery") }
    var employmentTypeInput by remember { mutableStateOf("FULL_TIME") }
    var payFrequencyInput by remember { mutableStateOf("MONTHLY") }
    var descInput by remember { mutableStateOf("") }
    var locationInput by remember { mutableStateOf(business?.address ?: "Dar es Salaam") }
    var salaryMinInput by remember { mutableStateOf("300000") }
    var salaryMaxInput by remember { mutableStateOf("450000") }
    var deadlineDaysInput by remember { mutableStateOf(14L) }
    var allowDirectContact by remember { mutableStateOf(true) }
    var contactPhoneInput by remember { mutableStateOf(business?.phone ?: "") }
    var isUrgent by remember { mutableStateOf(false) }
    var startsToday by remember { mutableStateOf(false) }
    var qualificationsInput by remember { mutableStateOf("") }
    var jobGeoStatus by remember { mutableStateOf<String?>(null) }
    var isLocatingJob by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    fun loadJobs() {
        coroutineScope.launch {
            try {
                ownerJobs = repository.getOwnerJobs()
            } catch (_: Exception) { /* ignored */ }
        }
    }

    LaunchedEffect(Unit) { loadJobs() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${MtanavStrings.localJobs(language)} (${ownerJobs.size})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = AuthPrimaryGreen
                )
                Text(
                    text = if (language == AppLanguage.SW) "Ajiri wafanyakazi na madereva wa karibu" else "Hire local staff and delivery riders",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }

            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(MtanavIcons.Add, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(if (language == AppLanguage.SW) "Tangaza Kazi" else "Post Job", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        if (ownerJobs.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(28.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(MtanavIcons.Work, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (language == AppLanguage.SW) "Bado hujatangaza kazi yoyote" else "No jobs posted yet",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (language == AppLanguage.SW) "Bofya 'Tangaza Kazi' kupata wasaidizi wa duka au bodaboda." else "Tap 'Post Job' to find shop assistants or local riders.",
                        fontSize = 12.5.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            ownerJobs.forEach { job ->
                val statusInfo = FormattingUtils.getJobStatusInfo(job)
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(job.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                            Text(FormattingUtils.formatJobCompensation(job), fontWeight = FontWeight.Black, color = ActionTeal, fontSize = 12.5.sp)
                        }
                        Text("${if (language == AppLanguage.SW) "Eneo" else "Location"}: ${job.location}", fontSize = 12.sp, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (statusInfo.isExpired) {
                                Surface(shape = RoundedCornerShape(4.dp), color = ErrorRed.copy(alpha = 0.14f)) {
                                    Text("CLOSED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ErrorRed, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            } else if (job.startsToday || job.isUrgent) {
                                Surface(shape = RoundedCornerShape(4.dp), color = HighlightGold.copy(alpha = 0.25f)) {
                                    Text(if (job.startsToday) "STARTS TODAY" else "URGENT", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Warning, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            if (job.allowDirectContact) {
                                Surface(shape = RoundedCornerShape(4.dp), color = SuccessGreen.copy(alpha = 0.14f)) {
                                    Text("WhatsApp / Call ON", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SuccessGreen, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCreateDialog) {
            val jobCategories = listOf(
                "Delivery",
                "Shop Assistant",
                "Casual / Vibarua",
                "Repairs & Fundi",
                "Hospitality",
                "Tech",
                "Office"
            )
            val jobTypes = listOf(
                "Full-time" to "FULL_TIME",
                "Part-time" to "PART_TIME",
                "Casual" to "CASUAL",
                "Contract" to "CONTRACT"
            )

            AlertDialog(
                onDismissRequest = { showCreateDialog = false },
                containerColor = SurfaceWhite,
                title = { Text(if (language == AppLanguage.SW) "Tangaza Kazi Mpya" else "Post Local Job", fontSize = 16.sp, fontWeight = FontWeight.Black, color = AuthPrimaryGreen) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text(if (language == AppLanguage.SW) "Jina la Kazi *" else "Job Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        Text(if (language == AppLanguage.SW) "Kundi la Kazi" else "Category", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            jobCategories.forEach { cat ->
                                val selected = categoryInput == cat
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) AuthPrimaryGreen else AppBackground,
                                    border = BorderStroke(1.dp, if (selected) AuthPrimaryGreen else Border),
                                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { categoryInput = cat }
                                ) {
                                    Text(cat, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (selected) SurfaceWhite else TextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                }
                            }
                        }

                        Text(if (language == AppLanguage.SW) "Aina ya Kazi" else "Job Type", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            jobTypes.forEach { (label, code) ->
                                val selected = employmentTypeInput == code
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) AuthPrimaryGreen else SurfaceWhite,
                                    border = BorderStroke(1.dp, if (selected) AuthPrimaryGreen else AuthInputBorder),
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                        employmentTypeInput = code
                                        if (code == "CASUAL") payFrequencyInput = "DAILY"
                                    }
                                ) {
                                    Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (selected) SurfaceWhite else TextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                }
                            }
                        }

                        Text(if (language == AppLanguage.SW) "Muda wa Malipo" else "Pay Frequency", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("Daily Pay" to "DAILY", "Monthly Pay" to "MONTHLY").forEach { (label, freq) ->
                                val selected = payFrequencyInput == freq
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) PrimaryLight else SurfaceWhite,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) AuthPrimaryGreen else AuthInputBorder),
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { payFrequencyInput = freq }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (selected) AuthPrimaryGreen else TextPrimary)
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(value = salaryMinInput, onValueChange = { salaryMinInput = it }, label = { Text(if (language == AppLanguage.SW) "Chini (TSh)" else "Min Pay (TSh)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = salaryMaxInput, onValueChange = { salaryMaxInput = it }, label = { Text(if (language == AppLanguage.SW) "Juu (TSh)" else "Max Pay (TSh)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }

                        OutlinedTextField(value = descInput, onValueChange = { descInput = it }, label = { Text(if (language == AppLanguage.SW) "Maelezo ya Kazi" else "Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = locationInput, onValueChange = { locationInput = it }, label = { Text(if (language == AppLanguage.SW) "Eneo" else "Location") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = {
                                    isLocatingJob = true
                                    locationNavigator.getCurrentLocation(
                                        onSuccess = { lat, lng ->
                                            locationNavigator.reverseGeocode(lat, lng) { area, _ ->
                                                isLocatingJob = false
                                                if (!area.isNullOrBlank()) locationInput = area
                                                jobGeoStatus = if (language == AppLanguage.SW) "GPS imehifadhiwa" else "GPS pinned"
                                            }
                                        },
                                        onError = { err ->
                                            isLocatingJob = false
                                            jobGeoStatus = err
                                        }
                                    )
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) { Text(if (isLocatingJob) "..." else "GPS", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                        jobGeoStatus?.let { Text(it, fontSize = 11.sp, color = SuccessGreen, fontWeight = FontWeight.Bold) }

                        Text(if (language == AppLanguage.SW) "Mwisho wa Maombi" else "Application Deadline", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(3L to "3d", 7L to "7d", 14L to "14d", 30L to "30d").forEach { (days, lbl) ->
                                val selected = deadlineDaysInput == days
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) AuthPrimaryGreen else SurfaceWhite,
                                    border = BorderStroke(1.dp, if (selected) AuthPrimaryGreen else AuthInputBorder),
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { deadlineDaysInput = days }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                                        Text(lbl, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (selected) SurfaceWhite else TextPrimary)
                                    }
                                }
                            }
                        }

                        // Employer Contact Toggle: Allow Direct WhatsApp / Call
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PrimaryLight.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SettingsToggleRow(
                                    title = if (language == AppLanguage.SW) "Ruhusu WhatsApp / Kupigiwa Simu Moja kwa Moja" else "Allow Direct WhatsApp / Call",
                                    subtitle = if (language == AppLanguage.SW) "Waombaji wanaweza kuwasiliana nawe moja kwa moja." else "Show green WhatsApp & Call buttons on this job.",
                                    checked = allowDirectContact,
                                    onCheckedChange = { allowDirectContact = it }
                                )
                                if (allowDirectContact) {
                                    OutlinedTextField(
                                        value = contactPhoneInput,
                                        onValueChange = { contactPhoneInput = it },
                                        label = { Text(if (language == AppLanguage.SW) "Namba ya WhatsApp / Simu" else "Contact Phone / WhatsApp") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Urgent / Starts Today toggle
                        SettingsToggleRow(
                            title = if (language == AppLanguage.SW) "Haraka / Inaanza Leo" else "Urgent / Starts Today",
                            subtitle = if (language == AppLanguage.SW) "Onyesha beji ya dhahabu na weka tangazo juu." else "Highlight with gold badge and pin near top.",
                            checked = isUrgent || startsToday,
                            onCheckedChange = { checked ->
                                isUrgent = checked
                                startsToday = checked
                            }
                        )

                        OutlinedTextField(value = qualificationsInput, onValueChange = { qualificationsInput = it }, label = { Text(if (language == AppLanguage.SW) "Sifa (Si Lazima)" else "Requirements (Optional)") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val minAmt = salaryMinInput.replace(",", "").toDoubleOrNull()
                                val maxAmt = salaryMaxInput.replace(",", "").toDoubleOrNull()
                                val budget = minAmt ?: maxAmt ?: 350000.0
                                val deadlineIso = "${FormattingUtils.formatIsoDateDaysFromNow(deadlineDaysInput)}T23:59:59Z"
                                repository.createJob(
                                    CreateJobRequest(
                                        title = titleInput.trim(),
                                        category = categoryInput.trim(),
                                        description = descInput.trim().ifBlank { titleInput.trim() },
                                        location = locationInput.trim().ifBlank { business?.address ?: "Dar es Salaam" },
                                        budgetAmount = budget,
                                        businessId = business?.id,
                                        employmentType = employmentTypeInput,
                                        payType = payFrequencyInput,
                                        payAmountMin = minAmt,
                                        payAmountMax = maxAmt,
                                        payFrequency = payFrequencyInput,
                                        applicationDeadline = deadlineIso,
                                        qualifications = qualificationsInput.trim().ifBlank { null },
                                        allowDirectContact = allowDirectContact,
                                        isUrgent = isUrgent,
                                        startsToday = startsToday,
                                        contactPhone = contactPhoneInput.trim().ifBlank { null }
                                    )
                                )
                                onMessageChanged(if (language == AppLanguage.SW) "Kazi imechapishwa!" else "Job posted successfully!")
                                showCreateDialog = false
                                loadJobs()
                            }
                        },
                        enabled = titleInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen)
                    ) { Text(if (language == AppLanguage.SW) "Chapisha Kazi" else "Publish Job", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateDialog = false }) { Text(MtanavStrings.cancelAction(language)) }
                }
            )
        }
    }
}

// ==========================================
// 6. SHOP PROFILE & SETTINGS (PROFILE + VERIFICATION | PAYMENTS | SETTINGS)
// ==========================================

@Composable
private fun OwnerShopProfileAndSettingsContent(
    activeSubTab: ShopProfileSubTab,
    onSubTabChange: (ShopProfileSubTab) -> Unit,
    business: BusinessDto?,
    photoUsage: PhotoUsageDto?,
    orders: List<OrderDto>,
    bookings: List<BookingDto>,
    language: AppLanguage,
    locationNavigator: LocationNavigator,
    repository: MtanavRepository,
    onRefreshData: () -> Unit,
    onMessageChanged: (String?) -> Unit,
    onLogoutClicked: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OwnerSubTabBar(
            tabs = listOf(
                if (language == AppLanguage.SW) "Wasifu" else "Profile",
                MtanavStrings.subTabVerification(language),
                if (language == AppLanguage.SW) "Malipo" else "Payments",
                if (language == AppLanguage.SW) "Mipangilio" else "Settings"
            ),
            selectedIndex = activeSubTab.ordinal,
            onSelect = { idx -> onSubTabChange(ShopProfileSubTab.entries[idx]) }
        )

        when (activeSubTab) {
            ShopProfileSubTab.Profile -> OwnerShopProfileSubContent(
                business = business,
                photoUsage = photoUsage,
                language = language,
                locationNavigator = locationNavigator,
                repository = repository,
                onRefreshData = onRefreshData,
                onMessageChanged = onMessageChanged
            )

            ShopProfileSubTab.Verification -> OwnerShopVerificationSubContent(
                business = business,
                language = language,
                repository = repository,
                onRefreshData = onRefreshData,
                onMessageChanged = onMessageChanged
            )

            ShopProfileSubTab.Payments -> OwnerSalesAndPaymentsSubContent(
                orders = orders,
                bookings = bookings,
                language = language
            )

            ShopProfileSubTab.Settings -> OwnerSettingsSubContent(
                business = business,
                language = language,
                repository = repository,
                onMessageChanged = onMessageChanged,
                onLogoutClicked = onLogoutClicked
            )
        }
    }
}

@Composable
private fun OwnerShopVerificationSubContent(
    business: BusinessDto?,
    language: AppLanguage,
    repository: MtanavRepository,
    onRefreshData: () -> Unit,
    onMessageChanged: (String?) -> Unit
) {
    if (business == null) {
        Text(if (language == AppLanguage.SW) "Chagua duka kwanza." else "Select a shop first.")
        return
    }

    var idType by remember(business.id) { mutableStateOf(business.verificationIdType ?: "NIDA") }
    var idNumber by remember(business.id) { mutableStateOf(business.verificationIdNumber ?: "") }
    var evidencePhotoUrl by remember(business.id) { mutableStateOf(business.verificationPhotoUrl) }
    var evidencePhotoSizeKb by remember { mutableStateOf<Int?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    val statusColor = when (business.verificationStatus.uppercase()) {
        "VERIFIED" -> SuccessGreen
        "PENDING" -> Warning
        "REJECTED" -> ErrorRed
        else -> TextSecondary
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(MtanavIcons.VerifiedShield, contentDescription = null, tint = statusColor, modifier = Modifier.size(22.dp))
                    Text(
                        text = if (language == AppLanguage.SW) "Uthibitisho wa Duka" else "Shop Verification",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = AuthPrimaryGreen
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.14f)) {
                    Text(
                        text = business.verificationStatus,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = if (language == AppLanguage.SW) {
                    "Maduka yaliyothibitishwa yanapata kipaumbele kwenye utafutaji na alama ya Uthibitisho. Tuma NIDA, TIN, au picha ya mbele ya duka lako."
                } else {
                    "Verified shops get a trust badge and a ranking boost on the map. Submit NIDA, TIN, or a shop-front photo with GPS."
                },
                fontSize = 12.5.sp,
                color = TextSecondary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "NIDA" to "NIDA",
                    "TIN" to "TIN",
                    "SHOP_FRONT_PHOTO" to (if (language == AppLanguage.SW) "Picha ya Duka" else "Shop Photo")
                ).forEach { (key, label) ->
                    val selected = idType == key
                    Button(
                        onClick = { idType = key },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) AuthPrimaryGreen else AppBackground,
                            contentColor = if (selected) SurfaceWhite else TextPrimary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            if (idType == "NIDA" || idType == "TIN") {
                OutlinedTextField(
                    value = idNumber,
                    onValueChange = { idNumber = it; formError = null },
                    label = { Text(if (idType == "NIDA") "NIDA Number" else "TIN Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            PhotoUploadField(
                photoUrl = evidencePhotoUrl,
                onPhotoPicked = { picked ->
                    evidencePhotoUrl = picked.dataUrl
                    evidencePhotoSizeKb = picked.sizeKb
                    formError = null
                },
                onRemovePhoto = if (!evidencePhotoUrl.isNullOrBlank()) {
                    { evidencePhotoUrl = null; evidencePhotoSizeKb = null }
                } else null,
                label = if (language == AppLanguage.SW) {
                    "Picha ya Uthibitisho (Duka / Kitambulisho)"
                } else {
                    "Verification Photo (Shop Front / ID)"
                },
                sizeKb = evidencePhotoSizeKb,
                language = language
            )

            Text(
                text = "GPS: ${business.latitude}, ${business.longitude}",
                fontSize = 11.5.sp,
                color = TextSecondary
            )

            formError?.let { err ->
                Text(err, color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    val needsId = idType == "NIDA" || idType == "TIN"
                    if (needsId && idNumber.isBlank() && evidencePhotoUrl.isNullOrBlank()) {
                        formError = if (language == AppLanguage.SW) "Weka namba au pakia picha." else "Enter your ID number or upload a photo."
                        return@Button
                    }
                    if (!needsId && evidencePhotoUrl.isNullOrBlank()) {
                        formError = if (language == AppLanguage.SW) "Tafadhali pakia picha ya mbele ya duka." else "Please upload a shop-front photo."
                        return@Button
                    }
                    coroutineScope.launch {
                        isSubmitting = true
                        formError = null
                        try {
                            repository.submitBusinessVerification(
                                businessId = business.id,
                                idType = idType,
                                idNumber = idNumber.trim().ifBlank { null },
                                photoUrl = evidencePhotoUrl,
                                latitude = business.latitude,
                                longitude = business.longitude
                            )
                            onMessageChanged(
                                if (language == AppLanguage.SW) "Maombi ya uthibitisho yametumwa!" else "Verification submitted for review!"
                            )
                            onRefreshData()
                        } catch (e: Throwable) {
                            formError = e.message ?: "Failed to submit verification."
                        } finally {
                            isSubmitting = false
                        }
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text(
                    text = if (isSubmitting) "..." else if (language == AppLanguage.SW) "Tuma Maombi ya Uthibitisho" else "Submit for Verification",
                    fontWeight = FontWeight.Bold,
                    color = SurfaceWhite
                )
            }
        }
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
private fun OwnerShopProfileSubContent(
    business: BusinessDto?,
    photoUsage: PhotoUsageDto?,
    language: AppLanguage,
    locationNavigator: LocationNavigator,
    repository: MtanavRepository,
    onRefreshData: () -> Unit,
    onMessageChanged: (String?) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    // Auto-fill from signup details so owners never have to re-type them
    val signupDraft = remember { repository.getLastSignupShopProfile() }
    val userPhone = repository.currentUser?.phoneNumber.orEmpty()

    var shopName by remember(business?.id) {
        mutableStateOf(business?.name?.takeIf { it.isNotBlank() } ?: signupDraft?.shopName.orEmpty())
    }
    var shopTagline by remember(business?.id) {
        mutableStateOf(business?.description.orEmpty())
    }
    var shopAddress by remember(business?.id) {
        mutableStateOf(business?.address?.takeIf { it.isNotBlank() } ?: signupDraft?.areaStreet.orEmpty())
    }
    var regionInput by remember(business?.id) {
        mutableStateOf(
            TanzaniaRegions.normalizeRegionName(
                business?.city?.takeIf { it.isNotBlank() } ?: signupDraft?.city
            )
        )
    }
    var districtInput by remember(business?.id) {
        val initialRegion = TanzaniaRegions.normalizeRegionName(
            business?.city?.takeIf { it.isNotBlank() } ?: signupDraft?.city
        )
        mutableStateOf(
            business?.region?.takeIf { it.isNotBlank() }
                ?: TanzaniaRegions.districtsFor(initialRegion).firstOrNull().orEmpty()
        )
    }
    val initialPhone = business?.phone?.takeIf { it.isNotBlank() }
        ?: signupDraft?.phoneNumber?.takeIf { it.isNotBlank() }
        ?: userPhone
    var shopPhone by remember(business?.id) { mutableStateOf(initialPhone) }
    var shopWhatsapp by remember(business?.id) {
        mutableStateOf(business?.whatsapp?.takeIf { it.isNotBlank() } ?: initialPhone)
    }
    var shopPhotoUrl by remember(business?.id) {
        mutableStateOf(business?.logoUrl ?: business?.imageUrls?.firstOrNull() ?: "")
    }
    var shopPhotoSizeKb by remember { mutableStateOf<Int?>(null) }
    var shopWebsiteUrl by remember(business?.id) { mutableStateOf(business?.websiteUrl.orEmpty()) }
    var operatingHours by remember(business?.id) {
        mutableStateOf(business?.openingHours?.takeIf { it.isNotBlank() } ?: "Mon–Sat: 08:00 – 20:00")
    }
    var supportsDelivery by remember(business?.id) { mutableStateOf(business?.supportsDelivery ?: true) }
    var supportsPickup by remember(business?.id) { mutableStateOf(business?.supportsPickup ?: true) }
    var shipsNationwide by remember(business?.id) { mutableStateOf(business?.shipsNationwide ?: false) }
    var isShopPublished by remember(business?.id, business?.isPublished) { mutableStateOf(business?.isPublished ?: true) }

    var lat by remember(business?.id) { mutableStateOf(business?.latitude ?: signupDraft?.latitude ?: -6.8182) }
    var lng by remember(business?.id) { mutableStateOf(business?.longitude ?: signupDraft?.longitude ?: 39.2778) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }
    var isLocating by remember { mutableStateOf(false) }

    var isUploadingGallery by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    val pickCoverPhoto = rememberPhotoPicker(
        onPhotoPicked = { picked ->
            shopPhotoUrl = picked.dataUrl
            shopPhotoSizeKb = picked.sizeKb
        }
    )

    val pickGalleryPhoto = rememberPhotoPicker(
        onPhotoPicked = { picked ->
            val biz = business ?: return@rememberPhotoPicker
            isUploadingGallery = true
            coroutineScope.launch {
                try {
                    repository.addBusinessPhoto(biz.id, picked.dataUrl)
                    onMessageChanged(
                        if (language == AppLanguage.SW) "Picha ya duka imepakiwa (${picked.sizeKb} KB)!" else "Shop photo uploaded (${picked.sizeKb} KB)!"
                    )
                    onRefreshData()
                } catch (_: Exception) {
                    saveError = if (language == AppLanguage.SW) "Imeshindwa kupakia picha." else "Failed to upload photo."
                } finally {
                    isUploadingGallery = false
                }
            }
        }
    )

    val verificationStatus = (business?.verificationStatus ?: "PENDING").uppercase()
    val isVerified = verificationStatus == "VERIFIED"

    fun saveProfile(publishNow: Boolean) {
        isSaving = true
        saveError = null
        coroutineScope.launch {
            try {
                business?.let { b ->
                    repository.updateBusinessProfile(
                        businessId = b.id,
                        name = shopName.trim(),
                        description = shopTagline.trim(),
                        address = shopAddress.trim(),
                        phone = shopPhone.ifBlank { shopWhatsapp }.trim(),
                        logoUrl = shopPhotoUrl.ifBlank { null },
                        websiteUrl = shopWebsiteUrl.ifBlank { null },
                        city = regionInput.trim(),
                        region = districtInput.trim().ifBlank { null },
                        supportsDelivery = supportsDelivery,
                        supportsPickup = supportsPickup,
                        shipsNationwide = shipsNationwide,
                        latitude = lat,
                        longitude = lng,
                        whatsapp = shopWhatsapp.ifBlank { shopPhone }.trim(),
                        openingHours = operatingHours.trim(),
                        isPublished = publishNow
                    )
                    isShopPublished = publishNow
                    onMessageChanged(
                        if (publishNow) {
                            if (language == AppLanguage.SW) "Duka lako limehifadhiwa na liko hewani!" else "Shop profile saved & live on the map!"
                        } else {
                            if (language == AppLanguage.SW) "Duka limehifadhiwa kama rasimu (limefichwa)." else "Saved as Draft (hidden from public map)."
                        }
                    )
                    onRefreshData()
                }
            } catch (_: Exception) {
                saveError = if (language == AppLanguage.SW) "Imeshindwa kuhifadhi taarifa." else "Failed to save profile."
            } finally {
                isSaving = false
            }
        }
    }

    // Constrained compact container (max-w-3xl = 768.dp)
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.widthIn(max = 768.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Status Strip: Verification + Live/Draft Status
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, if (isVerified) SuccessGreen.copy(alpha = 0.4f) else BrandGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = if (isVerified) SuccessGreen.copy(alpha = 0.14f) else BrandGold.copy(alpha = 0.2f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = MtanavIcons.Verified,
                                    contentDescription = null,
                                    tint = if (isVerified) SuccessGreen else Warning,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (language == AppLanguage.SW) "Hali ya Duka & Uthibitisho" else "Storefront & Verification",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = if (isShopPublished) {
                                    if (language == AppLanguage.SW) "Linaonekana kwa wateja kwenye ramani" else "Live — visible to customers on the map"
                                } else {
                                    if (language == AppLanguage.SW) "Rasimu — limefichwa mpaka uchapishe" else "Draft — hidden until you publish"
                                },
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isShopPublished) SuccessGreen.copy(alpha = 0.14f) else Color(0xFFFEF3C7)
                        ) {
                            Text(
                                text = if (isShopPublished) "LIVE" else "DRAFT",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isShopPublished) SuccessGreen else Color(0xFF92400E),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        OwnerStatusBadge(verificationStatus)
                    }
                }
            }

            // Compact, Friendly & Animated Shop Profile Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (language == AppLanguage.SW) "Taarifa za Duka Lako" else "Shop Profile",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = AuthPrimaryGreen
                        )
                        if (signupDraft != null && (signupDraft.shopName.isNotBlank() || signupDraft.phoneNumber.isNotBlank())) {
                            Surface(shape = RoundedCornerShape(999.dp), color = PrimaryLight) {
                                Text(
                                    text = if (language == AppLanguage.SW) "Imetolewa kwenye usajili" else "Auto-filled from signup",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AuthPrimaryGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // Compact h-32 (128.dp) Cover Photo Upload Card with Hover Lift
                    CompactCoverPhotoCard(
                        photoUrl = shopPhotoUrl.ifBlank { null },
                        sizeKb = shopPhotoSizeKb,
                        language = language,
                        onPickPhoto = { pickCoverPhoto() },
                        onRemovePhoto = {
                            shopPhotoUrl = ""
                            shopPhotoSizeKb = null
                        }
                    )

                    // Compact single-row gallery strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (language == AppLanguage.SW) "Picha za Duka (${business?.imageUrls?.size ?: 0})" else "Gallery (${business?.imageUrls?.size ?: 0})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        AnimatedScaleOutlinedButton(
                            onClick = { pickGalleryPhoto() },
                            enabled = !isUploadingGallery,
                            borderColor = AuthPrimaryGreen,
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(MtanavIcons.PhotoCamera, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isUploadingGallery) "..." else (if (language == AppLanguage.SW) "+ Picha" else "+ Add Photo"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AuthPrimaryGreen
                            )
                        }
                    }

                    if (business?.imageUrls?.isNotEmpty() == true) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            business.imageUrls.forEach { url ->
                                Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))) {
                                    AppImage(imageUrl = url, fallbackIcon = "shop", categoryType = "BUSINESS", modifier = Modifier.fillMaxSize())
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(ErrorRed)
                                            .clickable {
                                                coroutineScope.launch {
                                                    try {
                                                        repository.deleteBusinessPhotoUrl(business.id, url)
                                                        onRefreshData()
                                                    } catch (_: Exception) {}
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("×", color = SurfaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Border.copy(alpha = 0.7f))

                    // Responsive 2-Column Compact Animated Grid
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isTwoCol = maxWidth >= 540.dp

                        val nameField: @Composable (Modifier) -> Unit = { mod ->
                            CompactAnimatedTextField(
                                value = shopName,
                                onValueChange = { shopName = it },
                                label = MtanavStrings.shopBusinessName(language),
                                leadingIcon = MtanavIcons.Storefront,
                                modifier = mod
                            )
                        }
                        val taglineField: @Composable (Modifier) -> Unit = { mod ->
                            CompactAnimatedTextField(
                                value = shopTagline,
                                onValueChange = { shopTagline = it },
                                label = if (language == AppLanguage.SW) "Unauza Nini?" else "What You Sell",
                                leadingIcon = MtanavIcons.ShoppingBag,
                                modifier = mod
                            )
                        }
                        val areaField: @Composable (Modifier) -> Unit = { mod ->
                            CompactAnimatedTextField(
                                value = shopAddress,
                                onValueChange = { shopAddress = it },
                                label = MtanavStrings.areaStreet(language),
                                leadingIcon = MtanavIcons.LocationOn,
                                modifier = mod
                            )
                        }
                        val regionField: @Composable (Modifier) -> Unit = { mod ->
                            TanzaniaRegionFormDropdown(
                                selectedRegion = regionInput,
                                onRegionSelected = { nextRegion ->
                                    regionInput = nextRegion
                                    val districts = TanzaniaRegions.districtsFor(nextRegion)
                                    if (districtInput !in districts) {
                                        districtInput = districts.firstOrNull().orEmpty()
                                    }
                                },
                                language = language,
                                modifier = mod
                            )
                        }
                        val districtField: @Composable (Modifier) -> Unit = { mod ->
                            TanzaniaDistrictFormDropdown(
                                regionName = regionInput,
                                selectedDistrict = districtInput,
                                onDistrictSelected = { districtInput = it },
                                language = language,
                                modifier = mod
                            )
                        }
                        val phoneField: @Composable (Modifier) -> Unit = { mod ->
                            CompactAnimatedTextField(
                                value = shopPhone,
                                onValueChange = { shopPhone = it },
                                label = MtanavStrings.phoneNumber(language),
                                leadingIcon = MtanavIcons.PhoneOutline,
                                keyboardType = KeyboardType.Phone,
                                modifier = mod
                            )
                        }
                        val waField: @Composable (Modifier) -> Unit = { mod ->
                            CompactAnimatedTextField(
                                value = shopWhatsapp,
                                onValueChange = { shopWhatsapp = it },
                                label = "WhatsApp",
                                leadingIcon = MtanavIcons.WhatsAppOutline,
                                keyboardType = KeyboardType.Phone,
                                modifier = mod,
                                trailingSlot = {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = OwnerWhatsAppGreen.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                val waLink = buildWhatsAppDirectLink(shopWhatsapp.ifBlank { shopPhone })
                                                clipboard.setText(AnnotatedString(waLink))
                                                onMessageChanged(
                                                    if (language == AppLanguage.SW) "Kiungo cha WhatsApp kimenakiliwa!" else "WhatsApp link copied!"
                                                )
                                            }
                                    ) {
                                        Icon(
                                            imageVector = MtanavIcons.ContentCopy,
                                            contentDescription = "Copy WhatsApp link",
                                            tint = OwnerWhatsAppGreen,
                                            modifier = Modifier.padding(6.dp).size(14.dp)
                                        )
                                    }
                                }
                            )
                        }
                        val hoursField: @Composable (Modifier) -> Unit = { mod ->
                            CompactAnimatedTextField(
                                value = operatingHours,
                                onValueChange = { operatingHours = it },
                                label = if (language == AppLanguage.SW) "Saa za Kazi" else "Opening Hours",
                                leadingIcon = MtanavIcons.ClockOutline,
                                modifier = mod
                            )
                        }
                        val webField: @Composable (Modifier) -> Unit = { mod ->
                            CompactAnimatedTextField(
                                value = shopWebsiteUrl,
                                onValueChange = { shopWebsiteUrl = it },
                                label = if (language == AppLanguage.SW) "Instagram / Tovuti" else "Instagram / Website",
                                leadingIcon = MtanavIcons.Language,
                                keyboardType = KeyboardType.Uri,
                                modifier = mod
                            )
                        }

                        if (isTwoCol) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    nameField(Modifier.weight(1f))
                                    taglineField(Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    regionField(Modifier.weight(1f))
                                    districtField(Modifier.weight(1f))
                                }
                                areaField(Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    phoneField(Modifier.weight(1f))
                                    waField(Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    hoursField(Modifier.weight(1f))
                                    webField(Modifier.weight(1f))
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                nameField(Modifier.fillMaxWidth())
                                taglineField(Modifier.fillMaxWidth())
                                regionField(Modifier.fillMaxWidth())
                                districtField(Modifier.fillMaxWidth())
                                areaField(Modifier.fillMaxWidth())
                                phoneField(Modifier.fillMaxWidth())
                                waField(Modifier.fillMaxWidth())
                                hoursField(Modifier.fillMaxWidth())
                                webField(Modifier.fillMaxWidth())
                            }
                        }
                    }

                    // Compact GPS Coordinates Pill + Fulfillment Chips
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF9FAFB),
                        border = BorderStroke(1.dp, Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(MtanavIcons.MapPin, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(16.dp))
                                Column {
                                    Text(
                                        text = if (language == AppLanguage.SW) "Mahali pa Ramani (GPS)" else "Map Pin (GPS)",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AuthPrimaryGreen
                                    )
                                    Text(
                                        text = gpsStatus ?: "${lat.toString().take(8)}, ${lng.toString().take(8)}",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                            AnimatedScaleOutlinedButton(
                                onClick = {
                                    isLocating = true
                                    locationNavigator.getCurrentLocation(
                                        onSuccess = { latitude, longitude ->
                                            lat = latitude
                                            lng = longitude
                                            isLocating = false
                                            gpsStatus = if (language == AppLanguage.SW) "GPS imepatikana!" else "GPS updated!"
                                        },
                                        onError = { err ->
                                            isLocating = false
                                            gpsStatus = err
                                        }
                                    )
                                },
                                borderColor = AuthPrimaryGreen,
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(MtanavIcons.LocationOn, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isLocating) "..." else if (language == AppLanguage.SW) "Tumia GPS" else "Use My Location",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AuthPrimaryGreen
                                )
                            }
                        }
                    }

                    // Compact Delivery / Pickup Chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            Triple(supportsDelivery, if (language == AppLanguage.SW) "Usafirishaji" else "Delivery") {
                                supportsDelivery = !supportsDelivery
                            },
                            Triple(supportsPickup, if (language == AppLanguage.SW) "Kuchukua Dukani" else "Store Pickup") {
                                supportsPickup = !supportsPickup
                            }
                        ).forEach { (selected, label, toggle) ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) PrimaryLight else Color(0xFFF9FAFB),
                                border = BorderStroke(1.dp, if (selected) AuthPrimaryGreen else Border),
                                modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { toggle() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected) MtanavIcons.CheckCircle else MtanavIcons.Add,
                                        contentDescription = null,
                                        tint = if (selected) AuthPrimaryGreen else TextSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) AuthPrimaryGreen else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Ships Nationwide (Tuma Mkoani) Toggle
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (shipsNationwide) PrimaryLight else Color(0xFFF9FAFB),
                        border = BorderStroke(1.dp, if (shipsNationwide) AuthPrimaryGreen.copy(alpha = 0.45f) else Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            SettingsToggleRow(
                                title = MtanavStrings.shipsNationwideToggle(language),
                                subtitle = MtanavStrings.shipsNationwideSubtitle(language),
                                checked = shipsNationwide,
                                onCheckedChange = { shipsNationwide = it }
                            )
                        }
                    }

                    saveError?.let { err ->
                        Text(err, color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    // Animated Action Row: Save as Draft + Publish Shop / Save Changes
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        AnimatedScaleOutlinedButton(
                            onClick = { saveProfile(publishNow = false) },
                            enabled = !isSaving,
                            borderColor = AuthPrimaryGreen,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.9f).height(46.dp)
                        ) {
                            Text(
                                text = if (language == AppLanguage.SW) "Hifadhi Rasimu" else "Save as Draft",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = AuthPrimaryGreen
                            )
                        }

                        AnimatedScaleButton(
                            onClick = { saveProfile(publishNow = true) },
                            enabled = !isSaving,
                            containerColor = AuthPrimaryGreen,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.3f).height(46.dp)
                        ) {
                            Text(
                                text = when {
                                    isSaving -> "..."
                                    !isShopPublished -> if (language == AppLanguage.SW) "Chapisha Duka (Publish)" else "Publish Shop"
                                    else -> if (language == AppLanguage.SW) "Hifadhi Mabadiliko" else "Save Changes"
                                },
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerSalesAndPaymentsSubContent(
    orders: List<OrderDto>,
    bookings: List<BookingDto>,
    language: AppLanguage
) {
    val activeOrders = orders.filter { it.orderStatus != "CANCELLED" }
    val activeBookings = bookings.filter { it.bookingStatus != "CANCELLED" }
    val totalSales = activeOrders.sumOf { it.totalAmount } + activeBookings.sumOf { it.price }
    val completedSales = activeOrders.filter { it.orderStatus == "COMPLETED" || it.orderStatus == "DELIVERED" }.sumOf { it.totalAmount } +
            activeBookings.filter { it.bookingStatus == "COMPLETED" }.sumOf { it.price }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = MtanavStrings.mySalesAndPayments(language),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = AuthPrimaryGreen
                )
                Text(
                    text = FormattingUtils.formatTsh(totalSales),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = ActionTeal
                )
                Text(
                    text = if (language == AppLanguage.SW) {
                        "Zilizokamilika: ${FormattingUtils.formatTsh(completedSales)} • Oda ${activeOrders.size} • Miadi ${activeBookings.size}"
                    } else {
                        "Completed: ${FormattingUtils.formatTsh(completedSales)} • ${activeOrders.size} Orders • ${activeBookings.size} Bookings"
                    },
                    fontSize = 12.5.sp,
                    color = TextSecondary
                )
            }
        }

        if (activeOrders.isNotEmpty() || activeBookings.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = MtanavStrings.transactionHistory(language),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AuthPrimaryGreen
                    )
                    activeOrders.forEach { ord ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${if (language == AppLanguage.SW) "Oda" else "Order"} #${ord.id} • ${ord.customerName}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${ord.paymentMethod} • ${ord.orderStatus}", fontSize = 11.5.sp, color = TextSecondary)
                            }
                            Text(FormattingUtils.formatTsh(ord.totalAmount), fontWeight = FontWeight.Bold, color = ActionTeal, fontSize = 13.5.sp)
                        }
                        HorizontalDivider(color = Border)
                    }
                    activeBookings.forEach { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${b.serviceName} • ${b.customerName}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${b.paymentMethod} • ${b.bookingStatus}", fontSize = 11.5.sp, color = TextSecondary)
                            }
                            Text(FormattingUtils.formatTsh(b.price), fontWeight = FontWeight.Bold, color = ActionTeal, fontSize = 13.5.sp)
                        }
                        HorizontalDivider(color = Border)
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerSettingsSubContent(
    business: BusinessDto?,
    language: AppLanguage,
    repository: MtanavRepository,
    onMessageChanged: (String?) -> Unit,
    onLogoutClicked: () -> Unit
) {
    val businessId = business?.id
    if (businessId == null) {
        Text(if (language == AppLanguage.SW) "Tafadhali chagua duka kwanza." else "Please select a shop first.")
        return
    }

    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    var autoConfirm by remember { mutableStateOf(true) }
    var whatsappNotifications by remember { mutableStateOf(true) }
    var defaultNegotiable by remember { mutableStateOf(true) }
    var whatsappNumberInput by remember(business) { mutableStateOf(business.phone ?: "") }

    var lowStockThreshold by remember { mutableStateOf("5") }
    var autoOutOfStock by remember { mutableStateOf(true) }

    var payOnDelivery by remember { mutableStateOf(true) }
    var mpesa by remember { mutableStateOf(true) }
    var mixxByYas by remember { mutableStateOf(false) }
    var airtelMoney by remember { mutableStateOf(false) }
    var haloPesa by remember { mutableStateOf(false) }
    var azamPesa by remember { mutableStateOf(false) }
    var bankDirect by remember { mutableStateOf(false) }
    var merchantPaymentNumber by remember { mutableStateOf("") }

    var deliveryPricingRule by remember { mutableStateOf("Calculated / Negotiated via WhatsApp") }
    var deliveryFlatFee by remember { mutableStateOf("") }
    var shipsNationwideSetting by remember(business) { mutableStateOf(business.shipsNationwide) }

    var isPaused by remember { mutableStateOf(false) }
    var pauseNote by remember { mutableStateOf("") }

    var selectedLanguage by remember { mutableStateOf(if (language == AppLanguage.SW) "Kiswahili" else "English") }
    var dataSaverMode by remember { mutableStateOf(false) }

    var isSavingSettings by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(businessId) {
        try {
            val settings = repository.getBusinessSettings(businessId)
            autoConfirm = settings.autoConfirmOrders
            whatsappNotifications = settings.whatsappNotifications
            defaultNegotiable = settings.defaultNegotiable
            lowStockThreshold = settings.lowStockThreshold.toString()
            autoOutOfStock = settings.autoOutOfStock

            val methods = settings.acceptedPaymentMethods.split(",").map { it.trim() }
            payOnDelivery = methods.any { it.contains("Cash", ignoreCase = true) || it.contains("Pay on Delivery", ignoreCase = true) }
            mpesa = methods.contains("M-Pesa")
            mixxByYas = methods.contains("Mixx by Yas")
            airtelMoney = methods.contains("Airtel Money")
            haloPesa = methods.contains("HaloPesa")
            azamPesa = methods.contains("AzamPesa")
            bankDirect = methods.contains("Bank Transfer")

            merchantPaymentNumber = settings.merchantPaymentNumber ?: ""
            deliveryPricingRule = settings.deliveryPricingRule.ifBlank { "Calculated / Negotiated via WhatsApp" }
            deliveryFlatFee = settings.deliveryFlatFee?.toLong()?.toString() ?: ""
            isPaused = settings.isPaused
            pauseNote = settings.pauseNote ?: ""
            selectedLanguage = settings.displayLanguage.ifBlank { if (language == AppLanguage.SW) "Kiswahili" else "English" }
            dataSaverMode = settings.dataSaverMode
        } catch (_: Exception) { /* keep defaults */ }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = MtanavStrings.shopSettingsTitle(language),
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            color = AuthPrimaryGreen
        )

        // Group 1: WhatsApp & Order Alerts + Copy Shop WhatsApp Link
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = if (language == AppLanguage.SW) "Oda & WhatsApp" else "Orders & WhatsApp",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AuthPrimaryGreen
                )

                // WhatsApp Number + Copy Shop WhatsApp Link Button right next to it
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = whatsappNumberInput,
                        onValueChange = { whatsappNumberInput = it },
                        label = { Text(if (language == AppLanguage.SW) "Namba ya WhatsApp ya Duka" else "Shop WhatsApp Number") },
                        placeholder = { Text("+255 712 345 678") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            val waLink = buildWhatsAppDirectLink(whatsappNumberInput)
                            clipboard.setText(AnnotatedString(waLink))
                            onMessageChanged(
                                if (language == AppLanguage.SW) "Kiungo cha WhatsApp kimenakiliwa: $waLink" else "Shop WhatsApp link copied: $waLink"
                            )
                        },
                        border = BorderStroke(1.dp, OwnerWhatsAppGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Icon(MtanavIcons.ContentCopy, contentDescription = null, tint = OwnerWhatsAppGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = MtanavStrings.copyShopWhatsAppLink(language),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = OwnerWhatsAppGreen
                        )
                    }
                }

                SettingsToggleRow(
                    title = if (language == AppLanguage.SW) "Taarifa za Oda Kwenye WhatsApp" else "WhatsApp Order Alerts",
                    subtitle = if (language == AppLanguage.SW) "Pokea ujumbe wa oda mpya kupitia WhatsApp." else "Receive incoming order and buyer alerts on WhatsApp.",
                    checked = whatsappNotifications,
                    onCheckedChange = { whatsappNotifications = it }
                )

                SettingsToggleRow(
                    title = if (language == AppLanguage.SW) "Bei ya Maelewano (Negotiable) kwa Bidhaa Mpya" else "Default \"Bei ya Maelewano\" (Negotiable Price)",
                    subtitle = if (language == AppLanguage.SW) "Weka bei ya maelewano moja kwa moja unapoongeza bidhaa." else "Mark new listings as negotiable by default.",
                    checked = defaultNegotiable,
                    onCheckedChange = { defaultNegotiable = it }
                )

                SettingsToggleRow(
                    title = if (language == AppLanguage.SW) "Thibitisha Oda Moja kwa Moja" else "Auto-Confirm Incoming Orders",
                    subtitle = if (language == AppLanguage.SW) "Kubali oda zinazoingia bila kuchelewa." else "Automatically confirm eligible orders.",
                    checked = autoConfirm,
                    onCheckedChange = { autoConfirm = it }
                )
            }
        }

        // Group 2: Local Payment Methods & Delivery
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = if (language == AppLanguage.SW) "Njia za Malipo & Usafirishaji" else "Payment Methods & Delivery",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AuthPrimaryGreen
                )

                Layout(
                    content = {
                        PaymentMethodTile("M-Pesa", mpesa) { mpesa = !mpesa }
                        PaymentMethodTile("Mixx by Yas", mixxByYas) { mixxByYas = !mixxByYas }
                        PaymentMethodTile("Airtel Money", airtelMoney) { airtelMoney = !airtelMoney }
                        PaymentMethodTile("HaloPesa", haloPesa) { haloPesa = !haloPesa }
                        PaymentMethodTile("Pay on Delivery", payOnDelivery) { payOnDelivery = !payOnDelivery }
                        PaymentMethodTile("AzamPesa", azamPesa) { azamPesa = !azamPesa }
                        PaymentMethodTile("Bank Transfer", bankDirect) { bankDirect = !bankDirect }
                    }
                ) { measurables, constraints ->
                    val columns = if (constraints.maxWidth < 560) 2 else 3
                    val gap = 8.dp.roundToPx()
                    val itemWidth = (constraints.maxWidth - (columns - 1) * gap) / columns
                    val placeables = measurables.map { it.measure(constraints.copy(minWidth = itemWidth, maxWidth = itemWidth)) }
                    val rows = (placeables.size + columns - 1) / columns
                    val rowHeight = placeables.maxOfOrNull { it.height } ?: 0
                    val height = if (placeables.isEmpty()) 0 else rows * rowHeight + (rows - 1) * gap

                    layout(constraints.maxWidth, height) {
                        placeables.forEachIndexed { index, placeable ->
                            val x = (index % columns) * (itemWidth + gap)
                            val y = (index / columns) * (rowHeight + gap)
                            placeable.placeRelative(x, y)
                        }
                    }
                }

                OutlinedTextField(
                    value = merchantPaymentNumber,
                    onValueChange = { merchantPaymentNumber = it },
                    label = { Text(if (language == AppLanguage.SW) "Lipa Namba / Namba ya Malipo (Si Lazima)" else "Lipa Namba / Merchant Number (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = lowStockThreshold,
                        onValueChange = { if (it.isEmpty() || it.all { c -> c.isDigit() }) lowStockThreshold = it },
                        label = { Text(if (language == AppLanguage.SW) "Tahadhari ya Stoo" else "Low-Stock Alert") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = deliveryFlatFee,
                        onValueChange = { if (it.isEmpty() || it.all { c -> c.isDigit() }) deliveryFlatFee = it },
                        label = { Text(if (language == AppLanguage.SW) "Usafiri (TSh)" else "Delivery Fee (TSh)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                SettingsToggleRow(
                    title = MtanavStrings.shipsNationwideToggle(language),
                    subtitle = MtanavStrings.shipsNationwideSubtitle(language),
                    checked = shipsNationwideSetting,
                    onCheckedChange = { shipsNationwideSetting = it }
                )

                SettingsToggleRow(
                    title = if (language == AppLanguage.SW) "Weka 'Imeisha' Stoo Ikiwa 0" else "Auto-Mark Zero Stock as Out of Stock",
                    subtitle = if (language == AppLanguage.SW) "Zuia oda za bidhaa zilizokwisha stooni." else "Hide out-of-stock products from new orders.",
                    checked = autoOutOfStock,
                    onCheckedChange = { autoOutOfStock = it }
                )
            }
        }

        // Group 3: Shop Availability, Language & Data Saver
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = if (language == AppLanguage.SW) "Hali ya Duka & Lugha" else "Shop Status, Language & Data",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AuthPrimaryGreen
                )

                SettingsToggleRow(
                    title = if (language == AppLanguage.SW) "Funga Duka Kwa Muda" else "Temporarily Close Shop",
                    subtitle = if (language == AppLanguage.SW) "Sitisha oda mpya ukiwa mapumzikoni." else "Pause new orders while keeping your shop visible.",
                    checked = isPaused,
                    onCheckedChange = { isPaused = it }
                )

                if (isPaused) {
                    OutlinedTextField(
                        value = pauseNote,
                        onValueChange = { pauseNote = it },
                        label = { Text(if (language == AppLanguage.SW) "Ujumbe kwa Wateja" else "Closed Notice") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SettingsToggleRow(
                    title = if (language == AppLanguage.SW) "Okoa MB (Data-Saver)" else "Data-Saver Mode",
                    subtitle = if (language == AppLanguage.SW) "Tumia picha nyepesi kwenye mtandao wa simu." else "Lighter images for slow mobile connections.",
                    checked = dataSaverMode,
                    onCheckedChange = { dataSaverMode = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = MtanavStrings.languagePreference(language),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (language == AppLanguage.SW) "Chagua Kiswahili au Kiingereza kwa jukwaa zima." else "Switch between Swahili and English across CAMPNAV.",
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    LanguageTogglePill(
                        language = language,
                        onLanguageChange = { langEnum ->
                            selectedLanguage = if (langEnum == AppLanguage.SW) "Kiswahili" else "English"
                            MtanavLocale.current = langEnum
                        }
                    )
                }
            }
        }

        saveError?.let { err ->
            Text(err, color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = {
                isSavingSettings = true
                saveError = null
                coroutineScope.launch {
                    try {
                        val accepted = mutableListOf<String>()
                        if (payOnDelivery) accepted.add("Pay on Delivery")
                        if (mpesa) accepted.add("M-Pesa")
                        if (mixxByYas) accepted.add("Mixx by Yas")
                        if (airtelMoney) accepted.add("Airtel Money")
                        if (haloPesa) accepted.add("HaloPesa")
                        if (azamPesa) accepted.add("AzamPesa")
                        if (bankDirect) accepted.add("Bank Transfer")

                        val newSettings = BusinessSettingsDto(
                            businessId = businessId,
                            autoConfirmOrders = autoConfirm,
                            whatsappNotifications = whatsappNotifications,
                            defaultNegotiable = defaultNegotiable,
                            lowStockThreshold = lowStockThreshold.toIntOrNull() ?: 5,
                            autoOutOfStock = autoOutOfStock,
                            acceptedPaymentMethods = accepted.joinToString(", ").ifBlank { "Pay on Delivery" },
                            merchantPaymentNumber = merchantPaymentNumber.ifBlank { null },
                            deliveryPricingRule = deliveryPricingRule,
                            deliveryFlatFee = deliveryFlatFee.toDoubleOrNull(),
                            isPaused = isPaused,
                            pauseNote = pauseNote.ifBlank { null },
                            displayLanguage = selectedLanguage,
                            dataSaverMode = dataSaverMode
                        )
                        repository.updateBusinessSettings(businessId, newSettings)
                        val phoneChanged = whatsappNumberInput.isNotBlank() && whatsappNumberInput.trim() != (business.phone ?: "").trim()
                        val nationwideChanged = shipsNationwideSetting != business.shipsNationwide
                        if (phoneChanged || nationwideChanged) {
                            try {
                                repository.updateBusinessProfile(
                                    businessId = businessId,
                                    name = business.name,
                                    description = business.description,
                                    address = business.address,
                                    phone = if (phoneChanged) MtanavStrings.normalizeTzPhone(whatsappNumberInput.trim()) else business.phone,
                                    logoUrl = business.logoUrl,
                                    websiteUrl = business.websiteUrl,
                                    city = business.city,
                                    region = business.region,
                                    supportsDelivery = business.supportsDelivery,
                                    supportsPickup = business.supportsPickup,
                                    shipsNationwide = shipsNationwideSetting,
                                    latitude = business.latitude,
                                    longitude = business.longitude
                                )
                            } catch (_: Throwable) {}
                        }
                        onMessageChanged(if (language == AppLanguage.SW) "Mipangilio ya duka imehifadhiwa!" else "Shop settings saved!")
                    } catch (_: Exception) {
                        saveError = if (language == AppLanguage.SW) "Imeshindwa kuhifadhi mipangilio." else "Failed to save settings."
                    } finally {
                        isSavingSettings = false
                    }
                }
            },
            enabled = !isSavingSettings,
            colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) {
            Text(
                text = if (isSavingSettings) "..." else if (language == AppLanguage.SW) "Hifadhi Mipangilio" else "Save Shop Settings",
                fontWeight = FontWeight.Bold
            )
        }

        // Compact Account Sign-out Card
        OutlinedButton(
            onClick = onLogoutClicked,
            border = BorderStroke(1.dp, ErrorRed),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(42.dp)
        ) {
            Icon(MtanavIcons.ExitToApp, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (language == AppLanguage.SW) "Ondoka Kwenye Akaunti" else "Sign Out",
                color = ErrorRed,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TextPrimary)
            Text(subtitle, fontSize = 11.5.sp, color = TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PaymentMethodTile(name: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) AuthPrimaryGreen.copy(alpha = 0.10f) else SurfaceWhite,
        border = BorderStroke(1.dp, if (selected) AuthPrimaryGreen else Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Checkbox(checked = selected, onCheckedChange = null, modifier = Modifier.size(18.dp))
            Text(
                text = name,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) AuthPrimaryGreen else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
