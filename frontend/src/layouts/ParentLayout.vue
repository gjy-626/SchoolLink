<template>
  <div class="parent-layout">
    <!-- 主内容区 -->
    <div class="main-content">
      <router-view />
    </div>

    <!-- 底部导航栏 -->
    <div class="bottom-nav">
      <div
        v-for="item in navItems"
        :key="item.path"
        class="nav-item"
        :class="{ active: isActive(item.path) }"
        @click="navigateTo(item.path)"
      >
        <el-icon class="nav-icon"><component :is="item.icon" /></el-icon>
        <span class="nav-label">{{ item.title }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import { HomeFilled, Document, EditPen, UserFilled, ChatDotRound } from "@element-plus/icons-vue";

const route = useRoute();
const router = useRouter();

const navItems = [
  { path: "/parent/dashboard", title: "首页", icon: HomeFilled },
  { path: "/parent/notices", title: "通知", icon: Document },
  { path: "/parent/assignments", title: "作业", icon: EditPen },
  { path: "/parent/messages", title: "沟通", icon: ChatDotRound },
  { path: "/parent/profile", title: "我的", icon: UserFilled },
];

const isActive = (path) => {
  return route.path === path;
};

const navigateTo = (path) => {
  router.push(path);
};
</script>

<style scoped lang="scss">
.parent-layout {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--color-bg);
}

.main-content {
  flex: 1;
  overflow-y: auto;
  padding-bottom: calc(var(--bottom-nav-height) + env(safe-area-inset-bottom, 0px));
}

.bottom-nav {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  height: calc(var(--bottom-nav-height) + env(safe-area-inset-bottom, 0px));
  background: white;
  display: flex;
  justify-content: space-around;
  align-items: flex-start;
  padding-top: 8px;
  padding-bottom: env(safe-area-inset-bottom, 0px);
  box-shadow: 0 -4px 12px rgba(0, 0, 0, 0.04);
  z-index: 100;
}

.nav-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  cursor: pointer;
  transition: all 0.2s;

  &:active {
    transform: scale(0.95);
  }

  .nav-icon {
    font-size: 24px;
    color: var(--color-text-secondary);
    transition: color 0.2s;
  }

  .nav-label {
    font-size: 11px;
    color: var(--color-text-secondary);
    transition: color 0.2s;
  }

  &.active {
    .nav-icon {
      color: var(--color-primary);
    }

    .nav-label {
      color: var(--color-primary);
      font-weight: 500;
    }
  }
}
</style>
