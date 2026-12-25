package tz.mtanav.business;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.admin.AuditLog;
import tz.mtanav.admin.AuditLogRepository;
import tz.mtanav.product.BusinessProduct;
import tz.mtanav.product.BusinessProductRepository;
import tz.mtanav.product.Product;
import tz.mtanav.product.ProductRepository;
import tz.mtanav.service.BusinessServiceEntity;
import tz.mtanav.service.BusinessServiceRepository;
import tz.mtanav.service.ServiceEntity;
import tz.mtanav.service.ServiceRepository;
import tz.mtanav.user.User;
import tz.mtanav.user.UserRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BusinessService {

    private final BusinessRepository businessRepository;
    private final ProductRepository productRepository;
    private final BusinessProductRepository businessProductRepository;
    private final ServiceRepository serviceRepository;
    private final BusinessServiceRepository businessServiceRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final BusinessSettingsRepository businessSettingsRepository;

    @Value("${mtanav.photo.free-limit:5}")
    private int freePhotoLimit = 5;

    @Value("${mtanav.photo.price-per-extra:10.0}")
    private BigDecimal pricePerExtraPhoto = new BigDecimal("10.0");

    @Transactional(readOnly = true)
    public List<BusinessMapDto> getMapBusinesses(Long productId, Long serviceId, String query) {
        return getMapBusinesses(productId, serviceId, query, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public List<BusinessMapDto> getMapBusinesses(
            Long productId,
            Long serviceId,
            String query,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Double maxDistanceKm,
            Double userLat,
            Double userLng,
            Boolean availableNow,
            String sort) {
        return getMapBusinesses(productId, serviceId, query, minPrice, maxPrice, null, maxDistanceKm, userLat, userLng, null, null, null, null, null, null, null, availableNow, sort);
    }

    @Transactional(readOnly = true)
    public List<BusinessMapDto> getMapBusinesses(
            Long productId,
            Long serviceId,
            String query,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Double minRating,
            Double maxDistanceKm,
            Double userLat,
            Double userLng,
            String region,
            String district,
            String area,
            Boolean verifiedOnly,
            Boolean inStockOnly,
            Boolean freeOnly,
            Boolean hasPromotions,
            Boolean availableNow,
            String sort) {
        return getMapBusinesses(productId, serviceId, query, minPrice, maxPrice, minRating, maxDistanceKm, userLat, userLng,
                region, district, area, verifiedOnly, inStockOnly, freeOnly, hasPromotions, availableNow, sort, null);
    }

    /**
     * Same as the overload above, plus an optional list of {@code keywords}. When keywords are given (and no explicit
     * product/service id or query is set) a business matches if its name, a product or a service matches ANY keyword.
     * This powers the broad one-tap categories (Electronics, Fashion, ...) in the apps.
     */
    @Transactional(readOnly = true)
    public List<BusinessMapDto> getMapBusinesses(
            Long productId,
            Long serviceId,
            String query,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Double minRating,
            Double maxDistanceKm,
            Double userLat,
            Double userLng,
            String region,
            String district,
            String area,
            Boolean verifiedOnly,
            Boolean inStockOnly,
            Boolean freeOnly,
            Boolean hasPromotions,
            Boolean availableNow,
            String sort,
            List<String> keywords) {
        return getMapBusinesses(productId, serviceId, query, minPrice, maxPrice, minRating, maxDistanceKm, userLat, userLng,
                region, district, area, verifiedOnly, inStockOnly, freeOnly, hasPromotions, availableNow, sort,
                keywords, null, null);
    }

    @Transactional(readOnly = true)
    public List<BusinessMapDto> getMapBusinesses(
            Long productId,
            Long serviceId,
            String query,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Double minRating,
            Double maxDistanceKm,
            Double userLat,
            Double userLng,
            String region,
            String district,
            String area,
            Boolean verifiedOnly,
            Boolean inStockOnly,
            Boolean freeOnly,
            Boolean hasPromotions,
            Boolean availableNow,
            String sort,
            List<String> keywords,
            String type,
            String category) {

        String requestedType = normalizeRequestedType(type);
        String requestedCategory = category != null && !category.trim().isEmpty()
                ? category.trim().toLowerCase()
                : null;
        boolean effectiveInStockOnly = Boolean.TRUE.equals(inStockOnly) && !"service".equals(requestedType);

        List<Business> businesses;
        String matchingItemName = null;

        boolean hasQuery = query != null && !query.trim().isEmpty();
        List<String> cleanKeywords = keywords == null ? List.of() : keywords.stream()
                .filter(k -> k != null && !k.trim().isEmpty())
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());

        if (productId == null && serviceId == null && !hasQuery && !cleanKeywords.isEmpty()) {
            Map<Long, Business> merged = new LinkedHashMap<>();
            for (String keyword : cleanKeywords) {
                for (Business match : businessRepository.searchBusinesses(keyword)) {
                    merged.putIfAbsent(match.getId(), match);
                }
            }
            businesses = new ArrayList<>(merged.values());
        } else if (productId != null) {
            Product product = productRepository.findById(productId).orElse(null);
            matchingItemName = product != null ? product.getName() : null;
            businesses = businessRepository.findBusinessesSellingProduct(productId);
        } else if (serviceId != null) {
            ServiceEntity service = serviceRepository.findById(serviceId).orElse(null);
            matchingItemName = service != null ? service.getName() : null;
            businesses = businessRepository.findBusinessesProvidingService(serviceId);
        } else if (hasQuery) {
            String trimmedQuery = query.trim();

            var productOpt = productRepository.findByNameIgnoreCase(trimmedQuery);
            if (productOpt.isPresent()) {
                matchingItemName = productOpt.get().getName();
                businesses = businessRepository.findBusinessesSellingProduct(productOpt.get().getId());
            } else {
                var serviceOpt = serviceRepository.findByNameIgnoreCase(trimmedQuery);
                if (serviceOpt.isPresent()) {
                    matchingItemName = serviceOpt.get().getName();
                    businesses = businessRepository.findBusinessesProvidingService(serviceOpt.get().getId());
                } else {
                    businesses = businessRepository.searchBusinesses(trimmedQuery);
                }
            }
        } else {
            if (Boolean.FALSE.equals(verifiedOnly)) {
                businesses = businessRepository.findAll();
            } else {
                businesses = businessRepository.findByVerificationStatus(VerificationStatus.VERIFIED);
            }
        }

        final String finalItemName = matchingItemName;
        List<BusinessMapDto> dtoList = businesses.stream()
                .map(b -> mapToBusinessMapDto(b, productId, serviceId, finalItemName, cleanKeywords))
                .collect(Collectors.toList());

        // Apply filters with AND logic
        dtoList = dtoList.stream().filter(dto -> {
            if (requestedType != null) {
                String dtoType = dto.getType() != null ? dto.getType().toLowerCase() : "product";
                if ("product".equals(requestedType) && !dtoType.equals("product") && !dtoType.equals("both")) {
                    return false;
                }
                if ("service".equals(requestedType) && !dtoType.equals("service") && !dtoType.equals("both")) {
                    return false;
                }
            }
            if (requestedCategory != null) {
                boolean matchesPrimary = dto.getCategory() != null && dto.getCategory().equalsIgnoreCase(requestedCategory);
                boolean matchesAny = dto.getCategories() != null && dto.getCategories().stream()
                        .anyMatch(c -> c != null && c.equalsIgnoreCase(requestedCategory));
                if (!matchesPrimary && !matchesAny) {
                    return false;
                }
            }
            if (effectiveInStockOnly && "service".equals(dto.getType())) {
                return false;
            }
            if (minPrice != null) {
                if (dto.getStartingPrice() == null || dto.getStartingPrice().compareTo(minPrice) < 0) {
                    return false;
                }
            }
            if (maxPrice != null) {
                if (dto.getStartingPrice() == null || dto.getStartingPrice().compareTo(maxPrice) > 0) {
                    return false;
                }
            }
            if (Boolean.TRUE.equals(freeOnly)) {
                if (dto.getStartingPrice() != null && dto.getStartingPrice().compareTo(BigDecimal.ZERO) > 0) {
                    return false;
                }
            }
            if (minRating != null) {
                double rating = dto.getRating() != null ? dto.getRating() : 0.0;
                if (rating < minRating) {
                    return false;
                }
            }
            if (maxDistanceKm != null && userLat != null && userLng != null) {
                double dist = calculateDistanceKm(userLat, userLng, dto.getLatitude(), dto.getLongitude());
                if (dist > maxDistanceKm) {
                    return false;
                }
            }
            if (region != null && !region.trim().isEmpty() && !region.equalsIgnoreCase("All Regions")) {
                String reqRegion = region.trim().toLowerCase();
                String bRegion = dto.getCity() != null ? dto.getCity().toLowerCase() : "";
                String bAddress = dto.getAddress() != null ? dto.getAddress().toLowerCase() : "";
                if (!bRegion.contains(reqRegion) && !bAddress.contains(reqRegion)) {
                    return false;
                }
            }
            if (district != null && !district.trim().isEmpty() && !district.equalsIgnoreCase("All Districts")) {
                String reqDistrict = district.trim().toLowerCase();
                String bAddress = dto.getAddress() != null ? dto.getAddress().toLowerCase() : "";
                String bCity = dto.getCity() != null ? dto.getCity().toLowerCase() : "";
                if (!bAddress.contains(reqDistrict) && !bCity.contains(reqDistrict)) {
                    return false;
                }
            }
            if (area != null && !area.trim().isEmpty()) {
                String reqArea = area.trim().toLowerCase();
                String bAddress = dto.getAddress() != null ? dto.getAddress().toLowerCase() : "";
                String bBuilding = dto.getBuildingName() != null ? dto.getBuildingName().toLowerCase() : "";
                String bShop = dto.getShopNumber() != null ? dto.getShopNumber().toLowerCase() : "";
                if (!bAddress.contains(reqArea) && !bBuilding.contains(reqArea) && !bShop.contains(reqArea)) {
                    return false;
                }
            }
            return true;
        }).collect(Collectors.toList());

        // Apply sorting
        if (sort != null && !sort.trim().isEmpty()) {
            switch (sort.toUpperCase()) {
                case "LOWEST_PRICE":
                    dtoList.sort((a, b) -> {
                        if (a.getStartingPrice() == null && b.getStartingPrice() == null) return 0;
                        if (a.getStartingPrice() == null) return 1;
                        if (b.getStartingPrice() == null) return -1;
                        return a.getStartingPrice().compareTo(b.getStartingPrice());
                    });
                    break;
                case "HIGHEST_PRICE":
                    dtoList.sort((a, b) -> {
                        if (a.getStartingPrice() == null && b.getStartingPrice() == null) return 0;
                        if (a.getStartingPrice() == null) return 1;
                        if (b.getStartingPrice() == null) return -1;
                        return b.getStartingPrice().compareTo(a.getStartingPrice());
                    });
                    break;
                case "HIGHEST_RATING":
                case "HIGHEST_RATED":
                    dtoList.sort((a, b) -> Double.compare(
                            b.getRating() != null ? b.getRating() : 0.0,
                            a.getRating() != null ? a.getRating() : 0.0
                    ));
                    break;
                case "NEAREST":
                default:
                    if (userLat != null && userLng != null) {
                        dtoList.sort((a, b) -> {
                            double distA = calculateDistanceKm(userLat, userLng, a.getLatitude(), a.getLongitude());
                            double distB = calculateDistanceKm(userLat, userLng, b.getLatitude(), b.getLongitude());
                            return Double.compare(distA, distB);
                        });
                    }
                    break;
            }
        }

        return dtoList;
    }

    private double calculateDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371;
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    @Transactional(readOnly = true)
    public BusinessDto getBusinessById(Long id) {
        Business business = businessRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + id));
        return mapToBusinessDto(business);
    }

    @Transactional(readOnly = true)
    public List<BusinessDto> getBusinessesByOwner(Long ownerId) {
        return businessRepository.findByOwnerId(ownerId).stream()
                .map(this::mapToBusinessDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public BusinessDto createBusiness(Long ownerId, CreateBusinessRequest request) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new IllegalArgumentException("Owner user not found: " + ownerId));

        Business business = Business.builder()
                .owner(owner)
                .name(request.getName())
                .description(request.getDescription())
                .phone(request.getPhone())
                .email(request.getEmail())
                .verificationStatus(VerificationStatus.PENDING)
                .supportsDelivery(request.isSupportsDelivery())
                .supportsPickup(request.isSupportsPickup())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .address(request.getAddress())
                .city(request.getCity())
                .region(request.getRegion())
                .country("Tanzania")
                .buildingName(request.getBuildingName())
                .floor(request.getFloor())
                .shopNumber(request.getShopNumber())
                .street(request.getStreet())
                .landmark(request.getLandmark())
                .logoUrl(request.getLogoUrl())
                .websiteUrl(request.getWebsiteUrl())
                .rating(0.0)
                .reviewCount(0)
                .paidPhotoAllowance(0)
                .images(new ArrayList<>())
                .build();

        Business saved = businessRepository.save(business);
        return mapToBusinessDto(saved);
    }

    @Transactional(readOnly = true)
    public PhotoUsageDto getPhotoUsage(Long businessId) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + businessId));

        int currentCount = business.getImages().size();
        int paidAllowance = business.getPaidPhotoAllowance() != null ? business.getPaidPhotoAllowance() : 0;
        int maxAllowed = freePhotoLimit + paidAllowance;

        return PhotoUsageDto.builder()
                .businessId(businessId)
                .currentPhotoCount(currentCount)
                .freePhotoLimit(freePhotoLimit)
                .paidPhotoAllowance(paidAllowance)
                .maxAllowedPhotos(maxAllowed)
                .pricePerExtraPhoto(pricePerExtraPhoto)
                .additionalPhotosToPayFor(0)
                .totalCostForAdditionalPhotos(BigDecimal.ZERO)
                .build();
    }

    @Transactional
    public PhotoUsageDto payForPhotos(Long ownerId, Long businessId, PhotoPaymentRequest request) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + businessId));

        if (!business.getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this business");
        }

        int additional = request.getAdditionalPhotos();
        if (additional <= 0) {
            throw new IllegalArgumentException("Additional photos count must be greater than 0");
        }

        BigDecimal totalCost = pricePerExtraPhoto.multiply(BigDecimal.valueOf(additional));

        int currentAllowance = business.getPaidPhotoAllowance() != null ? business.getPaidPhotoAllowance() : 0;
        business.setPaidPhotoAllowance(currentAllowance + additional);
        businessRepository.save(business);

        auditLogRepository.save(AuditLog.builder()
                .userId(ownerId)
                .action("PHOTO_ALLOWANCE_PURCHASE")
                .entity("BUSINESS")
                .entityId(businessId)
                .details("Purchased " + additional + " extra photo allowance for TSh " + totalCost)
                .build());

        return getPhotoUsage(businessId);
    }

    @Transactional
    public BusinessDto addBusinessPhoto(Long ownerId, Long businessId, String imageUrl) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + businessId));

        if (!business.getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this business");
        }

        int currentCount = business.getImages().size();
        int paidAllowance = business.getPaidPhotoAllowance() != null ? business.getPaidPhotoAllowance() : 0;
        int maxAllowed = freePhotoLimit + paidAllowance;

        if (currentCount >= maxAllowed) {
            throw new IllegalStateException("Photo upload limit reached (" + maxAllowed + "). Please purchase extra photo allowance (TSh " + pricePerExtraPhoto + " per photo).");
        }

        BusinessImage image = BusinessImage.builder()
                .business(business)
                .imageUrl(imageUrl)
                .displayOrder(currentCount + 1)
                .build();

        business.getImages().add(image);
        Business saved = businessRepository.save(business);
        return mapToBusinessDto(saved);
    }

    private BusinessMapDto mapToBusinessMapDto(Business b, Long productId, Long serviceId, String matchingItemName) {
        return mapToBusinessMapDto(b, productId, serviceId, matchingItemName, List.of());
    }

    private BusinessMapDto mapToBusinessMapDto(
            Business b,
            Long productId,
            Long serviceId,
            String matchingItemName,
            List<String> cleanKeywords) {
        BigDecimal startingPrice = null;
        String resolvedItemName = matchingItemName;

        List<BusinessProduct> businessProducts = businessProductRepository.findByBusinessId(b.getId());
        List<BusinessServiceEntity> businessServices = businessServiceRepository.findByBusinessId(b.getId());
        String businessType = resolveBusinessType(b, businessProducts, businessServices);
        List<String> resolvedCategories = resolveBusinessCategories(b, businessType, businessProducts, businessServices);
        String primaryCategory = resolvedCategories.isEmpty()
                ? ("service".equals(businessType) ? "garage" : "home")
                : resolvedCategories.get(0);

        if (productId != null) {
            startingPrice = businessProducts.stream()
                    .filter(bp -> bp.getProduct() != null && bp.getProduct().getId().equals(productId))
                    .findFirst()
                    .map(BusinessProduct::getPrice)
                    .orElse(null);
        } else if (serviceId != null) {
            startingPrice = businessServices.stream()
                    .filter(bs -> bs.getService() != null && bs.getService().getId().equals(serviceId))
                    .findFirst()
                    .map(BusinessServiceEntity::getPrice)
                    .orElse(null);
        } else if (cleanKeywords != null && !cleanKeywords.isEmpty()) {
            List<String> lowerKeywords = cleanKeywords.stream()
                    .map(String::toLowerCase)
                    .collect(Collectors.toList());

            BusinessProduct matchedProduct = businessProducts.stream()
                    .filter(bp -> bp.getAvailabilityStatus() == tz.mtanav.product.ProductAvailability.IN_STOCK)
                    .filter(bp -> bp.getProduct() != null && bp.getProduct().getName() != null)
                    .filter(bp -> {
                        String pName = bp.getProduct().getName().toLowerCase();
                        return lowerKeywords.stream().anyMatch(pName::contains);
                    })
                    .findFirst()
                    .orElse(null);

            if (matchedProduct != null) {
                resolvedItemName = matchedProduct.getProduct().getName();
                startingPrice = matchedProduct.getPrice();
            } else {
                BusinessServiceEntity matchedService = businessServices.stream()
                        .filter(BusinessServiceEntity::isAvailable)
                        .filter(bs -> bs.getService() != null && bs.getService().getName() != null)
                        .filter(bs -> {
                            String sName = bs.getService().getName().toLowerCase();
                            return lowerKeywords.stream().anyMatch(sName::contains);
                        })
                        .findFirst()
                        .orElse(null);
                if (matchedService != null) {
                    resolvedItemName = matchedService.getService().getName();
                    startingPrice = matchedService.getPrice();
                }
            }
        }

        return BusinessMapDto.builder()
                .id(b.getId())
                .name(b.getName())
                .latitude(b.getLatitude())
                .longitude(b.getLongitude())
                .address(b.getAddress())
                .city(b.getCity())
                .buildingName(b.getBuildingName())
                .shopNumber(b.getShopNumber())
                .rating(b.getRating())
                .reviewCount(b.getReviewCount())
                .logoUrl(b.getLogoUrl())
                .matchingItemName(resolvedItemName)
                .startingPrice(startingPrice)
                .supportsDelivery(b.isSupportsDelivery())
                .supportsPickup(b.isSupportsPickup())
                .phone(b.getPhone())
                .type(businessType)
                .category(primaryCategory)
                .categories(resolvedCategories)
                .build();
    }

    private String normalizeRequestedType(String type) {
        if (type == null || type.trim().isEmpty()) {
            return null;
        }
        String normalized = type.trim().toLowerCase();
        if (normalized.equals("products") || normalized.equals("product")) {
            return "product";
        }
        if (normalized.equals("services") || normalized.equals("service")) {
            return "service";
        }
        if (normalized.equals("both")) {
            return "both";
        }
        return null;
    }

    private String resolveBusinessType(Business b, List<BusinessProduct> products, List<BusinessServiceEntity> services) {
        boolean hasProducts = products != null && !products.isEmpty();
        boolean hasServices = services != null && !services.isEmpty();
        if (hasProducts && hasServices) {
            return "both";
        }
        if (hasServices) {
            return "service";
        }
        if (hasProducts) {
            return "product";
        }
        String text = ((b.getName() != null ? b.getName() : "") + " " +
                (b.getDescription() != null ? b.getDescription() : "")).toLowerCase();
        List<String> serviceTerms = List.of(
                "garage", "car wash", "salon", "barber", "wakala", "bank", "financial",
                "clinic", "hospital", "laundry", "printing", "repair", "delivery", "plumber"
        );
        List<String> productTerms = List.of(
                "shop", "store", "electronics", "household", "kitchen", "hardware",
                "fashion", "shoes", "grocery", "groceries", "supermarket", "boutique", "phones"
        );
        boolean mentionsService = serviceTerms.stream().anyMatch(text::contains);
        boolean mentionsProduct = productTerms.stream().anyMatch(text::contains);
        if (mentionsService && mentionsProduct) {
            return "both";
        }
        if (mentionsService) {
            return "service";
        }
        return "product";
    }

    private static final Map<String, List<String>> PRODUCT_CATEGORY_KEYWORDS = buildProductCategoryKeywords();
    private static final Map<String, List<String>> SERVICE_CATEGORY_KEYWORDS = buildServiceCategoryKeywords();

    private static Map<String, List<String>> buildProductCategoryKeywords() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("electronics", List.of("laptop", "computer", "tv", "television", "speaker", "radio", "tablet", "headphone", "camera", "cable", "electronic", "charger"));
        m.put("phones", List.of("phone", "simu", "smartphone", "charger", "earphone", "iphone", "samsung", "tecno", "infinix"));
        m.put("fashion", List.of("shoe", "viatu", "cloth", "nguo", "shirt", "dress", "trouser", "jeans", "bag", "watch", "jewelry", "fashion"));
        m.put("home", List.of("spoon", "kijiko", "pan", "pot", "sufuria", "cookware", "furniture", "bed", "sofa", "utensil", "plate", "kitchen", "bedding", "household"));
        m.put("food", List.of("rice", "mchele", "maize", "unga", "flour", "bean", "maharage", "sugar", "sukari", "oil", "spice", "grocery", "groceries", "tea", "food"));
        m.put("beauty", List.of("cosmetic", "makeup", "lotion", "perfume", "wig", "soap", "skincare", "beauty"));
        m.put("hardware", List.of("cement", "paint", "nail", "tool", "pipe", "plumbing", "electrical", "wire", "hammer", "hardware", "bati"));
        m.put("auto", List.of("spare", "tyre", "tire", "engine", "battery", "motor", "bodaboda", "brake", "filter"));
        return m;
    }

    private static Map<String, List<String>> buildServiceCategoryKeywords() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("financial", List.of("financial", "banking", "bank", "wakala", "mpesa", "m-pesa", "tigopesa", "airtel", "money", "microfinance", "insurance", "accounting"));
        m.put("garage", List.of("mechanic", "garage", "car wash", "tire", "vulcanizing", "oil change", "auto"));
        m.put("salon", List.of("salon", "barber", "hair", "spa", "massage", "nail"));
        m.put("repair", List.of("phone repair", "computer repair", "laptop repair", "it support", "repair"));
        m.put("delivery", List.of("delivery", "bodaboda", "bajaji", "cargo", "moving", "truck"));
        m.put("homelaundry", List.of("washing", "laundry", "tailoring", "plumbing", "plumber", "electrician", "cleaning", "painting", "carpenter", "carpentry"));
        m.put("printing", List.of("printing", "graphic", "design", "copy", "photocopy", "scanning"));
        m.put("health", List.of("medical", "health", "clinic", "pharmacy", "hospital"));
        return m;
    }

    private List<String> resolveBusinessCategories(
            Business b,
            String businessType,
            List<BusinessProduct> products,
            List<BusinessServiceEntity> services) {
        Set<String> matched = new LinkedHashSet<>();
        String nameText = b.getName() != null ? b.getName().toLowerCase() : "";

        if ("service".equals(businessType) || "both".equals(businessType)) {
            String serviceText = (services != null ? services : List.<BusinessServiceEntity>of()).stream()
                    .filter(bs -> bs.getService() != null && bs.getService().getName() != null)
                    .map(bs -> bs.getService().getName().toLowerCase())
                    .collect(Collectors.joining(" "));
            String haystack = (serviceText + " " + nameText).trim();
            for (Map.Entry<String, List<String>> entry : SERVICE_CATEGORY_KEYWORDS.entrySet()) {
                if (entry.getValue().stream().anyMatch(haystack::contains)) {
                    matched.add(entry.getKey());
                }
            }
        }

        if ("product".equals(businessType) || "both".equals(businessType)) {
            String productText = (products != null ? products : List.<BusinessProduct>of()).stream()
                    .filter(bp -> bp.getProduct() != null && bp.getProduct().getName() != null)
                    .map(bp -> bp.getProduct().getName().toLowerCase())
                    .collect(Collectors.joining(" "));
            String haystack = ("both".equals(businessType) && !productText.isEmpty())
                    ? productText
                    : (productText + " " + nameText).trim();
            for (Map.Entry<String, List<String>> entry : PRODUCT_CATEGORY_KEYWORDS.entrySet()) {
                if (entry.getValue().stream().anyMatch(haystack::contains)) {
                    matched.add(entry.getKey());
                }
            }
        }

        if (matched.isEmpty()) {
            matched.add("service".equals(businessType) ? "garage" : "home");
        }
        return new ArrayList<>(matched);
    }

    public BusinessDto mapToBusinessDto(Business b) {
        List<String> imageUrls = b.getImages().stream()
                .map(BusinessImage::getImageUrl)
                .collect(Collectors.toList());

        return BusinessDto.builder()
                .id(b.getId())
                .ownerId(b.getOwner().getId())
                .name(b.getName())
                .description(b.getDescription())
                .phone(b.getPhone())
                .email(b.getEmail())
                .verificationStatus(b.getVerificationStatus().name())
                .supportsDelivery(b.isSupportsDelivery())
                .supportsPickup(b.isSupportsPickup())
                .latitude(b.getLatitude())
                .longitude(b.getLongitude())
                .address(b.getAddress())
                .city(b.getCity())
                .region(b.getRegion())
                .country(b.getCountry())
                .buildingName(b.getBuildingName())
                .floor(b.getFloor())
                .shopNumber(b.getShopNumber())
                .street(b.getStreet())
                .landmark(b.getLandmark())
                .logoUrl(b.getLogoUrl())
                .websiteUrl(b.getWebsiteUrl())
                .rating(b.getRating())
                .reviewCount(b.getReviewCount())
                .paidPhotoAllowance(b.getPaidPhotoAllowance())
                .imageUrls(imageUrls)
                .build();
    }

    @Transactional
    public BusinessDto updateBusinessProfile(Long ownerId, Long businessId, CreateBusinessRequest request) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + businessId));

        if (!business.getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this business");
        }

        if (request.getName() != null && !request.getName().isBlank()) {
            business.setName(request.getName());
        }
        business.setDescription(request.getDescription());
        business.setPhone(request.getPhone());
        if (request.getAddress() != null && !request.getAddress().isBlank()) {
            business.setAddress(request.getAddress());
        }
        if (request.getCity() != null && !request.getCity().isBlank()) {
            business.setCity(request.getCity());
        }
        business.setLogoUrl(request.getLogoUrl());
        business.setWebsiteUrl(request.getWebsiteUrl());
        business.setSupportsDelivery(request.isSupportsDelivery());
        business.setSupportsPickup(request.isSupportsPickup());

        Business saved = businessRepository.save(business);
        return mapToBusinessDto(saved);
    }

    @Transactional(readOnly = true)
    public BusinessSettingsDto getBusinessSettings(Long ownerId, Long businessId) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + businessId));

        if (!business.getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this business");
        }

        BusinessSettings settings = businessSettingsRepository.findById(businessId)
                .orElseGet(() -> BusinessSettings.builder().businessId(businessId).business(business).build());

        return mapToBusinessSettingsDto(settings);
    }

    @Transactional
    public BusinessSettingsDto updateBusinessSettings(Long ownerId, Long businessId, BusinessSettingsDto dto) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + businessId));

        if (!business.getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this business");
        }

        BusinessSettings settings = businessSettingsRepository.findById(businessId)
                .orElseGet(() -> BusinessSettings.builder().businessId(businessId).business(business).build());

        settings.setAutoConfirmOrders(dto.isAutoConfirmOrders());
        settings.setWhatsappNotifications(dto.isWhatsappNotifications());
        settings.setDefaultNegotiable(dto.isDefaultNegotiable());
        settings.setLowStockThreshold(dto.getLowStockThreshold());
        settings.setAutoOutOfStock(dto.isAutoOutOfStock());
        settings.setAcceptedPaymentMethods(dto.getAcceptedPaymentMethods() != null ? dto.getAcceptedPaymentMethods() : "");
        settings.setMerchantPaymentNumber(dto.getMerchantPaymentNumber());
        settings.setDeliveryPricingRule(dto.getDeliveryPricingRule() != null ? dto.getDeliveryPricingRule() : "Calculated / Negotiated via WhatsApp");
        settings.setDeliveryFlatFee(dto.getDeliveryFlatFee());
        settings.setPaused(dto.isPaused());
        settings.setPauseNote(dto.getPauseNote());
        settings.setDisplayLanguage(dto.getDisplayLanguage() != null ? dto.getDisplayLanguage() : "English");
        settings.setDataSaverMode(dto.isDataSaverMode());

        return mapToBusinessSettingsDto(businessSettingsRepository.save(settings));
    }

    private BusinessSettingsDto mapToBusinessSettingsDto(BusinessSettings s) {
        return BusinessSettingsDto.builder()
                .businessId(s.getBusinessId())
                .autoConfirmOrders(s.isAutoConfirmOrders())
                .whatsappNotifications(s.isWhatsappNotifications())
                .defaultNegotiable(s.isDefaultNegotiable())
                .lowStockThreshold(s.getLowStockThreshold())
                .autoOutOfStock(s.isAutoOutOfStock())
                .acceptedPaymentMethods(s.getAcceptedPaymentMethods())
                .merchantPaymentNumber(s.getMerchantPaymentNumber())
                .deliveryPricingRule(s.getDeliveryPricingRule())
                .deliveryFlatFee(s.getDeliveryFlatFee())
                .isPaused(s.isPaused())
                .pauseNote(s.getPauseNote())
                .displayLanguage(s.getDisplayLanguage())
                .dataSaverMode(s.isDataSaverMode())
                .build();
    }
}
