package com.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chat.entity.Message;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface MessageMapper extends BaseMapper<Message> {

    @Select("SELECT m.*, u.nickname AS sender_name, u.avatar AS sender_avatar " +
            "FROM chat_message m LEFT JOIN sys_user u ON m.sender_id = u.id " +
            "WHERE ((m.sender_id = #{userId} AND m.receiver_id = #{targetId}) " +
            "   OR (m.sender_id = #{targetId} AND m.receiver_id = #{userId})) " +
            "ORDER BY m.create_time ASC")
    List<Message> selectChatHistory(@Param("userId") Long userId, @Param("targetId") Long targetId);

    @Select("SELECT m.*, u.nickname AS sender_name, u.avatar AS sender_avatar " +
            "FROM chat_message m LEFT JOIN sys_user u ON m.sender_id = u.id " +
            "WHERE ((m.sender_id = #{userId} AND m.receiver_id = #{targetId}) " +
            "   OR (m.sender_id = #{targetId} AND m.receiver_id = #{userId})) " +
            "ORDER BY m.create_time DESC LIMIT #{limit} OFFSET #{offset}")
    List<Message> selectChatHistoryPage(@Param("userId") Long userId, @Param("targetId") Long targetId,
                                         @Param("limit") int limit, @Param("offset") int offset);

    @Select("SELECT m.*, u.nickname AS sender_name, u.avatar AS sender_avatar " +
            "FROM chat_message m LEFT JOIN sys_user u ON m.sender_id = u.id " +
            "WHERE m.group_id = #{groupId} " +
            "ORDER BY m.create_time DESC LIMIT #{limit} OFFSET #{offset}")
    List<Message> selectGroupChatHistoryPage(@Param("groupId") Long groupId,
                                              @Param("limit") int limit, @Param("offset") int offset);

    @Select("SELECT m.*, u.nickname AS sender_name, u.avatar AS sender_avatar " +
            "FROM chat_message m LEFT JOIN sys_user u ON m.sender_id = u.id " +
            "WHERE m.group_id = #{groupId} " +
            "ORDER BY m.create_time ASC")
    List<Message> selectGroupChatHistory(@Param("groupId") Long groupId);

    @Update("UPDATE chat_message SET is_read = 1 WHERE receiver_id = #{receiverId} AND sender_id = #{senderId} AND is_read = 0")
    int markAsRead(@Param("receiverId") Long receiverId, @Param("senderId") Long senderId);

    @Select("SELECT COUNT(*) FROM chat_message WHERE receiver_id = #{userId} AND is_read = 0")
    int countUnread(@Param("userId") Long userId);

    @Select("SELECT sender_id FROM chat_message WHERE receiver_id = #{userId} AND is_read = 0 GROUP BY sender_id")
    List<Long> selectUnreadSenders(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM chat_message WHERE group_id = #{groupId} AND is_recall = 0")
    int countGroupMessages(@Param("groupId") Long groupId);

    @Select("SELECT COALESCE(MAX(id), 0) FROM chat_message WHERE group_id = #{groupId}")
    Long selectMaxMessageIdByGroupId(@Param("groupId") Long groupId);

    @Select("SELECT COUNT(*) FROM chat_message WHERE group_id = #{groupId} AND is_recall = 0 AND sender_id != #{excludeUserId}")
    int countGroupMessagesExcludeUser(@Param("groupId") Long groupId, @Param("excludeUserId") Long excludeUserId);

    @Update("UPDATE chat_message SET is_recall = 1 WHERE id = #{msgId} AND sender_id = #{userId} AND is_recall = 0")
    int recallMessage(@Param("msgId") Long msgId, @Param("userId") Long userId);

    @Select("SELECT m.*, u.nickname AS sender_name, u.avatar AS sender_avatar, " +
            "COALESCE(CASE WHEN m.sender_id = #{userId} THEN ru.nickname ELSE u.nickname END, " +
            "         CASE WHEN m.sender_id = #{userId} THEN ru.username ELSE u.username END, '用户') AS chat_name, " +
            "'user' AS chat_type, " +
            "CASE WHEN m.sender_id = #{userId} THEN m.receiver_id ELSE m.sender_id END AS chat_target_id " +
            "FROM chat_message m " +
            "LEFT JOIN sys_user u ON m.sender_id = u.id " +
            "LEFT JOIN sys_user ru ON m.receiver_id = ru.id " +
            "WHERE m.is_recall = 0 AND m.message_type = 'text' " +
            "AND m.content LIKE CONCAT('%', #{keyword}, '%') " +
            "AND m.group_id IS NULL " +
            "AND (m.sender_id = #{userId} OR m.receiver_id = #{userId}) " +
            "UNION ALL " +
            "SELECT m.*, u.nickname AS sender_name, u.avatar AS sender_avatar, " +
            "COALESCE(g.group_name, '群聊') AS chat_name, " +
            "'group' AS chat_type, " +
            "m.group_id AS chat_target_id " +
            "FROM chat_message m " +
            "LEFT JOIN sys_user u ON m.sender_id = u.id " +
            "LEFT JOIN chat_group g ON m.group_id = g.id " +
            "WHERE m.is_recall = 0 AND m.message_type = 'text' " +
            "AND m.content LIKE CONCAT('%', #{keyword}, '%') " +
            "AND m.group_id IN (SELECT group_id FROM chat_group_member WHERE user_id = #{userId}) " +
            "ORDER BY create_time DESC LIMIT #{limit}")
    List<Message> searchMessages(@Param("keyword") String keyword, @Param("userId") Long userId,
                                 @Param("limit") int limit);
}
