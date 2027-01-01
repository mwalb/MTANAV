package tz.mtanav.business;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.admin.AuditLog;
import tz.mtanav.admin.AuditLogRepository;
import tz.mtanav.category.Category;
import tz.mtanav.category.CategoryRepository;
import tz.mtanav.product.BusinessProduct;
import tz.mtanav.product.BusinessProductRepository;
import tz.mtanav.product.Product;
import tz.mtanav.product.ProductAvailability;
import tz.mtanav.product.ProductRepository;
import tz.mtanav.promotion.Promotion;
import tz.mtanav.promotion.PromotionRepository;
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
import java.time.OffsetDateTime;
import java.util.*;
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
    private final RoleRepository roleRepository;
    private final AuditLogRepository auditLogRepository;
    private final BusinessSettingsRepository businessSettingsRepository;
    private final PromotionRepository promotionRepository;
    private final CategoryRepository categoryRepository;

    @Value("${mtanav.photo.free-limit:5}")
    private int freePhotoLimit = 5;

    @Value("${mtanav.photo.price-per-extra:10.0}")
    private BigDecimal pricePerExtraPhoto = new BigDecimal("10.0");

    public static final Map<String, List<String>> PRODUCT_CATEGORY_KEYWORDS = buildProductCategoryKeywords();
    public static final Map<String, List<String>> SERVICE_CATEGORY_KEYWORDS = buildServiceCategoryKeywords();
    public static final Map<String, List<String>> PUBLIC_CATEGORY_KEYWORDS = buildPublicCategoryKeywords();
    public static final Map<String, String> SWAHILI_SEARCH_SYNONYMS = buildSwahiliSynonyms();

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
                keywords, null, null, null);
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
        return getMapBusinesses(productId, serviceId, query, minPrice, maxPrice, minRating, maxDistanceKm, userLat, userLng,
                region, district, area, verifiedOnly, inStockOnly, freeOnly, hasPromotions, availableNow, sort,
                keywords, type, category, null);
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
            String category,
            String subcategory) {
        return getMapBusinesses(productId, serviceId, query, minPrice, maxPrice, minRating, maxDistanceKm, userLat, userLng,
                region, district, area, verifiedOnly, inStockOnly, freeOnly, hasPromotions, availableNow, sort,
                keywords, type, category, subcategory, null);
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
            String category,
            String subcategory,
            Boolean shipsNationwide) {

        String requestedType = normalizeRequestedType(type);
        String requestedCategory = category != null && !category.trim().isEmpty()
                ? category.trim().toLowerCase()
                : null;
        String requestedSubcategory = subcategory != null && !subcategory.trim().isEmpty() && !"all".equalsIgnoreCase(subcategory.trim())
                ? subcategory.trim().toLowerCase()
                : null;
        Category resolvedCategoryEntity = resolveCategoryEntity(requestedCategory);
        Set<String> resolvedCategorySlugs = new LinkedHashSet<>();
        Set<String> resolvedCategoryTerms = new LinkedHashSet<>();
        if (resolvedCategoryEntity != null) {
            String slug = mapCategoryEntityToSlug(resolvedCategoryEntity);
            if (slug != null) resolvedCategorySlugs.add(slug);
            addCategoryTerms(resolvedCategoryEntity, resolvedCategoryTerms);
            requestedCategory = slug != null ? slug : requestedCategory;
        }
        Category resolvedSubcategoryEntity = resolveCategoryEntity(requestedSubcategory);
        Set<String> resolvedSubcategoryTerms = new LinkedHashSet<>();
        if (resolvedSubcategoryEntity != null) {
            addCategoryTerms(resolvedSubcategoryEntity, resolvedSubcategoryTerms);
            if (resolvedSubcategoryEntity.getLevel() != null && resolvedSubcategoryEntity.getLevel() == 2) {
                for (Category child : categoryRepository.findByParentIdOrderByIdAsc(resolvedSubcategoryEntity.getId())) {
                    addCategoryTerms(child, resolvedSubcategoryTerms);
                }
            }
        }
        boolean effectiveInStockOnly = Boolean.TRUE.equals(inStockOnly) && !"service".equals(requestedType);
        boolean effectiveVerifiedOnly = Boolean.TRUE.equals(verifiedOnly);

        List<Business> businesses;
        String matchingItemName = null;

        boolean hasQuery = query != null && !query.trim().isEmpty();
        List<String> cleanKeywords = keywords == null ? new ArrayList<>() : keywords.stream()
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
            String lowerQuery = trimmedQuery.toLowerCase();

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
                    Set<String> expandedTerms = new LinkedHashSet<>();
                    expandedTerms.add(trimmedQuery);
                    String syn = SWAHILI_SEARCH_SYNONYMS.get(lowerQuery);
                    if (syn != null) {
                        expandedTerms.add(syn);
                    }
                    for (Map.Entry<String, String> e : SWAHILI_SEARCH_SYNONYMS.entrySet()) {
                        if (lowerQuery.contains(e.getKey())) {
                            expandedTerms.add(e.getValue());
                        }
                    }
                    Map<Long, Business> merged = new LinkedHashMap<>();
                    for (String term : expandedTerms) {
                        for (Business b : businessRepository.searchBusinesses(term)) {
                            merged.putIfAbsent(b.getId(), b);
                        }
                    }
                    businesses = new ArrayList<>(merged.values());
                    cleanKeywords = new ArrayList<>(expandedTerms);
                }
            }
        } else {
            // Unchecked verifiedOnly (null or false) MUST show new/unverified shops too
            if (effectiveVerifiedOnly) {
                businesses = businessRepository.findByVerificationStatus(VerificationStatus.VERIFIED);
            } else {
                businesses = businessRepository.findAllPubliclyVisible();
            }
        }

        // Exclude draft, suspended/rejected and optionally enforce verifiedOnly
        businesses = businesses.stream()
                .filter(Business::isPublished)
                .filter(b -> b.getVerificationStatus() != VerificationStatus.SUSPENDED
                        && b.getVerificationStatus() != VerificationStatus.REJECTED)
                .filter(b -> !effectiveVerifiedOnly || b.getVerificationStatus() == VerificationStatus.VERIFIED)
                .collect(Collectors.toList());

        Set<Long> businessesWithActivePromotions = Boolean.TRUE.equals(hasPromotions)
                ? promotionRepository.findAllActiveNonExpired(OffsetDateTime.now()).stream()
                        .map(Promotion::getBusinessId)
                        .collect(Collectors.toSet())
                : Set.of();

        final String finalItemName = matchingItemName;
        final List<String> finalKeywords = cleanKeywords;

        List<BusinessMapDto> dtoList = new ArrayList<>();
        for (Business b : businesses) {
            List<BusinessProduct> businessProducts = businessProductRepository.findByBusinessId(b.getId()).stream()
                    .filter(BusinessProduct::isPublished)
                    .collect(Collectors.toList());
            List<BusinessServiceEntity> businessServices = businessServiceRepository.findByBusinessId(b.getId());

            if (effectiveInStockOnly) {
                boolean hasInStock = businessProducts.stream()
                        .anyMatch(bp -> bp.getAvailabilityStatus() == ProductAvailability.IN_STOCK
                                && (productId == null || (bp.getProduct() != null && bp.getProduct().getId().equals(productId))));
                if (!hasInStock) continue;
            }

            if (Boolean.TRUE.equals(hasPromotions) && !businessesWithActivePromotions.contains(b.getId())) {
                continue;
            }

            if (requestedSubcategory != null) {
                boolean matchesSub = matchesSubcategory(b, requestedSubcategory, resolvedSubcategoryTerms, businessProducts, businessServices);
                if (!matchesSub) continue;
            }

            BusinessMapDto dto = mapToBusinessMapDto(b, productId, serviceId, finalItemName, finalKeywords, businessProducts, businessServices);
            dtoList.add(dto);
        }

        // Apply remaining filters with AND logic
        final String effectiveRequestedCategory = requestedCategory;
        dtoList = dtoList.stream().filter(dto -> {
            if (requestedType != null) {
                String dtoType = dto.getType() != null ? dto.getType().toLowerCase() : "product";
                if ("product".equals(requestedType) && !dtoType.equals("product") && !dtoType.equals("both")) {
                    return false;
                }
                if ("service".equals(requestedType) && !dtoType.equals("service") && !dtoType.equals("both")) {
                    return false;
                }
                if ("public".equals(requestedType) && !dtoType.equals("public")) {
                    return false;
                }
            }
            if (effectiveRequestedCategory != null) {
                boolean matchesPrimary = dto.getCategory() != null && (
                        dto.getCategory().equalsIgnoreCase(effectiveRequestedCategory) ||
                                resolvedCategorySlugs.stream().anyMatch(s -> s.equalsIgnoreCase(dto.getCategory())));
                boolean matchesAny = dto.getCategories() != null && dto.getCategories().stream()
                        .anyMatch(c -> c != null && (
                                c.equalsIgnoreCase(effectiveRequestedCategory) ||
                                        resolvedCategorySlugs.stream().anyMatch(s -> s.equalsIgnoreCase(c))));
                boolean matchesTerms = !resolvedCategoryTerms.isEmpty() && (
                        resolvedCategoryTerms.stream().anyMatch(t ->
                                (dto.getName() != null && dto.getName().toLowerCase().contains(t)) ||
                                        (dto.getMatchingItemName() != null && dto.getMatchingItemName().toLowerCase().contains(t)) ||
                                        (dto.getCategory() != null && dto.getCategory().toLowerCase().contains(t))));
                if (!matchesPrimary && !matchesAny && !matchesTerms) {
                    return false;
                }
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
            boolean isGovCategory = "government".equalsIgnoreCase(effectiveRequestedCategory);
            if (!isGovCategory && maxDistanceKm != null && userLat != null && userLng != null) {
                double dist = calculateDistanceKm(userLat, userLng, dto.getLatitude(), dto.getLongitude());
                if (dist > maxDistanceKm) {
                    return false;
                }
            }
            if (Boolean.TRUE.equals(shipsNationwide) && !dto.isShipsNationwide()) {
                return false;
            }
            if (region != null && !region.trim().isEmpty()
                    && !region.equalsIgnoreCase("All Regions")
                    && !region.equalsIgnoreCase("All Tanzania")) {
                String reqRegion = region.trim().toLowerCase();
                String bCity = dto.getCity() != null ? dto.getCity().toLowerCase() : "";
                String bRegion = dto.getRegion() != null ? dto.getRegion().toLowerCase() : "";
                String bAddress = dto.getAddress() != null ? dto.getAddress().toLowerCase() : "";
                String combined = bCity + " " + bRegion + " " + bAddress;
                boolean matchesRegion = combined.contains(reqRegion);
                if (!matchesRegion && reqRegion.contains("/")) {
                    for (String part : reqRegion.split("/")) {
                        String trimmedPart = part.trim();
                        if (!trimmedPart.isEmpty() && combined.contains(trimmedPart)) {
                            matchesRegion = true;
                            break;
                        }
                    }
                }
                if (!matchesRegion) {
                    return false;
                }
            }
            if (district != null && !district.trim().isEmpty() && !district.equalsIgnoreCase("All Districts")) {
                String reqDistrict = district.trim().toLowerCase();
                String bAddress = dto.getAddress() != null ? dto.getAddress().toLowerCase() : "";
                String bCity = dto.getCity() != null ? dto.getCity().toLowerCase() : "";
                String bRegion = dto.getRegion() != null ? dto.getRegion().toLowerCase() : "";
                if (!bAddress.contains(reqDistrict) && !bCity.contains(reqDistrict) && !bRegion.contains(reqDistrict)) {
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

        // Apply sorting with Verified ranking boost
        String effectiveSort = sort == null ? "" : sort.trim().toUpperCase();
        switch (effectiveSort) {
            case "LOWEST_PRICE":
                dtoList.sort((a, b) -> {
                    if (a.getStartingPrice() == null && b.getStartingPrice() == null) return compareVerified(a, b);
                    if (a.getStartingPrice() == null) return 1;
                    if (b.getStartingPrice() == null) return -1;
                    int cmp = a.getStartingPrice().compareTo(b.getStartingPrice());
                    return cmp != 0 ? cmp : compareVerified(a, b);
                });
                break;
            case "HIGHEST_PRICE":
                dtoList.sort((a, b) -> {
                    if (a.getStartingPrice() == null && b.getStartingPrice() == null) return compareVerified(a, b);
                    if (a.getStartingPrice() == null) return 1;
                    if (b.getStartingPrice() == null) return -1;
                    int cmp = b.getStartingPrice().compareTo(a.getStartingPrice());
                    return cmp != 0 ? cmp : compareVerified(a, b);
                });
                break;
            case "HIGHEST_RATING":
            case "HIGHEST_RATED":
                dtoList.sort((a, b) -> {
                    int cmp = Double.compare(
                            b.getRating() != null ? b.getRating() : 0.0,
                            a.getRating() != null ? a.getRating() : 0.0
                    );
                    return cmp != 0 ? cmp : compareVerified(a, b);
                });
                break;
            case "NEAREST":
                if (userLat != null && userLng != null) {
                    dtoList.sort((a, b) -> {
                        // Subtle verified boost (0.25 km tie-breaker) while keeping distance dominant
                        double scoreA = calculateDistanceKm(userLat, userLng, a.getLatitude(), a.getLongitude()) - (a.isVerified() ? 0.25 : 0.0);
                        double scoreB = calculateDistanceKm(userLat, userLng, b.getLatitude(), b.getLongitude()) - (b.isVerified() ? 0.25 : 0.0);
                        return Double.compare(scoreA, scoreB);
                    });
                } else {
                    dtoList.sort(this::compareVerified);
                }
                break;
            default:
                // Default ranking: Verified shops boosted first, then rating desc
                dtoList.sort((a, b) -> {
                    int v = compareVerified(a, b);
                    if (v != 0) return v;
                    return Double.compare(
                            b.getRating() != null ? b.getRating() : 0.0,
                            a.getRating() != null ? a.getRating() : 0.0
                    );
                });
                break;
        }

        if ("government".equalsIgnoreCase(effectiveRequestedCategory)) {
            if (userLat != null && userLng != null) {
                final double finalLat = userLat;
                final double finalLng = userLng;
                dtoList.sort(Comparator.comparingDouble(a -> calculateDistanceKm(finalLat, finalLng, a.getLatitude(), a.getLongitude())));
            }
            if (dtoList.size() > 5) {
                dtoList = new ArrayList<>(dtoList.subList(0, 5));
            }
        }

        return dtoList;
    }

    @Transactional(readOnly = true)
    public List<BusinessMapDto> getMapBusinesses(
            Long productId, Long serviceId, String query, BigDecimal minPrice, BigDecimal maxPrice,
            Double minRating, Double maxDistanceKm, Double userLat, Double userLng, String region,
            String district, String area, Boolean verifiedOnly, Boolean inStockOnly, Boolean freeOnly,
            Boolean hasPromotions, Boolean availableNow, String sort, List<String> keywords,
            String type, String category, String subcategory, Boolean shipsNationwide,
            int page, int size) {
        
        List<BusinessMapDto> allResults = getMapBusinesses(
                productId, serviceId, query, minPrice, maxPrice, minRating, maxDistanceKm, userLat, userLng,
                region, district, area, verifiedOnly, inStockOnly, freeOnly, hasPromotions, availableNow, sort,
                keywords, type, category, subcategory, shipsNationwide);
        
        int pageSize = size <= 0 ? 20 : size;
        int pageNum = Math.max(page, 0);
        int fromIndex = pageNum * pageSize;
        if (fromIndex >= allResults.size()) {
            return Collections.emptyList();
        }
        int toIndex = Math.min(fromIndex + pageSize, allResults.size());
        return allResults.subList(fromIndex, toIndex);
    }

    private int compareVerified(BusinessMapDto a, BusinessMapDto b) {
        return Boolean.compare(b.isVerified(), a.isVerified());
    }

    private Category resolveCategoryEntity(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            long id = Long.parseLong(raw.trim());
            return categoryRepository.findById(id).orElse(null);
        } catch (NumberFormatException ignored) {
            String lower = raw.trim().toLowerCase();
            return categoryRepository.findAll().stream()
                    .filter(c -> c.getNameEn().equalsIgnoreCase(lower) || c.getNameSw().equalsIgnoreCase(lower))
                    .findFirst()
                    .orElse(null);
        }
    }

    private void addCategoryTerms(Category c, Set<String> terms) {
        if (c == null) return;
        if (c.getNameEn() != null && c.getNameEn().trim().length() >= 3) {
            terms.add(c.getNameEn().trim().toLowerCase());
        }
        if (c.getNameSw() != null && c.getNameSw().trim().length() >= 3) {
            terms.add(c.getNameSw().trim().toLowerCase());
        }
        if (c.getSearchKeywords() != null) {
            for (String kw : c.getSearchKeywords().split(",")) {
                String clean = kw.trim().toLowerCase();
                if (clean.length() >= 3) terms.add(clean);
            }
        }
    }

    private String mapCategoryEntityToSlug(Category c) {
        if (c == null) return null;
        String name = (c.getNameEn() != null ? c.getNameEn() : "").toLowerCase();
        String type = c.getEntityType() != null ? c.getEntityType().toUpperCase() : "PRODUCT";
        if ("SERVICE".equals(type) || "PUBLIC".equals(type)) {
            if (name.contains("market") || name.contains("shopping")) return "markets";
            if (name.contains("government") || name.contains("public service")) return "government";
            if (name.contains("school") || name.contains("universit") || name.contains("college")) return "schools";
            if (name.contains("worship") || name.contains("church") || name.contains("mosque")) return "worship";
            if (name.contains("beach") || name.contains("leisure") || name.contains("refreshment")) return "beaches";
            if (name.contains("fundi") || name.contains("home repair")) return "fundi";
            if (name.contains("financial") || name.contains("wakala") || name.contains("mobile money")) return "financial";
            if (name.contains("health") || name.contains("medical")) return "health";
            if (name.contains("garage") || name.contains("car wash") || name.contains("roadside")) return "garage";
            if (name.contains("beauty") || name.contains("salon") || name.contains("grooming")) return "salon";
            if (name.contains("transport") || name.contains("delivery") || name.contains("logistics")) return "delivery";
            if (name.contains("phone") && name.contains("repair")) return "repair";
            if (name.contains("printing") || name.contains("document")) return "printing";
            if (name.contains("food") || name.contains("catering") || name.contains("hospitality")) return "catering";
            if (name.contains("laundry") || name.contains("cleaning")) return "homelaundry";
            if (name.contains("event") || name.contains("media") || name.contains("entertainment")) return "events";
            if (name.contains("education") || name.contains("real estate")) return "education";
            return null;
        }
        if (name.contains("phone") || name.contains("tablet")) return "phones";
        if (name.contains("electronic") || name.contains("computer")) return "electronics";
        if (name.contains("fashion") || name.contains("clothing") || name.contains("footwear")) return "fashion";
        if (name.contains("food") || name.contains("grocer") || name.contains("produce")) return "food";
        if (name.contains("home") || name.contains("kitchen") || name.contains("appliance")) return "home";
        if (name.contains("furniture")) return "furniture";
        if (name.contains("hardware") || name.contains("building") || name.contains("construction")) return "hardware";
        if (name.contains("health") || name.contains("pharmacy") || name.contains("beauty")) return "beauty";
        if (name.contains("vehicle") || name.contains("motorcycle") || name.contains("auto")) return "auto";
        if (name.contains("agriculture") || name.contains("livestock")) return "agriculture";
        if (name.contains("stationery") || name.contains("book") || name.contains("office")) return "stationery";
        if (name.contains("sport") || name.contains("baby")) return "sports";
        return null;
    }

    private boolean matchesSubcategory(
            Business b,
            String subLower,
            Set<String> resolvedTerms,
            List<BusinessProduct> products,
            List<BusinessServiceEntity> services) {
        String subTerm = subLower.replace("_", " ").replace("-", " ");
        String syn = SWAHILI_SEARCH_SYNONYMS.getOrDefault(subLower, null);
        String bText = ((b.getName() != null ? b.getName() : "") + " " +
                (b.getDescription() != null ? b.getDescription() : "")).toLowerCase();
        if (bText.contains(subTerm) || (syn != null && bText.contains(syn)) ||
                (resolvedTerms != null && resolvedTerms.stream().anyMatch(bText::contains))) {
            return true;
        }
        for (BusinessProduct bp : products) {
            String hay = ((bp.getSubcategory() != null ? bp.getSubcategory() : "") + " " +
                    (bp.getCategory() != null ? bp.getCategory() : "") + " " +
                    (bp.getProduct() != null && bp.getProduct().getName() != null ? bp.getProduct().getName() : "") + " " +
                    (bp.getDescription() != null ? bp.getDescription() : "")).toLowerCase();
            if (hay.contains(subTerm) || (syn != null && hay.contains(syn)) ||
                    (resolvedTerms != null && resolvedTerms.stream().anyMatch(hay::contains))) {
                return true;
            }
        }
        for (BusinessServiceEntity bs : services) {
            String hay = ((bs.getSubcategory() != null ? bs.getSubcategory() : "") + " " +
                    (bs.getCategory() != null ? bs.getCategory() : "") + " " +
                    (bs.getService() != null && bs.getService().getName() != null ? bs.getService().getName() : "") + " " +
                    (bs.getDescription() != null ? bs.getDescription() : "")).toLowerCase();
            if (hay.contains(subTerm) || (syn != null && hay.contains(syn)) ||
                    (resolvedTerms != null && resolvedTerms.stream().anyMatch(hay::contains))) {
                return true;
            }
        }
        return false;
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

        // Upgrade customer account to ROLE_BUSINESS_OWNER in DB so role persists across logins
        boolean hasOwnerRole = owner.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleName.ROLE_BUSINESS_OWNER || r.getName() == RoleName.ROLE_ADMIN || r.getName() == RoleName.ROLE_SUPER_ADMIN);
        if (!hasOwnerRole) {
            Role ownerRole = roleRepository.findByName(RoleName.ROLE_BUSINESS_OWNER).orElse(null);
            if (ownerRole != null) {
                owner.getRoles().add(ownerRole);
                userRepository.save(owner);
            }
        }

        Business business = Business.builder()
                .owner(owner)
                .name(request.getName())
                .description(request.getDescription())
                .phone(request.getPhone())
                .whatsapp(request.getWhatsapp())
                .openingHours(request.getOpeningHours())
                .published(request.getIsPublished() == null || request.getIsPublished())
                .email(request.getEmail())
                .verificationStatus(VerificationStatus.UNVERIFIED)
                .supportsDelivery(request.isSupportsDelivery())
                .supportsPickup(request.isSupportsPickup())
                .shipsNationwide(Boolean.TRUE.equals(request.getShipsNationwide()))
                .latitude(request.getLatitude() != null ? request.getLatitude() : -6.8182)
                .longitude(request.getLongitude() != null ? request.getLongitude() : 39.2778)
                .address(request.getAddress())
                .city(request.getCity() != null && !request.getCity().isBlank() ? request.getCity() : "Dar es Salaam")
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
                .shopViews(0)
                .mapClicks(0)
                .whatsappLeads(0)
                .images(new ArrayList<>())
                .build();

        Business saved = businessRepository.save(business);
        return mapToBusinessDto(saved);
    }

    @Transactional
    public BusinessDto submitVerification(Long ownerId, Long businessId, BusinessVerificationRequest request) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + businessId));
        if (!business.getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this business");
        }
        String idType = request.getIdType() != null ? request.getIdType().trim().toUpperCase() : "SHOP_PHOTO";
        boolean hasIdNumber = request.getIdNumber() != null && !request.getIdNumber().isBlank();
        boolean hasPhoto = request.getPhotoUrl() != null && !request.getPhotoUrl().isBlank();
        if (!hasIdNumber && !hasPhoto) {
            throw new IllegalArgumentException("Please provide your NIDA/TIN number or upload a shop-front photo.");
        }
        business.setVerificationIdType(idType);
        business.setVerificationIdNumber(hasIdNumber ? request.getIdNumber().trim() : null);
        if (hasPhoto) {
            business.setVerificationPhotoUrl(request.getPhotoUrl().trim());
        }
        if (request.getLatitude() != null && request.getLongitude() != null) {
            business.setVerificationLatitude(request.getLatitude());
            business.setVerificationLongitude(request.getLongitude());
        }
        business.setVerificationSubmittedAt(OffsetDateTime.now());
        if (business.getVerificationStatus() != VerificationStatus.VERIFIED) {
            business.setVerificationStatus(VerificationStatus.PENDING);
        }
        return mapToBusinessDto(businessRepository.save(business));
    }

    @Transactional
    public void trackEvent(Long businessId, String event) {
        if (event == null || event.isBlank()) return;
        Business business = businessRepository.findById(businessId).orElse(null);
        if (business == null) return;
        switch (event.trim().toUpperCase()) {
            case "VIEW":
                business.setShopViews((business.getShopViews() != null ? business.getShopViews() : 0) + 1);
                break;
            case "MAP_CLICK":
                business.setMapClicks((business.getMapClicks() != null ? business.getMapClicks() : 0) + 1);
                break;
            case "WHATSAPP_LEAD":
                business.setWhatsappLeads((business.getWhatsappLeads() != null ? business.getWhatsappLeads() : 0) + 1);
                break;
            default:
                return;
        }
        businessRepository.save(business);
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

    private BusinessMapDto mapToBusinessMapDto(
            Business b,
            Long productId,
            Long serviceId,
            String matchingItemName,
            List<String> cleanKeywords,
            List<BusinessProduct> businessProducts,
            List<BusinessServiceEntity> businessServices) {
        BigDecimal startingPrice = null;
        String resolvedItemName = matchingItemName;

        String businessType = resolveBusinessType(b, businessProducts, businessServices);
        List<String> resolvedCategories = resolveBusinessCategories(b, businessType, businessProducts, businessServices);
        String primaryCategory = resolvedCategories.isEmpty()
                ? ("service".equals(businessType) ? "garage" : "home")
                : resolvedCategories.get(0);

        if (productId != null) {
            startingPrice = businessProducts.stream()
                    .filter(bp -> bp.getProduct() != null && bp.getProduct().getId().equals(productId))
                    .findFirst()
                    .map(bp -> bp.getSalePrice() != null ? bp.getSalePrice() : bp.getPrice())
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
                    .filter(bp -> bp.getProduct() != null && bp.getProduct().getName() != null)
                    .filter(bp -> {
                        String hay = (bp.getProduct().getName() + " " +
                                (bp.getCategory() != null ? bp.getCategory() : "") + " " +
                                (bp.getSubcategory() != null ? bp.getSubcategory() : "")).toLowerCase();
                        return lowerKeywords.stream().anyMatch(hay::contains);
                    })
                    .findFirst()
                    .orElse(null);

            if (matchedProduct != null) {
                resolvedItemName = matchedProduct.getProduct().getName();
                startingPrice = matchedProduct.getSalePrice() != null ? matchedProduct.getSalePrice() : matchedProduct.getPrice();
            } else {
                BusinessServiceEntity matchedService = businessServices.stream()
                        .filter(BusinessServiceEntity::isAvailable)
                        .filter(bs -> bs.getService() != null && bs.getService().getName() != null)
                        .filter(bs -> {
                            String hay = (bs.getService().getName() + " " +
                                    (bs.getCategory() != null ? bs.getCategory() : "") + " " +
                                    (bs.getSubcategory() != null ? bs.getSubcategory() : "")).toLowerCase();
                            return lowerKeywords.stream().anyMatch(hay::contains);
                        })
                        .findFirst()
                        .orElse(null);
                if (matchedService != null) {
                    resolvedItemName = matchedService.getService().getName();
                    startingPrice = matchedService.getPrice();
                }
            }
        }

        boolean isVerified = b.getVerificationStatus() == VerificationStatus.VERIFIED;

        return BusinessMapDto.builder()
                .id(b.getId())
                .name(b.getName())
                .latitude(b.getLatitude())
                .longitude(b.getLongitude())
                .address(b.getAddress())
                .city(b.getCity())
                .region(b.getRegion())
                .buildingName(b.getBuildingName())
                .shopNumber(b.getShopNumber())
                .rating(b.getRating())
                .reviewCount(b.getReviewCount())
                .logoUrl(b.getLogoUrl())
                .matchingItemName(resolvedItemName)
                .startingPrice(startingPrice)
                .supportsDelivery(b.isSupportsDelivery())
                .supportsPickup(b.isSupportsPickup())
                .shipsNationwide(b.isShipsNationwide())
                .phone(b.getPhone())
                .type(businessType)
                .category(primaryCategory)
                .categories(resolvedCategories)
                .verified(isVerified)
                .verificationStatus(b.getVerificationStatus().name())
                .build();
    }

    private String normalizeRequestedType(String type) {
        if (type == null || type.trim().isEmpty()) return null;
        String normalized = type.trim().toLowerCase();
        if (normalized.equals("products") || normalized.equals("product")) return "product";
        if (normalized.equals("services") || normalized.equals("service")) return "service";
        if (normalized.equals("public") || normalized.equals("public_place") || normalized.equals("public_places")) return "public";
        if (normalized.equals("both")) return "both";
        return null;
    }

    private String resolveBusinessType(Business b, List<BusinessProduct> products, List<BusinessServiceEntity> services) {
        boolean hasProducts = products != null && !products.isEmpty();
        boolean hasServices = services != null && !services.isEmpty();
        if (hasProducts && hasServices) return "both";
        if (hasServices) return "service";
        if (hasProducts) return "product";
        String text = ((b.getName() != null ? b.getName() : "") + " " +
                (b.getDescription() != null ? b.getDescription() : "")).toLowerCase();
        List<String> publicTerms = List.of(
                "beach", "fukwe", "pwani", "university", "chuo kikuu", "primary school", "secondary school",
                "shule ya msingi", "sekondari", "church", "kanisa", "mosque", "msikiti", "nida", "tra",
                "rita", "stendi", "bus terminal", "kituo cha polisi", "police station", "halmashauri",
                "soko kuu", "soko la samaki", "mnada", "machinga complex"
        );
        List<String> serviceTerms = List.of(
                "garage", "gereji", "car wash", "salon", "saluni", "barber", "kinyozi", "wakala", "bank", "financial",
                "clinic", "hospital", "pharmacy", "duka la dawa", "laundry", "dobi", "printing",
                "repair", "fundi", "delivery", "bodaboda", "plumber", "school", "training", "tuition", "catering"
        );
        List<String> productTerms = List.of(
                "shop", "duka", "store", "electronics", "household", "kitchen", "furniture", "samani",
                "hardware", "fashion", "shoes", "viatu", "grocery", "groceries", "supermarket",
                "boutique", "phones", "simu", "stationery", "books", "vitabu", "kilimo", "pembejeo"
        );
        boolean mentionsPublic = publicTerms.stream().anyMatch(text::contains);
        boolean mentionsService = serviceTerms.stream().anyMatch(text::contains);
        boolean mentionsProduct = productTerms.stream().anyMatch(text::contains);
        if (mentionsPublic && !mentionsProduct && !mentionsService) return "public";
        if (mentionsService && mentionsProduct) return "both";
        if (mentionsService) return "service";
        return "product";
    }

    private static Map<String, List<String>> buildProductCategoryKeywords() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("phones", List.of("phone", "simu", "smartphone", "charger", "chaja", "earphone", "iphone", "samsung", "tecno", "infinix", "case", "screen protector", "powerbank", "accessory", "accessories", "viswaswadu", "tablet", "ipad"));
        m.put("electronics", List.of("laptop", "computer", "kompyuta", "tv", "television", "speaker", "radio", "tablet", "headphone", "camera", "cable", "electronic", "elektroniki", "fridge", "microwave", "router", "solar", "sola", "decoder", "subwoofer"));
        m.put("fashion", List.of("shoe", "viatu", "sneaker", "raba", "cloth", "nguo", "shirt", "shati", "dress", "gauni", "trouser", "jeans", "bag", "mkoba", "watch", "saa", "jewelry", "fashion", "mavazi", "vitenge", "kitenge", "khanga", "mitumba", "ndala"));
        m.put("home", List.of("spoon", "kijiko", "pan", "pot", "sufuria", "cookware", "utensil", "plate", "sahani", "cup", "kikombe", "kitchen", "jikoni", "bedding", "shuka", "blender", "household", "jokofu", "chandarua", "godoro"));
        m.put("furniture", List.of("furniture", "samani", "bed", "kitanda", "sofa", "makochi", "chair", "kiti", "table", "meza", "wardrobe", "kabati", "mattress", "godoro", "desk", "shelf"));
        m.put("food", List.of("rice", "mchele", "maize", "mahindi", "sembe", "dona", "unga", "flour", "bean", "maharage", "sugar", "sukari", "oil", "mafuta", "spice", "viungo", "grocery", "groceries", "tea", "chai", "food", "chakula", "drink", "dagaa", "mkaa", "oryx", "taifa gas"));
        m.put("beauty", List.of("cosmetic", "vipodozi", "makeup", "lotion", "perfume", "manukato", "hair", "nywele", "wig", "mawigi", "rasta", "soap", "sabuni", "skincare", "beauty", "urembo", "dawa", "pharmacy", "pampers", "herbal"));
        m.put("hardware", List.of("cement", "saruji", "paint", "rangi", "nail", "msumari", "tool", "vifaa", "pipe", "bomba", "electrical", "wire", "waya", "hammer", "nyundo", "hardware", "ujenzi", "bati", "mabati", "timber", "mbao", "nondo", "vigae", "simtank", "matofali"));
        m.put("auto", List.of("spare", "spea", "vipuri", "tyre", "tire", "tairi", "engine", "battery", "betri", "motor", "bodaboda", "bajaji", "brake", "filter", "oil", "auto part", "magari", "pikipiki"));
        m.put("agriculture", List.of("kilimo", "agriculture", "mifugo", "livestock", "pembejeo", "mbegu", "mbolea", "vifaranga", "seed", "fertilizer", "pesticide", "sprayer", "incubator"));
        m.put("stationery", List.of("stationery", "book", "vitabu", "pen", "kalamu", "notebook", "daftari", "madaftari", "paper", "karatasi", "bag", "uniform", "sare", "ink", "toner", "office supply", "ream"));
        m.put("sports", List.of("sport", "michezo", "jersey", "jezi", "simba", "yanga", "football", "mpira", "gym", "stroller", "toy", "vinyago", "balloon", "party"));
        return m;
    }

    private static Map<String, List<String>> buildServiceCategoryKeywords() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("health", List.of("medical", "health", "afya", "clinic", "kliniki", "pharmacy", "duka la dawa", "dawa", "hospital", "hospitali", "lab", "maabara", "dental", "meno", "optician", "zahanati", "macho"));
        m.put("garage", List.of("mechanic", "fundi gari", "fundi magari", "garage", "gereji", "car wash", "tire", "tairi", "vulcanizing", "panja", "fundi pacha", "oil change", "alignment", "auto", "breakdown", "towing"));
        m.put("salon", List.of("salon", "saluni", "barber", "kinyozi", "hair", "nywele", "spa", "massage", "nail", "kucha", "braids", "kusuka", "makeup", "hina", "tailoring", "fundi cherehani"));
        m.put("repair", List.of("phone repair", "fundi simu", "computer repair", "laptop repair", "fundi kompyuta", "it support", "screen replacement", "micro soldering", "cctv", "wifi"));
        m.put("financial", List.of("financial", "fedha", "banking", "bank", "benki", "wakala", "mpesa", "m-pesa", "tigopesa", "mixx", "airtel money", "halopesa", "crdb", "nmb", "selcom", "money", "microfinance", "insurance", "bima", "accounting"));
        m.put("delivery", List.of("delivery", "usafirishaji", "bodaboda", "bajaji", "cargo", "mizigo", "moving", "kuhama", "truck", "canter", "kirikuu", "courier", "car rental", "clearing"));
        m.put("homelaundry", List.of("washing", "laundry", "dobi", "dry clean", "tailoring", "cherehani", "fundi nguo", "cleaning", "usafi", "carpet", "ironing", "fumigation", "bustani", "septic"));
        m.put("printing", List.of("printing", "uchapishaji", "graphic", "design", "copy", "photocopy", "fotokopi", "scanning", "binding", "branding", "banner", "internet cafe", "nida", "rita", "brela", "heslb"));
        m.put("catering", List.of("catering", "mama ntilie", "mgahawa", "restaurant", "nyama choma", "chips", "cafe", "bakery", "cake", "keki", "hotel", "lodge", "guest house", "hostel"));
        m.put("events", List.of("event", "sherehe", "dj", "sound", "mahema", "tent rental", "decoration", "mapambo", "hall", "ukumbi", "photography", "videography", "drone", "studio"));
        m.put("fundi", List.of("fundi", "plumber", "bomba", "fundi bomba", "electrician", "umeme", "fundi umeme", "carpenter", "seremala", "painter", "rangi", "mason", "mjenzi", "ujenzi", "welder", "chomelea", "ac repair", "fridge repair", "fundi friji", "roofing"));
        m.put("education", List.of("education", "elimu", "training", "mafunzo", "tuition", "tutor", "driving", "udreva", "udereva", "computer class", "language", "english", "swahili", "course", "school", "dalali", "real estate", "advocate", "wakili", "walinzi"));
        return m;
    }

    private static Map<String, List<String>> buildPublicCategoryKeywords() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("beaches", List.of("beach", "fukwe", "pwani", "resort", "baa", "bar", "lounge", "park", "bustani", "swimming pool", "gym", "cinema", "museum", "makumbusho", "bongoyo", "mbudya"));
        m.put("schools", List.of("school", "shule", "university", "chuo kikuu", "college", "chuo", "chekechea", "sekondari", "veta", "maktaba", "library", "udsm", "udom"));
        m.put("worship", List.of("church", "kanisa", "makanisa", "mosque", "msikiti", "misikiti", "madrasa", "ibada", "catholic", "kkkt", "sda", "temple"));
        m.put("government", List.of("government", "serikali", "nida", "tra", "rita", "uhamiaji", "brela", "mahakama", "polisi", "police", "zimamoto", "tanesco", "dawasa", "posta", "halmashauri", "stendi", "mwendokasi", "sgr", "tazara", "kivuko", "airport"));
        m.put("markets", List.of("market", "soko", "masoko", "soko kuu", "soko la samaki", "ferry", "mnada", "machinga complex", "mall", "mlimani city", "aura mall", "gsm mall", "supermarket"));
        return m;
    }

    private static Map<String, String> buildSwahiliSynonyms() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("simu", "phone");
        m.put("chaja", "charger");
        m.put("kompyuta", "computer");
        m.put("viatu", "shoes");
        m.put("nguo", "clothes");
        m.put("kijiko", "spoon");
        m.put("vijiko", "spoon");
        m.put("sufuria", "cookware");
        m.put("mchele", "rice");
        m.put("sukari", "sugar");
        m.put("samani", "furniture");
        m.put("kitanda", "bed");
        m.put("kiti", "chair");
        m.put("meza", "table");
        m.put("saruji", "cement");
        m.put("vitabu", "books");
        m.put("daftari", "notebook");
        m.put("dawa", "pharmacy");
        m.put("hospitali", "hospital");
        m.put("kliniki", "clinic");
        m.put("gereji", "garage");
        m.put("saluni", "salon");
        m.put("kinyozi", "barber");
        m.put("dobi", "laundry");
        m.put("fundi simu", "phone repair");
        m.put("fundi umeme", "electrician");
        m.put("fundi bomba", "plumber");
        m.put("wakala", "wakala");
        m.put("usafirishaji", "delivery");
        return m;
    }

    private List<String> resolveBusinessCategories(
            Business b,
            String businessType,
            List<BusinessProduct> products,
            List<BusinessServiceEntity> services) {
        Set<String> matched = new LinkedHashSet<>();
        String nameText = b.getName() != null ? b.getName().toLowerCase() : "";

        if ("public".equals(businessType)) {
            for (Map.Entry<String, List<String>> entry : PUBLIC_CATEGORY_KEYWORDS.entrySet()) {
                if (entry.getValue().stream().anyMatch(nameText::contains)) {
                    matched.add(entry.getKey());
                }
            }
            if (matched.isEmpty()) matched.add("government");
            return new ArrayList<>(matched);
        }

        if ("service".equals(businessType) || "both".equals(businessType)) {
            String serviceText = (services != null ? services : List.<BusinessServiceEntity>of()).stream()
                    .map(bs -> ((bs.getService() != null && bs.getService().getName() != null ? bs.getService().getName() : "") + " " +
                            (bs.getCategory() != null ? bs.getCategory() : "")).toLowerCase())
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
                    .map(bp -> ((bp.getProduct() != null && bp.getProduct().getName() != null ? bp.getProduct().getName() : "") + " " +
                            (bp.getCategory() != null ? bp.getCategory() : "")).toLowerCase())
                    .collect(Collectors.joining(" "));
            String haystack = ("both".equals(businessType) && !productText.isBlank())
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
                .whatsapp(b.getWhatsapp())
                .openingHours(b.getOpeningHours())
                .published(b.isPublished())
                .email(b.getEmail())
                .verificationStatus(b.getVerificationStatus().name())
                .verificationIdType(b.getVerificationIdType())
                .verificationIdNumber(b.getVerificationIdNumber())
                .verificationPhotoUrl(b.getVerificationPhotoUrl())
                .verificationLatitude(b.getVerificationLatitude())
                .verificationLongitude(b.getVerificationLongitude())
                .verificationSubmittedAt(b.getVerificationSubmittedAt())
                .supportsDelivery(b.isSupportsDelivery())
                .supportsPickup(b.isSupportsPickup())
                .shipsNationwide(b.isShipsNationwide())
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
                .shopViews(b.getShopViews() != null ? b.getShopViews() : 0)
                .mapClicks(b.getMapClicks() != null ? b.getMapClicks() : 0)
                .whatsappLeads(b.getWhatsappLeads() != null ? b.getWhatsappLeads() : 0)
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
        if (request.getDescription() != null) {
            business.setDescription(request.getDescription());
        }
        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            business.setPhone(request.getPhone());
        }
        if (request.getWhatsapp() != null) {
            business.setWhatsapp(request.getWhatsapp());
        }
        if (request.getOpeningHours() != null) {
            business.setOpeningHours(request.getOpeningHours());
        }
        if (request.getIsPublished() != null) {
            business.setPublished(request.getIsPublished());
        }
        if (request.getLatitude() != null && request.getLongitude() != null) {
            business.setLatitude(request.getLatitude());
            business.setLongitude(request.getLongitude());
        }
        if (request.getAddress() != null && !request.getAddress().isBlank()) {
            business.setAddress(request.getAddress());
        }
        if (request.getCity() != null && !request.getCity().isBlank()) {
            business.setCity(request.getCity());
        }
        if (request.getRegion() != null && !request.getRegion().isBlank()) {
            business.setRegion(request.getRegion());
        }
        if (request.getLogoUrl() != null && !request.getLogoUrl().isBlank()) {
            business.setLogoUrl(request.getLogoUrl());
        }
        business.setWebsiteUrl(request.getWebsiteUrl());
        business.setSupportsDelivery(request.isSupportsDelivery());
        business.setSupportsPickup(request.isSupportsPickup());
        if (request.getShipsNationwide() != null) {
            business.setShipsNationwide(request.getShipsNationwide());
        }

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
