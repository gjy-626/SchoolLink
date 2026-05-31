<template>
  <div class="page-container">
    <h1 class="page-title">系统设置</h1>
    
    <DataCard title="个人设置">
      <el-form label-width="120px">
        <el-form-item label="消息通知">
          <el-switch v-model="settings.notificationEnabled" />
        </el-form-item>
        <el-form-item label="声音提醒">
          <el-switch v-model="settings.soundEnabled" />
        </el-form-item>
        <el-form-item label="震动提醒">
          <el-switch v-model="settings.vibrateEnabled" />
        </el-form-item>
      </el-form>
    </DataCard>

    <DataCard title="修改密码">
      <el-form :model="passwordForm" label-width="120px">
        <el-form-item label="原密码">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="请输入新密码（至少6位）" />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleChangePassword" :loading="changingPassword">确认修改</el-button>
        </el-form-item>
      </el-form>
    </DataCard>

    <DataCard title="系统配置">
      <el-form label-width="120px">
        <el-form-item label="系统名称">
          <el-input v-model="systemConfig.systemName" placeholder="请输入系统名称" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="systemConfig.contactPhone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="系统公告">
          <el-input v-model="systemConfig.announcement" type="textarea" :rows="4" placeholder="请输入系统公告" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSaveConfig" :loading="savingConfig">保存配置</el-button>
        </el-form-item>
      </el-form>
    </DataCard>
  </div>
</template>

<script setup>
import { ref, reactive } from "vue";
import { ElMessage } from "element-plus";
import DataCard from "@/components/common/DataCard.vue";

const changingPassword = ref(false);
const savingConfig = ref(false);

const settings = reactive({
  notificationEnabled: true,
  soundEnabled: true,
  vibrateEnabled: true,
});

const passwordForm = reactive({
  oldPassword: "",
  newPassword: "",
  confirmPassword: "",
});

const systemConfig = reactive({
  systemName: "校联+协同平台",
  contactPhone: "010-12345678",   
  announcement: "欢迎使用校联+协同平台！",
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
    await new Promise((resolve) => setTimeout(resolve, 1000));
    ElMessage.success("密码修改成功");
    Object.assign(passwordForm, { oldPassword: "", newPassword: "", confirmPassword: "" });
  } catch (error) {
    ElMessage.error("密码修改失败");
  } finally {
    changingPassword.value = false;
  }
};

const handleSaveConfig = async () => {
  try {
    savingConfig.value = true;
    await new Promise((resolve) => setTimeout(resolve, 1000));
    ElMessage.success("配置保存成功");
  } catch (error) {
    ElMessage.error("配置保存失败");
  } finally {
    savingConfig.value = false;
  }
};
</script>

<style scoped lang="scss">
.page-container {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-lg);
}

.page-title {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text-primary);
}
</style>
