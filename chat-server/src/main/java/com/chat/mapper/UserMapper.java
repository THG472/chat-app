package com.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chat.entity.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface UserMapper extends BaseMapper<User> {

    @Select("SELECT * FROM sys_user WHERE org_id = #{orgId} AND deleted = 0 ORDER BY id")
    List<User> selectByOrgId(@Param("orgId") Long orgId);

    @Update("UPDATE sys_user SET online_status = #{status}, last_login_time = NOW() WHERE id = #{userId}")
    int updateOnlineStatus(@Param("userId") Long userId, @Param("status") Integer status);

    @Update("UPDATE sys_user SET last_login_time = NOW() WHERE id = #{userId}")
    int updateLoginTime(@Param("userId") Long userId);
}
