package tz.mtanav.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tz.mtanav.model.*
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
import tz.mtanav.ui.components.*
import tz.mtanav.ui.map.LocationNavigator
import tz.mtanav.util.FormattingUtils

private val WhatsAppBrandGreen = Color(0xFF25D366)

enum class CustomerSection {
    OrdersAndBookings,
    Messages,
    Saved,
    MyJobs,
    EarnAndPayments,
    Settings
}

enum class OrdersSubTab {
    Orders,
    Bookings,
    Cart
}

enum class SavedSubTab {
    Shops,
    Offers
}

enum class EarnPaymentsSubTab {
    ReferralsAndWallet,
    PaymentHistory
}

private fun sectionLabel(section: CustomerSection, language: AppLanguage): String = when (section) {
    CustomerSection.OrdersAndBookings -> MtanavStrings.tabOrdersBookings(language)
    CustomerSection.Messages -> MtanavStrings.tabMessages(language)
    CustomerSection.Saved -> MtanavStrings.tabSaved(language)
    CustomerSection.MyJobs -> MtanavStrings.tabMyJobs(language)
    CustomerSection.EarnAndPayments -> MtanavStrings.tabPayments(language)
    CustomerSection.Settings -> MtanavStrings.tabSettings(language)
}

private fun sectionIcon(section: CustomerSection): ImageVector = when (section) {
    CustomerSection.OrdersAndBookings -> MtanavIcons.ShoppingCart
    CustomerSection.Messages -> MtanavIcons.Chat
    CustomerSection.Saved -> MtanavIcons.Bookmark
    CustomerSection.MyJobs -> MtanavIcons.Work
    CustomerSection.EarnAndPayments -> MtanavIcons.Monetization
    CustomerSection.Settings -> MtanavIcons.Settings
}

private val LOCAL_PAYMENT_METHODS = listOf(
    "M-Pesa",
    "Mixx by Yas",
    "Airtel Money",
    "HaloPesa",
    "Pay on Delivery"
)

private val WITHDRAWAL_PROVIDERS = listOf(
    "M_PESA" to "M-Pesa",
    "MIXX_BY_YAS" to "Mixx by Yas",
    "AIRTEL_MONEY" to "Airtel Money",
    "HALOPESA" to "HaloPesa"
)

private fun normalizePaymentMethod(raw: String?): String {
    val value = raw?.trim()?.lowercase() ?: return "M-Pesa"
    return when {
        value.contains("mixx") || value.contains("tigo") || value.contains("yas") -> "Mixx by Yas"
        value.contains("airtel") -> "Airtel Money"
        value.contains("halo") -> "HaloPesa"
        value.contains("azam") -> "AzamPesa"
        value.contains("bank") -> "Bank"
        value.contains("card") || value.contains("visa") || value.contains("master") -> "Card"
        value.contains("cash") || value.contains("cod") || value.contains("delivery") -> "Pay on Delivery"
        value.contains("m-pesa") || value.contains("mpesa") || value.contains("mobile") -> "M-Pesa"
        else -> raw.trim().ifEmpty { "M-Pesa" }
    }
}

private fun paymentBadgeColors(method: String): Pair<Color, Color> = when (normalizePaymentMethod(method)) {
    "M-Pesa" -> Color(0xFF1B8E4A).copy(alpha = 0.14f) to Color(0xFF136935)
    "Mixx by Yas" -> Color(0xFF1565C0).copy(alpha = 0.14f) to Color(0xFF0D47A1)
    "Airtel Money" -> Color(0xFFC62828).copy(alpha = 0.13f) to Color(0xFF9B1C1C)
    "HaloPesa" -> Color(0xFFD97706).copy(alpha = 0.16f) to Color(0xFF92400E)
    "AzamPesa" -> Color(0xFF0284C7).copy(alpha = 0.14f) to Color(0xFF0369A1)
    "Bank", "Card" -> AuthPrimaryGreen.copy(alpha = 0.12f) to AuthPrimaryGreen
    else -> HighlightGold.copy(alpha = 0.22f) to Warning
}

@Composable
fun CustomerPortalScreen(
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    cartItems: List<CartItem>,
    initialSection: CustomerSection = CustomerSection.OrdersAndBookings,
    initialOrdersSubTab: OrdersSubTab = OrdersSubTab.Orders,
    initialSavedSubTab: SavedSubTab = SavedSubTab.Shops,
    initialEarnSubTab: EarnPaymentsSubTab = EarnPaymentsSubTab.ReferralsAndWallet,
    targetConversationId: Long? = null,
    targetBusinessIdForMessage: Long? = null,
    onNavigateToPublicMap: () -> Unit,
    onBrowseJobsClicked: () -> Unit = {},
    onOpenShopClicked: (Long) -> Unit = {},
    onLogoutClicked: () -> Unit,
    onCartUpdated: (List<CartItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current

    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    var activeOrdersSubTab by remember(initialOrdersSubTab) { mutableStateOf(initialOrdersSubTab) }
    var activeSavedSubTab by remember(initialSavedSubTab) { mutableStateOf(initialSavedSubTab) }
    var activeEarnSubTab by remember(initialEarnSubTab) { mutableStateOf(initialEarnSubTab) }

    var orders by remember { mutableStateOf<List<OrderDto>>(emptyList()) }
    var bookings by remember { mutableStateOf<List<BookingDto>>(emptyList()) }

    var isLoading by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val cartItemCount = cartItems.sumOf { it.quantity }

    fun loadCustomerData() {
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                orders = repository.getCustomerOrders()
                bookings = repository.getCustomerBookings()
            } catch (_: Throwable) {
                errorMessage = MtanavStrings.failedToLoad(language)
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadCustomerData()
    }

    @Composable
    fun SectionContent(contentPadding: PaddingValues) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
        ) {
            // Section Title Row (clean, zero redundant map buttons)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sectionLabel(activeSection, language),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = AuthPrimaryGreen
                    )
                    Text(
                        text = "${MtanavStrings.myAccount(language)} • ${repository.currentUser?.fullName ?: "Customer"}",
                        fontSize = 12.5.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            feedbackMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = msg,
                            color = SuccessGreen,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { feedbackMessage = null },
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(MtanavIcons.Close, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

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

            when (activeSection) {
                CustomerSection.OrdersAndBookings -> {
                    // Sub-tabs: Orders | Bookings | Cart
                    SubTabBar(
                        tabs = listOf(
                            "${MtanavStrings.subTabOrders(language)} (${orders.size})",
                            "${MtanavStrings.subTabBookings(language)} (${bookings.size})",
                            "${MtanavStrings.subTabCart(language)} ($cartItemCount)"
                        ),
                        selectedIndex = activeOrdersSubTab.ordinal,
                        onSelect = { idx ->
                            activeOrdersSubTab = OrdersSubTab.entries[idx]
                            feedbackMessage = null
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    when (activeOrdersSubTab) {
                        OrdersSubTab.Orders -> CustomerOrdersContent(
                            orders = orders,
                            isLoading = isLoading,
                            language = language,
                            repository = repository,
                            locationNavigator = locationNavigator,
                            onCancelOrder = { orderId ->
                                coroutineScope.launch {
                                    try {
                                        repository.cancelOrder(orderId)
                                        orders = repository.getCustomerOrders()
                                        feedbackMessage = MtanavStrings.orderCancelled(language)
                                    } catch (_: Throwable) {
                                        errorMessage = MtanavStrings.failedToLoad(language)
                                    }
                                }
                            }
                        )

                        OrdersSubTab.Bookings -> CustomerBookingsContent(
                            bookings = bookings,
                            isLoading = isLoading,
                            language = language,
                            repository = repository,
                            locationNavigator = locationNavigator,
                            onCancelBooking = { bookingId ->
                                coroutineScope.launch {
                                    try {
                                        repository.cancelBooking(bookingId)
                                        bookings = repository.getCustomerBookings()
                                        feedbackMessage = MtanavStrings.bookingCancelled(language)
                                    } catch (_: Throwable) {
                                        errorMessage = MtanavStrings.failedToLoad(language)
                                    }
                                }
                            }
                        )

                        OrdersSubTab.Cart -> CustomerCartContent(
                            cartItems = cartItems,
                            language = language,
                            repository = repository,
                            onCartUpdated = onCartUpdated,
                            onOrderPlacedSuccess = {
                                feedbackMessage = MtanavStrings.orderPlacedSuccess(language)
                                onCartUpdated(emptyList())
                                loadCustomerData()
                                activeOrdersSubTab = OrdersSubTab.Orders
                            }
                        )
                    }
                }

                CustomerSection.Messages -> CustomerMessagesContent(
                    repository = repository,
                    language = language,
                    targetConversationId = targetConversationId,
                    targetBusinessIdForMessage = targetBusinessIdForMessage
                )

                CustomerSection.Saved -> {
                    // Sub-tabs: Shops | Offers
                    SubTabBar(
                        tabs = listOf(
                            MtanavStrings.subTabShops(language),
                            MtanavStrings.subTabOffers(language)
                        ),
                        selectedIndex = activeSavedSubTab.ordinal,
                        onSelect = { idx ->
                            activeSavedSubTab = SavedSubTab.entries[idx]
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    when (activeSavedSubTab) {
                        SavedSubTab.Shops -> CustomerSavedShopsContent(
                            repository = repository,
                            locationNavigator = locationNavigator,
                            language = language,
                            onOpenShopClicked = onOpenShopClicked
                        )

                        SavedSubTab.Offers -> CustomerSavedOffersContent(
                            repository = repository,
                            language = language
                        )
                    }
                }

                CustomerSection.MyJobs -> CustomerJobApplicationsContent(
                    repository = repository,
                    language = language,
                    onBrowseJobsClicked = onBrowseJobsClicked
                )

                CustomerSection.EarnAndPayments -> {
                    SubTabBar(
                        tabs = listOf(
                            MtanavStrings.subTabReferralsWallet(language),
                            MtanavStrings.subTabPaymentHistory(language)
                        ),
                        selectedIndex = activeEarnSubTab.ordinal,
                        onSelect = { idx ->
                            activeEarnSubTab = EarnPaymentsSubTab.entries[idx]
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    when (activeEarnSubTab) {
                        EarnPaymentsSubTab.ReferralsAndWallet -> CustomerEarnWalletContent(
                            repository = repository,
                            locationNavigator = locationNavigator,
                            language = language
                        )

                        EarnPaymentsSubTab.PaymentHistory -> CustomerPaymentsContent(
                            repository = repository,
                            orders = orders,
                            bookings = bookings,
                            language = language
                        )
                    }
                }

                CustomerSection.Settings -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                        // Profile summary card
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            border = BorderStroke(1.dp, Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (language == AppLanguage.SW) "Taarifa za Akaunti" else "Account Profile",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = AuthPrimaryGreen
                                )
                                Text(
                                    text = repository.currentUser?.fullName ?: "Customer",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                repository.currentUser?.phoneNumber?.takeIf { it.isNotBlank() }?.let { phone ->
                                    Text(text = phone, fontSize = 13.sp, color = TextSecondary)
                                }
                                repository.currentUser?.email?.takeIf { it.isNotBlank() }?.let { email ->
                                    Text(text = email, fontSize = 12.5.sp, color = TextSecondary)
                                }
                            }
                        }

                        // Global Language Preference (SW | EN)
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            border = BorderStroke(1.dp, Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(18.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = MtanavStrings.languagePreference(language),
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (language == AppLanguage.SW) {
                                            "Mabadiliko ya lugha yatahifadhiwa kwa jukwaa zima."
                                        } else {
                                            "Your language choice applies across the entire CAMPNAV platform."
                                        },
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                LanguageTogglePill(
                                    language = language,
                                    onLanguageChange = { MtanavLocale.current = it }
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onLogoutClicked,
                            border = BorderStroke(1.dp, ErrorRed),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Icon(MtanavIcons.ExitToApp, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(MtanavStrings.signOut(language), color = ErrorRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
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
                CustomerSidebar(
                    activeSection = activeSection,
                    user = repository.currentUser,
                    cartItemCount = cartItemCount,
                    language = language,
                    onLanguageChange = { MtanavLocale.current = it },
                    onSectionSelected = {
                        activeSection = it
                        feedbackMessage = null
                    },
                    onBackToMap = onNavigateToPublicMap,
                    onLogoutClicked = onLogoutClicked,
                    modifier = Modifier.width(252.dp).fillMaxHeight()
                )

                VerticalDivider(color = Border, modifier = Modifier.fillMaxHeight().width(1.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(AppBackground)
                ) {
                    SectionContent(contentPadding = PaddingValues(24.dp))
                }
            }
        } else {
            // Mobile-first My Account layout
            Column(modifier = Modifier.fillMaxSize()) {
                // Compact dark green top bar with single "← Back to Map" + SW|EN + Sign out
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(AuthPrimaryGreen, PrimaryBlue)
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onNavigateToPublicMap,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = MtanavIcons.ArrowBack,
                                    contentDescription = null,
                                    tint = HighlightGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = MtanavStrings.backToMap(language),
                                    color = SurfaceWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = onLogoutClicked,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = MtanavIcons.ExitToApp,
                                    contentDescription = MtanavStrings.signOut(language),
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = MtanavStrings.myAccountHeader(language),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = HighlightGold,
                            letterSpacing = 1.sp
                        )
                        repository.currentUser?.let { u ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SurfaceWhite.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = MtanavIcons.Person,
                                        contentDescription = null,
                                        tint = HighlightGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = u.fullName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SurfaceWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Horizontal scrollable 5-tab pill strip
                Surface(
                    color = SurfaceWhite,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CustomerSection.entries.forEach { section ->
                            val isSelected = activeSection == section
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) AuthPrimaryGreen else AppBackground,
                                border = if (isSelected) null else BorderStroke(1.dp, Border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        activeSection = section
                                        feedbackMessage = null
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = sectionIcon(section),
                                        contentDescription = null,
                                        tint = if (isSelected) HighlightGold else TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = sectionLabel(section, language),
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) SurfaceWhite else TextPrimary,
                                        maxLines = 1
                                    )
                                    if (section == CustomerSection.OrdersAndBookings && cartItemCount > 0) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = HighlightGold
                                        ) {
                                            Text(
                                                text = "$cartItemCount",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                color = AuthPrimaryGreen,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = Border)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(AppBackground)
                ) {
                    SectionContent(contentPadding = PaddingValues(14.dp))
                }
            }
        }
    }
}

@Composable
private fun CustomerSidebar(
    activeSection: CustomerSection,
    user: UserDto?,
    cartItemCount: Int,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onSectionSelected: (CustomerSection) -> Unit,
    onBackToMap: () -> Unit,
    onLogoutClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.background(SurfaceWhite)
    ) {
        // Dark green branded header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(AuthPrimaryGreen, PrimaryBlue)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Text(
                text = "CAMPNAV",
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = SurfaceWhite,
                letterSpacing = 1.sp
            )
            Text(
                text = MtanavStrings.myAccountHeader(language),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = HighlightGold,
                letterSpacing = 1.1.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            user?.let {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceWhite.copy(alpha = 0.14f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = MtanavIcons.Person,
                            contentDescription = null,
                            tint = HighlightGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = it.fullName,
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

        // Single top "← Back to Map" button
        OutlinedButton(
            onClick = onBackToMap,
            border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(9.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = MtanavIcons.ArrowBack,
                    contentDescription = null,
                    tint = AuthPrimaryGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = MtanavStrings.backToMap(language),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AuthPrimaryGreen
                )
            }
        }

        // 5 Consolidated Navigation Tabs
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CustomerSection.entries.forEach { section ->
                val isSelected = activeSection == section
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
                                imageVector = sectionIcon(section),
                                contentDescription = null,
                                tint = if (isSelected) HighlightGold else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = sectionLabel(section, language),
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) SurfaceWhite else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (section == CustomerSection.OrdersAndBookings && cartItemCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = HighlightGold
                            ) {
                                Text(
                                    text = "$cartItemCount",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = AuthPrimaryGreen,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = Border, modifier = Modifier.padding(horizontal = 12.dp))

        // Compact footer: Sign out (Language toggle lives inside Account Settings)
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TextButton(
                onClick = onLogoutClicked,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = MtanavIcons.ExitToApp,
                    contentDescription = null,
                    tint = ErrorRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = MtanavStrings.signOut(language),
                    color = ErrorRed,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SubTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = PrimaryLight.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, Border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) AuthPrimaryGreen else Color.Transparent)
                        .clickable { onSelect(index) }
                        .padding(horizontal = 8.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) SurfaceWhite else AuthPrimaryGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = PrimaryLight,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AuthPrimaryGreen,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            subtitle?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = it,
                    fontSize = 12.5.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onActionClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuthPrimaryGreen,
                        contentColor = SurfaceWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val upper = status.uppercase()
    val (bg, fg) = when (upper) {
        "COMPLETED", "DELIVERED", "ACCEPTED", "PAID" -> SuccessGreen.copy(alpha = 0.14f) to SuccessGreen
        "CANCELLED", "REJECTED", "WITHDRAWN" -> ErrorRed.copy(alpha = 0.13f) to ErrorRed
        "PENDING", "UPCOMING", "SUBMITTED" -> HighlightGold.copy(alpha = 0.22f) to Warning
        else -> PrimaryLight to AuthPrimaryGreen
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = upper,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PaymentMethodBadge(method: String) {
    val label = normalizePaymentMethod(method)
    val (bg, fg) = paymentBadgeColors(label)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun OrderBookingActionButtons(
    navigateLabel: String,
    language: AppLanguage,
    onWhatsAppClick: () -> Unit,
    onCallClick: () -> Unit,
    onNavigateClick: () -> Unit,
    onCancelClick: (() -> Unit)? = null
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 560.dp
        if (isWide) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onWhatsAppClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppBrandGreen,
                        contentColor = SurfaceWhite
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(MtanavIcons.Chat, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(MtanavStrings.whatsapp(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onCallClick,
                    border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(MtanavIcons.Phone, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(MtanavStrings.call(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AuthPrimaryGreen, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onNavigateClick,
                    border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(MtanavIcons.Navigation, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(navigateLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AuthPrimaryGreen, maxLines = 1)
                }

                if (onCancelClick != null) {
                    OutlinedButton(
                        onClick = onCancelClick,
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(MtanavIcons.Close, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(MtanavStrings.cancelAction(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ErrorRed, maxLines = 1)
                    }
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onWhatsAppClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppBrandGreen,
                            contentColor = SurfaceWhite
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(MtanavIcons.Chat, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(MtanavStrings.whatsapp(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onCallClick,
                        border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(MtanavIcons.Phone, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(MtanavStrings.call(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AuthPrimaryGreen, maxLines = 1)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onNavigateClick,
                        border = BorderStroke(1.dp, AuthPrimaryGreen.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(MtanavIcons.Navigation, contentDescription = null, tint = AuthPrimaryGreen, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(navigateLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AuthPrimaryGreen, maxLines = 1)
                    }

                    if (onCancelClick != null) {
                        OutlinedButton(
                            onClick = onCancelClick,
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(MtanavIcons.Close, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(MtanavStrings.cancelAction(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ErrorRed, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// ORDERS & BOOKINGS CONTENT
// ==========================================

@Composable
private fun CustomerOrdersContent(
    orders: List<OrderDto>,
    isLoading: Boolean,
    language: AppLanguage,
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onCancelOrder: (Long) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    if (isLoading && orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AuthPrimaryGreen, modifier = Modifier.size(28.dp))
        }
        return
    }

    if (orders.isEmpty()) {
        EmptyStateCard(
            icon = MtanavIcons.ShoppingCart,
            title = MtanavStrings.noOrdersYet(language)
        )
        return
    }

    var pendingCancelOrderId by remember { mutableStateOf<Long?>(null) }

    pendingCancelOrderId?.let { orderId ->
        AlertDialog(
            onDismissRequest = { pendingCancelOrderId = null },
            title = { Text(if (language == AppLanguage.SW) "Ghairi Oda #$orderId?" else "Cancel Order #$orderId?", fontWeight = FontWeight.Bold) },
            text = { Text(if (language == AppLanguage.SW) "Una uhakika unataka kughairi oda hii?" else "Are you sure you want to cancel this order?") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingCancelOrderId = null
                        onCancelOrder(orderId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text(MtanavStrings.cancelAction(language), color = SurfaceWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelOrderId = null }) {
                    Text(if (language == AppLanguage.SW) "Hapana" else "Keep Order", color = AuthPrimaryGreen)
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        orders.forEach { ord ->
            val summary = ord.itemsSummary?.takeIf { it.isNotBlank() }
                ?: MtanavStrings.itemsCount(ord.itemCount, language)
            val statusUpper = ord.orderStatus.uppercase()
            val canCancel = statusUpper == "PENDING" || statusUpper == "CONFIRMED" || statusUpper == "UPCOMING"

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Order #${ord.id} • ${ord.businessName}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = summary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AuthPrimaryGreen
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = ord.deliveryAddress?.takeIf { it.isNotBlank() }
                                    ?: MtanavStrings.storePickup(language),
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Text(
                                text = FormattingUtils.formatDateReadable(ord.createdAt, fallback = ord.createdAt),
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = FormattingUtils.formatTsh(ord.totalAmount),
                            fontWeight = FontWeight.Black,
                            color = AuthPrimaryGreen,
                            fontSize = 15.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(ord.orderStatus)
                        PaymentMethodBadge(ord.paymentMethod)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OrderBookingActionButtons(
                        navigateLabel = MtanavStrings.navigateToShop(language),
                        language = language,
                        onWhatsAppClick = {
                            coroutineScope.launch {
                                val phone = ord.businessPhone?.takeIf { it.isNotBlank() }
                                    ?: repository.getBusinessPhone(ord.businessId)?.takeIf { it.isNotBlank() }
                                    ?: return@launch
                                locationNavigator.openWhatsApp(
                                    phoneNumber = phone,
                                    message = MtanavStrings.orderWhatsAppMessage(ord.id, ord.businessName, summary, language)
                                )
                            }
                        },
                        onCallClick = {
                            coroutineScope.launch {
                                val phone = ord.businessPhone?.takeIf { it.isNotBlank() }
                                    ?: repository.getBusinessPhone(ord.businessId)?.takeIf { it.isNotBlank() }
                                    ?: return@launch
                                locationNavigator.openPhoneCall(phone)
                            }
                        },
                        onNavigateClick = {
                            locationNavigator.launchGoogleMapsNavigation(
                                latitude = ord.businessLatitude,
                                longitude = ord.businessLongitude,
                                businessName = ord.businessName,
                                area = ord.deliveryAddress
                            )
                        },
                        onCancelClick = if (canCancel) {
                            { pendingCancelOrderId = ord.id }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerBookingsContent(
    bookings: List<BookingDto>,
    isLoading: Boolean,
    language: AppLanguage,
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onCancelBooking: (Long) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    if (isLoading && bookings.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AuthPrimaryGreen, modifier = Modifier.size(28.dp))
        }
        return
    }

    if (bookings.isEmpty()) {
        EmptyStateCard(
            icon = MtanavIcons.DateRange,
            title = MtanavStrings.noBookingsYet(language)
        )
        return
    }

    var pendingCancelBookingId by remember { mutableStateOf<Long?>(null) }

    pendingCancelBookingId?.let { bookingId ->
        AlertDialog(
            onDismissRequest = { pendingCancelBookingId = null },
            title = {
                Text(
                    if (language == AppLanguage.SW) "Ghairi Miadi #$bookingId?" else "Cancel Booking #$bookingId?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (language == AppLanguage.SW) "Una uhakika unataka kughairi miadi hii?" else "Are you sure you want to cancel this booking?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingCancelBookingId = null
                        onCancelBooking(bookingId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text(MtanavStrings.cancelAction(language), color = SurfaceWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelBookingId = null }) {
                    Text(if (language == AppLanguage.SW) "Hapana" else "Keep Booking", color = AuthPrimaryGreen)
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        bookings.forEach { book ->
            val statusUpper = book.bookingStatus.uppercase()
            val canCancel = statusUpper == "UPCOMING" ||
                statusUpper == "PENDING" ||
                statusUpper == "CONFIRMED"

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${book.serviceName} • ${book.businessName}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = MtanavIcons.DateRange,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${book.bookingDate} • ${book.bookingTime}",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                            book.notes?.takeIf { it.isNotBlank() }?.let { note ->
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = note,
                                    fontSize = 12.sp,
                                    color = AuthPrimaryGreen,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = FormattingUtils.formatTsh(book.price),
                            fontWeight = FontWeight.Black,
                            color = AuthPrimaryGreen,
                            fontSize = 15.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(book.bookingStatus)
                        PaymentMethodBadge(book.paymentMethod)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OrderBookingActionButtons(
                        navigateLabel = MtanavStrings.navigateToService(language),
                        language = language,
                        onWhatsAppClick = {
                            coroutineScope.launch {
                                val phone = book.businessPhone?.takeIf { it.isNotBlank() }
                                    ?: repository.getBusinessPhone(book.businessId)?.takeIf { it.isNotBlank() }
                                    ?: return@launch
                                locationNavigator.openWhatsApp(
                                    phoneNumber = phone,
                                    message = MtanavStrings.bookingWhatsAppMessage(
                                        serviceName = book.serviceName,
                                        shopName = book.businessName,
                                        date = book.bookingDate,
                                        time = book.bookingTime,
                                        lang = language
                                    )
                                )
                            }
                        },
                        onCallClick = {
                            coroutineScope.launch {
                                val phone = book.businessPhone?.takeIf { it.isNotBlank() }
                                    ?: repository.getBusinessPhone(book.businessId)?.takeIf { it.isNotBlank() }
                                    ?: return@launch
                                locationNavigator.openPhoneCall(phone)
                            }
                        },
                        onNavigateClick = {
                            locationNavigator.launchGoogleMapsNavigation(
                                latitude = book.businessLatitude,
                                longitude = book.businessLongitude,
                                businessName = book.businessName,
                                area = null
                            )
                        },
                        onCancelClick = if (canCancel) {
                            { pendingCancelBookingId = book.id }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerCartContent(
    cartItems: List<CartItem>,
    language: AppLanguage,
    repository: MtanavRepository,
    onCartUpdated: (List<CartItem>) -> Unit,
    onOrderPlacedSuccess: () -> Unit
) {
    var deliveryOption by remember { mutableStateOf("DELIVERY") }
    var deliveryAddress by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("M-Pesa") }
    var isPlacing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val subtotalAmount = cartItems.sumOf { it.unitPrice * it.quantity }
    val deliveryFee = if (deliveryOption == "DELIVERY") 3500.0 else 0.0
    val totalAmount = subtotalAmount + deliveryFee

    if (cartItems.isEmpty()) {
        EmptyStateCard(
            icon = MtanavIcons.ShoppingCart,
            title = MtanavStrings.cartEmptyTitle(language),
            subtitle = MtanavStrings.cartEmptyHint(language)
        )
        return
    }

    @Composable
    fun PaymentMethodGrid(isWide: Boolean) {
        if (isWide) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LOCAL_PAYMENT_METHODS.chunked(3).forEach { chunk ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        chunk.forEach { method ->
                            PaymentChoiceChip(
                                label = method,
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - chunk.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LOCAL_PAYMENT_METHODS.chunked(2).forEach { chunk ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        chunk.forEach { method ->
                            PaymentChoiceChip(
                                label = method,
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (chunk.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 700.dp

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Selected Items Card
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = MtanavStrings.selectedItemsLabel(language),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AuthPrimaryGreen
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    cartItems.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.productName} (${item.variantName ?: "Standard"})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${item.businessName} • Qty: ${item.quantity}",
                                    fontSize = 11.5.sp,
                                    color = TextSecondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = FormattingUtils.formatTsh(item.unitPrice * item.quantity),
                                    fontWeight = FontWeight.Black,
                                    color = AuthPrimaryGreen,
                                    fontSize = 13.5.sp
                                )
                                IconButton(
                                    onClick = {
                                        val updated = cartItems.toMutableList()
                                        updated.removeAt(index)
                                        onCartUpdated(updated)
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(MtanavIcons.Close, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        if (index < cartItems.lastIndex) {
                            HorizontalDivider(color = Border, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
            }

            // Delivery & Payment Card
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PaymentChoiceChip(
                            label = "${MtanavStrings.deliveryLabel(language)} (${FormattingUtils.formatTsh(3500.0)})",
                            selected = deliveryOption == "DELIVERY",
                            onClick = { deliveryOption = "DELIVERY" },
                            modifier = Modifier.weight(1f)
                        )
                        PaymentChoiceChip(
                            label = "${MtanavStrings.storePickup(language)} (${MtanavStrings.freeLabel(language)})",
                            selected = deliveryOption == "PICKUP",
                            onClick = { deliveryOption = "PICKUP" },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (deliveryOption == "DELIVERY") {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = deliveryAddress,
                            onValueChange = { deliveryAddress = it },
                            label = { Text(MtanavStrings.deliveryAddressLabel(language)) },
                            placeholder = { Text(MtanavStrings.deliveryAddressPlaceholder(language), fontSize = 12.sp) },
                            leadingIcon = { Icon(MtanavIcons.LocationOn, contentDescription = null, tint = AuthPrimaryGreen) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = MtanavStrings.paymentMethodLabel(language),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AuthPrimaryGreen
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PaymentMethodGrid(isWide = isWide)

                    HorizontalDivider(color = Border, modifier = Modifier.padding(vertical = 14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(MtanavStrings.subtotalLabel(language), fontSize = 12.5.sp, color = TextSecondary)
                        Text(FormattingUtils.formatTsh(subtotalAmount), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(MtanavStrings.deliveryFeeLabel(language), fontSize = 12.5.sp, color = TextSecondary)
                        Text(
                            text = if (deliveryFee > 0) FormattingUtils.formatTsh(deliveryFee) else MtanavStrings.freeLabel(language),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (deliveryFee > 0) TextPrimary else SuccessGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(MtanavStrings.totalAmountLabel(language), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(FormattingUtils.formatTsh(totalAmount), fontSize = 18.sp, fontWeight = FontWeight.Black, color = AuthPrimaryGreen)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isPlacing = true
                                try {
                                    repository.placeOrder(
                                        items = cartItems,
                                        deliveryAddress = deliveryAddress,
                                        deliveryOption = deliveryOption,
                                        paymentMethod = paymentMethod
                                    )
                                    onOrderPlacedSuccess()
                                } catch (_: Throwable) {
                                    // Handled quietly
                                } finally {
                                    isPlacing = false
                                }
                            }
                        },
                        enabled = !isPlacing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuthPrimaryGreen,
                            contentColor = SurfaceWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (isPlacing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SurfaceWhite, strokeWidth = 2.dp)
                        } else {
                            Icon(MtanavIcons.CheckCircle, contentDescription = null, tint = HighlightGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = MtanavStrings.confirmAndPay(language),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) AuthPrimaryGreen else AppBackground,
        border = BorderStroke(1.dp, if (selected) AuthPrimaryGreen else Border),
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) SurfaceWhite else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ==========================================
// MY JOB APPLICATIONS CONTENT
// ==========================================

@Composable
private fun CustomerJobApplicationsContent(
    repository: MtanavRepository,
    language: AppLanguage,
    onBrowseJobsClicked: () -> Unit
) {
    var applications by remember { mutableStateOf<List<JobApplicationDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val coroutineScope = rememberCoroutineScope()

    fun loadApps() {
        coroutineScope.launch {
            isLoading = true
            try {
                applications = repository.getMyJobApplications()
            } catch (_: Throwable) {
                applications = emptyList()
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadApps()
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AuthPrimaryGreen, modifier = Modifier.size(28.dp))
        }
        return
    }

    if (applications.isEmpty()) {
        EmptyStateCard(
            icon = MtanavIcons.Work,
            title = MtanavStrings.noJobApplicationsYet(language),
            subtitle = MtanavStrings.noJobApplicationsHint(language),
            actionLabel = MtanavStrings.browseLocalJobs(language),
            onActionClick = onBrowseJobsClicked
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        applications.forEach { app ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.jobTitle ?: "Job #${app.jobId}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${MtanavStrings.proposedRateLabel(language)}: ${FormattingUtils.formatTsh(app.proposedRate)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AuthPrimaryGreen
                            )
                            app.createdAt?.let {
                                Text(text = FormattingUtils.formatDateReadable(it, fallback = it), fontSize = 11.sp, color = TextSecondary)
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(app.status)
                    }

                    app.coverNote?.takeIf { it.isNotBlank() }?.let { note ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = note, fontSize = 12.sp, color = TextSecondary)
                    }

                    if (app.status != "WITHDRAWN" && app.status != "REJECTED" && app.status != "ACCEPTED") {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    try {
                                        repository.withdrawJobApplication(app.id)
                                        loadApps()
                                    } catch (_: Throwable) {
                                        // Ignored
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(
                                text = MtanavStrings.withdrawApplication(language),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SAVED CONTENT (SHOPS & OFFERS)
// ==========================================

@Composable
private fun CustomerSavedShopsContent(
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    language: AppLanguage,
    onOpenShopClicked: (Long) -> Unit
) {
    var savedShops by remember { mutableStateOf<List<BusinessMapDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val coroutineScope = rememberCoroutineScope()

    fun loadShops() {
        coroutineScope.launch {
            isLoading = true
            try {
                savedShops = repository.getSavedShops()
            } catch (_: Throwable) {
                savedShops = emptyList()
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadShops()
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AuthPrimaryGreen, modifier = Modifier.size(28.dp))
        }
        return
    }

    if (savedShops.isEmpty()) {
        EmptyStateCard(
            icon = MtanavIcons.Store,
            title = MtanavStrings.noSavedShops(language)
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        savedShops.forEach { shop ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = shop.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "${shop.address}, ${shop.city}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        TextButton(
                            onClick = {
                                coroutineScope.launch {
                                    repository.removeSavedShop(shop.id)
                                    loadShops()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(MtanavStrings.removeAction(language), color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OrderBookingActionButtons(
                        navigateLabel = MtanavStrings.viewShop(language),
                        language = language,
                        onWhatsAppClick = {
                            val phone = shop.phone?.takeIf { it.isNotBlank() } ?: return@OrderBookingActionButtons
                            locationNavigator.openWhatsApp(
                                phoneNumber = phone,
                                message = MtanavStrings.whatsappInquiryMessage(shop.name, null, language)
                            )
                        },
                        onCallClick = {
                            val phone = shop.phone?.takeIf { it.isNotBlank() } ?: return@OrderBookingActionButtons
                            locationNavigator.openPhoneCall(phone)
                        },
                        onNavigateClick = { onOpenShopClicked(shop.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerSavedOffersContent(
    repository: MtanavRepository,
    language: AppLanguage
) {
    var savedOffers by remember { mutableStateOf<List<PromotionDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val coroutineScope = rememberCoroutineScope()

    fun loadSaved() {
        coroutineScope.launch {
            isLoading = true
            try {
                savedOffers = repository.getSavedPromotions()
            } catch (_: Throwable) {
                savedOffers = emptyList()
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadSaved()
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AuthPrimaryGreen, modifier = Modifier.size(28.dp))
        }
        return
    }

    if (savedOffers.isEmpty()) {
        EmptyStateCard(
            icon = MtanavIcons.LocalOffer,
            title = MtanavStrings.noSavedOffers(language)
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        savedOffers.forEach { promo ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = promo.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = promo.businessName ?: "Business",
                                fontSize = 12.sp,
                                color = AuthPrimaryGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        promo.promotionalPrice?.let { price ->
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = FormattingUtils.formatTsh(price),
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = AuthPrimaryGreen
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = promo.description, fontSize = 12.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                repository.unsavePromotion(promo.id)
                                loadSaved()
                            }
                        },
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(MtanavStrings.removeAction(language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// EARN & REFERRALS WALLET CONTENT
// ==========================================

@Composable
private fun CustomerEarnWalletContent(
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    language: AppLanguage
) {
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    var dashboard by remember { mutableStateOf<EarnDashboardDto?>(null) }
    var destinations by remember { mutableStateOf<List<WithdrawalDestinationDto>>(emptyList()) }
    var withdrawals by remember { mutableStateOf<List<WithdrawalRequestDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isMutating by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var selectedProvider by remember { mutableStateOf("M_PESA") }
    var payoutDigits by remember { mutableStateOf("") }
    var holderName by remember { mutableStateOf(repository.currentUser?.fullName ?: "") }
    var selectedDestId by remember { mutableStateOf<Long?>(null) }
    var withdrawAmountText by remember { mutableStateOf("") }

    fun loadAll() {
        coroutineScope.launch {
            isLoading = true
            errorMsg = null
            try {
                dashboard = repository.getEarnDashboard()
                destinations = repository.getWithdrawalDestinations()
                withdrawals = repository.getWithdrawals()
                if (selectedDestId == null) {
                    selectedDestId = destinations.firstOrNull { it.isDefault }?.id ?: destinations.firstOrNull()?.id
                }
            } catch (e: Throwable) {
                errorMsg = e.message ?: MtanavStrings.failedToLoad(language)
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) { loadAll() }

    if (isLoading && dashboard == null) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AuthPrimaryGreen, modifier = Modifier.size(28.dp))
        }
        return
    }

    val dash = dashboard ?: EarnDashboardDto()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        message?.let { msg ->
            Surface(shape = RoundedCornerShape(10.dp), color = SuccessGreen.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                Text(msg, color = SuccessGreen, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(12.dp))
            }
        }
        errorMsg?.let { err ->
            Surface(shape = RoundedCornerShape(10.dp), color = ErrorRed.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                Text(err, color = ErrorRed, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(12.dp))
            }
        }

        // Real Wallet Balance Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AuthPrimaryGreen),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (language == AppLanguage.SW) "Salio la Pochi" else "Wallet Balance",
                    fontSize = 12.sp,
                    color = SurfaceWhite.copy(alpha = 0.8f),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = FormattingUtils.formatTsh(dash.availableBalance),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    color = HighlightGold
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (language == AppLanguage.SW) "Inasubiri" else "Pending", fontSize = 11.sp, color = SurfaceWhite.copy(alpha = 0.72f))
                        Text(FormattingUtils.formatTsh(dash.pendingEarnings), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (language == AppLanguage.SW) "Jumla" else "Total Earned", fontSize = 11.sp, color = SurfaceWhite.copy(alpha = 0.72f))
                        Text(FormattingUtils.formatTsh(dash.totalEarned), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (language == AppLanguage.SW) "Ubadilishaji" else "Conversion", fontSize = 11.sp, color = SurfaceWhite.copy(alpha = 0.72f))
                        Text(dash.conversionRate, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = HighlightGold)
                    }
                }
            }
        }

        // Referral Links Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (language == AppLanguage.SW) "Viungo vya Rufaa" else "Referral Links",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AuthPrimaryGreen
                    )
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isMutating = true
                                errorMsg = null
                                try {
                                    repository.createReferralLink("GENERAL", null)
                                    message = if (language == AppLanguage.SW) "Kiungo kimeundwa!" else "Referral link created!"
                                    loadAll()
                                } catch (e: Throwable) {
                                    errorMsg = e.message ?: MtanavStrings.failedToLoad(language)
                                } finally {
                                    isMutating = false
                                }
                            }
                        },
                        enabled = !isMutating,
                        colors = ButtonDefaults.buttonColors(containerColor = HighlightGold, contentColor = AuthPrimaryGreen),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(MtanavIcons.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (language == AppLanguage.SW) "Unda Kiungo" else "Create Link", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (dash.referralLinks.isEmpty()) {
                    Text(
                        text = if (language == AppLanguage.SW) {
                            "Unda kiungo chako cha rufaa na ushiriki WhatsApp kupata kamisheni."
                        } else {
                            "Create a referral link and share on WhatsApp to start earning commissions."
                        },
                        fontSize = 12.5.sp,
                        color = TextSecondary
                    )
                } else {
                    dash.referralLinks.forEach { link ->
                        val shareUrl = "https://mtanav-3.fly.dev/?ref=${link.code}"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AppBackground,
                            border = BorderStroke(1.dp, Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(link.code, fontSize = 13.5.sp, fontWeight = FontWeight.Black, color = AuthPrimaryGreen)
                                    Text(
                                        "${link.clicksCount} clicks • ${link.conversionsCount} sales",
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(shareUrl))
                                            message = if (language == AppLanguage.SW) "Kiungo kimenakiliwa!" else "Link copied!"
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(MtanavIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = AuthPrimaryGreen)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (language == AppLanguage.SW) "Nakili" else "Copy", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AuthPrimaryGreen)
                                    }
                                    Button(
                                        onClick = {
                                            val msg = if (language == AppLanguage.SW) {
                                                "Tafuta maduka na huduma karibu nawe kwenye CAMPNAV: $shareUrl"
                                            } else {
                                                "Discover shops & services near you on CAMPNAV: $shareUrl"
                                            }
                                            locationNavigator.openWhatsApp("", msg)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppBrandGreen),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(MtanavIcons.Share, contentDescription = null, modifier = Modifier.size(14.dp), tint = SurfaceWhite)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("WhatsApp", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Withdrawal Destinations & Request Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            border = BorderStroke(1.dp, Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (language == AppLanguage.SW) "Toa Pesa (Mobile Money)" else "Withdraw to Mobile Money",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AuthPrimaryGreen
                )

                if (destinations.isNotEmpty()) {
                    destinations.forEach { dest ->
                        val selected = selectedDestId == dest.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) PrimaryLight else AppBackground,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) AuthPrimaryGreen else Border),
                            modifier = Modifier.fillMaxWidth().clickable { selectedDestId = dest.id }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(dest.accountHolderName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text(dest.accountNumber, fontSize = 12.sp, color = TextSecondary)
                                }
                                PaymentMethodBadge(dest.providerName)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AuthCompactTextField(
                            value = withdrawAmountText,
                            onValueChange = { withdrawAmountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            placeholder = if (language == AppLanguage.SW) "Kiasi (TSh)" else "Amount (TSh)",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val destId = selectedDestId ?: return@Button
                                val amount = withdrawAmountText.toDoubleOrNull() ?: 0.0
                                if (amount <= 0 || amount > dash.availableBalance) {
                                    errorMsg = if (language == AppLanguage.SW) {
                                        "Weka kiasi halali kisichozidi salio lako."
                                    } else {
                                        "Enter a valid amount up to your available balance."
                                    }
                                    return@Button
                                }
                                coroutineScope.launch {
                                    isMutating = true
                                    errorMsg = null
                                    try {
                                        repository.requestWithdrawal(destId, amount)
                                        withdrawAmountText = ""
                                        message = if (language == AppLanguage.SW) "Ombi la kutoa pesa limetumwa." else "Withdrawal request submitted."
                                        loadAll()
                                    } catch (e: Throwable) {
                                        errorMsg = e.message ?: MtanavStrings.failedToLoad(language)
                                    } finally {
                                        isMutating = false
                                    }
                                }
                            },
                            enabled = !isMutating && selectedDestId != null && withdrawAmountText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = AuthPrimaryGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(if (language == AppLanguage.SW) "Toa Pesa" else "Withdraw", fontWeight = FontWeight.Bold, color = SurfaceWhite)
                        }
                    }
                    HorizontalDivider(color = Border, modifier = Modifier.padding(vertical = 4.dp))
                }

                Text(
                    text = if (language == AppLanguage.SW) "Ongeza Namba ya Malipo" else "Add Payout Number",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WITHDRAWAL_PROVIDERS.forEach { (code, label) ->
                        val active = selectedProvider == code
                        FilterChip(
                            selected = active,
                            onClick = { selectedProvider = code },
                            label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
                TzPhoneNumberField(
                    localDigits = payoutDigits,
                    onLocalDigitsChange = { payoutDigits = it }
                )
                AuthCompactTextField(
                    value = holderName,
                    onValueChange = { holderName = it },
                    placeholder = if (language == AppLanguage.SW) "Jina lililosajiliwa kwenye simu" else "Registered account holder name"
                )
                AuthPrimaryButton(
                    text = if (language == AppLanguage.SW) "Hifadhi Namba ya Malipo" else "Save Payout Number",
                    enabled = isTzPhoneValid(payoutDigits) && holderName.isNotBlank(),
                    isLoading = isMutating,
                    onClick = {
                        coroutineScope.launch {
                            isMutating = true
                            errorMsg = null
                            try {
                                val saved = repository.addWithdrawalDestination(
                                    providerName = selectedProvider,
                                    accountNumber = toE164TzPhone(payoutDigits),
                                    accountHolderName = holderName.trim()
                                )
                                selectedDestId = saved.id
                                payoutDigits = ""
                                message = if (language == AppLanguage.SW) "Namba imehifadhiwa." else "Payout number saved."
                                loadAll()
                            } catch (e: Throwable) {
                                errorMsg = e.message ?: MtanavStrings.failedToLoad(language)
                            } finally {
                                isMutating = false
                            }
                        }
                    }
                )
            }
        }

        if (withdrawals.isNotEmpty()) {
            Text(
                text = if (language == AppLanguage.SW) "Historia ya Kutoa Pesa" else "Withdrawal History",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AuthPrimaryGreen
            )
            withdrawals.forEach { w ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Withdrawal #${w.id}", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            w.createdAt?.let {
                                Text(FormattingUtils.formatDateReadable(it, fallback = it), fontSize = 11.sp, color = TextSecondary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusPill(w.status)
                        }
                        Text(FormattingUtils.formatTsh(w.amount), fontSize = 14.sp, fontWeight = FontWeight.Black, color = AuthPrimaryGreen)
                    }
                }
            }
        }
    }
}

// ==========================================
// PAYMENTS CONTENT (LOCAL & TRANSPARENT)
// ==========================================

private data class CustomerTransactionRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val dateTime: String,
    val amount: Double,
    val paymentMethod: String,
    val isBooking: Boolean,
    val isCancelled: Boolean
)

@Composable
private fun CustomerPaymentsContent(
    repository: MtanavRepository,
    orders: List<OrderDto>,
    bookings: List<BookingDto>,
    language: AppLanguage
) {
    var apiPayments by remember { mutableStateOf<List<PaymentDto>>(emptyList()) }
    var withdrawals by remember { mutableStateOf<List<WithdrawalRequestDto>>(emptyList()) }
    var destinations by remember { mutableStateOf<List<WithdrawalDestinationDto>>(emptyList()) }

    LaunchedEffect(Unit) {
        try {
            apiPayments = repository.getMyPayments()
        } catch (_: Throwable) {}
        try {
            withdrawals = repository.getWithdrawals()
        } catch (_: Throwable) {}
        try {
            destinations = repository.getWithdrawalDestinations()
        } catch (_: Throwable) {}
    }

    val transactions = remember(orders, bookings, apiPayments, withdrawals, destinations, language) {
        val paidOrderIds = apiPayments.mapNotNull { it.orderId }.toSet()
        val paidBookingIds = apiPayments.mapNotNull { it.bookingId }.toSet()

        val paymentRows = apiPayments.map { p ->
            CustomerTransactionRow(
                id = "pay-${p.id}",
                title = p.transactionReference?.takeIf { it.isNotBlank() } ?: "Payment #${p.id}",
                subtitle = when {
                    p.orderId != null -> "Order #${p.orderId}"
                    p.bookingId != null -> "Booking #${p.bookingId}"
                    else -> p.paymentStatus
                },
                dateTime = FormattingUtils.formatDateReadable(p.createdAt ?: "", fallback = p.createdAt ?: ""),
                amount = p.amount,
                paymentMethod = normalizePaymentMethod(p.paymentMethod),
                isBooking = p.bookingId != null,
                isCancelled = p.paymentStatus.equals("CANCELLED", ignoreCase = true) || p.paymentStatus.equals("FAILED", ignoreCase = true)
            )
        }
        val orderRows = orders.filterNot { it.id in paidOrderIds }.map { ord ->
            val summary = ord.itemsSummary?.takeIf { it.isNotBlank() }
                ?: MtanavStrings.itemsCount(ord.itemCount, language)
            CustomerTransactionRow(
                id = "ord-${ord.id}",
                title = ord.businessName,
                subtitle = "Order #${ord.id} • $summary",
                dateTime = FormattingUtils.formatDateReadable(ord.createdAt, fallback = ord.createdAt),
                amount = ord.totalAmount,
                paymentMethod = normalizePaymentMethod(ord.paymentMethod),
                isBooking = false,
                isCancelled = ord.orderStatus.equals("CANCELLED", ignoreCase = true)
            )
        }
        val bookingRows = bookings.filterNot { it.id in paidBookingIds }.map { book ->
            CustomerTransactionRow(
                id = "book-${book.id}",
                title = book.businessName,
                subtitle = book.serviceName,
                dateTime = FormattingUtils.formatDateReadable(book.bookingDate, fallback = "${book.bookingDate} • ${book.bookingTime}"),
                amount = book.price,
                paymentMethod = normalizePaymentMethod(book.paymentMethod),
                isBooking = true,
                isCancelled = book.bookingStatus.equals("CANCELLED", ignoreCase = true)
            )
        }
        val withdrawalRows = withdrawals.map { w ->
            val destProvider = destinations.firstOrNull { it.id == w.destinationId }?.providerName
            CustomerTransactionRow(
                id = "wd-${w.id}",
                title = if (language == AppLanguage.SW) "Kutoa Pesa #${w.id}" else "Withdrawal #${w.id}",
                subtitle = w.status,
                dateTime = FormattingUtils.formatDateReadable(w.createdAt ?: "", fallback = w.createdAt ?: ""),
                amount = w.amount,
                paymentMethod = normalizePaymentMethod(destProvider),
                isBooking = false,
                isCancelled = w.status.equals("FAILED", ignoreCase = true) || w.status.equals("REJECTED", ignoreCase = true)
            )
        }
        (paymentRows + orderRows + bookingRows + withdrawalRows).sortedByDescending { it.dateTime }
    }

    val activeTransactions = transactions.filter { !it.isCancelled }
    val totalSpent = activeTransactions.sumOf { it.amount }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Dark-green-accented Total Paid Summary Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AuthPrimaryGreen),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = MtanavStrings.totalPaid(language),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SurfaceWhite.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = FormattingUtils.formatTsh(totalSpent),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = HighlightGold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = MtanavStrings.transactionsCount(activeTransactions.size, language),
                        fontSize = 12.sp,
                        color = SurfaceWhite.copy(alpha = 0.85f)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = SurfaceWhite.copy(alpha = 0.14f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MtanavIcons.Monetization,
                            contentDescription = null,
                            tint = HighlightGold,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }

        // Transaction History List
        Text(
            text = MtanavStrings.transactionHistory(language),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = AuthPrimaryGreen
        )

        if (transactions.isEmpty()) {
            EmptyStateCard(
                icon = MtanavIcons.Monetization,
                title = MtanavStrings.noTransactionsYet(language)
            )
        } else {
            transactions.forEach { tx ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = PrimaryLight,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (tx.isBooking) MtanavIcons.Build else MtanavIcons.Store,
                                    contentDescription = null,
                                    tint = AuthPrimaryGreen,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.title,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tx.subtitle,
                                fontSize = 12.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PaymentMethodBadge(tx.paymentMethod)
                                if (tx.isCancelled) {
                                    StatusPill("CANCELLED")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = FormattingUtils.formatTsh(tx.amount),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = if (tx.isCancelled) TextSecondary else AuthPrimaryGreen
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tx.dateTime,
                                fontSize = 10.5.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// INTERNAL MESSAGING UI COMPONENTS
// ==========================================

@Composable
private fun CustomerMessagesContent(
    repository: MtanavRepository,
    language: AppLanguage,
    targetConversationId: Long? = null,
    targetBusinessIdForMessage: Long? = null
) {
    var conversations by remember { mutableStateOf<List<ConversationDto>>(emptyList()) }
    var selectedConversation by remember { mutableStateOf<ConversationDto?>(null) }
    var messages by remember { mutableStateOf<List<MessageDto>>(emptyList()) }
    var messageText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    fun loadConversations() {
        coroutineScope.launch {
            isLoading = true
            try {
                if (targetBusinessIdForMessage != null) {
                    val createdOrExisting = repository.startConversation(targetBusinessIdForMessage)
                    selectedConversation = createdOrExisting
                }

                val list = repository.getConversations()
                conversations = list

                if (selectedConversation == null && list.isNotEmpty()) {
                    selectedConversation = if (targetConversationId != null) {
                        list.firstOrNull { it.id == targetConversationId } ?: list.first()
                    } else {
                        list.first()
                    }
                }

                selectedConversation?.let { conv ->
                    messages = repository.getMessages(conv.id)
                    repository.markConversationRead(conv.id)
                }
            } catch (_: Throwable) {
                // Keep existing list or empty state
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(targetConversationId, targetBusinessIdForMessage) {
        loadConversations()
    }

    fun handleSendMessage() {
        val conv = selectedConversation ?: return
        if (messageText.isBlank()) return
        val text = messageText.trim()
        messageText = ""

        coroutineScope.launch {
            isSending = true
            try {
                repository.sendMessage(conv.id, text)
                messages = repository.getMessages(conv.id)
                val updatedList = repository.getConversations()
                conversations = updatedList
                selectedConversation = updatedList.firstOrNull { it.id == conv.id } ?: conv
            } catch (_: Throwable) {
                // Ignored
            } finally {
                isSending = false
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, Border),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp, max = 600.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isNarrow = maxWidth < 680.dp
            val activeConversation = selectedConversation

            if (isNarrow) {
                if (activeConversation == null || conversations.isEmpty()) {
                    ConversationListPanel(
                        conversations = conversations,
                        selectedConversation = activeConversation,
                        isLoading = isLoading,
                        language = language,
                        onSelect = { conv ->
                            selectedConversation = conv
                            coroutineScope.launch {
                                messages = repository.getMessages(conv.id)
                                repository.markConversationRead(conv.id)
                            }
                        }
                    )
                } else {
                    ChatMessageViewPanel(
                        conversation = activeConversation,
                        messages = messages,
                        messageText = messageText,
                        isSending = isSending,
                        onBackToList = { selectedConversation = null },
                        onMessageTextChange = { messageText = it },
                        onSend = { handleSendMessage() },
                        isCustomer = true,
                        language = language
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(0.38f).fillMaxHeight()) {
                        ConversationListPanel(
                            conversations = conversations,
                            selectedConversation = activeConversation,
                            isLoading = isLoading,
                            language = language,
                            onSelect = { conv ->
                                selectedConversation = conv
                                coroutineScope.launch {
                                    messages = repository.getMessages(conv.id)
                                    repository.markConversationRead(conv.id)
                                }
                            }
                        )
                    }

                    VerticalDivider(color = Border)

                    Box(modifier = Modifier.weight(0.62f).fillMaxHeight()) {
                        if (activeConversation != null) {
                            ChatMessageViewPanel(
                                conversation = activeConversation,
                                messages = messages,
                                messageText = messageText,
                                isSending = isSending,
                                onBackToList = null,
                                onMessageTextChange = { messageText = it },
                                onSend = { handleSendMessage() },
                                isCustomer = true,
                                language = language
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = MtanavStrings.selectConversation(language),
                                    color = TextSecondary,
                                    fontSize = 13.5.sp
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
fun ConversationListPanel(
    conversations: List<ConversationDto>,
    selectedConversation: ConversationDto?,
    isLoading: Boolean,
    onSelect: (ConversationDto) -> Unit,
    language: AppLanguage = MtanavLocale.current
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = MtanavStrings.conversationsTitle(language),
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            color = AuthPrimaryGreen
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AuthPrimaryGreen, modifier = Modifier.size(24.dp))
            }
        } else if (conversations.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = PrimaryLight,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = MtanavIcons.Chat,
                                contentDescription = null,
                                tint = AuthPrimaryGreen,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = MtanavStrings.noMessagesYet(language),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = MtanavStrings.noMessagesHint(language),
                        fontSize = 12.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                items(conversations) { conv ->
                    val isSelected = selectedConversation?.id == conv.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) PrimaryLight else AppBackground,
                        border = if (isSelected) BorderStroke(1.dp, AuthPrimaryGreen) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(conv) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = conv.businessName ?: conv.customerName ?: "Chat #${conv.id}",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                if (conv.unreadCount > 0) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(shape = CircleShape, color = AuthPrimaryGreen) {
                                        Text(
                                            text = conv.unreadCount.toString(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = SurfaceWhite,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            conv.lastMessageContent?.let { last ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = last,
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
fun ChatMessageViewPanel(
    conversation: ConversationDto,
    messages: List<MessageDto>,
    messageText: String,
    isSending: Boolean,
    onBackToList: (() -> Unit)?,
    onMessageTextChange: (String) -> Unit,
    onSend: () -> Unit,
    isCustomer: Boolean,
    language: AppLanguage = MtanavLocale.current
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Chat Header
        Surface(color = AuthPrimaryGreen, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                if (onBackToList != null) {
                    IconButton(onClick = onBackToList) {
                        Icon(MtanavIcons.ArrowBack, contentDescription = MtanavStrings.back(language), tint = SurfaceWhite)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isCustomer) conversation.businessName ?: "Shop Owner" else conversation.customerName ?: "Customer",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SurfaceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isCustomer) "Direct chat" else "Customer inquiry",
                        fontSize = 11.sp,
                        color = HighlightGold
                    )
                }
            }
        }

        // Messages List
        LazyColumn(
            reverseLayout = true,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages.reversed()) { msg ->
                val isSelf = if (isCustomer) msg.senderRole == "CUSTOMER" else msg.senderRole == "SHOP_OWNER"
                val align = if (isSelf) Alignment.CenterEnd else Alignment.CenterStart
                val bubbleBg = if (isSelf) AuthPrimaryGreen else PrimaryLight

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = align) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bubbleBg,
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = msg.content,
                                fontSize = 13.sp,
                                color = if (isSelf) SurfaceWhite else TextPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = msg.senderName ?: if (isSelf) "You" else "Shop",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelf) SurfaceWhite.copy(alpha = 0.78f) else TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Input Bar
        Surface(color = SurfaceWhite, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(10.dp)
            ) {
                OutlinedTextField(
                    value = messageText,
                    onValueChange = onMessageTextChange,
                    placeholder = { Text(MtanavStrings.typeMessagePlaceholder(language), fontSize = 13.sp) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AuthPrimaryGreen)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onSend,
                    enabled = messageText.isNotBlank() && !isSending,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuthPrimaryGreen,
                        contentColor = SurfaceWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = if (isSending) "..." else MtanavStrings.sendAction(language),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
