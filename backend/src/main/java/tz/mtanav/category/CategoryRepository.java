package tz.mtanav.category;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByEntityTypeAndLevelOrderByIdAsc(String entityType, Integer level);

    List<Category> findByParentIdOrderByIdAsc(Long parentId);

    @Query("SELECT c FROM Category c WHERE " +
           "LOWER(c.nameEn) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(c.nameSw) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(c.searchKeywords) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "ORDER BY c.level ASC, c.id ASC")
    List<Category> searchCategories(@Param("q") String q, Pageable pageable);
}
