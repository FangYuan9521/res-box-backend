package interaction.service;

import dto.MessageDTO;
import interaction.vo.MessageVO;

import java.util.List;

public interface MessageService {
    List<MessageVO> getMessageList(String userId);

    List<MessageVO> getUnreadMessageList(String userId);

    void readMessage(String userId, String messageId);

    void readAllMessage(String userId);

    void sendMessage(MessageDTO messageDTO);
}
