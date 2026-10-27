package com.resboxresource.impl;

import com.resboxresource.entity.Category;
import com.resboxresource.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import resource.dto.CategoryDTO;
import resource.service.CategoryService;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {
    private final CategoryMapper categoryMapper;
    @Override
    public void addCategory(String title) {
        Category category = new Category();
        category.setCategoryName(title);
        categoryMapper.insert(category);
    }

    @Override
    public void deleteCategory(String categoryId) {
        categoryMapper.changeStatus(categoryId);
    }

    @Override
    public List<CategoryDTO> listCategory() {
        return categoryMapper.selectList(null).stream().map(e -> {
            CategoryDTO categoryDTO = new CategoryDTO();
            categoryDTO.setId(e.getId());
            categoryDTO.setCategoryName(e.getCategoryName());
            categoryDTO.setCreateAt(e.getCreateAt());
            categoryDTO.setStatus(e.getStatus());
            return categoryDTO;
        }).toList();
    }

    @Override
    public void updateCategory(String categoryId, String title) {
        categoryMapper.updateCategory(categoryId, title);
    }


}
