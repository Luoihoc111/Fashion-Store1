package com.project.fashionstore.services.impl;

import com.project.fashionstore.dtos.CategoryDTO;
import com.project.fashionstore.entity.Category;
import com.project.fashionstore.exceptions.AppException;
import com.project.fashionstore.enums.ErrorCode;
import com.project.fashionstore.repositories.CategoryRepository;
import com.project.fashionstore.services.CategoryService;
import com.project.fashionstore.utils.LocalizationUtils;
import com.project.fashionstore.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final LocalizationUtils localizationUtils;

    @Override
    @Transactional
    // Admin tao danh muc san pham moi (kiem tra khong duoc trung ten dang active)
    public Category createCategory(CategoryDTO categoryDTO) {
        String name = categoryDTO.getName().trim();

        if (categoryRepository.existsByNameAndActiveTrue(name)) {
            throw new AppException(ErrorCode.CATEGORY_DUPLICATE,localizationUtils.getMessage( "category.error.duplicate", name));
        }

        Category category = Category.builder()
                .name(name)
                .active(true)
                .build();

        try {
            return categoryRepository.save(category);
        } catch (Exception e) {
            throw new AppException(ErrorCode.DATABASE_ERROR, localizationUtils.getMessage("category.error.create_failed"));
        }
    }

    @Override
    // Tim danh muc theo ID, khong thay thi bao CATEGORY_NOT_FOUND
    public Category getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new AppException(
                        ErrorCode.CATEGORY_NOT_FOUND,
                        localizationUtils.getMessage("category.error.not_found")
                ));
    }

    @Override
    // Lay tat ca danh muc dang hoat dong (active = true)
    public List<Category> getAllCategories() {
        return categoryRepository.findByActiveTrue();
    }

    @Override
    // Tim kiem & phan trang danh muc: Admin xem duoc ca danh muc an, User chi xem danh muc active
    public Page<Category> getCategories(String keyword, String active, Pageable pageable) {
        String trimmedKeyword = (keyword != null) ? keyword.trim() : null;
        String searchKeyword = (trimmedKeyword == null || trimmedKeyword.isEmpty()) ? "ALL" : trimmedKeyword;

        // Kiem tra nguoi goi co phai Admin khong (goi SecurityUtils.isAdmin() o utils/SecurityUtils.java dong 9)
        boolean isAdmin = SecurityUtils.isAdmin();

        if (isAdmin) {
            Boolean activeParam = null;
            if (active != null && !active.isEmpty() && !"ALL".equalsIgnoreCase(active)) {
                activeParam = Boolean.valueOf(active);
            }

            return categoryRepository.findByKeywordCustomAdmin(searchKeyword, activeParam, pageable);
        } else {
            if ("ALL".equals(searchKeyword)) {
                return categoryRepository.findByActiveTrue(pageable);
            }
            return categoryRepository.findByKeywordCustomUser(searchKeyword, pageable);
        }
    }

    @Override
    @Transactional
    // Admin cap nhat ten hoac bat/tat trang thai danh muc (neu dang co SP active thi khong cho tat)
    public Category updateCategory(Long id, CategoryDTO categoryDTO) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new AppException(
                        ErrorCode.CATEGORY_NOT_FOUND,
                        localizationUtils.getMessage("category.error.not_found")
                ));

        if (categoryDTO.getName() != null) {
            String newName = categoryDTO.getName().trim();

            if (!category.getName().equalsIgnoreCase(newName) &&
                    categoryRepository.existsByNameAndIdNotAndActiveTrue(newName, id)) {
                throw new AppException(ErrorCode.CATEGORY_DUPLICATE, localizationUtils.getMessage("category.error.duplicate", newName));
            }

            category.setName(newName);
        }

        if (categoryDTO.getActive() != null) {
            if (Boolean.FALSE.equals(categoryDTO.getActive())) {
                if (categoryRepository.existsActiveProductsByCategoryId(id)) {
                    throw new AppException(
                            ErrorCode.CATEGORY_HAS_PRODUCTS,
                            localizationUtils.getMessage("category.error.has_products_deactivate")
                    );
                }
                category.setActive(false);
                category.setUpdatedAt(LocalDateTime.now());
            } else {
                if (Boolean.FALSE.equals(category.getActive())) {
                    if (categoryRepository.existsByNameAndIdNotAndActiveTrue(category.getName(), id)) {
                        throw new AppException(
                                ErrorCode.CATEGORY_DUPLICATE,
                                localizationUtils.getMessage("category.error.duplicate_activate")
                        );
                    }
                }
                category.setActive(true);
                category.setUpdatedAt(null);
            }
        }

        try {
            return categoryRepository.save(category);
        } catch (Exception e) {
            throw new AppException(ErrorCode.DATABASE_ERROR, localizationUtils.getMessage("category.error.update_failed"));
        }
    }

    // Xoa mem danh muc: khong cho xoa neu van con san pham dang hoat dong ben trong
    @Override
    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new AppException(
                        ErrorCode.CATEGORY_NOT_FOUND,
                        localizationUtils.getMessage("category.error.not_found")
                ));

        if (categoryRepository.existsActiveProductsByCategoryId(id)) {
            throw new AppException(
                    ErrorCode.CATEGORY_HAS_PRODUCTS,
                    localizationUtils.getMessage("category.error.has_products_delete")
            );
        }

        category.setActive(false);
        category.setUpdatedAt(LocalDateTime.now());

        try {
            categoryRepository.save(category);
        } catch (Exception e) {
            throw new AppException(ErrorCode.DATABASE_ERROR, localizationUtils.getMessage("category.error.delete_failed"));
        }
    }
}