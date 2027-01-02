package tz.mtanav.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tz.mtanav.model.MapBusiness
import tz.mtanav.model.UserDto

@Composable
actual fun MapCanvas(
    businesses: List<MapBusiness>,
    selectedBusiness: MapBusiness?,
    activeFilterTitle: String?,
    onMarkerSelected: (MapBusiness) -> Unit,
    onViewShopClicked: (Long) -> Unit,
    onNavigateClicked: (MapBusiness) -> Unit,
    onHamburgerClicked: () -> Unit,
    onSearchClicked: () -> Unit,
    onOpenProductsRequested: () -> Unit,
    onOpenServicesRequested: () -> Unit,
    onOpenPromotionsRequested: () -> Unit,
    onOpenJobsRequested: () -> Unit,
    onOpenEarnRequested: () -> Unit,
    onSearchSubmitted: (String) -> Unit,
    onAuthRequested: () -> Unit,
    onMapClicked: () -> Unit,
    isDrawerOpen: Boolean,
    currentUser: UserDto?,
    userLocation: Pair<Double, Double>?,
    activeListingMode: String,
    focusRequestTick: Int,
    cameraTarget: Triple<Double, Double, Float>?,
    cameraTargetTick: Int,
    autoFitBusinesses: Boolean,
    fitBoundsTick: Int,
    onLocationPermissionGranted: () -> Unit,
    initialFocusBusinessId: Long?,
    onHiddenServicesCountChanged: (Int) -> Unit,
    isSatellite: Boolean,
    modifier: Modifier
) {
    Box(modifier = modifier.fillMaxSize())
}
