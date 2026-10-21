package com.resboxstarter.controller;

import com.resboxcommon.face.NeedAdmin;
import org.springframework.transaction.annotation.Transactional;
import resource.dto.ResourceDTO;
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


}
