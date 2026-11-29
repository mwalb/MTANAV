package tz.mtanav.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tz.mtanav.network.MtanavRepository
import tz.mtanav.ui.map.LocationNavigator

@Composable
fun OwnerDashboardScreen(
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onBackClicked: () -> Unit,
    onOpenPublicShop: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    OwnerPortalScreen(
        repository = repository,
        locationNavigator = locationNavigator,
        initialSection = OwnerSection.Dashboard,
        onNavigateToPublicMap = onBackClicked,
        onOpenPublicShop = onOpenPublicShop,
        onLogoutClicked = onBackClicked,
        modifier = modifier
    )
}
