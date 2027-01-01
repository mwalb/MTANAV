package tz.mtanav.category;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tz.mtanav.common.ApiResponse;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping("/roots")
    public ResponseEntity<ApiResponse<List<CategoryDto>>> getRoots(
            @RequestParam(defaultValue = "PRODUCT") String entityType) {
        return ResponseEntity.ok(ApiResponse.success(categoryService.getRootCategories(entityType)));
    }

    @GetMapping("/{parentId}/children")
    public ResponseEntity<ApiResponse<List<CategoryDto>>> getChildren(
            @PathVariable Long parentId) {
        return ResponseEntity.ok(ApiResponse.success(categoryService.getChildren(parentId)));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<CategoryDto>>> search(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "15") int limit) {
        return ResponseEntity.ok(ApiResponse.success(categoryService.searchCategories(q, limit)));
    }
}
