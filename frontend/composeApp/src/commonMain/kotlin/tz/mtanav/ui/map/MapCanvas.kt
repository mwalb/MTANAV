package tz.mtanav.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tz.mtanav.model.MapBusiness
import tz.mtanav.model.UserDto

@Composable
expect fun MapCanvas(
    businesses: List<MapBusiness>,
    selectedBusiness: MapBusiness?,
    activeFilterTitle: String?,
    onMarkerSelected: (MapBusiness) -> Unit,
    onViewShopClicked: (Long) -> Unit,
    onNavigateClicked: (MapBusiness) -> Unit,
    onHamburgerClicked: () -> Unit = {},
    onSearchClicked: () -> Unit = {},
    onOpenProductsRequested: () -> Unit = {},
    onOpenServicesRequested: () -> Unit = {},
    onOpenPromotionsRequested: () -> Unit = {},
    onOpenJobsRequested: () -> Unit = {},
    onOpenEarnRequested: () -> Unit = {},
    onSearchSubmitted: (String) -> Unit = {},
    onAuthRequested: () -> Unit = {},
    onMapClicked: () -> Unit = {},
    isDrawerOpen: Boolean = false,
    currentUser: UserDto? = null,
    userLocation: Pair<Double, Double>? = null,
    activeListingMode: String = "all",
    focusRequestTick: Int = 0,
    cameraTarget: Triple<Double, Double, Float>? = null,
    cameraTargetTick: Int = 0,
    autoFitBusinesses: Boolean = true,
    fitBoundsTick: Int = 0,
    onLocationPermissionGranted: () -> Unit = {},
    initialFocusBusinessId: Long? = null,
    onHiddenServicesCountChanged: (Int) -> Unit = {},
    isSatellite: Boolean = false,
    modifier: Modifier = Modifier
)
