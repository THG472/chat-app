<template>
  <div class="chat-window">
    <!-- 聊天顶部 -->
    <div class="chat-window-header">
      <span class="target-name">
        <i v-if="chatType === 'group'" class="el-icon-s-grid" style="margin-right:4px;"></i>
        {{ windowTitle }}
      </span>
      <span v-if="chatType === 'user'" :class="['online-indicator', targetUser && targetUser.onlineStatus === 1 ? 'online' : 'offline']">
        {{ targetUser && targetUser.onlineStatus === 1 ? '在线' : '离线' }}
      </span>
      <span v-else class="online-indicator group">群聊</span>
    </div>

    <!-- 消息列表 -->
    <div class="message-list" ref="messageList" @scroll="handleScroll">
      <div
        v-for="msg in msgList"
        :key="msg.id"
        :data-msg-id="msg.id"
        :class="['message-item', msg.senderId === currentUserId ? 'self' : 'other', msg.isRecall === 1 ? 'recalled' : '']">
        <el-avatar v-if="msg.isRecall !== 1" :size="32" icon="el-icon-user-solid" class="msg-avatar"></el-avatar>
        <div v-if="msg.isRecall === 1" class="recall-notice">
          {{ msg.senderName || '用户' }} 撤回了一条消息
          <div class="recall-time">{{ formatRecallTime(msg.recallTime || msg.createTime) }}</div>
        </div>
        <div v-else class="msg-content-wrapper">
          <div v-if="chatType === 'group' && msg.senderId !== currentUserId" class="msg-sender-name">{{ msg.senderName }}</div>
          <!-- 文字 -->
          <div v-if="msg.messageType === 'text'" class="msg-bubble text-bubble" @contextmenu.prevent="showContextMenu($event, msg)">
            <div class="msg-text" v-html="formatContent(msg.content)"></div>
          </div>
          <!-- 图片 -->
          <div v-else-if="msg.messageType === 'image'" class="msg-bubble image-bubble" @contextmenu.prevent="showContextMenu($event, msg)">
            <el-image :src="msg.fileUrl" :preview-src-list="[msg.fileUrl]" fit="contain" class="msg-image" style="max-width:240px;max-height:240px;border-radius:8px;"></el-image>
            <i class="el-icon-download image-download-btn" @click="downloadFile(msg.fileUrl, msg.fileName)" title="下载图片"></i>
          </div>
          <!-- 文件 -->
          <div v-else-if="msg.messageType === 'file'" class="msg-bubble file-bubble" @contextmenu.prevent="showContextMenu($event, msg)">
            <div class="file-info">
              <i class="el-icon-document file-icon"></i>
              <div class="file-detail">
                <a :href="msg.fileUrl" :download="msg.fileName" class="file-name">{{ msg.fileName }}</a>
                <span class="file-size">{{ formatFileSize(msg.fileSize) }}</span>
              </div>
              <i class="el-icon-download download-icon" @click="downloadFile(msg.fileUrl, msg.fileName)"></i>
            </div>
          </div>
          <div class="msg-time">{{ formatTime(msg.createTime) }}</div>
        </div>
      </div>
      <div v-if="msgList.length === 0 && !loadingHistory" class="empty-message">暂无消息</div>
      <div ref="scrollAnchor"></div>
    </div>

    <!-- 右键菜单 -->
    <div v-show="ctxMenu.visible" class="ctx-menu" :style="{ left: ctxMenu.x + 'px', top: ctxMenu.y + 'px' }">
      <div class="ctx-menu-item" @click="openForwardDialog">转发</div>
      <div v-if="ctxMenu.canRecall" class="ctx-menu-item" @click="handleRecall">撤回</div>
    </div>

    <!-- 转发对话框 -->
    <el-dialog title="转发消息" :visible.sync="forwardDialogVisible" width="380px" top="25vh">
      <el-select v-model="forwardTarget" filterable placeholder="搜索并选择用户或群聊" style="width:100%">
        <el-option-group label="用户">
          <el-option v-for="u in allUsers" :key="'u_'+u.id" :label="u.nickname" :value="'u_'+u.id"></el-option>
        </el-option-group>
        <el-option-group label="群聊">
          <el-option v-for="g in allGroups" :key="'g_'+g.id" :label="g.groupName" :value="'g_'+g.id"></el-option>
        </el-option-group>
      </el-select>
      <span slot="footer">
        <el-button @click="forwardDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleForward">转发</el-button>
      </span>
    </el-dialog>

    <!-- 输入区域 -->
    <div class="input-area">
      <div class="toolbar">
        <el-upload class="toolbar-btn" action="" :http-request="handleFileUpload" :show-file-list="false" multiple :limit="MAX_BATCH" :on-exceed="onExceed" :before-upload="f=>beforeFileUpload(f)">
          <span title="发送文件">📁</span>
        </el-upload>
        <el-upload class="toolbar-btn" action="" :http-request="handleImageUpload" :show-file-list="false" multiple :limit="MAX_BATCH" :on-exceed="onExceed" :before-upload="f=>beforeImageUpload(f)" accept="image/*">
          <span title="发送图片">🖼️</span>
        </el-upload>
        <span class="toolbar-btn" title="表情" @click="showEmojiPicker = !showEmojiPicker">😊</span>
      </div>
      <div class="emoji-panel" v-show="showEmojiPicker">
        <span v-for="(emoji, idx) in emojiList" :key="idx" class="emoji-item" @click="insertEmoji(emoji)">{{ emoji }}</span>
      </div>
      <div class="input-wrapper">
        <el-input v-model="inputText" type="textarea" :rows="3" placeholder="输入消息... (Enter发送, Shift+Enter换行)" resize="none" class="msg-input" @keydown.native="handleKeyDown"></el-input>
        <el-button type="primary" size="small" @click="sendTextMessage" class="send-btn">发送</el-button>
      </div>
    </div>
  </div>
</template>

<script>
import { messageApi, fileApi } from '../api';
import { sendMessage } from '../utils/websocket';

export default {
  name: 'ChatWindow',
  props: {
    chatType: { type: String, required: true },
    chatId: { type: [String, Number], required: true },
    highlightMsgId: { type: Number, default: null }
  },
  data() {
    return {
      inputText: '',
      showEmojiPicker: false,
      loadingHistory: false,
      msgList: [],
      emojiList: ['😀','😂','🤣','😊','😍','😘','😜','😎','😢','😡','👍','👎','👏','🙌','💪','🤝','❤️','💔','🔥','⭐','🎉','🎊','🎁','🌹','☕','🍺','🐶','🐱','🌞','🌈','😅','😏','🤔','😴','🥰','🤗','🙏','💯','✅','❌'],
      ctxMenu: { visible: false, x: 0, y: 0, msg: null, canRecall: false },
      forwardDialogVisible: false,
      forwardTarget: '',
      recallDialogVisible: false,
      allUsers: [],
      allGroups: [],
      MAX_BATCH: 5,
      msgPage: 0,
      PAGE_SIZE: 20,
      hasMore: true,
      _scrollingToMsg: false
    };
  },
  computed: {
    currentUserId() { return this.$store.state.currentUser ? this.$store.state.currentUser.id : null; },
    windowTitle() {
      const w = this.$store.state.chatWindows.find(x => x.chatId === this.chatId);
      return w ? w.title : '';
    },
    targetUser() {
      const w = this.$store.state.chatWindows.find(x => x.chatId === this.chatId);
      return w && w.type === 'user' ? w.data : null;
    },
    chatKey() {
      const w = this.$store.state.chatWindows.find(x => x.chatId === this.chatId);
      if (w) return w.chatKey;
      if (this.chatType === 'group') return this.chatId;
      if (this.currentUserId) {
        return [this.currentUserId, this.chatId].sort((a, b) => a - b).join('_');
      }
      return null;
    }
  },
  watch: {
    chatId: { handler() {
      if (this.highlightMsgId) {
        this.loadHistory().then(() => this.scrollToMessage(this.highlightMsgId));
      } else {
        this.loadHistory();
      }
    } },
    highlightMsgId(val) {
      // chatId 监听器已经在加载后调用 scrollToMessage，这里只在 chatId 不变时补充触发
      if (val && this.msgList.length > 0 && !this.loadingHistory && !this._scrollingToMsg) {
        this.$nextTick(() => this.scrollToMessage(val));
      }
    },
    // 同步 store 消息变化（新增、撤回等保留已有分页消息不被覆盖）
    '$store.state.messages': {
      deep: true,
      handler() {
        const key = this.chatKey;
        if (!key) return;
        const storeMsgs = this.$store.state.messages[key];
        if (!storeMsgs || storeMsgs.length === 0) return;
        let changed = false;
        const newList = [...this.msgList];
        // 1) 追加新消息
        for (const sm of storeMsgs) {
          if (!newList.find(m => m.id === sm.id)) {
            newList.push(sm);
            changed = true;
          }
        }
        // 2) 同步修改（撤回等）
        for (let i = 0; i < newList.length; i++) {
          const storeMsg = storeMsgs.find(m => m.id === newList[i].id);
          if (storeMsg && storeMsg.isRecall !== newList[i].isRecall) {
            newList[i] = { ...newList[i], isRecall: storeMsg.isRecall };
            changed = true;
          }
        }
        if (changed) {
          this.msgList = newList;
          this.$nextTick(() => this.scrollToBottom());
        }
      }
    }
  },
  mounted() {
    if (this.highlightMsgId) {
      this.loadHistory().then(() => this.scrollToMessage(this.highlightMsgId));
    } else {
      this.loadHistory();
    }
  },
  methods: {
    async loadHistory() {
      this.msgPage = 0;
      this.hasMore = true;
      await this.loadMore(true);
      // 同步 store 中的撤回状态
      this.appendStoreMessage();
      // 滚动到最新消息
      await new Promise(r => setTimeout(r, 50));
      this.scrollToBottom();
      // 保存当前群聊的消息基准值到 localStorage（用作下次登录未读检测基准）
      if (this.chatType === 'group' && this.msgList.length > 0) {
        const gid = this.chatId.toString().replace('g_', '');
        // maxId 基准
        const maxIdKey = 'group_maxid_' + this.currentUserId + '_' + gid;
        const maxId = Math.max(...this.msgList.map(m => m.id));
        const storedMax = parseInt(localStorage.getItem(maxIdKey) || '0');
        if (maxId > storedMax) localStorage.setItem(maxIdKey, String(maxId));
        // count 基准（兜底）
        const countKey = 'group_msg_count_' + this.currentUserId + '_' + gid;
        const count = this.msgList.filter(m => m.isRecall !== 1).length;
        const storedCnt = parseInt(localStorage.getItem(countKey) || '0');
        if (count > storedCnt) localStorage.setItem(countKey, String(count));
      }
    },
    async loadMore(reset = false) {
      if (!this.currentUserId || !this.chatKey) return;
      if (!reset && (!this.hasMore || this.loadingHistory)) return;
      this.loadingHistory = true;
      const page = reset ? 0 : this.msgPage;
      try {
        let result;
        if (this.chatType === 'group') {
          result = await messageApi.getGroupHistoryPage(this.chatId.toString().replace('g_', ''), page, this.PAGE_SIZE);
        } else {
          result = await messageApi.getHistoryPage(this.currentUserId, this.chatId, page, this.PAGE_SIZE);
        }
        const msgs = result.data || [];
        if (msgs.length < this.PAGE_SIZE) this.hasMore = false;
        // API 返回 DESC 顺序(最新在前), 反转后加入 msgList
        const reversed = [...msgs].reverse();
        if (reset) {
          this.msgList = reversed;
        } else {
          this.msgList = [...reversed, ...this.msgList];
        }
        this.msgPage = page + 1;
      } catch (e) { console.error('加载历史失败', e); }
      finally { this.loadingHistory = false; this.$nextTick(() => this.scrollToBottom()); }
    },
    handleScroll(e) {
      if (e.target.scrollTop === 0 && this.hasMore && !this.loadingHistory) {
        this.loadMore();
      }
    },
    sendTextMessage() {
      const text = this.inputText.trim();
      if (!text) return;
      // 用负数临时 ID 乐观更新本地 msgList（避免依赖异步回调）
      const tempId = -Date.now();
      const localMsg = {
        id: tempId,
        senderId: this.currentUserId,
        content: text,
        messageType: 'text',
        createTime: new Date().toISOString(),
        isRecall: 0,
        isRead: 0
      };
      const msg = { type: 'message', content: text, messageType: 'text' };
      if (this.chatType === 'group') {
        msg.groupId = parseInt(this.chatId.toString().replace('g_', ''));
        localMsg.groupId = msg.groupId;
        // 乐观递增基准值（+1），防止自己发消息后刷新误提醒
        const maxIdKey = 'group_maxid_' + this.currentUserId + '_' + msg.groupId;
        const oldMaxId = parseInt(localStorage.getItem(maxIdKey) || '0');
        localStorage.setItem(maxIdKey, String(oldMaxId + 1));
        const countKey = 'group_msg_count_' + this.currentUserId + '_' + msg.groupId;
        const oldCount = parseInt(localStorage.getItem(countKey) || '0');
        localStorage.setItem(countKey, String(oldCount + 1));
      } else {
        msg.receiverId = this.chatId;
        localMsg.receiverId = this.chatId;
      }
      // 立即追加到本地显示，不等 WebSocket 回声
      localMsg.senderName = '我';
      this.msgList = [...this.msgList, localMsg];
      this.inputText = '';
      this.showEmojiPicker = false;
      this.$nextTick(() => this.scrollToBottom());
      sendMessage(msg);
    },
    handleKeyDown(e) {
      if (e.keyCode === 13 && !e.shiftKey) { e.preventDefault(); this.sendTextMessage(); }
    },
    insertEmoji(emoji) { this.inputText += emoji; this.showEmojiPicker = false; },
    // 右键菜单
    showContextMenu(e, msg) {
      const canRecall = msg.senderId === this.currentUserId &&
        (Date.now() - new Date(msg.createTime).getTime()) < 3 * 60 * 1000;
      this.ctxMenu = { visible: true, x: e.clientX, y: e.clientY, msg, canRecall };
      document.addEventListener('click', this.closeContextMenu, { once: true });
    },
    closeContextMenu() { this.ctxMenu.visible = false; },
    async handleRecall() {
      if (!this.ctxMenu.canRecall) return;
      const msg = this.ctxMenu.msg;
      this.ctxMenu.visible = false;
      try {
        await messageApi.recallMessage(msg.id, this.currentUserId);
        this.$store.commit('MARK_MESSAGE_RECALLED', { msgId: msg.id, recallTime: new Date().toISOString() });
        // 同步更新本地 msgList
        const idx = this.msgList.findIndex(m => m.id === msg.id);
        if (idx >= 0) {
          const updated = [...this.msgList];
          updated[idx] = { ...updated[idx], isRecall: 1, recallTime: new Date().toISOString() };
          this.msgList = updated;
        }
        this.$message.success('已撤回');
      } catch (e) { this.$message.error(e.message || '撤回失败'); }
    },
    openForwardDialog() {
      this.ctxMenu.visible = false;
      this.forwardTarget = '';
      this.forwardDialogVisible = true;
      // 加载用户列表
      if (this.allUsers.length === 0) {
        import('../api').then(m => m.userApi.searchUsers('', this.currentUserId)).then(res => {
          this.allUsers = (res.data || []).filter(u => u.id !== this.currentUserId);
        }).catch(() => {});
      }
      this.allGroups = this.$store.state.myGroups || [];
    },
    handleForward() {
      if (!this.forwardTarget) { this.$message.warning('请选择转发目标'); return; }
      const msg = this.ctxMenu.msg;
      const forwardMsg = { type: 'message', content: msg.content || '', messageType: msg.messageType };
      if (msg.fileUrl) { forwardMsg.fileUrl = msg.fileUrl; forwardMsg.fileName = msg.fileName; forwardMsg.fileSize = msg.fileSize; }
      const [type, id] = this.forwardTarget.split('_');
      if (type === 'g') { forwardMsg.groupId = parseInt(id); }
      else { forwardMsg.receiverId = parseInt(id); }
      sendMessage(forwardMsg);
      this.forwardDialogVisible = false;
      this.$message.success('已转发');
    },
    async handleFileUpload(options) {
      try {
        const res = await fileApi.uploadFile(options.file);
        if (res.data) {
          const msg = { type: 'message', content: '', messageType: 'file', fileUrl: res.data.fileUrl, fileName: res.data.fileName, fileSize: res.data.fileSize };
          if (this.chatType === 'group') { msg.groupId = parseInt(this.chatId.toString().replace('g_', '')); }
          else { msg.receiverId = this.chatId; }
          sendMessage(msg);
          this.$nextTick(() => this.scrollToBottom());
        }
      } catch (e) { this.$message.error('文件上传失败'); }
    },
    async handleImageUpload(options) {
      try {
        const res = await fileApi.uploadImage(options.file);
        if (res.data) {
          const msg = { type: 'message', content: '', messageType: 'image', fileUrl: res.data.fileUrl, fileName: res.data.fileName, fileSize: res.data.fileSize };
          if (this.chatType === 'group') { msg.groupId = parseInt(this.chatId.toString().replace('g_', '')); }
          else { msg.receiverId = this.chatId; }
          sendMessage(msg);
          this.$nextTick(() => this.scrollToBottom());
        }
      } catch (e) { this.$message.error('图片上传失败'); }
    },
    onExceed(files, fileList) { this.$message.warning(`最多只能选择 ${this.MAX_BATCH} 个文件`); },
    beforeFileUpload(file) { return file.size <= 50 * 1024 * 1024 || (this.$message.error('文件不能超过50MB'), false); },
    beforeImageUpload(file) { return (file.type.startsWith('image/') || (this.$message.error('只能上传图片'), false)) && (file.size <= 10 * 1024 * 1024 || (this.$message.error('图片不能超过10MB'), false)); },
    downloadFile(url, name) { const a = document.createElement('a'); a.href = url; a.download = name || ''; a.click(); },
    formatContent(c) { if (!c) return ''; let t = c.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;'); t = t.replace(/(https?:\/\/[^\s]+)/g,'<a href="$1" target="_blank">$1</a>'); return t.replace(/\n/g,'<br/>'); },
    // 直接在 msgList 中标记撤回（不依赖 store）
    markRecalledInList(msgId, recallTime) {
      const idx = this.msgList.findIndex(m => m.id === msgId);
      if (idx >= 0) {
        const updated = [...this.msgList];
        updated[idx] = { ...updated[idx], isRecall: 1, recallTime: recallTime || updated[idx].recallTime };
        this.msgList = updated;
      }
    },
    // 直接推送到 msgList（不依赖 store，用于自己发的消息回声）
    pushMessage(msg) {
      if (!this.msgList.find(m => m.id === msg.id)) {
        this.msgList = [...this.msgList, msg];
        this.$nextTick(() => this.scrollToBottom());
      }
    },
    // 替换临时消息为真实消息（用于乐观更新）
    replaceTempMessage(realMsg) {
      // 找到自己刚发的临时消息（临时ID为负数且content相同）
      const idx = this.msgList.findIndex(m => m.id < 0 && m.senderId === realMsg.senderId && m.content === realMsg.content);
      if (idx >= 0) {
        const updated = [...this.msgList];
        updated[idx] = { ...realMsg, senderName: updated[idx].senderName };
        this.msgList = updated;
      }
    },
    // 从 store 同步新消息到 msgList（被 Chat.vue 主动调用，绕过 deep watcher 的时序问题）
    appendStoreMessage() {
      const key = this.chatKey;
      if (!key) return;
      const storeMsgs = this.$store.state.messages[key];
      if (!storeMsgs || storeMsgs.length === 0) return;
      let changed = false;
      const newList = [...this.msgList];
      for (const sm of storeMsgs) {
        if (!newList.find(m => m.id === sm.id)) {
          newList.push(sm);
          changed = true;
        }
      }
      for (let i = 0; i < newList.length; i++) {
        const storeMsg = storeMsgs.find(m => m.id === newList[i].id);
        if (storeMsg && storeMsg.isRecall !== newList[i].isRecall) {
          newList[i] = { ...newList[i], isRecall: storeMsg.isRecall };
          changed = true;
        }
      }
      if (changed) {
        this.msgList = newList;
        this.$nextTick(() => this.scrollToBottom());
      }
    },
    formatTime(t) {
      if (!t) return '';
      const d = new Date(t), now = new Date(), pad = n => String(n).padStart(2,'0');
      const time = pad(d.getHours())+':'+pad(d.getMinutes());
      if (d.toDateString() === now.toDateString()) return time;
      const y = new Date(now); y.setDate(y.getDate()-1);
      if (d.toDateString() === y.toDateString()) return '昨天 '+time;
      return d.getFullYear()+'/'+(d.getMonth()+1)+'/'+d.getDate()+' '+time;
    },
    formatRecallTime(t) {
      if (!t) return '';
      const d = new Date(t), now = new Date(), pad = n => String(n).padStart(2,'0');
      const time = pad(d.getHours())+':'+pad(d.getMinutes());
      const y = new Date(now); y.setDate(y.getDate()-1);
      if (d.toDateString() === now.toDateString()) return time;
      if (d.toDateString() === y.toDateString()) return '昨天 '+time;
      return d.getFullYear()+'/'+(d.getMonth()+1)+'/'+d.getDate()+' '+time;
    },
    formatFileSize(s) { if (!s) return ''; if (s < 1024) return s+' B'; if (s < 1048576) return (s/1024).toFixed(1)+' KB'; return (s/1048576).toFixed(1)+' MB'; },
    scrollToBottom() {
      const anchor = this.$refs.scrollAnchor;
      if (anchor) anchor.scrollIntoView();
    },
    async scrollToMessage(msgId) {
      if (this._scrollingToMsg) return;
      this._scrollingToMsg = true;
      try {
        // 不断加载更多历史，直到找到目标消息（最多加载 10 页 = 200 条）
        let found = this.msgList.find(m => m.id === msgId);
        let maxPages = 10;
        while (!found && this.hasMore && this.msgPage < maxPages) {
          await this.loadMore();
          found = this.msgList.find(m => m.id === msgId);
        }
        if (found) {
          this.$nextTick(() => {
            const el = this.$el.querySelector(`[data-msg-id="${msgId}"]`);
            if (el) {
              el.scrollIntoView({ block: 'center', behavior: 'auto' });
              el.classList.add('msg-highlight');
              setTimeout(() => el.classList.remove('msg-highlight'), 2500);
            }
          });
        } else {
          this.scrollToBottom();
        }
      } finally {
        this._scrollingToMsg = false;
      }
    }
  }
};
</script>

<style scoped>
.chat-window { display:flex; flex-direction:column; height:100%; background:#f7f8fa; }
.chat-window-header { padding:12px 16px; background:#fff; border-bottom:1px solid #e8e8e8; display:flex; align-items:center; gap:8px; flex-shrink:0; }
.target-name { font-size:15px; font-weight:600; color:#333; }
.online-indicator { font-size:12px; padding:1px 8px; border-radius:10px; }
.online-indicator.online { color:#52c41a; background:#f6ffed; border:1px solid #b7eb8f; }
.online-indicator.offline { color:#999; background:#f5f5f5; border:1px solid #d9d9d9; }
.online-indicator.group { color:#667eea; background:#f0f5ff; border:1px solid #adc6ff; }
.message-list { flex:1; overflow-y:auto; padding:16px; display:flex; flex-direction:column; gap:16px; }
.message-item { display:flex; gap:10px; max-width:70%; }
.message-item.self { align-self:flex-end; flex-direction:row-reverse; }
.message-item.other { align-self:flex-start; }
.msg-avatar { flex-shrink:0; margin-top:18px; }
.msg-content-wrapper { display:flex; flex-direction:column; }
.message-item.self .msg-content-wrapper { align-items:flex-end; }
.message-item.other .msg-content-wrapper { align-items:flex-start; }
.msg-sender-name { font-size:12px; color:#999; margin-bottom:2px; padding:0 4px; }
.msg-bubble { padding:10px 14px; border-radius:12px; font-size:14px; line-height:1.6; word-break:break-word; }
.message-item.self .text-bubble { background:linear-gradient(135deg,#667eea,#764ba2); color:#fff; border-bottom-right-radius:4px; }
.message-item.other .text-bubble { background:#fff; color:#333; border-bottom-left-radius:4px; box-shadow:0 1px 3px rgba(0,0,0,0.08); }
.image-bubble { padding:4px; background:transparent; position:relative; }
.image-bubble:hover .image-download-btn { opacity:1; }
.image-download-btn { position:absolute; bottom:8px; right:8px; font-size:18px; color:#fff; background:rgba(0,0,0,0.5); border-radius:50%; padding:4px; cursor:pointer; opacity:0; transition:opacity 0.2s; }
.image-download-btn:hover { background:rgba(0,0,0,0.7); }
.file-bubble { background:#fff; padding:10px 14px; border-radius:10px; box-shadow:0 1px 3px rgba(0,0,0,0.08); }
.file-info { display:flex; align-items:center; gap:10px; }
.file-icon { font-size:24px; color:#667eea; }
.file-detail { display:flex; flex-direction:column; flex:1; }
.file-name { color:#333; font-size:13px; max-width:180px; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; }
.file-size { font-size:11px; color:#999; }
.download-icon { font-size:18px; color:#999; cursor:pointer; }
.download-icon:hover { color:#667eea; }
.msg-time { font-size:11px; color:#bbb; margin-top:4px; padding:0 4px; }
.empty-message { text-align:center; color:#ccc; margin-top:60px; font-size:14px; }
.input-area { border-top:1px solid #e8e8e8; background:#fff; flex-shrink:0; }
.toolbar { display:flex; gap:12px; padding:8px 12px 0; }
.toolbar-btn { font-size:20px; color:#999; cursor:pointer; transition:color 0.2s; line-height:1; }
.toolbar-btn:hover { color:#667eea; }
.emoji-panel { display:flex; flex-wrap:wrap; gap:4px; padding:8px 12px; border-top:1px solid #f0f0f0; max-height:150px; overflow-y:auto; }
.emoji-item { font-size:22px; cursor:pointer; padding:4px; border-radius:4px; transition:background 0.2s; }
.emoji-item:hover { background:#f0f0f0; }
.input-wrapper { display:flex; gap:10px; padding:8px 12px 12px; align-items:flex-end; }
.msg-input { flex:1; }
.send-btn { margin-bottom:2px; }

/* 右键菜单 */
.ctx-menu {
  position:fixed; z-index:9999; background:#fff; border-radius:6px;
  box-shadow:0 2px 12px rgba(0,0,0,0.15); padding:4px 0; min-width:80px;
}
.ctx-menu-item {
  padding:8px 16px; font-size:13px; color:#333; cursor:pointer; user-select:none;
}
.ctx-menu-item:hover { background:#f0f5ff; color:#667eea; }
.ctx-menu-disabled { color:#ccc !important; cursor:not-allowed !important; }
.ctx-menu-disabled:hover { background:#fff !important; color:#ccc !important; }
.recall-notice { font-size:12px; color:#999; width:100%; text-align:center; padding:6px 0; }
.recall-notice .recall-time { font-size:11px; color:#bbb; margin-top:2px; }
.message-item.recalled { max-width:100%; justify-content:center; }

/* 搜索跳转高亮闪烁 */
.msg-highlight {
  animation: msg-highlight-fade 2.5s ease-out;
}
@keyframes msg-highlight-fade {
  0% { background: rgba(255, 255, 0, 0.5); border-radius: 8px; padding: 4px 0; }
  100% { background: transparent; padding: 0; }
}
</style>
