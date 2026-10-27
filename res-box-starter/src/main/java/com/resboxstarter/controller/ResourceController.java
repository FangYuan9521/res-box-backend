package com.resboxstarter.controller;

import com.resboxcommon.face.NeedAdmin;
import org.springframework.transaction.annotation.Transactional;
import resource.dto.ResourceDTO;
import resource.service.CategoryService;
import result.Result;


import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import resource.service.ResourceService;
import resource.vo.ResourceVO;

import java.util.List;


@RestController
@RequiredArgsConstructor
@RequestMapping("/api/resource")
public class ResourceController {
    private final ResourceService resourceService;
    private final CategoryService categoryService;

    @GetMapping("/list/id")
    public Result<?> listById(@RequestParam List<String> resIds){
        return Result.success(resourceService.listByIds(resIds));
    }

    /**
     * 分页获取资源列表
     * @param pageSize
     * @param pageNum
     * @param input
     * @param categoryId
     * @param sortType
     * @return result.PageResult<ResourceVO>
     */
    @GetMapping("/list")
    public Result<?> list(
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) String input,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false, defaultValue = "0") Integer sortType
    ){
        return Result.success(resourceService.list(pageSize, pageNum, input, categoryId, sortType));
    }

    /**
     * 获取资源详情
     * @param resId
     * @return ResourceVO
     */
    @GetMapping("/get")
    public Result<ResourceVO> get(@RequestParam String resId){
        return Result.success(resourceService.getById(resId));
    }

    @PostMapping("/add")
    @NeedAdmin
    @Transactional
    public Result<?> add(@ModelAttribute ResourceDTO resourceDTO){
        resourceService.addResource(resourceDTO);
        return Result.success();
    }

    @GetMapping("/category/list")
    public Result<?> listCategory(){
        return Result.success(categoryService.listCategory());
    }

    @PostMapping("/category/add")
    @NeedAdmin
    public Result<?> addCategory(@RequestParam String title){
        categoryService.addCategory(title);
        return Result.success();
    }

    @DeleteMapping("/category/delete")
    @NeedAdmin
    public Result<?> deleteCategory(@RequestParam String categoryId){
        categoryService.deleteCategory(categoryId);
        return Result.success();
    }

    @PostMapping("/category/update")
    @NeedAdmin
    public Result<?> updateCategory(@RequestParam String categoryId, @RequestParam String title){
        categoryService.updateCategory(categoryId, title);
        return Result.success();
    }

    @PostMapping("/change/status")
    @NeedAdmin
    public Result<?> changeStatus(@RequestParam String resId){
        resourceService.changeStatus(resId);
        return Result.success();
    }

    @PostMapping("/update")
    @NeedAdmin
    public Result<?> update(@ModelAttribute ResourceDTO resourceDTO){
        resourceService.updateResource(resourceDTO);
        return Result.success();
    }

    @GetMapping("/list/admin")
    @NeedAdmin
    public Result<?> listAdmin(
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) String input,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false, defaultValue = "0") Integer sortType
    ){
        return Result.success(resourceService.listAdmin(pageSize, pageNum, input, categoryId, sortType));
    }


}
