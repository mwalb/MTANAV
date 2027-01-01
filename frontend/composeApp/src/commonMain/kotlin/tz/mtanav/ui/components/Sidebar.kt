package tz.mtanav.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import tz.mtanav.model.*
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
import tz.mtanav.util.FormattingUtils

private val SidebarPrimary = Color(0xFF16614B)
private val SidebarDark = Color(0xFF0F4C3A)
private val SidebarLight = Color(0xFFE4F3EE)
private val SidebarAccent = Color(0xFFF59E0B)

@Composable
fun Sidebar(
    sidebarMode: SidebarMode,
    language: AppLanguage,
    currentUser: UserDto?,
    repository: MtanavRepository,
    filterState: FilterState,
    searchQuery: String,
    businesses: List<MapBusiness>,
    selectedBusiness: MapBusiness?,
    isLoading: Boolean,
    error: String?,
    onLanguageChange: (AppLanguage) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmitted: () -> Unit,
    onSuggestionSelected: (SearchSuggestionDto) -> Unit,
    onOpenFilters: () -> Unit,
    onModeChange: (SidebarMode) -> Unit,
    onBusinessClicked: (MapBusiness) -> Unit,
    onWhatsAppClicked: (MapBusiness) -> Unit,
    onCallClicked: (MapBusiness) -> Unit,
    onNavigateClicked: (MapBusiness) -> Unit = {},
    onViewShopClicked: (Long) -> Unit = {},
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onBackClicked: () -> Unit,
    onAuthRequested: () -> Unit,
    onOwnerDashboardRequested: () -> Unit,
    onCustomerPortalRequested: () -> Unit = {},
    onAdminDashboardRequested: () -> Unit,
    onLogoutRequested: () -> Unit,
    onOpenJobsRequested: () -> Unit = {},
    onOpenPromotionsRequested: () -> Unit = {},
    onOpenEarnRequested: () -> Unit = {},
    distanceKmFor: (MapBusiness) -> Double? = { null },
    activeRadiusKm: Int? = null,
    onExpandRadius: (Int?) -> Unit = {},
    onRegionSelected: (String?) -> Unit = {},
    productCategories: List<BroadCategory> = MtanavTaxonomy.BroadProductCategories,
    serviceCategories: List<BroadCategory> = MtanavTaxonomy.BroadServiceCategories,
    publicCategories: List<BroadCategory> = MtanavTaxonomy.BroadPublicCategories,
    level2Children: List<SubCategory> = emptyList(),
    level3Children: List<SubCategory> = emptyList(),
    hasMorePages: Boolean = false,
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    modifier: Modifier = Modifier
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
            val combined = coroutineScope {
                val catDeferred = async { repository.searchCategories(trimmed, limit = 15) }
                val sugDeferred = async { repository.getSearchSuggestions(trimmed) }
                val catItems = catDeferred.await().map { cat ->
                    SearchSuggestionDto(
                        id = cat.id,
                        name = cat.label(language),
                        type = "CATEGORY",
                        businessName = "${cat.entityType ?: "PRODUCT"}:${cat.id}:${cat.level ?: 1}:${cat.parentId ?: ""}",
                        availabilityStatus = "AVAILABLE",
                        targetId = cat.id
                    )
                }
                val otherItems = sugDeferred.await().filterNot { it.type.equals("CATEGORY", ignoreCase = true) }
                if (catItems.isNotEmpty()) otherItems + catItems else otherItems + sugDeferred.await().filter { it.type.equals("CATEGORY", ignoreCase = true) }
            }
            suggestions = combined
            isSuggestionsLoading = false
        } else {
            suggestions = emptyList()
            showSuggestions = false
            isSuggestionsLoading = false
        }
    }

    val isServicesMode = sidebarMode is SidebarMode.AllServices || sidebarMode is SidebarMode.ServiceResults
    val activeFilterCount = filterState.activeFilterCount(isServicesMode)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .background(SidebarDark)
    ) {
        // 1. TOP BRANDING HEADER + SW | EN TOGGLE + SEARCH BAR & FILTER ICON BUTTON
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = MtanavIcons.LocationOn,
                        contentDescription = null,
                        tint = SidebarAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CAMPNAV",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        color = SurfaceWhite,
                        letterSpacing = 1.1.sp
                    )
                }

                LanguageTogglePill(
                    language = language,
                    onLanguageChange = onLanguageChange
                )
            }

            // Search bar + single Filter icon button with active badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceWhite,
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = MtanavIcons.Search,
                            contentDescription = null,
                            tint = SidebarPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    text = MtanavStrings.searchPlaceholder(language),
                                    fontSize = 12.sp,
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
                                    contentDescription = "Search",
                                    tint = SidebarPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Compact Tanzania Region Switcher Pill right below the top search bar
            Spacer(modifier = Modifier.height(8.dp))
            RegionSwitcherPill(
                selectedRegion = filterState.region,
                language = language,
                onRegionSelected = onRegionSelected
            )

            // Live Search Suggestions Dropdown
            if (showSuggestions && searchQuery.trim().length >= 2) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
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
                                text = MtanavStrings.matchingResults(language),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = TextSecondary,
                                letterSpacing = 0.8.sp
                            )
                            IconButton(
                                onClick = { showSuggestions = false },
                                modifier = Modifier.size(18.dp)
                            ) {
                                Icon(
                                    imageVector = MtanavIcons.Close,
                                    contentDescription = "Close",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        if (isSuggestionsLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = SidebarPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(MtanavStrings.searching(language), fontSize = 11.sp, color = TextSecondary)
                            }
                        } else if (suggestions.isEmpty()) {
                            Text(
                                text = MtanavStrings.noSuggestions(language),
                                fontSize = 11.5.sp,
                                color = TextSecondary,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                val grouped = listOf(
                                    "PRODUCT" to MtanavStrings.groupProducts(language),
                                    "SERVICE" to MtanavStrings.groupServices(language),
                                    "BUSINESS" to MtanavStrings.groupShops(language),
                                    "CATEGORY" to MtanavStrings.groupCategories(language)
                                )
                                grouped.forEach { (typeKey, headerLabel) ->
                                    val maxItems = if (typeKey == "CATEGORY") 15 else 4
                                    val groupItems = suggestions.filter {
                                        it.type.equals(typeKey, ignoreCase = true) ||
                                            (typeKey == "BUSINESS" && it.type.equals("SHOP", ignoreCase = true))
                                    }.take(maxItems)
                                    if (groupItems.isNotEmpty()) {
                                        Text(
                                            text = headerLabel.uppercase(),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = SidebarDark,
                                            letterSpacing = 0.6.sp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(SidebarLight)
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                        groupItems.forEach { item ->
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
                                text = MtanavStrings.viewAllResults(language),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SidebarDark
                            )
                            Icon(MtanavIcons.ArrowForward, contentDescription = null, tint = SidebarDark, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
        }

        // 2. MAIN CONTENT AREA (EXPLORE OR IMMEDIATE RESULTS)
        when (sidebarMode) {
            is SidebarMode.Explore -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    // Section 1: Find & Buy (no subtitles)
                    Text(
                        text = MtanavStrings.findAndBuy(language),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SurfaceWhite.copy(alpha = 0.62f),
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MenuNavRow(
                            title = MtanavStrings.products(language),
                            icon = MtanavIcons.ShoppingBag,
                            onClick = { onModeChange(SidebarMode.AllProducts()) }
                        )
                        MenuNavRow(
                            title = MtanavStrings.services(language),
                            icon = MtanavIcons.Build,
                            onClick = { onModeChange(SidebarMode.AllServices()) }
                        )
                    }

                    HorizontalDivider(
                        color = SurfaceWhite.copy(alpha = 0.14f),
                        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
                    )

                    // Section 2: Opportunities (Fursa) — Deals & Offers, Local Jobs & Earn Money
                    Text(
                        text = MtanavStrings.opportunities(language),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SurfaceWhite.copy(alpha = 0.62f),
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MenuNavRow(
                            title = MtanavStrings.promotions(language),
                            icon = MtanavIcons.LocalOffer,
                            onClick = onOpenPromotionsRequested
                        )
                        MenuNavRow(
                            title = MtanavStrings.localJobs(language),
                            icon = MtanavIcons.Work,
                            onClick = onOpenJobsRequested
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Compact gold-bordered Earn Money highlight card right above Sign In / Register
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SidebarAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, SidebarAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clickable(onClick = onOpenEarnRequested)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = MtanavIcons.Monetization,
                                contentDescription = null,
                                tint = SidebarAccent,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = MtanavStrings.earnMoney(language),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SidebarAccent,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = MtanavIcons.ArrowForward,
                                contentDescription = null,
                                tint = SidebarAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

            is SidebarMode.AllProducts,
            is SidebarMode.AllServices,
            is SidebarMode.AllPublicPlaces,
            is SidebarMode.ProductResults,
            is SidebarMode.ServiceResults,
            is SidebarMode.QueryResults -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    // Back button
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceWhite.copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clickable(onClick = onBackClicked)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(MtanavIcons.ArrowBack, contentDescription = null, tint = SidebarAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = MtanavStrings.back(language),
                                color = SidebarAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val heading = when (sidebarMode) {
                        is SidebarMode.AllProducts -> MtanavStrings.products(language)
                        is SidebarMode.AllServices -> MtanavStrings.services(language)
                        is SidebarMode.AllPublicPlaces -> MtanavStrings.publicPlaces(language)
                        is SidebarMode.ProductResults -> sidebarMode.productName
                        is SidebarMode.ServiceResults -> sidebarMode.serviceName
                        is SidebarMode.QueryResults -> "\"${sidebarMode.query}\""
                        SidebarMode.Explore -> ""
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = heading,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = SurfaceWhite,
                            modifier = Modifier.weight(1f)
                        )
                        Box {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SidebarPrimary,
                                border = BorderStroke(1.dp, SidebarAccent.copy(alpha = 0.7f)),
                                modifier = Modifier.height(34.dp).clickable(onClick = onOpenFilters)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = MtanavIcons.FilterList,
                                        contentDescription = MtanavStrings.filter(language),
                                        tint = SidebarAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = MtanavStrings.filter(language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SidebarAccent
                                    )
                                }
                            }
                            FilterCountBadge(
                                count = activeFilterCount,
                                modifier = Modifier.align(Alignment.TopEnd).offset(x = 5.dp, y = (-5).dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Broad icon-first categories (no subtitles)
                    val activeProductCats = remember(productCategories, businesses) {
                        filterActiveCategoriesInRegion(productCategories, businesses)
                    }
                    val activeServiceCats = remember(serviceCategories, businesses) {
                        filterActiveCategoriesInRegion(serviceCategories, businesses)
                    }

                    when (sidebarMode) {
                        is SidebarMode.AllProducts -> {
                            BroadCategoryGrid(
                                categories = activeProductCats,
                                selectedCategory = sidebarMode.selectedCategory,
                                language = language,
                                onCategoryClick = { cat ->
                                    val next = if (sidebarMode.selectedCategory?.id == cat.id) null else cat
                                    onModeChange(SidebarMode.AllProducts(next, null, null))
                                }
                            )
                            sidebarMode.selectedCategory?.let { selCat ->
                                if (level2Children.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    SubCategoryPillsRow(
                                        category = selCat,
                                        selectedSubcategory = sidebarMode.selectedSubcategory,
                                        language = language,
                                        items = level2Children,
                                        onSubcategorySelected = { subId ->
                                            onModeChange(SidebarMode.AllProducts(selCat, subId, null))
                                        }
                                    )
                                }
                                if (sidebarMode.selectedSubcategory != null && level3Children.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SubTypePillsRow(
                                        items = level3Children,
                                        selectedSubtype = sidebarMode.selectedSubtype,
                                        language = language,
                                        onSubtypeSelected = { stId ->
                                            onModeChange(SidebarMode.AllProducts(selCat, sidebarMode.selectedSubcategory, stId))
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        is SidebarMode.AllServices -> {
                            BroadCategoryGrid(
                                categories = activeServiceCats,
                                selectedCategory = sidebarMode.selectedCategory,
                                language = language,
                                onCategoryClick = { cat ->
                                    val next = if (sidebarMode.selectedCategory?.id == cat.id) null else cat
                                    onModeChange(SidebarMode.AllServices(next, null, null))
                                }
                            )
                            sidebarMode.selectedCategory?.let { selCat ->
                                if (level2Children.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    SubCategoryPillsRow(
                                        category = selCat,
                                        selectedSubcategory = sidebarMode.selectedSubcategory,
                                        language = language,
                                        items = level2Children,
                                        onSubcategorySelected = { subId ->
                                            onModeChange(SidebarMode.AllServices(selCat, subId, null))
                                        }
                                    )
                                }
                                if (sidebarMode.selectedSubcategory != null && level3Children.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SubTypePillsRow(
                                        items = level3Children,
                                        selectedSubtype = sidebarMode.selectedSubtype,
                                        language = language,
                                        onSubtypeSelected = { stId ->
                                            onModeChange(SidebarMode.AllServices(selCat, sidebarMode.selectedSubcategory, stId))
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        is SidebarMode.AllPublicPlaces -> {
                            BroadCategoryGrid(
                                categories = activeServiceCats,
                                selectedCategory = sidebarMode.selectedCategory,
                                language = language,
                                onCategoryClick = { cat ->
                                    val next = if (sidebarMode.selectedCategory?.id == cat.id) null else cat
                                    onModeChange(SidebarMode.AllServices(next, null, null))
                                }
                            )
                            sidebarMode.selectedCategory?.let { selCat ->
                                if (level2Children.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    SubCategoryPillsRow(
                                        category = selCat,
                                        selectedSubcategory = sidebarMode.selectedSubcategory,
                                        language = language,
                                        items = level2Children,
                                        onSubcategorySelected = { subId ->
                                            onModeChange(SidebarMode.AllServices(selCat, subId, null))
                                        }
                                    )
                                }
                                if (sidebarMode.selectedSubcategory != null && level3Children.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SubTypePillsRow(
                                        items = level3Children,
                                        selectedSubtype = sidebarMode.selectedSubtype,
                                        language = language,
                                        onSubtypeSelected = { stId ->
                                            onModeChange(SidebarMode.AllServices(selCat, sidebarMode.selectedSubcategory, stId))
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        else -> Unit
                    }

                    val isFiltered = activeFilterCount > 0 ||
                        (sidebarMode as? SidebarMode.AllProducts)?.selectedCategory != null ||
                        (sidebarMode as? SidebarMode.AllServices)?.selectedCategory != null ||
                        (sidebarMode as? SidebarMode.AllPublicPlaces)?.selectedCategory != null ||
                        sidebarMode is SidebarMode.QueryResults ||
                        sidebarMode is SidebarMode.ProductResults ||
                        sidebarMode is SidebarMode.ServiceResults

                    // Nearby header + active radius pill + Show all + count badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = MtanavStrings.nearby(language).uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SurfaceWhite.copy(alpha = 0.65f),
                            letterSpacing = 1.sp
                        )
                        if (activeRadiusKm != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SidebarAccent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, SidebarAccent.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = MtanavStrings.withinKm(activeRadiusKm, language),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SidebarAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (isFiltered) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.4f)),
                                modifier = Modifier.clickable {
                                    onClearFilters()
                                    if (sidebarMode is SidebarMode.AllProducts) onModeChange(SidebarMode.AllProducts(null))
                                    else if (sidebarMode is SidebarMode.AllServices) onModeChange(SidebarMode.AllServices(null))
                                    else if (sidebarMode is SidebarMode.AllPublicPlaces) onModeChange(SidebarMode.AllPublicPlaces(null))
                                }
                            ) {
                                Text(
                                    text = MtanavStrings.showAll(language),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SurfaceWhite,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SurfaceWhite.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = if (isLoading) "…" else businesses.size.toString(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SidebarAccent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Immediate results list
                    when {
                        isLoading -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                            ) {
                                CircularProgressIndicator(color = SidebarAccent, strokeWidth = 2.5.dp, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(MtanavStrings.loading(language), fontSize = 12.5.sp, color = SurfaceWhite.copy(alpha = 0.85f))
                            }
                        }
                        error != null -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                            ) {
                                Text(MtanavStrings.failedToLoad(language), fontSize = 12.5.sp, color = SurfaceWhite, textAlign = TextAlign.Center)
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onRetry,
                                    colors = ButtonDefaults.buttonColors(containerColor = SidebarAccent),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(MtanavStrings.retry(language), color = SidebarDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                        businesses.isEmpty() -> {
                            RadiusEmptyStateBox(
                                activeRadiusKm = activeRadiusKm,
                                isServices = isServicesMode,
                                language = language,
                                onExpandToKm = { km -> onExpandRadius(km) },
                                onShowAll = {
                                    onExpandRadius(null)
                                    onClearFilters()
                                    if (sidebarMode is SidebarMode.AllProducts) onModeChange(SidebarMode.AllProducts(null))
                                    else if (sidebarMode is SidebarMode.AllServices) onModeChange(SidebarMode.AllServices(null))
                                    else if (sidebarMode is SidebarMode.AllPublicPlaces) onModeChange(SidebarMode.AllPublicPlaces(null))
                                },
                                showClearHint = isFiltered
                            )
                        }
                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (activeRadiusKm != null) {
                                    RadiusExpandControlsRow(
                                        activeRadiusKm = activeRadiusKm,
                                        language = language,
                                        onExpandToKm = { km -> onExpandRadius(km) },
                                        onShowAllInRegion = { onExpandRadius(null) },
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                }
                                businesses.forEach { biz ->
                                    NearbyBusinessRowCard(
                                        business = biz,
                                        language = language,
                                        isSelected = selectedBusiness?.id == biz.id,
                                        distanceKm = distanceKmFor(biz),
                                        onClick = { onBusinessClicked(biz) },
                                        onWhatsAppClicked = { onWhatsAppClicked(biz) },
                                        onCallClicked = { onCallClicked(biz) },
                                        onNavigateClicked = { onNavigateClicked(biz) },
                                        onViewShopClicked = { onViewShopClicked(biz.id) }
                                    )
                                }
                                if (hasMorePages) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = onLoadMore,
                                        enabled = !isLoadingMore,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, SidebarAccent.copy(alpha = 0.7f)),
                                        modifier = Modifier.fillMaxWidth().height(40.dp)
                                    ) {
                                        if (isLoadingMore) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SidebarAccent)
                                        } else {
                                            Text(
                                                text = MtanavStrings.loadMore(language),
                                                color = SidebarAccent,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        // 3. PERSISTENT ACCOUNT / AUTH FOOTER
        AccountFooter(
            currentUser = currentUser,
            language = language,
            onAuthRequested = onAuthRequested,
            onOwnerDashboardRequested = onOwnerDashboardRequested,
            onCustomerPortalRequested = onCustomerPortalRequested,
            onAdminDashboardRequested = onAdminDashboardRequested,
            onLogoutRequested = onLogoutRequested
        )
    }
}

@Composable
private fun MenuNavRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SidebarPrimary.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = SidebarAccent, modifier = Modifier.size(21.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SurfaceWhite,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = MtanavIcons.ArrowForward,
                contentDescription = null,
                tint = SurfaceWhite.copy(alpha = 0.6f),
                modifier = Modifier.size(14.dp)
            )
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
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = suggestion.name,
                fontSize = 12.sp,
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
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
private fun AccountFooter(
    currentUser: UserDto?,
    language: AppLanguage,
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
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            HorizontalDivider(color = SurfaceWhite.copy(alpha = 0.12f), modifier = Modifier.padding(bottom = 10.dp))

            if (currentUser == null) {
                Button(
                    onClick = onAuthRequested,
                    colors = ButtonDefaults.buttonColors(containerColor = SidebarAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(MtanavIcons.Person, contentDescription = null, tint = SidebarDark, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = MtanavStrings.signInRegister(language),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SidebarDark
                    )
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
                                text = if (currentUser.roles.contains("ROLE_SUPER_ADMIN") || currentUser.roles.contains("ROLE_ADMIN")) "ADMIN"
                                else if (currentUser.roles.contains("ROLE_BUSINESS_OWNER") || currentUser.roles.contains("ROLE_OWNER")) "OWNER"
                                else if (language == AppLanguage.SW) "MTEJA" else "CUSTOMER",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = SidebarAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (currentUser.roles.contains("ROLE_BUSINESS_OWNER") || currentUser.roles.contains("ROLE_OWNER")) {
                        Button(
                            onClick = onOwnerDashboardRequested,
                            colors = ButtonDefaults.buttonColors(containerColor = SidebarPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(38.dp)
                        ) {
                            Text(MtanavStrings.ownerDashboard(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                        }
                    } else {
                        Button(
                            onClick = onCustomerPortalRequested,
                            colors = ButtonDefaults.buttonColors(containerColor = SidebarPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(38.dp)
                        ) {
                            Text(MtanavStrings.customerPortal(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                        }
                    }

                    if (currentUser.roles.contains("ROLE_ADMIN") || currentUser.roles.contains("ROLE_SUPER_ADMIN")) {
                        Button(
                            onClick = onAdminDashboardRequested,
                            colors = ButtonDefaults.buttonColors(containerColor = SidebarPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(38.dp)
                        ) {
                            Text(MtanavStrings.adminPanel(language), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                        }
                    }

                    TextButton(
                        onClick = onLogoutRequested,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(MtanavIcons.ExitToApp, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(MtanavStrings.signOut(language), color = ErrorRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun filterActiveCategoriesInRegion(
    categories: List<BroadCategory>,
    businesses: List<MapBusiness>
): List<BroadCategory> {
    if (businesses.isEmpty()) return categories
    val activeList = categories.filter { cat ->
        val catId = cat.id.lowercase()
        businesses.any { b ->
            val bCat = b.category?.lowercase() ?: ""
            val bCats = b.categories.map { it.lowercase() }
            bCat == catId || catId in bCats ||
                b.name.contains(catId, ignoreCase = true) ||
                (b.description != null && b.description.contains(catId, ignoreCase = true)) ||
                (b.matchingProduct != null && b.matchingProduct.contains(catId, ignoreCase = true)) ||
                (b.matchingService != null && b.matchingService.contains(catId, ignoreCase = true))
        }
    }
    return if (activeList.isNotEmpty()) activeList else categories
}
