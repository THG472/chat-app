package com.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chat.entity.GroupMember;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface GroupMemberMapper extends BaseMapper<GroupMember> {

    @Select("SELECT m.*, u.nickname, u.avatar, u.online_status AS online_status " +
            "FROM chat_group_member m " +
            "JOIN sys_user u ON m.user_id = u.id " +
            "WHERE m.group_id = #{groupId} " +
            "ORDER BY m.role DESC, m.join_time ASC")
    List<GroupMember> selectMembersByGroupId(@Param("groupId") Long groupId);
}
