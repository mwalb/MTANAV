package tz.mtanav.promotion;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface PromotionRepository extends JpaRepository<Promotion, Long> {

    List<Promotion> findByBusinessId(Long businessId);

    @Query("SELECT p FROM Promotion p WHERE p.status = 'ACTIVE' " +
           "AND p.startDate <= :now AND p.expiryDate >= :now " +
           "AND (:category IS NULL OR LOWER(p.category) = LOWER(:category) OR LOWER(p.category) LIKE LOWER(CONCAT('%', :category, '%')) " +
           "     OR (:category = 'Electronics' AND LOWER(p.category) LIKE '%electronic%') " +
           "     OR (:category = 'Fashion & Footwear' AND (LOWER(p.category) LIKE '%fashion%' OR LOWER(p.category) LIKE '%clothing%' OR LOWER(p.category) LIKE '%shoe%')) " +
           "     OR (:category = 'Services & Repairs' AND (LOWER(p.category) LIKE '%service%' OR LOWER(p.category) LIKE '%repair%')) " +
           "     OR (:category = 'Food & Groceries' AND (LOWER(p.category) LIKE '%food%' OR LOWER(p.category) LIKE '%cereal%' OR LOWER(p.category) LIKE '%grocery%')) " +
           "     OR (:category = 'Household' AND (LOWER(p.category) LIKE '%home%' OR LOWER(p.category) LIKE '%household%')) " +
           "     OR (:category = 'Automotive' AND (LOWER(p.category) LIKE '%auto%' OR LOWER(p.category) LIKE '%car%')) " +
           "     OR (:category = 'Beauty & Salon' AND (LOWER(p.category) LIKE '%beauty%' OR LOWER(p.category) LIKE '%salon%')) " +
           "     OR (:category = 'Printing & Office' AND (LOWER(p.category) LIKE '%print%' OR LOWER(p.category) LIKE '%office%'))) " +
           "AND (:offerType IS NULL OR LOWER(p.offerType) = LOWER(:offerType)) " +
           "AND (:query IS NULL OR LOWER(p.title) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "     OR LOWER(p.description) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "     OR LOWER(p.category) LIKE LOWER(CONCAT('%', :query, '%'))) " +
           "ORDER BY p.isSponsored DESC, p.createdAt DESC")
    List<Promotion> findActiveEligiblePromotions(
            @Param("now") OffsetDateTime now,
            @Param("query") String query,
            @Param("category") String category,
            @Param("offerType") String offerType
    );
}
