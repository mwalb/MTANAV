package tz.mtanav.ui.map

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.browser.document
import tz.mtanav.map.GoogleMapsWebLoader
import tz.mtanav.map.WebNativeMapController
import tz.mtanav.model.MapBusiness
import tz.mtanav.model.MapLoadState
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
    var loadState by remember { mutableStateOf<MapLoadState>(MapLoadState.Loading) }

    val authState = remember(currentUser) {
        when {
            currentUser == null -> "guest"
            currentUser.roles.contains("ROLE_SUPER_ADMIN") || currentUser.roles.contains("ROLE_ADMIN") -> "admin"
            currentUser.roles.contains("ROLE_BUSINESS_OWNER") || currentUser.roles.contains("ROLE_OWNER") -> "owner"
            else -> "customer"
        }
    }

    val mapController = remember {
        WebNativeMapController(
            containerId = "map",
            onBusinessSelected = onMarkerSelected,
            onViewShopClicked = onViewShopClicked,
            onNavigateClicked = onNavigateClicked,
            onHamburgerClicked = onHamburgerClicked,
            onSearchClicked = onSearchSubmitted,
            onProductsClicked = onOpenProductsRequested,
            onServicesClicked = onOpenServicesRequested,
            onPromotionsClicked = onOpenPromotionsRequested,
            onJobsClicked = onOpenJobsRequested,
            onEarnClicked = onOpenEarnRequested,
            onAuthClicked = onAuthRequested,
            initialAuthState = authState,
            initialFocusBusinessId = initialFocusBusinessId
        )
    }

    DisposableEffect(Unit) {
        js("""
            var composeRoot = document.getElementById("compose-root");
            var mapRoot = document.getElementById("map-root");
            if (composeRoot) composeRoot.style.display = "none";
            if (mapRoot) mapRoot.style.display = "flex";
        """)

        onDispose {
            js("""
                var composeRoot = document.getElementById("compose-root");
                var mapRoot = document.getElementById("map-root");
                if (composeRoot) composeRoot.style.display = "block";
                if (mapRoot) mapRoot.style.display = "none";
            """)
            mapController.destroy()
        }
    }

    LaunchedEffect(isDrawerOpen) {
        val composeRoot = document.getElementById("compose-root")
        if (isDrawerOpen) {
            composeRoot?.classList?.add("drawer-active")
        } else {
            composeRoot?.classList?.remove("drawer-active")
        }
        js("window.dispatchEvent(new Event('resize'))")
    }

    LaunchedEffect(Unit) {
        loadState = MapLoadState.Loading
        GoogleMapsWebLoader.load(
            onSuccess = {
                loadState = MapLoadState.Success
                mapController.initialize()
                js("window.dispatchEvent(new Event('resize'))")
            },
            onError = { message, details ->
                loadState = MapLoadState.Error(message, details)
            }
        )
    }

    LaunchedEffect(authState, loadState) {
        if (loadState is MapLoadState.Success) {
            mapController.updateAuthState(authState)
        }
    }

    LaunchedEffect(businesses, loadState) {
        val uiOwnsMarkers = js("window.mtanavUiOwnsMarkers === true") as Boolean
        if (loadState is MapLoadState.Success && !uiOwnsMarkers) {
            mapController.showBusinesses(businesses)
        }
    }

    LaunchedEffect(selectedBusiness, loadState) {
        if (loadState is MapLoadState.Success && selectedBusiness != null) {
            mapController.focusBusiness(selectedBusiness)
        }
    }

    LaunchedEffect(initialFocusBusinessId, loadState) {
        if (loadState is MapLoadState.Success && initialFocusBusinessId != null) {
            mapController.focusBusinessOnMap(initialFocusBusinessId)
        }
    }

    LaunchedEffect(isSatellite, loadState) {
        if (loadState is MapLoadState.Success) {
            mapController.setMapType(isSatellite)
        }
    }
}
