<template>
  <div class="register-page">
    <div class="register-container">
      <div class="register-left">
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
              <el-icon><CircleCheck /></el-icon>
              <span>免费注册加入</span>
            </div>
            <div class="feature-tag">
              <el-icon><User /></el-icon>
              <span>家长/教师身份可选</span>
            </div>
            <div class="feature-tag">
              <el-icon><Link /></el-icon>
              <span>绑定学生即可互动</span>
            </div>
          </div>
        </div>
        <div class="left-footer">
          <span>连接家校 · 协同育人</span>
        </div>
      </div>
      <div class="register-right">
        <div class="register-box">
          <div class="register-header">
            <h2>创建账号</h2>
            <p>请填写信息完成注册</p>
          </div>

          <el-form
            ref="registerFormRef"
            :model="registerForm"
            :rules="registerRules"
            class="register-form"
            @submit.prevent="handleRegister"
          >
            <el-form-item prop="realName">
              <el-input
                v-model="registerForm.realName"
                placeholder="请输入真实姓名"
                size="large"
                prefix-icon="User"
              />
            </el-form-item>

            <el-form-item prop="mobile">
              <el-input
                v-model="registerForm.mobile"
                placeholder="请输入手机号"
                size="large"
                prefix-icon="Phone"
              />
            </el-form-item>

            <el-form-item prop="password">
              <el-input
                v-model="registerForm.password"
                type="password"
                placeholder="请输入密码（至少6位）"
                size="large"
                prefix-icon="Lock"
                show-password
              />
            </el-form-item>

            <el-form-item prop="confirmPassword">
              <el-input
                v-model="registerForm.confirmPassword"
                type="password"
                placeholder="请再次输入密码"
                size="large"
                prefix-icon="Lock"
                show-password
              />
            </el-form-item>

            <el-form-item prop="roleCode">
              <el-select
                v-model="registerForm.roleCode"
                placeholder="请选择角色"
                size="large"
                style="width: 100%"
              >
                <el-option label="家长" value="parent" />
                <el-option label="班主任" value="homeroom_teacher" />
                <el-option label="任课教师" value="subject_teacher" />
              </el-select>
            </el-form-item>

            <el-form-item>
              <el-button
                type="primary"
                size="large"
                :loading="loading"
                class="register-btn"
                native-type="submit"
              >
                {{ loading ? "注册中..." : "注 册" }}
              </el-button>
            </el-form-item>
          </el-form>

          <div class="login-link">
            <span>已有账号？</span>
            <router-link to="/login">立即登录</router-link>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { User, Connection, CircleCheck, Link } from "@element-plus/icons-vue";
import { authApi } from "@/api/auth";

const router = useRouter();

const registerFormRef = ref(null);
const loading = ref(false);

const registerForm = reactive({
  realName: "",
  mobile: "",
  password: "",
  confirmPassword: "",
  roleCode: "",
});

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== registerForm.password) {
    callback(new Error("两次输入的密码不一致"));
  } else {
    callback();
  }
};

const registerRules = {
  realName: [{ required: true, message: "请输入真实姓名", trigger: "blur" }],
  mobile: [
    { required: true, message: "请输入手机号", trigger: "blur" },
    { pattern: /^1\d{10}$/, message: "手机号格式不正确", trigger: "blur" }
  ],
  password: [
    { required: true, message: "请输入密码", trigger: "blur" },
    { min: 6, message: "密码至少6位", trigger: "blur" }
  ],
  confirmPassword: [
    { required: true, message: "请再次输入密码", trigger: "blur" },
    { validator: validateConfirmPassword, trigger: "blur" }
  ],
  roleCode: [{ required: true, message: "请选择角色", trigger: "change" }],
};

const handleRegister = async () => {
  if (!registerFormRef.value) return;

  await registerFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true;
      try {
        const registerData = {
          realName: registerForm.realName.trim(),
          mobile: registerForm.mobile.trim(),
          password: registerForm.password,
          roleCode: registerForm.roleCode,
        };
        console.log("发送注册请求:", registerData);
        await authApi.register(registerData);
        ElMessage.success("注册成功，请登录");
        router.push("/login");
      } catch (error) {
        console.error("注册失败:", error);
        ElMessage.error(error.message || "注册失败");
      } finally {
        loading.value = false;
      }
    }
  });
};
</script>

<style scoped lang="scss">
.register-page {
  height: 100%;
  background: linear-gradient(135deg, #eef2f7 0%, #dce8f4 50%, #e8eef5 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.register-container {
  width: 100%;
  max-width: 1040px;
  min-height: 620px;
  background: white;
  border-radius: 20px;
  box-shadow: 0 24px 80px rgba(30, 60, 100, 0.12);
  display: flex;
  overflow: hidden;
}

// ===== Left Brand Panel =====
.register-left {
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
.register-right {
  width: 56%;
  padding: 40px 56px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
}

.register-box {
  width: 100%;
  max-width: 380px;
}

.register-header {
  text-align: center;
  margin-bottom: 32px;
}

.register-header h2 {
  font-size: 26px;
  font-weight: 700;
  color: #1a3a5c;
  margin-bottom: 6px;
}

.register-header p {
  font-size: 14px;
  color: var(--color-text-secondary);
}

.register-form {
  .el-form-item {
    margin-bottom: 18px;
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

  :deep(.el-select .el-input__wrapper) {
    padding: 2px 16px;
  }
}

.register-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 10px;
  letter-spacing: 4px;
  border: none;
  margin-top: 4px;
  background: linear-gradient(135deg, #1f4d78, #1e5e8a);

  &:hover {
    background: linear-gradient(135deg, #235d90, #236ea0) !important;
    transform: translateY(-1px);
    box-shadow: 0 6px 20px rgba(30, 94, 138, 0.35);
  }
}

.login-link {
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

@media (max-width: 900px) {
  .register-container {
    min-height: 520px;
    flex-direction: column;
  }

  .register-left {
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

  .register-right {
    width: 100%;
    padding: 32px 24px;
  }
}
</style>
