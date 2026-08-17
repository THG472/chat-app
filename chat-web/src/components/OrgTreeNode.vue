<template>
  <div class="org-node">
    <!-- 机构名称 - 可折叠 -->
    <div class="org-label-row" @click="toggle">
      <span class="toggle-icon">
        <i :class="expanded ? 'el-icon-arrow-down' : 'el-icon-arrow-right'"></i>
      </span>
      <i class="el-icon-folder-opened org-icon"></i>
      <span class="org-label">{{ node.orgName }}</span>
      <span class="user-count">({{ node.users ? node.users.length : 0 }})</span>
    </div>

    <!-- 展开的内容 -->
    <div v-show="expanded" class="org-children">
      <!-- 用户列表 -->
      <div v-if="node.users && node.users.length > 0" class="user-list">
        <div
          v-for="user in node.users"
          :key="user.id"
          class="user-item"
          @click="selectUser(user)">
          <span class="status-dot" :class="user.onlineStatus === 1 ? 'online' : 'offline'"></span>
          <el-avatar :size="26" icon="el-icon-user-solid" class="user-avatar"></el-avatar>
          <span class="user-nickname">{{ user.nickname }}</span>
          <span class="user-status-tag">{{ user.onlineStatus === 1 ? '在线' : '离线' }}</span>
        </div>
      </div>

      <!-- 递归渲染子机构 -->
      <OrgTreeNode
        v-for="child in node.children"
        :key="child.id"
        :node="child"
        @select-user="selectUser" />
    </div>
  </div>
</template>

<script>
export default {
  name: 'OrgTreeNode',
  props: {
    node: {
      type: Object,
      required: true
    }
  },
  data() {
    return {
      expanded: true
    };
  },
  methods: {
    toggle() {
      this.expanded = !this.expanded;
    },
    selectUser(user) {
      this.$emit('select-user', user);
    }
  }
};
</script>

<style scoped>
.org-node {
  user-select: none;
}

/* 机构标签行 */
.org-label-row {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  cursor: pointer;
  transition: background 0.2s;
  font-size: 13px;
  font-weight: 500;
  color: #555;
}
.org-label-row:hover {
  background: #f0f5ff;
}
.toggle-icon {
  width: 16px;
  text-align: center;
  font-size: 12px;
  color: #999;
  flex-shrink: 0;
}
.org-icon {
  color: #ffa940;
  font-size: 14px;
  flex-shrink: 0;
}
.org-label {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.user-count {
  font-size: 11px;
  color: #bbb;
  flex-shrink: 0;
}

/* 折叠内容区 */
.org-children {
  padding-left: 20px;
}

/* 用户列表 */
.user-list {
  margin: 2px 0;
}
.user-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 10px 7px 6px;
  margin: 1px 0;
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.15s;
}
.user-item:hover {
  background: #e6f0ff;
}

/* 状态圆点 */
.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.status-dot.online {
  background: #52c41a;
  box-shadow: 0 0 4px rgba(82, 196, 26, 0.6);
}
.status-dot.offline {
  background: #d9d9d9;
}

.user-avatar {
  flex-shrink: 0;
}
.user-nickname {
  font-size: 13px;
  color: #333;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.user-status-tag {
  font-size: 11px;
  color: #999;
  flex-shrink: 0;
}
</style>
