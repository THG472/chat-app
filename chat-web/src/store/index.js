import Vue from 'vue';
import Vuex from 'vuex';

Vue.use(Vuex);

export default new Vuex.Store({
  state: {
    currentUser: null,
    chatWindows: [],       // 打开的聊天窗口 [{type:'user', userId, user} / {type:'group', groupId, group}]
    activeChat: null,       // 当前激活的聊天窗口标识 (用户id 或 g_群id)
    activeChatType: null,   // 'user' 或 'group'
    sessions: [],
    orgTree: [],
    myGroups: [],           // 我加入的群聊
    messages: {},
    unreadMap: {}
  },
  getters: {
    currentUser: state => state.currentUser,
    chatWindows: state => state.chatWindows,
    activeChat: state => state.activeChat,
    activeChatType: state => state.activeChatType,
    sessions: state => state.sessions,
    orgTree: state => state.orgTree,
    myGroups: state => state.myGroups,
    getMessages: state => (chatKey) => {
      return state.messages[chatKey] || [];
    },
    getUnreadCount: state => targetId => state.unreadMap[targetId] || 0,
    // 获取当前窗口的聊天key，用于加载/存储消息
    activeChatKey: state => {
      if (!state.activeChat) return null;
      const win = state.chatWindows.find(w => w.chatId === state.activeChat);
      return win ? win.chatKey : null;
    }
  },
  mutations: {
    SET_CURRENT_USER(state, user) {
      state.currentUser = user;
    },
    SET_ORG_TREE(state, tree) {
      state.orgTree = tree;
    },
    SET_MY_GROUPS(state, groups) {
      state.myGroups = groups;
    },
    ADD_CHAT_WINDOW(state, { type, chatId, chatKey, title, avatar, data }) {
      const exists = state.chatWindows.find(w => w.chatId === chatId);
      if (!exists) {
        state.chatWindows.push({ type, chatId, chatKey, title, avatar, data });
      }
    },
    REMOVE_CHAT_WINDOW(state, chatId) {
      const idx = state.chatWindows.findIndex(w => w.chatId === chatId);
      if (idx > -1) state.chatWindows.splice(idx, 1);
      if (state.activeChat === chatId) {
        const next = state.chatWindows[state.chatWindows.length - 1];
        state.activeChat = next ? next.chatId : null;
        state.activeChatType = next ? next.type : null;
      }
    },
    SET_ACTIVE_CHAT(state, { chatId, type }) {
      state.activeChat = chatId;
      state.activeChatType = type;
    },
    SET_SESSIONS(state, sessions) {
      state.sessions = sessions;
      sessions.forEach(s => {
        Vue.set(state.unreadMap, s.targetId, s.unreadCount || 0);
      });
    },
    ADD_MESSAGE(state, message) {
      const key = message.groupId
        ? 'g_' + message.groupId
        : getChatKey(message.senderId, message.receiverId);
      if (!state.messages[key]) {
        Vue.set(state.messages, key, []);
      }
      state.messages[key].push(message);
    },
    MARK_MESSAGE_RECALLED(state, { msgId, recallTime }) {
      // 遍历所有消息找到对应 ID 标记撤回
      for (const key in state.messages) {
        const list = state.messages[key];
        for (let i = 0; i < list.length; i++) {
          if (list[i].id === msgId) {
            Vue.set(list, i, { ...list[i], isRecall: 1, recallTime: recallTime || list[i].recallTime });
            return;
          }
        }
      }
    },
    SET_MESSAGES(state, { chatKey, messages }) {
      Vue.set(state.messages, chatKey, messages);
    },
    UPDATE_UNREAD(state, { targetId, count }) {
      const current = state.unreadMap[targetId] || 0;
      Vue.set(state.unreadMap, targetId, count === 0 ? 0 : current + count);
    },
    CLEAR_UNREAD(state, targetId) {
      Vue.set(state.unreadMap, targetId, 0);
    },
    CLEAR_ALL(state) {
      state.currentUser = null;
      state.chatWindows = [];
      state.activeChat = null;
      state.activeChatType = null;
      state.sessions = [];
      state.messages = {};
      state.unreadMap = {};
      state.myGroups = [];
    },
    UPDATE_USER_STATUS(state, { userId, status }) {
      const updateInTree = (nodes) => {
        for (const node of nodes) {
          if (node.users) {
            const user = node.users.find(u => u.id === userId);
            if (user) user.onlineStatus = status;
          }
          if (node.children) updateInTree(node.children);
        }
      };
      updateInTree(state.orgTree);
    }
  },
  actions: {
    login({ commit }, user) {
      sessionStorage.setItem('chatUser', JSON.stringify(user));
      commit('SET_CURRENT_USER', user);
    },
    logout({ commit }) {
      sessionStorage.removeItem('chatUser');
      commit('CLEAR_ALL');
    }
  }
});

function getChatKey(a, b) {
  const ids = [a, b].sort((x, y) => x - y);
  return ids[0] + '_' + ids[1];
}
