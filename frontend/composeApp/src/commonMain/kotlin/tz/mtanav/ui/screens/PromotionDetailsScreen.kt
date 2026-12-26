package tz.mtanav.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tz.mtanav.model.PromotionDto
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
import tz.mtanav.ui.components.AppThumbnail
import tz.mtanav.ui.components.MtanavIcons
import tz.mtanav.ui.map.LocationNavigator
import tz.mtanav.util.FormattingUtils
import tz.mtanav.util.UrgencyLevel

@Composable
fun PromotionDetailsScreen(
    promotionId: Long,
    repository: MtanavRepository,
    locationNavigator: LocationNavigator,
    onBackClicked: () -> Unit,
    onViewShopClicked: (businessId: Long, productId: Long?, serviceId: Long?) -> Unit,
    onAuthRequested: () -> Unit,
    modifier: Modifier = Modifier
) {
    var promo by remember { mutableStateOf<PromotionDto?>(null) }
    var shopPhone by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSavedState by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    fun loadPromotion() {
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val fetched = repository.getPromotionDetails(promotionId)
                promo = fetched
                isSavedState = fetched.isSaved
                shopPhone = repository.getBusiness(fetched.businessId)?.phone?.takeIf { it.isNotBlank() }
                    ?: repository.getBusinessPhone(fetched.businessId)?.takeIf { it.isNotBlank() }
                    ?: ""
            } catch (e: Exception) {
                errorMessage = "Failed to load promotion details."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(promotionId) {
        loadPromotion()
    }

    fun toggleSavePromotion() {
        if (repository.currentUser == null) {
            onAuthRequested()
            return
        }
        coroutineScope.launch {
            try {
                if (isSavedState) {
                    repository.unsavePromotion(promotionId)
                    isSavedState = false
                } else {
                    repository.savePromotion(promotionId)
                    isSavedState = true
                }
            } catch (e: Exception) { /* ignored */ }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        val isDesktop = maxWidth >= 1024.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // TOP APP BAR
            Surface(color = Primary, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    TextButton(onClick = onBackClicked) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(MtanavIcons.ArrowBack, contentDescription = "Back", tint = Accent, modifier = Modifier.size(16.dp))
                            Text("Back to Promotions", color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("OFFER DETAILS", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Surface, modifier = Modifier.weight(1f))
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Primary)
                }
            } else if (errorMessage != null) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(errorMessage ?: "", color = ErrorRed, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { loadPromotion() }, colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
                            Text("Retry")
                        }
                    }
                }
            } else promo?.let { p ->
                val expiryDateFormatted = FormattingUtils.formatDateReadable(p.expiryDate, fallback = "No Expiry")
                val expiryUrgency = FormattingUtils.getUrgencyTag(p.expiryDate, isDeadline = false)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    if (isDesktop) {
                        // DESKTOP TWO-COLUMN SPLIT (Left 60%, Right 40%)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // LEFT COLUMN (60%): BANNER IMAGE & OFFER DETAILS
                            Column(
                                modifier = Modifier.weight(0.6f),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        // BANNER THUMBNAIL
                                        AppThumbnail(
                                            imageUrl = p.imageUrl,
                                            fallbackIcon = p.category,
                                            categoryType = p.category,
                                            modifier = Modifier.fillMaxWidth().height(220.dp),
                                            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                                        )

                                        Column(modifier = Modifier.padding(20.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(p.businessName ?: "Verified Business", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Action)
                                                    Icon(MtanavIcons.CheckCircle, contentDescription = "Verified", tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                                }

                                                if (p.isSponsored) {
                                                    Surface(shape = RoundedCornerShape(4.dp), color = Accent) {
                                                        Text("SPONSORED", fontSize = 10.sp, fontWeight = FontWeight.Black, color = TextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(p.title, fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextPrimary)

                                            HorizontalDivider(color = Border, modifier = Modifier.padding(vertical = 16.dp))

                                            Text("Offer Description", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(p.description, fontSize = 13.sp, color = TextPrimary, lineHeight = 20.sp)

                                            p.termsAndConditions?.let { terms ->
                                                Spacer(modifier = Modifier.height(16.dp))
                                                Text("Terms & Conditions", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(terms, fontSize = 13.sp, color = TextSecondary, lineHeight = 20.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            // RIGHT COLUMN (40%): PRICING SUMMARY & ACTIONS CARD
                            Column(
                                modifier = Modifier.weight(0.4f),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Text("Price & Discount Summary", fontSize = 16.sp, fontWeight = FontWeight.Black, color = TextPrimary)

                                        HorizontalDivider(color = Border)

                                        // PRICING DISPLAY
                                        Column {
                                            Text("PROMOTIONAL PRICE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                p.promotionalPrice?.let { promoPrice ->
                                                    Text(FormattingUtils.formatTsh(promoPrice), fontSize = 24.sp, fontWeight = FontWeight.Black, color = Action)
                                                }
                                                p.originalPrice?.let { origPrice ->
                                                    Text(FormattingUtils.formatTsh(origPrice), fontSize = 15.sp, color = TextSecondary, textDecoration = TextDecoration.LineThrough)
                                                }
                                            }

                                            if (p.discountPercentage != null && p.discountPercentage > 0) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Surface(shape = RoundedCornerShape(6.dp), color = PrimaryLight) {
                                                    Text("Save ${p.discountPercentage}% OFF regular price", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryDark, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                                }
                                            }
                                        }

                                        // EXPIRY DATE & STATUS
                                        Column {
                                            Text("OFFER VALIDITY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text("Valid Until: $expiryDateFormatted", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                                expiryUrgency?.let { tag ->
                                                    val (badgeBg, badgeFg) = when (tag.level) {
                                                        UrgencyLevel.EXPIRED -> Pair(ErrorRed.copy(alpha = 0.15f), ErrorRed)
                                                        UrgencyLevel.URGENT -> Pair(Accent.copy(alpha = 0.2f), Warning)
                                                        UrgencyLevel.NORMAL -> Pair(PrimaryLight, PrimaryDark)
                                                    }
                                                    Surface(shape = RoundedCornerShape(4.dp), color = badgeBg) {
                                                        Text(
                                                            text = tag.label,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = badgeFg,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = Border)

                                        // ACTION BUTTONS
                                        Button(
                                            onClick = { onViewShopClicked(p.businessId, p.productId, p.serviceId) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Primary),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                        ) {
                                            Text("View Shop & Products / Services", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }

                                        if (p.businessLatitude != null && p.businessLongitude != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    locationNavigator.launchGoogleMapsNavigation(
                                                        latitude = p.businessLatitude,
                                                        longitude = p.businessLongitude,
                                                        businessName = p.businessName ?: "Business"
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth().height(46.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(MtanavIcons.Navigation, contentDescription = null, tint = Primary, modifier = Modifier.size(16.dp))
                                                    Text("Navigate to Shop", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Primary)
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = { toggleSavePromotion() },
                                            colors = ButtonDefaults.buttonColors(containerColor = if (isSavedState) Accent else Action),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isSavedState) MtanavIcons.Bookmark else MtanavIcons.BookmarkBorder,
                                                    contentDescription = null,
                                                    tint = if (isSavedState) TextPrimary else Surface,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    if (isSavedState) "Saved to My Offers" else "Save Offer to My Offers",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = if (isSavedState) TextPrimary else Surface
                                                )
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                if (shopPhone.isNotBlank()) {
                                                    locationNavigator.openWhatsApp(
                                                        phoneNumber = shopPhone,
                                                        message = "Hello, I want to claim or inquire about your offer: ${p.title} (ID: ${p.id})"
                                                    )
                                                }
                                            },
                                            enabled = shopPhone.isNotBlank(),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(MtanavIcons.Phone, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                                Text("Claim / Chat on WhatsApp", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SuccessGreen)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // MOBILE SINGLE COLUMN LAYOUT (<1024px)
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    AppThumbnail(
                                        imageUrl = p.imageUrl,
                                        fallbackIcon = p.category,
                                        categoryType = p.category,
                                        modifier = Modifier.fillMaxWidth().height(180.dp),
                                        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                                    )

                                    Column(modifier = Modifier.padding(20.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(p.businessName ?: "Verified Business", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Action)
                                                Icon(MtanavIcons.CheckCircle, contentDescription = "Verified", tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                            }

                                            if (p.isSponsored) {
                                                Surface(shape = RoundedCornerShape(4.dp), color = Accent) {
                                                    Text("SPONSORED", fontSize = 10.sp, fontWeight = FontWeight.Black, color = TextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(p.title, fontSize = 20.sp, fontWeight = FontWeight.Black, color = TextPrimary)

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // PRICING SUMMARY WITH COMMAS FORMATTING
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            p.promotionalPrice?.let { promoPrice ->
                                                Text(FormattingUtils.formatTsh(promoPrice), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Action)
                                            }
                                            p.originalPrice?.let { origPrice ->
                                                Text(FormattingUtils.formatTsh(origPrice), fontSize = 15.sp, color = TextSecondary, textDecoration = TextDecoration.LineThrough)
                                            }
                                            if (p.discountPercentage != null && p.discountPercentage > 0) {
                                                Surface(shape = RoundedCornerShape(6.dp), color = PrimaryLight) {
                                                    Text("Save ${p.discountPercentage}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryDark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = Border, modifier = Modifier.padding(vertical = 16.dp))

                                        Text("Offer Description", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(p.description, fontSize = 13.sp, color = TextPrimary)

                                        p.termsAndConditions?.let { terms ->
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text("Terms & Conditions", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(terms, fontSize = 13.sp, color = TextSecondary)
                                        }

                                        Spacer(modifier = Modifier.height(16.dp))

                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Offer Status: ${p.status}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text("Valid Until: $expiryDateFormatted", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                                expiryUrgency?.let { tag ->
                                                    val (badgeBg, badgeFg) = when (tag.level) {
                                                        UrgencyLevel.EXPIRED -> Pair(ErrorRed.copy(alpha = 0.15f), ErrorRed)
                                                        UrgencyLevel.URGENT -> Pair(Accent.copy(alpha = 0.2f), Warning)
                                                        UrgencyLevel.NORMAL -> Pair(PrimaryLight, PrimaryDark)
                                                    }
                                                    Surface(shape = RoundedCornerShape(4.dp), color = badgeBg) {
                                                        Text(
                                                            text = tag.label,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = badgeFg,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // ACTIONS CARD
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("Promotional Actions", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

                                        Button(
                                            onClick = { onViewShopClicked(p.businessId, p.productId, p.serviceId) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Primary),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(44.dp)
                                        ) {
                                            Text("View Shop & Products / Services", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }

                                        if (p.businessLatitude != null && p.businessLongitude != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    locationNavigator.launchGoogleMapsNavigation(
                                                        latitude = p.businessLatitude,
                                                        longitude = p.businessLongitude,
                                                        businessName = p.businessName ?: "Business"
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth().height(44.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(MtanavIcons.Navigation, contentDescription = null, tint = Primary, modifier = Modifier.size(16.dp))
                                                    Text("Navigate to Shop", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Primary)
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = { toggleSavePromotion() },
                                            colors = ButtonDefaults.buttonColors(containerColor = if (isSavedState) Accent else Action),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(44.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isSavedState) MtanavIcons.Bookmark else MtanavIcons.BookmarkBorder,
                                                    contentDescription = null,
                                                    tint = if (isSavedState) TextPrimary else Surface,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    if (isSavedState) "Saved to My Offers" else "Save Offer to My Offers",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = if (isSavedState) TextPrimary else Surface
                                                )
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                if (shopPhone.isNotBlank()) {
                                                    locationNavigator.openWhatsApp(
                                                        phoneNumber = shopPhone,
                                                        message = "Hello, I want to claim or inquire about your offer: ${p.title} (ID: ${p.id})"
                                                    )
                                                }
                                            },
                                            enabled = shopPhone.isNotBlank(),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(44.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(MtanavIcons.Phone, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                                Text("Claim / Chat on WhatsApp", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SuccessGreen)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
