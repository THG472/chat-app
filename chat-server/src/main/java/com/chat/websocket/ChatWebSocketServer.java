package com.chat.websocket;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.chat.entity.Message;
import com.chat.entity.User;
import com.chat.service.ChatGroupService;
import com.chat.service.MessageService;
import com.chat.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@ServerEndpoint("/ws/chat/{userId}")
public class ChatWebSocketServer {

    private static UserService userService;
    private static MessageService messageService;
    private static ChatGroupService chatGroupService;

    /** 在线用户: userId -> session */
    private static final Map<Long, Session> ONLINE_USERS = new ConcurrentHashMap<>();

    @Autowired
    public void setUserService(UserService userService) {
        ChatWebSocketServer.userService = userService;
    }

    @Autowired
    public void setMessageService(MessageService messageService) {
        ChatWebSocketServer.messageService = messageService;
    }

    @Autowired
    public void setChatGroupService(ChatGroupService chatGroupService) {
        ChatWebSocketServer.chatGroupService = chatGroupService;
    }

    @OnOpen
    public void onOpen(Session session, @PathParam("userId") Long userId) {
        ONLINE_USERS.put(userId, session);
        // 更新用户在线状态
        userService.updateOnlineStatus(userId, 1);
        log.info("用户 {} 上线，当前在线人数: {}", userId, ONLINE_USERS.size());

        // 广播在线状态变更
        broadcastOnlineStatus(userId, 1);
    }

    @OnClose
    public void onClose(@PathParam("userId") Long userId) {
        ONLINE_USERS.remove(userId);
        // 更新用户离线状态
        userService.updateOnlineStatus(userId, 0);
        log.info("用户 {} 下线，当前在线人数: {}", userId, ONLINE_USERS.size());

        // 广播在线状态变更
        broadcastOnlineStatus(userId, 0);
    }

    @OnMessage
    public void onMessage(String messageStr, Session session, @PathParam("userId") Long userId) {
        log.info("收到来自用户 {} 的消息: {}", userId, messageStr);
        try {
            JSONObject json = JSONUtil.parseObj(messageStr);
            String type = json.getStr("type", "message");

            if ("heartbeat".equals(type)) {
                // 心跳检测
                sendMessage(session, "{\"type\":\"heartbeat\",\"msg\":\"pong\"}");
            } else if ("message".equals(type)) {
                handleChatMessage(json, userId);
            } else if ("typing".equals(type)) {
                // 正在输入状态转发
                Long receiverId = json.getLong("receiverId");
                JSONObject typingMsg = new JSONObject();
                typingMsg.set("type", "typing");
                typingMsg.set("senderId", userId);
                sendToUser(receiverId, typingMsg.toString());
            }
        } catch (Exception e) {
            log.error("处理消息异常", e);
            sendMessage(session, "{\"type\":\"error\",\"msg\":\"消息处理失败\"}");
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        log.error("WebSocket 连接错误", error);
    }

    /**
     * 处理聊天消息（支持私聊和群聊）
     */
    private void handleChatMessage(JSONObject json, Long senderId) {
        Long receiverId = json.getLong("receiverId");
        Long groupId = json.getLong("groupId");
        String content = json.getStr("content", "");
        String messageType = json.getStr("messageType", "text");
        String fileUrl = json.getStr("fileUrl", "");
        String fileName = json.getStr("fileName", "");
        Long fileSize = json.getLong("fileSize");

        // 保存消息到数据库
        Message msg = new Message();
        msg.setSenderId(senderId);
        msg.setReceiverId(groupId == null ? receiverId : null);
        msg.setGroupId(groupId);
        msg.setContent(content);
        msg.setMessageType(messageType);
        msg.setFileUrl(fileUrl);
        msg.setFileName(fileName);
        msg.setFileSize(fileSize);
        msg.setIsRead(0);
        msg.setIsRecall(0);
        msg.setCreateTime(LocalDateTime.now());

        messageService.saveMessage(msg);

        // 构建返回消息
        User sender = userService.getById(senderId);
        JSONObject retMsg = new JSONObject();
        retMsg.set("type", "message");
        retMsg.set("id", msg.getId());
        retMsg.set("senderId", senderId);
        retMsg.set("receiverId", receiverId);
        retMsg.set("groupId", groupId);
        retMsg.set("content", content);
        retMsg.set("messageType", messageType);
        retMsg.set("fileUrl", fileUrl);
        retMsg.set("fileName", fileName);
        retMsg.set("fileSize", fileSize);
        retMsg.set("senderName", sender != null ? sender.getNickname() : "");
        retMsg.set("senderAvatar", sender != null ? sender.getAvatar() : "");
        retMsg.set("createTime", msg.getCreateTime().toString());
        retMsg.set("isRead", 0);

        String retStr = retMsg.toString();

        if (groupId != null) {
            // 群聊：推送给所有群成员（除发送者）
            sendToUser(senderId, retStr); // 发送者同步
            try {
                java.util.List<Long> memberIds = chatGroupService.getMemberUserIds(groupId);
                for (Long uid : memberIds) {
                    if (!uid.equals(senderId)) {
                        sendToUser(uid, retStr);
                    }
                }
            } catch (Exception e) {
                log.error("群发消息异常", e);
            }
        } else {
            // 私聊：更新会话 + 发送给接收者和自己
            messageService.updateSession(senderId, receiverId, content);
            sendToUser(receiverId, retStr);
            sendToUser(senderId, retStr);
        }
    }

    /**
     * 广播在线状态变更
     */
    private void broadcastOnlineStatus(Long userId, Integer status) {
        JSONObject msg = new JSONObject();
        msg.set("type", "onlineStatus");
        msg.set("userId", userId);
        msg.set("status", status);
        String msgStr = msg.toString();

        for (Session s : ONLINE_USERS.values()) {
            sendMessage(s, msgStr);
        }
    }

    /**
     * 广播撤回事件
     */
    public static void broadcastRecall(Long msgId, Long senderId, Long groupId, Long receiverId, String recallTime) {
        cn.hutool.json.JSONObject msg = new cn.hutool.json.JSONObject();
        msg.set("type", "recall");
        msg.set("msgId", msgId);
        msg.set("senderId", senderId);
        msg.set("groupId", groupId);
        msg.set("recallTime", recallTime);
        String str = msg.toString();

        if (groupId != null) {
            // 群聊：通知所有在线群成员
            try {
                java.util.List<Long> ids = chatGroupService.getMemberUserIds(groupId);
                for (Long uid : ids) sendToUser(uid, str);
            } catch (Exception e) { log.error("广播撤回异常", e); }
        } else {
            // 私聊：通知双方
            sendToUser(senderId, str);
            if (receiverId != null) sendToUser(receiverId, str);
        }
    }

    /**
     * 发送消息给指定用户
     */
    public static void sendToUser(Long userId, String message) {
        Session session = ONLINE_USERS.get(userId);
        if (session != null) {
            sendMessage(session, message);
        }
    }

    /**
     * 检查用户是否在线
     */
    public static boolean isUserOnline(Long userId) {
        return ONLINE_USERS.containsKey(userId);
    }

    private static void sendMessage(Session session, String message) {
        try {
            if (session != null && session.isOpen()) {
                synchronized (session) {
                    session.getBasicRemote().sendText(message);
                }
            }
        } catch (IOException e) {
            log.error("发送消息失败", e);
        }
    }
}
