package com.resbox.api.resource.dto;


import com.resbox.api.interaction.vo.CommentVO;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import com.resbox.api.resource.vo.ResourceInfoVO;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ResourceDTO {
    private String id;
    private String title;
    private String categoryId;
    private MultipartFile avatar;
    private List<ResourceInfoDTO> infoList;
}
