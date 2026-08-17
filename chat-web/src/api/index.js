import axios from 'axios';
import { Message } from 'element-ui';

const request = axios.create({
  baseURL: '/chat-server/api',
  timeout: 15000
});

request.interceptors.response.use(
  response => {
    const res = response.data;
    if (res.code !== 200) {
      Message.error(res.msg || '请求失败');
      return Promise.reject(new Error(res.msg || '请求失败'));
    }
    return res;
  },
  error => {
    Message.error('网络错误，请稍后重试');
    return Promise.reject(error);
  }
);

// 用户相关
export const userApi = {
  login: (data) => request.post('/user/login', data),
  getUserInfo: (userId) => request.get('/user/info', { params: { userId } }),
  searchUsers: (keyword, userId) => request.get('/user/search', { params: { keyword, userId } }),
  changePassword: (data) => request.post('/user/changePassword', data),
  resetPassword: (data) => request.post('/user/resetPassword', data),
  register: (data) => request.post('/user/register', data),
  adminGetUsers: (adminId) => request.get('/user/admin/list', { params: { adminId } }),
  adminGetUsersPaged: (adminId, status, page, size) => request.get('/user/admin/listPaged', { params: { adminId, status, page, size } }),
  adminUpdateUser: (data) => request.post('/user/admin/updateUser', data),
  adminResetPassword: (data) => request.post('/user/admin/resetPassword', data),
  adminSetRole: (data) => request.post('/user/admin/setRole', data)
};

// 机构相关
export const orgApi = {
  getOrgTree: () => request.get('/org/tree')
};

// 消息相关
export const messageApi = {
  getHistory: (userId, targetId) => request.get('/message/history', { params: { userId, targetId } }),
  getHistoryPage: (userId, targetId, page, size) => request.get('/message/historyPage', { params: { userId, targetId, page, size } }),
  getGroupHistory: (groupId) => request.get('/message/groupHistory', { params: { groupId } }),
  getGroupHistoryPage: (groupId, page, size) => request.get('/message/groupHistoryPage', { params: { groupId, page, size } }),
  markRead: (userId, targetId) => request.post('/message/markRead', null, { params: { userId, targetId } }),
  getSessions: (userId) => request.get('/message/sessions', { params: { userId } }),
  getUnreadCount: (userId) => request.get('/message/unread', { params: { userId } }),
  getUnreadSenders: (userId) => request.get('/message/unreadSenders', { params: { userId } }),
  recallMessage: (msgId, userId) => request.post('/message/recall', null, { params: { msgId, userId } }),
  searchMessages: (keyword, userId) => request.get('/message/searchMessages', { params: { keyword, userId } })
};

// 群聊相关
export const groupApi = {
  getMyGroups: (userId) => request.get('/group/my', { params: { userId } }),
  getMembers: (groupId) => request.get('/group/members', { params: { groupId } }),
  createGroup: (data) => request.post('/group/create', data),
  getMsgCounts: (userId) => request.get('/group/msgCounts', { params: { userId } }),
  updateGroup: (data) => request.post('/group/update', data),
  deleteGroup: (data) => request.post('/group/delete', data),
  updateMembers: (data) => request.post('/group/updateMembers', data)
};

// 文件相关
export const fileApi = {
  uploadFile: (file) => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('type', 'file');
    return request.post('/file/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
  },
  uploadImage: (file) => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('type', 'image');
    return request.post('/file/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
  }
};

export default request;
