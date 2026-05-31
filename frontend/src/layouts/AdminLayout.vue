<template>
  <div class="admin-layout">
    <el-container class="layout-container">
      <!-- 侧边栏 -->
      <el-aside :width="isCollapse ? '72px' : '260px'" class="sidebar">
        <div class="sidebar-header">
          <el-icon :size="28" color="#fff" class="school-logo"><Connection /></el-icon>
          <span v-if="!isCollapse" class="school-name">校联+协同平台</span>
        </div>
        <el-menu
          :default-active="activeMenu"
          :collapse="isCollapse"
          :unique-opened="true"
          class="sidebar-menu"
          router
        >
          <template v-for="item in menuItems" :key="item.path">
            <el-menu-item :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon>
              <template #title>{{ item.title }}</template>
            </el-menu-item>
          </template>
        </el-menu>
      </el-aside>

      <!-- 主内容区 -->
      <el-container class="main-container">
        <!-- 顶部栏 -->
        <el-header class="header">
          <div class="header-left">
            <div class="collapse-btn" @click="toggleCollapse">
              <el-icon v-if="!isCollapse"><Fold /></el-icon>
              <el-icon v-else><Expand /></el-icon>
            </div>
            <div class="breadcrumb">
              <el-breadcrumb separator="/">
                <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
                <el-breadcrumb-item v-if="currentPage">{{ currentPage }}</el-breadcrumb-item>
              </el-breadcrumb>
            </div>
          </div>
          <div class="header-right">
            <div class="notification-icon" @click="showNotifications">
              <el-badge :value="3" class="notification-badge">
                <el-icon><Bell /></el-icon>
              </el-badge>
            </div>
            <div class="user-dropdown">
              <el-dropdown @command="handleCommand">
                <div class="user-info">
                  <el-avatar :size="36" :src="userInfo?.avatar || ''" />
                  <span v-if="!isMobile" class="user-name">{{ userInfo?.realName || '用户' }}</span>
                  <el-icon><ArrowDown /></el-icon>
                </div>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="profile">
                      <el-icon><User /></el-icon>
                      个人中心
                    </el-dropdown-item>
                    <el-dropdown-item command="logout">
                      <el-icon><SwitchButton /></el-icon>
                      退出登录
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </div>
        </el-header>

        <!-- 内容区 -->
        <el-main class="main-content">
          <router-view />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script setup>
import { ref, computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import {
  Fold,
  Expand,
  Bell,
  User,
  SwitchButton,
  ArrowDown,
  DataAnalysis,
  Document,
  EditPen,
  Grid,
  Calendar,
  ChatDotRound,
  Setting,
  School,
} from "@element-plus/icons-vue";

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

const isCollapse = ref(false);
const isMobile = ref(window.innerWidth < 1024);

const userInfo = computed(() => authStore.userInfo);

const menuItems = computed(() => {
  const role = authStore.role;
  if (role === "school_admin" || role === "auditor") {
    return [
      { path: "/admin/dashboard", title: "数据总览", icon: DataAnalysis },
      { path: "/admin/notices", title: "通知管理", icon: Document },
      { path: "/admin/users", title: "用户管理", icon: User },
      { path: "/admin/audit", title: "审计日志", icon: Grid },
      { path: "/admin/settings", title: "系统设置", icon: Setting },
    ];
  } else if (role === "homeroom_teacher" || role === "subject_teacher") {
    return [
      { path: "/teacher/dashboard", title: "工作台", icon: DataAnalysis },
      { path: "/teacher/notices", title: "通知公告", icon: Document },
      { path: "/teacher/assignments", title: "作业管理", icon: EditPen },
      { path: "/teacher/attendance", title: "考勤请假", icon: Calendar },
      { path: "/teacher/messages", title: "家校沟通", icon: ChatDotRound },
      { path: "/teacher/settings", title: "系统设置", icon: Setting },
    ];
  }
  return [];
});

const activeMenu = computed(() => route.path);

const currentPage = computed(() => {
  const item = menuItems.value.find((m) => m.path === route.path);
  return item?.title || "";
});

const toggleCollapse = () => {
  isCollapse.value = !isCollapse.value;
};

const showNotifications = () => {
  // 通知面板逻辑
};

const handleCommand = (command) => {
  if (command === "logout") {
    authStore.logout();
    router.push("/login");
  } else if (command === "profile") {
    // 个人中心
  }
};

// 监听窗口大小变化
window.addEventListener("resize", () => {
  isMobile.value = window.innerWidth < 1024;
  if (isMobile.value) {
    isCollapse.value = true;
  }
});
</script>

<style scoped lang="scss">
.admin-layout {
  height: 100%;
}

.layout-container {
  height: 100%;
}

.sidebar {
  background: #1a2a3a;
  transition: width 0.3s;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.sidebar-header {
  height: 64px;
  display: flex;
  align-items: center;
  padding: 0 16px;
  gap: 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.school-logo {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.15);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.school-name {
  color: white;
  font-size: 16px;
  font-weight: 600;
  white-space: nowrap;
}

.sidebar-menu {
  flex: 1;
  border: none;
  background: transparent;
  padding-top: 16px;
}

.sidebar-menu:not(.el-menu--collapse) {
  width: 260px;
}

.sidebar-menu .el-menu-item {
  color: rgba(255, 255, 255, 0.7);
  margin: 0 8px;
  border-radius: 8px;
  margin-bottom: 4px;

  &:hover {
    background: rgba(255, 255, 255, 0.1);
    color: white;
  }

  &.is-active {
    background: var(--color-primary);
    color: white;
  }
}

.main-container {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.header {
  height: 64px;
  background: white;
  border-bottom: 1px solid var(--color-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.collapse-btn {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;

  &:hover {
    background: var(--color-bg);
  }

  .el-icon {
    font-size: 20px;
    color: var(--color-text-secondary);
  }
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.notification-icon {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  cursor: pointer;
  transition: background 0.2s;

  &:hover {
    background: var(--color-bg);
  }

  .el-icon {
    font-size: 20px;
    color: var(--color-text-secondary);
  }
}

.user-dropdown {
  .user-info {
    display: flex;
    align-items: center;
    gap: 8px;
    cursor: pointer;
    padding: 4px 8px;
    border-radius: 8px;
    transition: background 0.2s;

    &:hover {
      background: var(--color-bg);
    }

    .user-name {
      font-size: 14px;
      color: var(--color-text-primary);
    }

    .el-icon {
      font-size: 12px;
      color: var(--color-text-secondary);
    }
  }
}

.main-content {
  background: var(--color-bg);
  padding: 24px;
  overflow-y: auto;
}
</style>
