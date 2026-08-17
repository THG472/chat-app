package com.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chat.entity.Session;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface SessionMapper extends BaseMapper<Session> {

    @Select("SELECT s.*, u.nickname AS target_name, u.avatar AS target_avatar, u.online_status AS target_online_status " +
            "FROM chat_session s LEFT JOIN sys_user u ON s.target_id = u.id " +
            "WHERE s.user_id = #{userId} ORDER BY s.last_message_time DESC")
    List<Session> selectSessionsByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM chat_session WHERE user_id = #{userId} AND target_id = #{targetId}")
    Session selectByUserAndTarget(@Param("userId") Long userId, @Param("targetId") Long targetId);

    @Update("UPDATE chat_session SET unread_count = 0 WHERE user_id = #{userId} AND target_id = #{targetId}")
    int clearUnread(@Param("userId") Long userId, @Param("targetId") Long targetId);
}
