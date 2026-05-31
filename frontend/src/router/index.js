import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "@/stores/auth";

const routes = [
  {
    path: "/login",
    name: "login",
    component: () => import("@/views/LoginView.vue"),
    meta: { requiresAuth: false },
  },
  {
    path: "/register",
    name: "register",
    component: () => import("@/views/RegisterView.vue"),
    meta: { requiresAuth: false },
  },
  {
    path: "/",
    redirect: "/login",
  },
  // 管理员端路由
  {
    path: "/admin",
    component: () => import("@/layouts/AdminLayout.vue"),
    meta: { requiresAuth: true, role: ["school_admin", "auditor"] },
    children: [
      {
        path: "",
        redirect: "/admin/dashboard",
      },
      {
        path: "dashboard",
        name: "AdminDashboard",
        component: () => import("@/views/admin/DashboardView.vue"),
      },
      {
        path: "notices",
        name: "AdminNotices",
        component: () => import("@/views/admin/NoticesView.vue"),
      },
      {
        path: "users",
        name: "AdminUsers",
        component: () => import("@/views/admin/UsersView.vue"),
      },
      {
        path: "audit",
        name: "AdminAudit",
        component: () => import("@/views/admin/AuditView.vue"),
      },
      {
        path: "settings",
        name: "AdminSettings",
        component: () => import("@/views/admin/SettingsView.vue"),
      },
    ],
  },
  // 教师端路由
  {
    path: "/teacher",
    component: () => import("@/layouts/AdminLayout.vue"),
    meta: { requiresAuth: true, role: ["homeroom_teacher", "subject_teacher"] },
    children: [
      {
        path: "",
        redirect: "/teacher/dashboard",
      },
      {
        path: "dashboard",
        name: "TeacherDashboard",
        component: () => import("@/views/teacher/DashboardView.vue"),
      },
      {
        path: "notices",
        name: "TeacherNotices",
        component: () => import("@/views/teacher/NoticesView.vue"),
      },
      {
        path: "assignments",
        name: "TeacherAssignments",
        component: () => import("@/views/teacher/AssignmentsView.vue"),
      },
      {
        path: "attendance",
        name: "TeacherAttendance",
        component: () => import("@/views/teacher/AttendanceView.vue"),
      },
      {
        path: "messages",
        name: "TeacherMessages",
        component: () => import("@/views/teacher/MessagesView.vue"),
      },
      {
        path: "settings",
        name: "TeacherSettings",
        component: () => import("@/views/teacher/SettingsView.vue"),
      },
    ],
  },
  // 家长端路由
  {
    path: "/parent",
    component: () => import("@/layouts/ParentLayout.vue"),
    meta: { requiresAuth: true, role: "parent" },
    children: [
      {
        path: "",
        redirect: "/parent/dashboard",
      },
      {
        path: "dashboard",
        name: "ParentDashboard",
        component: () => import("@/views/parent/DashboardView.vue"),
      },
      {
        path: "notices",
        name: "ParentNotices",
        component: () => import("@/views/parent/NoticesView.vue"),
      },
      {
        path: "assignments",
        name: "ParentAssignments",
        component: () => import("@/views/parent/AssignmentsView.vue"),
      },
      {
        path: "messages",
        name: "ParentMessages",
        component: () => import("@/views/parent/MessagesView.vue"),
      },
      {
        path: "profile",
        name: "ParentProfile",
        component: () => import("@/views/parent/ProfileView.vue"),
      },
    ],
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

router.beforeEach((to, from, next) => {
  const authStore = useAuthStore();
  const token = authStore.token;
  const userRole = authStore.role;

  // 不需要登录的页面
  if (!to.meta.requiresAuth) {
    if (token && (to.path === "/login" || to.path === "/register")) {
      // 已登录用户跳转到对应首页
      const redirectMap = {
        school_admin: "/admin/dashboard",
        auditor: "/admin/dashboard",
        homeroom_teacher: "/teacher/dashboard",
        subject_teacher: "/teacher/dashboard",
        parent: "/parent/dashboard",
      };
      next(redirectMap[userRole] || "/");
    } else {
      next();
    }
    return;
  }

  // 需要登录的页面
  if (!token) {
    next("/login");
    return;
  }

  // 检查角色权限
  if (to.meta.role) {
    const allowedRoles = Array.isArray(to.meta.role) ? to.meta.role : [to.meta.role];
    if (!allowedRoles.includes(userRole)) {
      // 角色不匹配，跳转到对应首页
      const redirectMap = {
        school_admin: "/admin/dashboard",
        auditor: "/admin/dashboard",
        homeroom_teacher: "/teacher/dashboard",
        subject_teacher: "/teacher/dashboard",
        parent: "/parent/dashboard",
      };
      next(redirectMap[userRole] || "/login");
      return;
    }
  }

  next();
});

export default router;
