package tz.mtanav.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.BroadCategory
import tz.mtanav.model.SubCategory
import tz.mtanav.model.MapBusiness
import tz.mtanav.model.MtanavStrings
import tz.mtanav.theme.SurfaceWhite
import tz.mtanav.theme.TextPrimary
import tz.mtanav.theme.TextSecondary
import tz.mtanav.util.FormattingUtils

internal val BrandGreenDark = Color(0xFF0F4C3A)
internal val BrandGreenDeep = Color(0xFF093528)
internal val BrandGreenPrimary = Color(0xFF16614B)
internal val BrandGreenLight = Color(0xFFE4F3EE)
internal val BrandGold = Color(0xFFF59E0B)
internal val BrandGoldRich = Color(0xFFD4AF37)
internal val WhatsAppGreen = Color(0xFF25D366)
internal val WhatsAppInk = Color(0xFF073B1C)

/**
 * Compact SW | EN language toggle pill for desktop header and mobile floating bar.
 */
@Composable
fun LanguageTogglePill(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = BrandGreenDark,
        border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.65f)),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(2.dp)
        ) {
            listOf(AppLanguage.SW to "SW", AppLanguage.EN to "EN").forEach { (lang, label) ->
                val isActive = language == lang
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isActive) BrandGold else Color.Transparent)
                        .clickable { onLanguageChange(lang) }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isActive) BrandGreenDark else SurfaceWhite,
                        letterSpacing = 0.4.sp
                    )
                }
            }
        }
    }
}

/**
 * Map marker popup card with direct WhatsApp & Call actions right above VIEW SHOP & NAVIGATE.
 */
@Composable
fun MapMarkerPopupCard(
    business: MapBusiness,
    language: AppLanguage,
    onWhatsAppClicked: (MapBusiness) -> Unit,
    onCallClicked: (MapBusiness) -> Unit,
    onViewShopClicked: (Long) -> Unit,
    onNavigateClicked: (MapBusiness) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, BrandGreenLight),
        modifier = modifier.fillMaxWidth().widthIn(max = 420.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row: name + verified + close
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = business.name,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandGreenDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (business.verified) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = BrandGreenLight
                            ) {
                                Text(
                                    text = MtanavStrings.verifiedBadge(language),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandGreenPrimary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (business.shipsNationwide) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFFFEF3C7)
                            ) {
                                Text(
                                    text = "📦 ${MtanavStrings.tumaMkoaniBadge(language)}",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Icon(
                        imageVector = MtanavIcons.Star,
                        contentDescription = null,
                        tint = BrandGold,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${business.rating} (${business.reviewCount}) • ${business.address}",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = MtanavIcons.Close,
                        contentDescription = "Close",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Matching item & price badge
            val itemName = business.matchingProduct ?: business.matchingService
            if (!itemName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BrandGreenLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = itemName,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandGreenPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        business.price?.let { p ->
                            if (p > 0.0) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = FormattingUtils.formatTsh(p),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandGreenDark
                                )
                            }
                        }
                    }
                }
            }

            // Prominent Direct Contact Row: Green WhatsApp + Call Icon
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { onWhatsAppClicked(business) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = WhatsAppInk
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f).height(42.dp)
                ) {
                    Icon(
                        imageVector = MtanavIcons.Chat,
                        contentDescription = null,
                        tint = WhatsAppInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = MtanavStrings.whatsapp(language),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black,
                        color = WhatsAppInk
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BrandGreenLight,
                    border = BorderStroke(1.dp, BrandGreenPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .size(width = 48.dp, height = 42.dp)
                        .clickable { onCallClicked(business) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MtanavIcons.Phone,
                            contentDescription = MtanavStrings.call(language),
                            tint = BrandGreenDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Secondary action row: VIEW SHOP & NAVIGATE
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { onViewShopClicked(business.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreenDark),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f).height(38.dp)
                ) {
                    Text(
                        text = MtanavStrings.viewShop(language),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SurfaceWhite,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = { onNavigateClicked(business) },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f).height(38.dp)
                ) {
                    Text(
                        text = MtanavStrings.navigate(language),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandGreenDark,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Compact scrollable nearby business card used in both desktop sidebar and mobile bottom sheet.
 */
@Composable
fun NearbyBusinessRowCard(
    business: MapBusiness,
    language: AppLanguage,
    isSelected: Boolean,
    onClick: () -> Unit,
    onWhatsAppClicked: () -> Unit,
    onCallClicked: () -> Unit,
    onNavigateClicked: (() -> Unit)? = null,
    onViewShopClicked: (() -> Unit)? = null,
    distanceKm: Double? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) BrandGreenPrimary.copy(alpha = 0.72f) else SurfaceWhite.copy(alpha = 0.09f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) BrandGold else SurfaceWhite.copy(alpha = 0.14f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = business.name,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SurfaceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (business.verified) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = BrandGoldRich.copy(alpha = 0.24f)
                                ) {
                                    Text(
                                        text = MtanavStrings.verifiedBadge(language),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFDE68A),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (business.shipsNationwide) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0x3314B8A6),
                                    border = BorderStroke(0.8.dp, Color(0x995EEAD4))
                                ) {
                                    Text(
                                        text = MtanavStrings.tumaMkoaniBadge(language),
                                        fontSize = 8.8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFCCFBF1),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        if (distanceKm != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            val distLabel = if (distanceKm < 1.0) {
                                "${(kotlin.math.round(distanceKm * 1000.0 / 50.0) * 50.0).toInt().coerceAtLeast(50)} m"
                            } else if (distanceKm < 10.0) {
                                val tenths = kotlin.math.round(distanceKm * 10.0).toInt()
                                "${tenths / 10}.${tenths % 10} km"
                            } else {
                                "${kotlin.math.round(distanceKm).toInt()} km"
                            }
                            Text(
                                text = distLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandGold,
                                maxLines = 1
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = MtanavIcons.Star,
                            contentDescription = null,
                            tint = BrandGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${business.rating} (${business.reviewCount}) • ${business.address}",
                            fontSize = 11.sp,
                            color = SurfaceWhite.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val itemName = business.matchingProduct ?: business.matchingService
                    if (!itemName.isNullOrBlank()) {
                        val priceText = business.price?.takeIf { it > 0.0 }?.let { " • ${FormattingUtils.formatTsh(it)}" } ?: ""
                        Text(
                            text = "$itemName$priceText",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onWhatsAppClicked,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = WhatsAppInk
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1.1f).height(36.dp)
                ) {
                    Icon(
                        imageVector = MtanavIcons.Chat,
                        contentDescription = null,
                        tint = WhatsAppInk,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = MtanavStrings.whatsapp(language),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        color = WhatsAppInk,
                        maxLines = 1
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceWhite.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(width = 40.dp, height = 36.dp)
                        .clickable(onClick = onCallClicked)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MtanavIcons.Phone,
                            contentDescription = MtanavStrings.call(language),
                            tint = SurfaceWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (onNavigateClicked != null) {
                    Button(
                        onClick = onNavigateClicked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandGold,
                            contentColor = BrandGreenDark
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(0.95f).height(36.dp)
                    ) {
                        Icon(
                            imageVector = MtanavIcons.Navigation,
                            contentDescription = null,
                            tint = BrandGreenDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = MtanavStrings.navigate(language).lowercase().replaceFirstChar { it.uppercase() },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                            color = BrandGreenDark,
                            maxLines = 1
                        )
                    }
                }
            }

            if (onViewShopClicked != null) {
                OutlinedButton(
                    onClick = onViewShopClicked,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BrandGoldRich.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SurfaceWhite.copy(alpha = 0.1f),
                        contentColor = SurfaceWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.fillMaxWidth().height(34.dp)
                ) {
                    Text(
                        text = MtanavStrings.viewShop(language),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Subtle floating pill alerting users when service pins exist outside the current zoom bounds.
 */
@Composable
fun NearbyServicesZoomPill(
    count: Int,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val label = if (language == AppLanguage.SW) {
        if (count == 1) "Huduma 1 karibu — panua ramani" else "Huduma $count karibu — panua ramani"
    } else {
        if (count == 1) "1 service nearby — zoom out" else "$count services nearby — zoom out"
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xF0093528),
        border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.75f)),
        shadowElevation = 6.dp,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(SurfaceWhite)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD97706))
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFDE68A),
                maxLines = 1
            )
        }
    }
}

/**
 * Horizontal scrollable Level-2 subcategory pill strip shown below a selected top category.
 */
@Composable
fun SubCategoryPillsRow(
    category: BroadCategory,
    selectedSubcategory: String?,
    language: AppLanguage,
    onSubcategorySelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
    items: List<SubCategory> = category.subcategories,
    showAllChip: Boolean = true
) {
    if (items.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showAllChip) {
            val isAll = selectedSubcategory.isNullOrBlank()
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isAll) BrandGoldRich else SurfaceWhite.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, if (isAll) BrandGoldRich else SurfaceWhite.copy(alpha = 0.25f)),
                modifier = Modifier.clickable { onSubcategorySelected(null) }
            ) {
                Text(
                    text = MtanavStrings.allLabel(language),
                    fontSize = 11.5.sp,
                    fontWeight = if (isAll) FontWeight.ExtraBold else FontWeight.Bold,
                    color = if (isAll) BrandGreenDark else SurfaceWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
        items.forEach { sub ->
            val active = selectedSubcategory.equals(sub.id, ignoreCase = true)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (active) BrandGoldRich else SurfaceWhite.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, if (active) BrandGoldRich else SurfaceWhite.copy(alpha = 0.25f)),
                modifier = Modifier.clickable { onSubcategorySelected(if (active && !showAllChip) null else sub.id) }
            ) {
                Text(
                    text = sub.label(language),
                    fontSize = 11.5.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold,
                    color = if (active) BrandGreenDark else SurfaceWhite,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun SubTypePillsRow(
    items: List<SubCategory>,
    selectedSubtype: String?,
    language: AppLanguage,
    onSubtypeSelected: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items.forEach { sub ->
            val active = selectedSubtype.equals(sub.id, ignoreCase = true)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (active) SurfaceWhite else SurfaceWhite.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, if (active) BrandGold else SurfaceWhite.copy(alpha = 0.2f)),
                modifier = Modifier.clickable { onSubtypeSelected(if (active) null else sub.id) }
            ) {
                Text(
                    text = sub.label(language),
                    fontSize = 10.5.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (active) BrandGreenDark else SurfaceWhite.copy(alpha = 0.9f),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Empty state with one-tap radius expansion buttons: Expand to 3 km | Expand to 5 km | Show All.
 */
@Composable
fun RadiusEmptyStateBox(
    activeRadiusKm: Int?,
    isServices: Boolean,
    language: AppLanguage,
    onExpandToKm: (Int) -> Unit,
    onShowAll: () -> Unit,
    showClearHint: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 8.dp)
    ) {
        Text(
            text = if (activeRadiusKm != null) {
                if (isServices) MtanavStrings.noServicesWithinKm(activeRadiusKm, language)
                else MtanavStrings.noShopsWithinKm(activeRadiusKm, language)
            } else {
                MtanavStrings.noResults(language)
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = SurfaceWhite,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = MtanavStrings.noResultsHint(language),
            fontSize = 11.5.sp,
            color = SurfaceWhite.copy(alpha = 0.76f),
            textAlign = TextAlign.Center
        )
        if (activeRadiusKm != null) {
            Spacer(modifier = Modifier.height(10.dp))
            RadiusExpandControlsRow(
                activeRadiusKm = activeRadiusKm,
                language = language,
                onExpandToKm = onExpandToKm,
                onShowAllInRegion = onShowAll
            )
        } else if (showClearHint) {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onShowAll,
                colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(MtanavStrings.showAllInRegion(language), color = BrandGreenDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

/**
 * One-tap radius expansion controls: Expand to 3 km | Expand to 5 km | Show All in Region.
 */
@Composable
fun RadiusExpandControlsRow(
    activeRadiusKm: Int?,
    language: AppLanguage,
    onExpandToKm: (Int) -> Unit,
    onShowAllInRegion: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeRadiusKm == null) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.horizontalScroll(rememberScrollState())
    ) {
        if (activeRadiusKm < 3) {
            ExpandRadiusPill(label = MtanavStrings.expandToKm(3, language), onClick = { onExpandToKm(3) })
        }
        if (activeRadiusKm < 5) {
            ExpandRadiusPill(label = MtanavStrings.expandToKm(5, language), onClick = { onExpandToKm(5) })
        }
        ExpandRadiusPill(label = MtanavStrings.showAllInRegion(language), onClick = onShowAllInRegion)
    }
}

@Composable
private fun ExpandRadiusPill(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = BrandGold.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.75f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = BrandGold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        )
    }
}

/**
 * 4-column broad category grid (icon + short label, no subtitles) for desktop sidebar.
 */
@Composable
fun BroadCategoryGrid(
    categories: List<BroadCategory>,
    selectedCategory: BroadCategory?,
    language: AppLanguage,
    onCategoryClick: (BroadCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        categories.chunked(4).forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowItems.forEach { cat ->
                    val isSelected = selectedCategory?.id == cat.id
                    CategoryIconTile(
                        category = cat,
                        language = language,
                        isSelected = isSelected,
                        onClick = { onCategoryClick(cat) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(4 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Horizontal scrollable quick category icons (no subtitles) for mobile bottom sheet.
 */
@Composable
fun BroadCategoryRow(
    categories: List<BroadCategory>,
    selectedCategory: BroadCategory?,
    language: AppLanguage,
    onCategoryClick: (BroadCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        categories.forEach { cat ->
            val isSelected = selectedCategory?.id == cat.id
            CategoryIconTile(
                category = cat,
                language = language,
                isSelected = isSelected,
                onClick = { onCategoryClick(cat) },
                modifier = Modifier.width(74.dp)
            )
        }
    }
}

@Composable
private fun CategoryIconTile(
    category: BroadCategory,
    language: AppLanguage,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeGold = Color(0xFFEAB308)
    val activeBrightGold = Color(0xFFFACC15)
    val softGold = Color(0xFFD4AF37)
    val lightGrey = Color(0xFFE5E7EB)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) activeGold.copy(alpha = 0.18f) else SurfaceWhite.copy(alpha = 0.07f),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isSelected) activeGold else SurfaceWhite.copy(alpha = 0.12f)
        ),
        modifier = modifier
            .heightIn(min = 72.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = MtanavIcons.categoryIcon(category.icon.ifBlank { category.id }),
                contentDescription = category.label(language),
                tint = if (isSelected) activeBrightGold else softGold,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = category.label(language),
                fontSize = 10.5.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                color = if (isSelected) activeBrightGold else lightGrey,
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 12.sp,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Subtle floating legend showing pin colors for Product Shops, Service Providers, and User GPS dot.
 */
@Composable
fun MapLegendPill(
    showUserDot: Boolean,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xD60F172A),
        border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.14f)),
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            LegendDotItem(color = Color(0xFF0F4C3A), label = MtanavStrings.legendProducts(language))
            LegendDotItem(color = Color(0xFFD97706), label = MtanavStrings.legendServices(language))
            if (showUserDot) {
                LegendDotItem(color = Color(0xFF2563EB), label = MtanavStrings.legendYou(language))
            }
        }
    }
}

@Composable
private fun LegendDotItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(SurfaceWhite)
                .padding(1.5.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = SurfaceWhite,
            maxLines = 1
        )
    }
}

/**
 * Circular badge displaying active filter count.
 */
@Composable
fun FilterCountBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    if (count > 0) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .sizeIn(minWidth = 18.dp, minHeight = 18.dp)
                .clip(CircleShape)
                .background(BrandGold)
                .padding(horizontal = 4.dp)
        ) {
            Text(
                text = count.toString(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = BrandGreenDark
            )
        }
    }
}
