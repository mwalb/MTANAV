package tz.mtanav.product;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.business.Business;
import tz.mtanav.business.BusinessRepository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private static final ObjectMapper SPECS_MAPPER = new ObjectMapper();

    private final ProductRepository productRepository;
    private final BusinessProductRepository businessProductRepository;
    private final ProductVariantRepository productVariantRepository;
    private final BusinessRepository businessRepository;

    @Transactional(readOnly = true)
    public List<QuickProductDto> getQuickProducts() {
        return productRepository.findByQuickProductTrue().stream()
                .map(p -> QuickProductDto.builder()
                        .id(p.getId())
                        .name(p.getName())
                        .icon(p.getQuickProductIcon() != null ? p.getQuickProductIcon() : "")
                        .description(p.getDescription())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ProductDto> getAllProducts() {
        return productRepository.findAll().stream()
                .map(this::mapToProductDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ProductDto getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + id));
        return mapToProductDto(product);
    }

    @Transactional(readOnly = true)
    public List<BusinessProductDto> getBusinessProducts(Long businessId) {
        return getBusinessProducts(businessId, false);
    }

    @Transactional(readOnly = true)
    public List<BusinessProductDto> getBusinessProducts(Long businessId, boolean includeDrafts) {
        return businessProductRepository.findByBusinessId(businessId).stream()
                .filter(bp -> includeDrafts || bp.isPublished())
                .map(this::mapToBusinessProductDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public BusinessProductDto getBusinessProductById(Long id) {
        BusinessProduct bp = businessProductRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Business product not found: " + id));
        return mapToBusinessProductDto(bp);
    }

    @Transactional
    public BusinessProductDto createBusinessProduct(Long ownerId, Long businessId, UpsertBusinessProductRequest request) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new IllegalArgumentException("Business not found: " + businessId));
        if (!business.getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this business");
        }

        String trimmedName = request.getName().trim();
        Product product = productRepository.findByNameIgnoreCase(trimmedName)
                .orElseGet(() -> productRepository.save(Product.builder()
                        .name(trimmedName)
                        .quickProduct(false)
                        .description(request.getDescription())
                        .build()));

        BusinessProduct bp = businessProductRepository.findByBusinessIdAndProductId(businessId, product.getId())
                .orElseGet(() -> BusinessProduct.builder()
                        .business(business)
                        .product(product)
                        .minOrderQuantity(1)
                        .build());

        applyProductRequest(bp, request);
        return mapToBusinessProductDto(businessProductRepository.save(bp));
    }

    @Transactional
    public BusinessProductDto updateBusinessProduct(Long ownerId, Long businessId, Long businessProductId, UpsertBusinessProductRequest request) {
        BusinessProduct bp = businessProductRepository.findById(businessProductId)
                .orElseThrow(() -> new IllegalArgumentException("Business product not found: " + businessProductId));
        if (!bp.getBusiness().getId().equals(businessId) || !bp.getBusiness().getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this product");
        }
        if (request.getName() != null && !request.getName().isBlank()) {
            String trimmedName = request.getName().trim();
            if (!bp.getProduct().getName().equalsIgnoreCase(trimmedName)) {
                Product product = productRepository.findByNameIgnoreCase(trimmedName)
                        .orElseGet(() -> productRepository.save(Product.builder()
                                .name(trimmedName)
                                .quickProduct(false)
                                .description(request.getDescription())
                                .build()));
                bp.setProduct(product);
            }
        }
        applyProductRequest(bp, request);
        return mapToBusinessProductDto(businessProductRepository.save(bp));
    }

    @Transactional
    public void deleteBusinessProduct(Long ownerId, Long businessId, Long businessProductId) {
        BusinessProduct bp = businessProductRepository.findById(businessProductId)
                .orElseThrow(() -> new IllegalArgumentException("Business product not found: " + businessProductId));
        if (!bp.getBusiness().getId().equals(businessId) || !bp.getBusiness().getOwner().getId().equals(ownerId)) {
            throw new SecurityException("Unauthorized: You do not own this product");
        }
        businessProductRepository.delete(bp);
    }

    private void applyProductRequest(BusinessProduct bp, UpsertBusinessProductRequest request) {
        if (request.getPrice() != null) {
            bp.setPrice(request.getPrice());
        }
        if (request.getName() != null && !request.getName().isBlank()) {
            bp.setDisplayTitle(request.getName().trim());
        }
        bp.setSalePrice(request.getSalePrice());
        bp.setNegotiable(request.isNegotiable());
        if (request.getIsPublished() != null) {
            bp.setPublished(request.getIsPublished());
        }
        if (request.getCondition() != null) {
            bp.setCondition(request.getCondition().isBlank() ? null : request.getCondition().trim());
        }
        if (request.getSpecs() != null) {
            List<ProductSpecDto> cleanSpecs = request.getSpecs().stream()
                    .filter(s -> s != null && s.getKey() != null && !s.getKey().isBlank() && s.getValue() != null && !s.getValue().isBlank())
                    .map(s -> ProductSpecDto.builder().key(s.getKey().trim()).value(s.getValue().trim()).build())
                    .collect(Collectors.toList());
            try {
                bp.setSpecificationsJson(cleanSpecs.isEmpty() ? null : SPECS_MAPPER.writeValueAsString(cleanSpecs));
            } catch (Exception ignored) {
                bp.setSpecificationsJson(null);
            }
        }
        if (request.getCategory() != null) bp.setCategory(request.getCategory());
        if (request.getSubcategory() != null) bp.setSubcategory(request.getSubcategory());
        if (request.getDeliveryFee() != null) bp.setDeliveryFee(request.getDeliveryFee());
        if (request.getDescription() != null) bp.setDescription(request.getDescription());
        if (request.getImageUrl() != null && !request.getImageUrl().isBlank()) bp.setImageUrl(request.getImageUrl());
        if (request.getUnit() != null && !request.getUnit().isBlank()) bp.setUnit(request.getUnit());
        else if (bp.getUnit() == null) bp.setUnit("pcs");
        int qty = request.getAvailableQuantity() != null ? Math.max(0, request.getAvailableQuantity())
                : (bp.getAvailableQuantity() != null ? bp.getAvailableQuantity() : 10);
        bp.setAvailableQuantity(qty);
        if (request.getAvailabilityStatus() != null && !request.getAvailabilityStatus().isBlank()) {
            try {
                bp.setAvailabilityStatus(ProductAvailability.valueOf(request.getAvailabilityStatus().toUpperCase()));
            } catch (IllegalArgumentException ignored) {
                bp.setAvailabilityStatus(qty > 0 ? ProductAvailability.IN_STOCK : ProductAvailability.OUT_OF_STOCK);
            }
        } else {
            bp.setAvailabilityStatus(qty > 0 ? ProductAvailability.IN_STOCK : ProductAvailability.OUT_OF_STOCK);
        }
    }

    public ProductDto mapToProductDto(Product product) {
        return ProductDto.builder()
                .id(product.getId())
                .name(product.getName())
                .isQuickProduct(product.isQuickProduct())
                .quickProductIcon(product.getQuickProductIcon())
                .description(product.getDescription())
                .categoryId(product.getCategoryId())
                .build();
    }

    public BusinessProductDto mapToBusinessProductDto(BusinessProduct bp) {
        List<ProductVariantDto> variantDtos = productVariantRepository.findByBusinessProductId(bp.getId()).stream()
                .map(v -> ProductVariantDto.builder()
                        .id(v.getId())
                        .name(v.getName())
                        .quantity(v.getQuantity())
                        .unit(v.getUnit())
                        .price(v.getPrice())
                        .availableQuantity(v.getAvailableQuantity())
                        .build())
                .collect(Collectors.toList());

        String imgUrl = (bp.getImageUrl() != null && !bp.getImageUrl().isBlank()) ? bp.getImageUrl() : null;
        String desc = (bp.getDescription() != null && !bp.getDescription().isBlank())
                ? bp.getDescription()
                : bp.getProduct().getDescription();

        String resolvedTitle = (bp.getDisplayTitle() != null && !bp.getDisplayTitle().isBlank())
                ? bp.getDisplayTitle()
                : bp.getProduct().getName();

        return BusinessProductDto.builder()
                .id(bp.getId())
                .businessId(bp.getBusiness().getId())
                .businessName(bp.getBusiness().getName())
                .productId(bp.getProduct().getId())
                .productName(resolvedTitle)
                .productDescription(desc)
                .sku(bp.getSku())
                .price(bp.getPrice())
                .salePrice(bp.getSalePrice())
                .minOrderQuantity(bp.getMinOrderQuantity())
                .availableQuantity(bp.getAvailableQuantity())
                .unit(bp.getUnit())
                .availabilityStatus(bp.getAvailabilityStatus().name())
                .isNegotiable(bp.isNegotiable())
                .published(bp.isPublished())
                .condition(bp.getCondition())
                .specs(parseSpecsJson(bp.getSpecificationsJson()))
                .category(bp.getCategory())
                .subcategory(bp.getSubcategory())
                .deliveryFee(bp.getDeliveryFee())
                .imageUrl(imgUrl)
                .imageUrls(imgUrl != null ? List.of(imgUrl) : List.of())
                .variants(variantDtos)
                .build();
    }

    private List<ProductSpecDto> parseSpecsJson(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return SPECS_MAPPER.readValue(json, new TypeReference<List<ProductSpecDto>>() {});
        } catch (Exception ignored) {
            return List.of();
        }
    }
}
