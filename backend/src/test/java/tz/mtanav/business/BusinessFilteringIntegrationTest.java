package tz.mtanav.business;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.product.*;
import tz.mtanav.service.*;
import tz.mtanav.user.*;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class BusinessFilteringIntegrationTest {

    @Autowired
    private BusinessService businessService;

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

    private Product spoon;
    private Product rice;
    private ServiceEntity garageService;
    private Business shopA;
    private Business shopB;
    private Business shopC;
    private Business garageShop;
    private Business hybridShop;

    @BeforeEach
    void setUp() {
        // Clean setup for test isolation
        businessServiceRepository.deleteAll();
        businessProductRepository.deleteAll();
        businessRepository.deleteAll();
        serviceRepository.deleteAll();
        productRepository.deleteAll();

        // Create test user/owner
        User owner = userRepository.findByEmail("owner1@mtanav.tz").orElseGet(() -> {
            Role role = roleRepository.findByName(RoleName.ROLE_BUSINESS_OWNER)
                    .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_BUSINESS_OWNER).build()));
            return userRepository.save(User.builder()
                    .email("owner1@mtanav.tz")
                    .password("password")
                    .fullName("Test Owner")
                    .roles(java.util.Set.of(role))
                    .build());
        });

        // Create products
        spoon = productRepository.save(Product.builder()
                .name("Spoon")
                .quickProduct(true)
                .quickProductIcon("🥄")
                .description("Kitchen Spoon")
                .build());

        rice = productRepository.save(Product.builder()
                .name("Rice")
                .quickProduct(true)
                .quickProductIcon("🍚")
                .description("Super Rice")
                .build());

        // Create Shop A (sells Spoon)
        shopA = businessRepository.save(Business.builder()
                .owner(owner)
                .name("Shop A (Spoon Seller)")
                .phone("+255711000001")
                .verificationStatus(VerificationStatus.VERIFIED)
                .latitude(-6.8182)
                .longitude(39.2778)
                .address("Kariakoo")
                .city("Dar es Salaam")
                .build());

        // Create Shop B (sells Rice)
        shopB = businessRepository.save(Business.builder()
                .owner(owner)
                .name("Shop B (Rice Seller)")
                .verificationStatus(VerificationStatus.VERIFIED)
                .latitude(-6.7725)
                .longitude(39.2215)
                .address("Mlimani")
                .city("Dar es Salaam")
                .build());

        // Create Shop C (sells Spoon)
        shopC = businessRepository.save(Business.builder()
                .owner(owner)
                .name("Shop C (Spoon & Furniture Seller)")
                .verificationStatus(VerificationStatus.VERIFIED)
                .latitude(-6.7845)
                .longitude(39.2280)
                .address("Sinza")
                .city("Dar es Salaam")
                .build());

        // Associate Shop A -> Spoon
        businessProductRepository.save(BusinessProduct.builder()
                .business(shopA)
                .product(spoon)
                .price(BigDecimal.valueOf(3000))
                .availabilityStatus(ProductAvailability.IN_STOCK)
                .build());

        // Associate Shop B -> Rice
        businessProductRepository.save(BusinessProduct.builder()
                .business(shopB)
                .product(rice)
                .price(BigDecimal.valueOf(3500))
                .availabilityStatus(ProductAvailability.IN_STOCK)
                .build());

        // Associate Shop C -> Spoon
        businessProductRepository.save(BusinessProduct.builder()
                .business(shopC)
                .product(spoon)
                .price(BigDecimal.valueOf(3500))
                .availabilityStatus(ProductAvailability.IN_STOCK)
                .build());

        // Service-only Garage & Car Wash
        garageService = serviceRepository.save(ServiceEntity.builder()
                .name("Garage")
                .icon("wrench")
                .description("Vehicle maintenance and repair")
                .build());

        garageShop = businessRepository.save(Business.builder()
                .owner(owner)
                .name("Demo Auto Garage & Car Wash (Mikocheni)")
                .verificationStatus(VerificationStatus.VERIFIED)
                .latitude(-6.7580)
                .longitude(39.2450)
                .address("Mikocheni B")
                .city("Dar es Salaam")
                .build());

        businessServiceRepository.save(BusinessServiceEntity.builder()
                .business(garageShop)
                .service(garageService)
                .price(BigDecimal.valueOf(80000))
                .durationMinutes(120)
                .available(true)
                .build());

        // Hybrid business (sells Spoon AND offers Garage service)
        hybridShop = businessRepository.save(Business.builder()
                .owner(owner)
                .name("Hybrid Shop & Service Hub")
                .verificationStatus(VerificationStatus.VERIFIED)
                .latitude(-6.8150)
                .longitude(39.2880)
                .address("Posta Mpya")
                .city("Dar es Salaam")
                .build());

        businessProductRepository.save(BusinessProduct.builder()
                .business(hybridShop)
                .product(spoon)
                .price(BigDecimal.valueOf(4000))
                .availabilityStatus(ProductAvailability.IN_STOCK)
                .build());

        businessServiceRepository.save(BusinessServiceEntity.builder()
                .business(hybridShop)
                .service(garageService)
                .price(BigDecimal.valueOf(50000))
                .durationMinutes(60)
                .available(true)
                .build());
    }

    @Test
    @DisplayName("STRICT FILTERING: Searching for Spoon returns ONLY Shop A and Shop C, excluding Shop B")
    void testFilteringByProductSpoon() {
        // When searching for Spoon
        List<BusinessMapDto> results = businessService.getMapBusinesses(spoon.getId(), null, null);

        // Then
        List<String> returnedShopNames = results.stream().map(BusinessMapDto::getName).toList();

        assertThat(results).hasSize(3);
        assertThat(returnedShopNames).contains("Shop A (Spoon Seller)", "Shop C (Spoon & Furniture Seller)", "Hybrid Shop & Service Hub");
        assertThat(returnedShopNames).doesNotContain("Shop B (Rice Seller)", "Demo Auto Garage & Car Wash (Mikocheni)");
    }

    @Test
    @DisplayName("STRICT FILTERING: Searching for Rice returns ONLY Shop B")
    void testFilteringByProductRice() {
        // When searching for Rice
        List<BusinessMapDto> results = businessService.getMapBusinesses(rice.getId(), null, null);

        // Then
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getName()).isEqualTo("Shop B (Rice Seller)");
    }

    @Test
    @DisplayName("COMBINED FILTERING: Price range and location filtering with AND logic")
    void testCombinedPriceAndLocationFiltering() {
        // Shop A sells Spoon for 3000 in Kariakoo
        // Shop C sells Spoon for 3500 in Sinza
        List<BusinessMapDto> cheapSpoons = businessService.getMapBusinesses(
                spoon.getId(), null, null, BigDecimal.valueOf(1000), BigDecimal.valueOf(3200),
                null, null, null, null, "Dar es Salaam", "Kariakoo", null, true, true, false, false, null, "LOWEST_PRICE"
        );

        assertThat(cheapSpoons).hasSize(1);
        assertThat(cheapSpoons.get(0).getName()).isEqualTo("Shop A (Spoon Seller)");
        assertThat(cheapSpoons.get(0).getStartingPrice()).isEqualByComparingTo(BigDecimal.valueOf(3000));
    }

    @Test
    @DisplayName("BROAD CATEGORY KEYWORDS: Matches Spoon & Pan shops, populates item, price, phone, and respects maxPrice")
    void testBroadCategoryKeywordsAndPhone() {
        List<BusinessMapDto> results = businessService.getMapBusinesses(
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null,
                List.of("spoon", "pan")
        );

        assertThat(results).hasSize(3);
        assertThat(results.stream().map(BusinessMapDto::getName).toList())
                .containsExactlyInAnyOrder("Shop A (Spoon Seller)", "Shop C (Spoon & Furniture Seller)", "Hybrid Shop & Service Hub");

        BusinessMapDto shopADto = results.stream()
                .filter(d -> d.getName().equals("Shop A (Spoon Seller)"))
                .findFirst()
                .orElseThrow();
        assertThat(shopADto.getMatchingItemName()).isEqualTo("Spoon");
        assertThat(shopADto.getStartingPrice()).isEqualByComparingTo(BigDecimal.valueOf(3000));
        assertThat(shopADto.getPhone()).isEqualTo("+255711000001");

        List<BusinessMapDto> maxPriced = businessService.getMapBusinesses(
                null, null, null, null, BigDecimal.valueOf(3200), null, null, null, null,
                null, null, null, null, null, null, null, null, null,
                List.of("spoon", "pan")
        );
        assertThat(maxPriced).hasSize(1);
        assertThat(maxPriced.get(0).getName()).isEqualTo("Shop A (Spoon Seller)");
    }

    @Test
    @DisplayName("TYPE & CATEGORY FILTERING: Products include product+both only; Services include service+both only; category=garage returns garage only")
    void testTypeAndCategoryFiltering() {
        List<BusinessMapDto> productsOnly = businessService.getMapBusinesses(
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, true, false, false, null, null,
                null, "product", null
        );
        assertThat(productsOnly.stream().map(BusinessMapDto::getName).toList())
                .containsExactlyInAnyOrder(
                        "Shop A (Spoon Seller)",
                        "Shop B (Rice Seller)",
                        "Shop C (Spoon & Furniture Seller)",
                        "Hybrid Shop & Service Hub"
                )
                .doesNotContain("Demo Auto Garage & Car Wash (Mikocheni)");

        List<BusinessMapDto> servicesOnly = businessService.getMapBusinesses(
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, true, false, false, null, null,
                null, "service", null
        );
        assertThat(servicesOnly.stream().map(BusinessMapDto::getName).toList())
                .containsExactlyInAnyOrder(
                        "Demo Auto Garage & Car Wash (Mikocheni)",
                        "Hybrid Shop & Service Hub"
                )
                .doesNotContain("Shop A (Spoon Seller)", "Shop B (Rice Seller)", "Shop C (Spoon & Furniture Seller)");

        List<BusinessMapDto> garageOnly = businessService.getMapBusinesses(
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, false, false, null, null,
                null, "service", "garage"
        );
        assertThat(garageOnly.stream().map(BusinessMapDto::getName).toList())
                .containsExactlyInAnyOrder("Demo Auto Garage & Car Wash (Mikocheni)", "Hybrid Shop & Service Hub");

        BusinessMapDto garageDto = garageOnly.stream()
                .filter(d -> d.getName().equals("Demo Auto Garage & Car Wash (Mikocheni)"))
                .findFirst()
                .orElseThrow();
        assertThat(garageDto.getType()).isEqualTo("service");
        assertThat(garageDto.getCategory()).isEqualTo("garage");

        BusinessMapDto hybridDto = garageOnly.stream()
                .filter(d -> d.getName().equals("Hybrid Shop & Service Hub"))
                .findFirst()
                .orElseThrow();
        assertThat(hybridDto.getType()).isEqualTo("both");
        assertThat(hybridDto.getCategories()).contains("garage", "home");
    }
}
