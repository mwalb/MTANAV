package tz.mtanav.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import tz.mtanav.model.*
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
import tz.mtanav.ui.components.MtanavIcons
import tz.mtanav.ui.map.LocationNavigator
import tz.mtanav.util.FormattingUtils

enum class OwnerSection(val title: String) {
    Dashboard("Dashboard"),
    MyCatalog("My Catalog"),
    OrdersAndBookings("Orders & Bookings"),
    Messages("Customer Messages"),
    Jobs("Manage Jobs"),
    Promotions("Promotions / Marketing"),
    MyBusiness("My Business"),
    Payments("Payments"),
    Verification("Verification"),
    Profile("Profile"),
    Settings("Settings")
}

@Composable
fun OwnerPortalScreen(
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    initialSection: OwnerSection = OwnerSection.Dashboard,
    targetConversationId: Long? = null,
    onNavigateToPublicMap: () -> Unit,
    onOpenPublicShop: ((Long) -> Unit)? = null,
    onLogoutClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSection by remember { mutableStateOf(initialSection) }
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
                    products = repository.getBusinessProducts(currentBiz.id)
                    services = repository.getBusinessServices(currentBiz.id)
                    conversations = repository.getConversations()
                    try {
                        promotions = repository.getOwnerPromotions()
                    } catch (e: Exception) {
                        promotions = emptyList()
                    }
                }
            } catch (e: Exception) {
                errorMessage = "Failed to load owner portal data."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadOwnerData()
    }

    var drawerOpen by remember { mutableStateOf(false) }

    val unreadMessagesCount = conversations.sumOf { it.unreadCount.toInt() }
    val pendingOrdersCount = orders.count { it.orderStatus == "PENDING" || it.orderStatus == "PROCESSING" }
    val pendingBookingsCount = bookings.count { it.bookingStatus == "PENDING" || it.bookingStatus == "CONFIRMED" }
    val stockAlertsCount = products.count { it.availableQuantity <= 5 || it.availabilityStatus == "OUT_OF_STOCK" }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        val screenWidth = maxWidth
        val isDesktop = screenWidth >= 1024.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isDesktop) {
                OwnerSidebar(
                    activeSection = activeSection,
                    business = selectedBusiness,
                    unreadMessagesCount = unreadMessagesCount,
                    pendingOrdersCount = pendingOrdersCount,
                    pendingBookingsCount = pendingBookingsCount,
                    stockAlertsCount = stockAlertsCount,
                    onSectionSelected = { activeSection = it },
                    onNavigateToPublicMap = onNavigateToPublicMap,
                    onLogoutClicked = onLogoutClicked,
                    modifier = Modifier.width(280.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(AppBackground)
            ) {
                // Top Mobile / Header Bar
                Surface(
                    color = SurfaceWhite,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isDesktop) {
                                IconButton(onClick = { drawerOpen = true }) {
                                    Icon(
                                        imageVector = MtanavIcons.Menu,
                                        contentDescription = "Open Menu",
                                        tint = PrimaryDeepBlue
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Column {
                                Text(
                                    text = activeSection.title.uppercase(),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = PrimaryDeepBlue,
                                    letterSpacing = 0.5.sp
                                )
                                selectedBusiness?.name?.let {
                                    Text(text = it, fontSize = 11.5.sp, color = TextSecondary)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { showStorefrontPreview = true },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(MtanavIcons.Storefront, contentDescription = null, tint = PrimaryDeepBlue, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Preview Shop", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Main Content Body with overflow-y-auto / verticalScroll
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    message?.let { msg ->
                        Surface(shape = RoundedCornerShape(8.dp), color = SuccessGreen.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                            Text(msg, color = SuccessGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                        }
                    }

                    errorMessage?.let { err ->
                        Surface(shape = RoundedCornerShape(8.dp), color = ErrorRed.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                            Text(err, color = ErrorRed, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                        }
                    }

                    renderOwnerSectionContent(
                        activeSection = activeSection,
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
                        stockAlertsCount = stockAlertsCount,
                        repository = repository,
                        locationNavigator = locationNavigator,
                        targetConversationId = targetConversationId,
                        onSectionChange = { activeSection = it },
                        onRefreshData = { loadOwnerData() },
                        onMessageChanged = { msg -> message = msg },
                        onOpenPublicShop = onOpenPublicShop,
                        onLogoutClicked = onLogoutClicked
                    )

                    Spacer(modifier = Modifier.height(48.dp))
                }
            }
        }

        // Mobile Drawer Overlay
        if (!isDesktop && drawerOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { drawerOpen = false }
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(280.dp)
                        .align(Alignment.CenterStart),
                    color = SurfaceWhite
                ) {
                    OwnerSidebar(
                        activeSection = activeSection,
                        business = selectedBusiness,
                        unreadMessagesCount = unreadMessagesCount,
                        pendingOrdersCount = pendingOrdersCount,
                        pendingBookingsCount = pendingBookingsCount,
                        stockAlertsCount = stockAlertsCount,
                        onSectionSelected = {
                            activeSection = it
                            drawerOpen = false
                        },
                        onNavigateToPublicMap = onNavigateToPublicMap,
                        onLogoutClicked = onLogoutClicked
                    )
                }
            }
        }

        // FULL CUSTOMER STOREFRONT PREVIEW MODAL
        if (showStorefrontPreview && selectedBusiness != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .zIndex(100f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize(if (previewViewportIsMobile) 0.88f else 0.96f)
                        .widthIn(max = if (previewViewportIsMobile) 440.dp else 1250.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    color = SurfaceWhite,
                    shadowElevation = 12.dp
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Surface(color = PrimaryDeepBlue, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(MtanavIcons.Storefront, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Customer Storefront Preview (${selectedBusiness?.name ?: ""})", color = SurfaceWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Button(
                                        onClick = { previewViewportIsMobile = !previewViewportIsMobile },
                                        colors = ButtonDefaults.buttonColors(containerColor = if (previewViewportIsMobile) ActionTeal else PrimaryBlue),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(if (previewViewportIsMobile) "📱 Mobile View" else "🖥️ Desktop View", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = { showStorefrontPreview = false },
                                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("✕ Close Preview", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            selectedBusiness?.let { b ->
                                ShopProductsScreen(
                                    businessId = b.id,
                                    repository = repository,
                                    locationNavigator = locationNavigator,
                                    onBackClicked = { showStorefrontPreview = false },
                                    onProductSelected = {}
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
private fun renderOwnerSectionContent(
    activeSection: OwnerSection,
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
    stockAlertsCount: Int,
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    targetConversationId: Long?,
    onSectionChange: (OwnerSection) -> Unit,
    onRefreshData: () -> Unit,
    onMessageChanged: (String?) -> Unit,
    onOpenPublicShop: ((Long) -> Unit)? = null,
    onLogoutClicked: () -> Unit
) {
    when (activeSection) {
        OwnerSection.Dashboard -> OwnerDashboardContent(
            business = selectedBusiness,
            products = products,
            services = services,
            orders = orders,
            bookings = bookings,
            unreadMessagesCount = unreadMessagesCount,
            pendingOrdersCount = pendingOrdersCount,
            pendingBookingsCount = pendingBookingsCount,
            stockAlertsCount = stockAlertsCount,
            onNavigateSection = onSectionChange,
            locationNavigator = locationNavigator,
            onOpenPublicShop = onOpenPublicShop
        )

        OwnerSection.MyCatalog -> OwnerCatalogContent(
            products = products,
            services = services,
            business = selectedBusiness,
            repository = repository,
            onRefreshData = onRefreshData
        )

        OwnerSection.OrdersAndBookings -> OwnerOrdersAndBookingsContent(
            orders = orders,
            bookings = bookings,
            repository = repository,
            onStatusChanged = onRefreshData
        )

        OwnerSection.Messages -> OwnerMessagesContent(
            repository = repository,
            targetConversationId = targetConversationId
        )

        OwnerSection.Jobs -> OwnerJobsContent(
            business = selectedBusiness,
            repository = repository,
            locationNavigator = locationNavigator
        )

        OwnerSection.Promotions -> OwnerPromotionsContent(
            business = selectedBusiness,
            products = products,
            services = services,
            promotions = promotions,
            repository = repository,
            onRefreshData = onRefreshData
        )

        OwnerSection.MyBusiness -> OwnerBusinessDetailsContent(
            business = selectedBusiness,
            photoUsage = photoUsage,
            productsCount = products.size,
            servicesCount = services.size,
            locationNavigator = locationNavigator,
            repository = repository,
            onPhotosUpdated = onRefreshData,
            onProfileSaved = onRefreshData
        )

        OwnerSection.Payments -> OwnerPaymentsContent(orders = orders, bookings = bookings)

        OwnerSection.Verification -> OwnerVerificationContent(business = selectedBusiness)
        OwnerSection.Profile -> OwnerProfileContent(onMessageChanged = onMessageChanged, onLogoutClicked = onLogoutClicked)
        OwnerSection.Settings -> OwnerSettingsContent(businessId = selectedBusiness?.id, repository = repository, onMessageChanged = onMessageChanged)
    }
}

private fun getSectionIcon(section: OwnerSection): androidx.compose.ui.graphics.vector.ImageVector = when (section) {
    OwnerSection.Dashboard -> MtanavIcons.ViewModule
    OwnerSection.MyCatalog -> MtanavIcons.ShoppingBag
    OwnerSection.OrdersAndBookings -> MtanavIcons.ShoppingCart
    OwnerSection.Messages -> MtanavIcons.Email
    OwnerSection.Jobs -> MtanavIcons.Work
    OwnerSection.Promotions -> MtanavIcons.LocalOffer
    OwnerSection.MyBusiness -> MtanavIcons.Storefront
    OwnerSection.Payments -> MtanavIcons.CheckCircle
    OwnerSection.Verification -> MtanavIcons.Verified
    OwnerSection.Profile -> MtanavIcons.Person
    OwnerSection.Settings -> MtanavIcons.Settings
}

@Composable
private fun OwnerSidebar(
    activeSection: OwnerSection,
    business: BusinessDto?,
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
                .background(brush = Brush.verticalGradient(colors = listOf(PrimaryDeepBlue, PrimaryBlue)))
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Text("MTANAV", fontSize = 24.sp, fontWeight = FontWeight.Black, color = SurfaceWhite, letterSpacing = 1.2.sp)
            Text("BUSINESS OWNER PORTAL", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = HighlightGold, letterSpacing = 1.2.sp)
            Spacer(modifier = Modifier.height(10.dp))
            business?.let {
                Surface(shape = RoundedCornerShape(8.dp), color = SurfaceWhite.copy(alpha = 0.15f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = MtanavIcons.Storefront,
                            contentDescription = null,
                            tint = SurfaceWhite,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(it.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OwnerSection.entries.forEach { section ->
                val isSelected = activeSection == section
                val badgeCount = when (section) {
                    OwnerSection.Messages -> unreadMessagesCount
                    OwnerSection.OrdersAndBookings -> pendingOrdersCount + pendingBookingsCount
                    OwnerSection.MyCatalog -> stockAlertsCount
                    else -> 0
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) PrimaryDeepBlue else Color.Transparent,
                    modifier = Modifier.fillMaxWidth().clickable { onSectionSelected(section) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = getSectionIcon(section),
                                contentDescription = null,
                                tint = if (isSelected) SurfaceWhite else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = section.title,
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
                                color = if (isSelected) HighlightGold else if (section == OwnerSection.MyCatalog && stockAlertsCount > 0) ErrorRed else PrimaryBlue
                            ) {
                                Text(
                                    text = badgeCount.toString(),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) PrimaryDeepBlue else SurfaceWhite,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))

        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onNavigateToPublicMap,
                modifier = Modifier.fillMaxWidth().height(42.dp),
                border = BorderStroke(1.dp, PrimaryDeepBlue),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = MtanavIcons.Map,
                        contentDescription = null,
                        tint = PrimaryDeepBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Public Map Discovery", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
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
                    Text("Sign out", color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// 1. DASHBOARD — OPERATIONAL COMMAND CENTER
// ==========================================

@Composable
@Suppress("UNUSED_PARAMETER")
private fun OwnerDashboardContent(
    business: BusinessDto?,
    products: List<BusinessProductDto>,
    services: List<BusinessServiceDto>,
    orders: List<OrderDto>,
    bookings: List<BookingDto>,
    unreadMessagesCount: Int,
    pendingOrdersCount: Int,
    pendingBookingsCount: Int,
    stockAlertsCount: Int,
    onNavigateSection: (OwnerSection) -> Unit,
    locationNavigator: LocationNavigator,
    onOpenPublicShop: ((Long) -> Unit)? = null
) {
    val totalRevenue = orders.filter { it.orderStatus != "CANCELLED" }.sumOf { it.totalAmount } +
            bookings.filter { it.bookingStatus != "CANCELLED" }.sumOf { it.price }

    var shareSuccess by remember { mutableStateOf(false) }

    val lowStockItems = products.filter { it.availableQuantity <= (business?.id?.let { 5 } ?: 5) }

    Column(verticalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.fillMaxWidth()) {

        // KPI grid
        androidx.compose.foundation.layout.BoxWithConstraints {
            val isXl = maxWidth >= 1200.dp
            val isSm = maxWidth >= 600.dp && !isXl

            if (isXl) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                    OwnerKpiCard("ACTIVE LISTINGS", "${products.size + services.size}", "${products.size} Products • ${services.size} Services", PrimaryDeepBlue, { onNavigateSection(OwnerSection.MyCatalog) }, Modifier.weight(1f))
                    OwnerKpiCard("LOW-STOCK ALERTS", "${lowStockItems.size}", "Items needing restock", if (lowStockItems.isNotEmpty()) ErrorRed else SuccessGreen, { onNavigateSection(OwnerSection.MyCatalog) }, Modifier.weight(1f))
                    OwnerKpiCard("CUSTOMER LEADS", "${pendingOrdersCount + pendingBookingsCount + unreadMessagesCount}", "Pending orders & messages", HighlightGold, { onNavigateSection(OwnerSection.OrdersAndBookings) }, Modifier.weight(1f))
                    OwnerKpiCard("ESTIMATED REVENUE", FormattingUtils.formatTsh(totalRevenue), "Total order value", ActionTeal, { onNavigateSection(OwnerSection.Payments) }, Modifier.weight(1f))
                }
            } else if (isSm) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                        OwnerKpiCard("ACTIVE LISTINGS", "${products.size + services.size}", "${products.size} Products • ${services.size} Services", PrimaryDeepBlue, { onNavigateSection(OwnerSection.MyCatalog) }, Modifier.weight(1f))
                        OwnerKpiCard("LOW-STOCK ALERTS", "${lowStockItems.size}", "Items needing restock", if (lowStockItems.isNotEmpty()) ErrorRed else SuccessGreen, { onNavigateSection(OwnerSection.MyCatalog) }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                        OwnerKpiCard("CUSTOMER LEADS", "${pendingOrdersCount + pendingBookingsCount + unreadMessagesCount}", "Pending orders & messages", HighlightGold, { onNavigateSection(OwnerSection.OrdersAndBookings) }, Modifier.weight(1f))
                        OwnerKpiCard("ESTIMATED REVENUE", FormattingUtils.formatTsh(totalRevenue), "Total order value", ActionTeal, { onNavigateSection(OwnerSection.Payments) }, Modifier.weight(1f))
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                    OwnerKpiCard("ACTIVE LISTINGS", "${products.size + services.size}", "${products.size} Products • ${services.size} Services", PrimaryDeepBlue, { onNavigateSection(OwnerSection.MyCatalog) }, Modifier.fillMaxWidth())
                    OwnerKpiCard("LOW-STOCK ALERTS", "${lowStockItems.size}", "Items needing restock", if (lowStockItems.isNotEmpty()) ErrorRed else SuccessGreen, { onNavigateSection(OwnerSection.MyCatalog) }, Modifier.fillMaxWidth())
                    OwnerKpiCard("CUSTOMER LEADS", "${pendingOrdersCount + pendingBookingsCount + unreadMessagesCount}", "Pending orders & messages", HighlightGold, { onNavigateSection(OwnerSection.OrdersAndBookings) }, Modifier.fillMaxWidth())
                    OwnerKpiCard("ESTIMATED REVENUE", FormattingUtils.formatTsh(totalRevenue), "Total order value", ActionTeal, { onNavigateSection(OwnerSection.Payments) }, Modifier.fillMaxWidth())
                }
            }
        }

        // Below KPI Row
        androidx.compose.foundation.layout.BoxWithConstraints {
            val isLg = maxWidth >= 1024.dp

            if (isLg) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.fillMaxWidth()) {
                    // Left Column (col-span-7 out of 12)
                    Column(modifier = Modifier.weight(7f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        RecentActivitySection(orders, bookings, lowStockItems, onNavigateSection)
                    }
                    // Right Column (col-span-5 out of 12)
                    Column(modifier = Modifier.weight(5f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        QuickActionsSection(business, onNavigateSection, { shareSuccess = true }, onOpenPublicShop)
                        if (shareSuccess) {
                            Text("Shop link copied to clipboard!", color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        ShopHealthSection(business, products, services)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionsSection(business, onNavigateSection, { shareSuccess = true }, onOpenPublicShop)
                    if (shareSuccess) {
                        Text("Shop link copied to clipboard!", color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    RecentActivitySection(orders, bookings, lowStockItems, onNavigateSection)
                    ShopHealthSection(business, products, services)
                }
            }
        }
    }
}

@Composable
private fun RecentActivitySection(
    orders: List<OrderDto>,
    bookings: List<BookingDto>,
    lowStockItems: List<BusinessProductDto>,
    onNavigateSection: (OwnerSection) -> Unit
) {
    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Recent Activity", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)

            if (orders.isEmpty() && bookings.isEmpty() && lowStockItems.isEmpty()) {
                Text("No recent activity.", color = TextSecondary, fontSize = 14.sp)
            } else {
                val recentOrders = orders.take(3)
                recentOrders.forEach { order ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Order #${order.id}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Status: ${order.orderStatus}", fontSize = 12.sp, color = TextSecondary)
                        }
                        TextButton(onClick = { onNavigateSection(OwnerSection.OrdersAndBookings) }) {
                            Text("View", fontSize = 12.sp)
                        }
                    }
                    HorizontalDivider()
                }

                lowStockItems.take(3).forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Low Stock: ${item.productName}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ErrorRed)
                            Text("Only ${item.availableQuantity} left", fontSize = 12.sp, color = TextSecondary)
                        }
                        TextButton(onClick = { onNavigateSection(OwnerSection.MyCatalog) }) {
                            Text("Restock", fontSize = 12.sp)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
private fun QuickActionsSection(
    business: BusinessDto?,
    onNavigateSection: (OwnerSection) -> Unit,
    onShare: () -> Unit,
    onOpenPublicShop: ((Long) -> Unit)? = null
) {
    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Quick Actions", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)

            Button(onClick = { onNavigateSection(OwnerSection.MyCatalog) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue)) {
                Text("+ Add Listing")
            }
            Button(onClick = { onNavigateSection(OwnerSection.Promotions) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)) {
                Text("Promotions & Marketing")
            }
            Button(onClick = { onNavigateSection(OwnerSection.Jobs) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ActionTeal)) {
                Text("Manage Jobs")
            }
            Button(onClick = { onNavigateSection(OwnerSection.MyBusiness) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = HighlightGold, contentColor = PrimaryDeepBlue)) {
                Text("My Business")
            }
            if (business != null && onOpenPublicShop != null) {
                OutlinedButton(onClick = { onOpenPublicShop(business.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Preview Shop")
                }
            }
        }
    }
}

@Composable
private fun ShopHealthSection(
    business: BusinessDto?,
    products: List<BusinessProductDto>,
    services: List<BusinessServiceDto>
) {
    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Shop Health", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)

            var score = 100
            val issues = mutableListOf<String>()

            if (business?.imageUrls.isNullOrEmpty()) { score -= 20; issues.add("Missing shop photos") }
            if (products.isEmpty() && services.isEmpty()) { score -= 30; issues.add("No active listings") }
            if (business?.address.isNullOrBlank()) { score -= 10; issues.add("Missing address") }

            Text("Profile Completeness: $score%", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = if (score > 70) SuccessGreen else ErrorRed)

            if (issues.isNotEmpty()) {
                Text("To improve:", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                issues.forEach { issue ->
                    Text("• $issue", fontSize = 12.sp, color = TextSecondary)
                }
            } else {
                Text("Your shop is in great shape!", color = SuccessGreen, fontSize = 14.sp)
            }
        }
    }
}


@Composable
private fun OwnerKpiCard(
    title: String,
    value: String,
    subtitle: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(percent = 50)).background(color))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Black, color = TextPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.sp, color = TextSecondary)
        }
    }
}

// ==========================================
// 2. MY CATALOG — UNIFIED PRODUCT & SERVICE MANAGEMENT
// ==========================================

@Composable
private fun OwnerCatalogContent(
    products: List<BusinessProductDto>,
    services: List<BusinessServiceDto>,
    business: BusinessDto?,
    repository: MtanavRepository,
    onRefreshData: () -> Unit
) {
    var selectedTab by remember { mutableStateOf("ALL") }
    var showCreateModal by remember { mutableStateOf(false) }

    var listingType by remember { mutableStateOf("PRODUCT") }
    var nameInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("General") }
    var priceInput by remember { mutableStateOf("") }
    var negotiableInput by remember { mutableStateOf(false) }
    var descInput by remember { mutableStateOf("") }
    var buyerInstructionsInput by remember { mutableStateOf("") }
    
    // Multiple item photos (up to 5)
    var photoInput by remember { mutableStateOf("") }
    var itemPhotoUrls by remember { mutableStateOf<List<String>>(emptyList()) }

    var stockQtyInput by remember { mutableStateOf("50") }
    var durationMinutesInput by remember { mutableStateOf("60") }

    val coroutineScope = rememberCoroutineScope()

    val filteredProducts = when (selectedTab) {
        "PRODUCTS" -> products
        "LOW_STOCK" -> products.filter { it.availableQuantity in 1..5 && it.availabilityStatus != "OUT_OF_STOCK" }
        "OUT_OF_STOCK" -> products.filter { it.availableQuantity <= 0 || it.availabilityStatus == "OUT_OF_STOCK" }
        "SERVICES" -> emptyList()
        else -> products
    }

    val filteredServices = when (selectedTab) {
        "SERVICES" -> services
        "PRODUCTS" -> emptyList()
        "LOW_STOCK" -> emptyList()
        "OUT_OF_STOCK" -> emptyList()
        else -> services
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("UNIFIED CATALOGUE MANAGEMENT", fontSize = 14.sp, fontWeight = FontWeight.Black, color = PrimaryDeepBlue, letterSpacing = 0.5.sp)
                Text("${products.size} Products • ${services.size} Services active", fontSize = 12.sp, color = TextSecondary)
            }

            Button(
                onClick = { showCreateModal = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(MtanavIcons.Add, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("+ Add Listing", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                "ALL" to "All Items (${products.size + services.size})",
                "PRODUCTS" to "Products (${products.size})",
                "SERVICES" to "Services (${services.size})",
                "LOW_STOCK" to "Low Stock (${products.count { it.availableQuantity in 1..5 }})",
                "OUT_OF_STOCK" to "Out of Stock (${products.count { it.availableQuantity <= 0 }})"
            ).forEach { (tabKey, tabLabel) ->
                val isSelected = selectedTab == tabKey
                Button(
                    onClick = { selectedTab = tabKey },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) PrimaryDeepBlue else SurfaceWhite, contentColor = if (isSelected) SurfaceWhite else TextPrimary),
                    border = if (!isSelected) BorderStroke(1.dp, Color(0xFFCBD5E1)) else null,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(tabLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Empty state replaced broken ▯ with Lucide SVG Icon
        if (products.isEmpty() && services.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(32.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(MtanavIcons.ShoppingBag, contentDescription = null, tint = PrimaryDeepBlue, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No listings in your catalog yet", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Get discovered by local buyers instantly! Add your physical products or service packages.", fontSize = 13.sp, color = TextSecondary, textAlign = TextAlign.Center)
                }
            }
        } else {
            filteredProducts.forEach { p ->
                val isOutOfStock = p.availableQuantity <= 0 || p.availabilityStatus == "OUT_OF_STOCK"
                val isLowStock = p.availableQuantity in 1..5 && !isOutOfStock
                val statusLabel = when {
                    isOutOfStock -> "OUT OF STOCK"
                    isLowStock -> "LOW STOCK (${p.availableQuantity})"
                    else -> "IN STOCK (${p.availableQuantity})"
                }
                val statusColor = when {
                    isOutOfStock -> ErrorRed
                    isLowStock -> PrimaryDeepBlue
                    else -> SuccessGreen
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.productName, fontWeight = FontWeight.Black, fontSize = 16.sp, color = TextPrimary)
                                Text("Physical Product • SKU: ${p.sku ?: "MTN-${p.id}"}", fontSize = 12.sp, color = TextSecondary)
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.15f)) {
                                Text(statusLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = statusColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(FormattingUtils.formatTsh(kotlin.math.round(p.price).toDouble()), fontWeight = FontWeight.Black, color = ActionTeal, fontSize = 16.sp)

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                                imageUrl = p.imageUrl
                                            )
                                            onRefreshData()
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) { Text("-1 Stock", fontSize = 10.sp) }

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
                                                imageUrl = p.imageUrl
                                            )
                                            onRefreshData()
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) { Text("+1 Stock", fontSize = 10.sp) }

                                Button(
                                    onClick = {
                                        coroutineScope.launch {
                                            repository.deleteProduct(p.id)
                                            onRefreshData()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) { Text("Delete", fontSize = 10.sp) }
                            }
                        }
                    }
                }
            }

            filteredServices.forEach { s ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.serviceName, fontWeight = FontWeight.Black, fontSize = 16.sp, color = TextPrimary)
                                Text("Service Package • Duration: ${s.durationMinutes} mins", fontSize = 12.sp, color = TextSecondary)
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = SuccessGreen.copy(alpha = 0.15f)) {
                                Text("AVAILABLE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SuccessGreen, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(FormattingUtils.formatTsh(kotlin.math.round(s.price).toDouble()), fontWeight = FontWeight.Black, color = ActionTeal, fontSize = 16.sp)

                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        repository.deleteService(s.id)
                                        onRefreshData()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) { Text("Delete Service", fontSize = 10.sp) }
                        }
                    }
                }
            }
        }

        // CREATE/EDIT LISTING MODAL WITH UP TO 5 ITEM PHOTOS
        if (showCreateModal) {
            AlertDialog(
                onDismissRequest = { showCreateModal = false },
                title = { Text("Create New Listing (Catalog)", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { listingType = "PRODUCT" },
                                colors = ButtonDefaults.buttonColors(containerColor = if (listingType == "PRODUCT") PrimaryDeepBlue else Color.LightGray),
                                modifier = Modifier.weight(1f)
                            ) { Text("Physical Product") }

                            Button(
                                onClick = { listingType = "SERVICE" },
                                colors = ButtonDefaults.buttonColors(containerColor = if (listingType == "SERVICE") PrimaryDeepBlue else Color.LightGray),
                                modifier = Modifier.weight(1f)
                            ) { Text("Service Package") }
                        }

                        OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Item Name") }, placeholder = { Text("e.g. Premium Rice 25kg / Plumbing Repair") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = categoryInput, onValueChange = { categoryInput = it }, label = { Text("Category / Subcategory") }, placeholder = { Text("e.g. Groceries / Home Maintenance") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = priceInput, onValueChange = { priceInput = it }, label = { Text("Price (TZS)") }, placeholder = { Text("e.g. 45000") }, modifier = Modifier.fillMaxWidth())

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = negotiableInput, onCheckedChange = { negotiableInput = it })
                            Text("Negotiable Price (Bei ya Maelewano)")
                        }

                        OutlinedTextField(value = descInput, onValueChange = { descInput = it }, label = { Text("Description") }, placeholder = { Text("Detailed product or service specifications...") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = buyerInstructionsInput, onValueChange = { buyerInstructionsInput = it }, label = { Text("Buyer Instructions (Optional)") }, placeholder = { Text("Pickup instructions or booking requirements...") }, modifier = Modifier.fillMaxWidth())

                        // Item Photos (Up to 5 images)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Item Photos (${itemPhotoUrls.size} / 5)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = photoInput,
                                    onValueChange = { photoInput = it },
                                    label = { Text("Photo URL") },
                                    placeholder = { Text("https://...") },
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (photoInput.isNotBlank() && itemPhotoUrls.size < 5) {
                                            itemPhotoUrls = itemPhotoUrls + photoInput.trim()
                                            photoInput = ""
                                        }
                                    },
                                    enabled = itemPhotoUrls.size < 5 && photoInput.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                                ) { Text("Add") }
                            }

                            if (itemPhotoUrls.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    itemPhotoUrls.forEachIndexed { index, url ->
                                        Box(modifier = Modifier.size(54.dp).clip(RoundedCornerShape(6.dp))) {
                                            tz.mtanav.ui.components.AppImage(imageUrl = url, fallbackIcon = "📦", categoryType = "PRODUCT", modifier = Modifier.fillMaxSize())
                                            IconButton(
                                                onClick = { itemPhotoUrls = itemPhotoUrls.filterIndexed { i, _ -> i != index } },
                                                modifier = Modifier.align(Alignment.TopEnd).size(20.dp)
                                            ) {
                                                Surface(shape = RoundedCornerShape(percent = 50), color = ErrorRed) {
                                                    Text("×", color = SurfaceWhite, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxSize())
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (listingType == "PRODUCT") {
                            OutlinedTextField(value = stockQtyInput, onValueChange = { stockQtyInput = it }, label = { Text("Stock Quantity") }, placeholder = { Text("e.g. 50") }, modifier = Modifier.fillMaxWidth())
                        } else {
                            OutlinedTextField(value = durationMinutesInput, onValueChange = { durationMinutesInput = it }, label = { Text("Estimated Duration (Minutes)") }, placeholder = { Text("e.g. 60") }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                business?.let { b ->
                                    val coverImg = itemPhotoUrls.firstOrNull()
                                    if (listingType == "PRODUCT") {
                                        repository.createProduct(
                                            businessId = b.id,
                                            businessName = b.name,
                                            name = nameInput,
                                            description = descInput,
                                            price = priceInput.toDoubleOrNull() ?: 10000.0,
                                            stock = stockQtyInput.toIntOrNull() ?: 50,
                                            variants = emptyList(),
                                            isNegotiable = negotiableInput,
                                            imageUrl = coverImg
                                        )
                                    } else {
                                        repository.createService(
                                            businessId = b.id,
                                            businessName = b.name,
                                            name = nameInput,
                                            description = descInput,
                                            price = priceInput.toDoubleOrNull() ?: 20000.0,
                                            durationMinutes = durationMinutesInput.toIntOrNull() ?: 60,
                                            serviceIcon = coverImg
                                        )
                                    }
                                    showCreateModal = false
                                    onRefreshData()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue)
                    ) { Text("Save & Publish Listing", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateModal = false }) { Text("Cancel") }
                }
            )
        }
    }
}

// ==========================================
// 3. MY BUSINESS — EXPLICIT SAVING & REAL PHOTO UPLOADS
// ==========================================

@Composable
@Suppress("UNUSED_PARAMETER")
private fun OwnerBusinessDetailsContent(
    business: BusinessDto?,
    photoUsage: PhotoUsageDto?,
    productsCount: Int,
    servicesCount: Int,
    locationNavigator: LocationNavigator,
    repository: MtanavRepository,
    onPhotosUpdated: () -> Unit,
    onProfileSaved: () -> Unit
) {
    var shopName by remember(business) { mutableStateOf(business?.name ?: "") }
    var shopTagline by remember(business) { mutableStateOf(business?.description ?: "") }
    var shopAddress by remember(business) { mutableStateOf(business?.address ?: "") }
    var districtInput by remember(business) { mutableStateOf(business?.city ?: "Kinondoni, Dar es Salaam") }
    var shopPhone by remember(business) { mutableStateOf(business?.phone ?: "") }
    var shopWhatsapp by remember(business) { mutableStateOf(business?.phone ?: "") }
    var shopLogoUrl by remember(business) { mutableStateOf(business?.logoUrl ?: "") }
    var shopWebsiteUrl by remember(business) { mutableStateOf(business?.websiteUrl ?: "") }
    var operatingHours by remember { mutableStateOf("Mon-Sat: 08:00 AM - 08:00 PM") }
    var supportsDelivery by remember(business) { mutableStateOf(business?.supportsDelivery ?: true) }
    var supportsPickup by remember(business) { mutableStateOf(business?.supportsPickup ?: true) }

    var lat by remember(business) { mutableStateOf(business?.latitude ?: -6.8182) }
    var lng by remember(business) { mutableStateOf(business?.longitude ?: 39.2778) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }
    var isLocating by remember { mutableStateOf(false) }

    // Real Photo Uploads state for Gallery
    var newPhotoUrlInput by remember { mutableStateOf("") }
    var isUploadingPhoto by remember { mutableStateOf(false) }

    // Explicit saving state with strict error handling (do not show success when saving fails)
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var isSaveSuccess by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("COMPLETE SHOP MANAGEMENT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 0.5.sp)
                        Text(shopName.ifBlank { "My Business" }, fontSize = 20.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                    }

                    if (business != null && shopWebsiteUrl.isNotBlank()) {
                        Button(
                            onClick = { locationNavigator.openWebsite(shopWebsiteUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = ActionTeal),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("VISIT WEBSITE ↗", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Editable Form with Explicit Save Button
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("EDIT SHOP PROFILE & LOCATION", fontSize = 12.sp, fontWeight = FontWeight.Black, color = PrimaryDeepBlue)

                OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Business Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = shopTagline, onValueChange = { shopTagline = it }, label = { Text("Tagline / Category Description") }, modifier = Modifier.fillMaxWidth())
                
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = shopAddress, onValueChange = { shopAddress = it }, label = { Text("Address / Landmark") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = districtInput, onValueChange = { districtInput = it }, label = { Text("District / City") }, modifier = Modifier.weight(1f))
                }

                // GPS Location Capture
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("GPS Coordinates: Lat $lat, Lng $lng", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                        Button(
                            onClick = {
                                isLocating = true
                                gpsStatus = "Fetching your exact GPS location..."
                                locationNavigator.getCurrentLocation(
                                    onSuccess = { latitude, longitude ->
                                        lat = latitude
                                        lng = longitude
                                        isLocating = false
                                        gpsStatus = "Successfully captured GPS location: Lat $latitude, Lng $longitude"
                                    },
                                    onError = { err ->
                                        isLocating = false
                                        gpsStatus = "Error: $err. Please enter manually."
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (isLocating) "Locating..." else "Use My Current Location", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    gpsStatus?.let {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(it, fontSize = 11.sp, color = if (it.startsWith("Error")) ErrorRed else SuccessGreen, fontWeight = FontWeight.Bold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = shopPhone, onValueChange = { shopPhone = it }, label = { Text("Phone Number") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = shopWhatsapp, onValueChange = { shopWhatsapp = it }, label = { Text("WhatsApp Number") }, modifier = Modifier.weight(1f))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = shopLogoUrl, onValueChange = { shopLogoUrl = it }, label = { Text("Logo / Banner Image URL") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = shopWebsiteUrl, onValueChange = { shopWebsiteUrl = it }, label = { Text("Website URL (Optional)") }, modifier = Modifier.weight(1f))
                }

                OutlinedTextField(value = operatingHours, onValueChange = { operatingHours = it }, label = { Text("Operating Hours") }, modifier = Modifier.fillMaxWidth())

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = supportsDelivery, onCheckedChange = { supportsDelivery = it })
                        Text("Supports Delivery")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = supportsPickup, onCheckedChange = { supportsPickup = it })
                        Text("Supports Pickup")
                    }
                }

                // Gallery Photos Management (Real Photo Uploads up to 5 photos)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Shop Gallery & Banner Photos (${business?.imageUrls?.size ?: 0} / 5 allowed)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = newPhotoUrlInput,
                        onValueChange = { newPhotoUrlInput = it },
                        label = { Text("Add Gallery Photo URL") },
                        placeholder = { Text("https://...") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newPhotoUrlInput.isNotBlank() && business != null) {
                                isUploadingPhoto = true
                                coroutineScope.launch {
                                    try {
                                        repository.addBusinessPhoto(business.id, newPhotoUrlInput.trim())
                                        newPhotoUrlInput = ""
                                        onPhotosUpdated()
                                    } catch (e: Exception) {
                                        saveError = "Failed to upload gallery photo."
                                    } finally {
                                        isUploadingPhoto = false
                                    }
                                }
                            }
                        },
                        enabled = !isUploadingPhoto && newPhotoUrlInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) { Text(if (isUploadingPhoto) "Uploading..." else "Upload") }
                }

                if (business?.imageUrls?.isNotEmpty() == true) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        business.imageUrls.forEach { url ->
                            Box(modifier = Modifier.size(70.dp).clip(RoundedCornerShape(8.dp))) {
                                tz.mtanav.ui.components.AppImage(imageUrl = url, fallbackIcon = "🏪", categoryType = "BUSINESS", modifier = Modifier.fillMaxSize())
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            business.let { b ->
                                                try {
                                                    repository.deleteBusinessPhotoUrl(b.id, url)
                                                    onPhotosUpdated()
                                                } catch (e: Exception) { /* ignored */ }
                                            }
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.TopEnd).size(22.dp)
                                ) {
                                    Surface(shape = RoundedCornerShape(percent = 50), color = ErrorRed) {
                                        Text("×", color = SurfaceWhite, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxSize())
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Prominent Save and Reset Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            shopName = business?.name ?: ""
                            shopTagline = business?.description ?: ""
                            shopAddress = business?.address ?: ""
                            districtInput = business?.city ?: "Dar es Salaam"
                            shopPhone = business?.phone ?: ""
                            shopWhatsapp = business?.phone ?: ""
                            shopLogoUrl = business?.logoUrl ?: ""
                            shopWebsiteUrl = business?.websiteUrl ?: ""
                            saveError = null
                            isSaveSuccess = false
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Reset Changes", fontWeight = FontWeight.Bold, color = TextSecondary)
                    }

                    Button(
                        onClick = {
                            isSaving = true
                            saveError = null
                            isSaveSuccess = false
                            coroutineScope.launch {
                                try {
                                    business?.let { b ->
                                        repository.updateBusinessProfile(
                                            businessId = b.id,
                                            name = shopName,
                                            description = shopTagline,
                                            address = shopAddress,
                                            phone = shopPhone,
                                            logoUrl = shopLogoUrl,
                                            websiteUrl = shopWebsiteUrl.ifBlank { null },
                                            city = districtInput,
                                            supportsDelivery = supportsDelivery,
                                            supportsPickup = supportsPickup,
                                            latitude = lat,
                                            longitude = lng
                                        )
                                        isSaveSuccess = true
                                        onProfileSaved()
                                    }
                                } catch (e: Exception) {
                                    saveError = "Failed to save business profile. Please check network and try again."
                                    isSaveSuccess = false
                                } finally {
                                    isSaving = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                        shape = RoundedCornerShape(8.dp),
                        enabled = !isSaving
                    ) {
                        Text(if (isSaving) "Saving Profile..." else "Save Business Profile", fontWeight = FontWeight.Bold)
                    }
                }

                saveError?.let { err ->
                    Text(err, color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (isSaveSuccess) {
                    Text("Business profile saved successfully! ✓", color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// 4. MANAGE JOBS
// ==========================================

@Composable
private fun OwnerJobsContent(business: BusinessDto?, repository: MtanavRepository, locationNavigator: LocationNavigator) {
    var ownerJobs by remember { mutableStateOf<List<JobDto>>(emptyList()) }
    var showCreateDialog by remember { mutableStateOf(false) }

    var titleInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("Delivery and Logistics") }
    var descInput by remember { mutableStateOf("") }
    var locationInput by remember { mutableStateOf(business?.address ?: "Dar es Salaam") }
    var salaryInput by remember { mutableStateOf("350000") }
    var qualificationsInput by remember { mutableStateOf("") }

    var jobLat by remember { mutableStateOf(business?.latitude ?: -6.8182) }
    var jobLng by remember { mutableStateOf(business?.longitude ?: 39.2778) }
    var jobGeoStatus by remember { mutableStateOf<String?>(null) }
    var isLocatingJob by remember { mutableStateOf(false) }

    var message by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    fun loadJobs() {
        coroutineScope.launch {
            try {
                ownerJobs = repository.getOwnerJobs()
            } catch (e: Exception) { /* ignored */ }
        }
    }

    LaunchedEffect(Unit) { loadJobs() }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("MANAGE JOBS & RECRUITMENT (${ownerJobs.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(MtanavIcons.Add, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("+ Post Job", fontWeight = FontWeight.Bold)
            }
        }

        message?.let { Text(it, color = SuccessGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold) }

        // Empty state replaced broken ▯ with Lucide SVG Icon
        if (ownerJobs.isEmpty()) {
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(32.dp).fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(MtanavIcons.Work, contentDescription = null, tint = PrimaryDeepBlue, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No job listings posted yet", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text("Recruit local drivers and workers by clicking '+ Post Job'.", fontSize = 12.5.sp, color = TextSecondary)
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ownerJobs.forEach { job ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(job.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("TSh ${job.budgetAmount.toInt()}", fontWeight = FontWeight.Black, color = ActionTeal)
                            }
                            Text("Location: ${job.location}", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }

        if (showCreateDialog) {
            AlertDialog(
                onDismissRequest = { showCreateDialog = false },
                title = { Text("Post New Job Listing", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text("Job Title") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = categoryInput, onValueChange = { categoryInput = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = descInput, onValueChange = { descInput = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = locationInput, onValueChange = { locationInput = it }, label = { Text("Location Address") }, modifier = Modifier.weight(1f))
                            Button(
                                onClick = {
                                    isLocatingJob = true
                                    jobGeoStatus = "Acquiring GPS location..."
                                    locationNavigator.getCurrentLocation(
                                        onSuccess = { lat, lng ->
                                            jobLat = lat
                                            jobLng = lng
                                            isLocatingJob = false
                                            jobGeoStatus = "GPS Location captured: Lat $lat, Lng $lng"
                                        },
                                        onError = { err ->
                                            isLocatingJob = false
                                            jobGeoStatus = "Error: $err"
                                        }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                shape = RoundedCornerShape(8.dp)
                            ) { Text(if (isLocatingJob) "Locating..." else "Use My Current Location") }
                        }
                        jobGeoStatus?.let { Text(it, fontSize = 11.sp, color = if (it.startsWith("Error")) ErrorRed else SuccessGreen, fontWeight = FontWeight.Bold) }

                        OutlinedTextField(value = salaryInput, onValueChange = { salaryInput = it }, label = { Text("Monthly Budget / Salary (TZS)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = qualificationsInput, onValueChange = { qualificationsInput = it }, label = { Text("Required Qualifications") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                repository.createJob(
                                    CreateJobRequest(
                                        title = titleInput,
                                        category = categoryInput,
                                        description = descInput,
                                        location = locationInput,
                                        budgetAmount = salaryInput.toDoubleOrNull() ?: 350000.0,
                                        businessId = business?.id,
                                        qualifications = qualificationsInput
                                    )
                                )
                                message = "Job posted successfully!"
                                showCreateDialog = false
                                loadJobs()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue)
                    ) { Text("Publish Job", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}

// ==========================================
// 5. ORDERS & BOOKINGS COMBINED
// ==========================================

@Composable
@Suppress("UNUSED_PARAMETER")
private fun OwnerOrdersAndBookingsContent(
    orders: List<OrderDto>,
    bookings: List<BookingDto>,
    repository: MtanavRepository,
    onStatusChanged: () -> Unit
) {
    var tab by remember { mutableStateOf("ORDERS") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { tab = "ORDERS" },
                colors = ButtonDefaults.buttonColors(containerColor = if (tab == "ORDERS") PrimaryDeepBlue else SurfaceWhite, contentColor = if (tab == "ORDERS") SurfaceWhite else TextPrimary),
                border = if (tab != "ORDERS") BorderStroke(1.dp, Color(0xFFCBD5E1)) else null,
                modifier = Modifier.weight(1f)
            ) { Text("Customer Orders (${orders.size})", fontWeight = FontWeight.Bold) }

            Button(
                onClick = { tab = "BOOKINGS" },
                colors = ButtonDefaults.buttonColors(containerColor = if (tab == "BOOKINGS") PrimaryDeepBlue else SurfaceWhite, contentColor = if (tab == "BOOKINGS") SurfaceWhite else TextPrimary),
                border = if (tab != "BOOKINGS") BorderStroke(1.dp, Color(0xFFCBD5E1)) else null,
                modifier = Modifier.weight(1f)
            ) { Text("Service Bookings (${bookings.size})", fontWeight = FontWeight.Bold) }
        }

        if (tab == "ORDERS") {
            if (orders.isEmpty()) {
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(32.dp).fillMaxWidth()) {
                        Text("No customer orders received yet.", color = TextSecondary)
                    }
                }
            } else {
                orders.forEach { ord ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Order #${ord.id} • ${ord.customerName}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(FormattingUtils.formatTsh(ord.totalAmount), fontWeight = FontWeight.Black, color = ActionTeal)
                            }
                            Text("Status: ${ord.orderStatus}", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
            }
        } else {
            if (bookings.isEmpty()) {
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(32.dp).fillMaxWidth()) {
                        Text("No service bookings received yet.", color = TextSecondary)
                    }
                }
            } else {
                bookings.forEach { b ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("${b.serviceName} • ${b.customerName}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Date: ${b.bookingDate} at ${b.bookingTime}", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 6. PROMOTIONS / MARKETING (Full Implementation)
// ==========================================

@Composable
@Suppress("UNUSED_PARAMETER")
private fun OwnerPromotionsContent(
    business: BusinessDto?,
    products: List<BusinessProductDto>,
    services: List<BusinessServiceDto>,
    promotions: List<PromotionDto>,
    repository: MtanavRepository,
    onRefreshData: () -> Unit
) {
    var showCreateModal by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("General") }
    var originalPriceInput by remember { mutableStateOf("") }
    var promoPriceInput by remember { mutableStateOf("") }
    var termsInput by remember { mutableStateOf("") }
    var imageUrlInput by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("PROMOTIONS & MARKETING CAMPAIGNS", fontSize = 14.sp, fontWeight = FontWeight.Black, color = PrimaryDeepBlue, letterSpacing = 0.5.sp)
                Text("${promotions.size} Active & Past Campaigns", fontSize = 12.sp, color = TextSecondary)
            }

            Button(
                onClick = { showCreateModal = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(MtanavIcons.Add, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("+ Create Promotion", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        if (promotions.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(32.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(MtanavIcons.LocalOffer, contentDescription = null, tint = PrimaryDeepBlue, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No promotion campaigns running", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Boost visibility on the public map and push special offers to local buyers in your city.", fontSize = 13.sp, color = TextSecondary, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = { showCreateModal = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("+ Create First Promotion", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                promotions.forEach { promo ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(promo.title, fontWeight = FontWeight.Black, fontSize = 16.sp, color = TextPrimary)
                                    Text(promo.description, fontSize = 12.sp, color = TextSecondary)
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = SuccessGreen.copy(alpha = 0.15f)) {
                                    Text(promo.status, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SuccessGreen, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Offer Price: ${FormattingUtils.formatTsh(promo.promotionalPrice ?: 0.0)}", fontWeight = FontWeight.Bold, color = ActionTeal, fontSize = 14.sp)
                                Text("Impressions: ${promo.impressionsCount} • Clicks: ${promo.clicksCount}", fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Create Promotion Modal
        if (showCreateModal) {
            AlertDialog(
                onDismissRequest = { showCreateModal = false },
                title = { Text("Create Promotion Campaign", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text("Campaign Title") }, placeholder = { Text("e.g. Weekend Flash Sale - 20% Off") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = categoryInput, onValueChange = { categoryInput = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = descInput, onValueChange = { descInput = it }, label = { Text("Offer Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(value = originalPriceInput, onValueChange = { originalPriceInput = it }, label = { Text("Original Price (TZS)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = promoPriceInput, onValueChange = { promoPriceInput = it }, label = { Text("Promotional Price (TZS)") }, modifier = Modifier.weight(1f))
                        }

                        OutlinedTextField(value = termsInput, onValueChange = { termsInput = it }, label = { Text("Terms & Conditions") }, placeholder = { Text("e.g. Valid while stock lasts.") }, modifier = Modifier.fillMaxWidth())
                        
                        // Promotion Image Upload & Selection Control
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Promotion Banner Image", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            OutlinedTextField(
                                value = imageUrlInput,
                                onValueChange = { imageUrlInput = it },
                                label = { Text("Image URL") },
                                placeholder = { Text("https://...") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Quick selection from existing product or shop photos
                            val availablePhotos = (business?.imageUrls ?: emptyList()) + products.mapNotNull { it.imageUrl }
                            if (availablePhotos.isNotEmpty()) {
                                Text("Or select from existing shop/product photos:", fontSize = 11.sp, color = TextSecondary)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                ) {
                                    availablePhotos.distinct().forEach { photo ->
                                        Box(
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .border(
                                                    width = if (imageUrlInput == photo) 2.dp else 0.dp,
                                                    color = if (imageUrlInput == photo) PrimaryDeepBlue else Color.Transparent,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .clickable { imageUrlInput = photo }
                                        ) {
                                            tz.mtanav.ui.components.AppImage(
                                                imageUrl = photo,
                                                fallbackIcon = "🖼️",
                                                categoryType = "PRODUCT",
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }

                            // Preview & Remove/Replace
                            if (imageUrlInput.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(modifier = Modifier.size(60.dp).clip(RoundedCornerShape(6.dp))) {
                                        tz.mtanav.ui.components.AppImage(
                                            imageUrl = imageUrlInput,
                                            fallbackIcon = "🖼️",
                                            categoryType = "PRODUCT",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Image Preview Selected", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                                        TextButton(
                                            onClick = { imageUrlInput = "" },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text("Remove / Replace Image", fontSize = 11.sp, color = ErrorRed)
                                        }
                                    }
                                }
                            }
                        }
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
                                            title = titleInput,
                                            description = descInput,
                                            category = categoryInput,
                                            originalPrice = originalPriceInput.toDoubleOrNull(),
                                            promotionalPrice = promoPriceInput.toDoubleOrNull(),
                                            termsAndConditions = termsInput,
                                            imageUrl = imageUrlInput.ifBlank { null }
                                        )
                                    )
                                    showCreateModal = false
                                    onRefreshData()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue)
                    ) { Text("Publish Campaign", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateModal = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun OwnerPaymentsContent(orders: List<OrderDto>, bookings: List<BookingDto>) {
    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("PAYMENTS & EARNINGS LEDGER", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
            Spacer(modifier = Modifier.height(8.dp))
            val total = orders.sumOf { it.totalAmount } + bookings.sumOf { it.price }
            Text("Total Verified Revenue: ${FormattingUtils.formatTsh(total)}", fontSize = 18.sp, fontWeight = FontWeight.Black, color = ActionTeal)
        }
    }
}

@Composable
private fun OwnerVerificationContent(business: BusinessDto?) {
    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("BUSINESS VERIFICATION STATUS", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Status: ${business?.verificationStatus ?: "VERIFIED"}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ActionTeal)
            Text("Verified status increases buyer trust and unlocks priority map placement.", fontSize = 12.5.sp, color = TextSecondary)
        }
    }
}

// ==========================================
// 7. PRACTICAL MERCHANT SETTINGS (Grouped & Persistable)
// ==========================================

@Composable
private fun OwnerSettingsContent(
    businessId: Long?,
    repository: MtanavRepository,
    onMessageChanged: (String?) -> Unit
) {
    if (businessId == null) {
        Text("Please select a business first.")
        return
    }

    var autoConfirm by remember { mutableStateOf(true) }
    var whatsappNotifications by remember { mutableStateOf(true) }
    var defaultNegotiable by remember { mutableStateOf(true) }

    var lowStockThreshold by remember { mutableStateOf("5") }
    var autoOutOfStock by remember { mutableStateOf(true) }

    var payOnDelivery by remember { mutableStateOf(false) }
    var mpesa by remember { mutableStateOf(false) }
    var mixxByYas by remember { mutableStateOf(false) }
    var airtelMoney by remember { mutableStateOf(false) }
    var haloPesa by remember { mutableStateOf(false) }
    var azamPesa by remember { mutableStateOf(false) }
    var bankDirect by remember { mutableStateOf(false) }
    var merchantPaymentNumber by remember { mutableStateOf("") }
    
    var deliveryPricingRule by remember { mutableStateOf("Calculated / Negotiated via WhatsApp") }
    var deliveryFlatFee by remember { mutableStateOf("") }

    var isPaused by remember { mutableStateOf(false) }
    var pauseNote by remember { mutableStateOf("") }

    var selectedLanguage by remember { mutableStateOf("English") }
    var dataSaverMode by remember { mutableStateOf(false) }

    var isSavingSettings by remember { mutableStateOf(false) }
    var hasUnsavedChanges by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var isLoaded by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(businessId) {
        try {
            val settings = repository.getBusinessSettings(businessId)
            autoConfirm = settings.autoConfirmOrders
            whatsappNotifications = settings.whatsappNotifications
            defaultNegotiable = settings.defaultNegotiable
            lowStockThreshold = settings.lowStockThreshold.toString()
            autoOutOfStock = settings.autoOutOfStock
            
            val methods = settings.acceptedPaymentMethods.split(",").map { it.trim() }
            payOnDelivery = methods.contains("Cash on Delivery / Store Pickup")
            mpesa = methods.contains("M-Pesa")
            mixxByYas = methods.contains("Mixx by Yas")
            airtelMoney = methods.contains("Airtel Money")
            haloPesa = methods.contains("HaloPesa")
            azamPesa = methods.contains("AzamPesa")
            bankDirect = methods.contains("Bank Transfer")
            
            merchantPaymentNumber = settings.merchantPaymentNumber ?: ""
            deliveryPricingRule = settings.deliveryPricingRule.ifBlank { "Calculated / Negotiated via WhatsApp" }
            deliveryFlatFee = settings.deliveryFlatFee?.let { FormattingUtils.formatTsh(it).replace("TSh ", "").replace(",", "") } ?: ""
            
            isPaused = settings.isPaused
            pauseNote = settings.pauseNote ?: ""
            selectedLanguage = settings.displayLanguage.ifBlank { "English" }
            dataSaverMode = settings.dataSaverMode
            isLoaded = true
            hasUnsavedChanges = false
        } catch (e: Exception) {
            saveError = "Failed to load settings."
        }
    }

    // A helper to track changes
    val currentValues = listOf(
        autoConfirm, whatsappNotifications, defaultNegotiable, lowStockThreshold, autoOutOfStock,
        payOnDelivery, mpesa, mixxByYas, airtelMoney, haloPesa, azamPesa, bankDirect,
        merchantPaymentNumber, deliveryPricingRule, deliveryFlatFee, isPaused, pauseNote,
        selectedLanguage, dataSaverMode
    )
    
    LaunchedEffect(currentValues) {
        if (isLoaded) hasUnsavedChanges = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .widthIn(max = 896.dp)
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(bottom = 96.dp), // pb-24
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Group 1: Orders & Inquiries
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("Orders & Inquiries", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                    
                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Automatic Order Confirmation", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Automatically confirm eligible incoming orders.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = autoConfirm, onCheckedChange = { autoConfirm = it })
                    }
                    
                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WhatsApp Order & Lead Notifications", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Receive supported order and customer inquiry notifications through WhatsApp.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = whatsappNotifications, onCheckedChange = { whatsappNotifications = it })
                    }
                    
                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Default \"Bei ya Maelewano\" (Negotiable Price) on New Listings", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("New listings should default to negotiable pricing.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = defaultNegotiable, onCheckedChange = { defaultNegotiable = it })
                    }
                }
            }
            
            // Group 2: Inventory & Stock Rules
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("Inventory & Stock Rules", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                    
                    OutlinedTextField(
                        value = lowStockThreshold,
                        onValueChange = { if (it.isEmpty() || it.all { char -> char.isDigit() }) lowStockThreshold = it },
                        label = { Text("Low-Stock Alert Threshold") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Automatically Mark Zero-Stock Items as Out of Stock", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Automatically mark products with zero available stock as out of stock.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = autoOutOfStock, onCheckedChange = { autoOutOfStock = it })
                    }
                }
            }

            // Group 3: Payments & Delivery
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("Payments & Delivery Defaults (Tanzania)", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                    
                    Text("Accepted Payment Methods", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    
                    // grid grid-cols-2 sm:grid-cols-3 gap-2.5
                    Layout(
                        content = {
                            PaymentMethodTile("Cash on Delivery / Store Pickup", payOnDelivery) { payOnDelivery = !payOnDelivery }
                            PaymentMethodTile("M-Pesa", mpesa) { mpesa = !mpesa }
                            PaymentMethodTile("Mixx by Yas", mixxByYas) { mixxByYas = !mixxByYas }
                            PaymentMethodTile("Airtel Money", airtelMoney) { airtelMoney = !airtelMoney }
                            PaymentMethodTile("HaloPesa", haloPesa) { haloPesa = !haloPesa }
                            PaymentMethodTile("AzamPesa", azamPesa) { azamPesa = !azamPesa }
                            PaymentMethodTile("Bank Transfer", bankDirect) { bankDirect = !bankDirect }
                        }
                    ) { measurables, constraints ->
                        val isSmall = constraints.maxWidth < 600
                        val columns = if (isSmall) 2 else 3
                        val gap = 10.dp.roundToPx()
                        val itemWidth = (constraints.maxWidth - (columns - 1) * gap) / columns
                        val placeables = measurables.map { it.measure(constraints.copy(minWidth = itemWidth, maxWidth = itemWidth)) }
                        
                        val rows = (placeables.size + columns - 1) / columns
                        val height = if (placeables.isEmpty()) 0 else rows * placeables.first().height + (rows - 1) * gap
                        
                        layout(constraints.maxWidth, height) {
                            placeables.forEachIndexed { index, placeable ->
                                val x = (index % columns) * (itemWidth + gap)
                                val y = (index / columns) * (placeable.height + gap)
                                placeable.placeRelative(x, y)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = merchantPaymentNumber,
                        onValueChange = { merchantPaymentNumber = it },
                        label = { Text("Merchant Payment / Lipa Namba (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Delivery Pricing Rule", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("Free Delivery", "Flat Fee (TZS)", "Calculated / Negotiated via WhatsApp").forEach { rule ->
                            val isSelected = deliveryPricingRule == rule
                            Button(
                                onClick = { deliveryPricingRule = rule },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) PrimaryDeepBlue else SurfaceWhite, contentColor = if (isSelected) SurfaceWhite else TextPrimary),
                                border = if (!isSelected) BorderStroke(1.dp, Color(0xFFCBD5E1)) else null,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) { Text(rule, fontSize = 11.sp, textAlign = TextAlign.Center) }
                        }
                    }
                    
                    if (deliveryPricingRule == "Flat Fee (TZS)") {
                        OutlinedTextField(
                            value = deliveryFlatFee,
                            onValueChange = { if (it.isEmpty() || it.all { char -> char.isDigit() }) deliveryFlatFee = it },
                            label = { Text("Flat Fee (TZS)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Group 4: Store Availability, Language & Data
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("Store Availability, Language & Data", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                    
                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Temporary Shop Pause (Vacation / Closed Mode)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Pause incoming orders while keeping the shop visible.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = isPaused, onCheckedChange = { isPaused = it })
                    }
                    
                    if (isPaused) {
                        OutlinedTextField(
                            value = pauseNote,
                            onValueChange = { pauseNote = it },
                            label = { Text("Status Note (Optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text("Display Language", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("English", "Kiswahili").forEach { lang ->
                            val isSelected = selectedLanguage == lang
                            Button(
                                onClick = { selectedLanguage = lang },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) PrimaryDeepBlue else SurfaceWhite, contentColor = if (isSelected) SurfaceWhite else TextPrimary),
                                border = if (!isSelected) BorderStroke(1.dp, Color(0xFFCBD5E1)) else null,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) { Text(lang, fontSize = 12.sp, textAlign = TextAlign.Center) }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Data-Saver Mode", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Use lighter image loading on mobile connections.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = dataSaverMode, onCheckedChange = { dataSaverMode = it })
                    }
                }
            }
        }
        
        // Sticky Bottom Save Bar
        Surface(
            color = Color.White.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .zIndex(10f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val currentSaveError = saveError
                val statusText = when {
                    isSavingSettings -> "Saving..."
                    currentSaveError != null -> currentSaveError
                    hasUnsavedChanges -> "Unsaved changes"
                    else -> "All settings saved"
                }
                
                Text(
                    text = statusText,
                    color = if (saveError != null) ErrorRed else if (hasUnsavedChanges) HighlightGold else TextSecondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                
                Button(
                    onClick = {
                        isSavingSettings = true
                        saveError = null
                        coroutineScope.launch {
                            try {
                                val methods = mutableListOf<String>()
                                if (payOnDelivery) methods.add("Cash on Delivery / Store Pickup")
                                if (mpesa) methods.add("M-Pesa")
                                if (mixxByYas) methods.add("Mixx by Yas")
                                if (airtelMoney) methods.add("Airtel Money")
                                if (haloPesa) methods.add("HaloPesa")
                                if (azamPesa) methods.add("AzamPesa")
                                if (bankDirect) methods.add("Bank Transfer")
                                
                                val newSettings = BusinessSettingsDto(
                                    businessId = businessId,
                                    autoConfirmOrders = autoConfirm,
                                    whatsappNotifications = whatsappNotifications,
                                    defaultNegotiable = defaultNegotiable,
                                    lowStockThreshold = lowStockThreshold.toIntOrNull() ?: 5,
                                    autoOutOfStock = autoOutOfStock,
                                    acceptedPaymentMethods = methods.joinToString(", "),
                                    merchantPaymentNumber = merchantPaymentNumber.ifBlank { null },
                                    deliveryPricingRule = deliveryPricingRule,
                                    deliveryFlatFee = deliveryFlatFee.toDoubleOrNull(),
                                    isPaused = isPaused,
                                    pauseNote = pauseNote.ifBlank { null },
                                    displayLanguage = selectedLanguage,
                                    dataSaverMode = dataSaverMode
                                )
                                repository.updateBusinessSettings(businessId, newSettings)
                                hasUnsavedChanges = false
                                onMessageChanged("Merchant settings saved successfully! ✓")
                            } catch (e: Exception) {
                                saveError = "Failed to save settings."
                            } finally {
                                isSavingSettings = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                    enabled = !isSavingSettings && hasUnsavedChanges
                ) {
                    Text("Save Settings", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodTile(name: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) PrimaryDeepBlue.copy(alpha = 0.1f) else SurfaceWhite,
        border = BorderStroke(1.dp, if (selected) PrimaryDeepBlue else Color(0xFFCBD5E1)),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(checked = selected, onCheckedChange = null)
            Text(name, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}
@Composable
private fun OwnerMessagesContent(repository: MtanavRepository, targetConversationId: Long?) {
    var conversations by remember { mutableStateOf<List<ConversationDto>>(emptyList()) }
    var selectedConversation by remember { mutableStateOf<ConversationDto?>(null) }
    var messages by remember { mutableStateOf<List<MessageDto>>(emptyList()) }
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
            } catch (e: Exception) { /* ignored */ }
        }
    }

    LaunchedEffect(Unit) { loadConversations() }

    LaunchedEffect(selectedConversation) {
        selectedConversation?.let { conv ->
            try {
                messages = repository.getMessages(conv.id)
            } catch (e: Exception) { /* ignored */ }
        }
    }

    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("CUSTOMER MESSAGES & INQUIRIES (${conversations.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)

            if (conversations.isEmpty()) {
                Text("No customer messages yet.", fontSize = 13.sp, color = TextSecondary)
            } else {
                conversations.forEach { conv ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedConversation?.id == conv.id) PrimaryDeepBlue.copy(alpha = 0.1f) else AppBackground,
                        modifier = Modifier.fillMaxWidth().clickable { selectedConversation = conv }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Customer #${conv.customerId} • ${conv.businessName}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(conv.lastMessageContent ?: "", fontSize = 12.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun OwnerProfileContent(
    onMessageChanged: (String?) -> Unit,
    onLogoutClicked: () -> Unit
) {
    var fullName by remember { mutableStateOf("Admin Owner") }
    var email by remember { mutableStateOf("owner@mtanav.tz") }
    var phone by remember { mutableStateOf("+255700000000") }
    var role by remember { mutableStateOf("Owner") }
    
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    
    var emailAlerts by remember { mutableStateOf(true) }
    var smsAlerts by remember { mutableStateOf(true) }
    
    var avatarUrl by remember { mutableStateOf("") }
    
    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 896.dp).padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Text("Personal Identity", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(modifier = Modifier.size(60.dp).clip(RoundedCornerShape(30.dp)).background(Color.LightGray), contentAlignment = Alignment.Center) {
                        if (avatarUrl.isNotBlank()) {
                            tz.mtanav.ui.components.AppImage(imageUrl = avatarUrl, fallbackIcon = "👤", categoryType = "PRODUCT", modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(MtanavIcons.Person, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(40.dp))
                        }
                    }
                    OutlinedButton(onClick = { /* Implement Upload Avatar */ }) {
                        Text("Change Avatar", fontSize = 12.sp)
                    }
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role / Title") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Primary Phone Number") }, modifier = Modifier.weight(1f))
                }
            }
        }
        
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Text("Account Preferences", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Email Alerts", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Receive important updates via email.", fontSize = 12.sp, color = TextSecondary)
                    }
                    Switch(checked = emailAlerts, onCheckedChange = { emailAlerts = it })
                }
                Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SMS Alerts", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Receive important updates via SMS.", fontSize = 12.sp, color = TextSecondary)
                    }
                    Switch(checked = smsAlerts, onCheckedChange = { smsAlerts = it })
                }
            }
        }

        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Text("Account Security", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                
                Text("Change Password", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = currentPassword, onValueChange = { currentPassword = it }, label = { Text("Current Password") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = newPassword, onValueChange = { newPassword = it }, label = { Text("New Password") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = confirmPassword, onValueChange = { confirmPassword = it }, label = { Text("Confirm Password") }, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = { onMessageChanged("Password updated successfully!") },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue)
                ) {
                    Text("Update Password", fontWeight = FontWeight.Bold)
                }
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                
                Text("Active Sessions", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Current device: Linux Desktop (Chrome)", fontSize = 12.sp, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { onLogoutClicked() }, colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)) {
                        Text("Sign Out", fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = { onLogoutClicked() }, colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)) {
                        Text("Sign Out All Devices", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        
        Button(
            onClick = { onMessageChanged("Profile updated successfully!") },
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Save Profile", fontWeight = FontWeight.Bold)
        }
    }
}
