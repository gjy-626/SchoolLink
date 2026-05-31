<template>
  <div class="page-container">
    <h2 class="section-title" style="padding: var(--spacing-lg) var(--spacing-md) 0;">作业列表</h2>
    <div style="padding: var(--spacing-md);">
      <div v-loading="loading">
        <div v-for="assignment in assignmentList" :key="assignment.id" class="card assignment-item" @click="handleAssignmentClick(assignment)">
          <div class="assignment-header">
            <div class="assignment-info">
              <h3 class="assignment-title">{{ assignment.title }}</h3>
              <div class="assignment-meta">
                <span class="tag tag-primary">{{ assignment.subject_name }}</span>
                <span v-if="assignment.student_name" class="student-name">{{ assignment.student_name }}</span>
                <span class="deadline">截止：{{ formatDate(assignment.due_at) }}</span>
              </div>
            </div>
            <div class="assignment-status">
              <span v-if="assignment.submit_status && assignment.submit_status !== 'not_submitted'" class="tag tag-success">已提交</span>
              <span v-else class="tag tag-warning">待提交</span>
            </div>
          </div>
          <p class="assignment-content text-ellipsis-2">{{ assignment.description }}</p>
          <div v-if="assignment.score != null" class="grade-section">
            <div class="grade-info">
              <span class="grade-label">评分：</span>
              <span class="grade-value">{{ assignment.score }}分</span>
            </div>
            <p v-if="assignment.teacher_feedback" class="feedback">{{ assignment.teacher_feedback }}</p>
          </div>
        </div>
        <el-empty v-if="!loading && assignmentList.length === 0" description="暂无作业" />
      </div>
    </div>

    <!-- 作业详情对话框 -->
    <el-dialog v-model="showDetailDialog" title="作业详情" width="600px">
      <div v-if="currentAssignment" class="detail-content">
        <div class="detail-header">
          <h3>{{ currentAssignment.title }}</h3>
          <div class="detail-meta">
            <span class="tag tag-primary">{{ currentAssignment.subject_name }}</span>
            <span>截止：{{ formatDate(currentAssignment.due_at) }}</span>
          </div>
        </div>
        <div class="detail-body">
          <h4>作业内容</h4>
          <p>{{ currentAssignment.description }}</p>
        </div>
        <el-divider />
        <div v-if="currentAssignment.score != null" class="grade-section">
          <h4>批改结果</h4>
          <div class="grade-info">
            <span class="grade-label">评分：</span>
            <span class="grade-value">{{ currentAssignment.score }}分</span>
          </div>
          <p v-if="currentAssignment.teacher_feedback" class="feedback">{{ currentAssignment.teacher_feedback }}</p>
        </div>
      </div>
      <template #footer>
        <el-button v-if="currentAssignment && currentAssignment.submit_status === 'not_submitted'" @click="showSubmitDialog = true; showDetailDialog = false">提交作业</el-button>
      </template>
    </el-dialog>

    <!-- 提交作业对话框 -->
    <el-dialog v-model="showSubmitDialog" title="提交作业" width="500px">
      <el-form :model="submitForm" label-width="80px">
        <el-form-item label="提交内容">
          <el-input
            v-model="submitForm.content"
            type="textarea"
            :rows="6"
            placeholder="请输入作业内容或描述"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showSubmitDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from "vue";
import { ElMessage } from "element-plus";
import { assignmentApi } from "@/api/assignment";

const loading = ref(false);
const submitting = ref(false);
const showDetailDialog = ref(false);
const showSubmitDialog = ref(false);
const assignmentList = ref([]);
const currentAssignment = ref(null);

const submitForm = reactive({
  content: "",
});

const loadAssignments = async () => {
  try {
    loading.value = true;
    assignmentList.value = await assignmentApi.getList() || [];
  } catch (error) {
    ElMessage.error("加载作业列表失败");
  } finally {
    loading.value = false;
  }
};

const handleAssignmentClick = (assignment) => {
  currentAssignment.value = assignment;
  showDetailDialog.value = true;
};

const handleSubmit = async () => {
  if (!submitForm.content) {
    ElMessage.warning("请填写作业内容");
    return;
  }

  try {
    submitting.value = true;
    if (currentAssignment.value) {
      const payload = { studentId: currentAssignment.value.student_id, submitContent: submitForm.content };
      await assignmentApi.submit(currentAssignment.value.id, payload);
    }
    ElMessage.success("提交成功");
    showSubmitDialog.value = false;
    submitForm.content = "";
    if (currentAssignment.value) {
      currentAssignment.value.submit_status = 'submitted';
    }
    loadAssignments();
  } catch (error) {
    ElMessage.error("提交失败");
  } finally {
    submitting.value = false;
  }
};

const formatDate = (date) => {
  if (!date) return "-";
  return new Date(date).toLocaleString();
};

onMounted(() => {
  loadAssignments();
});
</script>

<style scoped lang="scss">
.page-container {
  display: flex;
  flex-direction: column;
  min-height: 100%;
}

.section-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.card {
  background: white;
  border-radius: var(--radius-lg);
  padding: var(--spacing-md);
  box-shadow: var(--shadow-card);
}

.assignment-item {
  margin-bottom: var(--spacing-md);
  cursor: pointer;
  transition: box-shadow 0.2s;

  &:hover {
    box-shadow: var(--shadow-hover);
  }
}

.assignment-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
}

.assignment-info {
  flex: 1;
}

.assignment-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 8px 0;
}

.assignment-meta {
  display: flex;
  align-items: center;
  gap: 12px;
}

.student-name {
  font-size: 13px;
  color: var(--color-primary);
}

.deadline {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.assignment-content {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0 0 12px 0;
  line-height: 1.6;
}

.grade-section {
  padding-top: 12px;
  border-top: 1px solid var(--color-border);
}

.grade-info {
  margin-bottom: 8px;
}

.grade-label {
  font-size: 14px;
  color: var(--color-text-secondary);
}

.grade-value {
  font-size: 18px;
  font-weight: 600;
  color: var(--color-primary);
}

.feedback {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0;
  line-height: 1.6;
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

.detail-body h4 {
  margin: 0 0 8px 0;
  font-size: 16px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.detail-body p {
  margin: 0;
  color: var(--color-text-secondary);
  line-height: 1.6;
}

.grade-section h4 {
  margin: 0 0 12px 0;
  font-size: 16px;
  font-weight: 500;
  color: var(--color-text-primary);
}
</style>
