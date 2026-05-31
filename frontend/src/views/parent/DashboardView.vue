<template>
  <div class="parent-dashboard">
    <!-- Header -->
    <div class="header-card">
      <div class="header-bg"></div>
      <div class="header-content">
        <div class="student-info">
          <div class="avatar-group">
            <el-icon :size="48" color="white"><UserFilled /></el-icon>
          </div>
          <div class="info-text">
            <h2 class="student-name">{{ userInfo?.realName || '家长' }}</h2>
            <p class="student-class" v-if="myStudents.length > 0">
              监护学生：{{ myStudents[0].student_name }}{{ primaryStudentClass ? '（' + primaryStudentClass + '）' : '' }}
            </p>
            <p class="student-class" v-else>
              <el-button type="primary" link style="color: rgba(255,255,255,0.9)" @click="router.push('/parent/profile')">绑定学生</el-button>
            </p>
          </div>
        </div>
        <!-- Quick Stats -->
        <div class="quick-stats">
          <div class="stat-item">
            <div class="stat-icon attendance"><el-icon><CircleCheck /></el-icon></div>
            <span>今日考勤</span>
            <span class="status" :class="todayAttendance.status">{{ todayAttendance.label }}</span>
          </div>
          <div class="stat-item">
            <div class="stat-icon homework"><el-icon><Document /></el-icon></div>
            <span>本周作业</span>
            <span class="count">{{ assignmentCount }}</span>
          </div>
          <div class="stat-item">
            <div class="stat-icon notice"><el-icon><Bell /></el-icon></div>
            <span>未读通知</span>
            <span class="count" :class="{ warn: unreadNoticeCount > 0 }">{{ unreadNoticeCount }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- Latest Notice -->
    <div v-if="latestNotice" class="notice-banner" @click="router.push('/parent/notices')">
      <el-icon><Notification /></el-icon>
      <span class="notice-text text-ellipsis">{{ latestNotice.title }}</span>
      <el-icon class="arrow"><ArrowRight /></el-icon>
    </div>

    <!-- Recent Notices -->
    <div class="section">
      <div class="section-header">
        <h3>最新通知</h3>
        <el-button type="primary" link @click="router.push('/parent/notices')">更多</el-button>
      </div>
      <div class="notice-cards" v-if="recentNotices.length > 0">
        <div v-for="n in recentNotices" :key="n.id" class="notice-card card" @click="router.push('/parent/notices')">
          <div class="notice-card-header">
            <span class="notice-card-title">{{ n.title }}</span>
            <el-tag v-if="!n.read_at" type="danger" size="small">未读</el-tag>
            <el-tag v-else type="info" size="small">已读</el-tag>
          </div>
          <p class="notice-card-content text-ellipsis-2">{{ n.content }}</p>
          <span class="notice-card-time">{{ fmtDate(n.published_at) }}</span>
        </div>
      </div>
      <el-empty v-else description="暂无通知" :image-size="60" />
    </div>

    <!-- Assignments -->
    <div class="section">
      <div class="section-header">
        <h3>近期作业</h3>
        <el-button type="primary" link @click="router.push('/parent/assignments')">查看全部</el-button>
      </div>
      <div class="assignment-cards" v-if="recentAssignments.length > 0">
        <div v-for="a in recentAssignments" :key="a.id" class="card assignment-card-item">
          <div class="assign-info">
            <div class="assign-title">{{ a.title }}</div>
            <div class="assign-meta">
              <span>{{ a.subject_name }}</span>
              <span v-if="a.due_at">· 截止 {{ fmtDate(a.due_at) }}</span>
            </div>
          </div>
          <div class="assign-status">
            <el-tag v-if="a.submit_status === 'submitted'" type="success" size="small">已提交</el-tag>
            <el-tag v-else-if="a.submit_status === 'graded'" type="primary" size="small">已批改</el-tag>
            <el-tag v-else type="warning" size="small">待提交</el-tag>
            <span v-if="a.score" class="assign-score">{{ a.score }}分</span>
          </div>
        </div>
      </div>
      <el-empty v-else description="暂无作业" :image-size="60" />
    </div>

    <!-- Messages Preview -->
    <div class="section">
      <div class="section-header">
        <h3>家校沟通</h3>
        <el-button type="primary" link @click="router.push('/parent/messages')">查看全部</el-button>
      </div>
      <div class="card message-card" v-if="latestConversation" @click="router.push('/parent/messages')">
        <el-avatar :size="44">{{ latestConversation.teacher_name?.charAt(0) || '教' }}</el-avatar>
        <div class="message-content">
          <div class="message-header">
            <span class="sender-name">{{ latestConversation.teacher_name }}</span>
            <span class="message-time">{{ fmtDate(latestConversation.latest_message_at) }}</span>
          </div>
          <p class="message-preview text-ellipsis">
            {{ latestConversation.latest_content || '暂无消息' }}
          </p>
        </div>
        <el-badge v-if="latestConversation.unread_count > 0" :value="latestConversation.unread_count" />
      </div>
      <el-empty v-else description="暂无消息" :image-size="60" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from "vue";
import { useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import { CircleCheck, Document, Bell, Notification, ArrowRight, UserFilled } from "@element-plus/icons-vue";
import { studentApi } from "@/api/students";
import { noticeApi } from "@/api/notice";
import { assignmentApi } from "@/api/assignment";
import { attendanceApi } from "@/api/attendance";
import { messagesApi } from "@/api/messages";

const router = useRouter();
const authStore = useAuthStore();
const userInfo = computed(() => authStore.userInfo);
const myStudents = ref([]);
const latestNotice = ref(null);
const recentNotices = ref([]);
const recentAssignments = ref([]);
const todayAttendance = ref({ status: "normal", label: "未知" });
const assignmentCount = ref(0);
const unreadNoticeCount = ref(0);
const latestConversation = ref(null);

const primaryStudentClass = computed(() => {
  if (myStudents.value.length === 0) return "";
  const s = myStudents.value[0];
  return s.grade_name + s.class_name || s.class_name;
});

const fmtDate = (d) => {
  if (!d) return "-";
  return new Date(d).toLocaleString("zh-CN", { month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit" });
};

const loadData = async () => {
  try {
    const students = await studentApi.getMyStudents();
    myStudents.value = students || [];
  } catch { /* */ }

  try {
    const notices = await noticeApi.getList();
    recentNotices.value = (notices || []).slice(0, 3);
    latestNotice.value = notices?.[0] || null;
    unreadNoticeCount.value = (notices || []).filter(n => !n.read_at).length;
  } catch { /* */ }

  try {
    const assignments = await assignmentApi.getList();
    recentAssignments.value = (assignments || []).slice(0, 3);
    assignmentCount.value = (assignments || []).length;
  } catch { /* */ }

  try {
    const records = await attendanceApi.getRecords();
    if (records?.length > 0) {
      const today = records[0];
      const s = today.attendance_status;
      const map = { present: '正常', late: '迟到', early: '早退', absent: '缺勤', leave: '请假' };
      const isGood = s === 'present' || s === 'late';
      todayAttendance.value = { status: isGood ? 'normal' : 'warn', label: map[s] || s || '未知' };
    }
  } catch { /* */ }

  try {
    const conversations = await messagesApi.getConversations();
    latestConversation.value = conversations?.[0] || null;
  } catch { /* */ }
};

onMounted(loadData);
</script>

<style scoped lang="scss">
.parent-dashboard {
  padding: 0 var(--spacing-md) var(--spacing-lg);
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
}

.header-card {
  position: relative;
  margin: 0 calc(-1 * var(--spacing-md));
  padding: 0 var(--spacing-md);
  overflow: hidden;
}

.header-bg {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 180px;
  background: linear-gradient(135deg, #2a5c82 0%, #3a7aa6 100%);
  border-radius: 0 0 var(--radius-lg) var(--radius-lg);
}

.header-content {
  position: relative;
  padding-top: var(--spacing-lg);
}

.student-info {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  margin-bottom: var(--spacing-lg);
}

.student-name {
  font-size: 22px;
  font-weight: 700;
  color: white;
  margin: 0 0 4px 0;
}

.student-class {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.9);
  margin: 0;
}

.quick-stats {
  display: flex;
  background: white;
  border-radius: var(--radius-lg);
  padding: var(--spacing-md);
  box-shadow: var(--shadow-card);
  justify-content: space-around;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.stat-icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;

  &.attendance { background: rgba(58, 155, 140, 0.1); color: var(--color-success); }
  &.homework { background: rgba(233, 138, 94, 0.1); color: var(--color-warning); }
  &.notice { background: rgba(42, 92, 130, 0.1); color: var(--color-primary); }

  .el-icon { font-size: 20px; }
}

.status {
  font-weight: 500;
  &.normal { color: var(--color-success); }
  &.warn { color: var(--color-danger); }
}

.count {
  font-weight: 600;
  color: var(--color-text-primary);
  &.warn { color: var(--color-danger); }
}

.notice-banner {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  background: rgba(42, 92, 130, 0.08);
  border: 1px solid rgba(42, 92, 130, 0.15);
  border-radius: var(--radius-md);
  padding: var(--spacing-md);
  color: var(--color-primary);
  cursor: pointer;

  .notice-text { flex: 1; font-size: 14px; }
  .arrow { flex-shrink: 0; }
}

.section {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;

  h3 {
    font-size: 18px;
    font-weight: 600;
    color: var(--color-text-primary);
    margin: 0;
  }
}

.card {
  background: white;
  border-radius: var(--radius-lg);
  padding: var(--spacing-md);
  box-shadow: var(--shadow-card);
}

.notice-cards {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.notice-card {
  cursor: pointer;
  transition: box-shadow 0.2s;
  &:hover { box-shadow: var(--shadow-hover); }
}

.notice-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.notice-card-title {
  font-size: 15px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.notice-card-content {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin: 0 0 4px 0;
}

.notice-card-time {
  font-size: 12px;
  color: var(--color-text-disabled);
}

.assignment-cards {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.assignment-card-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.assign-info { flex: 1; }
.assign-title { font-size: 15px; font-weight: 500; color: var(--color-text-primary); margin-bottom: 2px; }
.assign-meta { font-size: 12px; color: var(--color-text-secondary); }
.assign-status { display: flex; flex-direction: column; align-items: flex-end; gap: 4px; }
.assign-score { font-size: 13px; font-weight: 600; color: var(--color-primary); }

.message-card {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  cursor: pointer;
  transition: box-shadow 0.2s;
  &:hover { box-shadow: var(--shadow-hover); }
}

.message-avatar { flex-shrink: 0; }
.message-content { flex: 1; min-width: 0; }

.message-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.sender-name { font-size: 15px; font-weight: 500; color: var(--color-text-primary); }
.message-time { font-size: 12px; color: var(--color-text-secondary); }
.message-preview { font-size: 14px; color: var(--color-text-secondary); margin: 0; }
</style>
