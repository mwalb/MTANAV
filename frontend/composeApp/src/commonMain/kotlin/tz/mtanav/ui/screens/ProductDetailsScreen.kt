package tz.mtanav.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.BusinessDto
import tz.mtanav.model.BusinessProductDto
import tz.mtanav.model.CartItem
import tz.mtanav.model.MtanavLocale
import tz.mtanav.model.MtanavStrings
import tz.mtanav.model.ProductSpecDto
import tz.mtanav.model.ProductVariantDto
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.*
import tz.mtanav.ui.components.AppImage
import tz.mtanav.ui.components.MtanavIcons
import tz.mtanav.ui.map.LocationNavigator
import tz.mtanav.util.FormattingUtils
import tz.mtanav.util.ProductSpecsHelper
import kotlin.math.round

@Composable
fun ProductDetailsScreen(
    product: BusinessProductDto,
    locationNavigator: LocationNavigator,
    onBackClicked: () -> Unit,
    onAddToCartClicked: (CartItem) -> Unit,
    onMessageShopClicked: (Long, String) -> Unit = { _, _ -> },
    repository: MtanavRepository? = null,
    modifier: Modifier = Modifier
) {
    val language = MtanavLocale.current
    val coroutineScope = rememberCoroutineScope()
    val enrichedProduct = remember(product) { ProductSpecsHelper.enrichProductForDisplay(product) }
    val specRows = remember(enrichedProduct, language) { ProductSpecsHelper.fullSpecRows(enrichedProduct, language) }
    var business by remember { mutableStateOf<BusinessDto?>(null) }
    var resolvedPhone by remember { mutableStateOf("") }

    val retailBasePrice = remember(enrichedProduct) {
        enrichedProduct.salePrice?.takeIf { it > 0.0 && it < enrichedProduct.price } ?: enrichedProduct.price
    }
    val displayVariants = remember(product) {
        if (product.variants.isNotEmpty()) {
            product.variants
        } else {
            listOf(
                ProductVariantDto(
                    id = 101,
                    name = "Single Piece (Retail)",
                    price = retailBasePrice,
                    quantity = 1,
                    unit = "pc",
                    availableQuantity = product.availableQuantity.coerceAtLeast(1)
                ),
                ProductVariantDto(
                    id = 102,
                    name = "12-Piece Wholesale Pack",
                    price = round(retailBasePrice * 10),
                    quantity = 12,
                    unit = "pcs",
                    availableQuantity = 20
                ),
                ProductVariantDto(
                    id = 103,
                    name = "50-Piece Wholesale Carton",
                    price = round(retailBasePrice * 38),
                    quantity = 50,
                    unit = "pcs",
                    availableQuantity = 10
                )
            )
        }
    }

    var selectedVariant by remember(product.id) { mutableStateOf(displayVariants.first()) }
    var quantity by remember(product.id) { mutableStateOf(1) }

    LaunchedEffect(product.businessId, repository) {
        if (repository != null) {
            val fetchedBiz = repository.getBusiness(product.businessId)
            business = fetchedBiz
            resolvedPhone = fetchedBiz?.phone?.takeIf { it.isNotBlank() }
                ?: repository.getBusinessPhone(product.businessId).orEmpty()
            repository.trackBusinessEvent(product.businessId, "VIEW")
        }
    }

    val resolvedShopName = business?.name?.takeIf { it.isNotBlank() } ?: product.businessName
    val shopArea = listOfNotNull(
        business?.address?.takeIf { it.isNotBlank() },
        business?.city?.takeIf { it.isNotBlank() }
    ).joinToString(", ")
    val isVerified = business?.verificationStatus == "VERIFIED"

    // Both top header price and right-hand summary box strictly follow selectedVariant
    val currentPrice = selectedVariant.price
    val totalAmount = currentPrice * quantity

    val iconKey = when {
        product.productName.contains("Charger", ignoreCase = true) -> "phone"
        product.productName.contains("Phone", ignoreCase = true) -> "phone"
        product.productName.contains("Rice", ignoreCase = true) -> "food"
        product.productName.contains("Spoon", ignoreCase = true) -> "food"
        product.productName.contains("Shoe", ignoreCase = true) -> "shop"
        else -> "product"
    }

    val buildWhatsAppMessage: () -> String = {
        val variantLabel = if (selectedVariant.name.isNotBlank()) " (${selectedVariant.name})" else ""
        if (language == AppLanguage.SW) {
            if (product.isNegotiable) {
                "Habari, nimeona ${product.productName}$variantLabel kutoka $resolvedShopName kwenye CAMPNAV (Bei: ${FormattingUtils.formatTsh(totalAmount)}). Je, bado ipo? Naweza kutoa ofa?"
            } else {
                "Habari, nimeona $quantity x ${product.productName}$variantLabel kutoka $resolvedShopName kwenye CAMPNAV (Jumla: ${FormattingUtils.formatTsh(totalAmount)}). Je, bado ipo?"
            }
        } else {
            if (product.isNegotiable) {
                "Hello $resolvedShopName, I saw ${product.productName}$variantLabel on CAMPNAV (Listed: ${FormattingUtils.formatTsh(totalAmount)}). Is it still available? I would like to make an offer."
            } else {
                "Hello $resolvedShopName, I saw $quantity x ${product.productName}$variantLabel on CAMPNAV (Total: ${FormattingUtils.formatTsh(totalAmount)}). Is it still available?"
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1100.dp)
        ) {
            // TOP HEADER BAR
            Surface(
                color = PrimaryDark,
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClicked, modifier = Modifier.size(36.dp)) {
                        Icon(MtanavIcons.ArrowBack, contentDescription = "Back", tint = SurfaceWhite)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        if (language == AppLanguage.SW) "Maelezo ya Bidhaa" else "Product Details",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SurfaceWhite,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // RESPONSIVE CONTENT AREA
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val isDesktop = maxWidth >= 1024.dp

                if (isDesktop) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        // LEFT COLUMN (65%): Product Info, Variants, Direct Merchant Actions
                        Column(
                            modifier = Modifier
                                .weight(0.65f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ProductMainCard(
                                product = enrichedProduct,
                                shopName = resolvedShopName,
                                iconKey = iconKey,
                                currentPrice = currentPrice,
                                selectedVariant = selectedVariant,
                                isVerified = isVerified
                            )

                            if (specRows.isNotEmpty()) {
                                ProductSpecificationsCard(
                                    specs = specRows,
                                    language = language
                                )
                            }

                            VariantsSelectorCard(
                                displayVariants = displayVariants,
                                selectedVariant = selectedVariant,
                                onVariantSelected = { selectedVariant = it }
                            )

                            DirectMerchantActionsCard(
                                product = product,
                                shopName = resolvedShopName,
                                shopPhone = resolvedPhone,
                                shopLat = business?.latitude,
                                shopLng = business?.longitude,
                                shopArea = shopArea,
                                message = buildWhatsAppMessage(),
                                locationNavigator = locationNavigator,
                                onWhatsAppLead = {
                                    if (repository != null) {
                                        coroutineScope.launch { repository.trackBusinessEvent(product.businessId, "WHATSAPP_LEAD") }
                                    }
                                },
                                onMessageShopClicked = onMessageShopClicked
                            )
                        }

                        // RIGHT COLUMN (35%): Dedicated Order & Purchase Card
                        Column(
                            modifier = Modifier
                                .weight(0.35f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            OrderPurchaseCard(
                                currentPrice = currentPrice,
                                quantity = quantity,
                                totalAmount = totalAmount,
                                isNegotiable = product.isNegotiable,
                                shopPhone = resolvedPhone,
                                language = language,
                                onQuantityChange = { quantity = it },
                                onMakeOfferClick = {
                                    if (resolvedPhone.isNotBlank()) {
                                        if (repository != null) {
                                            coroutineScope.launch { repository.trackBusinessEvent(product.businessId, "WHATSAPP_LEAD") }
                                        }
                                        locationNavigator.openWhatsApp(resolvedPhone, buildWhatsAppMessage())
                                    }
                                },
                                onAddToCartClicked = {
                                    val cartItem = CartItem(
                                        businessProductId = product.id,
                                        businessId = product.businessId,
                                        businessName = resolvedShopName,
                                        productName = product.productName,
                                        variantId = selectedVariant.id,
                                        variantName = selectedVariant.name,
                                        unitPrice = currentPrice,
                                        quantity = quantity
                                    )
                                    onAddToCartClicked(cartItem)
                                }
                            )
                        }
                    }
                } else {
                    // MOBILE & TABLET LAYOUT (< 1024px)
                    Column(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    ProductMainCard(
                                        product = enrichedProduct,
                                        shopName = resolvedShopName,
                                        iconKey = iconKey,
                                        currentPrice = currentPrice,
                                        selectedVariant = selectedVariant,
                                        isVerified = isVerified
                                    )

                                    if (specRows.isNotEmpty()) {
                                        ProductSpecificationsCard(
                                            specs = specRows,
                                            language = language
                                        )
                                    }

                                    VariantsSelectorCard(
                                        displayVariants = displayVariants,
                                        selectedVariant = selectedVariant,
                                        onVariantSelected = { selectedVariant = it }
                                    )

                                    DirectMerchantActionsCard(
                                        product = product,
                                        shopName = resolvedShopName,
                                        shopPhone = resolvedPhone,
                                        shopLat = business?.latitude,
                                        shopLng = business?.longitude,
                                        shopArea = shopArea,
                                        message = buildWhatsAppMessage(),
                                        locationNavigator = locationNavigator,
                                        onWhatsAppLead = {
                                            if (repository != null) {
                                                coroutineScope.launch { repository.trackBusinessEvent(product.businessId, "WHATSAPP_LEAD") }
                                            }
                                        },
                                        onMessageShopClicked = onMessageShopClicked
                                    )
                                }
                            }
                        }

                        // STICKY BOTTOM ACTION BAR FOR MOBILE
                        Surface(
                            color = Surface,
                            shadowElevation = 16.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(PrimaryLight, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    IconButton(
                                        onClick = { if (quantity > 1) quantity-- },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Text("-", color = PrimaryDark, fontWeight = FontWeight.Black, fontSize = 18.sp)
                                    }

                                    Text(
                                        text = "$quantity",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    )

                                    IconButton(
                                        onClick = { quantity++ },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Text("+", color = PrimaryDark, fontWeight = FontWeight.Black, fontSize = 18.sp)
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Total", fontSize = 10.5.sp, color = TextSecondary)
                                        Text(
                                            text = FormattingUtils.formatTsh(totalAmount),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Action
                                        )
                                    }

                                    if (product.isNegotiable) {
                                        Button(
                                            onClick = {
                                                if (resolvedPhone.isNotBlank()) {
                                                    if (repository != null) {
                                                        coroutineScope.launch { repository.trackBusinessEvent(product.businessId, "WHATSAPP_LEAD") }
                                                    }
                                                    locationNavigator.openWhatsApp(resolvedPhone, buildWhatsAppMessage())
                                                }
                                            },
                                            enabled = resolvedPhone.isNotBlank(),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = MtanavIcons.Chat,
                                                    contentDescription = null,
                                                    tint = SurfaceWhite,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = MtanavStrings.makeOfferWhatsApp(language),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp,
                                                    color = SurfaceWhite
                                                )
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                val cartItem = CartItem(
                                                    businessProductId = product.id,
                                                    businessId = product.businessId,
                                                    businessName = resolvedShopName,
                                                    productName = product.productName,
                                                    variantId = selectedVariant.id,
                                                    variantName = selectedVariant.name,
                                                    unitPrice = currentPrice,
                                                    quantity = quantity
                                                )
                                                onAddToCartClicked(cartItem)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Primary),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = MtanavIcons.ShoppingCart,
                                                    contentDescription = null,
                                                    tint = SurfaceWhite,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(MtanavStrings.orderNow(language), fontWeight = FontWeight.Bold, fontSize = 12.sp)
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

@Composable
private fun ProductMainCard(
    product: BusinessProductDto,
    shopName: String,
    iconKey: String,
    currentPrice: Double,
    selectedVariant: ProductVariantDto,
    isVerified: Boolean = false
) {
    val primaryImageUrl = product.imageUrl?.takeIf { it.isNotBlank() }
        ?: product.imageUrls.firstOrNull { it.isNotBlank() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            if (primaryImageUrl != null) {
                AppImage(
                    imageUrl = primaryImageUrl,
                    fallbackIcon = iconKey,
                    categoryType = "PRODUCT",
                    contentDescription = product.productName,
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    shape = RoundedCornerShape(14.dp)
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PrimaryLight,
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MtanavIcons.getVectorForCategoryOrEmoji(iconKey),
                            contentDescription = product.productName,
                            tint = PrimaryDark,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(product.productName, fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextPrimary)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Text("Sold by $shopName", fontSize = 13.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                if (isVerified) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(shape = RoundedCornerShape(4.dp), color = Action) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(MtanavIcons.CheckCircle, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(11.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(MtanavStrings.verifiedBadge(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                        }
                    }
                }
                if (product.isNegotiable) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(shape = RoundedCornerShape(4.dp), color = HighlightGold.copy(alpha = 0.22f)) {
                        Text(
                            text = "Negotiable (Maelewano)",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Warning,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            product.productDescription?.let { desc ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(desc, fontSize = 13.sp, color = TextSecondary)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = FormattingUtils.formatTsh(currentPrice),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = Action
                )
                val showOriginalStrikethrough = selectedVariant.quantity == 1 &&
                    product.salePrice != null &&
                    product.salePrice < product.price &&
                    currentPrice == product.salePrice
                if (showOriginalStrikethrough) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = FormattingUtils.formatTsh(product.price),
                        fontSize = 14.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.LineThrough
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductSpecificationsCard(
    specs: List<ProductSpecDto>,
    language: AppLanguage
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .background(BrandGold, RoundedCornerShape(2.dp))
                )
                Text(
                    text = if (language == AppLanguage.SW) {
                        "Maelezo ya Bidhaa (Specifications)"
                    } else {
                        "Specifications (Maelezo ya Bidhaa)"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = AuthPrimaryGreen
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Border, RoundedCornerShape(10.dp))
            ) {
                specs.forEachIndexed { index, spec ->
                    val rowBg = if (index % 2 == 0) Color(0xFFF9FAFB) else SurfaceWhite
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = spec.key,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            modifier = Modifier.weight(0.38f)
                        )
                        Text(
                            text = spec.value,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(0.62f)
                        )
                    }
                    if (index < specs.lastIndex) {
                        HorizontalDivider(color = Border.copy(alpha = 0.7f), thickness = 0.8.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun VariantsSelectorCard(
    displayVariants: List<ProductVariantDto>,
    selectedVariant: ProductVariantDto,
    onVariantSelected: (ProductVariantDto) -> Unit
) {
    Column {
        Text(
            text = "AVAILABLE VARIANTS & WHOLESALE BULK PACKS (${displayVariants.size})",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            color = TextSecondary,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        displayVariants.forEach { variant ->
            val isSelected = selectedVariant.id == variant.id
            val borderColor = if (isSelected) Action else Border
            val bgColor = if (isSelected) PrimaryLight else Surface
            val qty = if (variant.quantity > 0) variant.quantity else 1
            val roundedUnitPrice = round(variant.price / qty)
            val isBulk = qty > 1
            val rawUnit = if (variant.unit.isNotBlank()) variant.unit.trim() else "pcs"
            val singularUnit = when (rawUnit.lowercase()) {
                "pcs", "pieces", "piece" -> "pc"
                "pairs" -> "pair"
                "bags" -> "bag"
                "boxes" -> "box"
                "packs" -> "pack"
                "bottles" -> "bottle"
                else -> rawUnit
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
                    .clickable { onVariantSelected(variant) },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = bgColor)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onVariantSelected(variant) },
                            colors = RadioButtonDefaults.colors(selectedColor = Action)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = variant.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                                if (isBulk) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Action.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "WHOLESALE",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Action,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Unit breakdown: ${FormattingUtils.formatTsh(roundedUnitPrice)}/$singularUnit • In stock: ${variant.availableQuantity} $rawUnit",
                                fontSize = 11.5.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = FormattingUtils.formatTsh(variant.price),
                            fontWeight = FontWeight.Black,
                            color = Action,
                            fontSize = 15.sp
                        )
                        if (isSelected) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Action
                            ) {
                                Text(
                                    text = "SELECTED",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SurfaceWhite,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectMerchantActionsCard(
    product: BusinessProductDto,
    shopName: String,
    shopPhone: String,
    shopLat: Double?,
    shopLng: Double?,
    shopArea: String,
    message: String,
    locationNavigator: LocationNavigator,
    onWhatsAppLead: () -> Unit,
    onMessageShopClicked: (Long, String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("DIRECT MERCHANT ACTIONS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        if (shopPhone.isNotBlank()) {
                            onWhatsAppLead()
                            locationNavigator.openWhatsApp(shopPhone, message)
                        }
                    },
                    enabled = shopPhone.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = MtanavIcons.Chat,
                            contentDescription = null,
                            tint = SurfaceWhite,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (product.isNegotiable) "OFFER" else "WHATSAPP", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = {
                        if (shopPhone.isNotBlank()) {
                            locationNavigator.openPhoneCall(shopPhone)
                        }
                    },
                    enabled = shopPhone.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDark),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(0.78f),
                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(MtanavIcons.Phone, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CALL", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = {
                        locationNavigator.launchGoogleMapsNavigation(
                            latitude = shopLat,
                            longitude = shopLng,
                            businessName = shopName,
                            area = shopArea
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HighlightGold),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(MtanavIcons.Navigation, contentDescription = null, tint = PrimaryDeepBlue, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("NAVIGATE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                    }
                }

                Button(
                    onClick = {
                        onMessageShopClicked(product.businessId, message)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(0.95f),
                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(MtanavIcons.Email, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("MESSAGE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderPurchaseCard(
    currentPrice: Double,
    quantity: Int,
    totalAmount: Double,
    isNegotiable: Boolean = false,
    shopPhone: String = "",
    language: AppLanguage = MtanavLocale.current,
    onQuantityChange: (Int) -> Unit,
    onMakeOfferClick: () -> Unit = {},
    onAddToCartClicked: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "ORDER & PURCHASE",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = PrimaryDark,
                letterSpacing = 1.sp
            )

            HorizontalDivider(color = Border)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Unit Price", fontSize = 13.sp, color = TextSecondary)
                Text(FormattingUtils.formatTsh(currentPrice), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Quantity", fontSize = 13.sp, color = TextSecondary)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(PrimaryLight, RoundedCornerShape(8.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = { if (quantity > 1) onQuantityChange(quantity - 1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Text("-", color = PrimaryDark, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    }

                    Text(
                        text = "$quantity",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    IconButton(
                        onClick = { onQuantityChange(quantity + 1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Text("+", color = PrimaryDark, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    }
                }
            }

            HorizontalDivider(color = Border)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total Price", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(
                    text = FormattingUtils.formatTsh(totalAmount),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Action
                )
            }

            if (isNegotiable) {
                Button(
                    onClick = onMakeOfferClick,
                    enabled = shopPhone.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = MtanavIcons.Chat,
                            contentDescription = null,
                            tint = SurfaceWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = MtanavStrings.makeOfferWhatsApp(language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = SurfaceWhite
                        )
                    }
                }
            } else {
                Button(
                    onClick = onAddToCartClicked,
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = MtanavIcons.ShoppingCart,
                            contentDescription = null,
                            tint = SurfaceWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(MtanavStrings.orderNow(language), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
