package tz.mtanav.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.FilterState
import tz.mtanav.model.MtanavStrings
import tz.mtanav.model.SortOption
import tz.mtanav.model.TanzaniaRegions
import tz.mtanav.theme.SurfaceWhite
import tz.mtanav.theme.TextSecondary

/**
 * Collapsible modal containing all advanced location, price, sort, rating, and preference filters.
 * Triggered solely by the Filter icon button next to the search bar.
 */
@Composable
fun FilterModal(
    initialFilter: FilterState,
    language: AppLanguage,
    onApply: (FilterState) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    isServicesMode: Boolean = false
) {
    var draft by remember(initialFilter) { mutableStateOf(initialFilter) }
    var neighbourhoodText by remember(initialFilter.neighbourhood) { mutableStateOf(initialFilter.neighbourhood ?: "") }
    var minPriceText by remember(initialFilter.minPrice) { mutableStateOf(initialFilter.minPrice?.toInt()?.toString() ?: "") }
    var maxPriceText by remember(initialFilter.maxPrice) { mutableStateOf(initialFilter.maxPrice?.toInt()?.toString() ?: "") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = BrandGreenDark,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 460.dp)
                .fillMaxHeight(0.86f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = MtanavStrings.filter(language),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = SurfaceWhite
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = MtanavIcons.Close,
                            contentDescription = "Close",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(color = SurfaceWhite.copy(alpha = 0.14f))

                // Scrollable Filter Body
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // 1. LOCATION & DISTANCE
                    FilterSectionCard(title = MtanavStrings.locationAndDistance(language)) {
                        FilterCheckboxRow(
                            checked = draft.useCurrentLocation,
                            label = MtanavStrings.useCurrentLocation(language),
                            onCheckedChange = { draft = draft.copy(useCurrentLocation = it) }
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Region Dropdown
                            var regionExpanded by remember { mutableStateOf(false) }
                            val regions = listOf("All Tanzania") + TanzaniaRegions.regionNames
                            Box(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth().clickable { regionExpanded = true }
                                ) {
                                    Text(
                                        text = draft.region ?: MtanavStrings.allTanzania(language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SurfaceWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = regionExpanded,
                                    onDismissRequest = { regionExpanded = false }
                                ) {
                                    regions.forEach { r ->
                                        DropdownMenuItem(
                                            text = { Text(if (r == "All Tanzania") MtanavStrings.allTanzania(language) else r, fontSize = 12.sp) },
                                            onClick = {
                                                regionExpanded = false
                                                val nextReg = if (r == "All Tanzania") null else r
                                                val validDistricts = TanzaniaRegions.districtsFor(nextReg)
                                                val nextDist = draft.district?.takeIf { it in validDistricts }
                                                draft = draft.copy(region = nextReg, district = nextDist)
                                            }
                                        )
                                    }
                                }
                            }

                            // District Dropdown
                            var districtExpanded by remember { mutableStateOf(false) }
                            val districts = remember(draft.region) {
                                listOf("All Districts") + TanzaniaRegions.districtsFor(draft.region)
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth().clickable { districtExpanded = true }
                                ) {
                                    Text(
                                        text = draft.district ?: MtanavStrings.district(language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SurfaceWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = districtExpanded,
                                    onDismissRequest = { districtExpanded = false }
                                ) {
                                    districts.forEach { d ->
                                        DropdownMenuItem(
                                            text = { Text(if (d == "All Districts") MtanavStrings.allDistricts(language) else d, fontSize = 12.sp) },
                                            onClick = {
                                                districtExpanded = false
                                                draft = draft.copy(district = if (d == "All Districts") null else d)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Neighbourhood input
                        Text(
                            text = MtanavStrings.neighbourhood(language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceWhite.copy(alpha = 0.85f)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SurfaceWhite,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = neighbourhoodText,
                                onValueChange = {
                                    neighbourhoodText = it
                                    draft = draft.copy(neighbourhood = it.ifBlank { null })
                                },
                                placeholder = { Text("Kariakoo, Sinza, Posta, Masaki...", fontSize = 12.sp, color = TextSecondary) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                )
                            )
                        }

                        // Quick neighbourhood chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            listOf("Kariakoo", "Sinza", "Posta", "Masaki", "Mwenge", "Mikocheni").forEach { n ->
                                val isSel = draft.neighbourhood?.equals(n, ignoreCase = true) == true
                                FilterChipPill(
                                    label = n,
                                    selected = isSel,
                                    onClick = {
                                        val next = if (isSel) null else n
                                        neighbourhoodText = next ?: ""
                                        draft = draft.copy(neighbourhood = next)
                                    }
                                )
                            }
                        }

                        // Distance chips
                        Text(
                            text = MtanavStrings.distance(language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceWhite.copy(alpha = 0.85f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            listOf(
                                1.0 to "1 km",
                                3.0 to "3 km",
                                5.0 to "5 km",
                                10.0 to "10 km",
                                null to MtanavStrings.anyDistance(language)
                            ).forEach { (dist, label) ->
                                FilterChipPill(
                                    label = label,
                                    selected = draft.distanceKm == dist,
                                    onClick = { draft = draft.copy(distanceKm = dist) }
                                )
                            }
                        }
                    }

                    // 2. PRICE RANGE & SORT
                    FilterSectionCard(title = MtanavStrings.priceAndSort(language)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SurfaceWhite,
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = minPriceText,
                                    onValueChange = {
                                        minPriceText = it
                                        draft = draft.copy(minPrice = it.toDoubleOrNull())
                                    },
                                    placeholder = { Text(MtanavStrings.minPrice(language), fontSize = 11.5.sp, color = TextSecondary) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent
                                    )
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SurfaceWhite,
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = maxPriceText,
                                    onValueChange = {
                                        maxPriceText = it
                                        draft = draft.copy(maxPrice = it.toDoubleOrNull())
                                    },
                                    placeholder = { Text(MtanavStrings.maxPrice(language), fontSize = 11.5.sp, color = TextSecondary) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent
                                    )
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            listOf(
                                "< 5k" to (null to 5000.0),
                                "5k - 20k" to (5000.0 to 20000.0),
                                "20k - 50k" to (20000.0 to 50000.0),
                                "50k+" to (50000.0 to null)
                            ).forEach { (label, range) ->
                                val isSel = draft.minPrice == range.first && draft.maxPrice == range.second
                                FilterChipPill(
                                    label = label,
                                    selected = isSel,
                                    onClick = {
                                        if (isSel) {
                                            minPriceText = ""
                                            maxPriceText = ""
                                            draft = draft.copy(minPrice = null, maxPrice = null)
                                        } else {
                                            minPriceText = range.first?.toInt()?.toString() ?: ""
                                            maxPriceText = range.second?.toInt()?.toString() ?: ""
                                            draft = draft.copy(minPrice = range.first, maxPrice = range.second)
                                        }
                                    }
                                )
                            }
                        }

                        Text(
                            text = MtanavStrings.sortOrder(language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceWhite.copy(alpha = 0.85f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            SortOption.entries.forEach { option ->
                                FilterChipPill(
                                    label = MtanavStrings.sortOptionLabel(option, language),
                                    selected = draft.sortOption == option,
                                    onClick = { draft = draft.copy(sortOption = option) }
                                )
                            }
                        }
                    }

                    // 3. MORE OPTIONS & RATING
                    FilterSectionCard(title = MtanavStrings.moreOptions(language)) {
                        if (!isServicesMode) {
                            FilterCheckboxRow(
                                checked = draft.inStockOnly,
                                label = MtanavStrings.inStockOnly(language),
                                onCheckedChange = { draft = draft.copy(inStockOnly = it) }
                            )
                        } else {
                            FilterCheckboxRow(
                                checked = draft.freeOnly,
                                label = MtanavStrings.freeServicesOnly(language),
                                onCheckedChange = { draft = draft.copy(freeOnly = it) }
                            )
                        }
                        FilterCheckboxRow(
                            checked = draft.verifiedOnly,
                            label = MtanavStrings.verifiedOnly(language),
                            onCheckedChange = { draft = draft.copy(verifiedOnly = it) }
                        )
                        FilterCheckboxRow(
                            checked = draft.promotionsOnly,
                            label = MtanavStrings.promotionsOnly(language),
                            onCheckedChange = { draft = draft.copy(promotionsOnly = it) }
                        )
                        FilterCheckboxRow(
                            checked = draft.tumaMkoaniOnly,
                            label = MtanavStrings.shipsNationwideFilter(language),
                            onCheckedChange = { draft = draft.copy(tumaMkoaniOnly = it) }
                        )

                        Text(
                            text = MtanavStrings.minimumRating(language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceWhite.copy(alpha = 0.85f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            listOf(
                                null to MtanavStrings.anyRating(language),
                                3.0 to "⭐ 3.0+",
                                4.0 to "⭐ 4.0+",
                                4.5 to "⭐ 4.5+"
                            ).forEach { (rating, label) ->
                                FilterChipPill(
                                    label = label,
                                    selected = draft.minRating == rating,
                                    onClick = { draft = draft.copy(minRating = rating) }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = SurfaceWhite.copy(alpha = 0.14f))

                // Sticky Clear / Apply Footer
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            draft = FilterState()
                            neighbourhoodText = ""
                            minPriceText = ""
                            maxPriceText = ""
                            onClear()
                        },
                        border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text(
                            text = MtanavStrings.clear(language),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceWhite
                        )
                    }

                    val activeCount = draft.activeFilterCount(isServicesMode)
                    Button(
                        onClick = { onApply(draft) },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.4f).height(46.dp)
                    ) {
                        Text(
                            text = if (activeCount > 0) "${MtanavStrings.apply(language)} ($activeCount)" else MtanavStrings.apply(language),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                            color = BrandGreenDark
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = title.uppercase(),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BrandGold,
                letterSpacing = 0.5.sp
            )
            content()
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) BrandGold else SurfaceWhite.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) BrandGreenDark else SurfaceWhite
        )
    }
}

@Composable
private fun FilterCheckboxRow(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = BrandGold,
                checkmarkColor = BrandGreenDark,
                uncheckedColor = SurfaceWhite.copy(alpha = 0.55f)
            ),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = SurfaceWhite,
            fontWeight = FontWeight.Medium
        )
    }
}
