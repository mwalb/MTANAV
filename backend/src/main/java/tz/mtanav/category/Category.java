package tz.mtanav.category;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "categories", indexes = {
    @Index(name = "idx_categories_entity_type_level", columnList = "entity_type, level"),
    @Index(name = "idx_categories_parent_id", columnList = "parent_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parent_id")
    private Long parentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id", insertable = false, updatable = false)
    private Category parent;

    @Column(name = "entity_type", nullable = false, length = 20)
    private String entityType; // PRODUCT, SERVICE, PUBLIC

    @Column(nullable = false)
    private Integer level; // 1 = Major Category, 2 = Type, 3 = Subtype

    @Column(name = "name_en", nullable = false, length = 120)
    private String nameEn;

    @Column(name = "name_sw", nullable = false, length = 120)
    private String nameSw;

    @Column(name = "search_keywords", columnDefinition = "TEXT")
    private String searchKeywords;
}
