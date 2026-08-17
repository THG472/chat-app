package com.chat.config;

import com.chat.entity.User;
import com.chat.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 数据初始化器 - 确保所有用户的密码都是BCrypt加密格式
 * 每次启动自动将明文密码（如 "PLAINTEXT_123456"）加密为BCrypt哈希
 */
@Slf4j
@Component
public class DataInitializer implements CommandLineRunner {

    private static final String DEFAULT_PASSWORD = "123456";
    private static final String[] TEST_USERNAMES = {
        "admin", "zhangsan", "lisi", "wangwu", "zhaoliu", "sunqi", "zhouba"
    };

    @Autowired
    private UserMapper userMapper;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public void run(String... args) {
        log.info(">>> 数据初始化器运行中...");

        List<User> allUsers = userMapper.selectList(null);

        if (allUsers == null || allUsers.isEmpty()) {
            // 无用户 → 创建
            log.info("无用户数据，创建测试用户...");
            String hash = encoder.encode(DEFAULT_PASSWORD);
            for (String name : TEST_USERNAMES) {
                createTestUser(name, hash);
            }
            log.info("测试用户创建完成，密码: {}", DEFAULT_PASSWORD);
        } else {
            // 已有用户 → 检查并修复密码
            int fixed = 0;
            String hash = encoder.encode(DEFAULT_PASSWORD);
            for (User user : allUsers) {
                String pwd = user.getPassword();
                // 如果密码不是BCrypt格式（不以$2a$开头），重新加密
                if (pwd == null || !pwd.startsWith("$2a$")) {
                    user.setPassword(hash);
                    userMapper.updateById(user);
                    fixed++;
                    log.info("用户 [{}] 密码已修复", user.getUsername());
                }
            }
            log.info("用户密码检查完成：共修复 {} 个用户", fixed);
        }

        log.info(">>> 数据初始化完成");
    }

    private void createTestUser(String username, String passwordHash) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordHash);
        user.setNickname(username.equals("admin") ? "管理员" : username);
        user.setStatus(1);
        userMapper.insert(user);
    }
}
