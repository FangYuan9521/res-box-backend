package com.resbox.resource.impl;

import com.resbox.resource.dict.CategoryDict;
import com.resbox.resource.entity.Category;
import com.resbox.resource.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.resbox.api.resource.dto.CategoryDTO;
import com.resbox.api.resource.service.CategoryService;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {
    private final CategoryMapper categoryMapper;
    private final CategoryDict categoryDict;

    @Override
    public void addCategory(String title) {
        Category category = new Category();
        category.setCategoryName(title);
        categoryMapper.insert(category);
        // 写穿本地字典 + 版本号 +1，其他实例按版本号重载
        categoryDict.put(category);
        categoryDict.markChanged();
    }

    @Override
    public void deleteCategory(String categoryId) {
        // 实际是 status 取反，禁用后名称仍保留在字典里，历史资源照常回填
        categoryMapper.changeStatus(categoryId);
        syncOne(categoryId);
    }

    @Override
    public List<CategoryDTO> listCategory() {
        List<Category> rows = categoryMapper.selectList(null);
        // 本次查询就是最新快照，顺带重置字典，不产生额外查询
        categoryDict.reset(rows);
        return rows.stream().map(e -> {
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
        syncOne(categoryId);
    }

    /** 以库为准回读一次，保证字典里的名称/状态与库一致 */
    private void syncOne(String categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null) {
            return;
        }
        categoryDict.put(category);
        categoryDict.markChanged();
    }
}
