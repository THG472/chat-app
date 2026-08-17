<template>
  <div class="org-tree-container">
    <div class="org-tree-header">
      <span class="org-title">组织架构</span>
    </div>
    <!-- 搜索输入框 -->
    <div class="org-search-box">
      <el-input v-model="searchKeyword" placeholder="搜索用户..." size="small" clearable
        prefix-icon="el-icon-search"></el-input>
    </div>
    <!-- 搜索结果 -->
    <div v-if="searchKeyword" class="org-tree-body">
      <div v-if="filteredUsers.length === 0" class="no-match">无匹配用户</div>
      <div v-for="user in filteredUsers" :key="'s_'+user.id" class="user-item" @click="onSelectUser(user)">
        <span class="status-dot" :class="user.onlineStatus === 1 ? 'online' : 'offline'"></span>
        <el-avatar :size="26" icon="el-icon-user-solid" class="user-avatar"></el-avatar>
        <span class="user-nickname">{{ user.nickname }}</span>
        <span class="user-dept">{{ user._dept || '' }}</span>
        <span class="user-status-tag">{{ user.onlineStatus === 1 ? '在线' : '离线' }}</span>
      </div>
    </div>
    <!-- 机构树 -->
    <div v-else class="org-tree-body">
      <OrgTreeNode
        v-for="node in orgTree"
        :key="node.id"
        :node="node"
        @select-user="onSelectUser" />
    </div>
  </div>
</template>

<script>
import OrgTreeNode from './OrgTreeNode.vue';
import { mapState } from 'vuex';

export default {
  name: 'OrgTree',
  components: { OrgTreeNode },
  data() {
    return {
      searchKeyword: ''
    };
  },
  computed: {
    ...mapState(['orgTree']),
    filteredUsers() {
      if (!this.searchKeyword) return [];
      const kw = this.searchKeyword.toLowerCase();
      const results = [];
      const walkTree = (nodes, dept) => {
        for (const node of nodes) {
          const deptName = dept ? dept + ' / ' + node.orgName : node.orgName;
          if (node.users) {
            for (const u of node.users) {
              const name = (u.nickname || '') + ' ' + (u.username || '');
              if (name.toLowerCase().includes(kw)) {
                results.push({ ...u, _dept: deptName });
              }
            }
          }
          if (node.children) walkTree(node.children, deptName);
        }
      };
      walkTree(this.orgTree, '');
      return results;
    }
  },
  methods: {
    onSelectUser(user) {
      this.searchKeyword = '';
      this.$emit('select-user', user);
    }
  }
};
</script>

<style scoped>
.org-tree-container {
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.org-tree-header {
  padding: 14px 16px 8px;
  border-bottom: 1px solid #e8e8e8;
  flex-shrink: 0;
}
.org-title {
  font-size: 15px;
  font-weight: bold;
  color: #333;
}
.org-search-box {
  padding: 8px 12px;
  flex-shrink: 0;
  border-bottom: 1px solid #f0f0f0;
}
.org-tree-body {
  flex: 1;
  padding: 8px 0;
  overflow-y: auto;
}

/* 搜索结果用户项 */
.user-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 12px;
  margin: 1px 0;
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.15s;
}
.user-item:hover {
  background: #e6f0ff;
}
.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.status-dot.online { background: #52c41a; box-shadow: 0 0 4px rgba(82,196,26,0.6); }
.status-dot.offline { background: #d9d9d9; }
.user-avatar { flex-shrink: 0; }
.user-nickname { font-size: 13px; color: #333; flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.user-dept { font-size: 11px; color: #bbb; max-width: 80px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; flex-shrink: 0; }
.user-status-tag { font-size: 11px; color: #999; flex-shrink: 0; }
.no-match { text-align: center; color: #ccc; padding: 30px 0; font-size: 14px; }
</style>
