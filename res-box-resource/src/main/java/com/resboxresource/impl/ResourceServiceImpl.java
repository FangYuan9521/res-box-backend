package com.resboxresource.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.resboxcommon.exception.BusinessException;
import com.resboxcommon.utils.OssUtil;
import com.resboxcommon.utils.RedisUtil;
import com.resboxresource.entity.Category;
import com.resboxresource.entity.ResourceInfo;
import com.resboxresource.mapper.CategoryMapper;
import com.resboxresource.mapper.ResourceInfoMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import resource.dto.ResourceDTO;
import resource.dto.ResourceInfoDTO;
import resource.service.ResourceService;

import com.resboxresource.entity.Resource;
import lombok.RequiredArgsConstructor;

import com.resboxresource.mapper.ResourceMapper;
import org.springframework.stereotype.Service;
import resource.vo.ResourceInfoVO;
import resource.vo.ResourceVO;
import result.PageResult;


import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.resboxcommon.constant.RedisConstant.RESOURCE_INFO_KEY;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResourceServiceImpl implements ResourceService {
    private final ResourceMapper resourceMapper;
    private final ResourceInfoMapper resourceInfoMapper;
    private final CategoryMapper categoryMapper;

    private final OssUtil ossUtil;

    private ResourceVO resourceToVO(Resource entity) {
        ResourceVO vo = new ResourceVO();
        vo.setId(entity.getId());
        vo.setTitle(entity.getTitle());
        vo.setCategoryId(entity.getCategoryId());
        vo.setAvatar(entity.getAvatar());
        vo.setCreateAt(entity.getCreateAt());
        vo.setUpdateAt(entity.getUpdateAt());
        vo.setStatus(entity.getStatus());
        vo.setStar(entity.getStar());
        vo.setPageView(entity.getPageView());
        try {
            // 只做本地签名，不 headObject：列表 N 条不再产生 N 次 OSS 网络往返
            vo.setAvatar(ossUtil.presign(entity.getAvatar()));
        } catch (Exception ex) {
            log.error("生成图片签名失败:{}", ex.getMessage());
            vo.setAvatar(null);
        }
        return vo;
    }

    private Resource voToResource(ResourceVO vo) {
        Resource entity = new Resource();
        entity.setId(vo.getId());
        entity.setTitle(vo.getTitle());
        entity.setCategoryId(vo.getCategoryId());
        entity.setAvatar(vo.getAvatar());
        entity.setCreateAt(vo.getCreateAt());
        entity.setUpdateAt(vo.getUpdateAt());
        entity.setStatus(vo.getStatus());
        entity.setStar(vo.getStar());
        entity.setPageView(vo.getPageView());

        return entity;
    }

    private Resource dtoToResource(ResourceDTO dto) {
        Resource entity = new Resource();
        entity.setId(dto.getId());
        entity.setTitle(dto.getTitle());
        entity.setCategoryId(dto.getCategoryId());

        return entity;
    }

    private ResourceInfo dtoToResourceInfo(ResourceInfoDTO vo) {
        ResourceInfo entity = new ResourceInfo();
        entity.setId(vo.getId());
        entity.setContent(vo.getContent());
        entity.setType(vo.getType());
        entity.setLevel(vo.getLevel());
        return entity;
    }

    private ResourceInfoVO resourceInfoToVO(ResourceInfo entity) {
        ResourceInfoVO vo = new ResourceInfoVO();
        vo.setId(entity.getId());
        vo.setResId(entity.getResId());
        vo.setContent(entity.getContent());
        vo.setType(entity.getType());
        vo.setLevel(entity.getLevel());

        if (entity.getType() == 1) {
            try{
                vo.setContent(ossUtil.generatePresignedUrl(entity.getContent()));
            } catch (Exception ex) {
                log.error("获取文件失败:{}", ex.getMessage());
                vo.setContent(null);
            }
        }

        return vo;
    }

    @Override
    public PageResult<ResourceVO> list(Integer pageSize, Integer pageNum, String input, String categoryId, Integer sortType) {
        Page<Resource> page = new Page<>(pageNum, pageSize);
        IPage<Resource> resourceVOList = resourceMapper.list(page, input, categoryId, sortType);
        List<ResourceVO> list = resourceVOList.getRecords().stream().map(this::resourceToVO).toList();
        return new PageResult<>(list, resourceVOList.getTotal(), resourceVOList.getCurrent(), resourceVOList.getSize(), resourceVOList.getPages());
    }

    @Override
    public ResourceVO getById(String resId) {
        // 1. 参数校验
        if(resId == null || resId.isEmpty()){
            return null;
        }
        // 2. 从缓存中获取资源信息
        ResourceVO resource = RedisUtil.getCacheString(RESOURCE_INFO_KEY,resId,ResourceVO.class,resourceMapper::selectByIdVO);
        if(resource == null){
            throw new BusinessException("资源不存在或已下架");
        }

        // 3. 获取封面临时url
        try {
            resource.setAvatar(ossUtil.generatePresignedUrl(resource.getAvatar()));
        } catch (RuntimeException e) {
            log.warn("获取图片失败:{}", e.getMessage());
        }

        // 4. 获取资源信息
        List<ResourceInfoVO> infoList = resource.getInfoList();
        if(infoList == null){
            return resource;
        }

        // 5. 获取资源图片临时url
        for(ResourceInfoVO info : infoList){
            if(info.getType() == 1){
                try{
                    info.setContent(ossUtil.generatePresignedUrl(info.getContent()));
                } catch (RuntimeException e) {
                    log.warn("获取文件失败:{}", e.getMessage());
                }
            }
        }
        resource.setInfoList(infoList);

        return resource;
    }



    @Override
    @Transactional
    public void addResource(ResourceDTO resourceDTO) {
        if(resourceDTO == null) {
            throw new BusinessException("参数错误");
        }

        List<ResourceInfoDTO> infoList = resourceDTO.getInfoList();

        if(infoList == null || infoList.isEmpty()){
            throw new BusinessException("参数错误");
        }


        Resource entity = dtoToResource(resourceDTO);

        if(resourceDTO.getAvatar() != null && !resourceDTO.getAvatar().isEmpty() && resourceDTO.getAvatar().getSize() > 0){
            try {
                String avatar = ossUtil.uploadFile(resourceDTO.getAvatar());
                entity.setAvatar(avatar);
            } catch (IOException e) {
                throw new BusinessException("上传图片失败");
            }
        }

        resourceMapper.insert(entity);

        String resId = entity.getId();

        List<ResourceInfo> list = infoList.stream().map(e ->{
            ResourceInfo resourceInfo = dtoToResourceInfo(e);
            if(e.getType() == 1 && e.getFile() != null && !e.getFile().isEmpty()){
                try {
                    String file = ossUtil.uploadFile(e.getFile());
                    resourceInfo.setContent(file);
                } catch (IOException ex) {
                    throw new BusinessException("上传文件失败");
                }
            }
            resourceInfo.setResId(resId);
            return resourceInfo;
        }).toList();

        if(!list.isEmpty()){
            resourceInfoMapper.insert(list);
        }
    }

    @Override
    public List<ResourceVO> listByIds(List<String> resIds) {
        if(resIds == null || resIds.isEmpty()){
            throw new BusinessException("参数错误");
        }
        List<Resource> resourceVOs = resourceMapper.listByIds(resIds);

        return resourceVOs.stream().map(this::resourceToVO).toList();
    }

    @Override
    public void banResource(String targetId) {
        Resource resource = resourceMapper.selectById(targetId);
        if(resource == null){
            throw new BusinessException("资源不存在");
        }
        resource.setStatus(0);
        resourceMapper.updateById(resource);
    }

    @Override
    public void addView(String resId) {
        resourceMapper.addView(resId);
    }

    @Override
    public void addStar(String resId) {
        resourceMapper.addStar(resId);
    }

    @Override
    public void deductStar(String resId) {
        resourceMapper.deductStar(resId);
    }

    @Override
    public void changeStatus(String resId) {
        resourceMapper.changeStatus(resId);
    }

    @Override
    @Transactional
    public void updateResource(ResourceDTO resourceDTO) {
        if(resourceDTO == null) {
            throw new BusinessException("参数错误");
        }

        List<ResourceInfoDTO> infoList = resourceDTO.getInfoList();

        if(infoList == null || infoList.isEmpty()){
            throw new BusinessException("参数错误");
        }

        Resource entity = dtoToResource(resourceDTO);

        if(resourceDTO.getAvatar() != null && !resourceDTO.getAvatar().isEmpty() && resourceDTO.getAvatar().getSize() > 0){
            try {
                String avatar = ossUtil.uploadFile(resourceDTO.getAvatar());
                entity.setAvatar(avatar);
            } catch (IOException e) {
                throw new BusinessException("上传图片失败");
            }
        }

        String resId = entity.getId();

        Set<String> infoIds = resourceInfoMapper.selectIdByResId(resId);
        List<ResourceInfo> insertList = new ArrayList<>();
        List<ResourceInfo> updateList = new ArrayList<>();
        Set<String> deleteList = new HashSet<>(infoIds);

        for(ResourceInfoDTO info : infoList){
            if(info.getId() != null && infoIds.contains(info.getId())){
                deleteList.remove(info.getId());

                if(info.getType() != 1){
                    ResourceInfo resourceInfo = dtoToResourceInfo(info);
                    resourceInfo.setResId(resId);

                    updateList.add(resourceInfo);
                }else if(info.getFile() != null && !info.getFile().isEmpty() && info.getFile().getSize() > 0){
                    ResourceInfo resourceInfo = dtoToResourceInfo(info);
                    resourceInfo.setResId(resId);

                    try {
                        resourceInfo.setContent(ossUtil.uploadFile(info.getFile()));
                    } catch (IOException e) {
                        throw new BusinessException("上传文件失败");
                    }

                    updateList.add(resourceInfo);
                }
            }else{
                ResourceInfo resourceInfo = dtoToResourceInfo(info);
                resourceInfo.setResId(resId);

                if(info.getFile() != null && !info.getFile().isEmpty() && info.getFile().getSize() > 0){
                    try {
                        resourceInfo.setContent(ossUtil.uploadFile(info.getFile()));
                    } catch (IOException e) {
                        throw new BusinessException("上传文件失败");
                    }
                }

                insertList.add(resourceInfo);
            }
        }

        // 三批都可能是空集合，MyBatis-Plus 批量方法不接受空参数
        if(!insertList.isEmpty()){
            resourceInfoMapper.insert(insertList);
        }
        if(!updateList.isEmpty()){
            resourceInfoMapper.updateById(updateList);
        }
        if(!deleteList.isEmpty()){
            resourceInfoMapper.deleteByIds(deleteList);
        }

        resourceMapper.updateById(entity);
    }

    @Override
    public PageResult<ResourceVO> listAdmin(Integer pageSize, Integer pageNum, String input, String categoryId, Integer sortType) {
        Page<Resource> page = new Page<>(pageNum, pageSize);
        IPage<Resource> resourceVOList = resourceMapper.listAdmin(page, input, categoryId, sortType);
        List<ResourceVO> list = resourceVOList.getRecords().stream().map(this::resourceToVO).toList();
        return new PageResult<>(list, resourceVOList.getTotal(), resourceVOList.getCurrent(), resourceVOList.getSize(), resourceVOList.getPages());
    }
}
