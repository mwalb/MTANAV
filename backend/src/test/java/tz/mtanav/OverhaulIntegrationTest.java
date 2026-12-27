package tz.mtanav;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.business.Business;
import tz.mtanav.business.BusinessRepository;
import tz.mtanav.business.VerificationStatus;
import tz.mtanav.product.BusinessProduct;
import tz.mtanav.product.BusinessProductRepository;
import tz.mtanav.product.Product;
import tz.mtanav.product.ProductAvailability;
import tz.mtanav.product.ProductRepository;
import tz.mtanav.service.BusinessServiceEntity;
import tz.mtanav.service.BusinessServiceRepository;
import tz.mtanav.service.ServiceEntity;
import tz.mtanav.service.ServiceRepository;
import tz.mtanav.user.Role;
import tz.mtanav.user.RoleName;
import tz.mtanav.user.RoleRepository;
import tz.mtanav.user.User;
import tz.mtanav.user.UserRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class OverhaulIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BusinessRepository businessRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private BusinessProductRepository businessProductRepository;

    @Autowired
    private ServiceRepository serviceRepository;

    @Autowired
    private BusinessServiceRepository businessServiceRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private User verifiedOwner;
    private Business verifiedShop;
    private Business unverifiedShop;
    private BusinessProduct verifiedPhoneProduct;

    @BeforeEach
    void setUp() {
        Role ownerRole = roleRepository.findByName(RoleName.ROLE_BUSINESS_OWNER)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_BUSINESS_OWNER).build()));
        roleRepository.findByName(RoleName.ROLE_CUSTOMER)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_CUSTOMER).build()));

        verifiedOwner = userRepository.save(User.builder()
                .email("overhaul-owner@mtanav.tz")
                .phoneNumber("+255713000001")
                .password("hashed-unused")
                .fullName("Overhaul Owner")
                .phoneVerified(true)
                .roles(Set.of(ownerRole))
                .build());

        verifiedShop = businessRepository.save(Business.builder()
                .owner(verifiedOwner)
                .name("Verified Kariakoo Phones")
                .description("Phones and repair")
                .phone("+255713000001")
                .verificationStatus(VerificationStatus.VERIFIED)
                .latitude(-6.8182)
                .longitude(39.2778)
                .address("Swahili Street, Kariakoo")
                .city("Dar es Salaam")
                .rating(4.5)
                .reviewCount(10)
                .build());

        unverifiedShop = businessRepository.save(Business.builder()
                .owner(verifiedOwner)
                .name("New Unverified Sinza Phones")
                .description("New phone shop in Sinza")
                .phone("+255713000002")
                .verificationStatus(VerificationStatus.UNVERIFIED)
                .latitude(-6.8180)
                .longitude(39.2775)
                .address("Sinza Mori")
                .city("Dar es Salaam")
                .rating(4.9)
                .reviewCount(2)
                .build());

        Product phone = productRepository.save(Product.builder()
                .name("Samsung Smartphone")
                .quickProduct(true)
                .description("Android phone")
                .build());

        verifiedPhoneProduct = businessProductRepository.save(BusinessProduct.builder()
                .business(verifiedShop)
                .product(phone)
                .price(BigDecimal.valueOf(350000))
                .availableQuantity(10)
                .availabilityStatus(ProductAvailability.IN_STOCK)
                .category("Phones & Accessories")
                .subcategory("Smartphones")
                .build());

        businessProductRepository.save(BusinessProduct.builder()
                .business(unverifiedShop)
                .product(phone)
                .price(BigDecimal.valueOf(340000))
                .availableQuantity(5)
                .availabilityStatus(ProductAvailability.IN_STOCK)
                .category("Phones & Accessories")
                .subcategory("Smartphones")
                .build());

        ServiceEntity repair = serviceRepository.save(ServiceEntity.builder()
                .name("Garage Engine Tune-Up")
                .description("Auto mechanic garage")
                .build());

        businessServiceRepository.save(BusinessServiceEntity.builder()
                .business(verifiedShop)
                .service(repair)
                .price(BigDecimal.valueOf(45000))
                .durationMinutes(60)
                .available(true)
                .category("Garage & Car Wash")
                .subcategory("Mechanic")
                .build());
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String otpSignup(String rawPhone, String fullName, String role, String shopName, String areaStreet) throws Exception {
        MvcResult reqRes = mockMvc.perform(post("/api/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "phoneNumber", rawPhone,
                                "purpose", "REGISTER",
                                "channel", "WHATSAPP"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.devCode").isNotEmpty())
                .andReturn();

        String devCode = readJson(reqRes).path("data").path("devCode").asText();
        Map<String, Object> verifyBody = new java.util.HashMap<>();
        verifyBody.put("phoneNumber", rawPhone);
        verifyBody.put("code", devCode);
        verifyBody.put("purpose", "REGISTER");
        verifyBody.put("fullName", fullName);
        verifyBody.put("role", role);
        if (shopName != null) verifyBody.put("shopName", shopName);
        if (areaStreet != null) verifyBody.put("areaStreet", areaStreet);

        MvcResult verifyRes = mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        return readJson(verifyRes).path("data").path("token").asText();
    }

    @Test
    @DisplayName("DISCOVERY: Default map includes UNVERIFIED shops and boosts VERIFIED ranking; verifiedOnly filters properly")
    void testUnverifiedVisibilityAndVerifiedBoost() throws Exception {
        MvcResult allRes = mockMvc.perform(get("/api/businesses/map")
                        .param("userLat", "-6.8180")
                        .param("userLng", "39.2775")
                        .param("sort", "NEAREST"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode allData = readJson(allRes).path("data");
        assertThat(allData.size()).isGreaterThanOrEqualTo(2);
        // Verified shop is ~0.04 km away vs unverified ~0.00 km away; -0.25 km boost ranks Verified first
        assertThat(allData.get(0).path("name").asText()).isEqualTo("Verified Kariakoo Phones");
        List<String> names = new java.util.ArrayList<>();
        allData.forEach(n -> names.add(n.path("name").asText()));
        assertThat(names).contains("Verified Kariakoo Phones", "New Unverified Sinza Phones");

        MvcResult verifiedOnlyRes = mockMvc.perform(get("/api/businesses/map")
                        .param("verifiedOnly", "true"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode verifiedData = readJson(verifiedOnlyRes).path("data");
        List<String> vNames = new java.util.ArrayList<>();
        verifiedData.forEach(n -> vNames.add(n.path("name").asText()));
        assertThat(vNames).contains("Verified Kariakoo Phones")
                .doesNotContain("New Unverified Sinza Phones");
    }

    @Test
    @DisplayName("CATEGORIES & SEARCH: 2-level subcategory filter, Swahili synonyms, and grouped search suggestions")
    void testCategoriesSwahiliAndGroupedSearch() throws Exception {
        MvcResult subRes = mockMvc.perform(get("/api/businesses/map")
                        .param("type", "product")
                        .param("category", "phones")
                        .param("subcategory", "smartphones"))
                .andExpect(status().isOk())
                .andReturn();

        List<String> subNames = new java.util.ArrayList<>();
        readJson(subRes).path("data").forEach(n -> subNames.add(n.path("name").asText()));
        assertThat(subNames).contains("Verified Kariakoo Phones", "New Unverified Sinza Phones");

        // Swahili synonym search: "simu" -> "phone"
        MvcResult swPhoneRes = mockMvc.perform(get("/api/businesses/map").param("query", "simu"))
                .andExpect(status().isOk())
                .andReturn();
        List<String> swPhoneNames = new java.util.ArrayList<>();
        readJson(swPhoneRes).path("data").forEach(n -> swPhoneNames.add(n.path("name").asText()));
        assertThat(swPhoneNames).contains("Verified Kariakoo Phones");

        // Swahili synonym search: "gereji" -> "garage"
        MvcResult swGarageRes = mockMvc.perform(get("/api/businesses/map").param("query", "gereji"))
                .andExpect(status().isOk())
                .andReturn();
        List<String> swGarageNames = new java.util.ArrayList<>();
        readJson(swGarageRes).path("data").forEach(n -> swGarageNames.add(n.path("name").asText()));
        assertThat(swGarageNames).contains("Verified Kariakoo Phones");

        // Grouped search suggestions: PRODUCT, SERVICE (with real businessId & price), BUSINESS
        MvcResult sugProd = mockMvc.perform(get("/api/search/suggestions").param("q", "simu"))
                .andExpect(status().isOk())
                .andReturn();
        boolean hasProduct = false;
        boolean hasBizUnverified = false;
        for (JsonNode n : readJson(sugProd).path("data")) {
            if ("PRODUCT".equals(n.path("type").asText())) hasProduct = true;
            if ("BUSINESS".equals(n.path("type").asText()) && "New Unverified Sinza Phones".equals(n.path("name").asText())) {
                hasBizUnverified = true;
            }
        }
        assertThat(hasProduct).isTrue();
        assertThat(hasBizUnverified).isTrue();

        MvcResult sugSvc = mockMvc.perform(get("/api/search/suggestions").param("q", "gereji"))
                .andExpect(status().isOk())
                .andReturn();
        boolean hasServiceWithMeta = false;
        for (JsonNode n : readJson(sugSvc).path("data")) {
            if ("SERVICE".equals(n.path("type").asText())
                    && n.path("businessId").asLong(0) > 0
                    && n.path("price").asDouble(0) > 0) {
                hasServiceWithMeta = true;
            }
        }
        assertThat(hasServiceWithMeta).isTrue();
    }

    @Test
    @DisplayName("OTP AUTH: Atomic business owner signup, login OTP rejection/success, and password reset by TZ phone")
    void testOtpAuthAtomicShopAndPasswordReset() throws Exception {
        String token = otpSignup("0712345678", "Juma Mmiliki", "BUSINESS_OWNER", "Duka la Juma", "Sinza Mori");

        // Verify normalized user phone and atomic UNVERIFIED business with 0 stats
        User created = userRepository.findByPhoneNumber("+255712345678").orElseThrow();
        assertThat(created.isPhoneVerified()).isTrue();
        assertThat(created.getRoles().stream().map(r -> r.getName().name()).toList())
                .contains("ROLE_BUSINESS_OWNER");

        MvcResult myBizRes = mockMvc.perform(get("/api/businesses/owner")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode bizNode = readJson(myBizRes).path("data").get(0);
        assertThat(bizNode.path("name").asText()).isEqualTo("Duka la Juma");
        assertThat(bizNode.path("verificationStatus").asText()).isEqualTo("UNVERIFIED");
        assertThat(bizNode.path("shopViews").asInt()).isEqualTo(0);
        assertThat(bizNode.path("mapClicks").asInt()).isEqualTo(0);
        assertThat(bizNode.path("whatsappLeads").asInt()).isEqualTo(0);

        // OTP Login: reject invalid code, accept valid code
        MvcResult loginReq = mockMvc.perform(post("/api/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "phoneNumber", "0712345678",
                                "purpose", "LOGIN"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String loginCode = readJson(loginReq).path("data").path("devCode").asText();

        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "phoneNumber", "+255712345678",
                                "code", "000000",
                                "purpose", "LOGIN"
                        ))))
                .andExpect(status().is4xxClientError());

        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "phoneNumber", "+255712345678",
                                "code", loginCode,
                                "purpose", "LOGIN"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        // Password Reset via OTP + Login with TZ phone
        MvcResult resetReq = mockMvc.perform(post("/api/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "phoneNumber", "0712345678",
                                "purpose", "RESET_PASSWORD"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String resetCode = readJson(resetReq).path("data").path("devCode").asText();

        mockMvc.perform(post("/api/auth/password/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "phoneNumber", "0712345678",
                                "code", resetCode,
                                "newPassword", "StrongPass99"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "+255712345678",
                                "password", "StrongPass99"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    @DisplayName("CATALOG, VERIFICATION, TRACKING, COMMERCE, EARN & AUTH GUARDS")
    void testCatalogVerificationCommerceAndEarn() throws Exception {
        String ownerToken = otpSignup("0755111222", "Asha Duka", "BUSINESS_OWNER", "Asha Electronics", "Mwenge");
        String customerToken = otpSignup("0755333444", "Musa Mteja", "CUSTOMER", null, null);

        Long bizId = readJson(mockMvc.perform(get("/api/businesses/owner")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andReturn()).path("data").get(0).path("id").asLong();

        // >1000 char base64 TEXT photo storage + Product CRUD
        String bigBase64 = "data:image/jpeg;base64," + "A".repeat(1200);
        MvcResult createProd = mockMvc.perform(post("/api/businesses/" + bizId + "/products")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "USB-C Fast Charger",
                                "price", 25000,
                                "isNegotiable", true,
                                "category", "Phones & Accessories",
                                "availableQuantity", 8,
                                "imageUrl", bigBase64
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.imageUrl").value(bigBase64))
                .andReturn();
        Long prodId = readJson(createProd).path("data").path("id").asLong();

        mockMvc.perform(put("/api/businesses/" + bizId + "/products/" + prodId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "USB-C Fast Charger 65W",
                                "price", 28000,
                                "availableQuantity", 10,
                                "imageUrl", bigBase64
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productName").value("USB-C Fast Charger 65W"));

        // Service CRUD
        MvcResult createSvc = mockMvc.perform(post("/api/businesses/" + bizId + "/services")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Screen Replacement",
                                "price", 60000,
                                "durationMinutes", 45,
                                "isNegotiable", true,
                                "category", "Phone & PC Repair",
                                "imageUrl", bigBase64
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        Long svcId = readJson(createSvc).path("data").path("id").asLong();

        // Verification submission: UNVERIFIED -> PENDING
        mockMvc.perform(post("/api/businesses/" + bizId + "/verification")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idType", "NIDA",
                                "idNumber", "19900101-12345-00001-12",
                                "photoUrl", bigBase64,
                                "latitude", -6.7725,
                                "longitude", 39.2215
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.verificationIdType").value("NIDA"));

        // Tracking events increment real counters from 0 -> 1
        mockMvc.perform(post("/api/businesses/" + bizId + "/track").param("event", "VIEW"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/businesses/" + bizId + "/track").param("event", "WHATSAPP_LEAD"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/businesses/" + bizId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shopViews").value(1))
                .andExpect(jsonPath("$.data.whatsappLeads").value(1));

        // Order lifecycle: Customer creates -> Owner CONFIRMED -> READY_FOR_PICKUP -> COMPLETED
        MvcResult orderRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "businessId", bizId,
                                "orderType", "PICKUP",
                                "paymentMethod", "MIXX_BY_YAS",
                                "items", List.of(Map.of("businessProductId", prodId, "quantity", 1))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentMethod").value("MIXX_BY_YAS"))
                .andReturn();
        Long orderId = readJson(orderRes).path("data").path("id").asLong();

        mockMvc.perform(put("/api/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("CONFIRMED"));

        mockMvc.perform(put("/api/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("status", "READY_FOR_PICKUP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("READY_FOR_PICKUP"));

        mockMvc.perform(put("/api/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("status", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("COMPLETED"));

        // Separate order cancelled by customer
        Long cancelOrderId = readJson(mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "businessId", bizId,
                                "orderType", "PICKUP",
                                "paymentMethod", "M_PESA",
                                "items", List.of(Map.of("businessProductId", prodId, "quantity", 1))
                        ))))
                .andExpect(status().isOk())
                .andReturn()).path("data").path("id").asLong();

        mockMvc.perform(post("/api/orders/" + cancelOrderId + "/cancel")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("CANCELLED"));

        // Negotiated manual sale decrements stock and records DIRECT_SALE COMPLETED order
        int qtyBefore = businessProductRepository.findById(prodId).orElseThrow().getAvailableQuantity();
        mockMvc.perform(post("/api/orders/manual-sale")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "businessId", bizId,
                                "businessProductId", prodId,
                                "itemName", "USB-C Fast Charger 65W",
                                "finalPrice", 22000,
                                "quantity", 2,
                                "paymentMethod", "CASH_ON_DELIVERY"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderType").value("DIRECT_SALE"))
                .andExpect(jsonPath("$.data.orderStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.data.totalAmount").value(22000));
        int qtyAfter = businessProductRepository.findById(prodId).orElseThrow().getAvailableQuantity();
        assertThat(qtyAfter).isEqualTo(qtyBefore - 2);

        // Delete service & product cleanly
        mockMvc.perform(delete("/api/businesses/" + bizId + "/services/" + svcId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());

        // Real 0 Earn stats
        MvcResult earnRes = mockMvc.perform(get("/api/earn/dashboard")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode earn = readJson(earnRes).path("data");
        assertThat(earn.path("availableBalance").decimalValue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(earn.path("totalEarned").decimalValue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(earn.path("conversionRate").asText()).isEqualTo("0%");
        assertThat(earn.path("referralLinks")).isEmpty();
        assertThat(earn.path("commissions")).isEmpty();

        // Withdrawal destination + balance enforcement
        Long destId = readJson(mockMvc.perform(post("/api/withdrawals/destinations")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "providerName", "MIXX_BY_YAS",
                                "accountNumber", "+255755333444",
                                "accountHolderName", "Musa Mteja"
                        ))))
                .andExpect(status().isOk())
                .andReturn()).path("data").path("id").asLong();

        mockMvc.perform(post("/api/withdrawals")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "destinationId", destId,
                                "amount", 5000
                        ))))
                .andExpect(status().isBadRequest());

        // Payments auth guard & unauthenticated job-applications rejected (Spring Security returns 401 or 403)
        mockMvc.perform(get("/api/payments")).andExpect(result ->
                assertThat(result.getResponse().getStatus()).isIn(401, 403));
        mockMvc.perform(get("/api/payments").header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/me/job-applications")).andExpect(result ->
                assertThat(result.getResponse().getStatus()).isIn(401, 403));
    }

    @Test
    @DisplayName("DRAFT/PUBLISH VISIBILITY, WHATSAPP/HOURS & PRODUCT SPECS ROUND-TRIP")
    void draftPublishAndProductSpecsRoundTrip() throws Exception {
        String ownerToken = otpSignup("0755888999", "Juma Draft Owner", "BUSINESS_OWNER", "Draft Tech Shop", "Kinondoni");

        Long bizId = readJson(mockMvc.perform(get("/api/businesses/owner")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andReturn()).path("data").get(0).path("id").asLong();

        // Save shop as Draft with WhatsApp & opening hours
        mockMvc.perform(put("/api/businesses/" + bizId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Draft Tech Shop",
                                "whatsapp", "+255755888999",
                                "openingHours", "Mon–Sat: 09:00 – 19:00",
                                "isPublished", false,
                                "latitude", -6.7900,
                                "longitude", 39.2600
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isPublished").value(false))
                .andExpect(jsonPath("$.data.whatsapp").value("+255755888999"))
                .andExpect(jsonPath("$.data.openingHours").value("Mon–Sat: 09:00 – 19:00"));

        // Draft shop hidden from public map
        JsonNode mapBefore = readJson(mockMvc.perform(get("/api/businesses/map"))
                .andExpect(status().isOk())
                .andReturn()).path("data");
        for (JsonNode n : mapBefore) {
            assertThat(n.path("id").asLong()).isNotEqualTo(bizId);
        }

        // Add draft product with condition & specs
        MvcResult prodRes = mockMvc.perform(post("/api/businesses/" + bizId + "/products")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "HP EliteBook 840 G6",
                                "price", 1250000,
                                "category", "Laptops",
                                "condition", "Used",
                                "isPublished", false,
                                "specs", List.of(
                                        Map.of("key", "Storage", "value", "512GB SSD"),
                                        Map.of("key", "RAM", "value", "16GB")
                                )
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isPublished").value(false))
                .andExpect(jsonPath("$.data.condition").value("Used"))
                .andExpect(jsonPath("$.data.specs[0].key").value("Storage"))
                .andExpect(jsonPath("$.data.specs[0].value").value("512GB SSD"))
                .andReturn();
        Long prodId = readJson(prodRes).path("data").path("id").asLong();

        // Hidden from public products endpoint
        mockMvc.perform(get("/api/businesses/" + bizId + "/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());

        // Visible when includeDrafts=true
        mockMvc.perform(get("/api/businesses/" + bizId + "/products").param("includeDrafts", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(prodId))
                .andExpect(jsonPath("$.data[0].specs[1].value").value("16GB"));

        // Publish shop & product
        mockMvc.perform(put("/api/businesses/" + bizId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("isPublished", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isPublished").value(true));

        mockMvc.perform(put("/api/businesses/" + bizId + "/products/" + prodId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("isPublished", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isPublished").value(true));

        // Now visible on public map and public products endpoint
        JsonNode mapAfter = readJson(mockMvc.perform(get("/api/businesses/map"))
                .andExpect(status().isOk())
                .andReturn()).path("data");
        boolean found = false;
        for (JsonNode n : mapAfter) {
            if (n.path("id").asLong() == bizId) found = true;
        }
        assertThat(found).isTrue();

        mockMvc.perform(get("/api/businesses/" + bizId + "/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(prodId));
    }
}
