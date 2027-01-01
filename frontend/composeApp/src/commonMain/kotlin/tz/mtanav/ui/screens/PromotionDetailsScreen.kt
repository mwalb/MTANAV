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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.BusinessDto
import tz.mtanav.model.MtanavLocale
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
    val language = MtanavLocale.current
    var promo by remember { mutableStateOf<PromotionDto?>(null) }
    var shopBusiness by remember { mutableStateOf<BusinessDto?>(null) }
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
                val fetchedBiz = repository.getBusiness(fetched.businessId)
                shopBusiness = fetchedBiz
                shopPhone = fetchedBiz?.phone?.takeIf { it.isNotBlank() }
                    ?: repository.getBusinessPhone(fetched.businessId)?.takeIf { it.isNotBlank() }
                    ?: ""
            } catch (_: Exception) {
                errorMessage = "Failed to load promotion details."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(promotionId) {
        loadPromotion()
    }

    fun toggleSavePromotion(isExpired: Boolean) {
        if (isExpired) return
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
            } catch (_: Exception) { /* ignored */ }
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
                            Text("Back to Deals & Offers", color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
                val resolvedShopName = shopBusiness?.name?.takeIf { it.isNotBlank() }
                    ?: p.businessName?.takeIf { it.isNotBlank() }
                    ?: "Business"
                val shopArea = listOfNotNull(
                    shopBusiness?.address?.takeIf { it.isNotBlank() },
                    shopBusiness?.city?.takeIf { it.isNotBlank() }
                ).joinToString(", ")
                val isExpired = FormattingUtils.isPromotionExpired(p)
                val expiryDateFormatted = FormattingUtils.formatDateReadable(p.expiryDate, fallback = "No Expiry")
                val expiryUrgency = if (isExpired) null else FormattingUtils.getUrgencyTag(p.expiryDate, isDeadline = false)
                val claimMessage = if (language == AppLanguage.SW) {
                    "Habari, nimeona ofa ya \"${p.title}\" kutoka $resolvedShopName kwenye CAMPNAV. Je, bado ipo?"
                } else {
                    "Hello, I saw the offer \"${p.title}\" from $resolvedShopName on CAMPNAV. Is it still available?"
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    if (isDesktop) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(0.6f),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                PromotionInfoCard(
                                    promo = p,
                                    shopName = resolvedShopName,
                                    bannerHeightDp = 220
                                )
                            }

                            Column(
                                modifier = Modifier.weight(0.4f),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                PromotionActionsPanel(
                                    promo = p,
                                    resolvedShopName = resolvedShopName,
                                    shopArea = shopArea,
                                    shopLatitude = p.businessLatitude ?: shopBusiness?.latitude,
                                    shopLongitude = p.businessLongitude ?: shopBusiness?.longitude,
                                    shopPhone = shopPhone,
                                    expiryDateFormatted = expiryDateFormatted,
                                    expiryUrgency = expiryUrgency,
                                    isExpired = isExpired,
                                    isSavedState = isSavedState,
                                    claimMessage = claimMessage,
                                    locationNavigator = locationNavigator,
                                    onBackClicked = onBackClicked,
                                    onViewShopClicked = { onViewShopClicked(p.businessId, null, null) },
                                    onToggleSave = { toggleSavePromotion(isExpired) },
                                    onWhatsAppLead = {
                                        coroutineScope.launch { repository.trackBusinessEvent(p.businessId, "WHATSAPP_LEAD") }
                                    }
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            PromotionInfoCard(
                                promo = p,
                                shopName = resolvedShopName,
                                bannerHeightDp = 180
                            )
                            PromotionActionsPanel(
                                promo = p,
                                resolvedShopName = resolvedShopName,
                                shopArea = shopArea,
                                shopLatitude = p.businessLatitude ?: shopBusiness?.latitude,
                                shopLongitude = p.businessLongitude ?: shopBusiness?.longitude,
                                shopPhone = shopPhone,
                                expiryDateFormatted = expiryDateFormatted,
                                expiryUrgency = expiryUrgency,
                                isExpired = isExpired,
                                isSavedState = isSavedState,
                                claimMessage = claimMessage,
                                locationNavigator = locationNavigator,
                                onBackClicked = onBackClicked,
                                onViewShopClicked = { onViewShopClicked(p.businessId, null, null) },
                                onToggleSave = { toggleSavePromotion(isExpired) },
                                onWhatsAppLead = {
                                    coroutineScope.launch { repository.trackBusinessEvent(p.businessId, "WHATSAPP_LEAD") }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromotionInfoCard(
    promo: PromotionDto,
    shopName: String,
    bannerHeightDp: Int
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            AppThumbnail(
                imageUrl = promo.imageUrl,
                fallbackIcon = promo.category,
                categoryType = promo.category,
                modifier = Modifier.fillMaxWidth().height(bannerHeightDp.dp),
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
                        Text(shopName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Action)
                        Icon(MtanavIcons.CheckCircle, contentDescription = "Verified", tint = SuccessGreen, modifier = Modifier.size(16.dp))
                    }

                    if (promo.isSponsored) {
                        Surface(shape = RoundedCornerShape(4.dp), color = Accent) {
                            Text("SPONSORED", fontSize = 10.sp, fontWeight = FontWeight.Black, color = TextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(promo.title, fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextPrimary)

                Spacer(modifier = Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(6.dp), color = PrimaryLight) {
                    Text(
                        "${promo.category} • ${promo.offerType.replace("_", " ")}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                HorizontalDivider(color = Border, modifier = Modifier.padding(vertical = 16.dp))

                Text("Offer Description", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(promo.description, fontSize = 13.5.sp, color = TextPrimary, lineHeight = 20.sp)

                promo.termsAndConditions?.takeIf { it.isNotBlank() }?.let { terms ->
                    Spacer(modifier = Modifier.height(18.dp))
                    Text("Terms & Conditions", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(terms, fontSize = 13.sp, color = TextSecondary, lineHeight = 19.sp)
                }
            }
        }
    }
}

@Composable
private fun PromotionActionsPanel(
    promo: PromotionDto,
    resolvedShopName: String,
    shopArea: String,
    shopLatitude: Double?,
    shopLongitude: Double?,
    shopPhone: String,
    expiryDateFormatted: String,
    expiryUrgency: tz.mtanav.util.UrgencyTag?,
    isExpired: Boolean,
    isSavedState: Boolean,
    claimMessage: String,
    locationNavigator: LocationNavigator,
    onBackClicked: () -> Unit,
    onViewShopClicked: () -> Unit,
    onToggleSave: () -> Unit,
    onWhatsAppLead: () -> Unit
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

            Column {
                Text("PROMOTIONAL PRICE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    promo.promotionalPrice?.let { promoPrice ->
                        Text(FormattingUtils.formatTsh(promoPrice), fontSize = 24.sp, fontWeight = FontWeight.Black, color = Action)
                    }
                    promo.originalPrice?.let { origPrice ->
                        Text(FormattingUtils.formatTsh(origPrice), fontSize = 15.sp, color = TextSecondary, textDecoration = TextDecoration.LineThrough)
                    }
                }

                if (promo.discountPercentage != null && promo.discountPercentage > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(6.dp), color = PrimaryLight) {
                        Text(
                            "Save ${promo.discountPercentage}% OFF regular price",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (isExpired) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ErrorRed.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "This offer has expired and is no longer available to claim.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ErrorRed
                        )
                        Text(
                            text = "Ended on $expiryDateFormatted",
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                Column {
                    Text("OFFER VALIDITY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Valid Until: $expiryDateFormatted", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        expiryUrgency?.takeIf { it.level != UrgencyLevel.EXPIRED }?.let { tag ->
                            val (badgeBg, badgeFg) = when (tag.level) {
                                UrgencyLevel.URGENT -> Pair(Accent.copy(alpha = 0.2f), Warning)
                                UrgencyLevel.NORMAL -> Pair(PrimaryLight, PrimaryDark)
                                UrgencyLevel.EXPIRED -> Pair(PrimaryLight, PrimaryDark)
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

            HorizontalDivider(color = Border)

            Button(
                onClick = onViewShopClicked,
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("View Shop & Products / Services", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            OutlinedButton(
                onClick = {
                    locationNavigator.launchGoogleMapsNavigation(
                        latitude = shopLatitude,
                        longitude = shopLongitude,
                        businessName = resolvedShopName,
                        area = shopArea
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

            if (isExpired) {
                OutlinedButton(
                    onClick = onBackClicked,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Back to Deals & Offers", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                }
            } else {
                Button(
                    onClick = onToggleSave,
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
                            onWhatsAppLead()
                            locationNavigator.openWhatsApp(
                                phoneNumber = shopPhone,
                                message = claimMessage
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
                        Icon(MtanavIcons.Chat, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                        Text("Claim / Chat on WhatsApp", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SuccessGreen)
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (shopPhone.isNotBlank()) {
                            locationNavigator.openPhoneCall(shopPhone)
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
                        Icon(MtanavIcons.Phone, contentDescription = null, tint = PrimaryDark, modifier = Modifier.size(16.dp))
                        Text("Call Shop", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrimaryDark)
                    }
                }
            }
        }
    }
}
