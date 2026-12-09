package com.project.fashionstore.services;

import com.project.fashionstore.dtos.CategoryDTO;
import com.project.fashionstore.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CategoryService {

    Category createCategory(CategoryDTO categoryDTO);

    Category getCategoryById(Long id);

    Page<Category> getCategories(String keyword, String active, Pageable pageable);

    Category updateCategory(Long id, CategoryDTO categoryDTO);

    void deleteCategory(Long id);

    List<Category> getAllCategories();
}
