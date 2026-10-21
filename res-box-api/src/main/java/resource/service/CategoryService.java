package resource.service;

import resource.dto.CategoryDTO;

import java.util.List;

public interface CategoryService {
    void addCategory(String title);

    void deleteCategory(String categoryId);

    List<CategoryDTO> listCategory();
}
