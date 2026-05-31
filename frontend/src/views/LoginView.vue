<template>
  <div class="login-page">
    <div class="login-container">
      <div class="login-left">
        <div class="left-bg-pattern"></div>
        <div class="left-content">
          <div class="brand-section">
            <div class="brand-icon">
              <el-icon :size="52"><Connection /></el-icon>
            </div>
            <div class="brand-name">
              <span class="brand-main">校联+</span>
              <span class="brand-sub">SchoolLink+</span>
            </div>
            <div class="brand-divider"></div>
            <p class="brand-desc">家校协同平台</p>
          </div>
          <div class="feature-tags">
            <div class="feature-tag">
              <el-icon><Notification /></el-icon>
              <span>通知即时送达</span>
            </div>
            <div class="feature-tag">
              <el-icon><Document /></el-icon>
              <span>作业在线提交</span>
            </div>
            <div class="feature-tag">
              <el-icon><ChatDotRound /></el-icon>
              <span>家校实时沟通</span>
            </div>
          </div>
        </div>
        <div class="left-footer">
          <span>连接家校 · 协同育人</span>
        </div>
      </div>
      <div class="login-right">
        <div class="login-box">
          <div class="login-header">
            <h2>欢迎回来</h2>
            <p>请输入账号密码登录</p>
          </div>

          <el-form
            ref="loginFormRef"
            :model="loginForm"
            :rules="loginRules"
            class="login-form"
            @submit.prevent="handleLogin"
          >
            <el-form-item prop="mobile">
              <el-input
                v-model="loginForm.mobile"
                placeholder="请输入手机号"
                size="large"
                prefix-icon="User"
              />
            </el-form-item>

            <el-form-item prop="password">
              <el-input
                v-model="loginForm.password"
                type="password"
                placeholder="请输入密码"
                size="large"
                prefix-icon="Lock"
                show-password
                @keyup.enter="handleLogin"
              />
            </el-form-item>

            <el-form-item>
              <el-button
                type="primary"
                size="large"
                :loading="loading"
                class="login-btn"
                native-type="submit"
              >
                {{ loading ? "登录中..." : "登 录" }}
              </el-button>
            </el-form-item>
          </el-form>

          <div class="register-link">
            <span>还没有账号？</span>
            <router-link to="/register">立即注册</router-link>
          </div>

          <div class="demo-accounts">
            <p class="demo-title">测试账号：</p>
            <div class="account-list">
              <div class="account-item">
                <span class="account-label">管理员：</span>
                <span class="account-value">13800000003 / 123456</span>
              </div>
              <div class="account-item">
                <span class="account-label">教师：</span>
                <span class="account-value">13800000101 / 123456</span>
              </div>
              <div class="account-item">
                <span class="account-label">家长：</span>
                <span class="account-value">13980000008 / 123456</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from "vue";
import { useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import { ElMessage } from "element-plus";
import { User, Lock, Connection, Notification, Document, ChatDotRound } from "@element-plus/icons-vue";
import { authApi } from "@/api/auth";

const router = useRouter();
const authStore = useAuthStore();

const loginFormRef = ref(null);
const loading = ref(false);

const loginForm = reactive({
  mobile: "",
  password: "",
});

const loginRules = {
  mobile: [
    { required: true, message: "请输入手机号", trigger: "blur" },
    { pattern: /^1\d{10}$/, message: "手机号格式不正确", trigger: "blur" }
  ],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }],
};

const handleLogin = async () => {
  if (!loginFormRef.value) return;

  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true;
      try {
        const loginData = {
          mobile: loginForm.mobile.trim(),
          password: loginForm.password,
        };
        console.log("发送登录请求:", loginData);
        const res = await authApi.login(loginData);
        authStore.setToken(res.token);

        const userInfo = await authApi.getCurrentUser();
        authStore.setUserInfo({
          id: userInfo.userId,
          schoolId: userInfo.schoolId,
          realName: userInfo.realName,
          role: userInfo.roleCode,
        });
        authStore.setRole(userInfo.roleCode);

        ElMessage.success("登录成功");

        const routeMap = {
          school_admin: "/admin/dashboard",
          homeroom_teacher: "/teacher/dashboard",
          subject_teacher: "/teacher/dashboard",
          parent: "/parent/dashboard",
        };
        router.push(routeMap[userInfo.roleCode] || "/");
      } catch (error) {
        console.error("登录失败:", error);
        ElMessage.error(error.message || "登录失败");
      } finally {
        loading.value = false;
      }
    }
  });
};
</script>

<style scoped lang="scss">
.login-page {
  height: 100%;
  background: linear-gradient(135deg, #eef2f7 0%, #dce8f4 50%, #e8eef5 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.login-container {
  width: 100%;
  max-width: 1040px;
  height: 620px;
  background: white;
  border-radius: 20px;
  box-shadow: 0 24px 80px rgba(30, 60, 100, 0.12);
  display: flex;
  overflow: hidden;
}

// ===== Left Brand Panel =====
.login-left {
  width: 44%;
  background: linear-gradient(160deg, #1a3a5c 0%, #1f4d78 30%, #1e5e8a 60%, #1a6b9a 100%);
  padding: 48px 40px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  position: relative;
  overflow: hidden;
}

.left-bg-pattern {
  position: absolute;
  inset: 0;
  opacity: 0.06;
  background:
    radial-gradient(circle at 20% 30%, white 1px, transparent 1px),
    radial-gradient(circle at 70% 50%, white 1.5px, transparent 1.5px),
    radial-gradient(circle at 40% 75%, white 1px, transparent 1px),
    radial-gradient(circle at 85% 20%, white 1.5px, transparent 1.5px),
    radial-gradient(circle at 60% 85%, white 1px, transparent 1px);
  background-size:
    80px 80px,
    120px 120px,
    100px 100px,
    90px 90px,
    70px 70px;

  &::before {
    content: '';
    position: absolute;
    top: -60px;
    right: -60px;
    width: 260px;
    height: 260px;
    border: 2px solid rgba(255,255,255,0.12);
    border-radius: 50%;
  }

  &::after {
    content: '';
    position: absolute;
    bottom: -40px;
    left: -40px;
    width: 180px;
    height: 180px;
    border: 2px solid rgba(255,255,255,0.08);
    border-radius: 50%;
  }
}

.left-content {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  gap: 48px;
}

.brand-section {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.brand-icon {
  width: 72px;
  height: 72px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(10px);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 24px;
  color: #fff;
  border: 1px solid rgba(255,255,255,0.2);
}

.brand-name {
  display: flex;
  align-items: baseline;
  gap: 16px;
  margin-bottom: 16px;
}

.brand-main {
  font-size: 48px;
  font-weight: 800;
  color: #fff;
  letter-spacing: 4px;
  line-height: 1;
}

.brand-sub {
  font-size: 16px;
  font-weight: 400;
  color: rgba(255,255,255,0.65);
  letter-spacing: 2px;
  text-transform: uppercase;
}

.brand-divider {
  width: 48px;
  height: 3px;
  border-radius: 2px;
  background: linear-gradient(90deg, rgba(255,255,255,0.6), rgba(255,255,255,0.1));
  margin-bottom: 16px;
}

.brand-desc {
  font-size: 18px;
  font-weight: 500;
  color: rgba(255,255,255,0.8);
  letter-spacing: 6px;
  margin: 0;
}

.feature-tags {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.feature-tag {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  color: rgba(255,255,255,0.85);
  padding: 10px 16px;
  background: rgba(255,255,255,0.08);
  border-radius: 10px;
  border: 1px solid rgba(255,255,255,0.08);
  transition: all 0.3s;

  &:hover {
    background: rgba(255,255,255,0.14);
    border-color: rgba(255,255,255,0.18);
  }

  .el-icon {
    font-size: 18px;
    opacity: 0.9;
  }
}

.left-footer {
  position: relative;
  z-index: 1;
  font-size: 13px;
  color: rgba(255,255,255,0.45);
  letter-spacing: 4px;
  text-align: center;
}

// ===== Right Form Panel =====
.login-right {
  width: 56%;
  padding: 48px 56px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
}

.login-box {
  width: 100%;
  max-width: 380px;
}

.login-header {
  text-align: center;
  margin-bottom: 40px;
}

.login-header h2 {
  font-size: 26px;
  font-weight: 700;
  color: #1a3a5c;
  margin-bottom: 6px;
}

.login-header p {
  font-size: 14px;
  color: var(--color-text-secondary);
}

.login-form {
  .el-form-item {
    margin-bottom: 20px;
  }

  :deep(.el-input__wrapper) {
    padding: 12px 16px;
    border-radius: 10px;
    box-shadow: 0 0 0 1px #e0e5ec inset;
    transition: all 0.25s;
    background: #f8fafc;
  }

  :deep(.el-input__wrapper:hover) {
    background: #f0f4f8;
    box-shadow: 0 0 0 1px #c8d2de inset;
  }

  :deep(.el-input__wrapper.is-focus) {
    background: #fff;
    box-shadow: 0 0 0 2px #1e5e8a33 inset, 0 0 0 1px #1e5e8a inset;
  }
}

.login-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 10px;
  letter-spacing: 4px;
  border: none;
  background: linear-gradient(135deg, #1f4d78, #1e5e8a);

  &:hover {
    background: linear-gradient(135deg, #235d90, #236ea0) !important;
    transform: translateY(-1px);
    box-shadow: 0 6px 20px rgba(30, 94, 138, 0.35);
  }
}

.register-link {
  margin-top: 24px;
  text-align: center;
  font-size: 14px;
  color: var(--color-text-secondary);

  a {
    color: #1e5e8a;
    font-weight: 600;
    text-decoration: none;
    margin-left: 4px;

    &:hover {
      text-decoration: underline;
    }
  }
}

.demo-accounts {
  margin-top: 32px;
  padding: 20px;
  background: #f8fafc;
  border-radius: 12px;
  border: 1px solid #eef1f5;
}

.demo-title {
  font-size: 12px;
  color: var(--color-text-disabled);
  margin-bottom: 10px;
  letter-spacing: 1px;
}

.account-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.account-item {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.account-label {
  font-weight: 500;
}

.account-value {
  font-family: 'SF Mono', 'Consolas', monospace;
  color: #1e5e8a;
}

@media (max-width: 900px) {
  .login-container {
    height: auto;
    min-height: 520px;
    flex-direction: column;
  }

  .login-left {
    width: 100%;
    padding: 32px 24px;
    border-radius: 20px 20px 0 0;

    .left-content {
      gap: 24px;
    }

    .brand-main {
      font-size: 36px;
    }

    .brand-desc {
      font-size: 15px;
      letter-spacing: 4px;
    }

    .feature-tags {
      display: none;
    }

    .left-footer {
      display: none;
    }
  }

  .login-right {
    width: 100%;
    padding: 32px 24px;
  }
}
</style>
