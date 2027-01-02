package tz.mtanav.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tz.mtanav.model.*
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.AppBackground
import tz.mtanav.theme.SurfaceWhite
import tz.mtanav.theme.TextPrimary
import tz.mtanav.theme.TextSecondary
import tz.mtanav.ui.components.*
import tz.mtanav.ui.map.LocationNavigator
import tz.mtanav.ui.map.MapCanvas
import tz.mtanav.util.FormattingUtils

private enum class MobileSheetSnap {
    PEEK,
    HALF,
    FULL
}

@Composable
@Suppress("UNUSED_PARAMETER")
fun HomeMapScreen(
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onViewShopClicked: (businessId: Long, productId: Long?, serviceId: Long?) -> Unit,
    onOpenOwnerDashboard: () -> Unit = {},
    onOpenCustomerPortal: () -> Unit = {},
    onOpenAdminDashboard: () -> Unit = {},
    onAuthRequested: () -> Unit = {},
    onOpenJobsRequested: () -> Unit = {},
    onOpenPromotionsRequested: () -> Unit = {},
    onOpenEarnRequested: () -> Unit = {},
    onRegisterBusinessRequested: () -> Unit = {},
    onRegisterProductRequested: () -> Unit = {},
    onRegisterServiceRequested: () -> Unit = {},
    initialFocusBusinessId: Long? = null,
    onInitialFocusConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current

    var sidebarMode by remember { mutableStateOf<SidebarMode>(SidebarMode.Explore) }
    var searchQuery by remember { mutableStateOf("") }
    var filterState by remember { mutableStateOf(FilterState()) }
    var showFilterModal by remember { mutableStateOf(false) }

    var allProducts by remember { mutableStateOf<List<ProductDto>>(emptyList()) }
    var productRoots by remember { mutableStateOf<List<BroadCategory>>(emptyList()) }
    var serviceRoots by remember { mutableStateOf<List<BroadCategory>>(emptyList()) }
    var publicRoots by remember { mutableStateOf<List<BroadCategory>>(emptyList()) }
    var level2Children by remember { mutableStateOf<List<SubCategory>>(emptyList()) }
    var level3Children by remember { mutableStateOf<List<SubCategory>>(emptyList()) }

    var rawBusinesses by remember { mutableStateOf<List<MapBusiness>>(emptyList()) }
    var currentPage by remember { mutableStateOf(0) }
    var hasMorePages by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var selectedBusiness by remember { mutableStateOf<MapBusiness?>(null) }
    var userLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var focusRequestTick by remember { mutableStateOf(0) }
    var activeRadiusKm by remember { mutableStateOf<Int?>(if (initialFocusBusinessId != null) null else 1) }
    var userExplicitDistance by remember { mutableStateOf(false) }
    var cameraTarget by remember { mutableStateOf<Triple<Double, Double, Float>?>(null) }
    var cameraTargetTick by remember { mutableStateOf(0) }
    var fitBoundsTick by remember { mutableStateOf(0) }
    var pendingFocusId by remember { mutableStateOf<Long?>(null) }
    var offscreenServicesCount by remember { mutableStateOf(0) }
    var isSatelliteMode by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun resolveRadiusCenter(filters: FilterState = filterState): Pair<Double, Double> {
        val reg = TanzaniaRegions.findByName(filters.region)
        val loc = userLocation
        if (loc != null) {
            if (reg == null) return loc
            if (calculateDistanceKm(loc.first, loc.second, reg.latitude, reg.longitude) <= 100.0) {
                return loc
            }
            return reg.latitude to reg.longitude
        }
        return if (reg != null) {
            reg.latitude to reg.longitude
        } else {
            TanzaniaRegions.FALLBACK_CENTER_LAT to TanzaniaRegions.FALLBACK_CENTER_LNG
        }
    }

    val filteredListings = remember(rawBusinesses, sidebarMode, filterState, userLocation, activeRadiusKm, userExplicitDistance) {
        val isServicesMode = sidebarMode is SidebarMode.AllServices || sidebarMode is SidebarMode.ServiceResults
        val isProductsMode = sidebarMode is SidebarMode.AllProducts || sidebarMode is SidebarMode.ProductResults
        val isPublicMode = sidebarMode is SidebarMode.AllPublicPlaces
        val selectedCatSlug = when (val m = sidebarMode) {
            is SidebarMode.AllProducts -> m.selectedCategory?.id?.lowercase()
            is SidebarMode.AllServices -> m.selectedCategory?.id?.lowercase()
            is SidebarMode.AllPublicPlaces -> m.selectedCategory?.id?.lowercase()
            else -> null
        }
        val isGovCategory = selectedCatSlug == "government"

        var list = rawBusinesses
        if (isProductsMode) {
            list = list.filter { it.type == "product" || it.type == "both" }
        } else if (isServicesMode || isPublicMode) {
            list = list.filter { it.type == "service" || it.type == "both" || it.type == "public" }
        }
        if (selectedCatSlug != null) {
            list = list.filter { b ->
                b.category?.lowercase() == selectedCatSlug || b.categories.any { it.lowercase() == selectedCatSlug }
            }
        }
        if (isServicesMode && filterState.freeOnly) {
            list = list.filter { (it.price ?: 0.0) == 0.0 }
        }
        if (filterState.verifiedOnly) {
            list = list.filter { it.verified }
        }
        if (filterState.tumaMkoaniOnly) {
            list = list.filter { it.shipsNationwide }
        }
        if (!filterState.region.isNullOrBlank() && filterState.region != "All Regions" && filterState.region != "All Tanzania") {
            list = list.filter { b ->
                TanzaniaRegions.matchesRegion(filterState.region, b.city, b.region, b.address)
            }
        }
        val refCenter = resolveRadiusCenter(filterState)
        val maxDistKm = if (isGovCategory) null else (if (userExplicitDistance) filterState.distanceKm else activeRadiusKm?.toDouble())
        if (maxDistKm != null) {
            list = list.filter { b ->
                calculateDistanceKm(refCenter.first, refCenter.second, b.latitude, b.longitude) <= maxDistKm
            }
        }
        if (isGovCategory) {
            list = list.sortedBy {
                calculateDistanceKm(refCenter.first, refCenter.second, it.latitude, it.longitude)
            }.take(5)
        }
        val loc = userLocation
        when (filterState.sortOption) {
            SortOption.LOWEST_PRICE -> list.sortedWith(
                compareBy<MapBusiness> { it.price ?: Double.MAX_VALUE }
                    .thenByDescending { it.verified }
            )
            SortOption.HIGHEST_RATING -> list.sortedWith(
                compareByDescending<MapBusiness> { it.rating }
                    .thenByDescending { it.verified }
            )
            SortOption.NEAREST -> if (loc != null || maxDistKm != null) {
                val distOrigin = loc ?: refCenter
                // Distance sort with subtle Verified boost (-0.25 km tie-breaker)
                list.sortedBy {
                    calculateDistanceKm(distOrigin.first, distOrigin.second, it.latitude, it.longitude) -
                        (if (it.verified) 0.25 else 0.0)
                }
            } else {
                list.sortedWith(
                    compareByDescending<MapBusiness> { it.verified }
                        .thenByDescending { it.rating }
                )
            }
        }
    }

    val activeListingMode = when (sidebarMode) {
        is SidebarMode.AllProducts, is SidebarMode.ProductResults -> "product"
        is SidebarMode.AllServices, is SidebarMode.ServiceResults -> "service"
        is SidebarMode.AllPublicPlaces -> "public"
        else -> "all"
    }
    val isServicesFilterMode = activeListingMode == "service"
    val hiddenServicesCount = remember(rawBusinesses, filteredListings, offscreenServicesCount, activeListingMode, activeRadiusKm) {
        if (activeListingMode == "product") 0
        else {
            val filteredIds = filteredListings.map { it.id }.toSet()
            val radiusExcluded = if (activeRadiusKm != null) {
                rawBusinesses.count { b ->
                    (b.type.equals("service", ignoreCase = true) || b.type.equals("both", ignoreCase = true)) &&
                        b.id !in filteredIds
                }
            } else 0
            maxOf(offscreenServicesCount, radiusExcluded)
        }
    }

    var currentUser by remember { mutableStateOf(repository.currentUser) }
    LaunchedEffect(repository.currentUser) {
        currentUser = repository.currentUser
    }

    // Mobile search suggestions state
    var mobileSuggestions by remember { mutableStateOf<List<SearchSuggestionDto>>(emptyList()) }
    var showMobileSuggestions by remember { mutableStateOf(false) }
    var isMobileSuggestionsLoading by remember { mutableStateOf(false) }

    // Mobile bottom sheet snap state
    var mobileSheetSnap by remember { mutableStateOf(MobileSheetSnap.PEEK) }

    val coroutineScope = rememberCoroutineScope()

    fun loadBusinesses(
        mode: SidebarMode = sidebarMode,
        filters: FilterState = filterState,
        page: Int = 0,
        append: Boolean = false
    ) {
        coroutineScope.launch {
            if (append) {
                isLoadingMore = true
            } else {
                isLoading = true
                error = null
            }
            try {
                var productId: Long? = null
                var serviceId: Long? = null
                var query: String? = null
                var keywords: List<String>? = null
                var listingType: String? = null
                var categoryId: String? = null

                when (mode) {
                    is SidebarMode.AllProducts -> {
                        listingType = "product"
                        categoryId = mode.selectedCategory?.dbId?.toString() ?: mode.selectedCategory?.id
                        keywords = mode.selectedCategory?.keywords
                    }
                    is SidebarMode.AllServices -> {
                        listingType = "service"
                        categoryId = mode.selectedCategory?.dbId?.toString() ?: mode.selectedCategory?.id
                        keywords = mode.selectedCategory?.keywords
                    }
                    is SidebarMode.AllPublicPlaces -> {
                        listingType = "public"
                        categoryId = mode.selectedCategory?.dbId?.toString() ?: mode.selectedCategory?.id
                        keywords = mode.selectedCategory?.keywords
                    }
                    is SidebarMode.ProductResults -> {
                        listingType = "product"
                        productId = mode.productId
                    }
                    is SidebarMode.ServiceResults -> {
                        listingType = "service"
                        serviceId = mode.serviceId
                    }
                    is SidebarMode.QueryResults -> {
                        query = mode.query
                    }
                    SidebarMode.Explore -> {
                        query = searchQuery.takeIf { it.isNotBlank() }
                    }
                }

                val subFromMode = when (mode) {
                    is SidebarMode.AllProducts -> mode.selectedSubtype ?: mode.selectedSubcategory
                    is SidebarMode.AllServices -> mode.selectedSubtype ?: mode.selectedSubcategory
                    is SidebarMode.AllPublicPlaces -> mode.selectedSubtype ?: mode.selectedSubcategory
                    else -> null
                }

                val isGovCategory = categoryId == "government" || categoryId == "Government & Public Services" ||
                    (mode as? SidebarMode.AllServices)?.selectedCategory?.id == "government"
                val refCenter = resolveRadiusCenter(filters)
                val effDistanceKm = if (isGovCategory) null else (if (userExplicitDistance) filters.distanceKm else activeRadiusKm?.toDouble())

                val dtos = repository.getMapBusinesses(
                    productId = filters.productId ?: productId,
                    serviceId = filters.serviceId ?: serviceId,
                    query = query,
                    category = filters.category,
                    subcategory = subFromMode ?: filters.subcategory,
                    minPrice = filters.minPrice,
                    maxPrice = filters.maxPrice,
                    distanceKm = effDistanceKm,
                    userLat = refCenter.first,
                    userLng = refCenter.second,
                    region = filters.region,
                    district = filters.district,
                    neighbourhood = filters.neighbourhood,
                    inStockOnly = if (listingType == "service" || listingType == "public") false else filters.inStockOnly,
                    verifiedOnly = filters.verifiedOnly,
                    promotionsOnly = filters.promotionsOnly,
                    minRating = filters.minRating,
                    sort = filters.sortOption,
                    keywords = keywords,
                    listingType = listingType,
                    categoryId = categoryId,
                    freeOnly = if (listingType == "service") filters.freeOnly else false,
                    shipsNationwide = filters.tumaMkoaniOnly.takeIf { it },
                    page = page,
                    size = 20,
                    lat = refCenter.first,
                    lng = refCenter.second,
                    radiusKm = effDistanceKm
                )

                val mapped = dtos.map { it.toMapBusiness() }
                currentPage = page
                hasMorePages = dtos.size >= 20
                if (append) {
                    rawBusinesses = (rawBusinesses + mapped).distinctBy { it.id }
                } else {
                    rawBusinesses = mapped
                    val focusTargetId = pendingFocusId
                    pendingFocusId = null
                    if (focusTargetId != null) {
                        val match = mapped.firstOrNull { it.id == focusTargetId } ?: mapped.firstOrNull()
                        if (match != null) {
                            selectedBusiness = match
                            focusRequestTick++
                        } else {
                            selectedBusiness = null
                        }
                    } else {
                        selectedBusiness = null
                    }
                }
            } catch (e: Exception) {
                if (!append) error = MtanavStrings.failedToLoad(language)
            } finally {
                isLoading = false
                isLoadingMore = false
            }
        }
    }

    fun activateStreetRadiusIfNeeded(filters: FilterState = filterState) {
        if (!userExplicitDistance) {
            activeRadiusKm = 1
            val center = resolveRadiusCenter(filters)
            cameraTarget = Triple(center.first, center.second, 15f)
            cameraTargetTick++
        }
    }

    fun selectRegion(regionName: String?) {
        val cleanRegion = regionName?.takeIf {
            it.isNotBlank() && !it.equals("All Tanzania", ignoreCase = true) && !it.equals("All Regions", ignoreCase = true)
        }
        val nextFilters = filterState.copy(region = cleanRegion, district = null, distanceKm = null)
        filterState = nextFilters
        activeRadiusKm = null
        userExplicitDistance = false
        val target = TanzaniaRegions.findByName(cleanRegion)
        if (target != null) {
            cameraTarget = Triple(target.latitude, target.longitude, target.zoom)
        } else {
            cameraTarget = Triple(TanzaniaRegions.ALL_TANZANIA_LAT, TanzaniaRegions.ALL_TANZANIA_LNG, TanzaniaRegions.ALL_TANZANIA_ZOOM)
        }
        cameraTargetTick++
        loadBusinesses(sidebarMode, nextFilters)
    }

    fun expandRadius(km: Int?) {
        userExplicitDistance = false
        activeRadiusKm = km
        if (km == null) {
            val nextFilters = filterState.copy(distanceKm = null)
            filterState = nextFilters
            val reg = TanzaniaRegions.findByName(nextFilters.region)
            if (reg != null) {
                cameraTarget = Triple(reg.latitude, reg.longitude, reg.zoom)
                cameraTargetTick++
            }
            loadBusinesses(sidebarMode, nextFilters)
            fitBoundsTick++
        } else {
            val z = when (km) { 1 -> 15f; 3 -> 13f; 5 -> 12f; else -> 12f }
            val center = resolveRadiusCenter()
            cameraTarget = Triple(center.first, center.second, z)
            cameraTargetTick++
            loadBusinesses(sidebarMode, filterState)
        }
    }

    fun refreshUserLocation() {
        locationNavigator.getCurrentLocation(
            onSuccess = { lat, lng -> userLocation = lat to lng },
            onError = { userLocation = null }
        )
    }

    fun launchWhatsApp(business: MapBusiness) {
        val known = business.whatsapp?.takeIf { it.isNotBlank() } ?: business.phone?.takeIf { it.isNotBlank() }
        val itemName = business.matchingProduct ?: business.matchingService
        val message = MtanavStrings.whatsappInquiryMessage(business.name, itemName, language)
        if (known != null) {
            locationNavigator.openWhatsApp(MtanavStrings.normalizeTzPhone(known), message)
        } else {
            coroutineScope.launch {
                val resolved = repository.getBusinessPhone(business.id) ?: "+255711000001"
                locationNavigator.openWhatsApp(MtanavStrings.normalizeTzPhone(resolved), message)
            }
        }
    }

    fun launchCall(business: MapBusiness) {
        val known = business.phone?.takeIf { it.isNotBlank() } ?: business.whatsapp?.takeIf { it.isNotBlank() }
        if (known != null) {
            locationNavigator.openPhoneCall(MtanavStrings.normalizeTzPhone(known))
        } else {
            coroutineScope.launch {
                val resolved = repository.getBusinessPhone(business.id) ?: "+255711000001"
                locationNavigator.openPhoneCall(MtanavStrings.normalizeTzPhone(resolved))
            }
        }
    }

    LaunchedEffect(Unit) {
        isLoading = true
        if (initialFocusBusinessId != null) {
            pendingFocusId = initialFocusBusinessId
            activeRadiusKm = null
            userExplicitDistance = false
        }
        locationNavigator.getCurrentLocation(
            onSuccess = { lat, lng -> userLocation = lat to lng },
            onError = { userLocation = null }
        )
        try {
            // Do NOT fetch categories/subcategories on startup; load roots strictly on demand.
            allProducts = repository.getAllProducts()
            loadBusinesses(SidebarMode.Explore, filterState)
        } catch (e: Exception) {
            error = MtanavStrings.failedToLoad(language)
        } finally {
            isLoading = false
            if (initialFocusBusinessId != null) {
                onInitialFocusConsumed()
            }
        }
    }

    LaunchedEffect(initialFocusBusinessId, rawBusinesses) {
        val targetId = initialFocusBusinessId ?: return@LaunchedEffect
        val match = rawBusinesses.firstOrNull { it.id == targetId }
        if (match != null) {
            activeRadiusKm = null
            userExplicitDistance = false
            selectedBusiness = match
            focusRequestTick++
            cameraTarget = Triple(match.latitude, match.longitude, 16f)
            cameraTargetTick++
            onInitialFocusConsumed()
        }
    }

    // Lazy-load category roots on tab open and children on demand (backed by repository.childrenCache)
    LaunchedEffect(sidebarMode) {
        when (val m = sidebarMode) {
            is SidebarMode.AllProducts -> {
                if (productRoots.isEmpty()) {
                    productRoots = repository.getCategoryRoots("PRODUCT").map { it.toBroadCategory() }
                }
                val majorId = m.selectedCategory?.dbId
                level2Children = if (majorId != null) {
                    repository.getCategoryChildren(majorId).map { it.toSubCategory() }
                } else emptyList()
                val typeId = m.selectedSubcategory?.toLongOrNull()
                level3Children = if (typeId != null) {
                    repository.getCategoryChildren(typeId).map { it.toSubCategory() }
                } else emptyList()
            }
            is SidebarMode.AllServices -> {
                if (serviceRoots.isEmpty()) {
                    serviceRoots = repository.getCategoryRoots("SERVICE").map { it.toBroadCategory() }
                }
                val majorId = m.selectedCategory?.dbId
                level2Children = if (majorId != null) {
                    repository.getCategoryChildren(majorId).map { it.toSubCategory() }
                } else emptyList()
                val typeId = m.selectedSubcategory?.toLongOrNull()
                level3Children = if (typeId != null) {
                    repository.getCategoryChildren(typeId).map { it.toSubCategory() }
                } else emptyList()
            }
            is SidebarMode.AllPublicPlaces -> {
                if (publicRoots.isEmpty()) {
                    publicRoots = repository.getCategoryRoots("PUBLIC").map { it.toBroadCategory() }
                }
                val majorId = m.selectedCategory?.dbId
                level2Children = if (majorId != null) {
                    repository.getCategoryChildren(majorId).map { it.toSubCategory() }
                } else emptyList()
                val typeId = m.selectedSubcategory?.toLongOrNull()
                level3Children = if (typeId != null) {
                    repository.getCategoryChildren(typeId).map { it.toSubCategory() }
                } else emptyList()
            }
            else -> {
                level2Children = emptyList()
                level3Children = emptyList()
            }
        }
    }

    LaunchedEffect(searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.length >= 2) {
            isMobileSuggestionsLoading = true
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
                val rawSugs = sugDeferred.await()
                val otherItems = rawSugs.filterNot { it.type.equals("CATEGORY", ignoreCase = true) }
                if (catItems.isNotEmpty()) otherItems + catItems else rawSugs
            }
            mobileSuggestions = combined
            isMobileSuggestionsLoading = false
        } else {
            mobileSuggestions = emptyList()
            showMobileSuggestions = false
            isMobileSuggestionsLoading = false
        }
    }

    fun handleSearchSubmit() {
        val q = searchQuery.trim()
        if (q.isEmpty()) return
        showMobileSuggestions = false

        val matchingProduct = allProducts.firstOrNull { it.name.equals(q, ignoreCase = true) }

        val newMode = when {
            matchingProduct != null -> SidebarMode.ProductResults(
                productId = matchingProduct.id,
                productName = matchingProduct.name
            )
            else -> SidebarMode.QueryResults(query = q)
        }

        sidebarMode = newMode
        activateStreetRadiusIfNeeded()
        loadBusinesses(newMode, filterState)
    }

    fun handleSuggestionSelected(suggestion: SearchSuggestionDto) {
        showMobileSuggestions = false
        when (suggestion.type.uppercase()) {
            "PRODUCT" -> {
                val pId = suggestion.targetId ?: suggestion.id
                pendingFocusId = suggestion.businessId
                val newMode = SidebarMode.ProductResults(productId = pId, productName = suggestion.name)
                sidebarMode = newMode
                activateStreetRadiusIfNeeded()
                loadBusinesses(newMode, filterState)
            }
            "SERVICE" -> {
                val sId = suggestion.targetId ?: suggestion.id
                pendingFocusId = suggestion.businessId
                val newMode = SidebarMode.ServiceResults(serviceId = sId, serviceName = suggestion.name)
                sidebarMode = newMode
                activateStreetRadiusIfNeeded()
                loadBusinesses(newMode, filterState)
            }
            "BUSINESS", "SHOP" -> {
                val bId = suggestion.businessId ?: suggestion.id
                val existing = rawBusinesses.firstOrNull { it.id == bId }
                if (existing != null) {
                    selectedBusiness = existing
                    focusRequestTick++
                } else {
                    pendingFocusId = bId
                    val newMode = SidebarMode.QueryResults(query = suggestion.name)
                    sidebarMode = newMode
                    loadBusinesses(newMode, filterState)
                }
            }
            "CATEGORY" -> {
                val spec = suggestion.businessName ?: ""
                val parts = spec.split(":")
                val entityType = parts.getOrNull(0)?.uppercase() ?: "PRODUCT"
                val idOrSlug = parts.getOrNull(1) ?: ""
                val level = parts.getOrNull(2)?.toIntOrNull() ?: 1
                val parsedId = idOrSlug.toLongOrNull()

                if (parsedId != null && level > 1) {
                    val newMode = SidebarMode.QueryResults(query = suggestion.name)
                    searchQuery = suggestion.name
                    sidebarMode = newMode
                    activateStreetRadiusIfNeeded()
                    loadBusinesses(newMode, filterState)
                } else {
                    val slug = idOrSlug.lowercase()
                    val pool = when (entityType) {
                        "SERVICE" -> serviceRoots.ifEmpty { MtanavTaxonomy.BroadServiceCategories }
                        "PUBLIC" -> publicRoots.ifEmpty { MtanavTaxonomy.BroadPublicCategories }
                        else -> productRoots.ifEmpty { MtanavTaxonomy.BroadProductCategories }
                    }
                    val matched = pool.firstOrNull {
                        (parsedId != null && it.dbId == parsedId) ||
                            it.id.equals(slug, true) ||
                            it.nameEn.equals(suggestion.name, true)
                    }
                    val newMode = when (entityType) {
                        "SERVICE" -> SidebarMode.AllServices(matched)
                        "PUBLIC" -> SidebarMode.AllPublicPlaces(matched)
                        else -> SidebarMode.AllProducts(matched)
                    }
                    sidebarMode = newMode
                    activateStreetRadiusIfNeeded()
                    loadBusinesses(newMode, filterState)
                }
            }
            else -> {
                searchQuery = suggestion.name
                handleSearchSubmit()
            }
        }
    }

    fun handleBackNavigation() {
        val newMode = when (sidebarMode) {
            is SidebarMode.ProductResults -> SidebarMode.AllProducts()
            is SidebarMode.ServiceResults -> SidebarMode.AllServices()
            is SidebarMode.AllProducts -> SidebarMode.Explore
            is SidebarMode.AllServices -> SidebarMode.Explore
            is SidebarMode.AllPublicPlaces -> SidebarMode.Explore
            is SidebarMode.QueryResults -> SidebarMode.Explore
            SidebarMode.Explore -> SidebarMode.Explore
        }
        sidebarMode = newMode
        searchQuery = ""
        loadBusinesses(newMode, filterState)
    }

    val activeFilterTitle = when (val mode = sidebarMode) {
        is SidebarMode.AllProducts -> mode.selectedCategory?.label(language) ?: MtanavStrings.products(language)
        is SidebarMode.AllServices -> mode.selectedCategory?.label(language) ?: MtanavStrings.services(language)
        is SidebarMode.AllPublicPlaces -> mode.selectedCategory?.label(language) ?: MtanavStrings.publicPlaces(language)
        is SidebarMode.ProductResults -> mode.productName
        is SidebarMode.ServiceResults -> mode.serviceName
        is SidebarMode.QueryResults -> mode.query
        SidebarMode.Explore -> filterState.neighbourhood ?: filterState.district ?: filterState.region
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isDesktop = remember(maxWidth) { maxWidth >= 1024.dp }

        LaunchedEffect(Unit) {
            // Keep default Home map view showing both Products and Services on both desktop & mobile.
        }

        if (isDesktop) {
            // ============================================================
            // DESKTOP LAYOUT (>= 1024dp): Fixed 360dp Sidebar + Map + Marker Popup Card
            // ============================================================
            Row(modifier = Modifier.fillMaxSize()) {
                Sidebar(
                    sidebarMode = sidebarMode,
                    language = language,
                    currentUser = currentUser,
                    repository = repository,
                    filterState = filterState,
                    searchQuery = searchQuery,
                    businesses = filteredListings,
                    selectedBusiness = selectedBusiness,
                    isLoading = isLoading,
                    error = error,
                    onLanguageChange = { MtanavLocale.current = it },
                    onSearchQueryChange = { searchQuery = it },
                    onSearchSubmitted = { handleSearchSubmit() },
                    onSuggestionSelected = { handleSuggestionSelected(it) },
                    onOpenFilters = { showFilterModal = true },
                    onModeChange = { mode ->
                        val nextFilters = when (mode) {
                            is SidebarMode.AllServices, is SidebarMode.ServiceResults -> filterState.copy(inStockOnly = false)
                            is SidebarMode.AllProducts, is SidebarMode.ProductResults -> filterState.copy(freeOnly = false)
                            else -> filterState
                        }
                        filterState = nextFilters
                        sidebarMode = mode
                        if (mode is SidebarMode.Explore) {
                            activeRadiusKm = null
                            userExplicitDistance = false
                        } else {
                            activateStreetRadiusIfNeeded()
                        }
                        loadBusinesses(mode, nextFilters)
                    },
                    onBusinessClicked = { biz ->
                        selectedBusiness = biz
                        focusRequestTick++
                    },
                    onWhatsAppClicked = { biz -> launchWhatsApp(biz) },
                    onCallClicked = { biz -> launchCall(biz) },
                    onNavigateClicked = { target ->
                        locationNavigator.launchGoogleMapsNavigation(
                            latitude = target.latitude,
                            longitude = target.longitude,
                            businessName = target.name,
                            area = listOfNotNull(target.address.takeIf { it.isNotBlank() }, target.city.takeIf { it.isNotBlank() }).joinToString(", ")
                        )
                    },
                    onViewShopClicked = { businessId ->
                        val activeProductId = (sidebarMode as? SidebarMode.ProductResults)?.productId
                        val activeServiceId = (sidebarMode as? SidebarMode.ServiceResults)?.serviceId
                        onViewShopClicked(businessId, activeProductId, activeServiceId)
                    },
                    onClearFilters = {
                        filterState = FilterState()
                        searchQuery = ""
                        activeRadiusKm = null
                        userExplicitDistance = false
                        val resetMode = when (sidebarMode) {
                            is SidebarMode.AllProducts -> SidebarMode.AllProducts(null)
                            is SidebarMode.AllServices -> SidebarMode.AllServices(null)
                            is SidebarMode.AllPublicPlaces -> SidebarMode.AllPublicPlaces(null)
                            is SidebarMode.QueryResults -> SidebarMode.Explore
                            else -> sidebarMode
                        }
                        sidebarMode = resetMode
                        loadBusinesses(resetMode, FilterState())
                    },
                    onRetry = { loadBusinesses(sidebarMode, filterState) },
                    onBackClicked = { handleBackNavigation() },
                    onAuthRequested = onAuthRequested,
                    onOwnerDashboardRequested = onOpenOwnerDashboard,
                    onCustomerPortalRequested = onOpenCustomerPortal,
                    onAdminDashboardRequested = onOpenAdminDashboard,
                    onLogoutRequested = {
                        repository.authToken = null
                        repository.currentUser = null
                        currentUser = null
                    },
                    onOpenJobsRequested = onOpenJobsRequested,
                    onOpenPromotionsRequested = onOpenPromotionsRequested,
                    onOpenEarnRequested = onOpenEarnRequested,
                    distanceKmFor = { biz ->
                        val origin = userLocation ?: if (activeRadiusKm != null) resolveRadiusCenter() else null
                        origin?.let { loc ->
                            calculateDistanceKm(loc.first, loc.second, biz.latitude, biz.longitude)
                        }
                    },
                    activeRadiusKm = if (!userExplicitDistance) activeRadiusKm else null,
                    onExpandRadius = { km -> expandRadius(km) },
                    onRegionSelected = { reg -> selectRegion(reg) },
                    productCategories = productRoots.ifEmpty { MtanavTaxonomy.BroadProductCategories },
                    serviceCategories = serviceRoots.ifEmpty { MtanavTaxonomy.BroadServiceCategories },
                    publicCategories = publicRoots.ifEmpty { MtanavTaxonomy.BroadPublicCategories },
                    level2Children = level2Children,
                    level3Children = level3Children,
                    hasMorePages = hasMorePages,
                    isLoadingMore = isLoadingMore,
                    onLoadMore = { loadBusinesses(sidebarMode, filterState, page = currentPage + 1, append = true) },
                    modifier = Modifier.width(360.dp).fillMaxHeight()
                )

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    MapCanvas(
                        businesses = filteredListings,
                        selectedBusiness = selectedBusiness,
                        activeFilterTitle = activeFilterTitle,
                        onMarkerSelected = { business -> selectedBusiness = business },
                        onViewShopClicked = { businessId ->
                            val activeProductId = (sidebarMode as? SidebarMode.ProductResults)?.productId
                            val activeServiceId = (sidebarMode as? SidebarMode.ServiceResults)?.serviceId
                            onViewShopClicked(businessId, activeProductId, activeServiceId)
                        },
                        onNavigateClicked = { target ->
                            locationNavigator.launchGoogleMapsNavigation(
                                latitude = target.latitude,
                                longitude = target.longitude,
                                businessName = target.name,
                                area = listOfNotNull(target.address.takeIf { it.isNotBlank() }, target.city.takeIf { it.isNotBlank() }).joinToString(", ")
                            )
                        },
                        onOpenProductsRequested = {
                            val nextFilters = filterState.copy(freeOnly = false)
                            filterState = nextFilters
                            sidebarMode = SidebarMode.AllProducts()
                            activateStreetRadiusIfNeeded(nextFilters)
                            loadBusinesses(SidebarMode.AllProducts(), nextFilters)
                        },
                        onOpenServicesRequested = {
                            val nextFilters = filterState.copy(inStockOnly = false)
                            filterState = nextFilters
                            sidebarMode = SidebarMode.AllServices()
                            activateStreetRadiusIfNeeded(nextFilters)
                            loadBusinesses(SidebarMode.AllServices(), nextFilters)
                        },
                        onOpenPromotionsRequested = onOpenPromotionsRequested,
                        onOpenJobsRequested = onOpenJobsRequested,
                        onOpenEarnRequested = onOpenEarnRequested,
                        onSearchSubmitted = { query ->
                            if (query.isNotBlank()) {
                                searchQuery = query
                                handleSearchSubmit()
                            }
                        },
                        onAuthRequested = onAuthRequested,
                        onMapClicked = { selectedBusiness = null },
                        isDrawerOpen = false,
                        currentUser = currentUser,
                        userLocation = userLocation,
                        activeListingMode = activeListingMode,
                        focusRequestTick = focusRequestTick,
                        cameraTarget = cameraTarget,
                        cameraTargetTick = cameraTargetTick,
                        autoFitBusinesses = (activeRadiusKm == null && !userExplicitDistance),
                        fitBoundsTick = fitBoundsTick,
                        onLocationPermissionGranted = { refreshUserLocation() },
                        initialFocusBusinessId = initialFocusBusinessId,
                        onHiddenServicesCountChanged = { offscreenServicesCount = it },
                        isSatellite = isSatelliteMode,
                        modifier = Modifier.fillMaxSize()
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 16.dp, top = 16.dp)
                    ) {
                        MapLegendPill(
                            showUserDot = userLocation != null,
                            language = language
                        )
                        NearbyServicesZoomPill(
                            count = hiddenServicesCount,
                            language = language,
                            onClick = {
                                expandRadius(null)
                                sidebarMode = SidebarMode.Explore
                                loadBusinesses(SidebarMode.Explore, filterState.copy(distanceKm = null))
                                fitBoundsTick++
                            }
                        )
                    }

                    // Satellite Map Toggle Button on the Top Right of the desktop map
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (isSatelliteMode) BrandGold else SurfaceWhite,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.5.dp, if (isSatelliteMode) BrandGold else Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 16.dp, top = 16.dp)
                            .clickable {
                                isSatelliteMode = !isSatelliteMode
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = MtanavIcons.Layers,
                                contentDescription = "Toggle Satellite Map",
                                tint = if (isSatelliteMode) BrandGreenDark else BrandGreenPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isSatelliteMode) {
                                    if (language == AppLanguage.SW) "Anga (Satellite)" else "Satellite"
                                } else {
                                    if (language == AppLanguage.SW) "Ramani (Map)" else "Default Map"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSatelliteMode) BrandGreenDark else TextPrimary
                            )
                        }
                    }

                    selectedBusiness?.let { biz ->
                        MapMarkerPopupCard(
                            business = biz,
                            language = language,
                            onWhatsAppClicked = { launchWhatsApp(it) },
                            onCallClicked = { launchCall(it) },
                            onViewShopClicked = { businessId ->
                                val activeProductId = (sidebarMode as? SidebarMode.ProductResults)?.productId
                                val activeServiceId = (sidebarMode as? SidebarMode.ServiceResults)?.serviceId
                                onViewShopClicked(businessId, activeProductId, activeServiceId)
                            },
                            onNavigateClicked = { target ->
                                locationNavigator.launchGoogleMapsNavigation(
                                    latitude = target.latitude,
                                    longitude = target.longitude,
                                    businessName = target.name,
                                    area = listOfNotNull(target.address.takeIf { it.isNotBlank() }, target.city.takeIf { it.isNotBlank() }).joinToString(", ")
                                )
                            },
                            onDismiss = { selectedBusiness = null },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                        )
                    }
                }
            }
        } else {
            // ============================================================
            // MOBILE-FIRST LAYOUT (< 1024dp): Google Maps / Bolt style
            // Top: Floating Search + Filter + SW|EN
            // Middle: Full-screen Map + Marker Popup Card
            // Bottom: Swipe-up Sheet (Quick Categories + Nearby Results) + 4-tab Nav Bar
            // ============================================================
            val density = LocalDensity.current
            val bottomNavHeight = 60.dp
            val sheetPeekDp = 176.dp
            val sheetHalfDp = (maxHeight * 0.50f).coerceAtLeast(sheetPeekDp + 48.dp)
            val sheetFullDp = (maxHeight - bottomNavHeight - 82.dp).coerceAtLeast(sheetHalfDp)

            val targetSheetHeight = when (mobileSheetSnap) {
                MobileSheetSnap.PEEK -> sheetPeekDp
                MobileSheetSnap.HALF -> sheetHalfDp
                MobileSheetSnap.FULL -> sheetFullDp
            }
            var dragOffsetDp by remember { mutableStateOf(0.dp) }
            val animatedSheetHeight by animateDpAsState(
                targetValue = (targetSheetHeight + dragOffsetDp).coerceIn(sheetPeekDp, sheetFullDp),
                animationSpec = tween(durationMillis = if (dragOffsetDp == 0.dp) 220 else 0)
            )

            val isServicesActive = sidebarMode is SidebarMode.AllServices
            val isPublicActive = sidebarMode is SidebarMode.AllPublicPlaces
            val activeBroadCategory = when (val m = sidebarMode) {
                is SidebarMode.AllProducts -> m.selectedCategory
                is SidebarMode.AllServices -> m.selectedCategory
                is SidebarMode.AllPublicPlaces -> m.selectedCategory
                else -> null
            }
            val activeCategories = when {
                isServicesActive -> serviceRoots.ifEmpty { MtanavTaxonomy.BroadServiceCategories }
                isPublicActive -> publicRoots.ifEmpty { MtanavTaxonomy.BroadPublicCategories }
                else -> productRoots.ifEmpty { MtanavTaxonomy.BroadProductCategories }
            }
            val activeFilterCount = filterState.activeFilterCount(isServicesFilterMode)
            val isFiltered = activeFilterCount > 0 || activeBroadCategory != null ||
                sidebarMode is SidebarMode.QueryResults ||
                sidebarMode is SidebarMode.ProductResults ||
                sidebarMode is SidebarMode.ServiceResults

            Box(modifier = Modifier.fillMaxSize()) {
                // 1. FULL-SCREEN INTERACTIVE MAP
                MapCanvas(
                    businesses = filteredListings,
                    selectedBusiness = selectedBusiness,
                    activeFilterTitle = activeFilterTitle,
                    onMarkerSelected = { business ->
                        selectedBusiness = business
                        mobileSheetSnap = MobileSheetSnap.PEEK
                    },
                    onViewShopClicked = { businessId ->
                        val activeProductId = (sidebarMode as? SidebarMode.ProductResults)?.productId
                        val activeServiceId = (sidebarMode as? SidebarMode.ServiceResults)?.serviceId
                        onViewShopClicked(businessId, activeProductId, activeServiceId)
                    },
                    onNavigateClicked = { target ->
                        locationNavigator.launchGoogleMapsNavigation(
                            latitude = target.latitude,
                            longitude = target.longitude,
                            businessName = target.name,
                            area = listOfNotNull(target.address.takeIf { it.isNotBlank() }, target.city.takeIf { it.isNotBlank() }).joinToString(", ")
                        )
                    },
                    onOpenProductsRequested = {
                        val nextFilters = filterState.copy(freeOnly = false)
                        filterState = nextFilters
                        sidebarMode = SidebarMode.AllProducts()
                        loadBusinesses(SidebarMode.AllProducts(), nextFilters)
                    },
                    onOpenServicesRequested = {
                        val nextFilters = filterState.copy(inStockOnly = false)
                        filterState = nextFilters
                        sidebarMode = SidebarMode.AllServices()
                        loadBusinesses(SidebarMode.AllServices(), nextFilters)
                    },
                    onOpenPromotionsRequested = onOpenPromotionsRequested,
                    onOpenJobsRequested = onOpenJobsRequested,
                    onOpenEarnRequested = onOpenEarnRequested,
                    onSearchSubmitted = { query ->
                        if (query.isNotBlank()) {
                            searchQuery = query
                            handleSearchSubmit()
                        }
                    },
                    onAuthRequested = onAuthRequested,
                    onMapClicked = { selectedBusiness = null },
                    isDrawerOpen = false,
                    currentUser = currentUser,
                    userLocation = userLocation,
                    activeListingMode = activeListingMode,
                    focusRequestTick = focusRequestTick,
                    cameraTarget = cameraTarget,
                    cameraTargetTick = cameraTargetTick,
                    autoFitBusinesses = (userLocation == null || activeRadiusKm == null || userExplicitDistance),
                    fitBoundsTick = fitBoundsTick,
                    onLocationPermissionGranted = { refreshUserLocation() },
                    initialFocusBusinessId = initialFocusBusinessId,
                    onHiddenServicesCountChanged = { offscreenServicesCount = it },
                    isSatellite = isSatelliteMode,
                    modifier = Modifier.fillMaxSize()
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(start = 12.dp, top = 66.dp)
                ) {
                    MapLegendPill(
                        showUserDot = userLocation != null,
                        language = language
                    )
                    NearbyServicesZoomPill(
                        count = hiddenServicesCount,
                        language = language,
                        onClick = {
                            expandRadius(null)
                            sidebarMode = SidebarMode.Explore
                            loadBusinesses(SidebarMode.Explore, filterState.copy(distanceKm = null))
                            fitBoundsTick++
                        }
                    )
                }

                // Satellite Map Toggle Button on the Top Right of the mobile/full-screen map
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (isSatelliteMode) BrandGold else SurfaceWhite,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.5.dp, if (isSatelliteMode) BrandGold else Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(end = 12.dp, top = 66.dp)
                        .clickable {
                            isSatelliteMode = !isSatelliteMode
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = MtanavIcons.Layers,
                            contentDescription = "Toggle Satellite Map",
                            tint = if (isSatelliteMode) BrandGreenDark else BrandGreenPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isSatelliteMode) {
                                if (language == AppLanguage.SW) "Anga (Satellite)" else "Satellite"
                            } else {
                                if (language == AppLanguage.SW) "Ramani (Map)" else "Default Map"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSatelliteMode) BrandGreenDark else TextPrimary
                        )
                    }
                }
                    NearbyServicesZoomPill(
                        count = hiddenServicesCount,
                        language = language,
                        onClick = {
                            expandRadius(null)
                            sidebarMode = SidebarMode.Explore
                            loadBusinesses(SidebarMode.Explore, filterState.copy(distanceKm = null))
                            fitBoundsTick++
                        }
                    )
                }

                // 2. TOP FLOATING BAR: Search + Filter Icon + SW | EN Toggle
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = SurfaceWhite,
                            shadowElevation = 6.dp,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = MtanavIcons.Search,
                                    contentDescription = null,
                                    tint = BrandGreenPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = {
                                        searchQuery = it
                                        showMobileSuggestions = it.trim().length >= 2
                                    },
                                    placeholder = {
                                        Text(
                                            text = MtanavStrings.searchPlaceholder(language),
                                            fontSize = 12.sp,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = {
                                        handleSearchSubmit()
                                        mobileSheetSnap = MobileSheetSnap.HALF
                                    }),
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent
                                    )
                                )
                                if (searchQuery.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            searchQuery = ""
                                            showMobileSuggestions = false
                                            val resetMode = if (isServicesActive) SidebarMode.AllServices() else SidebarMode.AllProducts()
                                            sidebarMode = resetMode
                                            loadBusinesses(resetMode, filterState)
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = MtanavIcons.Close,
                                            contentDescription = "Clear",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Compact SW | EN toggle
                        LanguageTogglePill(
                            language = language,
                            onLanguageChange = { MtanavLocale.current = it }
                        )
                    }

                    // Compact Tanzania Region Switcher Pill right below the mobile search bar
                    Spacer(modifier = Modifier.height(6.dp))
                    RegionSwitcherPill(
                        selectedRegion = filterState.region,
                        language = language,
                        onRegionSelected = { reg -> selectRegion(reg) }
                    )

                    // Mobile live suggestions dropdown
                    if (showMobileSuggestions && searchQuery.trim().length >= 2) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceWhite,
                            shadowElevation = 8.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                if (isMobileSuggestionsLoading) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = BrandGreenPrimary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(MtanavStrings.searching(language), fontSize = 11.5.sp, color = TextSecondary)
                                    }
                                } else if (mobileSuggestions.isEmpty()) {
                                    Text(
                                        text = MtanavStrings.noSuggestions(language),
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                } else {
                                    val grouped = listOf(
                                        "PRODUCT" to MtanavStrings.groupProducts(language),
                                        "SERVICE" to MtanavStrings.groupServices(language),
                                        "BUSINESS" to MtanavStrings.groupShops(language),
                                        "CATEGORY" to MtanavStrings.groupCategories(language)
                                    )
                                    grouped.forEach { (typeKey, headerLabel) ->
                                        val maxItems = if (typeKey == "CATEGORY") 15 else 4
                                        val groupItems = mobileSuggestions.filter {
                                            it.type.equals(typeKey, ignoreCase = true) ||
                                                (typeKey == "BUSINESS" && it.type.equals("SHOP", ignoreCase = true))
                                        }.take(maxItems)
                                        if (groupItems.isNotEmpty()) {
                                            Text(
                                                text = headerLabel.uppercase(),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Black,
                                                color = BrandGreenDark,
                                                letterSpacing = 0.6.sp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(BrandGreenLight)
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                            groupItems.forEach { suggestion ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(AppBackground)
                                                        .clickable {
                                                            handleSuggestionSelected(suggestion)
                                                            mobileSheetSnap = MobileSheetSnap.PEEK
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = suggestion.name,
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = TextPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        suggestion.businessName?.let {
                                                            Text(it, fontSize = 10.5.sp, color = TextSecondary, maxLines = 1)
                                                        }
                                                    }
                                                    suggestion.price?.let { p ->
                                                        Text(
                                                            text = FormattingUtils.formatTsh(p),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = BrandGreenPrimary
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(3.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. MAP MARKER POPUP CARD (when a marker or card is selected)
                selectedBusiness?.let { biz ->
                    MapMarkerPopupCard(
                        business = biz,
                        language = language,
                        onWhatsAppClicked = { launchWhatsApp(it) },
                        onCallClicked = { launchCall(it) },
                        onViewShopClicked = { businessId ->
                            val activeProductId = (sidebarMode as? SidebarMode.ProductResults)?.productId
                            val activeServiceId = (sidebarMode as? SidebarMode.ServiceResults)?.serviceId
                            onViewShopClicked(businessId, activeProductId, activeServiceId)
                        },
                        onNavigateClicked = { target ->
                            locationNavigator.launchGoogleMapsNavigation(
                                latitude = target.latitude,
                                longitude = target.longitude,
                                businessName = target.name,
                                area = listOfNotNull(target.address.takeIf { it.isNotBlank() }, target.city.takeIf { it.isNotBlank() }).joinToString(", ")
                            )
                        },
                        onDismiss = { selectedBusiness = null },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 12.dp,
                                end = 12.dp,
                                bottom = bottomNavHeight + sheetPeekDp + 10.dp
                            )
                    )
                }

                // 4. SWIPE-UP BOTTOM SHEET (Quick Categories + Nearby Results)
                Surface(
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    color = BrandGreenDark,
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = bottomNavHeight)
                        .fillMaxWidth()
                        .height(animatedSheetHeight)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Draggable sheet handle + Products/Services toggle + Account button
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    mobileSheetSnap = when (mobileSheetSnap) {
                                        MobileSheetSnap.PEEK -> MobileSheetSnap.HALF
                                        MobileSheetSnap.HALF -> MobileSheetSnap.FULL
                                        MobileSheetSnap.FULL -> MobileSheetSnap.PEEK
                                    }
                                }
                                .pointerInput(sheetPeekDp, sheetHalfDp, sheetFullDp) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            val endHeight = (targetSheetHeight + dragOffsetDp).coerceIn(sheetPeekDp, sheetFullDp)
                                            val distPeek = kotlin.math.abs((endHeight - sheetPeekDp).value)
                                            val distHalf = kotlin.math.abs((endHeight - sheetHalfDp).value)
                                            val distFull = kotlin.math.abs((endHeight - sheetFullDp).value)
                                            mobileSheetSnap = when {
                                                distPeek <= distHalf && distPeek <= distFull -> MobileSheetSnap.PEEK
                                                distHalf <= distFull -> MobileSheetSnap.HALF
                                                else -> MobileSheetSnap.FULL
                                            }
                                            dragOffsetDp = 0.dp
                                        },
                                        onDragCancel = { dragOffsetDp = 0.dp },
                                        onVerticalDrag = { _, dragAmount ->
                                            val deltaDp = with(density) { (-dragAmount).toDp() }
                                            dragOffsetDp += deltaDp
                                        }
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(SurfaceWhite.copy(alpha = 0.4f))
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Segmented toggle: Products | Services | Public
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceWhite.copy(alpha = 0.12f),
                                    modifier = Modifier.weight(1f).height(40.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize().padding(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf(
                                            "product" to MtanavStrings.products(language),
                                            "service" to MtanavStrings.services(language),
                                            "public" to MtanavStrings.publicShort(language)
                                        ).forEach { (tabKey, label) ->
                                            val active = when (tabKey) {
                                                "service" -> isServicesActive
                                                "public" -> isPublicActive
                                                else -> !isServicesActive && !isPublicActive
                                            }
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(if (active) BrandGold else Color.Transparent)
                                                    .clickable {
                                                        val newMode = when (tabKey) {
                                                            "service" -> SidebarMode.AllServices()
                                                            "public" -> SidebarMode.AllPublicPlaces()
                                                            else -> SidebarMode.AllProducts()
                                                        }
                                                        val nextFilters = when (tabKey) {
                                                            "service" -> filterState.copy(inStockOnly = false)
                                                            "public" -> filterState.copy(inStockOnly = false, freeOnly = false)
                                                            else -> filterState.copy(freeOnly = false)
                                                        }
                                                        filterState = nextFilters
                                                        sidebarMode = newMode
                                                        searchQuery = ""
                                                        activateStreetRadiusIfNeeded(nextFilters)
                                                        loadBusinesses(newMode, nextFilters)
                                                        mobileSheetSnap = MobileSheetSnap.HALF
                                                    }
                                            ) {
                                                Text(
                                                    text = label,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (active) BrandGreenDark else SurfaceWhite,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                // Account button (shows "My Account" pill when customer is logged in)
                                val activeUser = currentUser
                                val isCustomerLoggedIn = activeUser != null &&
                                    !activeUser.roles.contains("ROLE_SUPER_ADMIN") &&
                                    !activeUser.roles.contains("ROLE_ADMIN") &&
                                    !activeUser.roles.contains("ROLE_BUSINESS_OWNER") &&
                                    !activeUser.roles.contains("ROLE_OWNER")
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isCustomerLoggedIn) BrandGold.copy(alpha = 0.16f) else SurfaceWhite.copy(alpha = 0.1f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCustomerLoggedIn) BrandGold.copy(alpha = 0.65f) else SurfaceWhite.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .then(if (isCustomerLoggedIn) Modifier else Modifier.width(40.dp))
                                        .clickable {
                                            val user = currentUser
                                            if (user == null) onAuthRequested()
                                            else if (user.roles.contains("ROLE_SUPER_ADMIN") || user.roles.contains("ROLE_ADMIN")) onOpenAdminDashboard()
                                            else if (user.roles.contains("ROLE_BUSINESS_OWNER") || user.roles.contains("ROLE_OWNER")) onOpenOwnerDashboard()
                                            else onOpenCustomerPortal()
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = if (isCustomerLoggedIn) 10.dp else 0.dp)
                                    ) {
                                        Icon(
                                            imageVector = MtanavIcons.Person,
                                            contentDescription = if (isCustomerLoggedIn) MtanavStrings.myAccount(language) else MtanavStrings.signInRegister(language),
                                            tint = BrandGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        if (isCustomerLoggedIn) {
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = MtanavStrings.myAccount(language),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandGold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Quick broad category icons row (no subtitles)
                        BroadCategoryRow(
                            categories = activeCategories,
                            selectedCategory = activeBroadCategory,
                            language = language,
                            onCategoryClick = { cat ->
                                val nextCat = if (activeBroadCategory?.id == cat.id) null else cat
                                val newMode = when {
                                    cat.entityType.equals("PUBLIC", true) || isPublicActive -> SidebarMode.AllPublicPlaces(nextCat, null, null)
                                    cat.isService -> SidebarMode.AllServices(nextCat, null, null)
                                    else -> SidebarMode.AllProducts(nextCat, null, null)
                                }
                                sidebarMode = newMode
                                searchQuery = ""
                                activateStreetRadiusIfNeeded()
                                loadBusinesses(newMode, filterState)
                                mobileSheetSnap = MobileSheetSnap.HALF
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )

                        activeBroadCategory?.let { selCat ->
                            val selectedSub = when (val m = sidebarMode) {
                                is SidebarMode.AllProducts -> m.selectedSubcategory
                                is SidebarMode.AllServices -> m.selectedSubcategory
                                is SidebarMode.AllPublicPlaces -> m.selectedSubcategory
                                else -> null
                            }
                            val selectedSt = when (val m = sidebarMode) {
                                is SidebarMode.AllProducts -> m.selectedSubtype
                                is SidebarMode.AllServices -> m.selectedSubtype
                                is SidebarMode.AllPublicPlaces -> m.selectedSubtype
                                else -> null
                            }
                            if (level2Children.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                SubCategoryPillsRow(
                                    category = selCat,
                                    selectedSubcategory = selectedSub,
                                    language = language,
                                    items = level2Children,
                                    onSubcategorySelected = { subId ->
                                        val newMode = when {
                                            selCat.entityType.equals("PUBLIC", true) || isPublicActive -> SidebarMode.AllPublicPlaces(selCat, subId, null)
                                            selCat.isService -> SidebarMode.AllServices(selCat, subId, null)
                                            else -> SidebarMode.AllProducts(selCat, subId, null)
                                        }
                                        sidebarMode = newMode
                                        activateStreetRadiusIfNeeded()
                                        loadBusinesses(newMode, filterState)
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                            if (selectedSub != null && level3Children.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                SubTypePillsRow(
                                    items = level3Children,
                                    selectedSubtype = selectedSt,
                                    language = language,
                                    onSubtypeSelected = { stId ->
                                        val newMode = when {
                                            selCat.entityType.equals("PUBLIC", true) || isPublicActive -> SidebarMode.AllPublicPlaces(selCat, selectedSub, stId)
                                            selCat.isService -> SidebarMode.AllServices(selCat, selectedSub, stId)
                                            else -> SidebarMode.AllProducts(selCat, selectedSub, stId)
                                        }
                                        sidebarMode = newMode
                                        activateStreetRadiusIfNeeded()
                                        loadBusinesses(newMode, filterState)
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Nearby header + active radius pill + Show all + count badge
                        val displayRadiusKm = if (!userExplicitDistance) activeRadiusKm else null
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = MtanavStrings.nearby(language).uppercase(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SurfaceWhite.copy(alpha = 0.65f),
                                letterSpacing = 1.sp
                            )
                            if (displayRadiusKm != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = BrandGold.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = MtanavStrings.withinKm(displayRadiusKm, language),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BrandGold,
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
                                        filterState = FilterState()
                                        searchQuery = ""
                                        val resetMode = when {
                                            isServicesActive -> SidebarMode.AllServices(null)
                                            isPublicActive -> SidebarMode.AllPublicPlaces(null)
                                            else -> SidebarMode.AllProducts(null)
                                        }
                                        sidebarMode = resetMode
                                        loadBusinesses(resetMode, FilterState())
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
                                    text = if (isLoading) "…" else filteredListings.size.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandGold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = BrandGreenPrimary,
                                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.7f)),
                                    modifier = Modifier.height(28.dp).clickable { showFilterModal = true }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 9.dp)
                                    ) {
                                        Icon(
                                            imageVector = MtanavIcons.FilterList,
                                            contentDescription = MtanavStrings.filter(language),
                                            tint = BrandGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = MtanavStrings.filter(language),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = BrandGold
                                        )
                                    }
                                }
                                FilterCountBadge(
                                    count = activeFilterCount,
                                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-5).dp)
                                )
                            }
                        }

                        // Nearby scrollable results list
                        when {
                            isLoading -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth().weight(1f)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(color = BrandGold, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(MtanavStrings.loading(language), fontSize = 12.sp, color = SurfaceWhite.copy(alpha = 0.85f))
                                    }
                                }
                            }
                            error != null -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth().weight(1f).padding(16.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(MtanavStrings.failedToLoad(language), fontSize = 12.5.sp, color = SurfaceWhite, textAlign = TextAlign.Center)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = { loadBusinesses(sidebarMode, filterState) },
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(MtanavStrings.retry(language), color = BrandGreenDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                            filteredListings.isEmpty() -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp)
                                ) {
                                    RadiusEmptyStateBox(
                                        activeRadiusKm = if (!userExplicitDistance) activeRadiusKm else null,
                                        isServices = isServicesActive,
                                        language = language,
                                        onExpandToKm = { km -> expandRadius(km) },
                                        onShowAll = {
                                            expandRadius(null)
                                        },
                                        showClearHint = isFiltered
                                    )
                                }
                            }
                            else -> {
                                LazyColumn(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                ) {
                                    if (!userExplicitDistance && activeRadiusKm != null) {
                                        item(key = "radius-expand-controls") {
                                            RadiusExpandControlsRow(
                                                activeRadiusKm = activeRadiusKm,
                                                language = language,
                                                onExpandToKm = { km -> expandRadius(km) },
                                                onShowAllInRegion = { expandRadius(null) },
                                                modifier = Modifier.padding(bottom = 2.dp)
                                            )
                                        }
                                    }
                                    items(filteredListings, key = { it.id }) { biz ->
                                        NearbyBusinessRowCard(
                                            business = biz,
                                            language = language,
                                            isSelected = selectedBusiness?.id == biz.id,
                                            distanceKm = (userLocation ?: if (activeRadiusKm != null) resolveRadiusCenter() else null)?.let { loc ->
                                                calculateDistanceKm(loc.first, loc.second, biz.latitude, biz.longitude)
                                            },
                                            onClick = {
                                                selectedBusiness = biz
                                                focusRequestTick++
                                                mobileSheetSnap = MobileSheetSnap.PEEK
                                            },
                                            onWhatsAppClicked = { launchWhatsApp(biz) },
                                            onCallClicked = { launchCall(biz) },
                                            onNavigateClicked = {
                                                locationNavigator.launchGoogleMapsNavigation(
                                                    latitude = biz.latitude,
                                                    longitude = biz.longitude,
                                                    businessName = biz.name,
                                                    area = listOfNotNull(biz.address.takeIf { it.isNotBlank() }, biz.city.takeIf { it.isNotBlank() }).joinToString(", ")
                                                )
                                            },
                                            onViewShopClicked = {
                                                val activeProductId = (sidebarMode as? SidebarMode.ProductResults)?.productId
                                                val activeServiceId = (sidebarMode as? SidebarMode.ServiceResults)?.serviceId
                                                onViewShopClicked(biz.id, activeProductId, activeServiceId)
                                            }
                                        )
                                    }
                                    if (hasMorePages) {
                                        item(key = "load-more-listings") {
                                            OutlinedButton(
                                                onClick = { loadBusinesses(sidebarMode, filterState, page = currentPage + 1, append = true) },
                                                enabled = !isLoadingMore,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.7f)),
                                                modifier = Modifier.fillMaxWidth().height(40.dp)
                                            ) {
                                                if (isLoadingMore) {
                                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = BrandGold)
                                                } else {
                                                    Text(
                                                        text = MtanavStrings.loadMore(language),
                                                        color = BrandGold,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Bold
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

                // 5. FIXED 4-TAB BOTTOM NAVIGATION BAR: Explore | Deals | Jobs | Earn
                Surface(
                    color = BrandGreenDeep,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .fillMaxWidth()
                        .height(bottomNavHeight)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        HorizontalDivider(color = BrandGold.copy(alpha = 0.35f), thickness = 1.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            BottomNavTab(
                                label = MtanavStrings.tabExplore(language),
                                icon = MtanavIcons.Explore,
                                active = true,
                                onClick = {
                                    mobileSheetSnap = if (mobileSheetSnap == MobileSheetSnap.PEEK) MobileSheetSnap.HALF else MobileSheetSnap.PEEK
                                },
                                modifier = Modifier.weight(1f)
                            )
                            BottomNavTab(
                                label = MtanavStrings.tabDeals(language),
                                icon = MtanavIcons.LocalOffer,
                                active = false,
                                onClick = onOpenPromotionsRequested,
                                modifier = Modifier.weight(1f)
                            )
                            BottomNavTab(
                                label = MtanavStrings.tabJobs(language),
                                icon = MtanavIcons.Work,
                                active = false,
                                onClick = onOpenJobsRequested,
                                modifier = Modifier.weight(1f)
                            )
                            BottomNavTab(
                                label = MtanavStrings.tabEarn(language),
                                icon = MtanavIcons.Monetization,
                                active = false,
                                onClick = onOpenEarnRequested,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

        // Collapsible Filter Modal triggered solely by the Filter icon button next to the search bar
        if (showFilterModal) {
            FilterModal(
                initialFilter = filterState,
                language = language,
                isServicesMode = isServicesFilterMode,
                onApply = { newFilters ->
                    val regionChanged = newFilters.region != filterState.region
                    filterState = newFilters
                    userExplicitDistance = newFilters.distanceKm != null
                    if (regionChanged) {
                        activeRadiusKm = null
                        val reg = TanzaniaRegions.findByName(newFilters.region)
                        cameraTarget = if (reg != null) {
                            Triple(reg.latitude, reg.longitude, reg.zoom)
                        } else {
                            Triple(TanzaniaRegions.ALL_TANZANIA_LAT, TanzaniaRegions.ALL_TANZANIA_LNG, TanzaniaRegions.ALL_TANZANIA_ZOOM)
                        }
                        cameraTargetTick++
                    }
                    showFilterModal = false
                    if (newFilters.useCurrentLocation && userLocation == null) {
                        locationNavigator.getCurrentLocation(
                            onSuccess = { lat, lng ->
                                userLocation = lat to lng
                                loadBusinesses(sidebarMode, newFilters)
                            },
                            onError = {
                                userLocation = null
                                loadBusinesses(sidebarMode, newFilters)
                            }
                        )
                    } else {
                        loadBusinesses(sidebarMode, newFilters)
                    }
                    if (!isDesktop) {
                        mobileSheetSnap = MobileSheetSnap.HALF
                    }
                },
                onClear = {
                    filterState = FilterState()
                    userExplicitDistance = false
                    activeRadiusKm = null
                    loadBusinesses(sidebarMode, FilterState())
                },
                onDismiss = { showFilterModal = false }
            )
        }
    }
}

private fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val rad = kotlin.math.PI / 180.0
    val dLat = (lat2 - lat1) * rad
    val dLon = (lon2 - lon1) * rad
    val a = kotlin.math.sin(dLat / 2.0) * kotlin.math.sin(dLat / 2.0) +
        kotlin.math.cos(lat1 * rad) * kotlin.math.cos(lat2 * rad) *
        kotlin.math.sin(dLon / 2.0) * kotlin.math.sin(dLon / 2.0)
    return r * 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1.0 - a))
}

@Composable
private fun BottomNavTab(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (active) BrandGold else SurfaceWhite.copy(alpha = 0.7f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = tint,
            maxLines = 1
        )
    }
}
