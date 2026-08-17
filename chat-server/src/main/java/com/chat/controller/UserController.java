package com.chat.controller;

import com.chat.dto.LoginDTO;
import com.chat.dto.Result;
import com.chat.entity.User;
import com.chat.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/login")
    public Result<User> login(@RequestBody LoginDTO loginDTO) {
        try {
            User user = userService.login(loginDTO.getUsername(), loginDTO.getPassword());
            return Result.success(user);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/info")
    public Result<User> getUserInfo(@RequestParam Long userId) {
        User user = userService.getById(userId);
        if (user != null) {
            user.setPassword(null);
        }
        return Result.success(user);
    }

    @GetMapping("/search")
    public Result<?> searchUsers(@RequestParam String keyword,
                                  @RequestParam Long userId) {
        return Result.success(userService.searchUsers(keyword, userId));
    }

    @PostMapping("/changePassword")
    public Result<?> changePassword(@RequestBody ChangePasswordDTO dto) {
        try {
            userService.changePassword(dto.getUserId(), dto.getOldPassword(), dto.getNewPassword());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/resetPassword")
    public Result<?> resetPassword(@RequestBody ResetPasswordDTO dto) {
        try {
            userService.resetPassword(dto.getUserId());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/register")
    public Result<User> register(@RequestBody RegisterDTO dto) {
        try {
            User user = userService.register(dto.getUsername(), dto.getPassword(), dto.getNickname(), dto.getOrgId());
            user.setPassword(null);
            return Result.success(user);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // ==================== 管理员接口 ====================

    @GetMapping("/admin/list")
    public Result<List<User>> adminGetUsers(@RequestParam Long adminId) {
        try {
            return Result.success(userService.adminGetUsers(adminId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/admin/listPaged")
    public Result<?> adminGetUsersPaged(@RequestParam Long adminId,
                                         @RequestParam(defaultValue = "1") Integer status,
                                         @RequestParam(defaultValue = "1") Integer page,
                                         @RequestParam(defaultValue = "10") Integer size) {
        try {
            return Result.success(userService.adminGetUsersPaged(adminId, status, page, size));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/admin/updateUser")
    public Result<?> adminUpdateUser(@RequestBody AdminUpdateUserDTO dto) {
        try {
            userService.adminUpdateUser(dto.getAdminId(), dto.getUserId(),
                dto.getNickname(), dto.getOrgId(), dto.getRole(), dto.getStatus());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/admin/resetPassword")
    public Result<?> adminResetPassword(@RequestBody AdminOperateDTO dto) {
        try {
            userService.adminResetPassword(dto.getAdminId(), dto.getUserId());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/admin/setRole")
    public Result<?> adminSetRole(@RequestBody AdminSetRoleDTO dto) {
        try {
            userService.adminSetRole(dto.getAdminId(), dto.getUserId(), dto.getRole());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}

class RegisterDTO {
    private String username;
    private String password;
    private String nickname;
    private Long orgId;
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
}

class ChangePasswordDTO {
    private Long userId;
    private String oldPassword;
    private String newPassword;
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getOldPassword() { return oldPassword; }
    public void setOldPassword(String oldPassword) { this.oldPassword = oldPassword; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
}

class ResetPasswordDTO {
    private Long userId;
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
}

class AdminUpdateUserDTO {
    private Long adminId;
    private Long userId;
    private String nickname;
    private Long orgId;
    private Integer role;
    private Integer status;
    public Long getAdminId() { return adminId; }
    public void setAdminId(Long adminId) { this.adminId = adminId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }
    public Integer getRole() { return role; }
    public void setRole(Integer role) { this.role = role; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}

class AdminOperateDTO {
    private Long adminId;
    private Long userId;
    public Long getAdminId() { return adminId; }
    public void setAdminId(Long adminId) { this.adminId = adminId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
}

class AdminSetRoleDTO {
    private Long adminId;
    private Long userId;
    private Integer role;
    public Long getAdminId() { return adminId; }
    public void setAdminId(Long adminId) { this.adminId = adminId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Integer getRole() { return role; }
    public void setRole(Integer role) { this.role = role; }
}
