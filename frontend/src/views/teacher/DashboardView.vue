<template>
  <div class="teacher-dashboard">
    <!-- Welcome + KPI -->
    <div class="welcome-section">
      <div class="welcome-text">
        <h1>{{ (userInfo?.realName || '老师') + '，' + getGreeting() + '！' }}</h1>
        <p>{{ getToday() }}</p>
      </div>
      <div class="kpi-row">
        <div class="kpi-item">
          <div class="kpi-num">{{ overview.myAssignments }}</div>
          <div class="kpi-label">我的作业</div>
        </div>
        <div class="kpi-item">
          <div class="kpi-num" :class="{ warn: overview.pendingLeaveApprove > 0 }">{{ overview.pendingLeaveApprove }}</div>
          <div class="kpi-label">待审批请假</div>
        </div>
        <div class="kpi-item">
          <div class="kpi-num">{{ overview.myNotices }}</div>
          <div class="kpi-label">已发通知</div>
        </div>
      </div>
    </div>

    <!-- Quick Actions -->
    <div class="quick-actions">
      <div v-for="action in quickActions" :key="action.path" class="action-card" @click="navigateTo(action.path)">
        <div class="action-icon" :style="{ background: action.bgColor }">
          <el-icon :size="28" :color="action.iconColor"><component :is="action.icon" /></el-icon>
        </div>
        <span class="action-label">{{ action.label }}</span>
      </div>
    </div>

    <el-row :gutter="20">
      <!-- Assignments -->
      <el-col :span="14">
        <DataCard title="待批作业">
          <div class="assignment-list" v-if="assignments.length > 0">
            <div v-for="item in assignments" :key="item.id" class="assignment-item">
              <div class="assignment-info">
                <div class="assignment-title">{{ item.title }}</div>
                <div class="assignment-meta">
                  <span>{{ item.subject_name }}</span>
                  <span v-if="item.due_at">· 截止 {{ fmtDate(item.due_at) }}</span>
                </div>
                <el-progress :percentage="item.submitRate || 0" :color="item.submitRate === 100 ? '#3A9B8C' : '#2A5C82'" />
              </div>
              <div class="assignment-status">
                <span class="tag tag-warning" v-if="item.pendingCount > 0">待批阅</span>
                <span class="tag tag-success" v-else>已完成</span>
                <span class="count">{{ item.submittedCount || 0 }}/{{ item.totalCount || 0 }}</span>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无作业" :image-size="80" />
        </DataCard>
      </el-col>

      <!-- Leave Requests -->
      <el-col :span="10">
        <DataCard title="待审批请假">
          <div class="leave-list" v-if="pendingLeaves.length > 0">
            <div v-for="item in pendingLeaves" :key="item.id" class="leave-item">
              <div class="leave-info">
                <div class="leave-student">{{ item.student_name }}</div>
                <div class="leave-time">{{ fmtDate(item.start_time) }} 至 {{ fmtDate(item.end_time) }}</div>
                <div class="leave-reason text-ellipsis">{{ item.leave_reason }}</div>
              </div>
              <div class="leave-actions">
                <el-button type="success" size="small" @click="approveLeave(item)">通过</el-button>
                <el-button type="danger" size="small" @click="rejectLeave(item)">驳回</el-button>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无待审批请假" :image-size="80" />
        </DataCard>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <!-- My Classes -->
      <el-col :span="12">
        <DataCard title="我的班级">
          <div class="class-list" v-if="myClasses.length > 0">
            <div v-for="c in myClasses" :key="c.id" class="class-item">
              <el-icon :size="20"><School /></el-icon>
              <span class="class-name">{{ c.grade_name }}{{ c.class_name }}</span>
              <el-tag size="small" type="info">班主任</el-tag>
            </div>
          </div>
          <el-empty v-else description="暂无班级" :image-size="80" />
        </DataCard>
      </el-col>

      <!-- Notice Receipt Stats -->
      <el-col :span="12">
        <DataCard title="通知回执统计">
          <div class="receipt-list" v-if="recentNotices.length > 0">
            <div v-for="item in recentNotices" :key="item.id" class="receipt-item">
              <div class="receipt-title text-ellipsis">{{ item.title }}</div>
              <div class="receipt-progress">
                <el-progress :percentage="receiptRate(item)" :stroke-width="6" :show-text="false" />
                <span class="rate-text">{{ receiptRate(item) }}%</span>
              </div>
              <div class="receipt-detail">{{ item.read_count || 0 }} / {{ item.recipient_count || 0 }} 已回执</div>
            </div>
          </div>
          <el-empty v-else description="暂无通知" :image-size="80" />
        </DataCard>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, reactive, onMounted } from "vue";
import { useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { useAuthStore } from "@/stores/auth";
import { Document, EditPen, ChatDotRound, Calendar, School } from "@element-plus/icons-vue";
import { dashboardApi } from "@/api/dashboard";
import { assignmentApi } from "@/api/assignment";
import { leaveApi } from "@/api/leave";
import { noticeApi } from "@/api/notice";
import DataCard from "@/components/common/DataCard.vue";

const router = useRouter();
const authStore = useAuthStore();
const userInfo = computed(() => authStore.userInfo);

const overview = reactive({ myAssignments: 0, pendingLeaveApprove: 0, myNotices: 0 });
const assignments = ref([]);
const pendingLeaves = ref([]);
const recentNotices = ref([]);
const myClasses = ref([]);

const getGreeting = () => {
  const hour = new Date().getHours();
  if (hour < 12) return "早上好";
  if (hour < 18) return "下午好";
  return "晚上好";
};

const getToday = () => {
  const now = new Date();
  const weekDays = ["星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"];
  return `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 · ${weekDays[now.getDay()]}`;
};

const quickActions = [
  { path: "/teacher/notices", label: "发布通知", icon: Document, bgColor: "rgba(42, 92, 130, 0.1)", iconColor: "#2A5C82" },
  { path: "/teacher/assignments", label: "布置作业", icon: EditPen, bgColor: "rgba(58, 155, 140, 0.1)", iconColor: "#3A9B8C" },
  { path: "/teacher/attendance", label: "登记考勤", icon: Calendar, bgColor: "rgba(233, 138, 94, 0.1)", iconColor: "#E98A5E" },
  { path: "/teacher/messages", label: "家校沟通", icon: ChatDotRound, bgColor: "rgba(211, 93, 93, 0.1)", iconColor: "#D35D5D" },
];

const receiptRate = (n) => {
  if (!n.recipient_count || n.recipient_count === 0) return 0;
  return Math.round((n.read_count || 0) / n.recipient_count * 100);
};

const fmtDate = (d) => {
  if (!d) return "-";
  return new Date(d).toLocaleString("zh-CN", { month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit" });
};

const navigateTo = (path) => router.push(path);

const loadData = async () => {
  try {
    const [ov, as, lv, ns, mc] = await Promise.all([
      dashboardApi.getOverview(),
      assignmentApi.getList(),
      leaveApi.getList(),
      noticeApi.getList(),
      dashboardApi.getMyClasses(),
    ]);
    Object.assign(overview, ov.kpi || {});
    // Process assignments: compute submit rates
    assignments.value = (as || []).map(a => ({
      ...a,
      submitRate: a.totalCount > 0 ? Math.round((a.submittedCount || 0) / a.totalCount * 100) : 0,
    }));
    // Filter only pending leaves
    pendingLeaves.value = (lv || []).filter(l => l.approve_status === "pending");
    // Recent 5 notices
    recentNotices.value = (ns || []).slice(0, 5);
    myClasses.value = mc || [];
  } catch { /* handled */ }
};

const approveLeave = async (item) => {
  try {
    await ElMessageBox.confirm(`确定通过「${item.student_name}」的请假申请吗？`, "审批确认", { type: "warning" });
    await leaveApi.approve(item.id, { approved: true, comment: "同意" });
    ElMessage.success("已通过");
    loadData();
  } catch { /* cancelled */ }
};

const rejectLeave = async (item) => {
  try {
    const { value } = await ElMessageBox.prompt("请输入驳回理由", "驳回请假", { type: "warning" });
    await leaveApi.approve(item.id, { approved: false, comment: value || "不同意" });
    ElMessage.success("已驳回");
    loadData();
  } catch { /* cancelled */ }
};

onMounted(loadData);
</script>

<style scoped lang="scss">
.teacher-dashboard {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-lg);
}

.welcome-section {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: white;
  padding: var(--spacing-lg);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
}

.welcome-text h1 {
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0 0 8px 0;
}

.welcome-text p {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0;
}

.kpi-row {
  display: flex;
  gap: var(--spacing-lg);
}

.kpi-item {
  text-align: center;
  min-width: 80px;
}

.kpi-num {
  font-size: 28px;
  font-weight: 700;
  color: var(--color-primary);

  &.warn { color: var(--color-danger); }
}

.kpi-label {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-top: 4px;
}

.quick-actions {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--spacing-md);
}

.action-card {
  background: white;
  border-radius: var(--radius-lg);
  padding: var(--spacing-lg);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--spacing-sm);
  box-shadow: var(--shadow-card);
  cursor: pointer;
  transition: all 0.2s;

  &:hover {
    box-shadow: var(--shadow-hover);
    transform: translateY(-2px);
  }
}

.action-icon {
  width: 56px;
  height: 56px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
}

.action-label {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.assignment-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.assignment-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px;
  background: var(--color-bg);
  border-radius: var(--radius-md);
}

.assignment-info { flex: 1; }

.assignment-title {
  font-size: 15px;
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 4px;
}

.assignment-meta {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin-bottom: 8px;
}

.assignment-status {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

.count {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.leave-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.leave-item {
  display: flex;
  gap: 12px;
  padding: 12px;
  background: var(--color-bg);
  border-radius: var(--radius-md);
}

.leave-info { flex: 1; }

.leave-student {
  font-size: 15px;
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 2px;
}

.leave-time {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-bottom: 4px;
}

.leave-reason {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.leave-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.class-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.class-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: var(--color-bg);
  border-radius: var(--radius-md);
}

.class-name {
  flex: 1;
  font-size: 15px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.receipt-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.receipt-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.receipt-title {
  font-size: 14px;
  color: var(--color-text-primary);
}

.receipt-progress {
  display: flex;
  align-items: center;
  gap: 12px;
}

.rate-text {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-primary);
  min-width: 40px;
}

.receipt-detail {
  font-size: 12px;
  color: var(--color-text-secondary);
}
</style>
