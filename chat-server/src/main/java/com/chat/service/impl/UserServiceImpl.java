package com.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chat.entity.GroupMember;
import com.chat.entity.User;
import com.chat.mapper.GroupMemberMapper;
import com.chat.mapper.UserMapper;
import com.chat.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Autowired
    private GroupMemberMapper groupMemberMapper;


    @Override
    public User login(String username, String password) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username)
               .eq(User::getStatus, 1);
        User user = this.getOne(wrapper);

        if (user == null || user.getStatus() != 1) {
            throw new RuntimeException("用户不存在或已被禁用");
        }

        if (password == null || password.isEmpty()) {
            throw new RuntimeException("密码不能为空");
        }

        String encodedPwd = user.getPassword();
        if (encodedPwd == null) {
            throw new RuntimeException("密码错误");
        }

        try {
            if (!passwordEncoder.matches(password, encodedPwd)) {
                log.warn("用户 [{}] 密码验证失败：密码不匹配", username);
                throw new RuntimeException("密码错误");
            }
        } catch (IllegalArgumentException e) {
            log.error("用户 [{}] 密码哈希格式异常: {}", username, e.getMessage());
            throw new RuntimeException("密码错误");
        }

        // 更新登录时间
        this.baseMapper.updateLoginTime(user.getId());

        // 清除密码
        user.setPassword(null);
        return user;
    }

    @Override
    public void updateOnlineStatus(Long userId, Integer status) {
        this.baseMapper.updateOnlineStatus(userId, status);
    }

    @Override
    public List<User> getUsersByOrgId(Long orgId) {
        return this.baseMapper.selectByOrgId(orgId);
    }

    @Override
    public List<User> searchUsers(String keyword, Long excludeUserId) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.ne(User::getId, excludeUserId)
               .and(w -> w.like(User::getNickname, keyword)
                          .or()
                          .like(User::getUsername, keyword))
               .eq(User::getStatus, 1);
        List<User> users = this.list(wrapper);
        users.forEach(u -> u.setPassword(null));
        return users;
    }

    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = this.getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (oldPassword == null || oldPassword.isEmpty()) {
            throw new RuntimeException("旧密码不能为空");
        }
        if (newPassword == null || newPassword.isEmpty()) {
            throw new RuntimeException("新密码不能为空");
        }
        if (oldPassword.equals(newPassword)) {
            throw new RuntimeException("新密码不能与旧密码相同");
        }
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("旧密码错误");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        this.updateById(user);
    }

    @Override
    public void resetPassword(Long userId) {
        User user = this.getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        user.setPassword(passwordEncoder.encode("123456"));
        this.updateById(user);
    }

    @Override
    public User register(String username, String password, String nickname, Long orgId) {
        if (username == null || username.trim().isEmpty()) {
            throw new RuntimeException("用户名不能为空");
        }
        if (password == null || password.length() < 4) {
            throw new RuntimeException("密码至少4位");
        }
        // 检查用户名唯一性
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        if (this.count(wrapper) > 0) {
            throw new RuntimeException("用户名已存在");
        }
        User user = new User();
        user.setUsername(username.trim());
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname != null ? nickname.trim() : username.trim());
        user.setOrgId(orgId);
        user.setStatus(2); // 待审核
        user.setOnlineStatus(0);
        user.setRole(0);
        this.save(user);
        return user;
    }

    @Override
    public List<User> adminGetUsers(Long adminId) {
        checkAdmin(adminId);
        List<User> users = this.list();
        users.forEach(u -> u.setPassword(null));
        return users;
    }

    @Override
    public java.util.Map<String, Object> adminGetUsersPaged(Long adminId, Integer status, Integer page, Integer size) {
        checkAdmin(adminId);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(User::getStatus, status);
        wrapper.orderByDesc(User::getCreateTime);
        long total = this.count(wrapper);
        int offset = (page - 1) * size;
        wrapper.last("LIMIT " + offset + "," + size);
        List<User> users = this.list(wrapper);
        users.forEach(u -> u.setPassword(null));
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("list", users);
        result.put("total", total);
        return result;
    }

    @Override
    @Transactional
    public void adminUpdateUser(Long adminId, Long userId, String nickname, Long orgId, Integer role, Integer status) {
        checkAdmin(adminId);
        User user = this.getById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        // 只有超级管理员 (role=2) 能修改角色，且不能修改自己的角色
        User admin = this.getById(adminId);
        if (role != null && admin.getRole() != 2) throw new RuntimeException("仅超级管理员可设置角色");
        if (nickname != null) user.setNickname(nickname.trim());
        if (orgId != null) user.setOrgId(orgId);
        if (role != null) user.setRole(role);
        if (status != null) {
            user.setStatus(status);
            // 注销用户时同时移出所有群聊
            if (status == 0) {
                groupMemberMapper.delete(new LambdaQueryWrapper<GroupMember>()
                        .eq(GroupMember::getUserId, userId));
            }
        }
        this.updateById(user);
    }

    @Override
    public void adminResetPassword(Long adminId, Long userId) {
        checkAdmin(adminId);
        User user = this.getById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        user.setPassword(passwordEncoder.encode("123456"));
        this.updateById(user);
    }

    @Override
    public void adminSetRole(Long adminId, Long userId, Integer role) {
        User admin = this.getById(adminId);
        if (admin == null || admin.getRole() == null || admin.getRole() < 2) {
            throw new RuntimeException("仅超级管理员可操作");
        }
        User user = this.getById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        user.setRole(role);
        this.updateById(user);
    }

    private void checkAdmin(Long userId) {
        User user = this.getById(userId);
        if (user == null || user.getRole() == null || user.getRole() < 1) {
            throw new RuntimeException("无权限，仅管理员可操作");
        }
    }
}
