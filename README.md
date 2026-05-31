# 中小学智慧家校共育管理系统

本仓库已按需求文档落地一个可运行的 Web 版 MVP：

- 后端：`Spring Boot 3 + Spring Security + JWT + MySQL`
- 前端：`Vue 3 + Vite + Vue Router + Axios`
- 账号体系：支持注册/登录，按角色进入管理员/教师/家长三端工作台

## 已完成范围（约 50% 核心功能）

### 一、通用能力
- 用户注册/登录（JWT 鉴权）
- 角色权限分流（`school_admin` / `homeroom_teacher` / `subject_teacher` / `parent`）
- 三端概览 KPI 工作台

### 二、管理员端（已完成核心）
- 管理员驾驶舱数据概览
- 可查看全局请假/通知/用户核心指标

### 三、教师端（已完成核心）
- 发布通知（定向班级）
- 发布作业（自动生成学生提交槽位）
- 查看本人通知与作业列表

### 四、家长端（已完成核心）
- 查看通知并回执（确认已读）
- 查看作业列表与提交状态
- 发起请假申请并查看审批状态

## 数据库准备

1. 在 MySQL 8 中执行：`docs/数据库设计.sql`
2. （可选）执行示例数据：`backend/src/main/resources/demo-data.sql`

## 在 IDEA 运行后端

1. 使用 IDEA 打开 `backend` 目录（Maven 工程）
2. 配置数据库连接（`backend/src/main/resources/application.yml`）
3. 启动主类：`com.schoolparent.backend.SchoolParentApplication`
4. 后端地址：`http://localhost:8080`

可用健康检查：
- `GET http://localhost:8080/api/health`

## 运行前端

在 `frontend` 目录执行：

```bash
npm install
npm run dev
```

前端地址：
- `http://localhost:5173`

## 关键接口

- `POST /api/auth/register` 注册
- `POST /api/auth/login` 登录
- `GET /api/auth/me` 当前登录用户
- `GET /api/dashboard/overview` 三端首页概览
- `GET/POST /api/notices` 通知列表/发布
- `POST /api/notices/{id}/read` 家长回执
- `GET/POST /api/assignments` 作业列表/发布
- `POST /api/assignments/{id}/submit` 家长提交作业
- `GET/POST /api/leaves` 请假列表/申请
- `POST /api/leaves/{id}/approve` 教师/管理员审批

## 当前版本说明

本次为“从 0 到可跑通”的阶段成果，优先实现了：
- 可在 IDEA 中直接运行
- 数据库联通和真实表结构映射
- 登录注册与三端关键闭环

剩余 50%（如成绩更正闭环、审计检索、课程调课、成长档案导出、班级动态评论治理等）可在当前代码基础上继续迭代。
