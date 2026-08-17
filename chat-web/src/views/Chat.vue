<template>
  <div class="chat-container">
    <!-- 顶部导航栏 -->
    <div class="chat-header">
      <div class="header-left">
        <span class="app-name">速聊舱</span>
      </div>
      <div class="header-center">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索用户名/昵称..."
          size="small"
          class="search-input"
          prefix-icon="el-icon-search"
          clearable
          @keyup.enter.native="handleSearch">
        </el-input>
        <el-button size="small" type="primary" @click="handleSearch" class="search-btn">搜索</el-button>
        <el-button size="small" @click="showMsgSearchDialog = true" class="msg-search-btn" title="搜索聊天记录">
          <i class="el-icon-document"></i> 搜消息
        </el-button>
      </div>
      <div class="header-right">
        <el-badge :value="totalUnread" :hidden="totalUnread === 0" class="unread-badge">
          <i class="el-icon-message-solid" style="font-size:20px;color:#fff;"></i>
        </el-badge>
        <el-dropdown trigger="click" @command="handleUserCommand">
          <span class="user-info">
            <el-avatar :size="34" icon="el-icon-user-solid"></el-avatar>
            <span class="user-name">{{ currentUser ? currentUser.nickname : '' }}</span>
            <i class="el-icon-arrow-down"></i>
          </span>
          <el-dropdown-menu slot="dropdown">
            <el-dropdown-item command="changePassword">修改密码</el-dropdown-item>
            <el-dropdown-item command="resetPassword">重置密码</el-dropdown-item>
            <el-dropdown-item v-if="currentUser && currentUser.role >= 1" command="userManagement" divided>用户管理</el-dropdown-item>
            <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </el-dropdown>
      </div>
    </div>

    <!-- 主体内容 -->
    <div class="chat-body">
      <!-- 左侧：聊天窗口区域 -->
      <div class="chat-left">
        <div class="chat-tabs">
          <div
            v-for="win in chatWindows"
            :key="win.chatId"
            :class="['chat-tab', { active: activeChat === win.chatId }, { 'has-unread': getUnreadCount(win.chatId) > 0 }]"
            @click="switchChat(win.chatId, win.type)">
            <i v-if="win.type === 'group'" class="el-icon-s-grid tab-type-icon"></i>
            <span>{{ win.title }}</span>
            <el-badge :value="getUnreadCount(win.chatId)" :hidden="getUnreadCount(win.chatId) === 0" class="tab-badge"></el-badge>
            <i class="el-icon-close tab-close" @click.stop="closeChatWindow(win.chatId, win.type)"></i>
          </div>
          <div v-if="chatWindows.length === 0" class="no-chat-tip">
            请选择用户或群聊开始聊天
          </div>
        </div>
        <div v-if="activeChat" class="chat-content-area">
          <ChatWindow ref="chatWindow" :chatType="activeChatType" :chatId="activeChat" :highlightMsgId="highlightMsgId" />
        </div>
        <div v-else class="no-chat-content">
          <div class="empty-placeholder">
            <i class="el-icon-chat-dot-round" style="font-size:80px;color:#ddd;"></i>
            <p>选择一个用户或群聊开始聊天</p>
          </div>
        </div>
      </div>

      <!-- 右侧：群聊列表 + 机构树 -->
      <div class="chat-right">
        <GroupList :currentUserId="currentUser.id" ref="groupList" @refresh-groups="loadGroups" />
        <OrgTree @select-user="onSelectUser" />
      </div>
    </div>

    <!-- 全局搜索聊天记录对话框 -->
    <el-dialog title="搜索聊天记录" :visible.sync="showMsgSearchDialog" width="520px" top="12vh" :close-on-click-modal="false" @close="clearMsgSearch">
      <div class="msg-search-body">
        <el-input v-model="msgSearchKeyword" placeholder="输入关键词搜索所有聊天记录（仅文字消息）..." size="small"
          @keyup.enter.native="doMsgSearch" clearable class="msg-search-input">
          <el-button slot="append" size="small" @click="doMsgSearch" :loading="msgSearchLoading">搜索</el-button>
        </el-input>
        <div v-loading="msgSearchLoading" class="msg-search-results">
          <div v-for="r in msgSearchResults" :key="r.id" class="msg-search-item" @click="openMsgSearchResult(r)">
            <div class="msg-search-header">
              <span class="msg-search-chat-name">{{ r.chatName || (r.chatType === 'group' ? '群聊' : '用户') }}</span>
              <span class="msg-search-type-tag">{{ r.chatType === 'group' ? '群聊' : '私聊' }}</span>
            </div>
            <div class="msg-search-sender">{{ r.senderName }}:</div>
            <div class="msg-search-content" v-html="highlightKeyword(r.content, msgSearchKeyword)"></div>
            <div class="msg-search-time">{{ formatMsgTime(r.createTime) }}</div>
          </div>
          <div v-if="msgSearchSearched && msgSearchResults.length === 0" class="msg-search-empty">
            未找到相关聊天记录
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 修改密码对话框 -->
    <el-dialog title="修改密码" :visible.sync="showPwdDialog" width="380px" top="20vh" :close-on-click-modal="false">
      <el-form :model="pwdForm" :rules="pwdRules" ref="pwdForm" label-width="90px">
        <el-form-item label="旧密码" prop="oldPassword">
          <el-input v-model="pwdForm.oldPassword" type="password" placeholder="请输入旧密码" show-password></el-input>
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="pwdForm.newPassword" type="password" placeholder="请输入新密码" show-password></el-input>
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="pwdForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password
            @keyup.enter.native="handleChangePassword"></el-input>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="showPwdDialog = false">取消</el-button>
        <el-button type="primary" :loading="pwdLoading" @click="handleChangePassword">确认修改</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import OrgTree from '../components/OrgTree.vue';
import GroupList from '../components/GroupList.vue';
import ChatWindow from '../components/ChatWindow.vue';
import { userApi, orgApi, messageApi, groupApi } from '../api';
import { connectWebSocket, disconnectWebSocket, sendMessage } from '../utils/websocket';

export default {
  name: 'Chat',
  components: { OrgTree, GroupList, ChatWindow },
  data() {
    return {
      searchKeyword: '',
      // 消息搜索
      showMsgSearchDialog: false,
      msgSearchKeyword: '',
      msgSearchResults: [],
      msgSearchLoading: false,
      msgSearchSearched: false,
      highlightMsgId: null,
      // 修改密码
      showPwdDialog: false,
      pwdLoading: false,
      pwdForm: { oldPassword: '', newPassword: '', confirmPassword: '' },
      pwdRules: {
        oldPassword: [{ required: true, message: '请输入旧密码', trigger: 'blur' }],
        newPassword: [{ required: true, message: '请输入新密码', trigger: 'blur' }, { min: 4, message: '密码至少4位', trigger: 'blur' }],
        confirmPassword: [{ required: true, message: '请确认新密码', trigger: 'blur' }, {
          validator: (rule, value, callback) => {
            if (value !== this.pwdForm.newPassword) callback(new Error('两次输入的新密码不一致'));
            else callback();
          }, trigger: 'blur'
        }]
      }
    };
  },
  computed: {
    currentUser() { return this.$store.state.currentUser; },
    chatWindows() { return this.$store.state.chatWindows; },
    activeChat() { return this.$store.state.activeChat; },
    activeChatType() { return this.$store.state.activeChatType; },
    totalUnread() {
      let total = 0;
      Object.values(this.$store.state.unreadMap).forEach(c => total += c);
      return total;
    }
  },
  methods: {
    getUnreadCount(chatId) {
      return this.$store.state.unreadMap[chatId] || 0;
    },
    async loadGroups() {
      if (!this.currentUser) return;
      try {
        const res = await groupApi.getMyGroups(this.currentUser.id);
        this.$store.commit('SET_MY_GROUPS', res.data || []);
      } catch (e) { console.error('加载群聊失败', e); }
    },
    async initData() {
      if (!this.currentUser) return;
      try {
        const [orgRes, groupRes] = await Promise.all([
          orgApi.getOrgTree(),
          groupApi.getMyGroups(this.currentUser.id)
        ]);
        this.$store.commit('SET_ORG_TREE', orgRes.data || []);
        this.$store.commit('SET_MY_GROUPS', groupRes.data || []);

        // ---- 私聊未读检测 ----
        const sessionRes = await messageApi.getSessions(this.currentUser.id);
        const sessions = sessionRes.data || [];
        this.$store.commit('SET_SESSIONS', sessions);

        const unreadSessions = sessions
          .filter(s => (s.unreadCount || 0) > 0)
          .sort((a, b) => new Date(a.lastMessageTime || 0) - new Date(b.lastMessageTime || 0));

        let totalUnread = unreadSessions.reduce((sum, s) => sum + (s.unreadCount || 0), 0);
        let groupUnreadCount = 0;
        let firstPrivateChatId = null;

        // 兜底：从消息表直接获取未读发送者列表（兼容 session 表未更新的情况）
        try {
          const senderRes = await messageApi.getUnreadSenders(this.currentUser.id);
          const senderIds = senderRes.data || [];
          for (const sid of senderIds) {
            if (!unreadSessions.find(s => s.targetId === sid)) {
              this.openUserChat(sid, '用户', '');
              this.$store.commit('UPDATE_UNREAD', { targetId: sid, count: 1 });
              totalUnread++;
              if (!firstPrivateChatId) firstPrivateChatId = sid;
            }
          }
        } catch (e) { /* 兜底失败不影响主流程 */ }

        // 合并会话中的未读
        unreadSessions.forEach(s => {
          this.openUserChat(s.targetId, s.targetName || '用户', s.targetAvatar || '');
          if (!firstPrivateChatId) firstPrivateChatId = s.targetId;
        });

        if (firstPrivateChatId) {
          this.$store.commit('SET_ACTIVE_CHAT', { chatId: firstPrivateChatId, type: 'user' });
        }

        // ---- 群聊未读检测（maxId + count 双重检测）----
        try {
          const countRes = await groupApi.getMsgCounts(this.currentUser.id);
          const msgCounts = countRes.data || {};
          for (const groupId in msgCounts) {
            const val = msgCounts[groupId];
            const currentCount = (typeof val === 'number') ? val : ((val && val.count) || 0);
            const currentMaxId = (val && val.maxId) || 0;
            const othersCount = (val && val.othersCount) || 0;
            // maxId 检测
            const maxIdKey = 'group_maxid_' + this.currentUser.id + '_' + groupId;
            const storedMaxId = parseInt(localStorage.getItem(maxIdKey) || '0');
            // count 检测（兜底）
            const countKey = 'group_msg_count_' + this.currentUser.id + '_' + groupId;
            const storedCount = parseInt(localStorage.getItem(countKey) || '0');
            // 如果全部新消息都是自己发的，不提醒
            if (othersCount === 0 && currentCount > 0) continue;
            const hasNew = (currentMaxId > 0 && currentMaxId > storedMaxId) ||
                           (currentCount > 0 && currentCount > storedCount);
            if (hasNew) {
              const chatId = 'g_' + groupId;
              this.$store.commit('UPDATE_UNREAD', { targetId: chatId, count: 1 });
              this.openGroupChat(parseInt(groupId));
              groupUnreadCount++;
              totalUnread++;
            }
            // 保存基准值
            if (currentMaxId > storedMaxId) {
              localStorage.setItem(maxIdKey, String(currentMaxId));
            }
            if (currentCount > storedCount) {
              localStorage.setItem(countKey, String(currentCount));
            }
          }
        } catch (e) { console.error('群聊未读检测失败', e); }

        // ---- 统一弹窗提醒 ----
        if (totalUnread > 0) {
          let msg = `您有 ${totalUnread} 条未读消息`;
          if (unreadSessions.length > 0) msg += `（私聊 ${unreadSessions.reduce((s, x) => s + (x.unreadCount||0), 0)} 条`;
          if (groupUnreadCount > 0) msg += `${unreadSessions.length > 0 ? '，' : '（'}群聊 ${groupUnreadCount} 个群有新消息`;
          if (unreadSessions.length > 0 || groupUnreadCount > 0) msg += '）';
          this.$notify({
            title: '未读消息提醒',
            message: msg,
            type: 'warning',
            duration: 5000,
            offset: 80
          });
        }
      } catch (e) { console.error('初始化数据失败:', e); }
    },
    initWebSocket() {
      if (!this.currentUser) return;
      connectWebSocket(this.currentUser.id, (data) => this.handleSocketMessage(data));
    },
    handleSocketMessage(data) {
      switch (data.type) {
        case 'message': this.handleNewMessage(data); break;
        case 'recall': this.handleRecallEvent(data); break;
        case 'onlineStatus': this.$store.commit('UPDATE_USER_STATUS', { userId: data.userId, status: data.status }); break;
      }
    },
    handleRecallEvent(data) {
      this.$store.commit('MARK_MESSAGE_RECALLED', { msgId: data.msgId, recallTime: data.recallTime });
      const chatId = data.groupId ? 'g_' + data.groupId : data.senderId;
      // 清除未读角标
      this.$store.commit('CLEAR_UNREAD', chatId);
      // 撤回群聊消息时同步减少 count key（撤回后 count 变少）
      const uid = this.currentUser ? this.currentUser.id : null;
      if (uid && data.groupId) {
        const countKey = 'group_msg_count_' + uid + '_' + data.groupId;
        const curCount = parseInt(localStorage.getItem(countKey) || '0');
        if (curCount > 0) localStorage.setItem(countKey, String(curCount - 1));
      }
      // 如果撤回的是当前活跃窗口的消息，直接更新 msgList + 同步 store
      if (this.activeChat === chatId && this.$refs.chatWindow) {
        try { this.$refs.chatWindow.markRecalledInList(data.msgId, data.recallTime); } catch (e) {}
        try { this.$refs.chatWindow.appendStoreMessage(); } catch (e) {}
      }
    },
    handleNewMessage(msg) {
      const currentUserId = this.currentUser.id;
      const isGroup = !!msg.groupId;

      // 所有消息都写入 store（包括自己发出的回显）
      this.$store.commit('ADD_MESSAGE', msg);

      // 私聊时用对方ID作为chatId，群聊用 g_+groupId
      const chatId = isGroup ? 'g_' + msg.groupId : (msg.senderId === currentUserId ? msg.receiverId : msg.senderId);

      // 如果消息属于当前活跃窗口，直接推送到 ChatWindow
      if (this.activeChat === chatId && this.$refs.chatWindow) {
        if (msg.senderId === currentUserId) {
          // 自己发的消息：替换本地临时消息为真实消息
          try { this.$refs.chatWindow.replaceTempMessage(msg); } catch (e) {}
        } else {
          try { this.$refs.chatWindow.pushMessage(msg); } catch (e) {}
        }
        // 异步同步 store（双保险）
        this.$nextTick(() => {
          if (this.$refs.chatWindow && this.$refs.chatWindow.appendStoreMessage) {
            this.$refs.chatWindow.appendStoreMessage();
          }
        });
      }

      // 自己发的消息不处理通知（计数已在 ChatWindow 发消息时乐观更新）
      if (msg.senderId === currentUserId) return;

      // 检查窗口是否已打开，未打开则打开
      const windows = this.$store.state.chatWindows;
      const isOpen = windows.some(w => w.chatId === chatId);
      if (!isOpen) {
        if (isGroup) {
          this.openGroupChat(msg.groupId);
        } else {
          this.openUserChat(msg.senderId, msg.senderName || '用户', msg.senderAvatar || '');
        }
      }

      // 非活跃窗口：更新未读数 + 通知提醒（群聊/私聊都提醒）
      if (this.activeChat !== chatId) {
        this.$store.commit('UPDATE_UNREAD', { targetId: chatId, count: 1 });
        this.showNotification(msg);
      } else {
        if (!isGroup) {
          // 私聊且正在活跃窗口：标记已读
          messageApi.markRead(currentUserId, chatId).catch(() => {});
          this.$store.commit('CLEAR_UNREAD', chatId);
        }
      }
    },
    showNotification(msg) {
      if (Notification.permission === 'granted') {
        new Notification('新消息', {
          body: msg.senderName + ': ' + (msg.messageType === 'text' ? msg.content : '[' + msg.messageType + ']'),
          icon: '/favicon.ico'
        });
      } else if (Notification.permission === 'default') {
        Notification.requestPermission();
      }
    },
    openUserChat(userId, nickname, avatar) {
      const chatId = userId;
      const chatKey = [this.currentUser.id, userId].sort((a,b)=>a-b).join('_');
      this.$store.commit('ADD_CHAT_WINDOW', {
        type: 'user', chatId, chatKey,
        title: nickname, avatar,
        data: { id: userId, nickname, avatar }
      });
    },
    openGroupChat(groupId) {
      const chatId = 'g_' + groupId;
      const chatKey = 'g_' + groupId;
      const group = this.$store.state.myGroups.find(g => g.id === groupId);
      this.$store.commit('ADD_CHAT_WINDOW', {
        type: 'group', chatId, chatKey,
        title: group ? group.groupName : '群聊',
        avatar: '',
        data: group || { id: groupId, groupName: '群聊' }
      });
    },
    onSelectUser(user) {
      if (!this.currentUser || user.id === this.currentUser.id) return;
      this.searchKeyword = '';
      this.openUserChat(user.id, user.nickname, user.avatar);
      this.$store.commit('SET_ACTIVE_CHAT', { chatId: user.id, type: 'user' });
    },
    switchChat(chatId, type) {
      this.$store.commit('SET_ACTIVE_CHAT', { chatId, type });
      this.$store.commit('CLEAR_UNREAD', chatId);
      if (type === 'user') {
        messageApi.markRead(this.currentUser.id, chatId).catch(() => {});
      }
    },
    closeChatWindow(chatId, type) {
      this.$store.commit('REMOVE_CHAT_WINDOW', chatId);
    },
    handleSearch() {
      if (!this.searchKeyword.trim()) return;
      this.searchUsers();
    },
    searchUsers() {
      const keyword = this.searchKeyword.trim();
      if (!keyword) return;
      userApi.searchUsers(keyword, this.currentUser.id).then(res => {
        const users = res.data || [];
        if (users.length === 0) {
          this.$message({ message: '未找到匹配的用户', type: 'info', duration: 3000, showClose: true });
          return;
        }
        if (users.length === 1) {
          this.onSelectUser(users[0]);
          this.searchKeyword = '';
          return;
        }
        const userList = users.map(u => u.nickname + ' (' + u.username + ')').join('\n');
        this.$alert(userList, '找到以下用户，请从右侧机构树选择', { confirmButtonText: '知道了' });
      }).catch(() => this.$message.error('搜索失败'));
    },
    clearMsgSearch() {
      this.msgSearchKeyword = '';
      this.msgSearchResults = [];
      this.msgSearchSearched = false;
    },
    async doMsgSearch() {
      const keyword = this.msgSearchKeyword.trim();
      if (!keyword) { this.$message.warning('请输入关键词'); return; }
      this.msgSearchLoading = true;
      this.msgSearchSearched = false;
      try {
        const res = await messageApi.searchMessages(keyword, this.currentUser.id);
        this.msgSearchResults = res.data || [];
        this.msgSearchSearched = true;
      } catch (e) {
        this.$message.error('搜索失败');
      } finally {
        this.msgSearchLoading = false;
      }
    },
    openMsgSearchResult(r) {
      if (r.chatTargetId == null) {
        this.$message.error('无法打开该聊天记录：缺少聊天对象信息');
        return;
      }
      this.showMsgSearchDialog = false;
      this.msgSearchKeyword = '';
      this.msgSearchResults = [];
      this.msgSearchSearched = false;
      const chatId = r.chatType === 'group' ? 'g_' + r.chatTargetId : r.chatTargetId;
      // 打开聊天窗口（如果未打开）
      const windows = this.$store.state.chatWindows;
      const isOpen = windows.some(w => w.chatId === chatId);
      if (!isOpen) {
        if (r.chatType === 'group') {
          this.openGroupChat(r.chatTargetId);
        } else {
          this.openUserChat(r.chatTargetId, r.chatName || '用户', '');
        }
      }
      // 切换到该聊天并传递高亮消息ID
      this.highlightMsgId = r.id;
      this.$store.commit('SET_ACTIVE_CHAT', { chatId, type: r.chatType });
      this.$store.commit('CLEAR_UNREAD', chatId);
      if (r.chatType === 'user') {
        messageApi.markRead(this.currentUser.id, chatId).catch(() => {});
      }
    },
    highlightKeyword(text, keyword) {
      if (!text || !keyword) return text || '';
      const escaped = keyword.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
      return text.replace(new RegExp(escaped, 'gi'), match => `<span class="kw-highlight">${match}</span>`);
    },
    formatMsgTime(t) {
      if (!t) return '';
      const d = new Date(t), now = new Date(), pad = n => String(n).padStart(2,'0');
      const time = pad(d.getHours())+':'+pad(d.getMinutes());
      if (d.toDateString() === now.toDateString()) return time;
      const y = new Date(now); y.setDate(y.getDate()-1);
      if (d.toDateString() === y.toDateString()) return '昨天 '+time;
      return d.getFullYear()+'/'+(d.getMonth()+1)+'/'+d.getDate()+' '+time;
    },
    handleUserCommand(command) {
      if (command === 'logout') this.handleLogout();
      if (command === 'changePassword') { this.showPwdDialog = true; }
      if (command === 'resetPassword') { this.confirmResetPassword(); }
      if (command === 'userManagement') { this.$router.push('/user-management'); }
    },
    confirmResetPassword() {
      this.$confirm('确定将密码重置为初始密码吗？', '重置密码', {
        confirmButtonText: '确定重置', cancelButtonText: '取消', type: 'warning'
      }).then(async () => {
        try {
          await userApi.resetPassword({ userId: this.currentUser.id });
          this.$message.success('密码已重置为初始密码，请妥善保管');
        } catch (e) { this.$message.error('重置失败'); }
      }).catch(() => {});
    },
    handleChangePassword() {
      this.$refs.pwdForm.validate(async (valid) => {
        if (!valid) return;
        this.pwdLoading = true;
        try {
          await userApi.changePassword({
            userId: this.currentUser.id,
            oldPassword: this.pwdForm.oldPassword,
            newPassword: this.pwdForm.newPassword
          });
          this.$message.success('密码修改成功');
          this.showPwdDialog = false;
          this.pwdForm = { oldPassword: '', newPassword: '', confirmPassword: '' };
        } catch (e) { this.$message.error(e.message || '修改失败'); }
        finally { this.pwdLoading = false; }
      });
    },
    handleLogout() {
      disconnectWebSocket();
      this.$store.dispatch('logout');
      this.$router.push('/login');
    }
  },
  created() {
    const userStr = sessionStorage.getItem('chatUser');
    if (userStr) {
      try {
        const user = JSON.parse(userStr);
        this.$store.commit('SET_CURRENT_USER', user);
      } catch (e) { this.$router.push('/login'); return; }
    } else { this.$router.push('/login'); return; }
    this.initData();
    this.initWebSocket();
    if (Notification.permission === 'default') Notification.requestPermission();
  },
  beforeDestroy() { disconnectWebSocket(); }
};
</script>

<style scoped>
.chat-container { width:100%; height:100vh; display:flex; flex-direction:column; background:#f0f2f5; }
.chat-header { height:56px; background:linear-gradient(135deg,#667eea 0%,#764ba2 100%); display:flex; align-items:center; justify-content:space-between; padding:0 20px; color:#fff; flex-shrink:0; }
.header-left .app-name { font-size:18px; font-weight:bold; }
.header-center { flex:1; max-width:360px; margin:0 30px; display:flex; align-items:center; gap:6px; }
.search-btn { flex-shrink:0; }
.header-right { display:flex; align-items:center; gap:16px; }
.user-info { display:flex; align-items:center; gap:8px; cursor:pointer; color:#fff; }
.unread-badge { cursor:pointer; }
.chat-body { flex:1; display:flex; overflow:hidden; }
.chat-left { flex:1; display:flex; flex-direction:column; min-width:0; }
.chat-tabs { height:40px; background:#e8eaed; display:flex; align-items:center; padding:0 8px; gap:2px; overflow-x:auto; flex-shrink:0; }
.chat-tab { padding:6px 12px; background:#fff; border-radius:6px 6px 0 0; cursor:pointer; font-size:13px; white-space:nowrap; display:flex; align-items:center; gap:4px; max-width:160px; overflow:hidden; border:1px solid transparent; }
.chat-tab.active { color:#667eea; font-weight:bold; border-color:#e0e0e0; border-bottom-color:#fff; }
.tab-type-icon { color:#667eea; font-size:14px; }
.tab-close { font-size:12px; padding:2px; border-radius:50%; }
.tab-close:hover { background:#e0e0e0; }

/* 未读消息标签 - 红色闪烁边框 */
.chat-tab.has-unread {
  animation: tab-flash 1.2s ease-in-out infinite;
  border: 1px solid #ff4d4f !important;
  box-shadow: 0 0 6px rgba(255,77,79,0.4);
}
.chat-tab.has-unread .tab-badge >>> .el-badge__content {
  background-color: #ff4d4f;
  animation: badge-pulse 0.8s ease-in-out infinite;
}
@keyframes tab-flash {
  0%, 100% { border-color:#ff4d4f; box-shadow:0 0 6px rgba(255,77,79,0.4); }
  50% { border-color:#ff7875; box-shadow:0 0 12px rgba(255,77,79,0.8); background:#fff1f0; }
}
@keyframes badge-pulse {
  0%, 100% { transform:scale(1); }
  50% { transform:scale(1.2); }
}
.chat-tab.active.has-unread {
  animation:none;
  border-color:#667eea !important;
  box-shadow:none;
}

.no-chat-tip { padding:0 16px; color:#999; font-size:13px; }
.chat-content-area { flex:1; overflow:hidden; background:#fff; }
.no-chat-content { flex:1; display:flex; align-items:center; justify-content:center; background:#fff; }
.empty-placeholder { text-align:center; color:#ccc; }
.empty-placeholder p { margin-top:16px; font-size:16px; }
.chat-right { width:280px; flex-shrink:0; border-left:1px solid #e0e0e0; background:#fff; overflow-y:auto; }

/* 消息搜索按钮 */
.msg-search-btn { flex-shrink:0; background:rgba(255,255,255,0.2); color:#fff; border-color:rgba(255,255,255,0.3); }
.msg-search-btn:hover { background:rgba(255,255,255,0.3); color:#fff; border-color:rgba(255,255,255,0.5); }

/* 搜索聊天记录对话框 */
.msg-search-body { max-height:60vh; overflow-y:auto; }
.msg-search-input { margin-bottom:12px; }
.msg-search-results { display:flex; flex-direction:column; gap:8px; }
.msg-search-item { padding:10px 12px; border:1px solid #e8e8e8; border-radius:8px; cursor:pointer; transition:all 0.2s; }
.msg-search-item:hover { background:#f0f5ff; border-color:#667eea; }
.msg-search-header { display:flex; align-items:center; gap:6px; margin-bottom:4px; }
.msg-search-chat-name { font-size:13px; font-weight:600; color:#333; }
.msg-search-type-tag { font-size:11px; color:#667eea; background:#f0f5ff; padding:1px 6px; border-radius:4px; }
.msg-search-sender { font-size:12px; color:#999; }
.msg-search-content { font-size:14px; color:#555; line-height:1.5; margin-top:2px; overflow:hidden; text-overflow:ellipsis; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; }
.msg-search-time { font-size:11px; color:#bbb; margin-top:4px; }
.msg-search-empty { text-align:center; color:#ccc; padding:30px 0; font-size:14px; }
.kw-highlight { color:#ff4d4f; font-weight:bold; }
</style>
