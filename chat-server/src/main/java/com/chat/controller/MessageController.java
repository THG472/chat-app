package com.chat.controller;

import com.chat.dto.Result;
import com.chat.entity.Message;
import com.chat.entity.Session;
import com.chat.service.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/message")
public class MessageController {

    @Autowired
    private MessageService messageService;

    @GetMapping("/history")
    public Result<List<Message>> getHistory(@RequestParam Long userId,
                                             @RequestParam Long targetId) {
        return Result.success(messageService.getChatHistory(userId, targetId));
    }

    @GetMapping("/historyPage")
    public Result<List<Message>> getHistoryPage(@RequestParam Long userId,
                                                 @RequestParam Long targetId,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return Result.success(messageService.getChatHistoryPage(userId, targetId, page, size));
    }

    @GetMapping("/groupHistory")
    public Result<List<Message>> getGroupHistory(@RequestParam Long groupId) {
        return Result.success(messageService.getGroupChatHistory(groupId));
    }

    @GetMapping("/groupHistoryPage")
    public Result<List<Message>> getGroupHistoryPage(@RequestParam Long groupId,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.success(messageService.getGroupChatHistoryPage(groupId, page, size));
    }

    @PostMapping("/markRead")
    public Result<?> markRead(@RequestParam Long userId,
                               @RequestParam Long targetId) {
        messageService.markAsRead(userId, targetId);
        return Result.success();
    }

    @GetMapping("/sessions")
    public Result<List<Session>> getSessions(@RequestParam Long userId) {
        return Result.success(messageService.getSessions(userId));
    }

    @GetMapping("/unread")
    public Result<Integer> getUnreadCount(@RequestParam Long userId) {
        return Result.success(messageService.getUnreadCount(userId));
    }

    @GetMapping("/unreadSenders")
    public Result<java.util.List<Long>> getUnreadSenders(@RequestParam Long userId) {
        return Result.success(messageService.getUnreadSenders(userId));
    }

    @PostMapping("/recall")
    public Result<?> recallMessage(@RequestParam Long msgId, @RequestParam Long userId) {
        try {
            Message msg = messageService.getById(msgId);
            if (msg == null) return Result.error("消息不存在");
            if (!msg.getSenderId().equals(userId)) return Result.error("只能撤回自己的消息");
            if (msg.getIsRecall() == 1) return Result.error("消息已撤回");
            // 3分钟超时检查
            if (msg.getCreateTime() != null &&
                java.time.Duration.between(msg.getCreateTime(), java.time.LocalDateTime.now()).toMinutes() >= 3) {
                return Result.error("已超过3分钟，无法撤回");
            }
            messageService.recallMessage(msgId, userId);
            // 通过 WebSocket 广播撤回事件（带上当前时间作为撤回时间）
            String recallTime = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            com.chat.websocket.ChatWebSocketServer.broadcastRecall(msgId, userId, msg.getGroupId(), msg.getReceiverId(), recallTime);
            return Result.success();
        } catch (Exception e) {
            return Result.error("撤回失败: " + e.getMessage());
        }
    }

    @GetMapping("/searchMessages")
    public Result<List<Message>> searchMessages(@RequestParam String keyword, @RequestParam Long userId) {
        return Result.success(messageService.searchMessages(keyword, userId, 50));
    }
}
