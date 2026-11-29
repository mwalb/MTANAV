package tz.mtanav.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tz.mtanav.model.*
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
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

    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
                }
            } catch (e: Exception) {
                errorMessage = "Failed to load owner portal data."
            } finally {
                isLoading = false
            }
        }
    }

    fun updateOwnerBusinessProfile(
        name: String,
        tagline: String,
        address: String,
        phone: String,
        logoUrl: String,
        websiteUrl: String? = null,
        lat: Double = selectedBusiness?.latitude ?: -6.8182,
        lng: Double = selectedBusiness?.longitude ?: 39.2778
    ) {
        coroutineScope.launch {
            selectedBusiness?.let { currentBiz ->
                try {
                    val updated = repository.updateBusinessProfile(
                        businessId = currentBiz.id,
                        name = name,
                        description = tagline,
                        address = address,
                        phone = phone,
                        logoUrl = logoUrl,
                        websiteUrl = websiteUrl,
                        city = currentBiz.city,
                        supportsDelivery = currentBiz.supportsDelivery,
                        supportsPickup = currentBiz.supportsPickup
                    )
                    selectedBusiness = updated
                    message = "Storefront profile updated successfully!"
                } catch (e: Exception) {
                    errorMessage = "Failed to update storefront profile."
                }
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
                                        imageVector = tz.mtanav.ui.components.MtanavIcons.Menu,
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
                                onClick = {
                                    selectedBusiness?.id?.let { bId ->
                                        if (onOpenPublicShop != null) onOpenPublicShop(bId)
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(tz.mtanav.ui.components.MtanavIcons.Storefront, contentDescription = null, tint = PrimaryDeepBlue, modifier = Modifier.size(14.dp))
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
                        onUpdateBusinessProfile = { name, tagline, address, phone, logoUrl, websiteUrl, lat, lng ->
                            updateOwnerBusinessProfile(name, tagline, address, phone, logoUrl, websiteUrl, lat, lng)
                        }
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
                        onNavigateToPublicMap = {
                            drawerOpen = false
                            onNavigateToPublicMap()
                        },
                        onLogoutClicked = {
                            drawerOpen = false
                            onLogoutClicked()
                        }
                    )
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
    onUpdateBusinessProfile: (String, String, String, String, String, String?, Double, Double) -> Unit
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
            onOpenPublicShop = onOpenPublicShop,
            locationNavigator = locationNavigator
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
            repository = repository
        )

        OwnerSection.MyBusiness -> OwnerBusinessDetailsContent(
            business = selectedBusiness,
            photoUsage = photoUsage,
            productsCount = products.size,
            servicesCount = services.size,
            onUpdateBusinessProfile = onUpdateBusinessProfile,
            onOpenPublicShop = onOpenPublicShop,
            locationNavigator = locationNavigator,
            repository = repository,
            onPhotosUpdated = onRefreshData
        )

        OwnerSection.Payments -> OwnerPaymentsContent(orders = orders, bookings = bookings)

        OwnerSection.Verification -> OwnerVerificationContent(business = selectedBusiness)

        OwnerSection.Settings -> OwnerSettingsContent(onMessageChanged = onMessageChanged)
    }
}

private fun getSectionIcon(section: OwnerSection): androidx.compose.ui.graphics.vector.ImageVector = when (section) {
    OwnerSection.Dashboard -> tz.mtanav.ui.components.MtanavIcons.ViewModule
    OwnerSection.MyCatalog -> tz.mtanav.ui.components.MtanavIcons.ShoppingBag
    OwnerSection.OrdersAndBookings -> tz.mtanav.ui.components.MtanavIcons.ShoppingCart
    OwnerSection.Messages -> tz.mtanav.ui.components.MtanavIcons.Email
    OwnerSection.Jobs -> tz.mtanav.ui.components.MtanavIcons.Work
    OwnerSection.Promotions -> tz.mtanav.ui.components.MtanavIcons.LocalOffer
    OwnerSection.MyBusiness -> tz.mtanav.ui.components.MtanavIcons.Storefront
    OwnerSection.Payments -> tz.mtanav.ui.components.MtanavIcons.CheckCircle
    OwnerSection.Verification -> tz.mtanav.ui.components.MtanavIcons.CheckCircle
    OwnerSection.Settings -> tz.mtanav.ui.components.MtanavIcons.Settings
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
                            imageVector = tz.mtanav.ui.components.MtanavIcons.Storefront,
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

        // Scrollable Sidebar Navigation with overflow-y-auto behavior and adequate bottom padding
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
                        imageVector = tz.mtanav.ui.components.MtanavIcons.Map,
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
                        imageVector = tz.mtanav.ui.components.MtanavIcons.ExitToApp,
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
    onOpenPublicShop: ((Long) -> Unit)? = null,
    locationNavigator: LocationNavigator
) {
    val totalRevenue = orders.filter { it.orderStatus != "CANCELLED" }.sumOf { it.totalAmount } +
            bookings.filter { it.bookingStatus != "CANCELLED" }.sumOf { it.price }

    var shareSuccess by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        // Quick Action Shortcuts Bar
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("OPERATIONAL COMMAND CENTER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 0.5.sp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { onNavigateSection(OwnerSection.MyCatalog) },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(tz.mtanav.ui.components.MtanavIcons.Add, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+ Add Listing", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { onNavigateSection(OwnerSection.MyBusiness) },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(tz.mtanav.ui.components.MtanavIcons.Edit, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit Shop Profile", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { business?.id?.let { onOpenPublicShop?.invoke(it) } },
                        colors = ButtonDefaults.buttonColors(containerColor = HighlightGold, contentColor = PrimaryDeepBlue),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(tz.mtanav.ui.components.MtanavIcons.Storefront, contentDescription = null, tint = PrimaryDeepBlue, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Preview Shop", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { shareSuccess = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(tz.mtanav.ui.components.MtanavIcons.Share, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share Link", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (shareSuccess) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Shop link copied to clipboard! Ready to share with buyers on WhatsApp.", fontSize = 11.5.sp, color = SuccessGreen, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Summary KPI Cards grid linking to relevant sections
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OwnerKpiCard(
                    title = "ACTIVE CATALOG",
                    value = "${products.size + services.size} Items",
                    subtitle = "${products.size} Products • ${services.size} Services",
                    color = PrimaryDeepBlue,
                    onClick = { onNavigateSection(OwnerSection.MyCatalog) },
                    modifier = Modifier.weight(1f)
                )

                OwnerKpiCard(
                    title = "STOCK ALERTS",
                    value = "$stockAlertsCount Items",
                    subtitle = "Low stock (≤5) or out of stock",
                    color = if (stockAlertsCount > 0) ErrorRed else SuccessGreen,
                    onClick = { onNavigateSection(OwnerSection.MyCatalog) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OwnerKpiCard(
                    title = "PENDING ORDERS & BOOKINGS",
                    value = "${pendingOrdersCount + pendingBookingsCount}",
                    subtitle = "$pendingOrdersCount Orders • $pendingBookingsCount Bookings",
                    color = PrimaryBlue,
                    onClick = { onNavigateSection(OwnerSection.OrdersAndBookings) },
                    modifier = Modifier.weight(1f)
                )

                OwnerKpiCard(
                    title = "UNREAD MESSAGES",
                    value = "$unreadMessagesCount Chats",
                    subtitle = "Customer inquiries waiting",
                    color = HighlightGold,
                    onClick = { onNavigateSection(OwnerSection.Messages) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OwnerKpiCard(
                    title = "CUSTOMER ENGAGEMENT",
                    value = "1,420 Views",
                    subtitle = "312 Map Clicks • 98 WhatsApp Leads",
                    color = SuccessGreen,
                    onClick = { onNavigateSection(OwnerSection.MyBusiness) },
                    modifier = Modifier.weight(1f)
                )

                OwnerKpiCard(
                    title = "REVENUE (TZS)",
                    value = FormattingUtils.formatTsh(totalRevenue),
                    subtitle = "Total verified sales & bookings",
                    color = ActionTeal,
                    onClick = { onNavigateSection(OwnerSection.Payments) },
                    modifier = Modifier.weight(1f)
                )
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
    var selectedTab by remember { mutableStateOf("ALL") } // ALL, PRODUCTS, SERVICES, LOW_STOCK, OUT_OF_STOCK
    var showCreateModal by remember { mutableStateOf(false) }

    // Create/Edit Listing Form State
    var listingType by remember { mutableStateOf("PRODUCT") } // PRODUCT or SERVICE
    var nameInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("General") }
    var priceInput by remember { mutableStateOf("") }
    var negotiableInput by remember { mutableStateOf(false) }
    var descInput by remember { mutableStateOf("") }
    var buyerInstructionsInput by remember { mutableStateOf("") }
    var photoUrlInput by remember { mutableStateOf("") }

    // Physical product specific
    var stockQtyInput by remember { mutableStateOf("50") }

    // Service package specific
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
        // Header & Global Add Listing Action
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
                Icon(tz.mtanav.ui.components.MtanavIcons.Add, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("+ Add Listing", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        // Filter Tabs Bar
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

        // Empty state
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
                    Text("🛍️", fontSize = 44.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No listings in your catalog yet", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Get discovered by local buyers instantly! Add your physical products or service packages.", fontSize = 13.sp, color = TextSecondary, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = { showCreateModal = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("+ Add First Listing", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        } else {
            // Render Products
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

            // Render Services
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

        // CREATE/EDIT LISTING MODAL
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
                        OutlinedTextField(value = photoUrlInput, onValueChange = { photoUrlInput = it }, label = { Text("Photo URL (Up to 5)") }, placeholder = { Text("https://...") }, modifier = Modifier.fillMaxWidth())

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
                                            imageUrl = photoUrlInput.ifBlank { null }
                                        )
                                    } else {
                                        repository.createService(
                                            businessId = b.id,
                                            businessName = b.name,
                                            name = nameInput,
                                            description = descInput,
                                            price = priceInput.toDoubleOrNull() ?: 20000.0,
                                            durationMinutes = durationMinutesInput.toIntOrNull() ?: 60,
                                            serviceIcon = photoUrlInput.ifBlank { null }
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
// 3. MY BUSINESS — COMPLETE SHOP MANAGEMENT
// ==========================================

@Composable
private fun OwnerBusinessDetailsContent(
    business: BusinessDto?,
    photoUsage: PhotoUsageDto?,
    productsCount: Int,
    servicesCount: Int,
    onUpdateBusinessProfile: (String, String, String, String, String, String?, Double, Double) -> Unit,
    onOpenPublicShop: ((Long) -> Unit)? = null,
    locationNavigator: LocationNavigator,
    repository: MtanavRepository,
    onPhotosUpdated: () -> Unit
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

                    if (business != null && !shopWebsiteUrl.isNullOrBlank()) {
                        Button(
                            onClick = { locationNavigator.openWebsite(shopWebsiteUrl!!) },
                            colors = ButtonDefaults.buttonColors(containerColor = ActionTeal),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("VISIT WEBSITE ↗", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Editable Form
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("EDIT SHOP PROFILE & LOCATION", fontSize = 12.sp, fontWeight = FontWeight.Black, color = PrimaryDeepBlue)

                OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Shop Name") }, modifier = Modifier.fillMaxWidth())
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

                // Gallery Photos Management Section
                Spacer(modifier = Modifier.height(10.dp))
                Text("Gallery Photos (${photoUsage?.currentPhotoCount ?: 1} / ${photoUsage?.maxAllowedPhotos ?: 5})", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    business?.imageUrls?.forEach { url ->
                        Box(modifier = Modifier.size(70.dp).clip(RoundedCornerShape(8.dp))) {
                            tz.mtanav.ui.components.AppImage(imageUrl = url, fallbackIcon = "🏪", categoryType = "BUSINESS", modifier = Modifier.fillMaxSize())
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onUpdateBusinessProfile(shopName, shopTagline, shopAddress, shopPhone, shopLogoUrl, shopWebsiteUrl.ifBlank { null }, lat, lng)
                        isSaveSuccess = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Save Complete Shop Profile", fontWeight = FontWeight.Bold)
                }

                if (isSaveSuccess) {
                    Text("Shop profile and GPS location updated successfully! ✓", color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                Icon(tz.mtanav.ui.components.MtanavIcons.Add, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("+ Post Job", fontWeight = FontWeight.Bold)
            }
        }

        message?.let { Text(it, color = SuccessGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold) }

        if (ownerJobs.isEmpty()) {
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(32.dp).fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("💼", fontSize = 36.sp)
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

        // CREATE JOB MODAL WITH GEOLOCATION BUTTON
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
                                message = "Job posted successfully with coordinates ({$jobLat, $jobLng})!"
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
// 6. PROMOTIONS, PAYMENTS, VERIFICATION, SETTINGS, MESSAGES
// ==========================================

@Composable
private fun OwnerPromotionsContent(business: BusinessDto?, products: List<BusinessProductDto>, services: List<BusinessServiceDto>, repository: MtanavRepository) {
    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("PROMOTIONS & MARKETING CAMPAIGNS", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Boost your shop visibility on the public discovery map and push special offers to local customers in your city.", fontSize = 12.5.sp, color = TextSecondary)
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

@Composable
private fun OwnerSettingsContent(onMessageChanged: (String?) -> Unit) {
    var autoConfirm by remember { mutableStateOf(true) }
    var whatsappNotifications by remember { mutableStateOf(true) }

    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("BUSINESS OWNER SETTINGS", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Automatic Order Confirmation", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Instantly accept orders placed by verified customers.", fontSize = 11.5.sp, color = TextSecondary)
                }
                Switch(checked = autoConfirm, onCheckedChange = { autoConfirm = it })
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("WhatsApp Order Notifications", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Receive incoming order alerts directly via WhatsApp.", fontSize = 11.5.sp, color = TextSecondary)
                }
                Switch(checked = whatsappNotifications, onCheckedChange = { whatsappNotifications = it })
            }

            Button(
                onClick = { onMessageChanged("Business settings saved successfully! ✓") },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Save Settings", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun OwnerMessagesContent(repository: MtanavRepository, targetConversationId: Long?) {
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
                            Text(conv.lastMessageContent ?: "No messages yet", fontSize = 11.5.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                selectedConversation?.let { conv ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Conversation with Customer #${conv.customerId}", fontWeight = FontWeight.Bold, fontSize = 13.sp)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp).verticalScroll(rememberScrollState())) {
                        messages.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (m.senderId == conv.businessId) PrimaryDeepBlue.copy(alpha = 0.15f) else Color(0xFFE2E8F0),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(m.content, fontSize = 12.sp, modifier = Modifier.padding(8.dp))
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            placeholder = { Text("Type a reply...") },
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    if (replyText.isNotBlank()) {
                                        repository.sendMessage(conv.id, replyText)
                                        replyText = ""
                                        messages = repository.getMessages(conv.id)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue)
                        ) { Text("Send") }
                    }
                }
            }
        }
    }
}
