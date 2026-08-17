package com.chat;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.chat.mapper")
public class ChatApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatApplication.class, args);
        System.out.println("========================================");
        System.out.println("  网页聊天工具服务启动成功！");
        System.out.println("  访问地址: http://localhost:8088");
        System.out.println("========================================");
    }
}
