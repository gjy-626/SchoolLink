<template>
  <div class="page-container">
    <div class="page-header">
      <h1 class="page-title">考勤管理</h1>
      <div class="header-actions">
        <el-date-picker
          v-model="selectedDate"
          type="date"
          placeholder="选择日期"
          format="YYYY-MM-DD"
          value-format="YYYY-MM-DD"
          @change="loadAttendance"
        />
        <el-button type="primary" @click="showRecordDialog = true">
          <el-icon><Plus /></el-icon>
          登记考勤
        </el-button>
      </div>
    </div>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="考勤记录" name="attendance">
        <DataCard>
          <el-table :data="attendanceList" stripe v-loading="loading">
            <el-table-column prop="student_name" label="学生姓名" width="120" />
            <el-table-column prop="attendance_date" label="日期" width="120">
              <template #default="{ row }">
                {{ formatDate(row.attendance_date) }}
              </template>
            </el-table-column>
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <span v-if="row.attendance_status === 'present'" class="tag tag-success">正常</span>
                <span v-else-if="row.attendance_status === 'late'" class="tag tag-warning">迟到</span>
                <span v-else-if="row.attendance_status === 'early'" class="tag tag-info">早退</span>
                <span v-else class="tag tag-danger">缺勤</span>
              </template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" show-overflow-tooltip />
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openCorrectDialog(row)">更正</el-button>
              </template>
            </el-table-column>
          </el-table>
        </DataCard>
      </el-tab-pane>

      <el-tab-pane label="请假审批" name="leave">
        <DataCard>
          <el-table :data="leaveList" stripe v-loading="leaveLoading">
            <el-table-column prop="student_name" label="学生姓名" width="120" />
            <el-table-column prop="parent_name" label="家长" width="120" />
            <el-table-column label="请假时间" width="240">
              <template #default="{ row }">
                <div>{{ formatDate(row.start_time) }}</div>
                <div v-if="row.end_time" style="font-size: 12px; color: var(--color-text-secondary);">
                  至 {{ formatDate(row.end_time) }}
                </div>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="100">
              <template #default="{ row }">
                <span v-if="row.leave_type === 'sick'" class="tag tag-danger">病假</span>
                <span v-else class="tag tag-info">事假</span>
              </template>
            </el-table-column>
            <el-table-column prop="leave_reason" label="请假原因" show-overflow-tooltip />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <span v-if="row.approve_status === 'pending'" class="tag tag-warning">待审批</span>
                <span v-else-if="row.approve_status === 'approved'" class="tag tag-success">已通过</span>
                <span v-else class="tag tag-danger">已驳回</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="180">
              <template #default="{ row }">
                <template v-if="row.approve_status === 'pending'">
                  <el-button type="success" size="small" @click="handleApprove(row, 'approved')">通过</el-button>
                  <el-button type="danger" size="small" @click="handleApprove(row, 'rejected')">驳回</el-button>
                </template>
                <el-button type="primary" link size="small" v-else>详情</el-button>
              </template>
            </el-table-column>
          </el-table>
        </DataCard>
      </el-tab-pane>
    </el-tabs>

    <!-- 登记考勤对话框 -->
    <el-dialog v-model="showRecordDialog" title="登记考勤" width="600px">
      <el-form :model="recordForm" label-width="80px">
        <el-form-item label="班级" prop="classId">
          <el-select v-model="recordForm.classId" placeholder="请选择班级" style="width: 100%;" @change="loadStudents">
            <el-option v-for="c in myClasses" :key="c.id" :label="c.grade_name + c.class_name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="学生" prop="studentId">
          <el-select v-model="recordForm.studentId" placeholder="请选择学生" style="width: 100%;">
            <el-option v-for="s in studentOptions" :key="s.id" :label="s.student_name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期" prop="attendanceDate">
          <el-date-picker
            v-model="recordForm.attendanceDate"
            type="date"
            placeholder="选择日期"
            style="width: 100%;"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
          />
        </el-form-item>
        <el-form-item label="状态" prop="attendanceStatus">
          <el-select v-model="recordForm.attendanceStatus" placeholder="请选择状态" style="width: 100%;">
            <el-option label="正常到校" value="present" />
            <el-option label="迟到" value="late" />
            <el-option label="早退" value="early" />
            <el-option label="缺勤" value="absent" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="recordForm.remark"
            type="textarea"
            :rows="3"
            placeholder="请输入备注（选填）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showRecordDialog = false">取消</el-button>
        <el-button type="primary" @click="handleRecord" :loading="recording">提交</el-button>
      </template>
    </el-dialog>

    <!-- 更正考勤对话框 -->
    <el-dialog v-model="showCorrectDialog" title="更正考勤" width="500px">
      <el-form :model="correctForm" label-width="80px">
        <el-form-item label="学生">
          <div>{{ currentAttendance?.student_name }}</div>
        </el-form-item>
        <el-form-item label="原状态">
          <span v-if="currentAttendance?.attendance_status === 'present'" class="tag tag-success">正常</span>
          <span v-else-if="currentAttendance?.attendance_status === 'late'" class="tag tag-warning">迟到</span>
          <span v-else-if="currentAttendance?.attendance_status === 'early'" class="tag tag-info">早退</span>
          <span v-else class="tag tag-danger">缺勤</span>
        </el-form-item>
        <el-form-item label="新状态" prop="attendanceStatus">
          <el-select v-model="correctForm.attendanceStatus" placeholder="请选择状态" style="width: 100%;">
            <el-option label="正常到校" value="present" />
            <el-option label="迟到" value="late" />
            <el-option label="早退" value="early" />
            <el-option label="缺勤" value="absent" />
          </el-select>
        </el-form-item>
        <el-form-item label="更正原因" prop="remark">
          <el-input
            v-model="correctForm.remark"
            type="textarea"
            :rows="3"
            placeholder="请输入更正原因"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCorrectDialog = false">取消</el-button>
        <el-button type="primary" @click="handleCorrect" :loading="correcting">提交</el-button>
      </template>
    </el-dialog>

    <!-- 审批对话框 -->
    <el-dialog v-model="showApproveDialog" title="审批请假" width="500px">
      <el-form :model="approveForm" label-width="80px">
        <el-form-item label="审批意见">
          <el-input
            v-model="approveForm.comment"
            type="textarea"
            :rows="4"
            placeholder="请输入审批意见（选填）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showApproveDialog = false">取消</el-button>
        <el-button type="primary" @click="submitApprove" :loading="approving">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { Plus } from "@element-plus/icons-vue";
import { leaveApi } from "@/api/leave";
import { attendanceApi } from "@/api/attendance";
import { dashboardApi } from "@/api/dashboard";
import DataCard from "@/components/common/DataCard.vue";

const loading = ref(false);
const leaveLoading = ref(false);
const recording = ref(false);
const correcting = ref(false);
const approving = ref(false);
const activeTab = ref("attendance");
const selectedDate = ref(new Date().toISOString().split('T')[0]);
const showRecordDialog = ref(false);
const showCorrectDialog = ref(false);
const showApproveDialog = ref(false);
const attendanceList = ref([]);
const leaveList = ref([]);
const currentAttendance = ref(null);
const currentLeave = ref(null);
const myClasses = ref([]);
const studentOptions = ref([]);

const recordForm = reactive({
  classId: null,
  studentId: null,
  attendanceDate: new Date().toISOString().split('T')[0],
  attendanceStatus: "",
  remark: "",
});

const correctForm = reactive({
  attendanceStatus: "",
  remark: "",
});

const approveForm = reactive({
  status: "",
  comment: "",
});

const loadAttendance = async () => {
  try {
    loading.value = true;
    attendanceList.value = await attendanceApi.getRecords() || [];
  } catch {
    ElMessage.error("加载考勤记录失败");
  } finally {
    loading.value = false;
  }
};

const loadLeaves = async () => {
  try {
    leaveLoading.value = true;
    leaveList.value = await leaveApi.getList() || [];
  } catch {
    ElMessage.error("加载请假列表失败");
  } finally {
    leaveLoading.value = false;
  }
};

const handleRecord = async () => {
  if (!recordForm.classId || !recordForm.studentId || !recordForm.attendanceDate || !recordForm.attendanceStatus) {
    ElMessage.warning("请填写完整信息");
    return;
  }

  try {
    recording.value = true;
    await attendanceApi.createRecord(recordForm);
    ElMessage.success("登记成功");
    showRecordDialog.value = false;
    Object.assign(recordForm, {
      classId: null,
      studentId: null,
      attendanceDate: new Date().toISOString().split('T')[0],
      attendanceStatus: "",
      remark: "",
    });
    loadAttendance();
  } catch (error) {
    ElMessage.error("登记失败");
  } finally {
    recording.value = false;
  }
};

const openCorrectDialog = (attendance) => {
  currentAttendance.value = attendance;
  correctForm.attendanceStatus = attendance.attendance_status;
  correctForm.remark = "";
  showCorrectDialog.value = true;
};

const handleCorrect = async () => {
  if (!correctForm.attendanceStatus || !correctForm.remark) {
    ElMessage.warning("请填写完整信息");
    return;
  }

  try {
    correcting.value = true;
    await attendanceApi.correctRecord(currentAttendance.value.id, correctForm);
    currentAttendance.value.attendance_status = correctForm.attendanceStatus;
    currentAttendance.value.remark = correctForm.remark;
    ElMessage.success("更正成功");
    showCorrectDialog.value = false;
  } catch (error) {
    ElMessage.error("更正失败");
  } finally {
    correcting.value = false;
  }
};

const handleApprove = async (leave, status) => {
  try {
    if (status === "rejected") {
      await ElMessageBox.prompt("请输入驳回原因", "驳回请假", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
      }).then(async ({ value }) => {
        await leaveApi.approve(leave.id, { status, comment: value });
        ElMessage.success("审批成功");
        loadLeaves();
      });
    } else {
      await leaveApi.approve(leave.id, { status, comment: "" });
      ElMessage.success("审批成功");
      loadLeaves();
    }
  } catch (error) {
    if (error !== "cancel") {
      ElMessage.error("审批失败");
    }
  }
};

const formatDate = (date) => {
  if (!date) return "-";
  return new Date(date).toLocaleString();
};

const loadMyClasses = async () => {
  try { myClasses.value = await dashboardApi.getMyClasses(); } catch { /* */ }
};

const loadStudents = async (classId) => {
  if (!classId) { studentOptions.value = []; return; }
  try {
    studentOptions.value = await dashboardApi.getStudentsByClass(classId) || [];
  } catch { /* */ }
};

onMounted(() => {
  loadAttendance();
  loadLeaves();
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

.header-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}
</style>
