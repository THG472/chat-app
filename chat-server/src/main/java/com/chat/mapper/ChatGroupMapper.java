package com.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chat.entity.ChatGroup;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ChatGroupMapper extends BaseMapper<ChatGroup> {

    @Select("SELECT g.* FROM chat_group g " +
            "JOIN chat_group_member m ON g.id = m.group_id " +
            "WHERE m.user_id = #{userId} AND g.deleted = 0 " +
            "ORDER BY g.create_time DESC")
    List<ChatGroup> selectMyGroups(@Param("userId") Long userId);
}
