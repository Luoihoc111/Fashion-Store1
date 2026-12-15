package com.project.fashionstore.controllers;

import com.project.fashionstore.dtos.CategoryDTO;
import com.project.fashionstore.entity.Category;
import com.project.fashionstore.entity.User;
import com.project.fashionstore.responses.CategoryResponse;
import com.project.fashionstore.responses.ResponseObject;
import com.project.fashionstore.services.CategoryService;
import com.project.fashionstore.services.UserService;
import com.project.fashionstore.utils.LocalizationUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("${api.prefix}/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;
    private final LocalizationUtils localizationUtils;

    // Admin tao danh muc moi (can quyen CATEGORY_MANAGE)
    @PreAuthorize("hasAuthority('CATEGORY_MANAGE')")
    @PostMapping("/admin/create")
    public ResponseEntity<ResponseObject> createCategory(
            @Valid @RequestBody CategoryDTO categoryDTO
    ) {
        // Goi createCategory() o CategoryServiceImpl.java (dong 30)
        Category category = categoryService.createCategory(categoryDTO);
        return ResponseEntity.ok(new ResponseObject(
                localizationUtils.getMessage("category.create.success"),
                HttpStatus.CREATED,
                CategoryResponse.fromCategory(category)
        ));
    }

    // Cong khai: tim kiem va phan trang danh muc
    @GetMapping("/public/search")
    public ResponseEntity<ResponseObject> getCategories(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String active
    ) {
        if (page < 0) page = 0;
        if (limit < 1 || limit > 100) limit = 10;

        Pageable pageable = PageRequest.of(
                page,
                limit,
                Sort.by("name").ascending()
        );

        // Goi getCategories() o CategoryServiceImpl.java (dong 67)
        Page<Category> categoryPage = categoryService.getCategories(keyword, active, pageable);

        return ResponseEntity.ok(new ResponseObject(
                localizationUtils.getMessage("category.get.success"),
                HttpStatus.OK,
                categoryPage.map(CategoryResponse::fromCategory)
        ));
    }

    // Cong khai: lay tat ca danh muc dang active de hien len menu/trang chu
    @GetMapping("/public/get-all")
    public ResponseEntity<ResponseObject> getAllCategories() {
        // Goi getAllCategories() o CategoryServiceImpl.java (dong 61)
        List<Category> categories = categoryService.getAllCategories();

        return ResponseEntity.ok(new ResponseObject(
                localizationUtils.getMessage("category.get.success"),
                HttpStatus.OK,
                categories.stream()
                        .map(CategoryResponse::fromCategory)
                        .toList()
        ));
    }


    // Cong khai: xem chi tiet 1 danh muc theo ID
    @GetMapping("/public/get/{id}")
    public ResponseEntity<ResponseObject> getCategoryById(@PathVariable Long id) {
        // Goi getCategoryById() o CategoryServiceImpl.java (dong 51)
        Category category = categoryService.getCategoryById(id);
        return ResponseEntity.ok(new ResponseObject(
                localizationUtils.getMessage("category.getbyId.success"),
                HttpStatus.OK,
                CategoryResponse.fromCategory(category)
        ));
    }

    // Admin sua ten hoac bat/tat danh muc (can quyen CATEGORY_MANAGE)
    @PreAuthorize("hasAuthority('CATEGORY_MANAGE')")
    @PatchMapping("/admin/update/{id}")
    public ResponseEntity<ResponseObject> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryDTO categoryDTO
    ) {
        // Goi updateCategory() o CategoryServiceImpl.java (dong 91)
        Category category = categoryService.updateCategory(id, categoryDTO);
        return ResponseEntity.ok(new ResponseObject(
                localizationUtils.getMessage("category.update.success"),
                HttpStatus.OK,
                CategoryResponse.fromCategory(category)
        ));
    }

    // Admin xoa mem danh muc (can quyen CATEGORY_MANAGE)
    @PreAuthorize("hasAuthority('CATEGORY_MANAGE')")
    @DeleteMapping("/admin/delete/{id}")
    public ResponseEntity<ResponseObject> deleteCategory(@PathVariable Long id) {
        // Goi deleteCategory() o CategoryServiceImpl.java (dong 143)
        categoryService.deleteCategory(id);
        return ResponseEntity.ok(new ResponseObject(
                localizationUtils.getMessage("category.delete.success"),
                HttpStatus.OK,
                null
        ));
    }
}