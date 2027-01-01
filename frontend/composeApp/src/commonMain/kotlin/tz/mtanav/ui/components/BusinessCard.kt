package tz.mtanav.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tz.mtanav.model.BusinessMapDto
import tz.mtanav.model.MtanavLocale
import tz.mtanav.model.MtanavStrings
import tz.mtanav.theme.*

@Composable
fun BusinessCard(
    business: BusinessMapDto,
    onViewShopClicked: (Long) -> Unit,
    onNavigateClicked: (BusinessMapDto) -> Unit,
    onWhatsAppClicked: ((BusinessMapDto) -> Unit)? = null,
    onCallClicked: ((BusinessMapDto) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = business.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "📍 ${business.address}, ${business.city}",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    if (!business.buildingName.isNullOrEmpty()) {
                        Text(
                            text = "🏢 ${business.buildingName} ${business.shopNumber?.let { "- Shop $it" } ?: ""}",
                            fontSize = 12.sp,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (business.shipsNationwide) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFE4F3EE)
                        ) {
                            Text(
                                text = "📦 ${MtanavStrings.tumaMkoaniBadge(language)}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandGreenDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = HighlightGold.copy(alpha = 0.2f),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "⭐", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${business.rating} (${business.reviewCount})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            business.matchingItemName?.let { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppBackground)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Found matching item:",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDeepBlue
                    )
                    business.startingPrice?.let { price ->
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "From TSh ${price.toInt()}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ActionTeal
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (onWhatsAppClicked != null || onCallClicked != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onWhatsAppClicked != null) {
                        Button(
                            onClick = { onWhatsAppClicked(business) },
                            modifier = Modifier.weight(1f).height(42.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
                                contentColor = WhatsAppInk
                            ),
                            shape = RoundedCornerShape(8.dp)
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
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = WhatsAppInk
                            )
                        }
                    }
                    if (onCallClicked != null) {
                        OutlinedButton(
                            onClick = { onCallClicked(business) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(width = 48.dp, height = 42.dp)
                        ) {
                            Icon(
                                imageVector = MtanavIcons.Phone,
                                contentDescription = MtanavStrings.call(language),
                                tint = BrandGreenDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onViewShopClicked(business.id) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = MtanavStrings.viewShop(language),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = { onNavigateClicked(business) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = MtanavStrings.navigate(language),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BrandGreenDark
                    )
                }
            }
        }
    }
}
