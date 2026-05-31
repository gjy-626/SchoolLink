<template>
  <div class="page-container">
    <div class="page-header">
      <h1 class="page-title">通知公告</h1>
      <el-button type="primary" @click="showPublishDialog = true">
        <el-icon><Plus /></el-icon>
        发布通知
      </el-button>
    </div>

    <DataCard>
      <el-table :data="noticeList" stripe v-loading="loading">
        <el-table-column prop="title" label="标题" min-width="200">
          <template #default="{ row }">
            {{ row.title }}
          </template>
        </el-table-column>
        <el-table-column prop="publishedAt" label="发布时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.published_at) }}
          </template>
        </el-table-column>
        <el-table-column label="发送情况" width="150">
          <template #default="{ row }">
            <span>{{ row.read_count || 0 }} / {{ row.recipient_count || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="viewNoticeDetail(row)">详情</el-button>
            <el-button type="primary" link size="small" @click="remindNotice(row)">催办</el-button>
            <el-button type="danger" link size="small" @click="deleteNotice(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </DataCard>

    <!-- 发布通知对话框 -->
    <el-dialog v-model="showPublishDialog" title="发布通知" width="600px">
      <el-form :model="publishForm" label-width="80px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="publishForm.title" placeholder="请输入通知标题" />
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input
            v-model="publishForm.content"
            type="textarea"
            :rows="6"
            placeholder="请输入通知内容"
          />
        </el-form-item>
        <el-form-item label="班级" prop="classId">
          <el-select v-model="publishForm.classId" placeholder="请选择班级" style="width: 100%;">
            <el-option v-for="c in myClasses" :key="c.id" :label="c.grade_name + c.class_name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="回执截止" prop="receiptDeadline">
          <el-date-picker
            v-model="publishForm.receiptDeadline"
            type="datetime"
            placeholder="选择回执截止时间"
            style="width: 100%;"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DDTHH:mm:ss"
          />
        </el-form-item>
        <el-form-item label="紧急通知">
          <el-switch v-model="publishForm.isEmergency" />
          <span style="color: var(--color-danger); margin-left: 8px; font-size: 12px;">开启后将作为紧急通知推送</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPublishDialog = false">取消</el-button>
        <el-button type="primary" @click="handlePublish" :loading="publishing">发布</el-button>
      </template>
    </el-dialog>

    <!-- 通知详情对话框 -->
    <el-dialog v-model="showDetailDialog" title="通知详情" width="600px">
      <div v-if="currentNotice" class="notice-detail">
        <div class="detail-header">
          <h3>{{ currentNotice.title }}</h3>
          <div class="detail-meta">
            <span>{{ formatDate(currentNotice.published_at) }}</span>
          </div>
        </div>
        <div class="detail-content">
          <p>{{ currentNotice.content }}</p>
        </div>
        <el-divider />
        <div class="detail-stats">
          <h4>回执统计</h4>
          <div class="stats-grid">
            <div class="stat-item">
              <div class="stat-value">{{ currentNotice.read_count || 0 }}</div>
              <div class="stat-label">已回执</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ (currentNotice.recipient_count || 0) - (currentNotice.read_count || 0) }}</div>
              <div class="stat-label">未回执</div>
            </div>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { Plus } from "@element-plus/icons-vue";
import { noticeApi } from "@/api/notice";
import { dashboardApi } from "@/api/dashboard";
import DataCard from "@/components/common/DataCard.vue";

const loading = ref(false);
const publishing = ref(false);
const showPublishDialog = ref(false);
const showDetailDialog = ref(false);
const noticeList = ref([]);
const currentNotice = ref(null);
const myClasses = ref([]);

const publishForm = reactive({
  title: "",
  content: "",
  classId: null,
  receiptDeadline: "",
  isEmergency: false,
});

const loadNotices = async () => {
  try {
    loading.value = true;
    noticeList.value = await noticeApi.getList();
  } catch {
    // handled by interceptor
  } finally {
    loading.value = false;
  }
};

const handlePublish = async () => {
  if (!publishForm.title || !publishForm.content || !publishForm.classId) {
    ElMessage.warning("请填写完整信息");
    return;
  }

  try {
    publishing.value = true;
    await noticeApi.publish(publishForm);
    ElMessage.success("发布成功");
    showPublishDialog.value = false;
    Object.assign(publishForm, { title: "", content: "", classId: null, receiptDeadline: "", isEmergency: false });
    loadNotices();
  } catch (error) {
    ElMessage.error("发布失败");
  } finally {
    publishing.value = false;
  }
};

const viewNoticeDetail = (notice) => {
  currentNotice.value = notice;
  showDetailDialog.value = true;
};

const remindNotice = async (notice) => {
  try {
    await noticeApi.remind(notice.id);
    ElMessage.success("催办成功");
  } catch (error) {
    ElMessage.error("催办失败");
  }
};

const deleteNotice = async (notice) => {
  try {
    await ElMessageBox.confirm("确定要撤回这条通知吗？", "提示", {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      type: "warning",
    });
    await noticeApi.revoke(notice.id);
    ElMessage.success("通知已撤回");
    loadNotices();
  } catch (error) {
    if (error !== "cancel") {
      ElMessage.error("撤回失败");
    }
  }
};

const formatDate = (date) => {
  if (!date) return "-";
  return new Date(date).toLocaleString();
};

const loadMyClasses = async () => {
  try {
    myClasses.value = await dashboardApi.getMyClasses();
  } catch { /* */ }
};

onMounted(() => {
  loadNotices();
  loadMyClasses();
});
</script>

<style scoped lang="scss">
.page-container {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-lg);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.page-title {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.detail-header {
  margin-bottom: 16px;
}

.detail-header h3 {
  margin: 0 0 8px 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.detail-meta {
  display: flex;
  gap: 12px;
  align-items: center;
}

.detail-content {
  color: var(--color-text-secondary);
  line-height: 1.6;
}

.detail-stats h4 {
  margin: 0 0 12px 0;
  font-size: 16px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.stat-item {
  text-align: center;
  padding: 16px;
  background: var(--color-bg);
  border-radius: var(--radius-md);
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: var(--color-primary);
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  color: var(--color-text-secondary);
}
</style>
