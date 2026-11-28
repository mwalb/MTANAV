package tz.mtanav.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import tz.mtanav.model.*
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
import tz.mtanav.util.FormattingUtils

// Brand Colors
private val SidebarPrimary = Color(0xFF176B65)
private val SidebarDark = Color(0xFF124E4A)
private val SidebarLight = Color(0xFFE4F3F0)
private val SidebarAccent = Color(0xFFE8AD4A)

@Composable
fun Sidebar(
    sidebarMode: SidebarMode,
    currentUser: UserDto?,
    repository: MtanavRepository,
    allProducts: List<ProductDto>,
    allServices: List<CategoryDto>,
    filterState: FilterState,
    searchQuery: String,
    productSearchQuery: String,
    serviceSearchQuery: String,
    resultCount: Int,
    isLoading: Boolean,
    error: String?,
    onSearchQueryChange: (String) -> Unit,
    onProductSearchQueryChange: (String) -> Unit,
    onServiceSearchQueryChange: (String) -> Unit,
    onSearchSubmitted: () -> Unit,
    onModeChange: (SidebarMode) -> Unit,
    onProductSelected: (ProductDto) -> Unit,
    onServiceSelected: (CategoryDto) -> Unit,
    onSuggestionSelected: (SearchSuggestionDto) -> Unit,
    onApplyFilter: (FilterState) -> Unit,
    onClearFilters: () -> Unit,
    onBackClicked: () -> Unit,
    onAuthRequested: () -> Unit,
    onOwnerDashboardRequested: () -> Unit,
    onCustomerPortalRequested: () -> Unit = {},
    onAdminDashboardRequested: () -> Unit,
    onLogoutRequested: () -> Unit,
    onOpenJobsRequested: () -> Unit = {},
    onOpenPromotionsRequested: () -> Unit = {},
    onOpenEarnRequested: () -> Unit = {},
    onCloseDrawerRequested: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Local draft filter state initialized and remembered per filterState
    var draftFilter by remember(filterState) { mutableStateOf(filterState) }

    val isFilterMode = sidebarMode is SidebarMode.FilterPanel ||
            sidebarMode is SidebarMode.ProductResults ||
            sidebarMode is SidebarMode.ServiceResults ||
            sidebarMode is SidebarMode.QueryResults

    Column(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .background(SidebarDark)
    ) {
        // 1. SCROLLABLE TOP CONTENT AREA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .verticalScroll(rememberScrollState())
        ) {
            when (sidebarMode) {
                is SidebarMode.Explore -> {
                    MainDiscoveryContent(
                        searchQuery = searchQuery,
                        repository = repository,
                        onSearchQueryChange = onSearchQueryChange,
                        onSearchSubmitted = onSearchSubmitted,
                        onSuggestionSelected = onSuggestionSelected,
                        onOpenProducts = { onModeChange(SidebarMode.AllProducts) },
                        onOpenServices = { onModeChange(SidebarMode.AllServices) },
                        onOpenPromotions = onOpenPromotionsRequested,
                        onOpenJobs = onOpenJobsRequested,
                        onOpenEarn = onOpenEarnRequested,
                        onOpenFilters = { onModeChange(SidebarMode.FilterPanel) },
                        onCloseDrawerRequested = onCloseDrawerRequested
                    )
                }

                is SidebarMode.AllProducts -> {
                    AllProductsContent(
                        searchQuery = productSearchQuery,
                        allProducts = allProducts,
                        onSearchChange = onProductSearchQueryChange,
                        onSubcategoryClicked = { subcategoryName ->
                            draftFilter = draftFilter.copy(category = "Products", subcategory = subcategoryName)
                            onModeChange(SidebarMode.FilterPanel)
                        },
                        onProductSelected = onProductSelected,
                        onOpenFilters = {
                            draftFilter = draftFilter.copy(category = "Products")
                            onModeChange(SidebarMode.FilterPanel)
                        },
                        onBackClicked = onBackClicked,
                        onCloseDrawerRequested = onCloseDrawerRequested
                    )
                }

                is SidebarMode.AllServices -> {
                    AllServicesContent(
                        searchQuery = serviceSearchQuery,
                        allServices = allServices,
                        onSearchChange = onServiceSearchQueryChange,
                        onSubcategoryClicked = { subcategoryName ->
                            draftFilter = draftFilter.copy(category = "Services", subcategory = subcategoryName)
                            onModeChange(SidebarMode.FilterPanel)
                        },
                        onServiceSelected = onServiceSelected,
                        onOpenFilters = {
                            draftFilter = draftFilter.copy(category = "Services")
                            onModeChange(SidebarMode.FilterPanel)
                        },
                        onBackClicked = onBackClicked,
                        onCloseDrawerRequested = onCloseDrawerRequested
                    )
                }

                is SidebarMode.FilterPanel,
                is SidebarMode.ProductResults,
                is SidebarMode.ServiceResults,
                is SidebarMode.QueryResults -> {
                    val title = when (sidebarMode) {
                        is SidebarMode.ProductResults -> sidebarMode.productName
                        is SidebarMode.ServiceResults -> sidebarMode.serviceName
                        is SidebarMode.QueryResults -> sidebarMode.query
                        else -> draftFilter.subcategory ?: draftFilter.category ?: "Filter Locations"
                    }
                    val backLabel = when (sidebarMode) {
                        is SidebarMode.ProductResults -> "Products"
                        is SidebarMode.ServiceResults -> "Services"
                        else -> "Explore"
                    }

                    FilterPanelContent(
                        title = title,
                        backLabel = backLabel,
                        resultCount = resultCount,
                        draftFilter = draftFilter,
                        isLoading = isLoading,
                        error = error,
                        onDraftFilterChange = { draftFilter = it },
                        onApplyFilter = { onApplyFilter(draftFilter) },
                        onClearFilters = {
                            draftFilter = FilterState()
                            onClearFilters()
                        },
                        onBackClicked = onBackClicked,
                        onCloseDrawerRequested = onCloseDrawerRequested
                    )
                }
            }

            // Bottom padding spacer inside scroll container so fields at the bottom are never obscured by sticky bar
            if (isFilterMode) {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }

        // 2. STATIC STICKY APPLY & CLEAR FILTER ACTION BAR
        if (isFilterMode) {
            StickyFilterActionBar(
                draftFilter = draftFilter,
                onApply = { onApplyFilter(draftFilter) },
                onClear = {
                    draftFilter = FilterState()
                    onClearFilters()
                }
            )
        }

        // 3. PERSISTENT ACCOUNT / AUTH FOOTER
        AccountFooter(
            currentUser = currentUser,
            onAuthRequested = onAuthRequested,
            onOwnerDashboardRequested = onOwnerDashboardRequested,
            onCustomerPortalRequested = onCustomerPortalRequested,
            onAdminDashboardRequested = onAdminDashboardRequested,
            onLogoutRequested = onLogoutRequested
        )
    }
}

// ============================================================
// 1. MAIN DISCOVERY CONTENT (EXPLORE VIEW)
// ============================================================

@Composable
private fun MainDiscoveryContent(
    searchQuery: String,
    repository: MtanavRepository,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmitted: () -> Unit,
    onSuggestionSelected: (SearchSuggestionDto) -> Unit,
    onOpenProducts: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenPromotions: () -> Unit,
    onOpenJobs: () -> Unit,
    onOpenEarn: () -> Unit,
    onOpenFilters: () -> Unit,
    onCloseDrawerRequested: (() -> Unit)? = null
) {
    var suggestions by remember { mutableStateOf<List<SearchSuggestionDto>>(emptyList()) }
    var isSuggestionsLoading by remember { mutableStateOf(false) }
    var showSuggestions by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.length >= 2) {
            isSuggestionsLoading = true
            showSuggestions = true
            delay(300)
            suggestions = repository.getSearchSuggestions(trimmed)
            isSuggestionsLoading = false
        } else {
            suggestions = emptyList()
            showSuggestions = false
            isSuggestionsLoading = false
        }
    }

    // BRANDING HEADER
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "MTANAV",
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = SurfaceWhite,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "Find it. Get there. Earn with it.",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = SidebarAccent
            )
        }

        onCloseDrawerRequested?.let { onClose ->
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = MtanavIcons.Close,
                    contentDescription = "Close Menu",
                    tint = SurfaceWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    // SEARCH INPUT
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfaceWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = MtanavIcons.Search,
                contentDescription = null,
                tint = SidebarPrimary,
                modifier = Modifier.size(18.dp).padding(start = 2.dp)
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "Search products & services...",
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    showSuggestions = false
                    onSearchSubmitted()
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                )
            )
            if (searchQuery.isNotBlank()) {
                IconButton(
                    onClick = {
                        showSuggestions = false
                        onSearchSubmitted()
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = MtanavIcons.ArrowForward,
                        contentDescription = "Submit",
                        tint = SidebarPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    // LIVE SEARCH SUGGESTIONS OVERLAY
    if (showSuggestions && searchQuery.trim().length >= 2) {
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SurfaceWhite,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                ) {
                    Text(
                        text = "MATCHING RESULTS",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = TextSecondary,
                        letterSpacing = 1.sp
                    )
                    IconButton(
                        onClick = { showSuggestions = false },
                        modifier = Modifier.size(18.dp)
                    ) {
                        Icon(MtanavIcons.Close, contentDescription = "Close", tint = TextSecondary, modifier = Modifier.size(12.dp))
                    }
                }

                if (isSuggestionsLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = SidebarPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Searching...", fontSize = 11.sp, color = TextSecondary)
                    }
                } else if (suggestions.isEmpty()) {
                    Text(
                        text = "No matching items found.",
                        fontSize = 11.5.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        suggestions.take(6).forEach { item ->
                            SuggestionTile(
                                suggestion = item,
                                onClick = {
                                    showSuggestions = false
                                    onSuggestionSelected(item)
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(vertical = 6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(SidebarLight)
                        .clickable {
                            showSuggestions = false
                            onSearchSubmitted()
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "View all results",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SidebarDark
                    )
                    Icon(MtanavIcons.ArrowForward, contentDescription = null, tint = SidebarDark, modifier = Modifier.size(13.dp))
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // QUICK FILTERS BUTTON AT MAIN CATEGORY LEVEL
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SidebarPrimary.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, SidebarAccent.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenFilters)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = MtanavIcons.FilterList,
                    contentDescription = null,
                    tint = SidebarAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Filter Area, Price & Rating",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SurfaceWhite
                    )
                    Text(
                        text = "Filter directly by neighbourhood or budget",
                        fontSize = 10.sp,
                        color = SurfaceWhite.copy(alpha = 0.75f)
                    )
                }
            }
            Icon(
                imageVector = MtanavIcons.ArrowForward,
                contentDescription = null,
                tint = SidebarAccent,
                modifier = Modifier.size(14.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // MAIN CATEGORIES NAVIGATION LIST
    Text(
        text = "EXPLORE CATEGORIES",
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = SurfaceWhite.copy(alpha = 0.65f),
        letterSpacing = 1.2.sp
    )

    Spacer(modifier = Modifier.height(8.dp))

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MenuNavItem(
            title = "Products",
            subtitle = "Rice, phones, chargers, shoes, clothes...",
            icon = MtanavIcons.ShoppingBag,
            onClick = onOpenProducts
        )

        MenuNavItem(
            title = "Services",
            subtitle = "Garage, car wash, salon, phone repair...",
            icon = MtanavIcons.Build,
            onClick = onOpenServices
        )

        MenuNavItem(
            title = "Promotions",
            subtitle = "Flash sales, discounts & genuine deals",
            icon = MtanavIcons.LocalOffer,
            onClick = onOpenPromotions
        )

        MenuNavItem(
            title = "Local Jobs",
            subtitle = "Delivery, sales, technical & trade work",
            icon = MtanavIcons.Work,
            onClick = onOpenJobs
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    // WANT TO EARN WITH MTANAV? REFERRAL BANNER
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SidebarAccent.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, SidebarAccent.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenEarn)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Icon(MtanavIcons.Star, contentDescription = null, tint = SidebarAccent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Want to earn with MTANAV?", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                Text("Referrals & creator rewards", fontSize = 10.sp, color = SurfaceWhite.copy(alpha = 0.8f))
            }
            Icon(MtanavIcons.ArrowForward, contentDescription = null, tint = SidebarAccent, modifier = Modifier.size(14.dp))
        }
    }
}

// ============================================================
// 2. ALL PRODUCTS CONTENT (SUBCATEGORY DRILL-DOWN)
// ============================================================

@Composable
private fun AllProductsContent(
    searchQuery: String,
    allProducts: List<ProductDto>,
    onSearchChange: (String) -> Unit,
    onSubcategoryClicked: (String) -> Unit,
    onProductSelected: (ProductDto) -> Unit,
    onOpenFilters: () -> Unit,
    onBackClicked: () -> Unit,
    onCloseDrawerRequested: (() -> Unit)? = null
) {
    HeaderBarWithBack(
        backLabel = "Back to Explore",
        onBackClicked = onBackClicked,
        onCloseDrawerRequested = onCloseDrawerRequested
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
    ) {
        Text("PRODUCTS", fontSize = 16.sp, fontWeight = FontWeight.Black, color = SurfaceWhite)

        Surface(
            shape = RoundedCornerShape(6.dp),
            color = SidebarAccent,
            modifier = Modifier.clickable(onClick = onOpenFilters)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(MtanavIcons.FilterList, contentDescription = null, tint = SidebarDark, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Filters", fontSize = 10.5.sp, fontWeight = FontWeight.Black, color = SidebarDark)
            }
        }
    }

    Surface(shape = RoundedCornerShape(8.dp), color = SurfaceWhite, modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search products...", fontSize = 11.5.sp, color = TextSecondary) },
            leadingIcon = { Icon(MtanavIcons.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent)
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    Text(
        text = "PRODUCT SUBCATEGORIES",
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = SurfaceWhite.copy(alpha = 0.65f),
        letterSpacing = 1.2.sp
    )

    Spacer(modifier = Modifier.height(6.dp))

    // Preset Subcategories under Products
    val productSubcategories = listOf(
        SubcategoryItem("Rice", "Kyela & Grade 1 Aromatic Rice", "🍚"),
        SubcategoryItem("Phones", "Smartphones & Mobile Devices", "📱"),
        SubcategoryItem("Chargers", "Fast USB & Type-C Chargers", "🔌"),
        SubcategoryItem("Shoes", "Leather & Casual Footwear", "👟"),
        SubcategoryItem("Clothes", "Shirts, Trousers & Apparel", "👕"),
        SubcategoryItem("Laptops", "Notebooks & Computing Devices", "💻"),
        SubcategoryItem("Furniture", "Office Chairs & Home Furniture", "🪑"),
        SubcategoryItem("Spoon", "Stainless Steel Kitchen Spoons", "🥄")
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        productSubcategories.forEach { sub ->
            SubcategoryCard(
                title = sub.name,
                subtitle = sub.description,
                iconText = sub.icon,
                onClick = { onSubcategoryClicked(sub.name) }
            )
        }
    }

    if (searchQuery.isNotBlank()) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "MATCHING ITEMS",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = SurfaceWhite.copy(alpha = 0.65f),
            letterSpacing = 1.2.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        val filtered = allProducts.filter { it.name.contains(searchQuery, ignoreCase = true) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            filtered.forEach { item ->
                SimpleNavTile(
                    title = item.name,
                    subtitle = item.description,
                    icon = MtanavIcons.ShoppingBag,
                    onClick = { onProductSelected(item) }
                )
            }
        }
    }
}

// ============================================================
// 3. ALL SERVICES CONTENT (SUBCATEGORY DRILL-DOWN)
// ============================================================

@Composable
private fun AllServicesContent(
    searchQuery: String,
    allServices: List<CategoryDto>,
    onSearchChange: (String) -> Unit,
    onSubcategoryClicked: (String) -> Unit,
    onServiceSelected: (CategoryDto) -> Unit,
    onOpenFilters: () -> Unit,
    onBackClicked: () -> Unit,
    onCloseDrawerRequested: (() -> Unit)? = null
) {
    HeaderBarWithBack(
        backLabel = "Back to Explore",
        onBackClicked = onBackClicked,
        onCloseDrawerRequested = onCloseDrawerRequested
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
    ) {
        Text("SERVICES", fontSize = 16.sp, fontWeight = FontWeight.Black, color = SurfaceWhite)

        Surface(
            shape = RoundedCornerShape(6.dp),
            color = SidebarAccent,
            modifier = Modifier.clickable(onClick = onOpenFilters)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(MtanavIcons.FilterList, contentDescription = null, tint = SidebarDark, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Filters", fontSize = 10.5.sp, fontWeight = FontWeight.Black, color = SidebarDark)
            }
        }
    }

    Surface(shape = RoundedCornerShape(8.dp), color = SurfaceWhite, modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search services...", fontSize = 11.5.sp, color = TextSecondary) },
            leadingIcon = { Icon(MtanavIcons.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent)
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    Text(
        text = "SERVICE SUBCATEGORIES",
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = SurfaceWhite.copy(alpha = 0.65f),
        letterSpacing = 1.2.sp
    )

    Spacer(modifier = Modifier.height(6.dp))

    // Preset Subcategories under Services
    val serviceSubcategories = listOf(
        SubcategoryItem("Garage", "Vehicle Maintenance & Engine Repair", "🔧"),
        SubcategoryItem("Car Wash", "Car Washing & Auto Detailing", "🚗"),
        SubcategoryItem("Salon", "Hair Styling & Beauty Treatment", "💇"),
        SubcategoryItem("Phone Repair", "Smartphone Hardware & Screen Repair", "📱"),
        SubcategoryItem("Printing", "Document Printing, Scanning & Binding", "🖨"),
        SubcategoryItem("Laundry", "Dry Cleaning & Fabric Washing", "🧺"),
        SubcategoryItem("Electrician", "Wiring, Solar & Electrical Repairs", "⚡"),
        SubcategoryItem("Plumbing", "Pipes, Water Tanks & Drainage Fittings", "🚰")
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        serviceSubcategories.forEach { sub ->
            SubcategoryCard(
                title = sub.name,
                subtitle = sub.description,
                iconText = sub.icon,
                onClick = { onSubcategoryClicked(sub.name) }
            )
        }
    }

    if (searchQuery.isNotBlank()) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "MATCHING SERVICES",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = SurfaceWhite.copy(alpha = 0.65f),
            letterSpacing = 1.2.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        val filtered = allServices.filter { it.name.contains(searchQuery, ignoreCase = true) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            filtered.forEach { item ->
                SimpleNavTile(
                    title = item.name,
                    subtitle = item.description,
                    icon = MtanavIcons.Build,
                    onClick = { onServiceSelected(item) }
                )
            }
        }
    }
}

private data class SubcategoryItem(val name: String, val description: String, val icon: String)

@Composable
private fun SubcategoryCard(
    title: String,
    subtitle: String,
    iconText: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SidebarPrimary.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Text(iconText, fontSize = 18.sp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                Text(subtitle, fontSize = 10.sp, color = SurfaceWhite.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(MtanavIcons.ArrowForward, contentDescription = null, tint = SidebarAccent, modifier = Modifier.size(13.dp))
        }
    }
}

// ============================================================
// 4. FILTER PANEL CONTENT (INDEPENDENT & SINGLE FILTER LOGIC)
// ============================================================

@Composable
private fun FilterPanelContent(
    title: String,
    backLabel: String,
    resultCount: Int,
    draftFilter: FilterState,
    isLoading: Boolean,
    error: String?,
    onDraftFilterChange: (FilterState) -> Unit,
    onApplyFilter: () -> Unit,
    onClearFilters: () -> Unit,
    onBackClicked: () -> Unit,
    onCloseDrawerRequested: (() -> Unit)? = null
) {
    HeaderBarWithBack(
        backLabel = backLabel,
        onBackClicked = onBackClicked,
        onCloseDrawerRequested = onCloseDrawerRequested
    )

    // BREADCRUMB / ACTIVE CATEGORY TAG
    if (!draftFilter.category.isNullOrBlank() || !draftFilter.subcategory.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = SidebarAccent.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, SidebarAccent.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = buildString {
                            draftFilter.category?.let { append(it) }
                            if (!draftFilter.category.isNullOrBlank() && !draftFilter.subcategory.isNullOrBlank()) append(" > ")
                            draftFilter.subcategory?.let { append(it) }
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SidebarAccent
                    )
                }
                IconButton(
                    onClick = {
                        onDraftFilterChange(draftFilter.copy(category = null, subcategory = null, productId = null, serviceId = null))
                    },
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(MtanavIcons.Close, contentDescription = "Clear Category", tint = SidebarAccent, modifier = Modifier.size(12.dp))
                }
            }
        }
    }

    Text(title.uppercase(), fontSize = 15.sp, fontWeight = FontWeight.Black, color = SurfaceWhite)
    Spacer(modifier = Modifier.height(4.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = SurfaceWhite.copy(alpha = 0.15f)) {
            Text(
                text = "$resultCount locations found",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SidebarAccent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        if (isLoading) {
            Spacer(modifier = Modifier.width(8.dp))
            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = SurfaceWhite)
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // ------------------------------------------------------------
    // FILTER CONTROLS FORM
    // ------------------------------------------------------------
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {

        // 1. CATEGORY & SUBCATEGORY SELECTION
        Column {
            Text("Category / Subcategory", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
            Spacer(modifier = Modifier.height(4.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(null to "All", "Products" to "Products", "Services" to "Services").forEach { (cat, label) ->
                    val isSelected = draftFilter.category == cat
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) SidebarAccent else SurfaceWhite.copy(alpha = 0.15f))
                            .clickable {
                                onDraftFilterChange(draftFilter.copy(category = cat, subcategory = null))
                            }
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) SidebarDark else SurfaceWhite
                        )
                    }
                }
            }

            // Quick Subcategory Chips depending on active Category
            val activeCat = draftFilter.category
            if (activeCat != null) {
                Spacer(modifier = Modifier.height(6.dp))
                val subs = if (activeCat == "Products") {
                    listOf("Rice", "Phones", "Chargers", "Shoes", "Clothes", "Laptops", "Furniture", "Spoon")
                } else {
                    listOf("Garage", "Car Wash", "Salon", "Phone Repair", "Printing", "Laundry", "Electrician", "Plumbing")
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    subs.forEach { sub ->
                        val isSel = draftFilter.subcategory?.equals(sub, ignoreCase = true) == true
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSel) SidebarAccent else SurfaceWhite.copy(alpha = 0.2f))
                                .clickable {
                                    onDraftFilterChange(
                                        if (isSel) draftFilter.copy(subcategory = null) else draftFilter.copy(subcategory = sub)
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = sub,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) SidebarDark else SurfaceWhite
                            )
                        }
                    }
                }
            }
        }

        // 2. LOCATION FILTERS (OPTIONAL & NON-BLOCKING)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Location & Neighbourhood", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)

            // Current Location Checkbox (Optional)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(SurfaceWhite.copy(alpha = 0.1f))
                    .clickable { onDraftFilterChange(draftFilter.copy(useCurrentLocation = !draftFilter.useCurrentLocation)) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Checkbox(
                    checked = draftFilter.useCurrentLocation,
                    onCheckedChange = { onDraftFilterChange(draftFilter.copy(useCurrentLocation = it)) },
                    colors = CheckboxDefaults.colors(checkedColor = SidebarAccent, checkmarkColor = SidebarDark)
                )
                Text("Use My Current Location", fontSize = 11.sp, color = SurfaceWhite, fontWeight = FontWeight.Medium)
            }

            // Region & District Dropdowns / Chips
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                // Region Selector
                var regionExpanded by remember { mutableStateOf(false) }
                val regions = listOf("All Regions", "Dar es Salaam", "Arusha", "Mwanza", "Dodoma", "Zanzibar", "Mbeya", "Morogoro", "Tanga")
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SurfaceWhite.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth().clickable { regionExpanded = true }
                    ) {
                        Text(
                            text = draftFilter.region ?: "Region",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(expanded = regionExpanded, onDismissRequest = { regionExpanded = false }) {
                        regions.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r, fontSize = 11.sp) },
                                onClick = {
                                    regionExpanded = false
                                    onDraftFilterChange(draftFilter.copy(region = if (r == "All Regions") null else r))
                                }
                            )
                        }
                    }
                }

                // District Selector
                var districtExpanded by remember { mutableStateOf(false) }
                val districts = listOf("All Districts", "Ilala", "Kinondoni", "Temeke", "Ubungo", "Kigamboni")
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SurfaceWhite.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth().clickable { districtExpanded = true }
                    ) {
                        Text(
                            text = draftFilter.district ?: "District",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(expanded = districtExpanded, onDismissRequest = { districtExpanded = false }) {
                        districts.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(d, fontSize = 11.sp) },
                                onClick = {
                                    districtExpanded = false
                                    onDraftFilterChange(draftFilter.copy(district = if (d == "All Districts") null else d))
                                }
                            )
                        }
                    }
                }
            }

            // Neighbourhood Input & Chips (mtaa/area)
            var neighbourhoodText by remember(draftFilter.neighbourhood) { mutableStateOf(draftFilter.neighbourhood ?: "") }
            Surface(shape = RoundedCornerShape(6.dp), color = SurfaceWhite, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = neighbourhoodText,
                    onValueChange = {
                        neighbourhoodText = it
                        onDraftFilterChange(draftFilter.copy(neighbourhood = it.ifBlank { null }))
                    },
                    placeholder = { Text("Neighbourhood e.g. Kariakoo, Sinza", fontSize = 10.5.sp, color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent)
                )
            }

            // Quick Neighbourhood Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                listOf("Kariakoo", "Sinza", "Posta", "Masaki", "Mwenge", "Mikocheni").forEach { n ->
                    val isSel = draftFilter.neighbourhood?.equals(n, ignoreCase = true) == true
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) SidebarAccent else SurfaceWhite.copy(alpha = 0.2f))
                            .clickable {
                                val next = if (isSel) null else n
                                neighbourhoodText = next ?: ""
                                onDraftFilterChange(draftFilter.copy(neighbourhood = next))
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(n, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isSel) SidebarDark else SurfaceWhite)
                    }
                }
            }

            // Distance Radius Chips
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text("Distance Radius", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite.copy(alpha = 0.8f))
                Spacer(modifier = Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    listOf(1.0 to "1 km", 3.0 to "3 km", 5.0 to "5 km", 10.0 to "10 km", null to "Any distance").forEach { (dist, label) ->
                        val isSelected = draftFilter.distanceKm == dist
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) SidebarAccent else SurfaceWhite.copy(alpha = 0.2f))
                                .clickable { onDraftFilterChange(draftFilter.copy(distanceKm = dist)) }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isSelected) SidebarDark else SurfaceWhite)
                        }
                    }
                }
            }
        }

        // 3. PRICE RANGE (TZS)
        Column {
            Text("Price Range (TZS)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
            Spacer(modifier = Modifier.height(4.dp))

            var minPriceText by remember(draftFilter.minPrice) { mutableStateOf(draftFilter.minPrice?.toInt()?.toString() ?: "") }
            var maxPriceText by remember(draftFilter.maxPrice) { mutableStateOf(draftFilter.maxPrice?.toInt()?.toString() ?: "") }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(shape = RoundedCornerShape(6.dp), color = SurfaceWhite, modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = minPriceText,
                        onValueChange = {
                            minPriceText = it
                            onDraftFilterChange(draftFilter.copy(minPrice = it.toDoubleOrNull()))
                        },
                        placeholder = { Text("Min TZS", fontSize = 10.5.sp, color = TextSecondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent)
                    )
                }

                Surface(shape = RoundedCornerShape(6.dp), color = SurfaceWhite, modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = maxPriceText,
                        onValueChange = {
                            maxPriceText = it
                            onDraftFilterChange(draftFilter.copy(maxPrice = it.toDoubleOrNull()))
                        },
                        placeholder = { Text("Max TZS", fontSize = 10.5.sp, color = TextSecondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Quick Price Chips
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                listOf(
                    "< 5k" to (null to 5000.0),
                    "5k - 20k" to (5000.0 to 20000.0),
                    "20k - 50k" to (20000.0 to 50000.0),
                    "50k - 200k" to (50000.0 to 200000.0),
                    "200k+" to (200000.0 to null)
                ).forEach { (label, range) ->
                    val isSel = draftFilter.minPrice == range.first && draftFilter.maxPrice == range.second
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) SidebarAccent else SurfaceWhite.copy(alpha = 0.2f))
                            .clickable {
                                if (isSel) {
                                    minPriceText = ""
                                    maxPriceText = ""
                                    onDraftFilterChange(draftFilter.copy(minPrice = null, maxPrice = null))
                                } else {
                                    minPriceText = range.first?.toInt()?.toString() ?: ""
                                    maxPriceText = range.second?.toInt()?.toString() ?: ""
                                    onDraftFilterChange(draftFilter.copy(minPrice = range.first, maxPrice = range.second))
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isSel) SidebarDark else SurfaceWhite)
                    }
                }
            }
        }

        // 4. SORT ORDER
        Column {
            Text("Sort Order", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                SortOption.entries.forEach { option ->
                    val isSelected = draftFilter.sortOption == option
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) SidebarPrimary else SurfaceWhite.copy(alpha = 0.2f))
                            .clickable { onDraftFilterChange(draftFilter.copy(sortOption = option)) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(option.label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                    }
                }
            }
        }

        // 5. ADDITIONAL PREFERENCES (INCLUSIVE DEFAULTS)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Additional Preferences", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)

            // Available in stock only
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(SurfaceWhite.copy(alpha = 0.1f))
                    .clickable { onDraftFilterChange(draftFilter.copy(inStockOnly = !draftFilter.inStockOnly)) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Checkbox(
                    checked = draftFilter.inStockOnly,
                    onCheckedChange = { onDraftFilterChange(draftFilter.copy(inStockOnly = it)) },
                    colors = CheckboxDefaults.colors(checkedColor = SidebarAccent, checkmarkColor = SidebarDark)
                )
                Text("Available in stock only", fontSize = 11.sp, color = SurfaceWhite)
            }

            // Verified businesses only (UNCHECKED BY DEFAULT so local shops are visible)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(SurfaceWhite.copy(alpha = 0.1f))
                    .clickable { onDraftFilterChange(draftFilter.copy(verifiedOnly = !draftFilter.verifiedOnly)) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Checkbox(
                    checked = draftFilter.verifiedOnly,
                    onCheckedChange = { onDraftFilterChange(draftFilter.copy(verifiedOnly = it)) },
                    colors = CheckboxDefaults.colors(checkedColor = SidebarAccent, checkmarkColor = SidebarDark)
                )
                Text("Verified businesses only", fontSize = 11.sp, color = SurfaceWhite)
            }

            // Promotions & discounts
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(SurfaceWhite.copy(alpha = 0.1f))
                    .clickable { onDraftFilterChange(draftFilter.copy(promotionsOnly = !draftFilter.promotionsOnly)) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Checkbox(
                    checked = draftFilter.promotionsOnly,
                    onCheckedChange = { onDraftFilterChange(draftFilter.copy(promotionsOnly = it)) },
                    colors = CheckboxDefaults.colors(checkedColor = SidebarAccent, checkmarkColor = SidebarDark)
                )
                Text("Promotions & discounts", fontSize = 11.sp, color = SurfaceWhite)
            }
        }

        // 6. MINIMUM RATING
        Column {
            Text("Minimum Rating", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                listOf(null to "Any rating", 3.0 to "⭐ 3.0+", 4.0 to "⭐ 4.0+", 4.5 to "⭐ 4.5+").forEach { (rating, label) ->
                    val isSelected = draftFilter.minRating == rating
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) SidebarAccent else SurfaceWhite.copy(alpha = 0.2f))
                            .clickable { onDraftFilterChange(draftFilter.copy(minRating = rating)) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (isSelected) SidebarDark else SurfaceWhite)
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------
    // EMPTY RESULTS & NETWORK ERROR STATES
    // ------------------------------------------------------------

    // Empty Results State
    if (resultCount == 0 && !isLoading && error == null) {
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = SidebarAccent.copy(alpha = 0.15f),
            border = BorderStroke(1.dp, SidebarAccent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(14.dp)
            ) {
                Text(
                    text = "No matching locations found for these filters",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SurfaceWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onClearFilters,
                    colors = ButtonDefaults.buttonColors(containerColor = SidebarAccent),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Clear Filters", color = SidebarDark, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }

    // Request / Network Error State
    error?.let {
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = ErrorRed.copy(alpha = 0.25f),
            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(14.dp)
            ) {
                Text(
                    text = "Failed to load matching locations",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SurfaceWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onApplyFilter,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Retry", color = SurfaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================
// 5. STATIC STICKY FILTER ACTION BAR
// ============================================================

@Composable
private fun StickyFilterActionBar(
    draftFilter: FilterState,
    onApply: () -> Unit,
    onClear: () -> Unit
) {
    val activeCount = draftFilter.activeFilterCount()
    val applyText = if (activeCount > 0) "APPLY FILTERS ($activeCount)" else "APPLY FILTERS"

    Surface(
        color = SidebarDark,
        tonalElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            HorizontalDivider(
                color = SidebarPrimary.copy(alpha = 0.5f),
                modifier = Modifier.padding(bottom = 10.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onApply,
                    colors = ButtonDefaults.buttonColors(containerColor = SidebarAccent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(42.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text(
                        text = applyText,
                        color = SidebarDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                }

                Button(
                    onClick = onClear,
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceWhite.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(0.9f).height(42.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text(
                        text = "CLEAR FILTERS",
                        color = SurfaceWhite,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}

// ============================================================
// 6. PERSISTENT ACCOUNT / AUTHENTICATION FOOTER
// ============================================================

@Composable
private fun AccountFooter(
    currentUser: UserDto?,
    onAuthRequested: () -> Unit,
    onOwnerDashboardRequested: () -> Unit,
    onCustomerPortalRequested: () -> Unit,
    onAdminDashboardRequested: () -> Unit,
    onLogoutRequested: () -> Unit
) {
    Surface(
        color = SidebarDark,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            HorizontalDivider(color = SidebarPrimary.copy(alpha = 0.5f), modifier = Modifier.padding(bottom = 12.dp))

            if (currentUser == null) {
                Button(
                    onClick = onAuthRequested,
                    colors = ButtonDefaults.buttonColors(containerColor = SidebarAccent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(MtanavIcons.Person, contentDescription = null, tint = SidebarDark, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign in / Register", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SidebarDark)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = SidebarAccent.copy(alpha = 0.2f),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(MtanavIcons.Person, contentDescription = null, tint = SidebarAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = currentUser.fullName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SurfaceWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentUser.email,
                                    fontSize = 11.sp,
                                    color = SurfaceWhite.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = SidebarAccent.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (currentUser.roles.contains("ROLE_SUPER_ADMIN")) "ADMIN"
                                else if (currentUser.roles.contains("ROLE_BUSINESS_OWNER")) "OWNER"
                                else "CLIENT",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = SidebarAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (currentUser.roles.contains("ROLE_BUSINESS_OWNER")) {
                        Button(
                            onClick = onOwnerDashboardRequested,
                            colors = ButtonDefaults.buttonColors(containerColor = SidebarPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(38.dp),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Text("Owner Dashboard", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                        }
                    } else {
                        Button(
                            onClick = onCustomerPortalRequested,
                            colors = ButtonDefaults.buttonColors(containerColor = SidebarPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(38.dp),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Text("Customer Portal", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                        }
                    }

                    if (currentUser.roles.contains("ROLE_ADMIN") || currentUser.roles.contains("ROLE_SUPER_ADMIN")) {
                        Button(
                            onClick = onAdminDashboardRequested,
                            colors = ButtonDefaults.buttonColors(containerColor = SidebarPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text("Admin Panel", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                        }
                    }

                    TextButton(
                        onClick = onLogoutRequested,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(MtanavIcons.ExitToApp, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sign out", color = ErrorRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// HELPER COMPOSABLES
// ============================================================

@Composable
private fun HeaderBarWithBack(
    backLabel: String,
    onBackClicked: () -> Unit,
    onCloseDrawerRequested: (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    ) {
        TextButton(onClick = onBackClicked, contentPadding = PaddingValues(0.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(MtanavIcons.ArrowBack, contentDescription = null, tint = SidebarAccent, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(backLabel, color = SidebarAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        onCloseDrawerRequested?.let { onClose ->
            IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                Icon(MtanavIcons.Close, contentDescription = "Close", tint = SurfaceWhite, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun MenuNavItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SidebarPrimary.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            Icon(icon, contentDescription = null, tint = SidebarAccent, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SurfaceWhite
                )
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    color = SurfaceWhite.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(MtanavIcons.ArrowForward, contentDescription = null, tint = SurfaceWhite.copy(alpha = 0.6f), modifier = Modifier.size(13.dp))
        }
    }
}

@Composable
private fun SuggestionTile(
    suggestion: SearchSuggestionDto,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(AppBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = suggestion.name,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            suggestion.businessName?.let {
                Text(it, fontSize = 10.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        suggestion.price?.let { p ->
            Text(
                text = FormattingUtils.formatTsh(p),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = SidebarPrimary,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun SimpleNavTile(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(SurfaceWhite.copy(alpha = 0.15f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Icon(icon, contentDescription = null, tint = SidebarAccent, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 12.sp, color = SurfaceWhite, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let { Text(it, fontSize = 10.sp, color = SurfaceWhite.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(MtanavIcons.ArrowForward, contentDescription = null, tint = SidebarAccent, modifier = Modifier.size(12.dp))
    }
}
