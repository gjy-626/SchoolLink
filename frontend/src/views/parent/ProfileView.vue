<template>
  <div class="page-container">
    <div class="profile-header">
      <div class="header-content">
        <div class="user-info">
          <el-avatar :size="64">{{ (userInfo?.realName || '家')[0] }}</el-avatar>
          <div class="info-text">
            <h2 class="user-name">{{ userInfo?.realName || '家长' }}</h2>
            <p class="user-detail">
              监护学生：{{ studentListText || '暂无绑定' }}
            </p>
          </div>
        </div>
      </div>
    </div>
    <div class="profile-content">
      <div class="menu-list">
        <div class="menu-item" @click="showInfoDialog = true">
          <el-icon><User /></el-icon>
          <span>个人信息</span>
          <el-icon class="arrow"><ArrowRight /></el-icon>
        </div>
        <div class="menu-item" @click="showPasswordDialog = true">
          <el-icon><Lock /></el-icon>
          <span>修改密码</span>
          <el-icon class="arrow"><ArrowRight /></el-icon>
        </div>
        <div class="menu-item" @click="showBindDialog = true">
          <el-icon><Link /></el-icon>
          <span>绑定学生</span>
          <el-icon class="arrow"><ArrowRight /></el-icon>
        </div>
        <div class="menu-item" @click="showSettingsDialog = true">
          <el-icon><Setting /></el-icon>
          <span>设置</span>
          <el-icon class="arrow"><ArrowRight /></el-icon>
        </div>
        <div class="menu-item" @click="handleLogout" style="color: var(--color-danger);">
          <el-icon><SwitchButton /></el-icon>
          <span>退出登录</span>
        </div>
      </div>
    </div>

    <!-- 个人信息对话框 -->
    <el-dialog v-model="showInfoDialog" title="个人信息" width="500px">
      <el-form :model="infoForm" label-width="80px">
        <el-form-item label="姓名">
          <el-input v-model="infoForm.realName" disabled />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="infoForm.mobile" disabled />
        </el-form-item>
        <el-form-item label="角色">
          <el-input v-model="infoForm.role" disabled />
        </el-form-item>
      </el-form>
    </el-dialog>

    <!-- 修改密码对话框 -->
    <el-dialog v-model="showPasswordDialog" title="修改密码" width="500px">
      <el-form :model="passwordForm" label-width="100px">
        <el-form-item label="原密码">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="请输入新密码（至少6位）" />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPasswordDialog = false">取消</el-button>
        <el-button type="primary" @click="handleChangePassword" :loading="changingPassword">确认修改</el-button>
      </template>
    </el-dialog>

    <!-- 设置对话框 -->
    <el-dialog v-model="showSettingsDialog" title="设置" width="500px">
      <el-form label-width="100px">
        <el-form-item label="消息通知">
          <el-switch v-model="settingsForm.notificationEnabled" />
        </el-form-item>
        <el-form-item label="声音提醒">
          <el-switch v-model="settingsForm.soundEnabled" />
        </el-form-item>
        <el-form-item label="震动提醒">
          <el-switch v-model="settingsForm.vibrateEnabled" />
        </el-form-item>
      </el-form>
    </el-dialog>

    <!-- 绑定学生对话框 -->
    <el-dialog v-model="showBindDialog" title="绑定学生" width="600px">
      <!-- 已绑定列表 -->
      <div v-if="myStudents.length > 0" class="bound-list">
        <div class="bound-title">已绑定的学生：</div>
        <el-tag
          v-for="s in myStudents"
          :key="s.id"
          type="success"
          size="large"
          style="margin: 4px"
        >
          {{ s.student_name }}（{{ s.student_no }}）— {{ s.grade_name }}{{ s.class_name }}
        </el-tag>
      </div>

      <el-divider />

      <el-form :model="bindForm" label-width="100px">
        <el-form-item label="学生学号">
          <el-input v-model="bindForm.studentNo" placeholder="请输入学生学号（如 S1001）" />
        </el-form-item>
        <el-form-item label="与孩子关系">
          <el-select v-model="bindForm.relationType" placeholder="请选择关系" style="width: 100%">
            <el-option label="父亲" value="father" />
            <el-option label="母亲" value="mother" />
            <el-option label="祖父/祖母" value="grandparent" />
            <el-option label="其他" value="other" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBindDialog = false">取消</el-button>
        <el-button type="primary" @click="handleBindStudent" :loading="bindingStudent">确认绑定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from "vue";
import { useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import { ElMessage, ElMessageBox } from "element-plus";
import { User, Lock, Setting, SwitchButton, ArrowRight, Link } from "@element-plus/icons-vue";
import { studentApi } from "@/api/students";

const router = useRouter();
const authStore = useAuthStore();
const userInfo = computed(() => authStore.userInfo);

const showInfoDialog = ref(false);
const showPasswordDialog = ref(false);
const showSettingsDialog = ref(false);
const showBindDialog = ref(false);
const changingPassword = ref(false);
const bindingStudent = ref(false);
const myStudents = ref([]);

const studentListText = computed(() => {
  if (myStudents.value.length === 0) return '暂无绑定'
  return myStudents.value.map(s =>
    s.student_name + '（' + (s.grade_name || '') + (s.class_name || '') + '）'
  ).join('、')
});

const bindForm = reactive({
  studentNo: '',
  relationType: 'father',
});

const loadMyStudents = async () => {
  try {
    myStudents.value = await studentApi.getMyStudents()
  } catch { /* empty */ }
};

const handleBindStudent = async () => {
  if (!bindForm.studentNo.trim()) {
    ElMessage.warning('请输入学生学号')
    return
  }
  bindingStudent.value = true
  try {
    await studentApi.bindStudent({
      studentNo: bindForm.studentNo.trim(),
      relationType: bindForm.relationType,
      isPrimary: myStudents.value.length === 0,
    })
    ElMessage.success('绑定成功')
    bindForm.studentNo = ''
    showBindDialog.value = false
    await loadMyStudents()
  } catch { /* handled */ }
  finally { bindingStudent.value = false }
}

const infoForm = reactive({
  realName: userInfo.value?.realName || "",
  mobile: userInfo.value?.mobile || "",
  role: "家长",
});

const passwordForm = reactive({
  oldPassword: "",
  newPassword: "",
  confirmPassword: "",
});

const settingsForm = reactive({
  notificationEnabled: true,
  soundEnabled: true,
  vibrateEnabled: true,
});

const handleChangePassword = async () => {
  if (!passwordForm.oldPassword || !passwordForm.newPassword || !passwordForm.confirmPassword) {
    ElMessage.warning("请填写完整信息");
    return;
  }

  if (passwordForm.newPassword.length < 6) {
    ElMessage.warning("新密码至少6位");
    return;
  }

  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning("两次输入的密码不一致");
    return;
  }

  try {
    changingPassword.value = true;
    // 这里可以调用修改密码的API
    await new Promise((resolve) => setTimeout(resolve, 1000));
    ElMessage.success("密码修改成功");
    showPasswordDialog.value = false;
    Object.assign(passwordForm, { oldPassword: "", newPassword: "", confirmPassword: "" });
  } catch (error) {
    ElMessage.error("密码修改失败");
  } finally {
    changingPassword.value = false;
  }
};

onMounted(() => {
  loadMyStudents()
});

const handleLogout = async () => {
  try {
    await ElMessageBox.confirm("确定要退出登录吗？", "提示", {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      type: "warning",
    });
    authStore.logout();
    router.push("/login");
  } catch {
    // 用户取消
  }
};
</script>

<style scoped lang="scss">
.page-container {
  display: flex;
  flex-direction: column;
  min-height: 100%;
}

.profile-header {
  background: linear-gradient(135deg, #2a5c82 0%, #3a7aa6 100%);
  padding: var(--spacing-lg) var(--spacing-md);
  margin: 0 calc(-1 * var(--spacing-md));
}

.header-content {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  color: white;
}

.user-info {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}

.info-text {
  flex: 1;
}

.user-name {
  margin: 0 0 4px 0;
  font-size: 20px;
  font-weight: 600;
}

.user-detail {
  margin: 0;
  opacity: 0.9;
  font-size: 14px;
}

.profile-content {
  padding: var(--spacing-md);
  flex: 1;
}

.menu-list {
  background: white;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  overflow: hidden;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: var(--spacing-md);
  cursor: pointer;
  transition: background 0.2s;
  border-bottom: 1px solid var(--color-border);

  &:last-child {
    border-bottom: none;
  }

  &:hover {
    background: var(--color-bg);
  }

  .el-icon {
    font-size: 20px;
    color: var(--color-text-secondary);
  }

  span {
    flex: 1;
    font-size: 15px;
    color: var(--color-text-primary);
  }

  .arrow {
    color: var(--color-text-disabled);
  }
}
</style>
