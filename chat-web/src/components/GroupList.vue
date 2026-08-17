<template>
  <div class="group-list-container">
    <div class="group-header">
      <span class="group-title">我的群聊</span>
      <el-button size="mini" type="primary" plain @click="showCreateDialog = true">+</el-button>
    </div>
    <div class="group-body">
      <div v-for="g in myGroups" :key="g.id" class="group-wrapper">
        <div class="group-item" @click="openGroup(g)">
          <span class="expand-icon" @click.stop="toggleExpand(g.id)">
            <i :class="expandedMap[g.id] ? 'el-icon-arrow-down' : 'el-icon-arrow-right'"></i>
          </span>
          <el-avatar :size="26" icon="el-icon-user-solid" class="group-avatar"></el-avatar>
          <span class="group-name">{{ g.groupName }}</span>
          <span class="member-count" v-if="memberCountMap[g.id]">{{ memberCountMap[g.id] }}人</span>
          <!-- 群主操作按钮 -->
          <span v-if="g.ownerId === currentUserId" class="group-actions" @click.stop>
            <i class="el-icon-edit" title="修改群名" @click="showEditDialog(g)"></i>
            <i class="el-icon-delete" title="删除群聊" @click="confirmDelete(g)"></i>
          </span>
        </div>
        <!-- 展开的成员列表 -->
        <div v-show="expandedMap[g.id]" class="member-list">
          <div v-for="m in membersMap[g.id]" :key="m.userId" class="member-item">
            <span class="member-dot" :class="m.onlineStatus === 1 ? 'online' : 'offline'"></span>
            <el-avatar :size="22" icon="el-icon-user-solid" class="member-avatar"></el-avatar>
            <span class="member-name">{{ m.nickname || '用户' }}</span>
            <span class="member-role" v-if="m.role === 2">群主</span>
            <span class="member-role" v-else-if="m.role === 1">管理员</span>
          </div>
          <div v-if="loadingMembers[g.id]" class="member-loading">加载中...</div>
          <div v-else-if="!membersMap[g.id] || membersMap[g.id].length === 0" class="member-loading">暂无成员</div>
        </div>
      </div>
      <div v-if="!myGroups || myGroups.length === 0" class="no-group">暂未加入群聊</div>
    </div>

    <!-- 创建群聊对话框 -->
    <el-dialog title="创建群聊" :visible.sync="showCreateDialog" width="420px" top="25vh">
      <el-form :model="groupForm" label-position="top">
        <el-form-item label="群聊名称">
          <el-input v-model="groupForm.groupName" placeholder="请输入群聊名称" maxlength="30"></el-input>
        </el-form-item>
        <el-form-item label="选择成员">
          <el-select v-model="groupForm.memberIds" multiple filterable placeholder="搜索并选择成员" style="width:100%">
            <el-option v-for="u in allUsers" :key="u.id"
              :label="u.nickname + ' (' + u.username + ')  - ' + (userDeptMap[u.id] || '')"
              :value="u.id">
            </el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="handleCreateGroup">创建</el-button>
      </span>
    </el-dialog>

    <!-- 修改群聊对话框 -->
    <el-dialog title="修改群聊" :visible.sync="showEditDialogVisible" width="460px" top="15vh">
      <el-form label-position="top">
        <el-form-item label="群聊名称">
          <el-input v-model="editGroupName" placeholder="请输入新的群聊名称" maxlength="30"></el-input>
        </el-form-item>
        <el-form-item label="管理成员">
          <el-select v-model="editMemberIds" multiple filterable placeholder="搜索并添加/移除成员" style="width:100%">
            <el-option v-for="u in allUsers" :key="u.id"
              :label="u.nickname + ' (' + u.username + ')  - ' + (userDeptMap[u.id] || '')"
              :value="u.id">
            </el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="showEditDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="editing" @click="handleEditGroup">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { mapState } from 'vuex';
import { groupApi, userApi } from '../api';

export default {
  name: 'GroupList',
  props: {
    currentUserId: { type: Number, required: true }
  },
  data() {
    return {
      showCreateDialog: false,
      creating: false,
      editing: false,
      allUsers: [],
      groupForm: { groupName: '', memberIds: [] },
      expandedMap: {},
      membersMap: {},
      memberCountMap: {},
      loadingMembers: {},
      showEditDialogVisible: false,
      editGroupId: null,
      editGroupName: '',
      editMemberIds: []
    };
  },
  computed: {
    ...mapState(['myGroups', 'orgTree']),
    userDeptMap() {
      const map = {};
      const walk = (nodes, dept) => {
        for (const node of nodes) {
          const deptName = dept ? dept + '/' + node.orgName : node.orgName;
          if (node.users) node.users.forEach(u => { map[u.id] = deptName; });
          if (node.children) walk(node.children, deptName);
        }
      };
      walk(this.orgTree, '');
      return map;
    }
  },
  methods: {
    openGroup(group) {
      const chatId = 'g_' + group.id;
      const chatKey = 'g_' + group.id;
      this.$store.commit('ADD_CHAT_WINDOW', {
        type: 'group', chatId, chatKey,
        title: group.groupName, avatar: '', data: group
      });
      this.$store.commit('SET_ACTIVE_CHAT', { chatId, type: 'group' });
    },
    async toggleExpand(groupId) {
      this.expandedMap = { ...this.expandedMap, [groupId]: !this.expandedMap[groupId] };
      if (this.expandedMap[groupId] && !this.membersMap[groupId]) {
        this.loadingMembers = { ...this.loadingMembers, [groupId]: true };
        try {
          const res = await groupApi.getMembers(groupId);
          const members = res.data || [];
          this.membersMap = { ...this.membersMap, [groupId]: members };
          this.memberCountMap = { ...this.memberCountMap, [groupId]: members.length };
        } catch (e) { console.error('加载群成员失败', e); }
        finally { this.loadingMembers = { ...this.loadingMembers, [groupId]: false }; }
      }
    },
    async showEditDialog(group) {
      this.editGroupId = group.id;
      this.editGroupName = group.groupName;
      this.showEditDialogVisible = true;
      // 加载当前成员（排除群主自己）
      if (!this.membersMap[group.id]) {
        this.loadingMembers = { ...this.loadingMembers, [group.id]: true };
        try {
          const res = await groupApi.getMembers(group.id);
          const members = res.data || [];
          this.membersMap = { ...this.membersMap, [group.id]: members };
          this.memberCountMap = { ...this.memberCountMap, [group.id]: members.length };
        } catch (e) { console.error('加载群成员失败', e); }
        finally { this.loadingMembers = { ...this.loadingMembers, [group.id]: false }; }
      }
      const members = this.membersMap[group.id] || [];
      this.editMemberIds = members.filter(m => m.userId !== this.currentUserId).map(m => m.userId);
    },
    async handleEditGroup() {
      if (!this.editGroupName.trim()) { this.$message.warning('群聊名称不能为空'); return; }
      this.editing = true;
      try {
        await groupApi.updateGroup({ groupId: this.editGroupId, userId: this.currentUserId, groupName: this.editGroupName });
        await groupApi.updateMembers({ groupId: this.editGroupId, userId: this.currentUserId, memberIds: this.editMemberIds });
        this.$message.success('修改成功');
        this.showEditDialogVisible = false;
        // 清除成员缓存以便下次重新加载
        this.membersMap = { ...this.membersMap, [this.editGroupId]: null };
        this.$emit('refresh-groups');
        // 同步更新已打开窗口的标题
        const chatId = 'g_' + this.editGroupId;
        this.$store.state.chatWindows.forEach(w => {
          if (w.chatId === chatId) w.title = this.editGroupName;
        });
      } catch (e) { this.$message.error('修改失败'); }
      finally { this.editing = false; }
    },
    confirmDelete(group) {
      this.$confirm(`确定删除群聊"${group.groupName}"吗？所有成员将无法再访问该群聊。`, '警告', {
        confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning'
      }).then(() => this.handleDeleteGroup(group)).catch(() => {});
    },
    async handleDeleteGroup(group) {
      try {
        await groupApi.deleteGroup({ groupId: group.id, userId: this.currentUserId });
        this.$message.success('群聊已删除');
        // 清除 localStorage 中的群聊消息计数
        localStorage.removeItem('group_msg_count_' + this.currentUserId + '_' + group.id);
        // 清除 store 中的未读
        const chatId = 'g_' + group.id;
        this.$store.commit('CLEAR_UNREAD', chatId);
        // 关闭群聊窗口
        this.$store.commit('REMOVE_CHAT_WINDOW', chatId);
        // 删除群聊消息缓存
        this.$store.state.messages['g_' + group.id] = [];
        // 重新加载群聊列表
        this.$emit('refresh-groups');
      } catch (e) { this.$message.error('删除失败'); }
    },
    async handleCreateGroup() {
      if (!this.groupForm.groupName.trim()) { this.$message.warning('请输入群聊名称'); return; }
      this.creating = true;
      try {
        const res = await groupApi.createGroup({
          groupName: this.groupForm.groupName, ownerId: this.currentUserId, memberIds: this.groupForm.memberIds
        });
        if (res.data) {
          this.$message.success('创建成功');
          this.showCreateDialog = false;
          this.groupForm = { groupName: '', memberIds: [] };
          this.$emit('refresh-groups');
        }
      } catch (e) { this.$message.error('创建失败'); }
      finally { this.creating = false; }
    },
    async loadAllUsers() {
      try {
        const res = await userApi.searchUsers('', this.currentUserId);
        this.allUsers = (res.data || []).filter(u => u.id !== this.currentUserId);
      } catch (e) { console.error('加载用户列表失败'); }
    }
  },
  created() { this.loadAllUsers(); }
};
</script>

<style scoped>
.group-list-container { border-bottom:1px solid #e8e8e8; }
.group-header { display:flex; align-items:center; justify-content:space-between; padding:10px 16px; }
.group-title { font-size:14px; font-weight:bold; color:#333; }
.group-body { padding:0 8px 8px; }
.group-wrapper { margin-bottom:2px; }
.group-item { display:flex; align-items:center; gap:6px; padding:7px 10px 7px 6px; border-radius:6px; cursor:pointer; transition:background 0.15s; }
.group-item:hover { background:#f0f5ff; }
.expand-icon { width:14px; text-align:center; font-size:12px; color:#999; flex-shrink:0; cursor:pointer; }
.group-avatar { flex-shrink:0; }
.group-name { font-size:13px; color:#333; flex:1; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; }
.member-count { font-size:11px; color:#bbb; flex-shrink:0; }
.group-actions { flex-shrink:0; display:flex; gap:2px; opacity:0; transition:opacity 0.15s; }
.group-item:hover .group-actions { opacity:1; }
.group-actions i { font-size:14px; color:#999; padding:2px; border-radius:3px; }
.group-actions i:hover { color:#667eea; background:#e6f0ff; }
.member-list { padding:2px 0 4px 30px; }
.member-item { display:flex; align-items:center; gap:6px; padding:5px 8px; border-radius:4px; font-size:12px; }
.member-item:hover { background:#f5f5f5; }
.member-dot { width:6px; height:6px; border-radius:50%; flex-shrink:0; }
.member-dot.online { background:#52c41a; }
.member-dot.offline { background:#d9d9d9; }
.member-avatar { flex-shrink:0; }
.member-name { color:#555; flex:1; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; }
.member-role { font-size:10px; color:#999; border:1px solid #e0e0e0; border-radius:3px; padding:0 4px; flex-shrink:0; }
.member-loading { padding:6px 8px; font-size:12px; color:#bbb; text-align:center; }
.no-group { text-align:center; color:#bbb; font-size:12px; padding:8px; }
</style>
