<template>
  <div class="page-container">
    <div class="page-header">
      <h1 class="page-title">作业管理</h1>
      <el-button type="primary" @click="showCreateDialog = true">
        <el-icon><Plus /></el-icon>
        布置作业
      </el-button>
    </div>

    <DataCard>
      <el-table :data="assignmentList" stripe v-loading="loading">
        <el-table-column prop="title" label="作业标题" min-width="200" />
        <el-table-column prop="subject_name" label="科目" width="100" />
        <el-table-column prop="class_name" label="班级" width="120" />
        <el-table-column label="提交情况" width="140">
          <template #default="{ row }">
            <div class="submit-status">
              <span>{{ row.submit_count || 0 }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="due_at" label="截止时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.due_at) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="viewStats(row)">统计</el-button>
            <el-button type="primary" link size="small" @click="viewDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </DataCard>

    <!-- 布置作业对话框 -->
    <el-dialog v-model="showCreateDialog" title="布置作业" width="600px">
      <el-form :model="createForm" label-width="80px">
        <el-form-item label="科目" prop="subjectName">
          <el-select v-model="createForm.subjectName" placeholder="请选择科目" style="width: 100%;">
            <el-option label="语文" value="语文" />
            <el-option label="数学" value="数学" />
            <el-option label="英语" value="英语" />
            <el-option label="科学" value="科学" />
            <el-option label="美术" value="美术" />
            <el-option label="音乐" value="音乐" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="createForm.title" placeholder="请输入作业标题" />
        </el-form-item>
        <el-form-item label="内容" prop="description">
          <el-input
            v-model="createForm.description"
            type="textarea"
            :rows="4"
            placeholder="请输入作业内容"
          />
        </el-form-item>
        <el-form-item label="班级" prop="classId">
          <el-select v-model="createForm.classId" placeholder="请选择班级" style="width: 100%;">
            <el-option v-for="c in myClasses" :key="c.id" :label="c.grade_name + c.class_name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="截止时间" prop="dueAt">
          <el-date-picker
            v-model="createForm.dueAt"
            type="datetime"
            placeholder="选择截止时间"
            style="width: 100%;"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DDTHH:mm:ss"
          />
        </el-form-item>
        <el-form-item label="允许迟交">
          <el-switch v-model="createForm.allowLateSubmit" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="handleCreate" :loading="creating">布置</el-button>
      </template>
    </el-dialog>

    <!-- 作业详情对话框 -->
    <el-dialog v-model="showDetailDialog" title="作业详情" width="600px">
      <div v-if="currentAssignment" class="detail-content">
        <div class="detail-header">
          <h3>{{ currentAssignment.title }}</h3>
          <div class="detail-meta">
            <span class="tag tag-primary">{{ currentAssignment.subject_name }}</span>
            <span class="tag tag-info">{{ currentAssignment.class_name }}</span>
            <span>截止：{{ formatDate(currentAssignment.due_at) }}</span>
          </div>
        </div>
        <div class="detail-body">
          <h4>作业内容</h4>
          <p>{{ currentAssignment.description }}</p>
        </div>
        <el-divider />
        <div class="submissions-section" v-if="currentAssignment.stats">
          <h4>提交统计</h4>
          <div class="stats-grid" style="margin-bottom: 16px;">
            <div class="stat-item">
              <div class="stat-value">{{ currentAssignment.stats.summary?.totalCount || 0 }}</div>
              <div class="stat-label">总人数</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ currentAssignment.stats.summary?.submittedCount || 0 }}</div>
              <div class="stat-label">已提交</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ currentAssignment.stats.summary?.lateSubmittedCount || 0 }}</div>
              <div class="stat-label">逾期</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ currentAssignment.stats.summary?.notSubmittedCount || 0 }}</div>
              <div class="stat-label">未提交</div>
            </div>
          </div>
          <div v-if="currentAssignment.stats.notSubmittedStudents?.length > 0">
            <h4 style="margin-bottom: 8px;">未提交名单</h4>
            <el-tag v-for="s in currentAssignment.stats.notSubmittedStudents" :key="s.id" style="margin: 4px;">
              {{ s.student_name }}
            </el-tag>
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 批改对话框 -->
    <el-dialog v-model="showGradeDialog" title="批改作业" width="500px">
      <el-form :model="gradeForm" label-width="80px">
        <el-form-item label="分数">
          <el-input-number v-model="gradeForm.score" :min="0" :max="100" />
        </el-form-item>
        <el-form-item label="评语">
          <el-input
            v-model="gradeForm.teacherFeedback"
            type="textarea"
            :rows="4"
            placeholder="请输入评语"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showGradeDialog = false">取消</el-button>
        <el-button type="primary" @click="handleGrade" :loading="grading">提交</el-button>
      </template>
    </el-dialog>

    <!-- 统计对话框 -->
    <el-dialog v-model="showStatsDialog" title="作业统计" width="600px">
      <div v-if="currentStats" class="stats-content">
        <div class="stats-summary">
          <div class="stat-item">
            <div class="stat-value">{{ currentStats.totalCount || 0 }}</div>
            <div class="stat-label">总人数</div>
          </div>
          <div class="stat-item">
            <div class="stat-value">{{ currentStats.submittedCount || 0 }}</div>
            <div class="stat-label">已提交</div>
          </div>
          <div class="stat-item">
            <div class="stat-value">{{ currentStats.gradedCount || 0 }}</div>
            <div class="stat-label">已批改</div>
          </div>
          <div class="stat-item">
            <div class="stat-value">{{ currentStats.lateCount || 0 }}</div>
            <div class="stat-label">逾期</div>
          </div>
        </div>
        <el-divider />
        <div class="unsubmitted-list">
          <h4>未提交名单</h4>
          <el-tag v-for="name in currentStats.unsubmittedNames || []" :key="name" style="margin: 4px;">
            {{ name }}
          </el-tag>
          <el-empty v-if="!currentStats.unsubmittedNames || currentStats.unsubmittedNames.length === 0" description="全部已提交" />
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from "vue";
import { ElMessage } from "element-plus";
import { Plus } from "@element-plus/icons-vue";
import { assignmentApi } from "@/api/assignment";
import { dashboardApi } from "@/api/dashboard";
import DataCard from "@/components/common/DataCard.vue";

const loading = ref(false);
const creating = ref(false);
const grading = ref(false);
const showCreateDialog = ref(false);
const showDetailDialog = ref(false);
const showGradeDialog = ref(false);
const showStatsDialog = ref(false);
const assignmentList = ref([]);
const currentAssignment = ref(null);
const currentSubmission = ref(null);
const currentStats = ref(null);
const myClasses = ref([]);

const createForm = reactive({
  subjectName: "",
  title: "",
  description: "",
  classId: null,
  dueAt: "",
  allowLateSubmit: true,
});

const gradeForm = reactive({
  studentId: null,
  score: 0,
  teacherFeedback: "",
});

const loadAssignments = async () => {
  try {
    loading.value = true;
    const data = await assignmentApi.getList();
    assignmentList.value = data || [];
  } catch (error) {
    ElMessage.error("加载作业列表失败");
  } finally {
    loading.value = false;
  }
};

const handleCreate = async () => {
  if (!createForm.title || !createForm.description || !createForm.classId || !createForm.dueAt) {
    ElMessage.warning("请填写完整信息");
    return;
  }

  try {
    creating.value = true;
    await assignmentApi.create(createForm);
    ElMessage.success("布置成功");
    showCreateDialog.value = false;
    Object.assign(createForm, {
      subjectName: "",
      title: "",
      description: "",
      classId: null,
      dueAt: "",
      allowLateSubmit: true,
    });
    loadAssignments();
  } catch (error) {
    ElMessage.error("布置失败");
  } finally {
    creating.value = false;
  }
};

const viewDetail = async (assignment) => {
  try {
    const data = await assignmentApi.getStats(assignment.id);
    currentAssignment.value = {
      ...assignment,
      stats: data,
    };
  } catch {
    currentAssignment.value = { ...assignment, stats: null };
  }
  showDetailDialog.value = true;
};

const viewStats = async (assignment) => {
  try {
    const data = await assignmentApi.getStats(assignment.id);
    currentStats.value = {
      totalCount: data.summary?.totalCount || 0,
      submittedCount: data.summary?.submittedCount || 0,
      lateCount: data.summary?.lateSubmittedCount || 0,
      notSubmittedCount: data.summary?.notSubmittedCount || 0,
      unsubmittedNames: (data.notSubmittedStudents || []).map(s => s.student_name),
    };
    showStatsDialog.value = true;
  } catch {
    ElMessage.error("加载统计失败");
  }
};

const openGradeDialog = (submission) => {
  currentSubmission.value = submission;
  gradeForm.studentId = submission.studentId;
  gradeForm.score = submission.score || 0;
  gradeForm.teacherFeedback = submission.feedback || "";
  showGradeDialog.value = true;
};

const handleGrade = async () => {
  if (!currentAssignment.value || !currentSubmission.value) return;
  
  try {
    grading.value = true;
    await assignmentApi.grade(currentAssignment.value.id, gradeForm);
    currentSubmission.value.score = gradeForm.score;
    currentSubmission.value.feedback = gradeForm.teacherFeedback;
    ElMessage.success("批改成功");
    showGradeDialog.value = false;
  } catch (error) {
    ElMessage.error("批改失败");
  } finally {
    grading.value = false;
  }
};

const formatDate = (date) => {
  if (!date) return "-";
  return new Date(date).toLocaleString();
};

const loadMyClasses = async () => {
  try { myClasses.value = await dashboardApi.getMyClasses(); } catch { /* */ }
};

onMounted(() => {
  loadAssignments();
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

.submit-status {
  display: flex;
  align-items: center;
  gap: 8px;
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

.submissions-section h4 {
  margin: 0 0 12px 0;
  font-size: 16px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.stats-summary {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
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

.unsubmitted-list {
  margin-top: 8px;
}

.unsubmitted-list h4 {
  margin: 0 0 12px 0;
  font-size: 16px;
  font-weight: 500;
  color: var(--color-text-primary);
}
</style>
