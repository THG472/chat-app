-- ============================================
-- 网页聊天工具 - 数据库设计
-- ============================================

CREATE DATABASE IF NOT EXISTS chat_app DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE chat_app;

-- ----------------------------
-- 1. 机构表
-- ----------------------------
DROP TABLE IF EXISTS `sys_org`;
CREATE TABLE `sys_org` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '机构ID',
    `org_name` VARCHAR(100) NOT NULL COMMENT '机构名称',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父机构ID，0为顶级',
    `sort` INT DEFAULT 0 COMMENT '排序号',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除 0-未删除 1-已删除',
    PRIMARY KEY (`id`),
    INDEX `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='机构表';

-- ----------------------------
-- 2. 用户表
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名/登录账号',
    `password` VARCHAR(200) NOT NULL COMMENT '密码（BCrypt加密）',
    `nickname` VARCHAR(50) NOT NULL COMMENT '昵称/显示名',
    `avatar` VARCHAR(500) DEFAULT '/avatars/default.png' COMMENT '头像URL',
    `org_id` BIGINT DEFAULT NULL COMMENT '所属机构ID',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `online_status` TINYINT DEFAULT 0 COMMENT '在线状态 0-离线 1-在线',
    `last_login_time` DATETIME DEFAULT NULL COMMENT '最后登录时间',
    `status` TINYINT DEFAULT 1 COMMENT '账号状态 0-禁用 1-正常',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    INDEX `idx_org_id` (`org_id`),
    INDEX `idx_online_status` (`online_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ----------------------------
-- 3. 聊天会话表
-- ----------------------------
DROP TABLE IF EXISTS `chat_session`;
CREATE TABLE `chat_session` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '会话ID',
    `user_id` BIGINT NOT NULL COMMENT '当前用户ID',
    `target_id` BIGINT NOT NULL COMMENT '对方用户ID',
    `last_message` VARCHAR(500) DEFAULT NULL COMMENT '最后一条消息摘要',
    `last_message_time` DATETIME DEFAULT NULL COMMENT '最后消息时间',
    `unread_count` INT DEFAULT 0 COMMENT '未读消息数',
    `is_top` TINYINT DEFAULT 0 COMMENT '是否置顶 0-否 1-是',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    INDEX `idx_user_target` (`user_id`, `target_id`),
    UNIQUE KEY `uk_user_target` (`user_id`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天会话表';

-- ----------------------------
-- 4. 聊天消息表
-- ----------------------------
DROP TABLE IF EXISTS `chat_message`;
CREATE TABLE `chat_message` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    `sender_id` BIGINT NOT NULL COMMENT '发送者ID',
    `receiver_id` BIGINT DEFAULT NULL COMMENT '接收者ID（私聊）',
    `group_id` BIGINT DEFAULT NULL COMMENT '群聊ID（群聊时使用）',
    `content` TEXT COMMENT '消息内容（文本消息）',
    `message_type` VARCHAR(20) NOT NULL DEFAULT 'text' COMMENT '消息类型: text-文字, image-图片, file-文件, emoji-表情',
    `file_url` VARCHAR(500) DEFAULT NULL COMMENT '附件URL',
    `file_name` VARCHAR(200) DEFAULT NULL COMMENT '附件原始名称',
    `file_size` BIGINT DEFAULT NULL COMMENT '附件大小(字节)',
    `is_read` TINYINT DEFAULT 0 COMMENT '是否已读 0-未读 1-已读',
    `is_recall` TINYINT DEFAULT 0 COMMENT '是否撤回 0-否 1-是',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    PRIMARY KEY (`id`),
    INDEX `idx_sender_receiver` (`sender_id`, `receiver_id`),
    INDEX `idx_receiver_read` (`receiver_id`, `is_read`),
    INDEX `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天消息表';

-- ----------------------------
-- 5. 群聊表
-- ----------------------------
DROP TABLE IF EXISTS `chat_group`;
CREATE TABLE `chat_group` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '群聊ID',
    `group_name` VARCHAR(100) NOT NULL COMMENT '群聊名称',
    `avatar` VARCHAR(500) DEFAULT NULL COMMENT '群头像',
    `owner_id` BIGINT NOT NULL COMMENT '群主ID',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='群聊表';

-- ----------------------------
-- 6. 群成员表
-- ----------------------------
DROP TABLE IF EXISTS `chat_group_member`;
CREATE TABLE `chat_group_member` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `group_id` BIGINT NOT NULL COMMENT '群聊ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `role` TINYINT DEFAULT 0 COMMENT '角色 0-普通 1-管理员 2-群主',
    `remark` VARCHAR(50) DEFAULT NULL COMMENT '群昵称',
    `join_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_group_user` (`group_id`, `user_id`),
    INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='群成员表';

-- ----------------------------
-- 初始化测试数据
-- ----------------------------
-- 插入机构
INSERT INTO `sys_org` (`id`, `org_name`, `parent_id`, `sort`) VALUES
(1, '总公司', 0, 1),
(2, '技术部', 1, 1),
(3, '产品部', 1, 2),
(4, '设计部', 1, 3),
(5, '市场部', 1, 4),
(6, '前端开发组', 2, 1),
(7, '后端开发组', 2, 2),
(8, '测试组', 2, 3);

-- 插入用户 (密码由 DataInitializer 启动时自动BCrypt加密，均为 123456)
INSERT INTO `sys_user` (`id`, `username`, `password`, `nickname`, `org_id`, `phone`, `email`) VALUES
(1, 'admin', 'PLAINTEXT_123456', '管理员', 1, '13800000001', 'admin@chat.com'),
(2, 'zhangsan', 'PLAINTEXT_123456', '张三', 6, '13800000002', 'zhangsan@chat.com'),
(3, 'lisi', 'PLAINTEXT_123456', '李四', 7, '13800000003', 'lisi@chat.com'),
(4, 'wangwu', 'PLAINTEXT_123456', '王五', 3, '13800000004', 'wangwu@chat.com'),
(5, 'zhaoliu', 'PLAINTEXT_123456', '赵六', 4, '13800000005', 'zhaoliu@chat.com'),
(6, 'sunqi', 'PLAINTEXT_123456', '孙七', 8, '13800000006', 'sunqi@chat.com'),
(7, 'zhouba', 'PLAINTEXT_123456', '周八', 5, '13800000007', 'zhouba@chat.com');

-- 插入测试群聊
INSERT INTO `chat_group` (`id`, `group_name`, `owner_id`) VALUES
(1, '技术交流群', 1),
(2, '产品讨论群', 4);

-- 插入群成员
INSERT INTO `chat_group_member` (`group_id`, `user_id`, `role`) VALUES
(1, 1, 2), (1, 2, 1), (1, 3, 0), (1, 6, 0),
(2, 4, 2), (2, 5, 0), (2, 7, 0);

-- 插入测试群聊消息（方便演示）
INSERT INTO `chat_message` (`sender_id`, `group_id`, `content`, `message_type`, `is_read`, `create_time`) VALUES
(1, 1, '大家好，欢迎加入技术交流群', 'text', 1, NOW() - INTERVAL 1 HOUR),
(2, 1, '大家好，我是前端组的张三', 'text', 1, NOW() - INTERVAL 50 MINUTE),
(3, 1, '后端组李四报道', 'text', 1, NOW() - INTERVAL 40 MINUTE);


ALTER TABLE sys_user ADD COLUMN role INT DEFAULT 0 COMMENT '0=普通用户, 1=管理员, 2=超级管理员';
UPDATE sys_user SET role = 2 WHERE username = 'admin';

