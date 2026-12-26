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
           "ORDER BY p.isSponsored DESC, p.createdAt DESC")
    List<Promotion> findAllActiveNonExpired(@Param("now") OffsetDateTime now);
}
