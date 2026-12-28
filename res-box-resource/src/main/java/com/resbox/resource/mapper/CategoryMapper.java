package com.resbox.resource.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.resbox.resource.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {
    @Update("update category set status = if(status = 1, 0, 1) where id = #{categoryId}")
    void changeStatus(String categoryId);

    @Update("update category set category_name = #{title} where id = #{categoryId}")
    void updateCategory(String categoryId, String title);
}
