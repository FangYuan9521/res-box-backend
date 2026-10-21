package com.resboxresource.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.resboxcommon.exception.BusinessException;
import com.resboxcommon.utils.OssUtil;
import com.resboxresource.entity.ResourceInfo;
import com.resboxresource.mapper.CategoryMapper;
import com.resboxresource.mapper.ResourceInfoMapper;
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
import java.util.List;

@Service
@RequiredArgsConstructor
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
        entity.setTitle(dto.getTitle());
        entity.setCategoryId(dto.getCategoryId());

        return entity;
    }

    private ResourceInfo dtoToResourceInfo(ResourceInfoDTO vo) {
        ResourceInfo entity = new ResourceInfo();
        entity.setContent(vo.getContent());
        entity.setType(vo.getType());
        entity.setLevel(vo.getLevel());
        return entity;
    }

    private ResourceInfoVO resourceInfoToVO(ResourceInfo entity) {
        ResourceInfoVO vo = new ResourceInfoVO();
        vo.setContent(entity.getContent());
        vo.setType(entity.getType());
        vo.setLevel(entity.getLevel());
        return vo;
    }

    @Override
    public PageResult<ResourceVO> list(Integer pageSize, Integer pageNum, String input, String categoryId, Integer sortType) {
        Page<Resource> page = new Page<>(pageNum, pageSize);
        IPage<Resource> resourceVOList = resourceMapper.list(page, input, categoryId, sortType);
        List<ResourceVO> list = resourceVOList.getRecords().stream().map(e->{
            ResourceVO resourceVO = resourceToVO(e);
            String url = ossUtil.generatePresignedUrl(resourceVO.getAvatar());
            resourceVO.setAvatar(url);
            return resourceVO;
        }).toList();
        return new PageResult<>(list, resourceVOList.getTotal(), resourceVOList.getCurrent(), resourceVOList.getSize(), resourceVOList.getPages());
    }

    @Override
    public ResourceVO getById(String resId) {
        Resource resource = resourceMapper.selectById(resId);

        if(resource == null){
            throw new BusinessException("资源不存在");
        }
        ResourceVO resourceVO = resourceToVO(resource);
        resourceVO.setAvatar(ossUtil.generatePresignedUrl(resource.getAvatar()));

        String categoryName = categoryMapper.selectById(resource.getCategoryId()).getCategoryName();
        resourceVO.setCategoryName(categoryName);

        List<ResourceInfo> resourceInfos = resourceInfoMapper.selectByResId(resId);

        List<ResourceInfoVO> list = resourceInfos.stream().map(e -> {
            ResourceInfoVO resourceInfoVO = resourceInfoToVO(e);
            if (e.getType() == 1) {
                resourceInfoVO.setContent(ossUtil.generatePresignedUrl(e.getContent()));
            }
            return resourceInfoVO;
        }).toList();

        resourceVO.setInfoList(list);
        return resourceVO;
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
        try {
            String avatar = ossUtil.uploadFile(resourceDTO.getAvatar());
            entity.setAvatar(avatar);
        } catch (IOException e) {
            throw new BusinessException("上传图片失败");
        }

        resourceMapper.insert(entity);

        String resId = entity.getId();

        List<ResourceInfo> list = infoList.stream().map(e ->{
            ResourceInfo resourceInfo = dtoToResourceInfo(e);
            if(e.getType() == 1){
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

        resourceInfoMapper.insert(list);
    }

    @Override
    public List<ResourceVO> listByIds(List<String> resIds) {
        if(resIds == null || resIds.size() == 0){
            throw new BusinessException("参数错误");
        }
        List<Resource> resourceVOS = resourceMapper.listByIds(resIds);
        List<ResourceVO> list = resourceVOS.stream().map(e -> {
            ResourceVO resourceVO = resourceToVO(e);
            e.setAvatar(ossUtil.generatePresignedUrl(e.getAvatar()));
            return resourceVO;
        }).toList();

        return list;
    }

    @Override
    public void banResource(String targetId) {
        Resource resource = resourceMapper.selectById(targetId);
        resource.setStatus(0);
        resourceMapper.updateById(resource);
    }
}
