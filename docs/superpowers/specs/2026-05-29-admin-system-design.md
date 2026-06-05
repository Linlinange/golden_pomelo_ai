# 前后台分离 + 管理系统设计

日期：2026-05-29 | 状态：已批准

## 目标

将当前混合式项目拆分为**用户端**和**管理端**两套独立前端应用，共享一个 Spring Boot 后端。管理端基于 vue-pure-admin 精简版构建。

## 架构

```
用户端 web/ (:5173) ──────┐
                           ├──> Spring Boot (:8080) ──> MySQL
管理端 admin/ (:3000) ─────┘     JWT Auth + CORS 双源
```

## 管理端功能模块

| 模块 | 页面 | 复用接口 |
|------|------|---------|
| 登录 | /login → 手机号+密码 → role=ADMIN 校验 | POST /api/auth/login（已有） |
| 仪表盘 | /dashboard → 4统计卡片 + 6图表 | GET /api/admin/dashboard（新建） |
| 产品管理 | /products 列表/新增/编辑/删除/上下架 | /api/admin/products/**（已有） |
| 题目管理 | /questions 题目+选项 CRUD | /api/admin/quiz/**（已有） |
| 用户管理 | /users 列表/查看/禁用 | GET/PUT /api/admin/users（新建） |
| 推荐记录 | /records 列表/详情 | GET /api/admin/records（新建） |

## 后端改动

### 新增

- `CorsConfig.java` — 允许 :5173 + :3000 双源
- `DashboardController.java` — GET /api/admin/dashboard 返回完整统计数据
- `AdminUserController.java` — GET/PUT /api/admin/users 用户管理 + GET /api/admin/records 记录查询

### 不改

- AuthController、ProductController、QuizController、FileController
- AdminController（products/quiz/config CRUD）
- 所有 Entity、Mapper、Service

## 前端改动

### 用户端 web/

- 删除：AdminView.vue、router 中 /admin 路由、api/request.js 中 admin* 方法、AppHeader 管理入口
- 保持：其余所有页面和功能不变

### 管理端 admin/

- 新建独立 Vite 项目，基于 vue-pure-admin 精简版
- 8 个页面：login / dashboard / products / products/create / products/:id/edit / questions / users / records
- 主题色覆盖：--el-color-primary: #4a8c5c, --el-color-warning: #f0853b

## 仪表盘数据结构

GET /api/admin/dashboard 返回 JSON：

- stats: productCount, userCount, totalRecommendCount, todayRecommendCount
- recommendTrend: [{date, count}] 近30天
- productRanking: [{productId, productName, count}] Top 6
- categoryDistribution: [{category, count}]
- sceneDistribution: [{scene, count}]
- budgetDistribution: [{range, count}]
- recentRecords: [{id, userId, phone, productNames, createTime}] 最近10条

## 登录鉴权流程

1. 管理端 POST /api/auth/login → {token, role}
2. 前端判断 role === "ADMIN"，否则拒绝进入
3. 后端所有 /api/admin/** 已有 @PreAuthorize("hasRole('ADMIN')") 保护

## 不做

- 不新增数据库表
- 不修改现有业务逻辑
- 小程序端暂不改动
