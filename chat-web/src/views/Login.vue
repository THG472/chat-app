<template>
  <div class="login-container">
    <div class="login-card">
      <h1 class="login-title">速聊舱</h1>
      <!-- 登录表单 -->
      <el-form v-if="!isRegister" :model="loginForm" :rules="loginRules" ref="loginForm" key="login" class="login-form">
        <el-form-item prop="username">
          <el-input v-model="loginForm.username" placeholder="请输入用户名" prefix-icon="el-icon-user" size="medium"></el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" prefix-icon="el-icon-lock" size="medium"
            @keyup.enter.native="handleLogin"></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleLogin" class="login-btn" size="medium">
            {{ loading ? '登录中...' : '登  录' }}
          </el-button>
        </el-form-item>
        <div class="switch-mode">
          还没有账号？<span class="switch-link" @click="switchToRegister">立即注册</span>
        </div>
      </el-form>
      <!-- 注册表单 -->
      <el-form v-else :model="registerForm" :rules="registerRules" ref="registerForm" key="register" class="login-form">
        <el-form-item prop="username">
          <el-input v-model="registerForm.username" placeholder="请输入用户名" prefix-icon="el-icon-user" size="medium"></el-input>
        </el-form-item>
        <el-form-item prop="nickname">
          <el-input v-model="registerForm.nickname" placeholder="请输入昵称" prefix-icon="el-icon-edit" size="medium"></el-input>
        </el-form-item>
        <el-form-item prop="orgId">
          <el-select v-model="registerForm.orgId" placeholder="请选择所属机构" size="medium" style="width:100%" filterable @change="$refs.registerForm.validateField('orgId')">
            <el-option v-for="org in flatOrgList" :key="org.id" :label="org.label" :value="org.id"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="registerForm.password" type="password" placeholder="请输入密码（至少4位）" prefix-icon="el-icon-lock" size="medium"></el-input>
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input v-model="registerForm.confirmPassword" type="password" placeholder="请确认密码" prefix-icon="el-icon-lock" size="medium"
            @keyup.enter.native="handleRegister"></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleRegister" class="login-btn" size="medium">
            {{ loading ? '注册中...' : '注  册' }}
          </el-button>
        </el-form-item>
        <div class="switch-mode">
          已有账号？<span class="switch-link" @click="switchToLogin">返回登录</span>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script>
import { userApi, orgApi } from '../api';

export default {
  name: 'Login',
  data() {
    return {
      isRegister: false,
      loading: false,
      loginForm: { username: '', password: '' },
      registerForm: { username: '', nickname: '', password: '', confirmPassword: '', orgId: null },
      flatOrgList: [],
      loginRules: {
        username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
        password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
      },
      registerRules: {
        username: [{ required: true, message: '请输入用户名', trigger: 'blur' }, { min: 2, max: 20, message: '用户名2-20位', trigger: 'blur' }],
        nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
        password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 4, message: '密码至少4位', trigger: 'blur' }],
        orgId: [{ required: true, message: '请选择所属机构', trigger: 'change' }],
        confirmPassword: [{ required: true, message: '请确认密码', trigger: 'blur' }, {
          validator: (rule, value, callback) => {
            if (value !== this.registerForm.password) callback(new Error('两次输入的密码不一致'));
            else callback();
          }, trigger: 'blur'
        }]
      }
    };
  },
  methods: {
    switchToRegister() {
      this.isRegister = true;
      this.registerForm = { username: '', nickname: '', password: '', confirmPassword: '', orgId: null };
      if (this.flatOrgList.length === 0) this.loadOrgs();
    },
    async loadOrgs() {
      try {
        const res = await orgApi.getOrgTree();
        const tree = res.data || [];
        this.flatOrgList = [];
        const walk = (nodes, prefix) => {
          for (const node of nodes) {
            this.flatOrgList.push({ id: node.id, label: (prefix ? prefix + ' / ' : '') + node.orgName });
            if (node.children) walk(node.children, (prefix ? prefix + ' / ' : '') + node.orgName);
          }
        };
        walk(tree, '');
      } catch (e) { /* ignore */ }
    },
    switchToLogin() {
      this.isRegister = false;
    },
    handleLogin() {
      this.$refs.loginForm.validate(async (valid) => {
        if (!valid) return;
        this.loading = true;
        try {
          const res = await userApi.login(this.loginForm);
          if (res.data) {
            await this.$store.dispatch('login', res.data);
            this.$message.success('登录成功！');
            this.$router.push('/chat');
          }
        } catch (e) {
          // 错误消息已由 API 拦截器统一处理
        } finally {
          this.loading = false;
        }
      });
    },
    handleRegister() {
      this.$refs.registerForm.validate(async (valid) => {
        if (!valid) return;
        this.loading = true;
        try {
          await userApi.register({
            username: this.registerForm.username,
            password: this.registerForm.password,
            nickname: this.registerForm.nickname,
            orgId: this.registerForm.orgId || null
          });
          this.$message.success('注册成功，请等待管理员审核');
          this.switchToLogin();
        } catch (e) {
          // 错误消息已由 API 拦截器统一处理
        } finally {
          this.loading = false;
        }
      });
    }
  }
};
</script>

<style scoped>
.login-container {
  width: 100%;
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.login-card {
  width: 400px;
  padding: 40px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.15);
}
.login-title {
  text-align: center;
  font-size: 24px;
  color: #333;
  margin-bottom: 30px;
}
.login-btn {
  width: 100%;
}
.switch-mode {
  text-align: center;
  font-size: 13px;
  color: #999;
  margin-top: 4px;
}
.switch-link {
  color: #667eea;
  cursor: pointer;
}
.switch-link:hover {
  text-decoration: underline;
}
</style>
