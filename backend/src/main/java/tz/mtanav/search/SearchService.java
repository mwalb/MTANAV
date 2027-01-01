package tz.mtanav.search;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.business.Business;
import tz.mtanav.business.BusinessRepository;
import tz.mtanav.business.BusinessService;
import tz.mtanav.business.VerificationStatus;
import tz.mtanav.category.Category;
import tz.mtanav.category.CategoryRepository;
import tz.mtanav.product.BusinessProduct;
import tz.mtanav.product.BusinessProductRepository;
import tz.mtanav.product.ProductService;
import tz.mtanav.service.BusinessServiceEntity;
import tz.mtanav.service.BusinessServiceRepository;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SearchService {

    private static final int MAX_PER_GROUP = 4;

    private final BusinessProductRepository businessProductRepository;
    private final BusinessServiceRepository businessServiceRepository;
    private final BusinessRepository businessRepository;
    private final ProductService productService;
    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<SearchSuggestionDto> getSearchSuggestions(String query) {
        if (query == null || query.trim().length() < 2) {
            return List.of();
        }

        String q = query.trim().toLowerCase();
        Set<String> terms = new LinkedHashSet<>();
        terms.add(q);
        String syn = BusinessService.SWAHILI_SEARCH_SYNONYMS.get(q);
        if (syn != null) terms.add(syn);
        for (Map.Entry<String, String> e : BusinessService.SWAHILI_SEARCH_SYNONYMS.entrySet()) {
            if (q.contains(e.getKey())) terms.add(e.getValue());
        }

        List<SearchSuggestionDto> suggestions = new ArrayList<>();

        // 1. PRODUCTS (up to 4, verified ranked first)
        Map<Long, BusinessProduct> productMatches = new LinkedHashMap<>();
        for (String term : terms) {
            for (BusinessProduct bp : businessProductRepository.searchByQuery(term)) {
                productMatches.putIfAbsent(bp.getId(), bp);
            }
        }
        productMatches.values().stream()
                .sorted((a, b) -> Boolean.compare(
                        b.getBusiness().getVerificationStatus() == VerificationStatus.VERIFIED,
                        a.getBusiness().getVerificationStatus() == VerificationStatus.VERIFIED
                ))
                .limit(MAX_PER_GROUP)
                .forEach(bp -> {
                    var bpDto = productService.mapToBusinessProductDto(bp);
                    suggestions.add(SearchSuggestionDto.builder()
                            .id(bp.getId())
                            .name(bp.getProduct().getName())
                            .type("PRODUCT")
                            .thumbnailUrl(bpDto.getImageUrl())
                            .price(bp.getSalePrice() != null ? bp.getSalePrice() : bp.getPrice())
                            .businessId(bp.getBusiness().getId())
                            .businessName(bp.getBusiness().getName())
                            .availabilityStatus(bp.getAvailabilityStatus().name())
                            .targetId(bp.getProduct().getId())
                            .build());
                });

        // 2. SERVICES (up to 4, real businessId & price populated!)
        Map<Long, BusinessServiceEntity> serviceMatches = new LinkedHashMap<>();
        for (String term : terms) {
            for (BusinessServiceEntity bs : businessServiceRepository.searchAvailableByQuery(term)) {
                serviceMatches.putIfAbsent(bs.getId(), bs);
            }
        }
        serviceMatches.values().stream()
                .sorted((a, b) -> Boolean.compare(
                        b.getBusiness().getVerificationStatus() == VerificationStatus.VERIFIED,
                        a.getBusiness().getVerificationStatus() == VerificationStatus.VERIFIED
                ))
                .limit(MAX_PER_GROUP)
                .forEach(bs -> suggestions.add(SearchSuggestionDto.builder()
                        .id(bs.getId())
                        .name(bs.getService().getName())
                        .type("SERVICE")
                        .thumbnailUrl(bs.getImageUrl())
                        .price(bs.getPrice())
                        .businessId(bs.getBusiness().getId())
                        .businessName(bs.getBusiness().getName())
                        .availabilityStatus("AVAILABLE")
                        .targetId(bs.getService().getId())
                        .build()));

        // 3. BUSINESSES / SHOPS (up to 4, includes UNVERIFIED/PENDING with verified ranked first)
        Map<Long, Business> bizMatches = new LinkedHashMap<>();
        for (String term : terms) {
            for (Business b : businessRepository.searchBusinesses(term)) {
                bizMatches.putIfAbsent(b.getId(), b);
            }
        }
        bizMatches.values().stream()
                .filter(b -> b.getVerificationStatus() != VerificationStatus.SUSPENDED
                        && b.getVerificationStatus() != VerificationStatus.REJECTED)
                .sorted((a, b) -> Boolean.compare(
                        b.getVerificationStatus() == VerificationStatus.VERIFIED,
                        a.getVerificationStatus() == VerificationStatus.VERIFIED
                ))
                .limit(MAX_PER_GROUP)
                .forEach(b -> suggestions.add(SearchSuggestionDto.builder()
                        .id(b.getId())
                        .name(b.getName())
                        .type("BUSINESS")
                        .thumbnailUrl(b.getLogoUrl())
                        .price(null)
                        .businessId(b.getId())
                        .businessName(b.getCity() != null ? b.getCity() + " • " + b.getAddress() : b.getAddress())
                        .availabilityStatus("OPEN")
                        .targetId(b.getId())
                        .build()));

        // 4. CATEGORIES (up to 5 from the Tanzania taxonomy table, falling back to keyword maps)
        List<Category> dbCategories = categoryRepository.searchCategories(q, PageRequest.of(0, 5));
        if (!dbCategories.isEmpty()) {
            for (Category c : dbCategories) {
                suggestions.add(SearchSuggestionDto.builder()
                        .id(c.getId())
                        .name(c.getNameEn())
                        .type("CATEGORY")
                        .businessName(c.getEntityType() + ":" + c.getId() + ":" + c.getLevel() + ":" + (c.getParentId() != null ? c.getParentId() : ""))
                        .availabilityStatus("AVAILABLE")
                        .targetId(c.getId())
                        .build());
            }
        } else {
            int catCount = 0;
            for (Map.Entry<String, List<String>> e : BusinessService.PRODUCT_CATEGORY_KEYWORDS.entrySet()) {
                if (catCount >= 3) break;
                if (e.getKey().contains(q) || e.getValue().stream().anyMatch(k -> k.contains(q) || q.contains(k))) {
                    suggestions.add(SearchSuggestionDto.builder()
                            .id((long) (1000 + catCount))
                            .name(formatCategoryLabel(e.getKey()))
                            .type("CATEGORY")
                            .businessName("PRODUCT:" + e.getKey())
                            .availabilityStatus("AVAILABLE")
                            .build());
                    catCount++;
                }
            }
            for (Map.Entry<String, List<String>> e : BusinessService.SERVICE_CATEGORY_KEYWORDS.entrySet()) {
                if (catCount >= 4) break;
                if (e.getKey().contains(q) || e.getValue().stream().anyMatch(k -> k.contains(q) || q.contains(k))) {
                    suggestions.add(SearchSuggestionDto.builder()
                            .id((long) (2000 + catCount))
                            .name(formatCategoryLabel(e.getKey()))
                            .type("CATEGORY")
                            .businessName("SERVICE:" + e.getKey())
                            .availabilityStatus("AVAILABLE")
                            .build());
                    catCount++;
                }
            }
            for (Map.Entry<String, List<String>> e : BusinessService.PUBLIC_CATEGORY_KEYWORDS.entrySet()) {
                if (catCount >= 5) break;
                if (e.getKey().contains(q) || e.getValue().stream().anyMatch(k -> k.contains(q) || q.contains(k))) {
                    suggestions.add(SearchSuggestionDto.builder()
                            .id((long) (3000 + catCount))
                            .name(formatCategoryLabel(e.getKey()))
                            .type("CATEGORY")
                            .businessName("PUBLIC:" + e.getKey())
                            .availabilityStatus("AVAILABLE")
                            .build());
                    catCount++;
                }
            }
        }

        return suggestions;
    }

    private String formatCategoryLabel(String id) {
        return switch (id) {
            case "phones" -> "Phones & Accessories";
            case "electronics" -> "Electronics & Computers";
            case "fashion" -> "Fashion & Footwear";
            case "home" -> "Home & Kitchen";
            case "furniture" -> "Furniture";
            case "food" -> "Food & Groceries";
            case "beauty" -> "Health & Beauty";
            case "hardware" -> "Hardware & Building";
            case "auto" -> "Vehicles & Auto Parts";
            case "agriculture" -> "Agriculture & Livestock";
            case "stationery" -> "Stationery & Office";
            case "sports" -> "Sports & Baby Gear";
            case "garage" -> "Auto Garage & Car Wash";
            case "salon" -> "Beauty & Salon";
            case "repair" -> "Phone & PC Repair";
            case "financial" -> "Financial & Wakala";
            case "delivery" -> "Transport & Delivery";
            case "homelaundry" -> "Home & Laundry";
            case "printing" -> "Printing & Documents";
            case "catering" -> "Food & Catering";
            case "events" -> "Events & Media";
            case "health" -> "Health & Medical";
            case "fundi" -> "Fundi & Home Repairs";
            case "education" -> "Education & Real Estate";
            case "beaches" -> "Beaches & Refreshment Areas";
            case "schools" -> "Schools & Universities";
            case "worship" -> "Places of Worship";
            case "government" -> "Government & Public Services";
            case "markets" -> "Markets & Shopping Centers";
            default -> id;
        };
    }
}
