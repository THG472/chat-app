package com.chat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.chat.entity.Message;
import com.chat.entity.Session;

import java.util.List;

public interface MessageService extends IService<Message> {
    void saveMessage(Message message);
    List<Message> getChatHistory(Long userId, Long targetId);
    List<Message> getGroupChatHistory(Long groupId);
    List<Message> getChatHistoryPage(Long userId, Long targetId, int page, int size);
    List<Message> getGroupChatHistoryPage(Long groupId, int page, int size);
    void markAsRead(Long userId, Long targetId);
    void updateSession(Long userId, Long targetId, String lastMessage);
    List<Session> getSessions(Long userId);
    int getUnreadCount(Long userId);
    java.util.List<Long> getUnreadSenders(Long userId);
    boolean recallMessage(Long msgId, Long userId);
    List<Message> searchMessages(String keyword, Long userId, int limit);
}
