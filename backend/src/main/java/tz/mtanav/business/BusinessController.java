package tz.mtanav.business;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tz.mtanav.common.ApiResponse;
import tz.mtanav.product.BusinessProductDto;
import tz.mtanav.product.ProductService;
import tz.mtanav.product.UpsertBusinessProductRequest;
import tz.mtanav.security.UserPrincipal;
import tz.mtanav.service.BusinessServiceDto;
import tz.mtanav.service.ServiceService;
import tz.mtanav.service.UpsertBusinessServiceRequest;

import java.util.List;

@RestController
@RequestMapping("/api/businesses")
@RequiredArgsConstructor
public class BusinessController {

    private final BusinessService businessService;
    private final ProductService productService;
    private final ServiceService serviceService;

    @GetMapping("/map")
    public ResponseEntity<ApiResponse<List<BusinessMapDto>>> getMapBusinesses(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long serviceId,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) java.math.BigDecimal minPrice,
            @RequestParam(required = false) java.math.BigDecimal maxPrice,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Double maxDistanceKm,
            @RequestParam(required = false) Double userLat,
            @RequestParam(required = false) Double userLng,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false) Double radiusKm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) Boolean verifiedOnly,
            @RequestParam(required = false) Boolean inStockOnly,
            @RequestParam(required = false) Boolean freeOnly,
            @RequestParam(required = false) Boolean hasPromotions,
            @RequestParam(required = false) Boolean shipsNationwide,
            @RequestParam(required = false) Boolean availableNow,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) List<String> keywords,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String subcategory) {

        Double effectiveLat = lat != null ? lat : userLat;
        Double effectiveLng = lng != null ? lng : userLng;
        Double effectiveRadius = radiusKm != null ? radiusKm : maxDistanceKm;

        return ResponseEntity.ok(ApiResponse.success(businessService.getMapBusinesses(
                productId, serviceId, query, minPrice, maxPrice, minRating, effectiveRadius, effectiveLat, effectiveLng,
                region, district, area, verifiedOnly, inStockOnly, freeOnly, hasPromotions, availableNow, sort,
                keywords, type, category, subcategory, shipsNationwide, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BusinessDto>> getBusinessById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(businessService.getBusinessById(id)));
    }

    @GetMapping("/{id}/products")
    public ResponseEntity<ApiResponse<List<BusinessProductDto>>> getBusinessProducts(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "false") boolean includeDrafts) {
        return ResponseEntity.ok(ApiResponse.success(productService.getBusinessProducts(id, includeDrafts)));
    }

    @PostMapping("/{id}/products")
    public ResponseEntity<ApiResponse<BusinessProductDto>> createBusinessProduct(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @Valid @RequestBody UpsertBusinessProductRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                productService.createBusinessProduct(user.getId(), id, request),
                "Product added successfully"
        ));
    }

    @PutMapping("/{id}/products/{businessProductId}")
    public ResponseEntity<ApiResponse<BusinessProductDto>> updateBusinessProduct(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @PathVariable Long businessProductId,
            @RequestBody UpsertBusinessProductRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                productService.updateBusinessProduct(user.getId(), id, businessProductId, request),
                "Product updated successfully"
        ));
    }

    @DeleteMapping("/{id}/products/{businessProductId}")
    public ResponseEntity<ApiResponse<Void>> deleteBusinessProduct(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @PathVariable Long businessProductId) {
        productService.deleteBusinessProduct(user.getId(), id, businessProductId);
        return ResponseEntity.ok(ApiResponse.success(null, "Product removed successfully"));
    }

    @GetMapping("/{id}/services")
    public ResponseEntity<ApiResponse<List<BusinessServiceDto>>> getBusinessServices(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(serviceService.getBusinessServices(id)));
    }

    @PostMapping("/{id}/services")
    public ResponseEntity<ApiResponse<BusinessServiceDto>> createBusinessService(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @Valid @RequestBody UpsertBusinessServiceRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                serviceService.createBusinessService(user.getId(), id, request),
                "Service added successfully"
        ));
    }

    @PutMapping("/{id}/services/{businessServiceId}")
    public ResponseEntity<ApiResponse<BusinessServiceDto>> updateBusinessService(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @PathVariable Long businessServiceId,
            @RequestBody UpsertBusinessServiceRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                serviceService.updateBusinessService(user.getId(), id, businessServiceId, request),
                "Service updated successfully"
        ));
    }

    @DeleteMapping("/{id}/services/{businessServiceId}")
    public ResponseEntity<ApiResponse<Void>> deleteBusinessService(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @PathVariable Long businessServiceId) {
        serviceService.deleteBusinessService(user.getId(), id, businessServiceId);
        return ResponseEntity.ok(ApiResponse.success(null, "Service removed successfully"));
    }

    @GetMapping("/owner")
    public ResponseEntity<ApiResponse<List<BusinessDto>>> getMyBusinesses(@AuthenticationPrincipal UserPrincipal user) {
        return ResponseEntity.ok(ApiResponse.success(businessService.getBusinessesByOwner(user.getId())));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BusinessDto>> createBusiness(
            @AuthenticationPrincipal UserPrincipal user,
            @Valid @RequestBody CreateBusinessRequest request) {
        return ResponseEntity.ok(ApiResponse.success(businessService.createBusiness(user.getId(), request), "Business created successfully"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<BusinessDto>> updateBusiness(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @RequestBody CreateBusinessRequest request) {
        return ResponseEntity.ok(ApiResponse.success(businessService.updateBusinessProfile(user.getId(), id, request), "Business updated successfully"));
    }

    @PostMapping("/{id}/verification")
    public ResponseEntity<ApiResponse<BusinessDto>> submitVerification(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @RequestBody BusinessVerificationRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                businessService.submitVerification(user.getId(), id, request),
                "Verification submitted for review"
        ));
    }

    @PostMapping("/{id}/track")
    public ResponseEntity<ApiResponse<Void>> trackEvent(
            @PathVariable Long id,
            @RequestParam String event) {
        businessService.trackEvent(id, event);
        return ResponseEntity.ok(ApiResponse.success(null, "Tracked"));
    }

    @GetMapping("/{id}/photo-usage")
    public ResponseEntity<ApiResponse<PhotoUsageDto>> getPhotoUsage(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(businessService.getPhotoUsage(id)));
    }

    @PostMapping("/{id}/photo-payment")
    public ResponseEntity<ApiResponse<PhotoUsageDto>> payForPhotos(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @Valid @RequestBody PhotoPaymentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(businessService.payForPhotos(user.getId(), id, request), "Photo allowance updated successfully"));
    }

    @PostMapping("/{id}/photos")
    public ResponseEntity<ApiResponse<BusinessDto>> addBusinessPhoto(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @Valid @RequestBody AddPhotoRequest request) {
        return ResponseEntity.ok(ApiResponse.success(businessService.addBusinessPhoto(user.getId(), id, request.getImageUrl()), "Photo added successfully"));
    }

    @GetMapping("/{id}/settings")
    public ResponseEntity<ApiResponse<BusinessSettingsDto>> getBusinessSettings(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(businessService.getBusinessSettings(user.getId(), id)));
    }

    @PutMapping("/{id}/settings")
    public ResponseEntity<ApiResponse<BusinessSettingsDto>> updateBusinessSettings(
            @AuthenticationPrincipal UserPrincipal user,
            @PathVariable Long id,
            @RequestBody BusinessSettingsDto request) {
        return ResponseEntity.ok(ApiResponse.success(businessService.updateBusinessSettings(user.getId(), id, request), "Settings updated successfully"));
    }
}
