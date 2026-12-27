package tz.mtanav.business;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BusinessRepository extends JpaRepository<Business, Long> {

    List<Business> findByOwnerId(Long ownerId);

    List<Business> findByVerificationStatus(VerificationStatus status);

    @Query("SELECT b FROM Business b WHERE b.published = true AND b.verificationStatus NOT IN ('SUSPENDED', 'REJECTED')")
    List<Business> findAllPubliclyVisible();

    // Filter Businesses selling a specific product ID (includes UNVERIFIED/PENDING so new shops are never hidden)
    @Query("SELECT DISTINCT bp.business FROM BusinessProduct bp " +
           "WHERE bp.product.id = :productId " +
           "  AND bp.published = true " +
           "  AND bp.business.published = true " +
           "  AND bp.business.verificationStatus NOT IN ('SUSPENDED', 'REJECTED')")
    List<Business> findBusinessesSellingProduct(@Param("productId") Long productId);

    @Query("SELECT DISTINCT bp.business FROM BusinessProduct bp " +
           "WHERE LOWER(bp.product.name) = LOWER(:productName) " +
           "  AND bp.published = true " +
           "  AND bp.business.published = true " +
           "  AND bp.business.verificationStatus NOT IN ('SUSPENDED', 'REJECTED')")
    List<Business> findBusinessesSellingProductName(@Param("productName") String productName);

    // Filter Businesses providing a specific service ID
    @Query("SELECT DISTINCT bs.business FROM BusinessServiceEntity bs " +
           "WHERE bs.service.id = :serviceId " +
           "  AND bs.available = true " +
           "  AND bs.business.published = true " +
           "  AND bs.business.verificationStatus NOT IN ('SUSPENDED', 'REJECTED')")
    List<Business> findBusinessesProvidingService(@Param("serviceId") Long serviceId);

    @Query("SELECT DISTINCT bs.business FROM BusinessServiceEntity bs " +
           "WHERE LOWER(bs.service.name) = LOWER(:serviceName) " +
           "  AND bs.available = true " +
           "  AND bs.business.published = true " +
           "  AND bs.business.verificationStatus NOT IN ('SUSPENDED', 'REJECTED')")
    List<Business> findBusinessesProvidingServiceName(@Param("serviceName") String serviceName);

    // General text search across businesses, products, services, descriptions, categories and subcategories
    @Query("SELECT DISTINCT b FROM Business b " +
           "LEFT JOIN BusinessProduct bp ON bp.business.id = b.id AND bp.published = true " +
           "LEFT JOIN bp.product p " +
           "LEFT JOIN BusinessServiceEntity bs ON bs.business.id = b.id " +
           "LEFT JOIN bs.service s " +
           "WHERE (LOWER(b.name) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "   OR LOWER(COALESCE(b.description, '')) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "   OR LOWER(COALESCE(b.address, '')) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "   OR LOWER(COALESCE(p.name, '')) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "   OR LOWER(COALESCE(bp.displayTitle, '')) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "   OR LOWER(COALESCE(bp.category, '')) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "   OR LOWER(COALESCE(bp.subcategory, '')) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "   OR LOWER(COALESCE(s.name, '')) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "   OR LOWER(COALESCE(bs.category, '')) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "   OR LOWER(COALESCE(bs.subcategory, '')) LIKE LOWER(CONCAT('%', :query, '%'))) " +
           "  AND b.published = true " +
           "  AND b.verificationStatus NOT IN ('SUSPENDED', 'REJECTED')")
    List<Business> searchBusinesses(@Param("query") String query);
}
