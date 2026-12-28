package com.resbox.api.resource.service;

import com.resbox.api.resource.dto.CategoryDTO;

import java.util.List;

public interface CategoryService {
    void addCategory(String title);

    void deleteCategory(String categoryId);

    List<CategoryDTO> listCategory();

    void updateCategory(String categoryId, String title);
}
