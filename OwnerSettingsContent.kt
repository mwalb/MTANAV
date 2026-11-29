@Composable
private fun OwnerSettingsContent(
    businessId: Long?,
    repository: MtanavRepository,
    onMessageChanged: (String?) -> Unit
) {
    if (businessId == null) {
        Text("Please select a business first.")
        return
    }

    var autoConfirm by remember { mutableStateOf(true) }
    var whatsappNotifications by remember { mutableStateOf(true) }
    var defaultNegotiable by remember { mutableStateOf(true) }

    var lowStockThreshold by remember { mutableStateOf("5") }
    var autoOutOfStock by remember { mutableStateOf(true) }

    var payOnDelivery by remember { mutableStateOf(false) }
    var mpesa by remember { mutableStateOf(false) }
    var mixxByYas by remember { mutableStateOf(false) }
    var airtelMoney by remember { mutableStateOf(false) }
    var haloPesa by remember { mutableStateOf(false) }
    var azamPesa by remember { mutableStateOf(false) }
    var bankDirect by remember { mutableStateOf(false) }
    var merchantPaymentNumber by remember { mutableStateOf("") }
    
    var deliveryPricingRule by remember { mutableStateOf("Calculated / Negotiated via WhatsApp") }
    var deliveryFlatFee by remember { mutableStateOf("") }

    var isPaused by remember { mutableStateOf(false) }
    var pauseNote by remember { mutableStateOf("") }

    var selectedLanguage by remember { mutableStateOf("English") }
    var dataSaverMode by remember { mutableStateOf(false) }

    var isSavingSettings by remember { mutableStateOf(false) }
    var hasUnsavedChanges by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var isLoaded by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(businessId) {
        try {
            val settings = repository.getBusinessSettings(businessId)
            autoConfirm = settings.autoConfirmOrders
            whatsappNotifications = settings.whatsappNotifications
            defaultNegotiable = settings.defaultNegotiable
            lowStockThreshold = settings.lowStockThreshold.toString()
            autoOutOfStock = settings.autoOutOfStock
            
            val methods = settings.acceptedPaymentMethods.split(",").map { it.trim() }
            payOnDelivery = methods.contains("Cash on Delivery / Store Pickup")
            mpesa = methods.contains("M-Pesa")
            mixxByYas = methods.contains("Mixx by Yas")
            airtelMoney = methods.contains("Airtel Money")
            haloPesa = methods.contains("HaloPesa")
            azamPesa = methods.contains("AzamPesa")
            bankDirect = methods.contains("Bank Transfer")
            
            merchantPaymentNumber = settings.merchantPaymentNumber ?: ""
            deliveryPricingRule = settings.deliveryPricingRule.ifBlank { "Calculated / Negotiated via WhatsApp" }
            deliveryFlatFee = settings.deliveryFlatFee?.let { FormattingUtils.formatTsh(it).replace("TSh ", "").replace(",", "") } ?: ""
            
            isPaused = settings.isPaused
            pauseNote = settings.pauseNote ?: ""
            selectedLanguage = settings.displayLanguage.ifBlank { "English" }
            dataSaverMode = settings.dataSaverMode
            isLoaded = true
            hasUnsavedChanges = false
        } catch (e: Exception) {
            saveError = "Failed to load settings."
        }
    }

    // A helper to track changes
    val currentValues = listOf(
        autoConfirm, whatsappNotifications, defaultNegotiable, lowStockThreshold, autoOutOfStock,
        payOnDelivery, mpesa, mixxByYas, airtelMoney, haloPesa, azamPesa, bankDirect,
        merchantPaymentNumber, deliveryPricingRule, deliveryFlatFee, isPaused, pauseNote,
        selectedLanguage, dataSaverMode
    )
    
    LaunchedEffect(currentValues) {
        if (isLoaded) hasUnsavedChanges = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .widthIn(max = 896.dp)
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(bottom = 96.dp), // pb-24
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Group 1: Orders & Inquiries
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("Orders & Inquiries", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                    
                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Automatic Order Confirmation", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Automatically confirm eligible incoming orders.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = autoConfirm, onCheckedChange = { autoConfirm = it })
                    }
                    
                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WhatsApp Order & Lead Notifications", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Receive supported order and customer inquiry notifications through WhatsApp.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = whatsappNotifications, onCheckedChange = { whatsappNotifications = it })
                    }
                    
                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Default \"Bei ya Maelewano\" (Negotiable Price) on New Listings", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("New listings should default to negotiable pricing.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = defaultNegotiable, onCheckedChange = { defaultNegotiable = it })
                    }
                }
            }
            
            // Group 2: Inventory & Stock Rules
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("Inventory & Stock Rules", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                    
                    OutlinedTextField(
                        value = lowStockThreshold,
                        onValueChange = { if (it.isEmpty() || it.all { char -> char.isDigit() }) lowStockThreshold = it },
                        label = { Text("Low-Stock Alert Threshold") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Automatically Mark Zero-Stock Items as Out of Stock", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Automatically mark products with zero available stock as out of stock.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = autoOutOfStock, onCheckedChange = { autoOutOfStock = it })
                    }
                }
            }

            // Group 3: Payments & Delivery
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("Payments & Delivery Defaults (Tanzania)", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                    
                    Text("Accepted Payment Methods", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    
                    // grid grid-cols-2 sm:grid-cols-3 gap-2.5
                    Layout(
                        content = {
                            PaymentMethodTile("Cash on Delivery / Store Pickup", payOnDelivery) { payOnDelivery = !payOnDelivery }
                            PaymentMethodTile("M-Pesa", mpesa) { mpesa = !mpesa }
                            PaymentMethodTile("Mixx by Yas", mixxByYas) { mixxByYas = !mixxByYas }
                            PaymentMethodTile("Airtel Money", airtelMoney) { airtelMoney = !airtelMoney }
                            PaymentMethodTile("HaloPesa", haloPesa) { haloPesa = !haloPesa }
                            PaymentMethodTile("AzamPesa", azamPesa) { azamPesa = !azamPesa }
                            PaymentMethodTile("Bank Transfer", bankDirect) { bankDirect = !bankDirect }
                        }
                    ) { measurables, constraints ->
                        val isSmall = constraints.maxWidth < 600
                        val columns = if (isSmall) 2 else 3
                        val gap = 10.dp.roundToPx()
                        val itemWidth = (constraints.maxWidth - (columns - 1) * gap) / columns
                        val placeables = measurables.map { it.measure(constraints.copy(minWidth = itemWidth, maxWidth = itemWidth)) }
                        
                        val rows = (placeables.size + columns - 1) / columns
                        val height = if (placeables.isEmpty()) 0 else rows * placeables.first().height + (rows - 1) * gap
                        
                        layout(constraints.maxWidth, height) {
                            placeables.forEachIndexed { index, placeable ->
                                val x = (index % columns) * (itemWidth + gap)
                                val y = (index / columns) * (placeable.height + gap)
                                placeable.placeRelative(x, y)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = merchantPaymentNumber,
                        onValueChange = { merchantPaymentNumber = it },
                        label = { Text("Merchant Payment / Lipa Namba (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Delivery Pricing Rule", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("Free Delivery", "Flat Fee (TZS)", "Calculated / Negotiated via WhatsApp").forEach { rule ->
                            val isSelected = deliveryPricingRule == rule
                            Button(
                                onClick = { deliveryPricingRule = rule },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) PrimaryDeepBlue else SurfaceWhite, contentColor = if (isSelected) SurfaceWhite else TextPrimary),
                                border = if (!isSelected) BorderStroke(1.dp, Color(0xFFCBD5E1)) else null,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) { Text(rule, fontSize = 11.sp, textAlign = TextAlign.Center) }
                        }
                    }
                    
                    if (deliveryPricingRule == "Flat Fee (TZS)") {
                        OutlinedTextField(
                            value = deliveryFlatFee,
                            onValueChange = { if (it.isEmpty() || it.all { char -> char.isDigit() }) deliveryFlatFee = it },
                            label = { Text("Flat Fee (TZS)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Group 4: Store Availability, Language & Data
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("Store Availability, Language & Data", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimaryDeepBlue)
                    
                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Temporary Shop Pause (Vacation / Closed Mode)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Pause incoming orders while keeping the shop visible.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = isPaused, onCheckedChange = { isPaused = it })
                    }
                    
                    if (isPaused) {
                        OutlinedTextField(
                            value = pauseNote,
                            onValueChange = { pauseNote = it },
                            label = { Text("Status Note (Optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text("Display Language", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("English", "Kiswahili").forEach { lang ->
                            val isSelected = selectedLanguage == lang
                            Button(
                                onClick = { selectedLanguage = lang },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) PrimaryDeepBlue else SurfaceWhite, contentColor = if (isSelected) SurfaceWhite else TextPrimary),
                                border = if (!isSelected) BorderStroke(1.dp, Color(0xFFCBD5E1)) else null,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) { Text(lang, fontSize = 12.sp, textAlign = TextAlign.Center) }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Data-Saver Mode", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Use lighter image loading on mobile connections.", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(checked = dataSaverMode, onCheckedChange = { dataSaverMode = it })
                    }
                }
            }
        }
        
        // Sticky Bottom Save Bar
        Surface(
            color = Color.White.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .zIndex(10f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statusText = when {
                    isSavingSettings -> "Saving..."
                    saveError != null -> saveError!!
                    hasUnsavedChanges -> "Unsaved changes"
                    else -> "All settings saved"
                }
                
                Text(
                    text = statusText,
                    color = if (saveError != null) ErrorRed else if (hasUnsavedChanges) HighlightGold else TextSecondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                
                Button(
                    onClick = {
                        isSavingSettings = true
                        saveError = null
                        coroutineScope.launch {
                            try {
                                val methods = mutableListOf<String>()
                                if (payOnDelivery) methods.add("Cash on Delivery / Store Pickup")
                                if (mpesa) methods.add("M-Pesa")
                                if (mixxByYas) methods.add("Mixx by Yas")
                                if (airtelMoney) methods.add("Airtel Money")
                                if (haloPesa) methods.add("HaloPesa")
                                if (azamPesa) methods.add("AzamPesa")
                                if (bankDirect) methods.add("Bank Transfer")
                                
                                val newSettings = BusinessSettingsDto(
                                    businessId = businessId,
                                    autoConfirmOrders = autoConfirm,
                                    whatsappNotifications = whatsappNotifications,
                                    defaultNegotiable = defaultNegotiable,
                                    lowStockThreshold = lowStockThreshold.toIntOrNull() ?: 5,
                                    autoOutOfStock = autoOutOfStock,
                                    acceptedPaymentMethods = methods.joinToString(", "),
                                    merchantPaymentNumber = merchantPaymentNumber.ifBlank { null },
                                    deliveryPricingRule = deliveryPricingRule,
                                    deliveryFlatFee = deliveryFlatFee.toDoubleOrNull(),
                                    isPaused = isPaused,
                                    pauseNote = pauseNote.ifBlank { null },
                                    displayLanguage = selectedLanguage,
                                    dataSaverMode = dataSaverMode
                                )
                                repository.updateBusinessSettings(businessId, newSettings)
                                hasUnsavedChanges = false
                                onMessageChanged("Merchant settings saved successfully! ✓")
                            } catch (e: Exception) {
                                saveError = "Failed to save settings."
                            } finally {
                                isSavingSettings = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryDeepBlue),
                    enabled = !isSavingSettings && hasUnsavedChanges
                ) {
                    Text("Save Settings", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodTile(name: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) PrimaryDeepBlue.copy(alpha = 0.1f) else SurfaceWhite,
        border = BorderStroke(1.dp, if (selected) PrimaryDeepBlue else Color(0xFFCBD5E1)),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(checked = selected, onCheckedChange = null)
            Text(name, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}
