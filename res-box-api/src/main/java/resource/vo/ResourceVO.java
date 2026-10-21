package resource.vo;


import interaction.vo.CommentVO;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ResourceVO {
    private String id;
    private String title;
    private String categoryId;
    private String categoryName;
    private String avatar;
    private LocalDateTime createAt;
    private LocalDateTime updateAt;
    private Integer status;
    private Integer star;
    private Integer pageView;
    private List<ResourceInfoVO> infoList;
    private List<CommentVO> commentList;
}
