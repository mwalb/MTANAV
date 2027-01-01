package tz.mtanav.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.MtanavStrings
import tz.mtanav.model.TanzaniaRegions
import tz.mtanav.theme.*

/**
 * Standardized Tanzania Region dropdown selector for forms (Business Signup & Shop Profile).
 */
@Composable
fun TanzaniaRegionFormDropdown(
    selectedRegion: String,
    onRegionSelected: (String) -> Unit,
    language: AppLanguage,
    label: String = if (language == AppLanguage.SW) "Mkoa *" else "Region *",
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val displayRegion = selectedRegion.ifBlank { "Dar es Salaam" }

    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, if (expanded) AuthPrimaryGreen else Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = MtanavIcons.LocationOn,
                            contentDescription = null,
                            tint = AuthPrimaryGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = displayRegion,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "▾",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.widthIn(min = 210.dp).heightIn(max = 320.dp)
            ) {
                TanzaniaRegions.regionNames.forEach { regionName ->
                    val isCurrent = regionName.equals(displayRegion, ignoreCase = true)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = regionName,
                                fontSize = 13.sp,
                                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isCurrent) AuthPrimaryGreen else TextPrimary
                            )
                        },
                        onClick = {
                            expanded = false
                            onRegionSelected(regionName)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Standardized Tanzania District dropdown selector scoped to the selected region.
 */
@Composable
fun TanzaniaDistrictFormDropdown(
    regionName: String,
    selectedDistrict: String,
    onDistrictSelected: (String) -> Unit,
    language: AppLanguage,
    label: String = if (language == AppLanguage.SW) "Wilaya *" else "District *",
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val districts = remember(regionName) { TanzaniaRegions.districtsFor(regionName) }
    val displayDistrict = selectedDistrict.ifBlank { districts.firstOrNull().orEmpty() }

    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, if (expanded) AuthPrimaryGreen else Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = displayDistrict.ifBlank { MtanavStrings.district(language) },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (displayDistrict.isBlank()) TextSecondary else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "▾",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.widthIn(min = 210.dp).heightIn(max = 320.dp)
            ) {
                districts.forEach { distName ->
                    val isCurrent = distName.equals(displayDistrict, ignoreCase = true)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = distName,
                                fontSize = 13.sp,
                                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isCurrent) AuthPrimaryGreen else TextPrimary
                            )
                        },
                        onClick = {
                            expanded = false
                            onDistrictSelected(distName)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Compact Region Switcher pill placed right below the top search bar in Sidebar & mobile topbar.
 */
@Composable
fun RegionSwitcherPill(
    selectedRegion: String?,
    language: AppLanguage,
    onRegionSelected: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val label = selectedRegion?.takeIf {
        it.isNotBlank() && !it.equals("All Regions", ignoreCase = true) && !it.equals("All Tanzania", ignoreCase = true)
    } ?: MtanavStrings.allTanzania(language)

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = SurfaceWhite.copy(alpha = 0.13f),
            border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable { expanded = true }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = MtanavIcons.LocationOn,
                    contentDescription = null,
                    tint = BrandGold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SurfaceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "▾",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = BrandGold
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(min = 200.dp).heightIn(max = 360.dp)
        ) {
            val isAll = selectedRegion.isNullOrBlank() ||
                selectedRegion.equals("All Tanzania", ignoreCase = true) ||
                selectedRegion.equals("All Regions", ignoreCase = true)
            DropdownMenuItem(
                text = {
                    Text(
                        text = MtanavStrings.allTanzania(language),
                        fontSize = 13.sp,
                        fontWeight = if (isAll) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isAll) AuthPrimaryGreen else TextPrimary
                    )
                },
                onClick = {
                    expanded = false
                    onRegionSelected(null)
                }
            )
            HorizontalDivider(color = Color(0xFFE5E7EB))
            TanzaniaRegions.regionNames.forEach { regionName ->
                val active = selectedRegion?.equals(regionName, ignoreCase = true) == true
                DropdownMenuItem(
                    text = {
                        Text(
                            text = regionName,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (active) AuthPrimaryGreen else TextPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onRegionSelected(regionName)
                    }
                )
            }
        }
    }
}
