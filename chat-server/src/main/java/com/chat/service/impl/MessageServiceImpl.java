package com.chat.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chat.entity.Message;
import com.chat.entity.Session;
import com.chat.mapper.MessageMapper;
import com.chat.mapper.SessionMapper;
import com.chat.service.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements MessageService {

    @Autowired
    private SessionMapper sessionMapper;

    @Override
    @Transactional
    public void saveMessage(Message message) {
        this.save(message);
    }

    @Override
    public List<Message> getChatHistory(Long userId, Long targetId) {
        return this.baseMapper.selectChatHistory(userId, targetId);
    }

    @Override
    public List<Message> getGroupChatHistory(Long groupId) {
        return this.baseMapper.selectGroupChatHistory(groupId);
    }

    @Override
    public List<Message> getChatHistoryPage(Long userId, Long targetId, int page, int size) {
        return this.baseMapper.selectChatHistoryPage(userId, targetId, size, page * size);
    }

    @Override
    public List<Message> getGroupChatHistoryPage(Long groupId, int page, int size) {
        return this.baseMapper.selectGroupChatHistoryPage(groupId, size, page * size);
    }

    @Override
    @Transactional
    public void markAsRead(Long userId, Long targetId) {
        this.baseMapper.markAsRead(userId, targetId);
        sessionMapper.clearUnread(userId, targetId);
    }

    @Override
    @Transactional
    public void updateSession(Long userId, Long targetId, String lastMessage) {
        // 更新当前用户与target的会话
        Session session = sessionMapper.selectByUserAndTarget(userId, targetId);
        if (session == null) {
            session = new Session();
            session.setUserId(userId);
            session.setTargetId(targetId);
            session.setLastMessage(lastMessage);
            session.setLastMessageTime(LocalDateTime.now());
            session.setUnreadCount(0);
            session.setIsTop(0);
            sessionMapper.insert(session);
        } else {
            session.setLastMessage(lastMessage);
            session.setLastMessageTime(LocalDateTime.now());
            sessionMapper.updateById(session);
        }

        // 同时更新target与当前用户的会话
        Session targetSession = sessionMapper.selectByUserAndTarget(targetId, userId);
        if (targetSession == null) {
            targetSession = new Session();
            targetSession.setUserId(targetId);
            targetSession.setTargetId(userId);
            targetSession.setLastMessage(lastMessage);
            targetSession.setLastMessageTime(LocalDateTime.now());
            targetSession.setUnreadCount(1);
            targetSession.setIsTop(0);
            sessionMapper.insert(targetSession);
        } else {
            targetSession.setLastMessage(lastMessage);
            targetSession.setLastMessageTime(LocalDateTime.now());
            targetSession.setUnreadCount(targetSession.getUnreadCount() + 1);
            sessionMapper.updateById(targetSession);
        }
    }

    @Override
    public List<Session> getSessions(Long userId) {
        return sessionMapper.selectSessionsByUserId(userId);
    }

    @Override
    public boolean recallMessage(Long msgId, Long userId) {
        return this.baseMapper.recallMessage(msgId, userId) > 0;
    }

    @Override
    public int getUnreadCount(Long userId) {
        return this.baseMapper.countUnread(userId);
    }

    @Override
    public java.util.List<Long> getUnreadSenders(Long userId) {
        return this.baseMapper.selectUnreadSenders(userId);
    }

    @Override
    public List<Message> searchMessages(String keyword, Long userId, int limit) {
        return this.baseMapper.searchMessages(keyword, userId, limit);
    }
}
