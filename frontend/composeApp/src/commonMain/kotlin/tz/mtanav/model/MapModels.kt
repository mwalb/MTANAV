package tz.mtanav.model

import kotlinx.serialization.Serializable

sealed interface SidebarMode {
    data object Explore : SidebarMode
    data class AllProducts(
        val selectedCategory: BroadCategory? = null,
        val selectedSubcategory: String? = null,
        val selectedSubtype: String? = null
    ) : SidebarMode
    data class AllServices(
        val selectedCategory: BroadCategory? = null,
        val selectedSubcategory: String? = null,
        val selectedSubtype: String? = null
    ) : SidebarMode
    data class AllPublicPlaces(
        val selectedCategory: BroadCategory? = null,
        val selectedSubcategory: String? = null,
        val selectedSubtype: String? = null
    ) : SidebarMode
    data class ProductResults(
        val productId: Long,
        val productName: String,
        val icon: String = ""
    ) : SidebarMode
    data class ServiceResults(
        val serviceId: Long,
        val serviceName: String,
        val icon: String = ""
    ) : SidebarMode
    data class QueryResults(
        val query: String
    ) : SidebarMode
}

enum class SortOption(val label: String) {
    NEAREST("Nearest"),
    LOWEST_PRICE("Lowest price"),
    HIGHEST_RATING("Highest rating")
}

@Serializable
data class FilterState(
    val category: String? = null,
    val subcategory: String? = null,
    val productId: Long? = null,
    val serviceId: Long? = null,
    val useCurrentLocation: Boolean = false,
    val region: String? = null,
    val district: String? = null,
    val neighbourhood: String? = null,
    val distanceKm: Double? = null,
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val sortOption: SortOption = SortOption.NEAREST,
    val inStockOnly: Boolean = false,
    val freeOnly: Boolean = false,
    val verifiedOnly: Boolean = false,
    val promotionsOnly: Boolean = false,
    val tumaMkoaniOnly: Boolean = false,
    val minRating: Double? = null
) {
    fun activeFilterCount(isServicesMode: Boolean = false): Int {
        var count = 0
        if (!category.isNullOrBlank() || !subcategory.isNullOrBlank() || productId != null || serviceId != null) count++
        if (useCurrentLocation) count++
        if (!region.isNullOrBlank() && region != "All Regions" && region != "All Tanzania") count++
        if (!district.isNullOrBlank() && district != "All Districts") count++
        if (!neighbourhood.isNullOrBlank()) count++
        if (distanceKm != null) count++
        if (minPrice != null || maxPrice != null) count++
        if (sortOption != SortOption.NEAREST) count++
        if (!isServicesMode && inStockOnly) count++
        if (isServicesMode && freeOnly) count++
        if (verifiedOnly) count++
        if (promotionsOnly) count++
        if (tumaMkoaniOnly) count++
        if (minRating != null) count++
        return count
    }

    fun isCleanDefault(): Boolean = activeFilterCount() == 0
}

@Serializable
data class MapBusiness(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    val address: String,
    val city: String,
    val region: String? = null,
    val buildingName: String? = null,
    val shopNumber: String? = null,
    val matchingProduct: String? = null,
    val matchingService: String? = null,
    val price: Double? = null,
    val availability: String? = "IN_STOCK",
    val category: String? = null,
    val type: String = "product",
    val categories: List<String> = emptyList(),
    val imageUrl: String? = null,
    val phone: String? = null,
    val whatsapp: String? = null,
    val verified: Boolean = false,
    val verificationStatus: String = "UNVERIFIED",
    val shipsNationwide: Boolean = false,
    val description: String? = null
)

fun MapBusiness.hasValidCoordinates(): Boolean {
    return latitude in -90.0..90.0 && longitude in -180.0..180.0 && !(latitude == 0.0 && longitude == 0.0)
}

fun BusinessMapDto.toMapBusiness(): MapBusiness {
    val normalizedType = type.lowercase().let {
        when (it) {
            "service", "services" -> "service"
            "public", "public_place", "public_places" -> "public"
            "both" -> "both"
            else -> "product"
        }
    }
    return MapBusiness(
        id = id,
        name = name,
        description = description,
        latitude = latitude,
        longitude = longitude,
        rating = rating,
        reviewCount = reviewCount,
        address = address,
        city = city,
        region = region,
        buildingName = buildingName,
        shopNumber = shopNumber,
        matchingProduct = if (normalizedType == "service") null else matchingItemName,
        matchingService = if (normalizedType == "service") matchingItemName else null,
        price = startingPrice,
        category = category?.lowercase(),
        type = normalizedType,
        categories = categories.map { it.lowercase() },
        phone = phone,
        whatsapp = phone,
        verified = verified || verificationStatus.equals("VERIFIED", ignoreCase = true),
        verificationStatus = verificationStatus,
        shipsNationwide = shipsNationwide
    )
}

sealed interface MapLoadState {
    data object Loading : MapLoadState
    data object Success : MapLoadState
    data class Error(val message: String, val details: String? = null) : MapLoadState
}

data class MtanavMapState(
    val sidebarMode: SidebarMode = SidebarMode.Explore,
    val searchQuery: String = "",
    val productSearchQuery: String = "",
    val serviceSearchQuery: String = "",
    val filterState: FilterState = FilterState(),
    val businesses: List<MapBusiness> = emptyList(),
    val selectedBusiness: MapBusiness? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val mapLoadState: MapLoadState = MapLoadState.Loading
)
