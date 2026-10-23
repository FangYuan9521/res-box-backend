package interaction.service;

import interaction.vo.CollectVO;
import result.PageResult;

public interface CollectService {
    PageResult<CollectVO> pageCollect(String userId, Integer pageSize, Integer pageNum);

    void addCollect(String userId, String resId);

    Boolean isCollect(String userId, String resId);
}
