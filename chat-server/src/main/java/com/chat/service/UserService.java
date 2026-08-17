package com.chat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.chat.entity.User;

import java.util.List;

public interface UserService extends IService<User> {
    User login(String username, String password);
    void updateOnlineStatus(Long userId, Integer status);
    List<User> getUsersByOrgId(Long orgId);
    List<User> searchUsers(String keyword, Long excludeUserId);
    void changePassword(Long userId, String oldPassword, String newPassword);
    void resetPassword(Long userId);
    User register(String username, String password, String nickname, Long orgId);
    List<User> adminGetUsers(Long adminId);
    java.util.Map<String, Object> adminGetUsersPaged(Long adminId, Integer status, Integer page, Integer size);
    void adminUpdateUser(Long adminId, Long userId, String nickname, Long orgId, Integer role, Integer status);
    void adminResetPassword(Long adminId, Long userId);
    void adminSetRole(Long adminId, Long userId, Integer role);
}
