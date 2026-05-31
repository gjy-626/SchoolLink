<template>
  <div class="admin-dashboard">
    <!-- Welcome Banner -->
    <div class="welcome-banner">
      <div class="banner-content">
        <div class="banner-left">
          <h1 class="greeting">{{ userInfo?.realName || '管理员' }}，{{ getGreeting() }}！</h1>
          <p class="subtitle">{{ currentSemester() }}</p>
        </div>
        <div class="banner-right">
          <div class="health-badge">
            <el-icon><CircleCheck /></el-icon>
            <span>系统运行正常</span>
          </div>
        </div>
      </div>
    </div>

    <!-- KPI Cards -->
    <KpiGroup :items="kpiItems" />

    <el-row :gutter="20" class="charts-row">
      <!-- Pending Leaves -->
      <el-col :span="12">
        <DataCard title="待审批请假">
          <div class="todo-list" v-if="pendingLeaves.length > 0">
            <div v-for="item in pendingLeaves" :key="item.id" class="todo-item">
              <div class="todo-icon" style="background: rgba(233, 138, 94, 0.1);">
                <el-icon color="#E98A5E"><Warning /></el-icon>
              </div>
              <div class="todo-content">
                <div class="todo-title">{{ item.student_name }} — {{ item.leave_reason }}</div>
                <div class="todo-time">{{ fmtDate(item.created_at) }}</div>
              </div>
              <el-tag type="warning" size="small">待审批</el-tag>
            </div>
          </div>
          <el-empty v-else description="暂无待审批请假" :image-size="80" />
        </DataCard>
      </el-col>

      <!-- Recent Students -->
      <el-col :span="12">
        <DataCard title="最近入学学生">
          <div class="student-list" v-if="recentStudents.length > 0">
            <div v-for="s in recentStudents" :key="s.id" class="student-item">
              <el-avatar :size="36">{{ s.student_name?.charAt(0) }}</el-avatar>
              <div class="student-info">
                <div class="student-name">{{ s.student_name }}</div>
                <div class="student-meta">{{ s.grade_name }}{{ s.class_name }} · {{ s.student_no }}</div>
              </div>
              <span class="tag tag-success">在读</span>
            </div>
          </div>
          <el-empty v-else description="暂无学生" :image-size="80" />
        </DataCard>
      </el-col>
    </el-row>

    <!-- Audit Logs -->
    <DataCard title="最近操作日志">
      <el-table :data="auditLogs" stripe v-loading="auditLoading">
        <el-table-column prop="created_at" label="时间" width="180" :formatter="fmtColDate" />
        <el-table-column prop="operator_name" label="操作人" width="120" />
        <el-table-column prop="action_desc" label="操作" min-width="200" />
        <el-table-column prop="result" label="结果" width="100">
          <template #default="{ row }">
            <span class="tag tag-success" v-if="row.result === 'success'">成功</span>
            <span class="tag tag-danger" v-else>失败</span>
          </template>
        </el-table-column>
      </el-table>
      <template #extra>
        <el-button type="primary" link @click="router.push('/admin/audit')">查看更多</el-button>
      </template>
    </DataCard>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from "vue";
import { useRouter } from "vue-router";
import { CircleCheck, User, Document, Bell, Warning } from "@element-plus/icons-vue";
import { useAuthStore } from "@/stores/auth";
import { dashboardApi } from "@/api/dashboard";
import { adminApi } from "@/api/admin";
import { leaveApi } from "@/api/leave";
import { auditApi } from "@/api/audit";
import KpiGroup from "@/components/common/KpiGroup.vue";
import DataCard from "@/components/common/DataCard.vue";

const router = useRouter();
const authStore = useAuthStore();
const userInfo = computed(() => authStore.userInfo);

const dashboardData = ref(null);
const pendingLeaves = ref([]);
const recentStudents = ref([]);
const auditLogs = ref([]);
const auditLoading = ref(false);

const getGreeting = () => {
  const hour = new Date().getHours();
  if (hour < 12) return "早上好";
  if (hour < 18) return "下午好";
  return "晚上好";
};

const currentSemester = () => {
  const now = new Date();
  const year = now.getFullYear();
  const month = now.getMonth() + 1;
  // Rough semester calculation
  const sem = month >= 2 && month <= 7 ? "第二学期" : "第一学期";
  const startYear = month >= 9 ? year : year - 1;
  const endYear = startYear + 1;
  // Week calculation (rough, since school start)
  const schoolStart = month >= 2 ? new Date(year, 1, 15) : new Date(year - 1, 8, 1);
  const weekNum = Math.max(1, Math.ceil((now - schoolStart) / (7 * 24 * 60 * 60 * 1000)));
  return `${startYear}-${endYear}学年${sem} · 第${weekNum}周`;
};

const kpiItems = computed(() => {
  if (!dashboardData.value?.kpi) return [];
  const kpi = dashboardData.value.kpi;
  return [
    { icon: User, value: String(kpi.activeUsers || 0), label: "在校师生总数", trend: null, bgColor: "rgba(42, 92, 130, 0.1)", iconColor: "#2A5C82" },
    { icon: Document, value: String(kpi.activeStudents || 0), label: "在校学生", trend: null, bgColor: "rgba(58, 155, 140, 0.1)", iconColor: "#3A9B8C" },
    { icon: Warning, value: String(kpi.pendingLeave || 0), label: "待处理请假", trend: null, bgColor: "rgba(233, 138, 94, 0.1)", iconColor: "#E98A5E" },
    { icon: Bell, value: String(kpi.publishedNotice || 0), label: "已发布通知", trend: null, bgColor: "rgba(211, 93, 93, 0.1)", iconColor: "#D35D5D" },
  ];
});

const fmtDate = (d) => {
  if (!d) return "-";
  return new Date(d).toLocaleString("zh-CN", { month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit" });
};

const fmtColDate = (_row, _col, val) => fmtDate(val);

const loadData = async () => {
  try {
    const [ov, lv, st, au] = await Promise.all([
      dashboardApi.getOverview(),
      leaveApi.getList(),
      adminApi.listStudents({ page: 1, pageSize: 5 }),
      auditApi.getLogs(),
    ]);
    dashboardData.value = ov;
    pendingLeaves.value = (lv || []).filter(l => l.approve_status === "pending").slice(0, 5);
    recentStudents.value = (st?.rows || st || []).slice(0, 5);
    auditLogs.value = (au || []).slice(0, 10);
  } catch { /* handled */ }
};

onMounted(loadData);
</script>

<style scoped lang="scss">
.admin-dashboard {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-lg);
}

.welcome-banner {
  background: linear-gradient(135deg, #2a5c82 0%, #3a7aa6 100%);
  border-radius: var(--radius-lg);
  padding: var(--spacing-lg);
  color: white;
}

.banner-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.greeting {
  font-size: 24px;
  font-weight: 700;
  margin: 0 0 8px 0;
}

.subtitle {
  font-size: 14px;
  opacity: 0.9;
  margin: 0;
}

.health-badge {
  display: flex;
  align-items: center;
  gap: 8px;
  background: rgba(255, 255, 255, 0.15);
  padding: 8px 16px;
  border-radius: 20px;
  font-size: 14px;
}

.charts-row {
  margin-top: var(--spacing-md);
}

.todo-list,
.student-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.todo-item,
.student-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: var(--color-bg);
  border-radius: var(--radius-md);
}

.todo-icon {
  width: 40px;
  height: 40px;
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.todo-content,
.student-info {
  flex: 1;
}

.todo-title,
.student-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 2px;
}

.todo-time,
.student-meta {
  font-size: 12px;
  color: var(--color-text-secondary);
}
</style>
