package com.resboxinteraction.impl;


import com.resboxinteraction.entity.Message;
import com.resboxinteraction.mapper.MessageMapper;
import dto.MessageDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import interaction.service.MessageService;
import interaction.vo.MessageVO;


import java.util.List;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {
    private final MessageMapper messageMapper;

    @Override
    public List<MessageVO> getMessageList(String userId) {
        return messageMapper.getMessageListByUserId(userId);
    }

    @Override
    public List<MessageVO> getUnreadMessageList(String userId) {
        return messageMapper.getUnreadMessageListByUserId(userId);
    }

    @Override
    public void readMessage(String userId, String messageId) {
        messageMapper.readMessage(userId, messageId);
    }

    @Override
    public void readAllMessage(String userId) {
        messageMapper.readAllMessage(userId);
    }

    @Override
    public void sendMessage(MessageDTO messageDTO) {
        Message message = new Message();
        message.setUserId(messageDTO.getUserId());
        message.setContent(messageDTO.getContent());

        messageMapper.insert(message);

        if(messageDTO.getType() == 1){
            message = new Message();
            message.setContent("您的昵称包含敏感词，已重置");
            message.setUserId(messageDTO.getTargetId());
            messageMapper.insert(message);
        }
    }
}
