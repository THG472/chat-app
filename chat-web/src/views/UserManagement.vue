<template>
  <div class="user-mgmt">
    <div class="mgmt-header">
      <h2>用户管理</h2>
      <el-button size="small" @click="$router.push('/chat')">返回聊天</el-button>
    </div>

    <el-tabs v-model="activeTab" @tab-click="onTabChange">
      <!-- 已审核用户 -->
      <el-tab-pane label="已审核用户" name="approved">
        <el-table :data="users" border stripe v-loading="loading" style="width:100%">
          <el-table-column prop="id" label="ID" width="60"></el-table-column>
          <el-table-column prop="username" label="用户名" width="120"></el-table-column>
          <el-table-column prop="nickname" label="昵称" width="120"></el-table-column>
          <el-table-column label="角色" width="100">
            <template slot-scope="{row}">
              <el-tag :type="row.role === 2 ? 'danger' : row.role === 1 ? 'warning' : ''" size="small">
                {{ row.role === 2 ? '超级管理员' : row.role === 1 ? '管理员' : '普通用户' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="60">
            <template slot-scope="{row}">
              <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '正常' : '已注销' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="phone" label="手机" width="120"></el-table-column>
          <el-table-column prop="email" label="邮箱" width="160"></el-table-column>
          <el-table-column label="操作" min-width="240">
            <template slot-scope="{row}">
              <el-button size="mini" @click="openEdit(row)">编辑</el-button>
              <el-button size="mini" type="warning" @click="confirmReset(row)">重置密码</el-button>
              <el-button v-if="row.status === 1 && row.id !== currentUser.id" size="mini" type="danger" @click="confirmDisable(row)">注销</el-button>
              <el-button v-if="row.status === 0 && row.id !== currentUser.id" size="mini" type="success" @click="enableUser(row)">启用</el-button>
              <el-button v-if="currentUser.role === 2 && row.id !== currentUser.id && row.role < 2" size="mini" type="warning" @click="confirmSetAdmin(row)">设管理员</el-button>
              <el-button v-if="currentUser.role === 2 && row.id !== currentUser.id && row.role === 1" size="mini" @click="confirmRemoveAdmin(row)">取消管理</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination class="mgmt-pagination" background layout="prev, pager, next" :total="total"
          :page-size="pageSize" :current-page.sync="currentPage" @current-change="loadUsers"></el-pagination>
      </el-tab-pane>

      <!-- 待审核用户 -->
      <el-tab-pane label="待审核用户" name="pending">
        <el-table :data="pendingUsers" border stripe v-loading="pendingLoading" style="width:100%">
          <el-table-column prop="id" label="ID" width="60"></el-table-column>
          <el-table-column prop="username" label="用户名" width="120"></el-table-column>
          <el-table-column prop="nickname" label="昵称" width="120"></el-table-column>
          <el-table-column prop="phone" label="手机" width="120"></el-table-column>
          <el-table-column prop="email" label="邮箱" width="160"></el-table-column>
          <el-table-column label="申请时间" width="160">
            <template slot-scope="{row}">{{ row.createTime }}</template>
          </el-table-column>
          <el-table-column label="操作" width="180">
            <template slot-scope="{row}">
              <el-button size="mini" type="success" @click="approveUser(row)">通过</el-button>
              <el-button size="mini" type="danger" @click="rejectUser(row)">拒绝</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination class="mgmt-pagination" background layout="prev, pager, next" :total="pendingTotal"
          :page-size="pageSize" :current-page.sync="pendingPage" @current-change="loadPending"></el-pagination>
      </el-tab-pane>
    </el-tabs>

    <!-- 编辑对话框 -->
    <el-dialog title="编辑用户" :visible.sync="editVisible" width="400px" top="15vh">
      <el-form :model="editForm" label-width="80px" v-if="editForm">
        <el-form-item label="昵称">
          <el-input v-model="editForm.nickname"></el-input>
        </el-form-item>
        <el-form-item label="机构">
          <el-select v-model="editForm.orgId" placeholder="请选择机构" filterable style="width:100%">
            <el-option v-for="org in flatOrgList" :key="org.id" :label="org.label" :value="org.id"></el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="saveEdit">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { mapState } from 'vuex';
import { userApi, orgApi } from '../api';

export default {
  name: 'UserManagement',
  data() {
    return {
      activeTab: 'approved',
      users: [], total: 0, loading: false, currentPage: 1, pageSize: 10,
      pendingUsers: [], pendingTotal: 0, pendingLoading: false, pendingPage: 1,
      flatOrgList: [],
      editVisible: false,
      editForm: null
    };
  },
  computed: {
    ...mapState(['currentUser'])
  },
  created() {
    if (!this.currentUser) {
      const u = sessionStorage.getItem('chatUser');
      if (u) try { this.$store.commit('SET_CURRENT_USER', JSON.parse(u)); } catch (e) {}
    }
    if (!this.currentUser || !this.currentUser.role || this.currentUser.role < 1) {
      this.$message.error('无权限访问');
      this.$router.push('/chat');
      return;
    }
    this.loadOrgs();
    this.loadUsers();
  },
  methods: {
    onTabChange() {
      if (this.activeTab === 'pending') this.loadPending();
    },
    async loadOrgs() {
      try {
        const res = await orgApi.getOrgTree();
        const tree = res.data || [];
        this.flatOrgList = [];
        const walk = (nodes, prefix) => {
          for (const n of nodes) {
            this.flatOrgList.push({ id: n.id, label: (prefix ? prefix + ' / ' : '') + n.orgName });
            if (n.children) walk(n.children, (prefix ? prefix + ' / ' : '') + n.orgName);
          }
        };
        walk(tree, '');
      } catch (e) { /* ignore */ }
    },
    async loadUsers() {
      this.loading = true;
      try {
        const res = await userApi.adminGetUsersPaged(this.currentUser.id, 1, this.currentPage, this.pageSize);
        const data = res.data || {};
        this.users = data.list || [];
        this.total = data.total || 0;
      } catch (e) { /* ignore */ }
      finally { this.loading = false; }
    },
    async loadPending() {
      this.pendingLoading = true;
      try {
        const res = await userApi.adminGetUsersPaged(this.currentUser.id, 2, this.pendingPage, this.pageSize);
        const data = res.data || {};
        this.pendingUsers = data.list || [];
        this.pendingTotal = data.total || 0;
      } catch (e) { /* ignore */ }
      finally { this.pendingLoading = false; }
    },
    async approveUser(row) {
      try {
        await userApi.adminUpdateUser({ adminId: this.currentUser.id, userId: row.id, status: 1 });
        this.$message.success('已通过审核');
        this.loadPending();
      } catch (e) { /* ignore */ }
    },
    async rejectUser(row) {
      this.$confirm(`确定拒绝用户"${row.nickname || row.username}"的注册申请吗？`, '拒绝申请', { type: 'warning' })
        .then(async () => {
          await userApi.adminUpdateUser({ adminId: this.currentUser.id, userId: row.id, status: 0 });
          this.$message.success('已拒绝');
          this.loadPending();
        }).catch(() => {});
    },
    openEdit(row) {
      this.editForm = { userId: row.id, nickname: row.nickname, orgId: row.orgId };
      this.editVisible = true;
    },
    async saveEdit() {
      try {
        await userApi.adminUpdateUser({ adminId: this.currentUser.id, userId: this.editForm.userId, nickname: this.editForm.nickname, orgId: this.editForm.orgId });
        this.$message.success('修改成功');
        this.editVisible = false;
        this.loadUsers();
      } catch (e) { /* ignore */ }
    },
    confirmReset(row) {
      this.$confirm(`确定重置用户"${row.nickname || row.username}"的密码吗？`, '重置密码', { type: 'warning' })
        .then(async () => {
          await userApi.adminResetPassword({ adminId: this.currentUser.id, userId: row.id });
          this.$message.success('密码已重置');
        }).catch(() => {});
    },
    confirmDisable(row) {
      this.$confirm(`确定注销用户"${row.nickname || row.username}"吗？注销后该用户将无法登录，同时会移出所有群聊。`, '注销用户', { type: 'warning' })
        .then(async () => {
          await userApi.adminUpdateUser({ adminId: this.currentUser.id, userId: row.id, status: 0 });
          this.$message.success('已注销');
          this.loadUsers();
        }).catch(() => {});
    },
    async enableUser(row) {
      await userApi.adminUpdateUser({ adminId: this.currentUser.id, userId: row.id, status: 1 });
      this.$message.success('已启用');
      this.loadUsers();
    },
    confirmSetAdmin(row) {
      this.$confirm(`确定将"${row.nickname || row.username}"设为管理员吗？`, '设置管理员', { type: 'warning' })
        .then(async () => {
          await userApi.adminSetRole({ adminId: this.currentUser.id, userId: row.id, role: 1 });
          this.$message.success('已设为管理员');
          this.loadUsers();
        }).catch(() => {});
    },
    confirmRemoveAdmin(row) {
      this.$confirm(`确定取消"${row.nickname || row.username}"的管理员权限吗？`, '取消管理员', { type: 'warning' })
        .then(async () => {
          await userApi.adminSetRole({ adminId: this.currentUser.id, userId: row.id, role: 0 });
          this.$message.success('已取消管理员');
          this.loadUsers();
        }).catch(() => {});
    }
  }
};
</script>

<style scoped>
.user-mgmt { padding:20px; max-width:1200px; margin:0 auto; }
.mgmt-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:10px; }
.mgmt-header h2 { margin:0; font-size:20px; color:#333; }
.mgmt-pagination { margin-top:16px; text-align:right; }
</style>
