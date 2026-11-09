package interaction.service;

import interaction.vo.HistoryVO;
import result.PageResult;

public interface HistoryService {
    PageResult<HistoryVO> pageHistory(String userId, Integer pageSize, Integer pageNum);

    void addHistory(String userId, String resId);

    void addView(String ip,String resId);
}
