package interaction.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentVO {
    private String id;
    private String userId;
    private String userNickname;
    private String resId;
    private String content;
    private LocalDateTime createAt;
    // 0删除，1正常
    private Integer status;
}
