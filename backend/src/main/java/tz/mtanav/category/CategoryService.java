package tz.mtanav.category;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private static final int MAX_SEARCH_LIMIT = 15;

    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<CategoryDto> getRootCategories(String entityType) {
        String type = entityType != null ? entityType.trim().toUpperCase() : "PRODUCT";
        return categoryRepository.findByEntityTypeAndLevelOrderByIdAsc(type, 1)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> getChildren(Long parentId) {
        return categoryRepository.findByParentIdOrderByIdAsc(parentId)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> searchCategories(String q, int limit) {
        if (q == null || q.trim().isEmpty()) {
            return List.of();
        }
        int cappedLimit = limit <= 0 ? MAX_SEARCH_LIMIT : Math.min(limit, MAX_SEARCH_LIMIT);
        return categoryRepository.searchCategories(q.trim(), PageRequest.of(0, cappedLimit))
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    private CategoryDto toDto(Category c) {
        return CategoryDto.builder()
                .id(c.getId())
                .parentId(c.getParentId())
                .entityType(c.getEntityType())
                .level(c.getLevel())
                .nameEn(c.getNameEn())
                .nameSw(c.getNameSw())
                .searchKeywords(c.getSearchKeywords())
                .build();
    }
}
