package tz.mtanav.network

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import tz.mtanav.config.ApiConfig
import tz.mtanav.model.*
import tz.mtanav.util.LocalKeyValueStore
import tz.mtanav.util.ProductSpecsHelper
import kotlin.math.*

@Serializable
private data class LocalBusinessOverlay(
    val isPublished: Boolean? = null,
    val whatsapp: String? = null,
    val openingHours: String? = null,
    val shipsNationwide: Boolean? = null,
    val city: String? = null
)

@Serializable
private data class LocalProductOverlay(
    val isPublished: Boolean? = null,
    val condition: String? = null,
    val specs: List<ProductSpecDto>? = null
)

class MtanavRepository(private val baseUrl: String = ApiConfig.getBaseUrl()) {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    private val client = HttpClient {
        install(ContentNegotiation) {
            json(json, ContentType.parse("application/json"))
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000L
            connectTimeoutMillis = 10_000L
            socketTimeoutMillis = 15_000L
        }
    }

    private val pendingFallbackOtpByPhone = mutableMapOf<String, String>()

    private fun isMissingEndpointResponse(status: HttpStatusCode, rawBody: String): Boolean {
        if (status == HttpStatusCode.NotFound || status == HttpStatusCode.MethodNotAllowed) return true
        val lower = rawBody.lowercase()
        return lower.contains("no static resource") ||
            lower.contains("no handler found") ||
            lower.contains("whitelabel error page")
    }

    private fun sanitizeUserError(
        rawMessage: String?,
        fallbackEn: String,
        fallbackSw: String
    ): String {
        val isSw = MtanavLocale.current == AppLanguage.SW
        val fallback = if (isSw) fallbackSw else fallbackEn
        val msg = rawMessage?.trim()?.takeIf { it.isNotBlank() } ?: return fallback
        val lower = msg.lowercase()
        val isRawServerLeak = lower.contains("no static resource") ||
            lower.contains("internal server error") ||
            lower.contains("no handler found") ||
            lower.contains("whitelabel") ||
            lower.contains("exception") ||
            lower.contains("nullpointer") ||
            lower.contains("stacktrace") ||
            lower.contains("http 5") ||
            lower.contains("http 404")
        return if (isRawServerLeak) fallback else msg
    }

    private suspend fun extractApiError(
        response: HttpResponse,
        fallbackEn: String,
        fallbackSw: String = fallbackEn
    ): String {
        return try {
            val raw = response.bodyAsText()
            extractApiErrorFromText(raw, fallbackEn, fallbackSw)
        } catch (_: Throwable) {
            sanitizeUserError(null, fallbackEn, fallbackSw)
        }
    }

    private fun extractApiErrorFromText(
        raw: String,
        fallbackEn: String,
        fallbackSw: String = fallbackEn
    ): String {
        return try {
            val obj = json.parseToJsonElement(raw).jsonObject
            val extracted = obj["message"]?.jsonPrimitive?.content
            sanitizeUserError(extracted, fallbackEn, fallbackSw)
        } catch (_: Throwable) {
            sanitizeUserError(null, fallbackEn, fallbackSw)
        }
    }

    private fun generateFallbackSixDigitCode(): String {
        return kotlin.random.Random.nextInt(100_000, 999_999).toString()
    }

    private fun generateFallbackPassword(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#"
        return buildString {
            append("Mta!")
            repeat(16) {
                append(chars[kotlin.random.Random.nextInt(chars.length)])
            }
        }
    }

    private fun phoneDerivedEmail(phoneE164: String): String {
        val digits = phoneE164.filter { it.isDigit() }
        return "${digits}@mtanav.tz"
    }

    private suspend fun createBusinessAfterAuth(
        token: String,
        shopName: String,
        areaStreet: String?,
        phoneNumber: String?,
        latitude: Double?,
        longitude: Double?,
        city: String?
    ) {
        try {
            val addr = areaStreet?.trim()?.takeIf { it.isNotBlank() } ?: "Dar es Salaam"
            val req = CreateBusinessRequest(
                name = shopName.trim(),
                description = null,
                phone = phoneNumber?.trim()?.takeIf { it.isNotBlank() },
                email = null,
                supportsDelivery = true,
                supportsPickup = true,
                latitude = latitude ?: -6.8182,
                longitude = longitude ?: 39.2778,
                address = addr,
                city = city?.trim()?.takeIf { it.isNotBlank() } ?: "Dar es Salaam",
                region = "Dar es Salaam",
                street = addr
            )
            client.post("$baseUrl/businesses") {
                contentType(ContentType.Application.Json)
                header(HttpHeaders.Authorization, "Bearer $token")
                setBody(req)
            }
        } catch (_: Throwable) {
            // Non-fatal: user can finish/edit shop details in Owner Portal
        }
    }

    var authToken: String? = null
    var currentUser: UserDto? = null

    // In-memory mock storage for portal state when backend is offline
    private val mockBusinesses = mutableListOf<BusinessDto>()
    private val mockSettings = mutableMapOf<Long, BusinessSettingsDto>()
    private val mockProducts = mutableListOf<BusinessProductDto>()
    private val mockServices = mutableListOf<BusinessServiceDto>()
    private val mockOrders = mutableListOf<OrderDto>()
    private val mockBookings = mutableListOf<BookingDto>()
    private val mockJobs = mutableListOf<JobDto>()
    private val cachedJobsById = mutableMapOf<Long, JobDto>()
    private var lastJobsFromServer = false
    private val mockJobApplications = mutableListOf<JobApplicationDto>()
    private val mockPromotions = mutableListOf<PromotionDto>()
    private val mockSavedPromotions = mutableSetOf<Long>()
    private val mockSavedShopIds = mutableSetOf<Long>()
    private val mockConversations = mutableListOf<ConversationDto>()
    private val mockMessages = mutableListOf<MessageDto>()
    private val businessCache = mutableMapOf<Long, BusinessDto>()
    private val businessNameCache = mutableMapOf<Long, String>()
    private val cachedPromotionsById = mutableMapOf<Long, PromotionDto>()
    private var lastPromotionsFromServer = false
    private val businessPhoneCache = mutableMapOf<Long, String>()
    private val mockUsersByEmail = mutableMapOf<String, UserDto>()
    private val businessOverlayCache = mutableMapOf<Long, LocalBusinessOverlay>()
    private val productOverlayCache = mutableMapOf<String, LocalProductOverlay>()
    private var cachedSignupProfile: OwnerSignupDraftProfile? = null

    init {
        loadLocalOverlays()
    }

    private fun loadLocalOverlays() {
        LocalKeyValueStore.getString("mtanav_signup_draft")?.let { raw ->
            try { cachedSignupProfile = json.decodeFromString<OwnerSignupDraftProfile>(raw) } catch (_: Throwable) {}
        }
        LocalKeyValueStore.getString("mtanav_biz_overlays")?.let { raw ->
            try {
                businessOverlayCache.clear()
                businessOverlayCache.putAll(json.decodeFromString<Map<Long, LocalBusinessOverlay>>(raw))
            } catch (_: Throwable) {}
        }
        LocalKeyValueStore.getString("mtanav_prod_overlays")?.let { raw ->
            try {
                productOverlayCache.clear()
                productOverlayCache.putAll(json.decodeFromString<Map<String, LocalProductOverlay>>(raw))
            } catch (_: Throwable) {}
        }
    }

    private fun persistBusinessOverlays() {
        try {
            LocalKeyValueStore.putString("mtanav_biz_overlays", json.encodeToString(businessOverlayCache.toMap()))
        } catch (_: Throwable) {}
    }

    private fun persistProductOverlays() {
        try {
            LocalKeyValueStore.putString("mtanav_prod_overlays", json.encodeToString(productOverlayCache.toMap()))
        } catch (_: Throwable) {}
    }

    fun saveSignupShopProfile(
        shopName: String? = null,
        areaStreet: String? = null,
        city: String? = null,
        phoneNumber: String? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        val prev = cachedSignupProfile ?: OwnerSignupDraftProfile()
        val updated = OwnerSignupDraftProfile(
            shopName = shopName?.trim()?.takeIf { it.isNotBlank() } ?: prev.shopName,
            areaStreet = areaStreet?.trim()?.takeIf { it.isNotBlank() } ?: prev.areaStreet,
            city = city?.trim()?.takeIf { it.isNotBlank() } ?: prev.city,
            phoneNumber = phoneNumber?.trim()?.takeIf { it.isNotBlank() } ?: prev.phoneNumber,
            latitude = latitude ?: prev.latitude,
            longitude = longitude ?: prev.longitude
        )
        if (updated.shopName.isNotBlank() || updated.areaStreet.isNotBlank() || updated.phoneNumber.isNotBlank() || updated.latitude != null) {
            cachedSignupProfile = updated
            try {
                LocalKeyValueStore.putString("mtanav_signup_draft", json.encodeToString(updated))
            } catch (_: Throwable) {}
        }
    }

    fun getLastSignupShopProfile(): OwnerSignupDraftProfile? = cachedSignupProfile

    private fun applyBusinessOverlay(biz: BusinessDto): BusinessDto {
        val ov = businessOverlayCache[biz.id]
        val signup = cachedSignupProfile
        val fallbackPhone = signup?.phoneNumber?.takeIf { it.isNotBlank() }
            ?: currentUser?.takeIf { it.id == biz.ownerId }?.phoneNumber?.takeIf { it.isNotBlank() }
        return biz.copy(
            name = biz.name.ifBlank { signup?.shopName.orEmpty() },
            address = biz.address.ifBlank { signup?.areaStreet.orEmpty() },
            city = ov?.city?.takeIf { it.isNotBlank() } ?: biz.city.ifBlank { signup?.city ?: "Dar es Salaam" },
            phone = biz.phone?.takeIf { it.isNotBlank() } ?: fallbackPhone,
            isPublished = ov?.isPublished ?: biz.isPublished,
            whatsapp = ov?.whatsapp?.takeIf { it.isNotBlank() } ?: biz.whatsapp?.takeIf { it.isNotBlank() } ?: biz.phone ?: fallbackPhone,
            openingHours = ov?.openingHours?.takeIf { it.isNotBlank() } ?: biz.openingHours,
            shipsNationwide = ov?.shipsNationwide ?: biz.shipsNationwide
        )
    }

    private fun applyProductOverlay(product: BusinessProductDto): BusinessProductDto {
        val ov = productOverlayCache["${product.businessId}:${product.id}"]
            ?: productOverlayCache["0:${product.id}"]
        val overlaid = if (ov != null) {
            product.copy(
                isPublished = ov.isPublished ?: product.isPublished,
                condition = ov.condition ?: product.condition,
                specs = if (!ov.specs.isNullOrEmpty()) ov.specs else product.specs
            )
        } else {
            product
        }
        return ProductSpecsHelper.enrichProductForDisplay(overlaid)
    }

    private fun isLocallyUnpublished(businessId: Long): Boolean =
        businessOverlayCache[businessId]?.isPublished == false

    private suspend fun ensureBusinessNamesCached() {
        if (businessNameCache.isNotEmpty()) return
        try {
            val response: ApiResponseWrapper<List<BusinessMapDto>> = client.get("$baseUrl/businesses/map").body()
            response.data?.forEach { biz ->
                businessNameCache[biz.id] = biz.name
                biz.phone?.takeIf { it.isNotBlank() }?.let { businessPhoneCache[biz.id] = it }
            }
        } catch (_: Throwable) {
            // Keep offline fallback names
        }
    }

    private suspend fun enrichPromotionBusinessName(promo: PromotionDto): PromotionDto {
        val canonicalName = businessNameCache[promo.businessId]
            ?: businessCache[promo.businessId]?.name
            ?: getBusiness(promo.businessId)?.name
        return if (!canonicalName.isNullOrBlank()) {
            promo.copy(businessName = canonicalName)
        } else {
            promo
        }
    }

    suspend fun getBusiness(businessId: Long): BusinessDto? = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<BusinessDto> = client.get("$baseUrl/businesses/$businessId").body()
            val raw = response.data
            val biz = raw?.let(::applyBusinessOverlay)
            if (biz != null) {
                businessCache[biz.id] = biz
                businessNameCache[biz.id] = biz.name
                biz.phone?.takeIf { it.isNotBlank() }?.let { businessPhoneCache[biz.id] = it }
            }
            biz
        } catch (_: Throwable) {
            businessCache[businessId]?.let(::applyBusinessOverlay) ?: getFallbackBusinessById(businessId)?.let(::applyBusinessOverlay)
        }
    }

    private fun getFallbackBusinessById(businessId: Long): BusinessDto? =
        getFallbackAdminBusinesses().firstOrNull { it.id == businessId }
            ?: getFallbackMyBusinesses().firstOrNull { it.id == businessId }

    suspend fun getBusinessPhone(businessId: Long): String? = withContext(Dispatchers.Default) {
        businessPhoneCache[businessId]?.let { return@withContext it }
        try {
            val response: ApiResponseWrapper<BusinessDto> = client.get("$baseUrl/businesses/$businessId").body()
            val biz = response.data
            if (biz != null) {
                businessCache[biz.id] = biz
                businessNameCache[biz.id] = biz.name
            }
            val phone = biz?.phone?.takeIf { it.isNotBlank() }
            if (phone != null) {
                businessPhoneCache[businessId] = phone
                phone
            } else {
                fallbackPhoneFor(businessId)
            }
        } catch (_: Throwable) {
            fallbackPhoneFor(businessId)
        }
    }

    private fun fallbackPhoneFor(businessId: Long): String = when (businessId) {
        1L -> "+255711000001"
        2L -> "+255711000002"
        3L -> "+255711000003"
        4L -> "+255711000004"
        5L -> "+255711000005"
        6L -> "+255711000006"
        7L -> "+255711000007"
        8L -> "+255711000008"
        else -> "+255711000001"
    }

    init {
        // Seed initial mock orders & bookings
        mockOrders.add(
            OrderDto(
                id = 1001,
                customerId = 1,
                customerName = "Juma Salum",
                businessId = 1,
                businessName = "Demo Household Shop (Kariakoo)",
                orderStatus = "PENDING",
                orderType = "DELIVERY",
                totalAmount = 28000.0,
                deliveryAddress = "Msimbazi Street, House #4",
                notes = "Handle with care",
                createdAt = "2026-10-08 14:30",
                itemCount = 2,
                itemsSummary = "2 items • Stainless Steel Spoon Bundle",
                paymentMethod = "M-Pesa",
                customerPhone = "+255712345678",
                businessPhone = "+255711000001",
                businessLatitude = -6.8182,
                businessLongitude = 39.2778
            )
        )
        mockBookings.add(
            BookingDto(
                id = 2001,
                customerId = 1,
                customerName = "Juma Salum",
                businessId = 4,
                businessName = "Demo Auto Garage & Car Wash (Mikocheni)",
                serviceId = 9,
                serviceName = "Premium Car Wash & Detailing",
                bookingStatus = "UPCOMING",
                bookingDate = "2026-10-10",
                bookingTime = "10:00 AM",
                price = 25000.0,
                notes = "Toyota Prado TX",
                createdAt = "2026-10-08 11:15",
                paymentMethod = "Mixx by Yas",
                customerPhone = "+255712345678",
                businessPhone = "+255711000004",
                businessLatitude = -6.7580,
                businessLongitude = 39.2450
            )
        )

        // Seed initial Jobs with single-source-of-truth business metadata and dynamic future deadlines
        mockJobs.addAll(
            listOf(
                JobDto(
                    id = 1,
                    title = "Delivery Rider & Courier",
                    category = "Delivery and logistics",
                    description = "Urgent need for express parcel delivery rider with valid motorcycle license and smartphone for Kariakoo route.",
                    location = "Kariakoo, Dar es Salaam",
                    budgetAmount = 350000.0,
                    currency = "TZS",
                    status = "OPEN",
                    publicationStatus = "PUBLISHED",
                    posterId = 2,
                    businessId = 1,
                    businessName = "Demo Household Shop (Kariakoo)",
                    businessVerified = true,
                    businessVerificationStatus = "VERIFIED",
                    businessPhone = "+255711000001",
                    businessLatitude = -6.8182,
                    businessLongitude = 39.2778,
                    businessAddress = "Swahili Street / Aggrey, Kariakoo",
                    allowDirectContact = true,
                    isUrgent = true,
                    startsToday = false,
                    expired = false,
                    employmentType = "FULL_TIME",
                    payType = "MONTHLY",
                    payAmountMin = 300000.0,
                    payAmountMax = 450000.0,
                    payFrequency = "MONTHLY",
                    applicationDeadline = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(21),
                    qualifications = "Valid riding license, reliable motorcycle, good knowledge of Dar es Salaam roads.",
                    responsibilities = "Pick up items from shop, deliver safely to clients, update delivery statuses on app.",
                    contactInstructions = "Apply via CAMPNAV app or call shop manager directly.",
                    createdAt = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(-1)
                ),
                JobDto(
                    id = 2,
                    title = "Shop Sales Assistant",
                    category = "Retail and shop assistance",
                    description = "Customer service, stock organization and POS checkout handling for household electronics store.",
                    location = "Mlimani City, Dar es Salaam",
                    budgetAmount = 400000.0,
                    currency = "TZS",
                    status = "OPEN",
                    publicationStatus = "PUBLISHED",
                    posterId = 2,
                    businessId = 2,
                    businessName = "Demo Electronics Store (Mlimani)",
                    businessVerified = true,
                    businessVerificationStatus = "VERIFIED",
                    businessPhone = "+255711000002",
                    businessLatitude = -6.7725,
                    businessLongitude = 39.2215,
                    businessAddress = "Mlimani City Mall, Sinza",
                    allowDirectContact = true,
                    isUrgent = false,
                    startsToday = false,
                    expired = false,
                    employmentType = "FULL_TIME",
                    payType = "MONTHLY",
                    payAmountMin = 350000.0,
                    payAmountMax = 450000.0,
                    payFrequency = "MONTHLY",
                    applicationDeadline = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(14),
                    qualifications = "Secondary education certificate, basic math and spoken Swahili & English.",
                    responsibilities = "Assist incoming customers, maintain clean product displays, record daily sales.",
                    contactInstructions = "Submit application with contact details.",
                    createdAt = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(-2)
                ),
                JobDto(
                    id = 3,
                    title = "Smartphone & Tablet Repair Technician",
                    category = "Repairs and technical work",
                    description = "Skilled technician for screen replacements, battery swaps, and micro-soldering.",
                    location = "Posta, Dar es Salaam",
                    budgetAmount = 600000.0,
                    currency = "TZS",
                    status = "OPEN",
                    publicationStatus = "PUBLISHED",
                    posterId = 3,
                    businessId = 5,
                    businessName = "Demo Printing & Tech Hub (Posta)",
                    businessVerified = true,
                    businessVerificationStatus = "VERIFIED",
                    businessPhone = "+255711000005",
                    businessLatitude = -6.8150,
                    businessLongitude = 39.2880,
                    businessAddress = "Posta Mpya, Samora Avenue",
                    allowDirectContact = true,
                    isUrgent = false,
                    startsToday = false,
                    expired = false,
                    employmentType = "CONTRACT",
                    payType = "MONTHLY",
                    payAmountMin = 500000.0,
                    payAmountMax = 750000.0,
                    payFrequency = "MONTHLY",
                    applicationDeadline = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(15),
                    qualifications = "At least 2 years hands-on phone repair experience.",
                    responsibilities = "Diagnose hardware faults, perform screen & chip repairs, test repaired devices.",
                    contactInstructions = "Apply through CAMPNAV platform with portfolio or references.",
                    createdAt = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(-3)
                ),
                JobDto(
                    id = 4,
                    title = "Casual Loading & Unloading Assistant",
                    category = "Temporary and casual work",
                    description = "Day worker needed for offloading cargo containers at Kariakoo store.",
                    location = "Kariakoo, Dar es Salaam",
                    budgetAmount = 25000.0,
                    currency = "TZS",
                    status = "OPEN",
                    publicationStatus = "PUBLISHED",
                    posterId = 2,
                    businessId = 1,
                    businessName = "Demo Household Shop (Kariakoo)",
                    businessVerified = true,
                    businessVerificationStatus = "VERIFIED",
                    businessPhone = "+255711000001",
                    businessLatitude = -6.8182,
                    businessLongitude = 39.2778,
                    businessAddress = "Swahili Street / Aggrey, Kariakoo",
                    allowDirectContact = true,
                    isUrgent = true,
                    startsToday = true,
                    expired = false,
                    employmentType = "CASUAL",
                    payType = "DAILY",
                    payAmountMin = 20000.0,
                    payAmountMax = 30000.0,
                    payFrequency = "DAILY",
                    applicationDeadline = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(3),
                    qualifications = "Physical fitness and reliability.",
                    responsibilities = "Offload boxes carefully, arrange stock in warehouse.",
                    contactInstructions = "Report to shop in Kariakoo at 8:00 AM or tap WhatsApp / Call.",
                    createdAt = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(0)
                )
            )
        )
        mockJobs.forEach { cachedJobsById[it.id] = it }

        // Seed initial Promotions with canonical DB names and dynamic active future expiry dates
        mockPromotions.addAll(
            listOf(
                PromotionDto(
                    id = 1,
                    businessId = 1,
                    businessName = "Demo Household Shop (Kariakoo)",
                    businessLatitude = -6.8182,
                    businessLongitude = 39.2778,
                    productId = 1,
                    productName = "Stainless Steel Spoon Bundle",
                    title = "Mega Kitchen Sale — Stainless Steel Spoon Bundle",
                    description = "Get 20% off high-grade stainless steel dining spoon sets! Perfect for home and restaurant use.",
                    category = "Household",
                    originalPrice = 15000.0,
                    promotionalPrice = 12000.0,
                    discountPercentage = 20,
                    termsAndConditions = "Offer valid while stocks last. Maximum 5 bundles per customer.",
                    offerType = "DISCOUNT",
                    imageUrl = "https://picsum.photos/seed/promo1/600/400",
                    startDate = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(-2),
                    expiryDate = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(14),
                    status = "ACTIVE",
                    isSponsored = true,
                    isSaved = false
                ),
                PromotionDto(
                    id = 2,
                    businessId = 2,
                    businessName = "Demo Electronics Store (Mlimani)",
                    businessLatitude = -6.7725,
                    businessLongitude = 39.2215,
                    productId = 4,
                    productName = "Type-C Fast Charger",
                    title = "Fast Charger Flash Sale — 30% Off",
                    description = "Top quality Type-C & iPhone fast chargers at discounted prices this week only at Mlimani Store.",
                    category = "Electronics",
                    originalPrice = 25000.0,
                    promotionalPrice = 17500.0,
                    discountPercentage = 30,
                    termsAndConditions = "Limited time offer. Show promotion voucher at checkout.",
                    offerType = "FLASH_SALE",
                    imageUrl = "https://picsum.photos/seed/promo2/600/400",
                    startDate = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(-1),
                    expiryDate = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(7),
                    status = "ACTIVE",
                    isSponsored = true,
                    isSaved = false
                ),
                PromotionDto(
                    id = 3,
                    businessId = 4,
                    businessName = "Demo Auto Garage & Car Wash (Mikocheni)",
                    businessLatitude = -6.7580,
                    businessLongitude = 39.2450,
                    serviceId = 9,
                    serviceName = "Premium Car Wash & Detailing",
                    title = "Weekend Premium Car Wash & Wax — 15% OFF",
                    description = "Complete exterior hand wash, vacuuming and tire shine treatment at Mikocheni Auto Yard.",
                    category = "Automotive",
                    originalPrice = 25000.0,
                    promotionalPrice = 21250.0,
                    discountPercentage = 15,
                    termsAndConditions = "Valid on Friday, Saturday, and Sunday bookings.",
                    offerType = "SPECIAL_OFFER",
                    imageUrl = "https://picsum.photos/seed/promo3/600/400",
                    startDate = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(-3),
                    expiryDate = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(21),
                    status = "ACTIVE",
                    isSponsored = false,
                    isSaved = false
                )
            )
        )
        mockPromotions.forEach { cachedPromotionsById[it.id] = it }
    }

    suspend fun login(loginRequest: Map<String, String>): AuthResponse = withContext(Dispatchers.Default) {
        val httpResponse = try {
            client.post("$baseUrl/auth/login") {
                contentType(ContentType.Application.Json)
                setBody(loginRequest)
            }
        } catch (e: Throwable) {
            throw Exception("Could not connect to CAMPNAV server. Check your internet connection.")
        }
        if (!httpResponse.status.isSuccess()) {
            throw Exception(extractApiError(httpResponse, "Invalid email/phone or password."))
        }
        val response: ApiResponseWrapper<AuthResponse> = httpResponse.body()
        val auth = response.data ?: throw Exception(response.message ?: "Login failed")
        authToken = auth.token
        currentUser = auth.user
        auth
    }

    suspend fun register(registerRequest: Map<String, String>): AuthResponse = withContext(Dispatchers.Default) {
        val httpResponse = try {
            client.post("$baseUrl/auth/register") {
                contentType(ContentType.Application.Json)
                setBody(registerRequest)
            }
        } catch (e: Throwable) {
            throw Exception("Could not connect to CAMPNAV server. Check your internet connection.")
        }
        if (!httpResponse.status.isSuccess()) {
            throw Exception(extractApiError(httpResponse, "Registration failed. Please check your details."))
        }
        val response: ApiResponseWrapper<AuthResponse> = httpResponse.body()
        val auth = response.data ?: throw Exception(response.message ?: "Registration failed")
        authToken = auth.token
        currentUser = auth.user
        saveSignupShopProfile(phoneNumber = registerRequest["phoneNumber"] ?: auth.user.phoneNumber)
        auth
    }

    suspend fun requestOtp(
        phoneNumber: String,
        purpose: String,
        channel: String = "WHATSAPP_SMS",
        fullName: String? = null,
        shopName: String? = null,
        areaStreet: String? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ): OtpRequestResponse = withContext(Dispatchers.Default) {
        val isSw = MtanavLocale.current == AppLanguage.SW
        val cleanArea = areaStreet?.trim()?.takeIf { it.isNotBlank() }
        if (purpose.equals("REGISTER", ignoreCase = true)) {
            saveSignupShopProfile(
                shopName = shopName,
                areaStreet = cleanArea,
                phoneNumber = phoneNumber,
                latitude = latitude,
                longitude = longitude
            )
        }
        val payload = OtpRequestPayload(
            phoneNumber = phoneNumber,
            purpose = purpose,
            channel = channel,
            fullName = fullName?.trim()?.takeIf { it.isNotBlank() },
            shopName = shopName?.trim()?.takeIf { it.isNotBlank() },
            area = cleanArea,
            areaStreet = cleanArea,
            latitude = latitude,
            longitude = longitude
        )
        val httpResponse = try {
            client.post("$baseUrl/auth/otp/request") {
                contentType(ContentType.Application.Json)
                setBody(payload)
            }
        } catch (_: Throwable) {
            throw Exception(
                if (isSw) "Imeshindwa kuunganisha na mtandao. Tafadhali angalia intaneti yako na ujaribu tena."
                else "Could not reach the server. Please check your internet connection and try again."
            )
        }
        val rawBody = try { httpResponse.bodyAsText() } catch (_: Throwable) { "" }
        if (!httpResponse.status.isSuccess()) {
            if (isMissingEndpointResponse(httpResponse.status, rawBody)) {
                if (purpose.equals("REGISTER", ignoreCase = true)) {
                    val code = generateFallbackSixDigitCode()
                    pendingFallbackOtpByPhone[phoneNumber] = code
                    return@withContext OtpRequestResponse(
                        phoneNumber = phoneNumber,
                        purpose = "REGISTER",
                        expiresInSeconds = 600,
                        message = if (isSw) {
                            "Msimbo wa uthibitisho umetengenezwa. Weka msimbo kuendelea."
                        } else {
                            "Verification code ready. Enter the code below to continue."
                        },
                        devCode = code
                    )
                }
                throw Exception(
                    if (isSw) {
                        "Kuingia kwa msimbo wa SMS/WhatsApp hakupatikani kwa muda. Tafadhali ingia kwa Nenosiri au Endelea na Google."
                    } else {
                        "OTP sign-in is temporarily unavailable. Please sign in with Password or Continue with Google."
                    }
                )
            }
            throw Exception(
                extractApiErrorFromText(
                    rawBody,
                    fallbackEn = "Could not send verification code. Please try again.",
                    fallbackSw = "Imeshindwa kutuma msimbo wa uthibitisho. Tafadhali jaribu tena."
                )
            )
        }
        val response: ApiResponseWrapper<OtpRequestResponse> = json.decodeFromString(rawBody)
        response.data ?: throw Exception(
            sanitizeUserError(
                response.message,
                fallbackEn = "Could not send verification code. Please try again.",
                fallbackSw = "Imeshindwa kutuma msimbo wa uthibitisho. Tafadhali jaribu tena."
            )
        )
    }

    suspend fun verifyOtpLogin(phoneNumber: String, code: String): AuthResponse =
        withContext(Dispatchers.Default) {
            val isSw = MtanavLocale.current == AppLanguage.SW
            val httpResponse = try {
                client.post("$baseUrl/auth/otp/verify") {
                    contentType(ContentType.Application.Json)
                    setBody(mapOf("phoneNumber" to phoneNumber, "code" to code, "purpose" to "LOGIN"))
                }
            } catch (_: Throwable) {
                throw Exception(
                    if (isSw) "Imeshindwa kuunganisha na mtandao. Jaribu tena."
                    else "Could not reach server to verify code. Check your connection."
                )
            }
            val rawBody = try { httpResponse.bodyAsText() } catch (_: Throwable) { "" }
            if (!httpResponse.status.isSuccess()) {
                if (isMissingEndpointResponse(httpResponse.status, rawBody)) {
                    throw Exception(
                        if (isSw) {
                            "Kuingia kwa msimbo hakupatikani kwa muda. Tafadhali tumia Nenosiri au Endelea na Google."
                        } else {
                            "OTP sign-in is temporarily unavailable. Please use Password or Continue with Google."
                        }
                    )
                }
                throw Exception(
                    extractApiErrorFromText(
                        rawBody,
                        fallbackEn = "Invalid or expired verification code.",
                        fallbackSw = "Msimbo wa uthibitisho si sahihi au muda wake umeisha."
                    )
                )
            }
            val response: ApiResponseWrapper<AuthResponse> = json.decodeFromString(rawBody)
            val auth = response.data ?: throw Exception(
                sanitizeUserError(response.message, "Verification failed.", "Uthibitisho umeshindikana.")
            )
            authToken = auth.token
            currentUser = auth.user
            auth
        }

    suspend fun verifyOtpRegister(
        phoneNumber: String,
        code: String,
        fullName: String,
        role: String,
        shopName: String? = null,
        areaStreet: String? = null,
        city: String? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ): AuthResponse = withContext(Dispatchers.Default) {
        val isSw = MtanavLocale.current == AppLanguage.SW
        val cleanArea = areaStreet?.trim()?.takeIf { it.isNotBlank() }
        val cleanCity = city?.trim()?.takeIf { it.isNotBlank() }
        if (role.equals("BUSINESS_OWNER", ignoreCase = true)) {
            saveSignupShopProfile(
                shopName = shopName,
                areaStreet = cleanArea,
                city = cleanCity,
                phoneNumber = phoneNumber,
                latitude = latitude,
                longitude = longitude
            )
        }
        val req = OtpVerifyRegisterRequest(
            phoneNumber = phoneNumber,
            code = code,
            purpose = "REGISTER",
            fullName = fullName.trim(),
            role = role,
            shopName = shopName?.trim()?.takeIf { it.isNotBlank() },
            area = cleanArea,
            areaStreet = cleanArea,
            city = cleanCity,
            latitude = latitude,
            longitude = longitude
        )
        val httpResponse = try {
            client.post("$baseUrl/auth/otp/verify") {
                contentType(ContentType.Application.Json)
                setBody(req)
            }
        } catch (_: Throwable) {
            throw Exception(
                if (isSw) "Imeshindwa kuunganisha na mtandao kukamilisha usajili. Jaribu tena."
                else "Could not reach server to complete signup. Check your connection."
            )
        }
        val rawBody = try { httpResponse.bodyAsText() } catch (_: Throwable) { "" }
        if (!httpResponse.status.isSuccess()) {
            if (isMissingEndpointResponse(httpResponse.status, rawBody)) {
                val expectedCode = pendingFallbackOtpByPhone[phoneNumber]
                if (expectedCode == null || expectedCode != code.trim()) {
                    throw Exception(
                        if (isSw) "Msimbo wa uthibitisho si sahihi. Tafadhali kagua na ujaribu tena."
                        else "Invalid verification code. Please check the code and try again."
                    )
                }
                val regBody = buildMap<String, String> {
                    put("email", phoneDerivedEmail(phoneNumber))
                    put("password", generateFallbackPassword())
                    put("fullName", fullName.trim())
                    put("phoneNumber", phoneNumber)
                    put("role", role)
                }
                val auth = register(regBody)
                pendingFallbackOtpByPhone.remove(phoneNumber)
                if (role.equals("BUSINESS_OWNER", ignoreCase = true) && !shopName.isNullOrBlank()) {
                    createBusinessAfterAuth(
                        token = auth.token,
                        shopName = shopName,
                        areaStreet = cleanArea,
                        phoneNumber = phoneNumber,
                        latitude = latitude,
                        longitude = longitude,
                        city = cleanCity ?: "Dar es Salaam"
                    )
                }
                return@withContext auth
            }
            throw Exception(
                extractApiErrorFromText(
                    rawBody,
                    fallbackEn = "Invalid or expired verification code.",
                    fallbackSw = "Msimbo wa uthibitisho si sahihi au muda wake umeisha."
                )
            )
        }
        val response: ApiResponseWrapper<AuthResponse> = json.decodeFromString(rawBody)
        val auth = response.data ?: throw Exception(
            sanitizeUserError(response.message, "Registration failed.", "Usajili umeshindikana.")
        )
        authToken = auth.token
        currentUser = auth.user
        auth
    }

    suspend fun authenticateWithGoogle(
        idToken: String? = null,
        accessToken: String? = null,
        email: String? = null,
        fullName: String? = null,
        googleSub: String? = null,
        role: String = "CUSTOMER",
        shopName: String? = null,
        areaStreet: String? = null,
        city: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        phoneNumber: String? = null
    ): AuthResponse = withContext(Dispatchers.Default) {
        val isSw = MtanavLocale.current == AppLanguage.SW
        val cleanArea = areaStreet?.trim()?.takeIf { it.isNotBlank() }
        if (role.equals("BUSINESS_OWNER", ignoreCase = true)) {
            saveSignupShopProfile(
                shopName = shopName,
                areaStreet = cleanArea,
                city = city,
                phoneNumber = phoneNumber,
                latitude = latitude,
                longitude = longitude
            )
        }
        val req = GoogleAuthRequestDto(
            idToken = idToken,
            accessToken = accessToken,
            email = email?.trim()?.takeIf { it.isNotBlank() },
            fullName = fullName?.trim()?.takeIf { it.isNotBlank() },
            googleSub = googleSub?.takeIf { it.isNotBlank() },
            role = role,
            shopName = shopName?.trim()?.takeIf { it.isNotBlank() },
            area = cleanArea,
            areaStreet = cleanArea,
            city = city?.trim()?.takeIf { it.isNotBlank() },
            latitude = latitude,
            longitude = longitude,
            phoneNumber = phoneNumber?.trim()?.takeIf { it.isNotBlank() }
        )
        val httpResponse = try {
            client.post("$baseUrl/auth/google") {
                contentType(ContentType.Application.Json)
                setBody(req)
            }
        } catch (_: Throwable) {
            throw Exception(
                if (isSw) "Imeshindwa kuunganisha na mtandao kwa Google Sign-In. Angalia intaneti yako."
                else "Could not connect to CAMPNAV server for Google Sign-In. Check your internet connection."
            )
        }
        val rawBody = try { httpResponse.bodyAsText() } catch (_: Throwable) { "" }
        if (!httpResponse.status.isSuccess()) {
            if (isMissingEndpointResponse(httpResponse.status, rawBody)) {
                val cleanEmail = email?.trim()?.lowercase()?.takeIf { it.contains("@") }
                    ?: throw Exception(
                        if (isSw) "Ingia na Google haipatikani kwa muda. Tafadhali weka barua pepe au namba ya simu."
                        else "Google Sign-In is temporarily unavailable. Please use email/password or phone signup."
                    )
                val resolvedName = fullName?.trim()?.takeIf { it.isNotBlank() } ?: cleanEmail.substringBefore("@")
                val regBody = buildMap<String, String> {
                    put("email", cleanEmail)
                    put("password", generateFallbackPassword())
                    put("fullName", resolvedName)
                    put("role", role)
                    phoneNumber?.trim()?.takeIf { it.isNotBlank() }?.let { put("phoneNumber", it) }
                }
                val auth = try {
                    register(regBody)
                } catch (e: Exception) {
                    val m = e.message?.lowercase().orEmpty()
                    if (m.contains("already") || m.contains("in use")) {
                        throw Exception(
                            if (isSw) "Akaunti ya $cleanEmail tayari ipo. Tafadhali ingia kwa Nenosiri lako."
                            else "An account for $cleanEmail already exists. Please sign in with your password."
                        )
                    }
                    throw e
                }
                if (role.equals("BUSINESS_OWNER", ignoreCase = true) && !shopName.isNullOrBlank()) {
                    createBusinessAfterAuth(
                        token = auth.token,
                        shopName = shopName,
                        areaStreet = cleanArea,
                        phoneNumber = phoneNumber,
                        latitude = latitude,
                        longitude = longitude,
                        city = city ?: "Dar es Salaam"
                    )
                }
                return@withContext auth
            }
            throw Exception(
                extractApiErrorFromText(
                    rawBody,
                    fallbackEn = "Google Sign-In failed. Please try again.",
                    fallbackSw = "Kuingia na Google kumeshindikana. Tafadhali jaribu tena."
                )
            )
        }
        val response: ApiResponseWrapper<AuthResponse> = json.decodeFromString(rawBody)
        val auth = response.data ?: throw Exception(
            sanitizeUserError(response.message, "Google Sign-In failed.", "Kuingia na Google kumeshindikana.")
        )
        authToken = auth.token
        currentUser = auth.user
        auth
    }

    suspend fun resetPasswordWithOtp(
        phoneNumber: String,
        code: String,
        newPassword: String
    ): AuthResponse = withContext(Dispatchers.Default) {
        val isSw = MtanavLocale.current == AppLanguage.SW
        val httpResponse = try {
            client.post("$baseUrl/auth/password/reset") {
                contentType(ContentType.Application.Json)
                setBody(mapOf("phoneNumber" to phoneNumber, "code" to code, "newPassword" to newPassword))
            }
        } catch (_: Throwable) {
            throw Exception(
                if (isSw) "Imeshindwa kuunganisha na mtandao kuweka upya nenosiri."
                else "Could not reach server to reset password."
            )
        }
        val rawBody = try { httpResponse.bodyAsText() } catch (_: Throwable) { "" }
        if (!httpResponse.status.isSuccess()) {
            if (isMissingEndpointResponse(httpResponse.status, rawBody)) {
                throw Exception(
                    if (isSw) "Huduma ya kuweka upya nenosiri kwa OTP haipatikani kwa muda."
                    else "Password reset via OTP is temporarily unavailable. Please try again shortly."
                )
            }
            throw Exception(
                extractApiErrorFromText(
                    rawBody,
                    fallbackEn = "Invalid or expired code.",
                    fallbackSw = "Msimbo si sahihi au muda wake umeisha."
                )
            )
        }
        val response: ApiResponseWrapper<AuthResponse> = json.decodeFromString(rawBody)
        val auth = response.data ?: throw Exception(
            sanitizeUserError(response.message, "Password reset failed.", "Imeshindwa kuweka upya nenosiri.")
        )
        authToken = auth.token
        currentUser = auth.user
        auth
    }

    suspend fun getMapBusinesses(
        productId: Long? = null,
        serviceId: Long? = null,
        query: String? = null,
        category: String? = null,
        subcategory: String? = null,
        minPrice: Double? = null,
        maxPrice: Double? = null,
        distanceKm: Double? = null,
        userLat: Double? = null,
        userLng: Double? = null,
        region: String? = null,
        district: String? = null,
        neighbourhood: String? = null,
        inStockOnly: Boolean? = null,
        verifiedOnly: Boolean? = null,
        promotionsOnly: Boolean? = null,
        minRating: Double? = null,
        availableNow: Boolean? = null,
        sort: SortOption? = null,
        keywords: List<String>? = null,
        listingType: String? = null,
        categoryId: String? = null,
        freeOnly: Boolean? = null,
        shipsNationwide: Boolean? = null,
        page: Int = 0,
        size: Int = 20,
        lat: Double? = null,
        lng: Double? = null,
        radiusKm: Double? = null
    ): List<BusinessMapDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<BusinessMapDto>> = client.get("$baseUrl/businesses/map") {
                parameter("page", page)
                parameter("size", size)
                val effLat = lat ?: userLat ?: ApiConfig.DEFAULT_LATITUDE
                val effLng = lng ?: userLng ?: ApiConfig.DEFAULT_LONGITUDE
                val effRadius = radiusKm ?: distanceKm
                parameter("lat", effLat)
                parameter("lng", effLng)
                parameter("userLat", effLat)
                parameter("userLng", effLng)
                if (effRadius != null) {
                    parameter("radiusKm", effRadius)
                    parameter("maxDistanceKm", effRadius)
                }

                productId?.let { parameter("productId", it) }
                serviceId?.let { parameter("serviceId", it) }
                query?.takeIf { it.isNotBlank() }?.let { parameter("query", it) }
                keywords?.takeIf { it.isNotEmpty() }?.let { parameter("keywords", it.joinToString(",")) }
                listingType?.takeIf { it.isNotBlank() }?.let { parameter("type", it) }
                (categoryId ?: category)?.takeIf { it.isNotBlank() }?.let { parameter("category", it) }
                subcategory?.takeIf { it.isNotBlank() }?.let { parameter("subcategory", it) }
                minPrice?.let { parameter("minPrice", it) }
                maxPrice?.let { parameter("maxPrice", it) }
                region?.takeIf { it.isNotBlank() && it != "All Regions" && it != "All Tanzania" }?.let { parameter("region", it) }
                district?.takeIf { it.isNotBlank() && it != "All Districts" }?.let { parameter("district", it) }
                neighbourhood?.takeIf { it.isNotBlank() }?.let {
                    parameter("area", it)
                    parameter("neighbourhood", it)
                }
                if (inStockOnly == true && listingType != "service") parameter("inStockOnly", true)
                if (freeOnly == true && listingType == "service") parameter("freeOnly", true)
                verifiedOnly?.takeIf { it }?.let { parameter("verifiedOnly", it) }
                promotionsOnly?.takeIf { it }?.let { parameter("promotionsOnly", it) }
                if (shipsNationwide == true) parameter("shipsNationwide", true)
                minRating?.let { parameter("minRating", it) }
                availableNow?.takeIf { it }?.let { parameter("availableNow", it) }
                sort?.takeIf { it != SortOption.NEAREST }?.let { parameter("sort", it.name) }
            }.body()
            val list = (response.data ?: emptyList())
                .filterNot { isLocallyUnpublished(it.id) }
                .map(::normalizeBusinessMapDto)
            list.forEach { biz ->
                businessNameCache[biz.id] = biz.name
                biz.phone?.takeIf { it.isNotBlank() }?.let { businessPhoneCache[biz.id] = it }
            }
            list
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val effRadius = radiusKm ?: distanceKm
            val fallback = getFallbackMapBusinesses(
                productId, serviceId, query, categoryId ?: category, subcategory, minPrice, maxPrice, effRadius,
                lat ?: userLat, lng ?: userLng, region, district, neighbourhood, inStockOnly, verifiedOnly,
                promotionsOnly, minRating, availableNow, sort, keywords, listingType, freeOnly, shipsNationwide
            ).filterNot { isLocallyUnpublished(it.id) }
            val pageSize = if (size <= 0) 20 else size
            val fromIndex = max(0, page) * pageSize
            if (fromIndex >= fallback.size) emptyList()
            else fallback.subList(fromIndex, min(fromIndex + pageSize, fallback.size))
        }
    }

    private fun normalizeBusinessMapDto(dto: BusinessMapDto): BusinessMapDto {
        if (!dto.category.isNullOrBlank() || dto.categories.isNotEmpty()) {
            val normType = dto.type.lowercase().let {
                when (it) {
                    "service", "services" -> "service"
                    "public", "public_place", "public_places" -> "public"
                    "both" -> "both"
                    else -> "product"
                }
            }
            val normCats = dto.categories.map { it.lowercase() }.ifEmpty {
                listOfNotNull(dto.category?.lowercase())
            }
            return dto.copy(
                type = normType,
                category = dto.category?.lowercase() ?: normCats.firstOrNull(),
                categories = normCats
            )
        }

        val known: Triple<String, String, List<String>>? = when (dto.id) {
            1L -> Triple("product", "home", listOf("home", "food"))
            2L -> Triple("product", "electronics", listOf("electronics", "phones"))
            3L -> Triple("product", "hardware", listOf("hardware", "home", "fashion"))
            4L -> Triple("service", "garage", listOf("garage"))
            5L -> Triple("both", "printing", listOf("printing", "repair", "salon", "electronics", "phones"))
            6L -> Triple("product", "fashion", listOf("fashion"))
            7L -> Triple("service", "salon", listOf("salon"))
            8L -> Triple("service", "financial", listOf("financial"))
            else -> null
        }
        if (known != null) {
            return dto.copy(type = known.first, category = known.second, categories = known.third)
        }

        val hay = "${dto.name} ${dto.matchingItemName.orEmpty()}".lowercase()
        val serviceTerms = listOf("garage", "car wash", "salon", "barber", "wakala", "bank", "financial", "clinic", "hospital", "pharmacy", "laundry", "printing", "repair", "delivery", "plumber")
        val productTerms = listOf("shop", "store", "electronics", "household", "kitchen", "hardware", "fashion", "shoes", "grocery", "groceries", "supermarket", "boutique", "phones", "charger", "rice", "spoon")
        val hasSrv = serviceTerms.any { hay.contains(it) }
        val hasProd = productTerms.any { hay.contains(it) }
        val resolvedType = when {
            hasSrv && hasProd -> "both"
            hasSrv -> "service"
            else -> "product"
        }
        val matchedCats = buildList {
            if (resolvedType == "service" || resolvedType == "both") {
                MtanavTaxonomy.BroadServiceCategories.forEach { cat ->
                    if (cat.keywords.any { hay.contains(it.lowercase()) }) add(cat.id)
                }
            }
            if (resolvedType == "product" || resolvedType == "both") {
                MtanavTaxonomy.BroadProductCategories.forEach { cat ->
                    if (cat.keywords.any { hay.contains(it.lowercase()) }) add(cat.id)
                }
            }
        }.distinct().ifEmpty { listOf(if (resolvedType == "service") "garage" else "home") }

        return dto.copy(
            type = resolvedType,
            category = matchedCats.first(),
            categories = matchedCats
        )
    }

    suspend fun getSearchSuggestions(query: String): List<SearchSuggestionDto> = withContext(Dispatchers.Default) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        try {
            val response: ApiResponseWrapper<List<SearchSuggestionDto>> = client.get("$baseUrl/search/suggestions") {
                parameter("q", trimmed)
            }.body()
            val list = response.data ?: emptyList()
            if (list.isNotEmpty()) list else getFallbackSearchSuggestions(trimmed)
        } catch (e: Exception) {
            getFallbackSearchSuggestions(trimmed)
        }
    }

    private fun getFallbackSearchSuggestions(query: String): List<SearchSuggestionDto> {
        val q = query.trim().lowercase()
        val list = mutableListOf<SearchSuggestionDto>()

        // Products
        val products = listOf(
            SearchSuggestionDto(1, "Charger", "PRODUCT", "https://images.unsplash.com/photo-1583863788434-e58a36330cf0?w=500", 18000.0, 2, "Demo Electronics Store (Mlimani)", "IN_STOCK", 4),
            SearchSuggestionDto(2, "Phone Charger", "PRODUCT", "https://images.unsplash.com/photo-1583863788434-e58a36330cf0?w=500", 22000.0, 2, "Demo Electronics Store (Mlimani)", "IN_STOCK", 4),
            SearchSuggestionDto(3, "Type-C Fast Charger", "PRODUCT", "https://images.unsplash.com/photo-1583863788434-e58a36330cf0?w=500", 25000.0, 5, "Demo Printing & Tech Hub (Posta)", "IN_STOCK", 4),
            SearchSuggestionDto(4, "Smartphone Pro 256GB", "PRODUCT", "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=500", 1500000.0, 2, "Demo Electronics Store (Mlimani)", "IN_STOCK", 3),
            SearchSuggestionDto(5, "Kyela Super Rice 5kg", "PRODUCT", "https://images.unsplash.com/photo-1586201375761-83865001e31c?w=500", 18500.0, 1, "Demo Household Shop (Kariakoo)", "IN_STOCK", 2),
            SearchSuggestionDto(6, "Stainless Steel Spoon Set", "PRODUCT", "https://images.unsplash.com/photo-1584308666744-24d5c474f2ae?w=500", 15000.0, 1, "Demo Household Shop (Kariakoo)", "IN_STOCK", 1),
            SearchSuggestionDto(7, "Genuine Leather Shoes", "PRODUCT", "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=500", 45000.0, 3, "Demo Kitchen & Hardware (Sinza)", "IN_STOCK", 5)
        )

        for (p in products) {
            if (list.size >= 8) break
            if (p.name.lowercase().contains(q) || p.type.lowercase().contains(q) || (p.businessName?.lowercase()?.contains(q) == true)) {
                list.add(p)
            }
        }

        // Services
        val services = listOf(
            SearchSuggestionDto(10, "Phone Charging Service", "SERVICE", "https://images.unsplash.com/photo-1597740985671-2a8a3b80502e?w=500", 2000.0, 5, "Demo Printing & Tech Hub (Posta)", "AVAILABLE", 7),
            SearchSuggestionDto(11, "Phone & Screen Repair", "SERVICE", "https://images.unsplash.com/photo-1597740985671-2a8a3b80502e?w=500", 35000.0, 5, "Demo Printing & Tech Hub (Posta)", "AVAILABLE", 7),
            SearchSuggestionDto(12, "Auto Garage & Engine Repair", "SERVICE", "https://images.unsplash.com/photo-1517524008697-84bbe3c3fd98?w=500", 80000.0, 4, "Demo Auto Garage & Car Wash", "AVAILABLE", 2),
            SearchSuggestionDto(13, "Premium Car Wash & Polish", "SERVICE", "https://images.unsplash.com/photo-1520340356584-f9917d1beb6d?w=500", 25000.0, 4, "Demo Auto Garage & Car Wash", "AVAILABLE", 9),
            SearchSuggestionDto(14, "Beauty Salon & Hair Styling", "SERVICE", "https://images.unsplash.com/photo-1560066984-138dadb4c035?w=500", 25000.0, 7, "Demo Beauty Salon & Spa", "AVAILABLE", 4)
        )

        for (s in services) {
            if (list.size >= 8) break
            if (s.name.lowercase().contains(q) || s.type.lowercase().contains(q) || (s.businessName?.lowercase()?.contains(q) == true)) {
                list.add(s)
            }
        }

        // Businesses
        val businesses = listOf(
            SearchSuggestionDto(20, "Charger Shop (Posta Tech)", "BUSINESS", "https://images.unsplash.com/photo-1441986300917-64674bd600d8?w=500", null, 5, "Samora Tower, Posta, Dar es Salaam", "OPEN", 5),
            SearchSuggestionDto(21, "Demo Electronics Store (Mlimani)", "BUSINESS", "https://images.unsplash.com/photo-1526738549149-8e07eca6c147?w=500", null, 2, "Mlimani City Mall, Dar es Salaam", "OPEN", 2),
            SearchSuggestionDto(22, "Demo Household Shop (Kariakoo)", "BUSINESS", "https://images.unsplash.com/photo-1555529669-e69e7aa0ba9a?w=500", null, 1, "Swahili Street, Kariakoo, Dar es Salaam", "OPEN", 1),
            SearchSuggestionDto(23, "Demo Auto Garage & Car Wash (Mikocheni)", "BUSINESS", "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=500", null, 4, "Mikocheni B, Dar es Salaam", "OPEN", 4)
        )

        for (b in businesses) {
            if (list.size >= 8) break
            if (b.name.lowercase().contains(q) || b.type.lowercase().contains(q) || (b.businessName?.lowercase()?.contains(q) == true)) {
                list.add(b)
            }
        }

        return list
    }

    suspend fun getQuickProducts(): List<QuickProductDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<QuickProductDto>> = client.get("$baseUrl/products/quick").body()
            val list = response.data ?: emptyList()
            if (list.size == 5) list else getFallbackQuickProducts()
        } catch (e: Exception) {
            getFallbackQuickProducts()
        }
    }

    private fun getFallbackQuickProducts(): List<QuickProductDto> = listOf(
        QuickProductDto(1, "Spoon", "🥄", "Stainless Steel Kitchen Spoons"),
        QuickProductDto(2, "Rice", "🍚", "Super Grade Kyela Rice"),
        QuickProductDto(3, "Phone", "📱", "Smartphones & Mobile Devices"),
        QuickProductDto(4, "Charger", "🔌", "Fast USB & Type-C Chargers"),
        QuickProductDto(5, "Shoes", "👟", "Footwear & Leather Shoes")
    )

    suspend fun getQuickServices(): List<CategoryDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<CategoryDto>> = client.get("$baseUrl/services/quick").body()
            val list = response.data ?: emptyList()
            if (list.size == 5) list else getFallbackQuickServices()
        } catch (e: Exception) {
            getFallbackQuickServices()
        }
    }

    private fun getFallbackQuickServices(): List<CategoryDto> = listOf(
        CategoryDto(id = 1, entityType = "SERVICE", level = 1, nameEn = "Banking", nameSw = "Benki", name = "Banking", icon = "🏦", description = "Commercial Banking & Financial Services"),
        CategoryDto(id = 2, entityType = "SERVICE", level = 1, nameEn = "Garage", nameSw = "Gereji", name = "Garage", icon = "🔧", description = "Vehicle Repair & Engine Services"),
        CategoryDto(id = 9, entityType = "SERVICE", level = 1, nameEn = "Car Wash", nameSw = "Kuosha Gari", name = "Car Wash", icon = "🚗", description = "Auto Wash & Detailing"),
        CategoryDto(id = 4, entityType = "SERVICE", level = 1, nameEn = "Salon", nameSw = "Saluni", name = "Salon", icon = "💇", description = "Hair Styling & Beauty Care"),
        CategoryDto(id = 7, entityType = "SERVICE", level = 1, nameEn = "Phone Repair", nameSw = "Fundi Simu", name = "Phone Repair", icon = "📱", description = "Screen & Battery Repairs")
    )

    suspend fun getAllProducts(): List<ProductDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<ProductDto>> = client.get("$baseUrl/products").body()
            response.data ?: getFallbackAllProducts()
        } catch (e: Exception) {
            getFallbackAllProducts()
        }
    }

    private fun getFallbackAllProducts(): List<ProductDto> = listOf(
        ProductDto(3, "Phones", true, "📱", "Smartphones & Mobile Devices", 3),
        ProductDto(5, "Shoes", true, "👟", "Leather & Casual Footwear", 4),
        ProductDto(2, "Rice", true, "🍚", "Grade 1 Aromatic Rice", 2),
        ProductDto(4, "Chargers", true, "🔌", "Fast USB & Type-C Chargers", 3),
        ProductDto(6, "Clothes", false, "👕", "Shirts, Trousers & Apparel", 4),
        ProductDto(7, "Laptops", false, "💻", "Notebooks & Computing Devices", 3),
        ProductDto(8, "Furniture", false, "🪑", "Office Chairs & Home Furniture", 5),
        ProductDto(1, "Spoon", false, "🥄", "Stainless Steel Kitchen Spoons", 1)
    )

    private val rootCategoriesCache = mutableMapOf<String, List<CategoryDto>>()
    private val childrenCache = mutableMapOf<Long, List<CategoryDto>>()

    fun getCachedChildren(parentId: Long): List<CategoryDto>? = childrenCache[parentId]

    suspend fun getCategoryRoots(entityType: String = "PRODUCT"): List<CategoryDto> = withContext(Dispatchers.Default) {
        val key = entityType.trim().uppercase()
        rootCategoriesCache[key]?.let { return@withContext it }

        try {
            val response: ApiResponseWrapper<List<CategoryDto>> = client.get("$baseUrl/categories/roots") {
                parameter("entityType", key)
            }.body()
            val list = response.data ?: emptyList()
            if (list.isNotEmpty()) {
                rootCategoriesCache[key] = list
            }
            if (list.isNotEmpty()) list else getFallbackRoots(key)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            getFallbackRoots(key)
        }
    }

    suspend fun getCategoryChildren(parentId: Long): List<CategoryDto> = withContext(Dispatchers.Default) {
        childrenCache[parentId]?.let { return@withContext it }

        try {
            val response: ApiResponseWrapper<List<CategoryDto>> = client.get("$baseUrl/categories/$parentId/children").body()
            val list = response.data ?: emptyList()
            childrenCache[parentId] = list
            list
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun searchCategories(query: String, limit: Int = 15): List<CategoryDto> = withContext(Dispatchers.Default) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        try {
            val response: ApiResponseWrapper<List<CategoryDto>> = client.get("$baseUrl/categories/search") {
                parameter("q", q)
                parameter("limit", limit.coerceIn(1, 15))
            }.body()
            response.data ?: emptyList()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun getFallbackRoots(entityType: String): List<CategoryDto> {
        return when (entityType) {
            "SERVICE" -> MtanavTaxonomy.BroadServiceCategories.mapIndexed { idx, c ->
                CategoryDto(id = (idx + 13).toLong(), parentId = null, entityType = "SERVICE", level = 1, nameEn = c.nameEn, nameSw = c.nameSw, searchKeywords = c.keywords.joinToString(","))
            }
            "PUBLIC" -> MtanavTaxonomy.BroadPublicCategories.mapIndexed { idx, c ->
                CategoryDto(id = (idx + 25).toLong(), parentId = null, entityType = "PUBLIC", level = 1, nameEn = c.nameEn, nameSw = c.nameSw, searchKeywords = c.keywords.joinToString(","))
            }
            else -> MtanavTaxonomy.BroadProductCategories.mapIndexed { idx, c ->
                CategoryDto(id = (idx + 1).toLong(), parentId = null, entityType = "PRODUCT", level = 1, nameEn = c.nameEn, nameSw = c.nameSw, searchKeywords = c.keywords.joinToString(","))
            }
        }
    }

    suspend fun getAllServices(): List<CategoryDto> = getCategoryRoots("SERVICE")

    suspend fun getServices(): List<CategoryDto> = getAllServices()

    private fun getFallbackServices(): List<CategoryDto> = getFallbackRoots("SERVICE")

    suspend fun getBusinessProducts(
        businessId: Long,
        includeDrafts: Boolean = false
    ): List<BusinessProductDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<BusinessProductDto>> = client.get("$baseUrl/businesses/$businessId/products") {
                if (includeDrafts) parameter("includeDrafts", true)
            }.body()
            (response.data ?: emptyList())
                .map(::applyProductOverlay)
                .filter { includeDrafts || it.isPublished }
        } catch (e: Exception) {
            val userAdded = mockProducts.filter { it.businessId == businessId }
            val defaultList = when (businessId) {
                1L -> listOf(
                    BusinessProductDto(
                        id = 1, businessId = 1, businessName = "Kariakoo Wholesale Fashion & Shoes",
                        productId = 1, productName = "Nike Air Force 1 '07 All White",
                        productDescription = "Original Nike Air Force 1 all-white sneakers with durable rubber sole and genuine leather upper.",
                        sku = "NK-AF1-WHT", price = 95000.0, salePrice = 71250.0,
                        imageUrl = "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=500",
                        imageUrls = listOf("https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=500"),
                        category = "fashion", subcategory = "shoes", condition = "BRAND_NEW",
                        specs = listOf(ProductSpecDto("Size", "40-44"), ProductSpecDto("Material", "Genuine Leather"), ProductSpecDto("Condition", "Brand New Boxed")),
                        variants = listOf(ProductVariantDto(1, "Size 40", 1, "pair", 71250.0, 20), ProductVariantDto(2, "Size 42", 1, "pair", 71250.0, 15))
                    ),
                    BusinessProductDto(
                        id = 2, businessId = 1, businessName = "Kariakoo Wholesale Fashion & Shoes",
                        productId = 2, productName = "Men's Kitenge Slim Fit Formal Shirt",
                        productDescription = "100% African cotton Kitenge long sleeve shirt tailored for formal and cultural events.",
                        sku = "KTG-MEN-01", price = 45000.0, salePrice = 36000.0,
                        imageUrl = "https://images.unsplash.com/photo-1596755094514-f87e34085b2c?w=500",
                        imageUrls = listOf("https://images.unsplash.com/photo-1596755094514-f87e34085b2c?w=500"),
                        category = "fashion", subcategory = "men", condition = "BRAND_NEW",
                        specs = listOf(ProductSpecDto("Fabric", "100% African Cotton"), ProductSpecDto("Fit", "Slim Fit"), ProductSpecDto("Pattern", "Kitenge Print")),
                        variants = listOf(ProductVariantDto(3, "Size L", 1, "pcs", 36000.0, 30), ProductVariantDto(4, "Size XL", 1, "pcs", 36000.0, 25))
                    )
                )
                2L -> listOf(
                    BusinessProductDto(
                        id = 3, businessId = 2, businessName = "Mlimani Tech Hub & Electronics",
                        productId = 3, productName = "HP EliteBook 840 G6 Laptop",
                        productDescription = "High performance laptop with Core i7 8th Gen, 16GB RAM, 512GB SSD, 14 inch FHD Display.",
                        sku = "HP-840-G6", price = 850000.0, salePrice = 680000.0,
                        imageUrl = "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=500",
                        imageUrls = listOf("https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=500"),
                        category = "electronics", subcategory = "laptops", condition = "REFURBISHED",
                        specs = listOf(ProductSpecDto("Processor", "Intel Core i7 8th Gen"), ProductSpecDto("RAM", "16GB DDR4"), ProductSpecDto("Storage", "512GB NVMe SSD")),
                        variants = listOf(ProductVariantDto(5, "16GB RAM / 512GB SSD", 1, "unit", 680000.0, 10))
                    ),
                    BusinessProductDto(
                        id = 4, businessId = 2, businessName = "Mlimani Tech Hub & Electronics",
                        productId = 4, productName = "iPhone 13 128GB (Clean Used)",
                        productDescription = "6.1 inch Super Retina XDR OLED display, A15 Bionic chip, 128GB storage, 88% Battery Health.",
                        sku = "APL-IP13-128", price = 1350000.0, salePrice = 1250000.0,
                        imageUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=500",
                        imageUrls = listOf("https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=500"),
                        category = "phones", subcategory = "smartphones", condition = "USED",
                        specs = listOf(ProductSpecDto("Storage", "128GB"), ProductSpecDto("Battery Health", "88% Original"), ProductSpecDto("FaceID", "Fully Working")),
                        variants = listOf(ProductVariantDto(6, "128GB Blue", 1, "unit", 1250000.0, 8))
                    )
                )
                3L -> listOf(
                    BusinessProductDto(
                        id = 5, businessId = 3, businessName = "Sinza Mori Hardware & Home Supplies",
                        productId = 5, productName = "Twiga Extra Cement 50kg (Grade 42.5)",
                        productDescription = "Heavy duty portland cement for structural concrete, foundations, and bricklaying.",
                        sku = "TWG-CMT-50", price = 21500.0, salePrice = 21000.0,
                        imageUrl = "https://images.unsplash.com/photo-1581235720704-06d3acfcb36f?w=500",
                        imageUrls = listOf("https://images.unsplash.com/photo-1581235720704-06d3acfcb36f?w=500"),
                        category = "hardware", subcategory = "cement", condition = "BRAND_NEW",
                        specs = listOf(ProductSpecDto("Weight", "50kg Bag"), ProductSpecDto("Grade", "42.5 N/mm²"), ProductSpecDto("Usage", "Structural Concrete & Masonry")),
                        variants = listOf(ProductVariantDto(7, "50kg Bag", 1, "bag", 21000.0, 500))
                    )
                )
                else -> emptyList()
            }
            (defaultList + userAdded)
                .map(::applyProductOverlay)
                .filter { includeDrafts || it.isPublished }
        }
    }

    suspend fun getBusinessServices(businessId: Long): List<BusinessServiceDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<BusinessServiceDto>> = client.get("$baseUrl/businesses/$businessId/services").body()
            response.data ?: emptyList()
        } catch (_: Throwable) {
            val userAdded = mockServices.filter { it.businessId == businessId }
            val defaultList = if (businessId == 4L) {
                listOf(
                    BusinessServiceDto(
                        id = 1,
                        businessId = 4L,
                        businessName = "Demo Auto Garage & Car Wash (Mikocheni)",
                        serviceId = 9,
                        serviceName = "Car Wash & Polish",
                        serviceIcon = "",
                        serviceDescription = "Full exterior wash, interior vacuuming and body wax polish.",
                        price = 25000.0,
                        durationMinutes = 45,
                        available = true
                    )
                )
            } else {
                emptyList()
            }
            defaultList + userAdded
        }
    }

    suspend fun createProduct(
        businessId: Long,
        businessName: String,
        name: String,
        description: String,
        price: Double,
        stock: Int,
        variants: List<ProductVariantDto>,
        isNegotiable: Boolean = false,
        imageUrl: String? = null,
        category: String? = null,
        deliveryFee: Double? = null,
        subcategory: String? = null,
        isPublished: Boolean = true,
        condition: String? = null,
        specs: List<ProductSpecDto> = emptyList()
    ): BusinessProductDto = withContext(Dispatchers.Default) {
        val cleanSpecs = specs.filter { it.key.isNotBlank() && it.value.isNotBlank() }
        if (!authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            val httpResponse = try {
                client.post("$baseUrl/businesses/$businessId/products") {
                    contentType(ContentType.Application.Json)
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                    setBody(
                        UpsertProductRequest(
                            name = name,
                            price = price,
                            isNegotiable = isNegotiable,
                            category = category,
                            subcategory = subcategory,
                            availableQuantity = stock,
                            deliveryFee = deliveryFee,
                            description = description,
                            imageUrl = imageUrl,
                            isPublished = isPublished,
                            condition = condition?.takeIf { it.isNotBlank() },
                            specs = cleanSpecs
                        )
                    )
                }
            } catch (_: Throwable) {
                null
            }
            if (httpResponse != null) {
                if (!httpResponse.status.isSuccess()) {
                    throw Exception(extractApiError(httpResponse, "Could not add product"))
                }
                val wrapped: ApiResponseWrapper<BusinessProductDto> = httpResponse.body()
                if (wrapped.data != null) {
                    val saved = wrapped.data.copy(
                        isPublished = isPublished,
                        condition = condition?.takeIf { it.isNotBlank() } ?: wrapped.data.condition,
                        specs = if (cleanSpecs.isNotEmpty()) cleanSpecs else wrapped.data.specs
                    )
                    productOverlayCache["$businessId:${saved.id}"] = LocalProductOverlay(
                        isPublished = isPublished,
                        condition = condition?.takeIf { it.isNotBlank() },
                        specs = cleanSpecs
                    )
                    persistProductOverlays()
                    return@withContext saved
                }
            }
        }
        val newProduct = BusinessProductDto(
            id = (mockProducts.size + 100).toLong(),
            businessId = businessId,
            businessName = businessName,
            productId = 99,
            productName = name,
            productDescription = description,
            price = price,
            availableQuantity = stock,
            availabilityStatus = if (stock <= 0) "OUT_OF_STOCK" else "IN_STOCK",
            isNegotiable = isNegotiable,
            category = category,
            subcategory = subcategory,
            deliveryFee = deliveryFee,
            imageUrl = imageUrl,
            variants = variants,
            isPublished = isPublished,
            condition = condition?.takeIf { it.isNotBlank() },
            specs = cleanSpecs
        )
        productOverlayCache["$businessId:${newProduct.id}"] = LocalProductOverlay(
            isPublished = isPublished,
            condition = condition?.takeIf { it.isNotBlank() },
            specs = cleanSpecs
        )
        persistProductOverlays()
        mockProducts.add(newProduct)
        newProduct
    }

    suspend fun updateProduct(
        productId: Long,
        name: String,
        description: String,
        price: Double,
        stock: Int,
        variants: List<ProductVariantDto>,
        isNegotiable: Boolean = false,
        imageUrl: String? = null,
        businessId: Long = 0L,
        category: String? = null,
        deliveryFee: Double? = null,
        isPublished: Boolean? = null,
        condition: String? = null,
        specs: List<ProductSpecDto>? = null,
        subcategory: String? = null
    ): BusinessProductDto = withContext(Dispatchers.Default) {
        val cleanSpecs = specs?.filter { it.key.isNotBlank() && it.value.isNotBlank() }
        val prevOverlay = productOverlayCache["$businessId:$productId"]
        val resolvedPublished = isPublished ?: prevOverlay?.isPublished ?: true
        val resolvedCondition = if (condition != null) condition.takeIf { it.isNotBlank() } else prevOverlay?.condition
        val resolvedSpecs = cleanSpecs ?: prevOverlay?.specs ?: emptyList()

        if (businessId > 0L && !authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            val httpResponse = try {
                client.put("$baseUrl/businesses/$businessId/products/$productId") {
                    contentType(ContentType.Application.Json)
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                    setBody(
                        UpsertProductRequest(
                            name = name,
                            price = price,
                            isNegotiable = isNegotiable,
                            category = category,
                            subcategory = subcategory,
                            availableQuantity = stock,
                            deliveryFee = deliveryFee,
                            description = description,
                            imageUrl = imageUrl,
                            isPublished = resolvedPublished,
                            condition = resolvedCondition,
                            specs = resolvedSpecs
                        )
                    )
                }
            } catch (_: Throwable) {
                null
            }
            if (httpResponse != null) {
                if (!httpResponse.status.isSuccess()) {
                    throw Exception(extractApiError(httpResponse, "Could not update product"))
                }
                val wrapped: ApiResponseWrapper<BusinessProductDto> = httpResponse.body()
                if (wrapped.data != null) {
                    val saved = wrapped.data.copy(
                        isPublished = resolvedPublished,
                        condition = resolvedCondition ?: wrapped.data.condition,
                        specs = if (resolvedSpecs.isNotEmpty()) resolvedSpecs else wrapped.data.specs
                    )
                    productOverlayCache["$businessId:$productId"] = LocalProductOverlay(
                        isPublished = resolvedPublished,
                        condition = resolvedCondition,
                        specs = resolvedSpecs
                    )
                    persistProductOverlays()
                    return@withContext saved
                }
            }
        }
        productOverlayCache["$businessId:$productId"] = LocalProductOverlay(
            isPublished = resolvedPublished,
            condition = resolvedCondition,
            specs = resolvedSpecs
        )
        persistProductOverlays()
        val idx = mockProducts.indexOfFirst { it.id == productId }
        if (idx != -1) {
            val old = mockProducts[idx]
            val updated = old.copy(
                productName = name,
                productDescription = description,
                price = price,
                availableQuantity = stock,
                availabilityStatus = if (stock <= 0) "OUT_OF_STOCK" else "IN_STOCK",
                isNegotiable = isNegotiable,
                category = category ?: old.category,
                subcategory = subcategory ?: old.subcategory,
                deliveryFee = deliveryFee ?: old.deliveryFee,
                imageUrl = imageUrl ?: old.imageUrl,
                variants = variants,
                isPublished = resolvedPublished,
                condition = resolvedCondition,
                specs = resolvedSpecs
            )
            mockProducts[idx] = updated
            updated
        } else {
            BusinessProductDto(
                id = productId,
                businessId = businessId,
                businessName = "",
                productId = productId,
                productName = name,
                productDescription = description,
                price = price,
                availableQuantity = stock,
                availabilityStatus = if (stock <= 0) "OUT_OF_STOCK" else "IN_STOCK",
                isNegotiable = isNegotiable,
                category = category,
                subcategory = subcategory,
                deliveryFee = deliveryFee,
                imageUrl = imageUrl,
                variants = variants,
                isPublished = resolvedPublished,
                condition = resolvedCondition,
                specs = resolvedSpecs
            )
        }
    }

    suspend fun deleteProduct(productId: Long, businessId: Long = 0L): Boolean = withContext(Dispatchers.Default) {
        if (businessId > 0L && !authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            try {
                val res = client.delete("$baseUrl/businesses/$businessId/products/$productId") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }
                if (res.status.isSuccess()) {
                    mockProducts.removeAll { it.id == productId }
                    return@withContext true
                }
            } catch (_: Throwable) {
                // fallback
            }
        }
        mockProducts.removeAll { it.id == productId }
        true
    }

    suspend fun duplicateProduct(productId: Long): BusinessProductDto = withContext(Dispatchers.Default) {
        val original = mockProducts.firstOrNull { it.id == productId }
            ?: throw Exception("Product not found")
        val copy = original.copy(
            id = (mockProducts.size + 101).toLong(),
            productName = "${original.productName} (Copy)"
        )
        mockProducts.add(copy)
        copy
    }

    suspend fun createService(
        businessId: Long,
        businessName: String,
        name: String,
        description: String,
        price: Double,
        durationMinutes: Int,
        serviceIcon: String? = null,
        isNegotiable: Boolean = false,
        category: String? = null,
        imageUrl: String? = null,
        subcategory: String? = null
    ): BusinessServiceDto = withContext(Dispatchers.Default) {
        if (!authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            val httpResponse = try {
                client.post("$baseUrl/businesses/$businessId/services") {
                    contentType(ContentType.Application.Json)
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                    setBody(
                        UpsertServiceRequest(
                            name = name,
                            price = price,
                            isNegotiable = isNegotiable,
                            category = category,
                            subcategory = subcategory,
                            durationMinutes = durationMinutes,
                            description = description,
                            imageUrl = imageUrl,
                            available = true
                        )
                    )
                }
            } catch (_: Throwable) {
                null
            }
            if (httpResponse != null) {
                if (!httpResponse.status.isSuccess()) {
                    throw Exception(extractApiError(httpResponse, "Could not add service"))
                }
                val wrapped: ApiResponseWrapper<BusinessServiceDto> = httpResponse.body()
                if (wrapped.data != null) return@withContext wrapped.data
            }
        }
        val newService = BusinessServiceDto(
            id = (mockServices.size + 100).toLong(),
            businessId = businessId,
            businessName = businessName,
            serviceId = 99,
            serviceName = name,
            serviceDescription = description,
            price = price,
            durationMinutes = durationMinutes,
            serviceIcon = serviceIcon,
            available = true,
            isNegotiable = isNegotiable,
            category = category,
            subcategory = subcategory,
            imageUrl = imageUrl
        )
        mockServices.add(newService)
        newService
    }

    suspend fun updateService(
        serviceId: Long,
        name: String,
        description: String,
        price: Double,
        durationMinutes: Int,
        serviceIcon: String? = null,
        businessId: Long = 0L,
        isNegotiable: Boolean = false,
        category: String? = null,
        imageUrl: String? = null,
        subcategory: String? = null
    ): BusinessServiceDto = withContext(Dispatchers.Default) {
        if (businessId > 0L && !authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            val httpResponse = try {
                client.put("$baseUrl/businesses/$businessId/services/$serviceId") {
                    contentType(ContentType.Application.Json)
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                    setBody(
                        UpsertServiceRequest(
                            name = name,
                            price = price,
                            isNegotiable = isNegotiable,
                            category = category,
                            subcategory = subcategory,
                            durationMinutes = durationMinutes,
                            description = description,
                            imageUrl = imageUrl,
                            available = true
                        )
                    )
                }
            } catch (_: Throwable) {
                null
            }
            if (httpResponse != null) {
                if (!httpResponse.status.isSuccess()) {
                    throw Exception(extractApiError(httpResponse, "Could not update service"))
                }
                val wrapped: ApiResponseWrapper<BusinessServiceDto> = httpResponse.body()
                if (wrapped.data != null) return@withContext wrapped.data
            }
        }
        val idx = mockServices.indexOfFirst { it.id == serviceId }
        if (idx != -1) {
            val old = mockServices[idx]
            val updated = old.copy(
                serviceName = name,
                serviceDescription = description,
                price = price,
                durationMinutes = durationMinutes,
                serviceIcon = serviceIcon ?: old.serviceIcon,
                isNegotiable = isNegotiable,
                category = category ?: old.category,
                subcategory = subcategory ?: old.subcategory,
                imageUrl = imageUrl ?: old.imageUrl
            )
            mockServices[idx] = updated
            updated
        } else {
            BusinessServiceDto(
                id = serviceId,
                businessId = businessId,
                businessName = "",
                serviceId = serviceId,
                serviceName = name,
                serviceDescription = description,
                price = price,
                durationMinutes = durationMinutes,
                serviceIcon = serviceIcon,
                available = true,
                isNegotiable = isNegotiable,
                category = category,
                subcategory = subcategory,
                imageUrl = imageUrl
            )
        }
    }

    suspend fun deleteService(serviceId: Long, businessId: Long = 0L): Boolean = withContext(Dispatchers.Default) {
        if (businessId > 0L && !authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            try {
                val res = client.delete("$baseUrl/businesses/$businessId/services/$serviceId") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }
                if (res.status.isSuccess()) {
                    mockServices.removeAll { it.id == serviceId }
                    return@withContext true
                }
            } catch (_: Throwable) {
                // fallback
            }
        }
        mockServices.removeAll { it.id == serviceId }
        true
    }

    suspend fun duplicateService(serviceId: Long): BusinessServiceDto = withContext(Dispatchers.Default) {
        val original = mockServices.firstOrNull { it.id == serviceId }
            ?: throw Exception("Service not found")
        val copy = original.copy(
            id = (mockServices.size + 101).toLong(),
            serviceName = "${original.serviceName} (Copy)"
        )
        mockServices.add(copy)
        copy
    }

    suspend fun getMyBusinesses(): List<BusinessDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<BusinessDto>> = client.get("$baseUrl/businesses/owner") {
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }.body()
            val list = (response.data ?: emptyList()).map(::applyBusinessOverlay)
            list.forEach { biz ->
                businessCache[biz.id] = biz
                businessNameCache[biz.id] = biz.name
                biz.phone?.takeIf { it.isNotBlank() }?.let { businessPhoneCache[biz.id] = it }
            }
            list
        } catch (e: Exception) {
            (if (mockBusinesses.isNotEmpty()) mockBusinesses else getFallbackMyBusinesses()).map(::applyBusinessOverlay)
        }
    }

    suspend fun createBusiness(request: CreateBusinessRequest): BusinessDto = withContext(Dispatchers.Default) {
        val created = try {
            val response: ApiResponseWrapper<BusinessDto> = client.post("$baseUrl/businesses") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(request)
            }.body()
            response.data ?: throw Exception("Failed to create business")
        } catch (e: Exception) {
            BusinessDto(
                id = (mockBusinesses.size + 101).toLong(),
                ownerId = currentUser?.id ?: 2,
                name = request.name,
                description = request.description,
                phone = request.phone,
                email = request.email,
                verificationStatus = "UNVERIFIED",
                supportsDelivery = request.supportsDelivery,
                supportsPickup = request.supportsPickup,
                latitude = request.latitude,
                longitude = request.longitude,
                address = request.address,
                city = request.city,
                region = request.region,
                buildingName = request.buildingName,
                floor = request.floor,
                shopNumber = request.shopNumber,
                street = request.street,
                landmark = request.landmark,
                rating = 0.0,
                reviewCount = 0,
                paidPhotoAllowance = 0,
                imageUrls = emptyList()
            )
        }
        mockBusinesses.add(0, created)
        created
    }

    suspend fun getBusinessSettings(businessId: Long): BusinessSettingsDto = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<BusinessSettingsDto> = client.get("$baseUrl/businesses/$businessId/settings") {
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }.body()
            response.data ?: mockSettings.getOrPut(businessId) { BusinessSettingsDto(businessId = businessId) }
        } catch (e: Exception) {
            mockSettings.getOrPut(businessId) { BusinessSettingsDto(businessId = businessId) }
        }
    }

    suspend fun updateBusinessSettings(businessId: Long, settings: BusinessSettingsDto): BusinessSettingsDto = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<BusinessSettingsDto> = client.put("$baseUrl/businesses/$businessId/settings") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(settings)
            }.body()
            val updated = response.data ?: throw Exception("Failed to update settings")
            mockSettings[businessId] = updated
            updated
        } catch (e: Exception) {
            mockSettings[businessId] = settings
            settings
        }
    }

    suspend fun setBusinessPublished(
        businessId: Long,
        business: BusinessDto,
        published: Boolean
    ): BusinessDto = updateBusinessProfile(
        businessId = businessId,
        name = business.name,
        description = business.description,
        address = business.address,
        phone = business.phone,
        logoUrl = business.logoUrl,
        websiteUrl = business.websiteUrl,
        city = business.city,
        supportsDelivery = business.supportsDelivery,
        supportsPickup = business.supportsPickup,
        latitude = business.latitude,
        longitude = business.longitude,
        whatsapp = business.whatsapp,
        openingHours = business.openingHours,
        isPublished = published
    )

    suspend fun updateBusinessProfile(
        businessId: Long,
        name: String,
        description: String?,
        address: String,
        phone: String?,
        logoUrl: String?,
        websiteUrl: String? = null,
        city: String? = null,
        region: String? = null,
        supportsDelivery: Boolean = true,
        supportsPickup: Boolean = true,
        shipsNationwide: Boolean? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        whatsapp: String? = null,
        openingHours: String? = null,
        isPublished: Boolean? = null
    ): BusinessDto = withContext(Dispatchers.Default) {
        val prevOv = businessOverlayCache[businessId]
        val resolvedPublished = isPublished ?: prevOv?.isPublished ?: businessCache[businessId]?.isPublished ?: true
        val resolvedWhatsapp = whatsapp ?: prevOv?.whatsapp ?: businessCache[businessId]?.whatsapp ?: phone
        val resolvedHours = openingHours ?: prevOv?.openingHours ?: businessCache[businessId]?.openingHours
        val resolvedShipsNationwide = shipsNationwide ?: prevOv?.shipsNationwide ?: businessCache[businessId]?.shipsNationwide ?: false
        val resolvedCity = city?.takeIf { it.isNotBlank() } ?: prevOv?.city ?: businessCache[businessId]?.city ?: "Dar es Salaam"

        val payload = CreateBusinessRequest(
            name = name.ifBlank { businessCache[businessId]?.name ?: "My Shop" },
            description = description,
            phone = phone,
            websiteUrl = websiteUrl,
            supportsDelivery = supportsDelivery,
            supportsPickup = supportsPickup,
            shipsNationwide = resolvedShipsNationwide,
            latitude = latitude ?: businessCache[businessId]?.latitude ?: -6.8182,
            longitude = longitude ?: businessCache[businessId]?.longitude ?: 39.2778,
            address = address.ifBlank { businessCache[businessId]?.address ?: "Dar es Salaam" },
            city = resolvedCity,
            region = region?.takeIf { it.isNotBlank() } ?: businessCache[businessId]?.region,
            logoUrl = logoUrl,
            isPublished = resolvedPublished,
            whatsapp = resolvedWhatsapp,
            openingHours = resolvedHours
        )

        val updated = try {
            val response: ApiResponseWrapper<BusinessDto> = client.put("$baseUrl/businesses/$businessId") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(payload)
            }.body()
            val remote = response.data ?: throw Exception("Failed to update business")
            remote.copy(
                city = resolvedCity,
                isPublished = resolvedPublished,
                whatsapp = resolvedWhatsapp ?: remote.whatsapp,
                openingHours = resolvedHours ?: remote.openingHours,
                shipsNationwide = resolvedShipsNationwide
            )
        } catch (e: Exception) {
            val idx = mockBusinesses.indexOfFirst { it.id == businessId }
            if (idx != -1) {
                val old = mockBusinesses[idx]
                val newBiz = old.copy(
                    name = name,
                    description = description,
                    address = address,
                    phone = phone,
                    logoUrl = logoUrl,
                    websiteUrl = websiteUrl,
                    city = resolvedCity,
                    region = region?.takeIf { it.isNotBlank() } ?: old.region,
                    supportsDelivery = supportsDelivery,
                    supportsPickup = supportsPickup,
                    shipsNationwide = resolvedShipsNationwide,
                    latitude = latitude ?: old.latitude,
                    longitude = longitude ?: old.longitude,
                    isPublished = resolvedPublished,
                    whatsapp = resolvedWhatsapp,
                    openingHours = resolvedHours
                )
                mockBusinesses[idx] = newBiz
                newBiz
            } else {
                val fallbackBase = getFallbackMyBusinesses().firstOrNull { it.id == businessId }
                val newBiz = BusinessDto(
                    id = businessId,
                    ownerId = currentUser?.id ?: 2L,
                    name = name,
                    description = description,
                    address = address,
                    phone = phone,
                    logoUrl = logoUrl,
                    websiteUrl = websiteUrl,
                    verificationStatus = fallbackBase?.verificationStatus ?: "UNVERIFIED",
                    supportsDelivery = supportsDelivery,
                    supportsPickup = supportsPickup,
                    shipsNationwide = resolvedShipsNationwide,
                    latitude = latitude ?: -6.8182,
                    longitude = longitude ?: 39.2778,
                    city = resolvedCity,
                    region = region?.takeIf { it.isNotBlank() } ?: fallbackBase?.region,
                    imageUrls = fallbackBase?.imageUrls ?: emptyList(),
                    isPublished = resolvedPublished,
                    whatsapp = resolvedWhatsapp,
                    openingHours = resolvedHours
                )
                mockBusinesses.add(0, newBiz)
                newBiz
            }
        }
        businessOverlayCache[businessId] = LocalBusinessOverlay(
            isPublished = resolvedPublished,
            whatsapp = resolvedWhatsapp,
            openingHours = resolvedHours,
            shipsNationwide = resolvedShipsNationwide,
            city = resolvedCity
        )
        persistBusinessOverlays()
        businessCache[businessId] = updated
        businessNameCache[businessId] = updated.name
        updated
    }

    suspend fun submitBusinessVerification(
        businessId: Long,
        idType: String,
        idNumber: String?,
        photoUrl: String?,
        latitude: Double?,
        longitude: Double?
    ): BusinessDto = withContext(Dispatchers.Default) {
        val httpResponse = try {
            client.post("$baseUrl/businesses/$businessId/verification") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(
                    BusinessVerificationRequestDto(
                        idType = idType,
                        idNumber = idNumber,
                        photoUrl = photoUrl,
                        latitude = latitude,
                        longitude = longitude
                    )
                )
            }
        } catch (_: Throwable) {
            throw Exception("Could not reach server to submit verification.")
        }
        if (!httpResponse.status.isSuccess()) {
            throw Exception(extractApiError(httpResponse, "Could not submit verification."))
        }
        val wrapped: ApiResponseWrapper<BusinessDto> = httpResponse.body()
        wrapped.data ?: throw Exception(wrapped.message ?: "Verification submission failed")
    }

    suspend fun trackBusinessEvent(businessId: Long, event: String) = withContext(Dispatchers.Default) {
        try {
            withTimeoutOrNull(3_000L) {
                client.post("$baseUrl/businesses/$businessId/track") {
                    parameter("event", event)
                }
            }
        } catch (_: Throwable) {
            // Best-effort analytics tracking
        }
    }

    suspend fun addBusinessPhotoUrl(businessId: Long, imageUrl: String): BusinessDto = withContext(Dispatchers.Default) {
        val biz = mockBusinesses.firstOrNull { it.id == businessId }
        val updatedImages = (biz?.imageUrls ?: emptyList()) + imageUrl
        val idx = mockBusinesses.indexOfFirst { it.id == businessId }
        if (idx != -1) {
            val updated = mockBusinesses[idx].copy(imageUrls = updatedImages)
            mockBusinesses[idx] = updated
            updated
        } else {
            BusinessDto(
                id = businessId,
                ownerId = currentUser?.id ?: 2L,
                name = "My Shop",
                verificationStatus = "UNVERIFIED",
                supportsDelivery = true,
                supportsPickup = true,
                latitude = -6.8182,
                longitude = 39.2778,
                address = "Kariakoo",
                city = "Dar es Salaam",
                imageUrls = updatedImages
            )
        }
    }

    suspend fun deleteBusinessPhotoUrl(businessId: Long, imageUrl: String): BusinessDto = withContext(Dispatchers.Default) {
        val idx = mockBusinesses.indexOfFirst { it.id == businessId }
        if (idx != -1) {
            val old = mockBusinesses[idx]
            val updatedList = old.imageUrls.filter { it != imageUrl }
            val updated = old.copy(imageUrls = updatedList)
            mockBusinesses[idx] = updated
            updated
        } else {
            throw Exception("Business not found")
        }
    }

    suspend fun getPhotoUsage(businessId: Long): PhotoUsageDto = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<PhotoUsageDto> = client.get("$baseUrl/businesses/$businessId/photo-usage").body()
            response.data ?: PhotoUsageDto(businessId, 0, 5, 0, 5, 10.0)
        } catch (_: Throwable) {
            PhotoUsageDto(businessId, 0, 5, 0, 5, 10.0)
        }
    }

    suspend fun payForPhotos(businessId: Long, additionalPhotos: Int): PhotoUsageDto = withContext(Dispatchers.Default) {
        try {
            val req = PhotoPaymentRequest(additionalPhotos = additionalPhotos)
            val response: ApiResponseWrapper<PhotoUsageDto> = client.post("$baseUrl/businesses/$businessId/photo-payment") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(req)
            }.body()
            response.data ?: PhotoUsageDto(businessId, 5, 5, additionalPhotos, 5 + additionalPhotos, 10.0)
        } catch (e: Exception) {
            PhotoUsageDto(businessId, 5, 5, additionalPhotos, 5 + additionalPhotos, 10.0)
        }
    }

    suspend fun addBusinessPhoto(businessId: Long, imageUrl: String): BusinessDto = withContext(Dispatchers.Default) {
        try {
            val req = AddPhotoRequest(imageUrl = imageUrl)
            val response: ApiResponseWrapper<BusinessDto> = client.post("$baseUrl/businesses/$businessId/photos") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(req)
            }.body()
            response.data ?: throw Exception("Failed to upload photo")
        } catch (e: Exception) {
            addBusinessPhotoUrl(businessId, imageUrl)
        }
    }

    // Orders & Bookings
    suspend fun getOwnerOrders(businessId: Long): List<OrderDto> = withContext(Dispatchers.Default) {
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") {
            return@withContext mockOrders.filter { it.businessId == businessId }
        }
        try {
            val res = withTimeoutOrNull(8_000L) {
                client.get("$baseUrl/orders/business/$businessId") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<List<OrderDto>>>()
            }
            res?.data ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun getOwnerBookings(businessId: Long): List<BookingDto> = withContext(Dispatchers.Default) {
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") {
            return@withContext mockBookings.filter { it.businessId == businessId }
        }
        try {
            val res = withTimeoutOrNull(8_000L) {
                client.get("$baseUrl/bookings/business/$businessId") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<List<BookingDto>>>()
            }
            res?.data ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun getCustomerOrders(): List<OrderDto> = withContext(Dispatchers.Default) {
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") {
            return@withContext mockOrders.toList()
        }
        try {
            val res = withTimeoutOrNull(8_000L) {
                client.get("$baseUrl/orders") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<List<OrderDto>>>()
            }
            res?.data ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun getCustomerBookings(): List<BookingDto> = withContext(Dispatchers.Default) {
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") {
            return@withContext mockBookings.toList()
        }
        try {
            val res = withTimeoutOrNull(8_000L) {
                client.get("$baseUrl/bookings") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<List<BookingDto>>>()
            }
            res?.data ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun placeOrder(
        items: List<CartItem>,
        deliveryAddress: String,
        deliveryOption: String,
        paymentMethod: String = "M-Pesa"
    ): OrderDto = withContext(Dispatchers.Default) {
        val first = items.firstOrNull() ?: throw Exception("Cart is empty")
        val orderType = if (deliveryOption.equals("PICKUP", true) || deliveryOption.contains("pickup", true)) "PICKUP" else "DELIVERY"
        if (!authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            val httpResponse = try {
                client.post("$baseUrl/orders") {
                    contentType(ContentType.Application.Json)
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                    setBody(
                        CreateOrderRequestDto(
                            businessId = first.businessId,
                            orderType = orderType,
                            paymentMethod = paymentMethod,
                            deliveryAddress = deliveryAddress,
                            items = items.map {
                                CreateOrderItemRequestDto(
                                    businessProductId = it.businessProductId,
                                    variantId = it.variantId,
                                    quantity = it.quantity
                                )
                            }
                        )
                    )
                }
            } catch (_: Throwable) {
                throw Exception("Could not reach server to place order.")
            }
            if (!httpResponse.status.isSuccess()) {
                throw Exception(extractApiError(httpResponse, "Could not place order."))
            }
            val wrapped: ApiResponseWrapper<OrderDto> = httpResponse.body()
            return@withContext wrapped.data ?: throw Exception(wrapped.message ?: "Order failed")
        }
        val total = items.sumOf { it.unitPrice * it.quantity }
        val totalQty = items.sumOf { it.quantity }.coerceAtLeast(1)
        val summaryText = when {
            items.size == 1 -> "$totalQty item${if (totalQty == 1) "" else "s"} • ${first.productName}"
            else -> "$totalQty items • ${first.productName} +${items.size - 1}"
        }
        val newOrder = OrderDto(
            id = (mockOrders.size + 1001).toLong(),
            customerId = currentUser?.id ?: 1,
            customerName = currentUser?.fullName ?: "Customer",
            businessId = first.businessId,
            businessName = first.businessName,
            orderStatus = "PENDING",
            orderType = orderType,
            totalAmount = total,
            deliveryAddress = deliveryAddress,
            createdAt = "Just now",
            itemCount = totalQty,
            itemsSummary = summaryText,
            paymentMethod = paymentMethod,
            businessPhone = fallbackPhoneFor(first.businessId),
            businessLatitude = -6.8182,
            businessLongitude = 39.2778
        )
        mockOrders.add(0, newOrder)
        newOrder
    }

    suspend fun recordManualSale(request: ManualSaleRequest): OrderDto = withContext(Dispatchers.Default) {
        val httpResponse = try {
            client.post("$baseUrl/orders/manual-sale") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(request)
            }
        } catch (_: Throwable) {
            throw Exception("Could not reach server to record sale.")
        }
        if (!httpResponse.status.isSuccess()) {
            throw Exception(extractApiError(httpResponse, "Could not record sale."))
        }
        val wrapped: ApiResponseWrapper<OrderDto> = httpResponse.body()
        wrapped.data ?: throw Exception(wrapped.message ?: "Failed to record sale")
    }

    suspend fun cancelOrder(orderId: Long): OrderDto = withContext(Dispatchers.Default) {
        if (!authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            val httpResponse = try {
                client.post("$baseUrl/orders/$orderId/cancel") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }
            } catch (_: Throwable) {
                throw Exception("Could not reach server to cancel order.")
            }
            if (!httpResponse.status.isSuccess()) {
                throw Exception(extractApiError(httpResponse, "Could not cancel order."))
            }
            val wrapped: ApiResponseWrapper<OrderDto> = httpResponse.body()
            return@withContext wrapped.data ?: throw Exception("Failed to cancel order")
        }
        val index = mockOrders.indexOfFirst { it.id == orderId }
        if (index >= 0) {
            val updated = mockOrders[index].copy(orderStatus = "CANCELLED")
            mockOrders[index] = updated
            updated
        } else {
            throw Exception("Order not found")
        }
    }

    suspend fun cancelBooking(bookingId: Long): BookingDto = withContext(Dispatchers.Default) {
        if (!authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            val httpResponse = try {
                client.post("$baseUrl/bookings/$bookingId/cancel") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }
            } catch (_: Throwable) {
                throw Exception("Could not reach server to cancel booking.")
            }
            if (!httpResponse.status.isSuccess()) {
                throw Exception(extractApiError(httpResponse, "Could not cancel booking."))
            }
            val wrapped: ApiResponseWrapper<BookingDto> = httpResponse.body()
            return@withContext wrapped.data ?: throw Exception("Failed to cancel booking")
        }
        val index = mockBookings.indexOfFirst { it.id == bookingId }
        if (index >= 0) {
            val updated = mockBookings[index].copy(bookingStatus = "CANCELLED")
            mockBookings[index] = updated
            updated
        } else {
            throw Exception("Booking not found")
        }
    }

    suspend fun createBooking(
        businessId: Long,
        businessName: String,
        serviceId: Long,
        serviceName: String,
        bookingDate: String,
        bookingTime: String,
        price: Double,
        paymentMethod: String = "Mixx by Yas"
    ): BookingDto = withContext(Dispatchers.Default) {
        if (!authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            val httpResponse = try {
                client.post("$baseUrl/bookings") {
                    contentType(ContentType.Application.Json)
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                    setBody(
                        CreateBookingRequestDto(
                            businessId = businessId,
                            serviceId = serviceId,
                            bookingDate = bookingDate,
                            bookingTime = bookingTime,
                            paymentMethod = paymentMethod
                        )
                    )
                }
            } catch (_: Throwable) {
                throw Exception("Could not reach server to create booking.")
            }
            if (!httpResponse.status.isSuccess()) {
                throw Exception(extractApiError(httpResponse, "Could not create booking."))
            }
            val wrapped: ApiResponseWrapper<BookingDto> = httpResponse.body()
            return@withContext wrapped.data ?: throw Exception(wrapped.message ?: "Booking failed")
        }
        val newBooking = BookingDto(
            id = (mockBookings.size + 2000).toLong(),
            customerId = currentUser?.id ?: 1,
            customerName = currentUser?.fullName ?: "Customer",
            businessId = businessId,
            businessName = businessName,
            serviceId = serviceId,
            serviceName = serviceName,
            bookingStatus = "PENDING",
            bookingDate = bookingDate,
            bookingTime = bookingTime,
            price = price,
            paymentMethod = paymentMethod,
            createdAt = "Just now"
        )
        mockBookings.add(0, newBooking)
        newBooking
    }

    suspend fun updateOrderStatus(orderId: Long, newStatus: String): OrderDto = withContext(Dispatchers.Default) {
        if (!authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            val httpResponse = try {
                client.put("$baseUrl/orders/$orderId/status") {
                    parameter("status", newStatus)
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }
            } catch (_: Throwable) {
                throw Exception("Could not reach server to update order status.")
            }
            if (!httpResponse.status.isSuccess()) {
                throw Exception(extractApiError(httpResponse, "Could not update order status."))
            }
            val wrapped: ApiResponseWrapper<OrderDto> = httpResponse.body()
            return@withContext wrapped.data ?: throw Exception("Failed to update order status")
        }
        val index = mockOrders.indexOfFirst { it.id == orderId }
        if (index >= 0) {
            val updated = mockOrders[index].copy(orderStatus = newStatus)
            mockOrders[index] = updated
            updated
        } else {
            throw Exception("Order not found")
        }
    }

    suspend fun updateBookingStatus(bookingId: Long, newStatus: String): BookingDto = withContext(Dispatchers.Default) {
        if (!authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            val httpResponse = try {
                client.put("$baseUrl/bookings/$bookingId/status") {
                    parameter("status", newStatus)
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }
            } catch (_: Throwable) {
                throw Exception("Could not reach server to update booking status.")
            }
            if (!httpResponse.status.isSuccess()) {
                throw Exception(extractApiError(httpResponse, "Could not update booking status."))
            }
            val wrapped: ApiResponseWrapper<BookingDto> = httpResponse.body()
            return@withContext wrapped.data ?: throw Exception("Failed to update booking status")
        }
        val index = mockBookings.indexOfFirst { it.id == bookingId }
        if (index >= 0) {
            val updated = mockBookings[index].copy(bookingStatus = newStatus)
            mockBookings[index] = updated
            updated
        } else {
            throw Exception("Booking not found")
        }
    }

    // =====================================
    // LOCAL JOBS API METHODS
    // =====================================

    suspend fun getJobs(
        query: String? = null,
        category: String? = null,
        employmentType: String? = null,
        location: String? = null,
        payFrequency: String? = null,
        includeExpired: Boolean = false
    ): List<JobDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<JobDto>> = client.get("$baseUrl/jobs") {
                query?.let { parameter("query", it) }
                category?.let { parameter("category", it) }
                employmentType?.let { parameter("employmentType", it) }
                location?.let { parameter("location", it) }
                payFrequency?.let { parameter("payFrequency", it) }
                if (includeExpired) parameter("includeExpired", true)
            }.body()
            val list = response.data
            if (list != null) {
                lastJobsFromServer = true
                list.forEach { cachedJobsById[it.id] = it }
                list
            } else {
                lastJobsFromServer = false
                filterMockJobs(query, category, employmentType, location, payFrequency, includeExpired)
            }
        } catch (_: Throwable) {
            lastJobsFromServer = false
            filterMockJobs(query, category, employmentType, location, payFrequency, includeExpired)
        }
    }

    private fun filterMockJobs(
        query: String?,
        category: String?,
        employmentType: String?,
        location: String?,
        payFrequency: String?,
        includeExpired: Boolean
    ): List<JobDto> {
        return mockJobs.filter { j ->
            val expired = tz.mtanav.util.FormattingUtils.getJobStatusInfo(j).isExpired
            (includeExpired || !expired) &&
                (query.isNullOrBlank() ||
                    j.title.contains(query, ignoreCase = true) ||
                    j.description.contains(query, ignoreCase = true) ||
                    j.location.contains(query, ignoreCase = true) ||
                    (j.businessName?.contains(query, ignoreCase = true) == true) ||
                    j.category.contains(query, ignoreCase = true)) &&
                (category.isNullOrBlank() || matchCategoryAlias(category, j.category)) &&
                (employmentType.isNullOrBlank() || j.employmentType.equals(employmentType, ignoreCase = true)) &&
                (location.isNullOrBlank() ||
                    j.location.contains(location, ignoreCase = true) ||
                    (j.businessAddress?.contains(location, ignoreCase = true) == true)) &&
                (payFrequency.isNullOrBlank() ||
                    (j.payFrequency?.contains(payFrequency, ignoreCase = true) == true) ||
                    (j.payType?.contains(payFrequency, ignoreCase = true) == true))
        }.sortedWith(
            compareBy<JobDto> { tz.mtanav.util.FormattingUtils.getJobStatusInfo(it).isExpired }
                .thenBy { !it.startsToday }
                .thenBy { !it.isUrgent }
        )
    }

    suspend fun getJobDetails(id: Long): JobDto = withContext(Dispatchers.Default) {
        if (!lastJobsFromServer && cachedJobsById.containsKey(id)) {
            return@withContext cachedJobsById[id]!!
        }
        try {
            val response: ApiResponseWrapper<JobDto> = client.get("$baseUrl/jobs/$id").body()
            val fetched = response.data ?: cachedJobsById[id] ?: mockJobs.first { it.id == id }
            cachedJobsById[id] = fetched
            fetched
        } catch (_: Throwable) {
            cachedJobsById[id] ?: mockJobs.firstOrNull { it.id == id } ?: throw Exception("Job not found")
        }
    }

    suspend fun createJob(req: CreateJobRequest): JobDto = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<JobDto> = client.post("$baseUrl/jobs") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(req)
            }.body()
            val created = response.data ?: throw Exception("Failed to post job")
            mockJobs.add(0, created)
            cachedJobsById[created.id] = created
            created
        } catch (_: Throwable) {
            val biz = mockBusinesses.firstOrNull { it.id == req.businessId }
            val newJob = JobDto(
                id = (mockJobs.size + 100).toLong(),
                title = req.title,
                category = req.category,
                description = req.description,
                location = req.location,
                budgetAmount = req.budgetAmount,
                posterId = currentUser?.id ?: 2,
                businessId = req.businessId,
                businessName = biz?.name,
                businessVerified = biz?.verificationStatus.equals("VERIFIED", ignoreCase = true),
                businessVerificationStatus = biz?.verificationStatus,
                businessPhone = req.contactPhone ?: biz?.phone ?: currentUser?.phoneNumber,
                businessLatitude = biz?.latitude,
                businessLongitude = biz?.longitude,
                businessAddress = biz?.address,
                allowDirectContact = req.allowDirectContact,
                isUrgent = req.isUrgent,
                startsToday = req.startsToday,
                expired = false,
                employmentType = req.employmentType,
                payType = req.payType,
                payAmountMin = req.payAmountMin,
                payAmountMax = req.payAmountMax,
                payFrequency = req.payFrequency,
                applicationDeadline = req.applicationDeadline,
                qualifications = req.qualifications,
                responsibilities = req.responsibilities,
                contactInstructions = req.contactInstructions,
                publicationStatus = req.publicationStatus,
                createdAt = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(0)
            )
            mockJobs.add(0, newJob)
            cachedJobsById[newJob.id] = newJob
            newJob
        }
    }

    suspend fun updateJobStatus(jobId: Long, status: String): JobDto = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<JobDto> = client.patch("$baseUrl/jobs/$jobId/status") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(mapOf("status" to status))
            }.body()
            val updated = response.data ?: throw Exception("Failed to update job status")
            cachedJobsById[jobId] = updated
            updated
        } catch (_: Throwable) {
            val idx = mockJobs.indexOfFirst { it.id == jobId }
            if (idx >= 0) {
                val updated = mockJobs[idx].copy(publicationStatus = status)
                mockJobs[idx] = updated
                cachedJobsById[jobId] = updated
                updated
            } else throw Exception("Job not found")
        }
    }

    suspend fun applyForJob(
        jobId: Long,
        proposedRate: Double? = null,
        coverNote: String = "",
        applicantName: String? = null,
        applicantPhone: String? = null,
        applicantArea: String? = null,
        cvUrl: String? = null
    ): JobApplicationDto = withContext(Dispatchers.Default) {
        val reqBody = CreateJobApplicationRequest(
            proposedRate = proposedRate,
            coverNote = coverNote,
            applicantName = applicantName?.trim()?.takeIf { it.isNotBlank() },
            applicantPhone = applicantPhone?.trim()?.takeIf { it.isNotBlank() },
            applicantArea = applicantArea?.trim()?.takeIf { it.isNotBlank() },
            cvUrl = cvUrl?.trim()?.takeIf { it.isNotBlank() }
        )
        try {
            val response: ApiResponseWrapper<JobApplicationDto> = client.post("$baseUrl/jobs/$jobId/applications") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(reqBody)
            }.body()
            val app = response.data ?: throw Exception("Failed to apply")
            mockJobApplications.add(0, app)
            app
        } catch (_: Throwable) {
            val job = cachedJobsById[jobId] ?: mockJobs.firstOrNull { it.id == jobId }
            val jobTitle = job?.title ?: "Job #$jobId"
            val newApp = JobApplicationDto(
                id = (mockJobApplications.size + 500).toLong(),
                jobId = jobId,
                jobTitle = jobTitle,
                providerId = currentUser?.id ?: 1,
                applicantName = reqBody.applicantName ?: currentUser?.fullName ?: "Applicant",
                applicantEmail = currentUser?.email ?: "applicant@mtanav.tz",
                applicantPhone = reqBody.applicantPhone ?: currentUser?.phoneNumber ?: "",
                applicantArea = reqBody.applicantArea,
                cvUrl = reqBody.cvUrl,
                proposedRate = reqBody.proposedRate ?: job?.budgetAmount ?: 0.0,
                coverNote = reqBody.coverNote,
                status = "SUBMITTED",
                createdAt = tz.mtanav.util.FormattingUtils.formatIsoDateDaysFromNow(0)
            )
            mockJobApplications.add(0, newApp)
            newApp
        }
    }

    suspend fun getMyJobApplications(): List<JobApplicationDto> = withContext(Dispatchers.Default) {
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") {
            return@withContext mockJobApplications.toList()
        }
        try {
            val response = withTimeoutOrNull(6_000L) {
                client.get("$baseUrl/me/job-applications") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<List<JobApplicationDto>>>()
            }
            response?.data ?: mockJobApplications.toList()
        } catch (_: Throwable) {
            mockJobApplications.toList()
        }
    }

    suspend fun withdrawJobApplication(id: Long): JobApplicationDto = withContext(Dispatchers.Default) {
        try {
            val response = withTimeoutOrNull(6_000L) {
                client.delete("$baseUrl/me/job-applications/$id") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<JobApplicationDto>>()
            }
            val updated = response?.data
            if (updated != null) {
                val idx = mockJobApplications.indexOfFirst { it.id == id }
                if (idx >= 0) mockJobApplications[idx] = updated
                return@withContext updated
            }
        } catch (_: Throwable) {
            // fallback below
        }
        val idx = mockJobApplications.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val updated = mockJobApplications[idx].copy(status = "WITHDRAWN")
            mockJobApplications[idx] = updated
            updated
        } else throw Exception("Application not found")
    }

    suspend fun getOwnerJobs(): List<JobDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<JobDto>> = client.get("$baseUrl/jobs/owner") {
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }.body()
            response.data ?: mockJobs
        } catch (e: Exception) {
            mockJobs
        }
    }

    suspend fun getJobApplicationsForJob(jobId: Long): List<JobApplicationDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<JobApplicationDto>> = client.get("$baseUrl/jobs/$jobId/applications") {
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }.body()
            response.data ?: mockJobApplications.filter { it.jobId == jobId }
        } catch (e: Exception) {
            mockJobApplications.filter { it.jobId == jobId }
        }
    }

    suspend fun updateJobApplicationStatus(jobId: Long, applicationId: Long, status: String): JobApplicationDto = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<JobApplicationDto> = client.patch("$baseUrl/jobs/$jobId/applications/$applicationId/status") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(mapOf("status" to status))
            }.body()
            response.data ?: throw Exception("Failed to update application status")
        } catch (e: Exception) {
            val idx = mockJobApplications.indexOfFirst { it.id == applicationId }
            if (idx >= 0) {
                val updated = mockJobApplications[idx].copy(status = status)
                mockJobApplications[idx] = updated
                updated
            } else throw Exception("Application not found")
        }
    }

    // =====================================
    // PROMOTIONS API METHODS
    // =====================================

    suspend fun getPromotions(
        query: String? = null,
        category: String? = null,
        offerType: String? = null
    ): List<PromotionDto> = withContext(Dispatchers.Default) {
        ensureBusinessNamesCached()
        try {
            val response: ApiResponseWrapper<List<PromotionDto>> = client.get("$baseUrl/promotions") {
                query?.let { parameter("query", it) }
                category?.let { parameter("category", it) }
                offerType?.let { parameter("offerType", it) }
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }.body()
            val data = response.data
            if (response.success && data != null) {
                lastPromotionsFromServer = true
                val active = data
                    .filterNot { tz.mtanav.util.FormattingUtils.isPromotionExpired(it) }
                    .map { enrichPromotionBusinessName(it) }
                active.forEach { cachedPromotionsById[it.id] = it }
                active
            } else {
                throw Exception(response.message ?: "Failed to load promotions")
            }
        } catch (_: Throwable) {
            lastPromotionsFromServer = false
            val activeFallback = mockPromotions
                .filterNot { tz.mtanav.util.FormattingUtils.isPromotionExpired(it) }
                .filter { p ->
                    (query.isNullOrBlank() ||
                        p.title.contains(query, ignoreCase = true) ||
                        p.description.contains(query, ignoreCase = true) ||
                        (p.businessName?.contains(query, ignoreCase = true) == true)) &&
                    (category.isNullOrBlank() || p.category.equals(category, ignoreCase = true)) &&
                    (offerType.isNullOrBlank() || p.offerType.equals(offerType, ignoreCase = true))
                }
                .map { p ->
                    enrichPromotionBusinessName(p.copy(isSaved = mockSavedPromotions.contains(p.id)))
                }
            activeFallback.forEach { cachedPromotionsById[it.id] = it }
            activeFallback
        }
    }

    suspend fun getPromotionDetails(id: Long): PromotionDto = withContext(Dispatchers.Default) {
        ensureBusinessNamesCached()
        if (!lastPromotionsFromServer) {
            cachedPromotionsById[id]?.let { cached ->
                return@withContext enrichPromotionBusinessName(cached.copy(isSaved = mockSavedPromotions.contains(id)))
            }
        }
        try {
            val response: ApiResponseWrapper<PromotionDto> = client.get("$baseUrl/promotions/$id") {
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }.body()
            val fetched = response.data ?: cachedPromotionsById[id] ?: mockPromotions.first { it.id == id }
            val enriched = enrichPromotionBusinessName(fetched)
            cachedPromotionsById[enriched.id] = enriched
            enriched
        } catch (_: Throwable) {
            val fallback = cachedPromotionsById[id]
                ?: mockPromotions.firstOrNull { it.id == id }
                ?: throw Exception("Promotion not found")
            enrichPromotionBusinessName(fallback.copy(isSaved = mockSavedPromotions.contains(id)))
        }
    }

    suspend fun createPromotion(req: CreatePromotionRequest): PromotionDto = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<PromotionDto> = client.post("$baseUrl/promotions") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(req)
            }.body()
            val created = response.data ?: throw Exception("Failed to create promotion")
            mockPromotions.add(0, created)
            created
        } catch (e: Exception) {
            val discount = if (req.originalPrice != null && req.promotionalPrice != null && req.originalPrice > req.promotionalPrice) {
                (((req.originalPrice - req.promotionalPrice) / req.originalPrice) * 100).toInt()
            } else 0

            val newPromo = PromotionDto(
                id = (mockPromotions.size + 100).toLong(),
                businessId = req.businessId,
                businessName = getFallbackMyBusinesses().firstOrNull { it.id == req.businessId }?.name ?: "My Business",
                productId = req.productId,
                serviceId = req.serviceId,
                title = req.title,
                description = req.description,
                category = req.category,
                originalPrice = req.originalPrice,
                promotionalPrice = req.promotionalPrice,
                discountPercentage = discount,
                termsAndConditions = req.termsAndConditions,
                offerType = req.offerType,
                imageUrl = req.imageUrl ?: "https://picsum.photos/seed/promo/600/400",
                startDate = req.startDate ?: "2026-10-10",
                expiryDate = req.expiryDate ?: "2026-10-31",
                status = req.status,
                isSponsored = req.isSponsored
            )
            mockPromotions.add(0, newPromo)
            newPromo
        }
    }

    suspend fun updatePromotionStatus(id: Long, status: String): PromotionDto = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<PromotionDto> = client.patch("$baseUrl/promotions/$id/status") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(mapOf("status" to status))
            }.body()
            response.data ?: throw Exception("Failed to update status")
        } catch (e: Exception) {
            val idx = mockPromotions.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val updated = mockPromotions[idx].copy(status = status)
                mockPromotions[idx] = updated
                updated
            } else throw Exception("Promotion not found")
        }
    }

    suspend fun getOwnerPromotions(): List<PromotionDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<PromotionDto>> = client.get("$baseUrl/owner/promotions") {
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }.body()
            response.data ?: mockPromotions
        } catch (e: Exception) {
            mockPromotions
        }
    }

    suspend fun savePromotion(id: Long): Boolean = withContext(Dispatchers.Default) {
        try {
            client.post("$baseUrl/promotions/$id/save") {
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }
            mockSavedPromotions.add(id)
            true
        } catch (e: Exception) {
            mockSavedPromotions.add(id)
            true
        }
    }

    suspend fun unsavePromotion(id: Long): Boolean = withContext(Dispatchers.Default) {
        try {
            client.delete("$baseUrl/promotions/$id/save") {
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }
            mockSavedPromotions.remove(id)
            true
        } catch (e: Exception) {
            mockSavedPromotions.remove(id)
            true
        }
    }

    suspend fun getSavedPromotions(): List<PromotionDto> = withContext(Dispatchers.Default) {
        val fallback = mockPromotions.filter { mockSavedPromotions.contains(it.id) }.map { it.copy(isSaved = true) }
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") {
            return@withContext fallback
        }
        try {
            val response = withTimeoutOrNull(6_000L) {
                client.get("$baseUrl/me/saved-promotions") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<List<PromotionDto>>>()
            }
            response?.data ?: fallback
        } catch (_: Throwable) {
            fallback
        }
    }

    suspend fun getSavedShops(): List<BusinessMapDto> = withContext(Dispatchers.Default) {
        val fallbackShops = getFallbackAdminBusinesses()
            .filter { mockSavedShopIds.contains(it.id) }
            .map { b ->
                BusinessMapDto(
                    id = b.id,
                    name = b.name,
                    latitude = b.latitude,
                    longitude = b.longitude,
                    address = b.address,
                    city = b.city,
                    buildingName = b.buildingName,
                    shopNumber = b.shopNumber,
                    rating = b.rating,
                    reviewCount = b.reviewCount,
                    logoUrl = b.logoUrl,
                    supportsDelivery = b.supportsDelivery,
                    supportsPickup = b.supportsPickup,
                    phone = b.phone
                )
            }
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") {
            return@withContext fallbackShops
        }
        try {
            val favResponse = withTimeoutOrNull(6_000L) {
                client.get("$baseUrl/favorites") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<List<FavoriteDto>>>()
            }
            val ids = favResponse?.data?.mapNotNull { it.businessId }?.toSet() ?: return@withContext fallbackShops
            if (ids.isEmpty()) return@withContext emptyList()
            val bizMap = getFallbackAdminBusinesses().associateBy { it.id }
            ids.mapNotNull { id ->
                val resolved: BusinessDto? = try {
                    withTimeoutOrNull(4_000L) {
                        client.get("$baseUrl/businesses/$id").body<ApiResponseWrapper<BusinessDto>>()
                    }?.data ?: bizMap[id]
                } catch (_: Throwable) {
                    bizMap[id]
                }
                resolved?.let { b ->
                    BusinessMapDto(
                        id = b.id,
                        name = b.name,
                        latitude = b.latitude,
                        longitude = b.longitude,
                        address = b.address,
                        city = b.city,
                        buildingName = b.buildingName,
                        shopNumber = b.shopNumber,
                        rating = b.rating,
                        reviewCount = b.reviewCount,
                        logoUrl = b.logoUrl,
                        supportsDelivery = b.supportsDelivery,
                        supportsPickup = b.supportsPickup,
                        phone = b.phone,
                        verified = b.verificationStatus.equals("VERIFIED", ignoreCase = true),
                        verificationStatus = b.verificationStatus
                    )
                }
            }
        } catch (_: Throwable) {
            fallbackShops
        }
    }

    // EARN, REFERRALS, WITHDRAWALS & PAYMENTS API
    suspend fun getEarnDashboard(): EarnDashboardDto = withContext(Dispatchers.Default) {
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") {
            return@withContext EarnDashboardDto()
        }
        try {
            val res = withTimeoutOrNull(7_000L) {
                client.get("$baseUrl/earn/dashboard") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<EarnDashboardDto>>()
            }
            res?.data ?: EarnDashboardDto()
        } catch (_: Throwable) {
            EarnDashboardDto()
        }
    }

    suspend fun createReferralLink(targetType: String = "GENERAL", targetId: Long? = null): ReferralLinkDto =
        withContext(Dispatchers.Default) {
            val httpResponse = try {
                client.post("$baseUrl/earn/links") {
                    parameter("targetType", targetType)
                    targetId?.let { parameter("targetId", it) }
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }
            } catch (_: Throwable) {
                throw Exception("Could not reach server to create referral link.")
            }
            if (!httpResponse.status.isSuccess()) {
                throw Exception(extractApiError(httpResponse, "Could not create referral link."))
            }
            val res: ApiResponseWrapper<ReferralLinkDto> = httpResponse.body()
            res.data ?: throw Exception("Could not create referral link.")
        }

    suspend fun getWithdrawalDestinations(): List<WithdrawalDestinationDto> = withContext(Dispatchers.Default) {
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") return@withContext emptyList()
        try {
            val res = withTimeoutOrNull(6_000L) {
                client.get("$baseUrl/withdrawals/destinations") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<List<WithdrawalDestinationDto>>>()
            }
            res?.data ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun addWithdrawalDestination(
        providerName: String,
        accountNumber: String,
        accountHolderName: String
    ): WithdrawalDestinationDto = withContext(Dispatchers.Default) {
        val httpResponse = try {
            client.post("$baseUrl/withdrawals/destinations") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(
                    mapOf(
                        "providerName" to providerName,
                        "accountNumber" to accountNumber,
                        "accountHolderName" to accountHolderName
                    )
                )
            }
        } catch (_: Throwable) {
            throw Exception("Could not save payout account.")
        }
        if (!httpResponse.status.isSuccess()) {
            throw Exception(extractApiError(httpResponse, "Could not save payout account."))
        }
        val res: ApiResponseWrapper<WithdrawalDestinationDto> = httpResponse.body()
        res.data ?: throw Exception("Could not save payout account.")
    }

    suspend fun getWithdrawals(): List<WithdrawalRequestDto> = withContext(Dispatchers.Default) {
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") return@withContext emptyList()
        try {
            val res = withTimeoutOrNull(6_000L) {
                client.get("$baseUrl/withdrawals") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<List<WithdrawalRequestDto>>>()
            }
            res?.data ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun requestWithdrawal(destinationId: Long, amount: Double): WithdrawalRequestDto =
        withContext(Dispatchers.Default) {
            val httpResponse = try {
                client.post("$baseUrl/withdrawals") {
                    contentType(ContentType.Application.Json)
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                    setBody(mapOf("destinationId" to destinationId, "amount" to amount))
                }
            } catch (_: Throwable) {
                throw Exception("Could not submit withdrawal request.")
            }
            if (!httpResponse.status.isSuccess()) {
                throw Exception(extractApiError(httpResponse, "Could not submit withdrawal request."))
            }
            val res: ApiResponseWrapper<WithdrawalRequestDto> = httpResponse.body()
            res.data ?: throw Exception("Could not submit withdrawal request.")
        }

    suspend fun getMyPayments(): List<PaymentDto> = withContext(Dispatchers.Default) {
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") return@withContext emptyList()
        try {
            val res = withTimeoutOrNull(6_000L) {
                client.get("$baseUrl/payments") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<List<PaymentDto>>>()
            }
            res?.data ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun removeSavedShop(businessId: Long): Boolean = withContext(Dispatchers.Default) {
        if (!authToken.isNullOrBlank() && authToken != "mock-jwt-token") {
            try {
                withTimeoutOrNull(5_000L) {
                    client.delete("$baseUrl/favorites/business/$businessId") {
                        authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                    }
                }
            } catch (_: Throwable) {
                // Ignore and remove locally
            }
        }
        mockSavedShopIds.remove(businessId)
        true
    }

    suspend fun getAdminBusinesses(status: String? = null): List<BusinessDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<BusinessDto>> = client.get("$baseUrl/admin/businesses") {
                status?.let { parameter("status", it) }
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }.body()
            response.data ?: emptyList()
        } catch (e: Exception) {
            getFallbackAdminBusinesses()
        }
    }

    suspend fun updateVerificationStatus(businessId: Long, status: String): BusinessDto = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<BusinessDto> = client.put("$baseUrl/admin/businesses/$businessId/verification") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(mapOf("status" to status))
            }.body()
            response.data ?: throw Exception("Failed to update status")
        } catch (e: Exception) {
            val b = getFallbackAdminBusinesses().first { it.id == businessId }
            b.copy(verificationStatus = status)
        }
    }

    suspend fun getAuditLogs(): List<AuditLogDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<AuditLogDto>> = client.get("$baseUrl/admin/audit-logs") {
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }.body()
            response.data ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // =====================================
    // INTERNAL MESSAGING API METHODS
    // =====================================

    suspend fun getConversations(): List<ConversationDto> = withContext(Dispatchers.Default) {
        val currentId = currentUser?.id ?: 1L
        val fallback = mockConversations.filter { it.customerId == currentId || it.shopOwnerId == currentId }
        if (authToken.isNullOrBlank() || authToken == "mock-jwt-token") {
            return@withContext fallback
        }
        try {
            val response = withTimeoutOrNull(6_000L) {
                client.get("$baseUrl/messages/conversations") {
                    authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                }.body<ApiResponseWrapper<List<ConversationDto>>>()
            }
            response?.data ?: fallback
        } catch (_: Throwable) {
            fallback
        }
    }

    suspend fun startConversation(businessId: Long, initialMessage: String? = null): ConversationDto = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<ConversationDto> = client.post("$baseUrl/messages/conversations") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(CreateConversationRequest(businessId = businessId, initialMessage = initialMessage))
            }.body()
            response.data ?: throw Exception("Failed to start conversation")
        } catch (e: Exception) {
            val currentId = currentUser?.id ?: 1L
            val existing = mockConversations.firstOrNull { it.customerId == currentId && it.businessId == businessId }
            if (existing != null) {
                if (initialMessage != null && initialMessage.isNotBlank()) {
                    sendMessage(existing.id, initialMessage)
                }
                existing
            } else {
                val bName = getFallbackAdminBusinesses().firstOrNull { it.id == businessId }?.name ?: "Shop #$businessId"
                val newConv = ConversationDto(
                    id = (mockConversations.size + 1).toLong(),
                    customerId = currentId,
                    customerName = currentUser?.fullName ?: "Customer",
                    businessId = businessId,
                    businessName = bName,
                    shopOwnerId = 2L,
                    shopOwnerName = "Shop Manager",
                    lastMessageContent = initialMessage ?: "Conversation started",
                    lastMessageAt = "Just now",
                    unreadCount = 0,
                    createdAt = "Just now"
                )
                mockConversations.add(0, newConv)
                if (initialMessage != null && initialMessage.isNotBlank()) {
                    mockMessages.add(
                        MessageDto(
                            id = (mockMessages.size + 1).toLong(),
                            conversationId = newConv.id,
                            senderId = currentId,
                            senderName = currentUser?.fullName ?: "Customer",
                            senderRole = "CUSTOMER",
                            content = initialMessage,
                            isRead = true,
                            createdAt = "Just now"
                        )
                    )
                }
                newConv
            }
        }
    }

    suspend fun getMessages(conversationId: Long): List<MessageDto> = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<List<MessageDto>> = client.get("$baseUrl/messages/conversations/$conversationId/messages") {
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }.body()
            response.data ?: mockMessages.filter { it.conversationId == conversationId }
        } catch (e: Exception) {
            mockMessages.filter { it.conversationId == conversationId }
        }
    }

    suspend fun sendMessage(conversationId: Long, content: String): MessageDto = withContext(Dispatchers.Default) {
        try {
            val response: ApiResponseWrapper<MessageDto> = client.post("$baseUrl/messages/conversations/$conversationId/messages") {
                contentType(ContentType.Application.Json)
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(SendMessageRequest(content = content))
            }.body()
            response.data ?: throw Exception("Failed to send message")
        } catch (e: Exception) {
            val currentId = currentUser?.id ?: 1L
            val isOwner = currentUser?.roles?.contains("ROLE_BUSINESS_OWNER") == true
            val role = if (isOwner) "SHOP_OWNER" else "CUSTOMER"

            val newMsg = MessageDto(
                id = (mockMessages.size + 1).toLong(),
                conversationId = conversationId,
                senderId = currentId,
                senderName = currentUser?.fullName ?: "User",
                senderRole = role,
                content = content,
                isRead = true,
                createdAt = "Just now"
            )
            mockMessages.add(newMsg)

            val idx = mockConversations.indexOfFirst { it.id == conversationId }
            if (idx != -1) {
                val conv = mockConversations[idx]
                mockConversations[idx] = conv.copy(
                    lastMessageContent = content,
                    lastMessageAt = "Just now"
                )
            }

            newMsg
        }
    }

    suspend fun markConversationRead(conversationId: Long): Boolean = withContext(Dispatchers.Default) {
        try {
            client.patch("$baseUrl/messages/conversations/$conversationId/read") {
                authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
            }
            true
        } catch (e: Exception) {
            val idx = mockConversations.indexOfFirst { it.id == conversationId }
            if (idx != -1) {
                mockConversations[idx] = mockConversations[idx].copy(unreadCount = 0)
            }
            true
        }
    }

    private fun getFallbackMyBusinesses(): List<BusinessDto> = listOf(
        BusinessDto(
            id = 1,
            ownerId = 2,
            name = "Demo Household Shop (Kariakoo)",
            description = "Kitchenware and household items",
            phone = "+255711000001",
            email = "info@demohousehold.co.tz",
            websiteUrl = "https://demohousehold.co.tz",
            verificationStatus = "VERIFIED",
            supportsDelivery = true,
            supportsPickup = true,
            latitude = -6.8182,
            longitude = 39.2778,
            address = "Swahili Street / Aggrey",
            city = "Dar es Salaam",
            region = "Ilala",
            buildingName = "Kariakoo Commercial Complex",
            shopNumber = "A-12",
            rating = 4.8,
            reviewCount = 42,
            paidPhotoAllowance = 0,
            imageUrls = listOf(
                "https://picsum.photos/seed/shop1_front/600/400"
            )
        )
    )

    private fun getFallbackAdminBusinesses(): List<BusinessDto> = listOf(
        BusinessDto(
            id = 1, ownerId = 2, name = "Demo Household Shop (Kariakoo)", description = "Kitchenware shop",
            phone = "+255711000001", email = "info@demohousehold.co.tz", websiteUrl = "https://demohousehold.co.tz", verificationStatus = "VERIFIED",
            supportsDelivery = true, supportsPickup = true, latitude = -6.8182, longitude = 39.2778,
            address = "Swahili Street / Aggrey", city = "Dar es Salaam", region = "Ilala", buildingName = "Kariakoo Commercial Complex",
            floor = "1", shopNumber = "A-12", street = "Swahili Street", landmark = "Near Msimbazi Police", logoUrl = "https://picsum.photos/seed/shop1/200/200",
            rating = 4.8, reviewCount = 42, paidPhotoAllowance = 0, imageUrls = listOf("https://picsum.photos/seed/shop1_front/600/400")
        ),
        BusinessDto(
            id = 2, ownerId = 3, name = "Demo Electronics Store (Mlimani)", description = "Smartphones and accessories",
            phone = "+255711000002", email = "sales@demoelectronics.co.tz", websiteUrl = "https://demoelectronics.co.tz", verificationStatus = "VERIFIED",
            supportsDelivery = true, supportsPickup = true, latitude = -6.7725, longitude = 39.2215,
            address = "Mlimani City Mall", city = "Dar es Salaam", region = "Ubungo", buildingName = "Mlimani Mall Block B",
            floor = "Ground", shopNumber = "B-104", street = "Sam Nujoma Road", landmark = "Opposite UDSM", logoUrl = "https://picsum.photos/seed/shop2/200/200",
            rating = 4.6, reviewCount = 28, paidPhotoAllowance = 0, imageUrls = listOf("https://picsum.photos/seed/shop2_front/600/400")
        ),
        BusinessDto(
            id = 3, ownerId = 2, name = "Demo Kitchen & Hardware (Sinza)", description = "Quality kitchenware, utensils, spoons, and durable home furniture.",
            phone = "+255711000003", email = "contact@demokitchen.co.tz", verificationStatus = "VERIFIED",
            supportsDelivery = true, supportsPickup = true, latitude = -6.7845, longitude = 39.2280,
            address = "Sinza Mori", city = "Dar es Salaam", region = "Kinondoni", buildingName = "Mori Plaza",
            floor = "1", shopNumber = "Shop 5", street = "Shekilango Road", landmark = "Near Mori Bus Stop", logoUrl = "https://picsum.photos/seed/shop3/200/200",
            rating = 4.5, reviewCount = 19, paidPhotoAllowance = 0, imageUrls = listOf("https://picsum.photos/seed/shop3_front/600/400")
        ),
        BusinessDto(
            id = 4, ownerId = 3, name = "Demo Auto Garage & Car Wash (Mikocheni)", description = "Expert vehicle mechanical repairs, oil changes, and full body car wash.",
            phone = "+255711000004", email = "service@demogarage.co.tz", verificationStatus = "VERIFIED",
            supportsDelivery = false, supportsPickup = true, latitude = -6.7580, longitude = 39.2450,
            address = "Mikocheni B", city = "Dar es Salaam", region = "Kinondoni", buildingName = "Mikocheni Auto Yard",
            floor = "Ground", shopNumber = "Yard 1", street = "Old Bagamoyo Road", landmark = "Near Kairuki Hospital", logoUrl = "https://picsum.photos/seed/shop4/200/200",
            rating = 4.7, reviewCount = 35, paidPhotoAllowance = 0, imageUrls = listOf("https://picsum.photos/seed/shop4_front/600/400")
        ),
        BusinessDto(
            id = 5, ownerId = 2, name = "Posta Quick Print, Cyber & Tech Clinic", description = "High speed document printing, binding, phone repairs, and charger sales.",
            phone = "+255711000005", email = "hub@demoprint.co.tz", websiteUrl = "https://mtanav.co.tz/shop/5", verificationStatus = "VERIFIED",
            supportsDelivery = true, supportsPickup = true, latitude = -6.8150, longitude = 39.2880,
            address = "Posta Mpya", city = "Dar es Salaam", region = "Ilala", buildingName = "Samora Tower",
            floor = "2", shopNumber = "204", street = "Samora Avenue", landmark = "Near Askari Monument", logoUrl = "https://images.unsplash.com/photo-1562654501-a0ccc0fc3fb1?w=400",
            rating = 4.5, reviewCount = 29, paidPhotoAllowance = 0, imageUrls = listOf("https://images.unsplash.com/photo-1562654501-a0ccc0fc3fb1?w=400"), whatsapp = "+255711000005", openingHours = "Mon–Sat: 08:00 AM – 08:00 PM"
        ),
        BusinessDto(
            id = 6, ownerId = 3, name = "Mwenge Fresh Groceries & Grains Depot", description = "Wholesale and retail supplier of pure Kyela rice, wheat flour, sunflower cooking oil, and fresh spices.",
            phone = "+255711000006", email = "mwenge@mtanav.tz", websiteUrl = "https://mtanav.co.tz/shop/6", verificationStatus = "UNVERIFIED",
            supportsDelivery = true, supportsPickup = true, latitude = -6.7680, longitude = 39.2310,
            address = "Mwenge Bus Terminal Market", city = "Dar es Salaam", region = "Kinondoni", buildingName = "Mwenge Market Block C",
            floor = "Ground", shopNumber = "C-12", street = "Bagamoyo Road", landmark = "Opposite Mwenge Woodcarvers", logoUrl = "https://images.unsplash.com/photo-1586201375761-83865001e31c?w=400",
            rating = 4.4, reviewCount = 22, paidPhotoAllowance = 0, imageUrls = listOf("https://images.unsplash.com/photo-1586201375761-83865001e31c?w=400"), whatsapp = "+255711000006", openingHours = "Mon–Sat: 06:30 AM – 08:00 PM"
        ),
        BusinessDto(
            id = 7, ownerId = 2, name = "Kinondoni Care Pharmacy & Beauty Studio", description = "Registered community pharmacy, genuine skincare products, perfumes, and professional beauty studio.",
            phone = "+255711000007", email = "kinondoni@mtanav.tz", websiteUrl = "https://mtanav.co.tz/shop/7", verificationStatus = "VERIFIED",
            supportsDelivery = true, supportsPickup = true, latitude = -6.7910, longitude = 39.2620,
            address = "Manyanya Street, Kinondoni Studio", city = "Dar es Salaam", region = "Kinondoni", buildingName = "Studio Arcade",
            floor = "Ground", shopNumber = "Shop 2", street = "Manyanya Street", landmark = "Near Kinondoni Studio Bus Stop", logoUrl = "https://images.unsplash.com/photo-1560066984-138dadb4c035?w=400",
            rating = 4.9, reviewCount = 74, paidPhotoAllowance = 0, imageUrls = listOf("https://images.unsplash.com/photo-1560066984-138dadb4c035?w=400"), whatsapp = "+255711000007", openingHours = "Mon–Sun: 08:00 AM – 10:00 PM"
        ),
        BusinessDto(
            id = 8, ownerId = 3, name = "Ubungo Parts, Spares & Tool Depot", description = "Genuine vehicle spare parts, maintenance-free car batteries, Bridgestone tires, and power tools.",
            phone = "+255711000008", email = "ubungo@mtanav.tz", websiteUrl = "https://mtanav.co.tz/shop/8", verificationStatus = "VERIFIED",
            supportsDelivery = true, supportsPickup = true, latitude = -6.7990, longitude = 39.2080,
            address = "Morogoro Road, Ubungo External", city = "Dar es Salaam", region = "Ubungo", buildingName = "External Trade Complex",
            floor = "Ground", shopNumber = "E-05", street = "Morogoro Road", landmark = "Near Ubungo Flyover", logoUrl = "https://images.unsplash.com/photo-1486006920555-c77dce18193b?w=400",
            rating = 4.7, reviewCount = 41, paidPhotoAllowance = 0, imageUrls = listOf("https://images.unsplash.com/photo-1486006920555-c77dce18193b?w=400"), whatsapp = "+255711000008", openingHours = "Mon–Sat: 07:30 AM – 07:00 PM"
        )
    )

    @Suppress("UNUSED_PARAMETER")
    private fun getFallbackMapBusinesses(
        productId: Long?,
        serviceId: Long?,
        query: String?,
        category: String?,
        subcategory: String?,
        minPrice: Double?,
        maxPrice: Double?,
        distanceKm: Double?,
        userLat: Double?,
        userLng: Double?,
        region: String?,
        district: String?,
        neighbourhood: String?,
        inStockOnly: Boolean?,
        verifiedOnly: Boolean?,
        promotionsOnly: Boolean?,
        minRating: Double?,
        availableNow: Boolean?,
        sort: SortOption?,
        keywords: List<String>? = null,
        listingType: String? = null,
        freeOnly: Boolean? = null,
        shipsNationwide: Boolean? = null
    ): List<BusinessMapDto> {
        val allBusinesses = listOf(
            BusinessMapDto(1, "Kariakoo Wholesale Fashion & Shoes", -6.8182, 39.2778, "Swahili Street / Aggrey, Kariakoo", "Dar es Salaam", "Ilala", "Kariakoo Commercial Complex", "A-12", 4.8, 52, "https://images.unsplash.com/photo-1555529669-e69e7aa0ba9a?w=400", "Shoes & Fashion", 45000.0, shipsNationwide = true, phone = "+255711000001", type = "product", category = "fashion", categories = listOf("fashion", "home"), verified = true),
            BusinessMapDto(2, "Mlimani Tech Hub & Electronics", -6.7725, 39.2215, "Mlimani City Mall, Sinza", "Dar es Salaam", "Ubungo", "Mlimani Mall Block B", "B-104", 4.7, 45, "https://images.unsplash.com/photo-1526738549149-8e07eca6c147?w=400", "Laptops & Phones", 850000.0, shipsNationwide = true, phone = "+255711000002", type = "product", category = "electronics", categories = listOf("electronics", "phones"), verified = true),
            BusinessMapDto(3, "Sinza Mori Hardware & Home Supplies", -6.7845, 39.2280, "Shekilango Road, Sinza Mori", "Dar es Salaam", "Kinondoni", "Mori Plaza", "Shop 5", 4.6, 38, "https://images.unsplash.com/photo-1581235720704-06d3acfcb36f?w=400", "Cement & Tools", 21500.0, shipsNationwide = true, phone = "+255711000003", type = "product", category = "hardware", categories = listOf("hardware", "furniture", "home"), verified = true),
            BusinessMapDto(4, "Mikocheni Auto Care & Detailing Garage", -6.7580, 39.2450, "Old Bagamoyo Road, Mikocheni B", "Dar es Salaam", "Kinondoni", "Mikocheni Auto Yard", "Yard 1", 4.8, 60, "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=400", "Garage & Car Wash", 25000.0, phone = "+255711000004", type = "service", category = "garage", categories = listOf("garage", "autoparts"), verified = true),
            BusinessMapDto(5, "Posta Quick Print, Cyber & Tech Clinic", -6.8150, 39.2880, "Samora Avenue, Posta Mpya", "Dar es Salaam", "Ilala", "Samora Tower", "204", 4.5, 29, "https://images.unsplash.com/photo-1562654501-a0ccc0fc3fb1?w=400", "Printing & Phone Repair", 35000.0, phone = "+255711000005", type = "both", category = "printing", categories = listOf("printing", "phone_repair", "stationery"), verified = true),
            BusinessMapDto(6, "Mwenge Fresh Groceries & Grains Depot", -6.7680, 39.2310, "Mwenge Bus Terminal Market", "Dar es Salaam", "Kinondoni", "Mwenge Market Block C", "C-12", 4.4, 22, "https://images.unsplash.com/photo-1586201375761-83865001e31c?w=400", "Kyela Rice & Flour", 18500.0, phone = "+255711000006", type = "product", category = "food", categories = listOf("food"), verified = false),
            BusinessMapDto(7, "Kinondoni Care Pharmacy & Beauty Studio", -6.7910, 39.2620, "Manyanya Street, Kinondoni Studio", "Dar es Salaam", "Kinondoni", "Studio Arcade", "Shop 2", 4.9, 74, "https://images.unsplash.com/photo-1560066984-138dadb4c035?w=400", "Health & Skincare", 24000.0, phone = "+255711000007", type = "both", category = "health", categories = listOf("health", "beauty", "salon"), verified = true),
            BusinessMapDto(8, "Ubungo Parts, Spares & Tool Depot", -6.7990, 39.2080, "Morogoro Road, Ubungo External", "Dar es Salaam", "Ubungo", "External Trade Complex", "E-05", 4.7, 41, "https://images.unsplash.com/photo-1486006920555-c77dce18193b?w=400", "Car Batteries & Tires", 240000.0, shipsNationwide = true, phone = "+255711000008", type = "product", category = "autoparts", categories = listOf("autoparts", "hardware"), verified = true),
            BusinessMapDto(9, "Posta Financial Wakala & Forex Exchange", -6.8132, 39.2865, "Azikiwe Street, Posta", "Dar es Salaam", "Ilala", "Azikiwe Tower", "G-03", 4.6, 31, null, "Banking & Wakala", 0.0, phone = "+255711000009", type = "service", category = "financial", categories = listOf("financial"), verified = true),
            BusinessMapDto(10, "Sinza Executive Barber & Grooming Lounge", -6.7810, 39.2230, "Sinza Palestina Road, Sinza", "Dar es Salaam", "Ubungo", "Palestina Plaza", "Shop 4", 4.7, 28, null, "Executive Haircut", 15000.0, phone = "+255711000010", type = "service", category = "salon", categories = listOf("salon"), verified = false),
            BusinessMapDto(20, "Arusha Clocktower Electronics & Phones", -3.3869, 36.6830, "Sokoine Road, Clocktower, Arusha", "Arusha", "Arusha City", null, null, 4.8, 34, "https://images.unsplash.com/photo-1526738549149-8e07eca6c147?w=400", "Smartphones & Laptops", 420000.0, shipsNationwide = true, phone = "+255711000020", type = "product", category = "electronics", categories = listOf("electronics", "phones"), verified = true),
            BusinessMapDto(21, "Mwanza Rock City Auto & Spare Garage", -2.5164, 32.9175, "Kenyatta Road, Nyamagana, Mwanza", "Mwanza", "Nyamagana", null, null, 4.7, 27, "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=400", "Auto Diagnostics & Spares", 30000.0, shipsNationwide = false, phone = "+255711000021", type = "service", category = "garage", categories = listOf("garage"), verified = true),
            BusinessMapDto(22, "Dodoma Capital Fashion & Textiles", -6.1630, 35.7516, "Nyerere Road, Dodoma City", "Dodoma", "Dodoma City", null, null, 4.6, 19, "https://images.unsplash.com/photo-1555529669-e69e7aa0ba9a?w=400", "Kitenge & Shoes", 38000.0, shipsNationwide = true, phone = "+255711000022", type = "product", category = "fashion", categories = listOf("fashion"), verified = true),
            BusinessMapDto(23, "Mbeya Highlands Agro & Groceries", -8.9094, 33.4608, "Mwanjelwa Market, Mbeya City", "Mbeya", "Mbeya City", null, null, 4.9, 41, "https://images.unsplash.com/photo-1586201375761-83865001e31c?w=400", "Kyela Super Rice", 3200.0, shipsNationwide = true, phone = "+255711000023", type = "product", category = "food", categories = listOf("food"), verified = true),
            BusinessMapDto(24, "Stone Town Spice & Beauty Boutique", -6.1659, 39.2026, "Darajani Street, Stone Town, Zanzibar", "Zanzibar", "Mjini Magharibi", null, null, 4.8, 39, "https://images.unsplash.com/photo-1560066984-138dadb4c035?w=400", "Spices & Skincare", 18000.0, shipsNationwide = true, phone = "+255711000024", type = "product", category = "beauty", categories = listOf("beauty", "food"), verified = true),
            BusinessMapDto(25, "Morogoro Msamvu Hardware & Printing Hub", -6.8278, 37.6591, "Madaraka Road, Morogoro Municipal", "Morogoro", "Morogoro Municipal", null, null, 4.5, 18, "https://images.unsplash.com/photo-1581235720704-06d3acfcb36f?w=400", "Hardware & Printing", 15000.0, shipsNationwide = false, phone = "+255711000025", type = "both", category = "hardware", categories = listOf("hardware", "printing"), verified = true),
            BusinessMapDto(11, "Mikocheni Home Laundry & Dry Cleaning", -6.7620, 39.2510, "Rose Garden Road, Mikocheni A", "Dar es Salaam", "Kinondoni", "Mikocheni Arcade", "Shop 1", 4.8, 33, null, "Dry Cleaning", 18000.0, phone = "+255711000011", type = "service", category = "home_laundry", categories = listOf("home_laundry"), verified = true),
            BusinessMapDto(12, "Ubungo Fundi Electrical & Solar Solutions", -6.7950, 39.2010, "Morogoro Road, Ubungo Maji", "Dar es Salaam", "Ubungo", "Ubungo Service Hub", "B-02", 4.6, 26, null, "House Wiring & Solar", 150000.0, phone = "+255711000012", type = "service", category = "fundi", categories = listOf("fundi", "hardware"), verified = true),
            BusinessMapDto(13, "Mwenge Express Bodaboda & Courier Cargo", -6.7650, 39.2290, "Mwenge ITA Road, Mwenge", "Dar es Salaam", "Kinondoni", "Mwenge Rider Terminal", "Bay 3", 4.7, 50, null, "Parcel Delivery", 5000.0, phone = "+255711000013", type = "service", category = "delivery", categories = listOf("delivery"), verified = true),
            BusinessMapDto(14, "Mlimani Vocational & Tech Training Center", -6.7760, 39.2180, "University Road, Survey, Mlimani", "Dar es Salaam", "Ubungo", "Survey Academy Complex", "Block A", 4.8, 40, null, "Driving & Coding Course", 180000.0, phone = "+255711000014", type = "service", category = "education", categories = listOf("education"), verified = true),
            BusinessMapDto(15, "Kariakoo Utensils & Stainless Steel Mart", -6.8170, 39.2740, "Msimbazi Street / Nyamwezi, Kariakoo", "Dar es Salaam", "Ilala", "Msimbazi Trade Plaza", "S-04", 4.7, 37, null, "Cookware & Sufuria", 95000.0, phone = "+255711000015", type = "product", category = "home", categories = listOf("home", "food"), verified = true),
            BusinessMapDto(101, "Coco Beach (Fukwe za Umma Oysterbay)", -6.7510, 39.2770, "Toure Drive, Oysterbay", "Dar es Salaam", "Kinondoni", "Oysterbay Beachfront", null, 4.7, 128, null, "Public Beach", null, supportsDelivery = false, supportsPickup = false, phone = null, type = "public", category = "beaches", categories = listOf("beaches"), verified = true),
            BusinessMapDto(102, "University of Dar es Salaam (UDSM)", -6.7810, 39.2055, "University Road, Ubungo", "Dar es Salaam", "Ubungo", "Mlimani Main Campus", null, 4.8, 210, null, "Chuo Kikuu", null, supportsDelivery = false, supportsPickup = false, phone = null, type = "public", category = "schools", categories = listOf("schools"), verified = true),
            BusinessMapDto(103, "St. Joseph Catholic Cathedral", -6.8178, 39.2892, "Sokoine Drive, Posta", "Dar es Salaam", "Ilala", "Cathedral Grounds", null, 4.9, 95, null, "Kanisa Katoliki", null, supportsDelivery = false, supportsPickup = false, phone = null, type = "public", category = "worship", categories = listOf("worship"), verified = true),
            BusinessMapDto(104, "Magufuli Bus Terminal (Stendi Kuu) & NIDA Hub", -6.7885, 39.1325, "Morogoro Road, Mbezi Luis", "Dar es Salaam", "Ubungo", "Magufuli Terminal", null, 4.5, 160, null, "Stendi & Government Services", null, supportsDelivery = false, supportsPickup = false, phone = null, type = "public", category = "government", categories = listOf("government"), verified = true),
            BusinessMapDto(105, "Kariakoo Main Market (Soko Kuu)", -6.8191, 39.2764, "Sikukuu & Swahili Street, Kariakoo", "Dar es Salaam", "Ilala", "Soko Kuu Complex", null, 4.6, 305, null, "Soko Kuu", null, supportsDelivery = false, supportsPickup = false, phone = null, type = "public", category = "markets", categories = listOf("markets"), verified = true)
        )

        val keywordTags = mapOf(
            1L to listOf("household", "kitchen", "spoon", "pan", "pot", "cookware", "rice", "food", "grocery", "groceries", "mchele", "kijiko", "utensil"),
            2L to listOf("electronic", "electronics", "phone", "phones", "smartphone", "charger", "laptop", "computer", "tv", "speaker", "tablet", "cable", "simu"),
            3L to listOf("hardware", "kitchen", "spoon", "pan", "furniture", "tool", "paint", "cement", "plumbing", "electrical", "hammer", "shoe", "shoes"),
            4L to listOf("garage", "mechanic", "car wash", "auto", "tire", "tyre", "engine", "battery", "spare", "car", "oil change"),
            5L to listOf("printing", "copy", "photocopy", "scanning", "design", "phone repair", "computer repair", "laptop repair", "repair", "charger", "delivery", "bodaboda", "washing", "laundry"),
            6L to listOf("fashion", "shoe", "shoes", "viatu", "cloth", "clothes", "nguo", "shirt", "dress", "trouser", "bag", "watch", "beauty"),
            7L to listOf("salon", "barber", "hair", "spa", "massage", "nail", "beauty", "cosmetic", "lotion", "perfume", "health", "clinic", "pharmacy"),
            8L to listOf("financial", "banking", "bank", "wakala", "mpesa", "m-pesa", "tigopesa", "airtel", "money", "microfinance", "insurance", "accounting")
        )

        val activeSub = subcategory?.trim()?.lowercase() ?: when {
            productId == 3L -> "phones"
            productId == 5L -> "shoes"
            productId == 2L -> "rice"
            productId == 4L -> "chargers"
            productId == 1L -> "spoon"
            serviceId == 2L -> "garage"
            serviceId == 9L -> "car wash"
            serviceId == 4L -> "salon"
            serviceId == 7L -> "phone repair"
            else -> null
        }

        val cleanKeywords = keywords.orEmpty().map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        var filtered = when {
            cleanKeywords.isNotEmpty() -> {
                allBusinesses.filter { b ->
                    val tags = keywordTags[b.id].orEmpty()
                    val haystack = "${b.name} ${b.matchingItemName.orEmpty()} ${tags.joinToString(" ")}".lowercase()
                    cleanKeywords.any { kw -> haystack.contains(kw) }
                }
            }
            activeSub != null -> {
                when {
                    activeSub.contains("phone") && !activeSub.contains("repair") ->
                        allBusinesses.filter { it.id == 2L }.map { it.copy(matchingItemName = "Phones", startingPrice = 2400000.0) }
                    activeSub.contains("shoe") ->
                        allBusinesses.filter { it.id == 3L || it.id == 6L }.map { it.copy(matchingItemName = "Shoes") }
                    activeSub.contains("rice") ->
                        allBusinesses.filter { it.id == 1L }.map { it.copy(matchingItemName = "Rice", startingPrice = 3500.0) }
                    activeSub.contains("charger") ->
                        allBusinesses.filter { it.id == 2L || it.id == 5L }.map { it.copy(matchingItemName = "Chargers", startingPrice = 25000.0) }
                    activeSub.contains("spoon") ->
                        allBusinesses.filter { it.id == 1L || it.id == 3L }.map { it.copy(matchingItemName = "Spoon", startingPrice = 2800.0) }
                    activeSub.contains("garage") ->
                        allBusinesses.filter { it.id == 4L }.map { it.copy(matchingItemName = "Garage", startingPrice = 80000.0) }
                    activeSub.contains("wash") ->
                        allBusinesses.filter { it.id == 4L }.map { it.copy(matchingItemName = "Car Wash", startingPrice = 15000.0) }
                    activeSub.contains("salon") ->
                        allBusinesses.filter { it.id == 7L }.map { it.copy(matchingItemName = "Salon", startingPrice = 25000.0) }
                    activeSub.contains("repair") ->
                        allBusinesses.filter { it.id == 5L }.map { it.copy(matchingItemName = "Phone Repair", startingPrice = 35000.0) }
                    else -> allBusinesses.filter {
                        it.name.lowercase().contains(activeSub) ||
                        it.address.lowercase().contains(activeSub) ||
                        (it.matchingItemName?.lowercase()?.contains(activeSub) == true)
                    }
                }
            }
            query != null && query.isNotBlank() -> {
                val q = query.trim().lowercase()
                allBusinesses.filter { b ->
                    val tags = keywordTags[b.id].orEmpty().joinToString(" ")
                    b.name.lowercase().contains(q) || b.address.lowercase().contains(q) ||
                        (b.matchingItemName?.lowercase()?.contains(q) == true) || tags.contains(q)
                }
            }
            else -> allBusinesses
        }

        if (!neighbourhood.isNullOrBlank()) {
            val n = neighbourhood.trim().lowercase()
            filtered = filtered.filter {
                it.address.lowercase().contains(n) || it.city.lowercase().contains(n) || it.name.lowercase().contains(n)
            }
        }

        if (!district.isNullOrBlank() && district != "All Districts") {
            val d = district.trim().lowercase()
            filtered = filtered.filter {
                it.address.lowercase().contains(d) || it.city.lowercase().contains(d)
            }
        }

        if (!region.isNullOrBlank() && region != "All Regions" && region != "All Tanzania") {
            filtered = filtered.filter {
                TanzaniaRegions.matchesRegion(region, it.city, it.region, it.address)
            }
        }
        if (shipsNationwide == true) {
            filtered = filtered.filter { it.shipsNationwide }
        }

        val reqType = listingType?.trim()?.lowercase()?.let {
            when (it) {
                "products", "product" -> "product"
                "services", "service" -> "service"
                "public", "public_place", "public_places" -> "public"
                else -> it
            }
        }
        if (reqType == "product") {
            filtered = filtered.filter { it.type == "product" || it.type == "both" }
        } else if (reqType == "service") {
            filtered = filtered.filter { it.type == "service" || it.type == "both" }
        } else if (reqType == "public") {
            filtered = filtered.filter { it.type == "public" }
        }
        if (!category.isNullOrBlank()) {
            val catId = category.trim().lowercase()
            filtered = filtered.filter {
                it.category?.lowercase() == catId || it.categories.any { c -> c.lowercase() == catId }
            }
        }
        if (freeOnly == true && reqType == "service") {
            filtered = filtered.filter { (it.startingPrice ?: 0.0) == 0.0 }
        }

        if (minPrice != null) {
            filtered = filtered.filter { it.startingPrice == null || it.startingPrice >= minPrice }
        }
        if (maxPrice != null) {
            filtered = filtered.filter { it.startingPrice != null && it.startingPrice <= maxPrice }
        }
        if (distanceKm != null && userLat != null && userLng != null) {
            filtered = filtered.filter {
                calculateDistanceKm(userLat, userLng, it.latitude, it.longitude) <= distanceKm
            }
        }
        if (minRating != null) {
            filtered = filtered.filter { it.rating >= minRating }
        }
        if (reqType != "service" && (availableNow == true || inStockOnly == true)) {
            filtered = filtered.filter { it.supportsDelivery || it.supportsPickup }
        }

        if (sort != null) {
            filtered = when (sort) {
                SortOption.LOWEST_PRICE -> filtered.sortedBy { it.startingPrice ?: Double.MAX_VALUE }
                SortOption.HIGHEST_RATING -> filtered.sortedByDescending { it.rating }
                SortOption.NEAREST -> {
                    if (userLat != null && userLng != null) {
                        filtered.sortedBy { calculateDistanceKm(userLat, userLng, it.latitude, it.longitude) }
                    } else {
                        filtered
                    }
                }
            }
        }

        return filtered
    }

    private fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = (lat2 - lat1) * (PI / 180.0)
        val dLon = (lon2 - lon1) * (PI / 180.0)
        val a = sin(dLat / 2).pow(2.0) + cos(lat1 * (PI / 180.0)) * cos(lat2 * (PI / 180.0)) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    private fun matchCategoryAlias(requested: String, actual: String): Boolean {
        val req = requested.lowercase()
        val act = actual.lowercase()
        if (req == "all" || req == "all categories") return true
        if (req == act || act.contains(req)) return true
        if (req.contains("delivery") && (act.contains("delivery") || act.contains("logistics") || act.contains("courier") || act.contains("rider"))) return true
        if ((req.contains("shop") || req.contains("assistant") || req.contains("retail") || req.contains("sales")) &&
            (act.contains("shop") || act.contains("assistant") || act.contains("retail") || act.contains("sales") || act.contains("market"))) return true
        if ((req.contains("casual") || req.contains("vibarua") || req.contains("temp")) &&
            (act.contains("casual") || act.contains("vibarua") || act.contains("temporary") || act.contains("loading"))) return true
        if ((req.contains("repair") || req.contains("fundi") || req.contains("construct") || req.contains("trade")) &&
            (act.contains("repair") || act.contains("fundi") || act.contains("technical") || act.contains("construct") || act.contains("trade"))) return true
        if (req.contains("hospit") && (act.contains("hospit") || act.contains("food") || act.contains("clean"))) return true
        if (req.contains("tech") && (act.contains("tech") || act.contains("it") || act.contains("software") || act.contains("repair"))) return true
        if (req.contains("office") && (act.contains("office") || act.contains("admin"))) return true
        if (req.contains("market") && (act.contains("market") || act.contains("sales"))) return true
        return false
    }

    private fun String.capitalizeWords(): String = this.split(" ")
        .joinToString(" ") { it.replaceFirstChar { char -> if (char.isLowerCase()) char.titlecase() else char.toString() } }
}
