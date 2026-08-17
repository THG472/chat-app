# 网页聊天工具（Chat App）

一个基于 Spring Boot + Vue 的企业级网页即时通讯（IM）系统，支持私聊、群聊、在线状态实时同步、文件/图片传输、消息撤回、用户管理与组织架构等功能。

---

## 一、项目简介

本项目是一个前后端分离的网页聊天工具，适用于企业内部通讯、团队协作等场景。系统提供完整的用户体系（含组织架构、角色权限）、实时消息收发（WebSocket 推送）、会话管理、群组管理以及管理员后台等功能。

### 项目结构

```
chat-app/
├── chat-server/          # 后端服务（Spring Boot）
│   ├── src/main/java/com/chat/
│   │   ├── controller/   # 控制器层（用户/消息/群组/机构/文件）
│   │   ├── service/      # 业务逻辑层
│   │   ├── mapper/       # MyBatis Plus 数据访问层
│   │   ├── entity/       # 数据库实体
│   │   ├── dto/          # 数据传输对象
│   │   ├── config/       # 配置类（CORS/WebSocket/数据初始化等）
│   │   ├── websocket/    # WebSocket 服务端
│   │   └── utils/        # 工具类
│   └── src/main/resources/
│       ├── application.yml  # 应用配置
│       └── mapper/          # MyBatis XML 映射
├── chat-web/             # 前端项目（Vue 2）
│   └── src/
│       ├── views/        # 页面（登录/聊天/用户管理）
│       ├── components/   # 组件（聊天窗口/群列表/机构树等）
│       ├── api/          # 接口封装
│       ├── router/       # 路由
│       ├── store/        # Vuex 状态管理
│       └── utils/        # 工具类
└── chat.sql              # 数据库初始化脚本
```

---

## 二、技术架构

### 后端（chat-server）

| 技术 | 版本 | 说明 |
|------|------|------|
| Java | 1.8 | 运行环境 |
| Spring Boot | 2.7.18 | 基础框架 |
| Spring Boot WebSocket | 2.7.18 | 实时消息推送 |
| MyBatis Plus | 3.5.3.1 | ORM 框架 |
| MySQL | 8.0.33 | 数据库 |
| FastJSON | 1.2.83 | JSON 处理 |
| Hutool | 5.8.23 | 工具类库 |
| Spring Security Crypto | - | BCrypt 密码加密 |
| Lombok | - | 简化代码 |

### 前端（chat-web）

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 2.7.14 | 前端框架 |
| Vue Router | 3.6.5 | 路由管理 |
| Vuex | 3.6.2 | 状态管理 |
| Element UI | 2.15.14 | UI 组件库 |
| Axios | 1.4.0 | HTTP 请求 |
| SockJS Client | 1.6.1 | WebSocket 客户端 |
| StompJS | 2.3.3 | WebSocket 消息协议 |

---

## 三、功能说明

### 1. 用户认证与权限

- **登录 / 注册**：用户名密码登录，密码采用 BCrypt 加密存储
- **角色体系**：普通用户（0）、管理员（1）、超级管理员（2）三级角色
- **账号状态**：支持账号启用 / 禁用
- **组织架构**：树形机构管理，用户可挂载到指定机构
- **在线状态**：实时展示用户在线 / 离线状态

### 2. 实时聊天

- **私聊**：一对一会话，消息实时推送
- **群聊**：多人会话，消息广播给群内所有成员
- **消息类型**：文字、图片、文件、表情
- **消息撤回**：支持撤回自己发送的消息（限 3 分钟内）
- **心跳检测**：维持 WebSocket 长连接
- **正在输入状态**：实时展示对方"正在输入"提示

### 3. 会话管理

- 会话列表：展示最近聊天会话
- 未读消息数：实时统计未读消息
- 会话置顶：支持将重要会话置顶
- 最后消息摘要：展示会话最后一条消息预览

### 4. 群组管理

- 创建群聊、修改群名、解散群聊（仅群主）
- 群成员管理：添加 / 移除成员（仅群主）
- 群角色：普通成员（0）、管理员（1）、群主（2）

### 5. 文件传输

- 文件上传：支持普通附件与图片分类存储
- 唯一文件名：UUID 生成，避免重名冲突
- 按日期归档：文件按日期目录存储

### 6. 管理员后台

- 用户列表查询（分页）
- 用户信息编辑（昵称、机构、角色、状态）
- 密码重置
- 角色分配

### 7. 其他

- 用户搜索：按用户名 / 昵称搜索
- 消息搜索：按关键字搜索历史消息
- 历史消息分页加载

---

## 四、数据库设计

数据库名：`chat_app`（utf8mb4），共 6 张核心表：

| 表名 | 说明 |
|------|------|
| `sys_org` | 机构表（树形组织架构） |
| `sys_user` | 用户表（含角色、在线状态、所属机构） |
| `chat_session` | 聊天会话表（私聊会话记录） |
| `chat_message` | 聊天消息表（私聊/群聊消息） |
| `chat_group` | 群聊表 |
| `chat_group_member` | 群成员表 |

### 关键字段说明

- `sys_user.role`：0=普通用户，1=管理员，2=超级管理员
- `sys_user.online_status`：0=离线，1=在线
- `chat_message.message_type`：text=文字，image=图片，file=文件，emoji=表情
- `chat_message.is_recall`：0=未撤回，1=已撤回
- `chat_group_member.role`：0=普通，1=管理员，2=群主
- 所有表均包含 `deleted` 字段，采用 MyBatis Plus 逻辑删除

---

## 五、环境要求与部署

### 环境要求

- JDK 1.8+
- Maven 3.6+
- MySQL 8.0+
- Node.js 14+（前端构建）

### 后端启动

1. 初始化数据库：
   ```bash
   mysql -u root -p < chat.sql
   ```
2. 修改 `chat-server/src/main/resources/application.yml` 中的数据库连接配置：
   ```yaml
   spring:
     datasource:
       url: jdbc:mysql://localhost:3306/chat_app?...
       username: root
       password: 你的密码
   ```
3. 启动后端：
   ```bash
   cd chat-server
   mvn spring-boot:run
   ```
   服务端口：`8088`，Context Path：`/chat-server`

### 前端启动

1. 安装依赖：
   ```bash
   cd chat-web
   npm install
   ```
2. 启动开发服务：
   ```bash
   npm run serve
   ```
   开发端口：`8080`，已配置代理转发到后端 `8088`

3. 生产构建：
   ```bash
   npm run build
   ```

### 默认账号

系统启动时自动创建测试用户（密码均为 `123456`）：

| 用户名 | 昵称 | 角色 |
|--------|------|------|
| admin | 管理员 | 超级管理员 |
| zhangsan | 张三 | 普通用户 |
| lisi | 李四 | 普通用户 |
| wangwu | 王五 | 普通用户 |
| zhaoliu | 赵六 | 普通用户 |
| sunqi | 孙七 | 普通用户 |
| zhouba | 周八 | 普通用户 |

> 密码由 `DataInitializer` 启动时自动进行 BCrypt 加密，SQL 中的明文 `PLAINTEXT_123456` 会被自动修复为 BCrypt 哈希。

---

## 六、核心模块说明

### 后端模块

| 模块 | 说明 |
|------|------|
| `UserController` | 登录、注册、用户信息、搜索、管理员用户管理 |
| `MessageController` | 历史消息、会话、未读、消息撤回、消息搜索 |
| `GroupController` | 群组增删改查、成员管理 |
| `OrgController` | 组织机构树查询 |
| `FileController` | 文件/图片上传 |
| `ChatWebSocketServer` | WebSocket 服务端，处理私聊/群聊/在线状态/心跳 |
| `DataInitializer` | 启动时初始化用户数据并修复密码加密 |

### 前端模块

| 模块 | 说明 |
|------|------|
| `Login.vue` | 登录/注册页 |
| `Chat.vue` | 聊天主页面 |
| `UserManagement.vue` | 管理员用户管理页 |
| `ChatWindow.vue` | 聊天窗口组件 |
| `GroupList.vue` | 群聊列表组件 |
| `OrgTree.vue` | 组织机构树组件 |

---

## 七、接口说明

后端接口统一前缀：`/chat-server/api`

| 模块 | 接口 | 说明 |
|------|------|------|
| 用户 | `POST /user/login` | 登录 |
| 用户 | `POST /user/register` | 注册 |
| 用户 | `GET /user/search` | 搜索用户 |
| 用户 | `POST /user/changePassword` | 修改密码 |
| 用户 | `GET /user/admin/listPaged` | 管理员分页查询用户 |
| 用户 | `POST /user/admin/updateUser` | 管理员编辑用户 |
| 消息 | `GET /message/history` | 私聊历史消息 |
| 消息 | `GET /message/groupHistory` | 群聊历史消息 |
| 消息 | `GET /message/sessions` | 会话列表 |
| 消息 | `POST /message/recall` | 撤回消息 |
| 群组 | `GET /group/my` | 我的群聊 |
| 群组 | `POST /group/create` | 创建群聊 |
| 群组 | `POST /group/updateMembers` | 更新群成员 |
| 机构 | `GET /org/tree` | 机构树 |
| 文件 | `POST /file/upload` | 上传文件/图片 |

WebSocket 端点：`/chat-server/ws/chat/{userId}`

---

## 八、注意事项

1. 后端默认文件上传目录为 `D:/uploads/files/` 和 `D:/uploads/images/`，可在 `application.yml` 的 `file.upload` 配置中修改。
2. 前端生产构建时 `publicPath` 为 `/chat-web/`，如需修改请调整 `vue.config.js`。
3. 密码统一使用 BCrypt 加密，`DataInitializer` 会在启动时自动修复非 BCrypt 格式的密码。
4. 消息撤回限制为发送后 3 分钟内，超时将无法撤回。
