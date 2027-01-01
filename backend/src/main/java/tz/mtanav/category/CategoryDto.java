package tz.mtanav.category;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryDto {
    private Long id;
    private Long parentId;
    private String entityType;
    private Integer level;
    private String nameEn;
    private String nameSw;
    private String searchKeywords;
}
