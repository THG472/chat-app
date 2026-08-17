package com.chat.utils;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码工具类 - 用于生成BCrypt加密密码
 * 可直接运行main方法生成指定密码的哈希值
 */
public class PasswordUtil {

    public static void main(String[] args) {
        String password = args.length > 0 ? args[0] : "123456";
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode(password);
        System.out.println("原始密码: " + password);
        System.out.println("BCrypt哈希: " + hash);
        System.out.println("验证结果: " + encoder.matches(password, hash));
    }
}
