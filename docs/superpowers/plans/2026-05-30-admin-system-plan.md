# 前后台分离 + 管理后台 — 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 将当前混合项目拆分为用户端 web/ + 管理端 admin/ 两套独立前端，共享 Spring Boot 后端

**Architecture:** 用户端 :5173 + 管理端 :3000 → Spring Boot :8080 → MySQL，JWT + CORS 双源

**Tech Stack:** Spring Boot 3.2, MyBatis-Plus, JWT, Vue 3, Element-Plus, vue-pure-admin

---

### Task 1: 后端 — CORS 双源配置

**Files:**
- Create: `backend/src/main/java/com/pomelo/ai/config/CorsConfig.java`

- [ ] **Step 1: 创建 CorsConfig**

```java
package com.pomelo.ai.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("*")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
cd D:/v1.0/backend && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/pomelo/ai/config/CorsConfig.java
git commit -m "feat: add CORS config for front/back separation"
```

---

### Task 2: 后端 — DashboardController 仪表盘统计

**Files:**
- Create: `backend/src/main/java/com/pomelo/ai/controller/DashboardController.java`
- Create: `backend/src/main/java/com/pomelo/ai/dto/DashboardVO.java`

整体返回结构：
```java
@Data @Builder
class DashboardVO {
    private Stats stats;
    private List<TrendPoint> recommendTrend;
    private List<ProductRank> productRanking;
    private List<CategoryDist> categoryDistribution;
    private List<SceneDist> sceneDistribution;
    private List<BudgetDist> budgetDistribution;
    private List<RecentRecord> recentRecords;

    @Data @Builder
    public static class Stats {
        private long productCount, userCount, totalRecommendCount, todayRecommendCount;
    }
    @Data @Builder
    public static class TrendPoint {
        private String date; private long count;
    }
    @Data @Builder
    public static class ProductRank {
        private Long productId; private String productName; private long count;
    }
    @Data @Builder
    public static class CategoryDist {
        private String category; private long count;
    }
    @Data @Builder
    public static class SceneDist {
        private String scene; private long count;
    }
    @Data @Builder
    public static class BudgetDist {
        private String range; private long count;
    }
    @Data @Builder
    public static class RecentRecord {
        private Long id; private Long userId; private String phone; private String productNames; private String createTime;
    }
}
```

- [ ] **Step 1: 创建 DashboardVO.java**

路径：`backend/src/main/java/com/pomelo/ai/dto/DashboardVO.java`
使用 Lombok @Data @Builder，包含上述所有内部类。

- [ ] **Step 2: 创建 DashboardController.java**

```java
package com.pomelo.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pomelo.ai.common.Result;
import com.pomelo.ai.dto.DashboardVO;
import com.pomelo.ai.entity.*;
import com.pomelo.ai.mapper.*;
import com.pomelo.ai.utils.TokenUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class DashboardController {

    private final PomeloKnowledgeMapper productMapper;
    private final SysUserMapper userMapper;
    private final RecommendRecordMapper recordMapper;
    private final QuizQuestionMapper questionMapper;

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<DashboardVO> dashboard() {
        // Stats
        long productCount = productMapper.selectCount(null);
        long userCount = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getStatus, 1));
        long totalRecommendCount = recordMapper.selectCount(null);
        long todayRecommendCount = recordMapper.selectCount(
                new LambdaQueryWrapper<RecommendRecord>()
                        .ge(RecommendRecord::getCreateTime, LocalDate.now().atStartOfDay()));

        DashboardVO.Stats stats = DashboardVO.Stats.builder()
                .productCount(productCount).userCount(userCount)
                .totalRecommendCount(totalRecommendCount).todayRecommendCount(todayRecommendCount)
                .build();

        // Recommend trend (last 30 days)
        List<DashboardVO.TrendPoint> trend = new ArrayList<>();
        for (int i = 29; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            long count = recordMapper.selectCount(
                    new LambdaQueryWrapper<RecommendRecord>()
                            .ge(RecommendRecord::getCreateTime, day.atStartOfDay())
                            .lt(RecommendRecord::getCreateTime, day.plusDays(1).atStartOfDay()));
            trend.add(DashboardVO.TrendPoint.builder()
                    .date(day.format(DateTimeFormatter.ofPattern("MM-dd")))
                    .count(count).build());
        }

        // Product ranking (top 6)
        List<GoldenPomeloKnowledge> products = productMapper.selectList(
                new LambdaQueryWrapper<GoldenPomeloKnowledge>().eq(GoldenPomeloKnowledge::getStatus, 1));
        List<DashboardVO.ProductRank> ranking = products.stream()
                .map(p -> DashboardVO.ProductRank.builder()
                        .productId(p.getId()).productName(p.getPomeloName())
                        .count(p.getRecCount() != null ? p.getRecCount().longValue() : 0L).build())
                .sorted((a, b) -> Long.compare(b.getCount(), a.getCount()))
                .limit(6).collect(Collectors.toList());

        // Category distribution
        Map<String, Long> catMap = products.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getCategory() != null ? p.getCategory() : "其他", Collectors.counting()));
        List<DashboardVO.CategoryDist> catDist = catMap.entrySet().stream()
                .map(e -> DashboardVO.CategoryDist.builder().category(e.getKey()).count(e.getValue()).build())
                .collect(Collectors.toList());

        // Scene distribution (from recent records' quiz answers)
        List<DashboardVO.SceneDist> sceneDist = buildSceneDist();
        List<DashboardVO.BudgetDist> budgetDist = buildBudgetDist();

        // Recent records
        List<RecommendRecord> recentRecords = recordMapper.selectList(
                new LambdaQueryWrapper<RecommendRecord>()
                        .orderByDesc(RecommendRecord::getCreateTime).last("LIMIT 10"));
        List<DashboardVO.RecentRecord> recent = recentRecords.stream().map(r -> {
            String phone = "";
            try {
                SysUser u = userMapper.selectById(r.getUserId());
                if (u != null) phone = u.getPhone().replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2");
            } catch (Exception ignored) {}
            return DashboardVO.RecentRecord.builder()
                    .id(r.getId()).userId(r.getUserId()).phone(phone)
                    .createTime(r.getCreateTime() != null ? r.getCreateTime().format(DateTimeFormatter.ofPattern("MM-dd HH:mm")) : "")
                    .build();
        }).collect(Collectors.toList());

        DashboardVO vo = DashboardVO.builder()
                .stats(stats).recommendTrend(trend).productRanking(ranking)
                .categoryDistribution(catDist).sceneDistribution(sceneDist)
                .budgetDistribution(budgetDist).recentRecords(recent).build();
        return Result.ok(vo);
    }

    private List<DashboardVO.SceneDist> buildSceneDist() { return Collections.emptyList(); }
    private List<DashboardVO.BudgetDist> buildBudgetDist() { return Collections.emptyList(); }
}
```

- [ ] **Step 3: 编译验证**

```bash
cd D:/v1.0/backend && mvn compile -q
```

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/pomelo/ai/dto/DashboardVO.java backend/src/main/java/com/pomelo/ai/controller/DashboardController.java
git commit -m "feat: add dashboard stats API with trends, rankings, distributions"
```

---

### Task 3: 后端 — AdminUserController 用户管理 + 记录查询

**Files:**
- Create: `backend/src/main/java/com/pomelo/ai/controller/AdminUserController.java`

- [ ] **Step 1: 创建 AdminUserController**

```java
package com.pomelo.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pomelo.ai.common.Result;
import com.pomelo.ai.entity.RecommendRecord;
import com.pomelo.ai.entity.SysUser;
import com.pomelo.ai.mapper.RecommendRecordMapper;
import com.pomelo.ai.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminUserController {

    private final SysUserMapper userMapper;
    private final RecommendRecordMapper recordMapper;

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Page<SysUser>> listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            qw.like(SysUser::getPhone, keyword);
        }
        qw.orderByDesc(SysUser::getCreateTime);
        qw.select(SysUser.class, info -> !"passwordHash".equals(info.getColumn()));
        Page<SysUser> result = userMapper.selectPage(new Page<>(page, size), qw);
        return Result.ok(result);
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<SysUser> getUser(@PathVariable Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) return Result.fail(404, "用户不存在");
        user.setPasswordHash(null);
        return Result.ok(user);
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        SysUser user = userMapper.selectById(id);
        if (user == null) return Result.fail(404, "用户不存在");
        if (body.containsKey("status")) user.setStatus(((Number) body.get("status")).intValue());
        userMapper.updateById(user);
        return Result.ok();
    }

    @GetMapping("/records")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Page<RecommendRecord>> listRecords(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        LambdaQueryWrapper<RecommendRecord> qw = new LambdaQueryWrapper<>();
        qw.orderByDesc(RecommendRecord::getCreateTime);
        return Result.ok(recordMapper.selectPage(new Page<>(page, size), qw));
    }

    @GetMapping("/records/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<RecommendRecord> getRecord(@PathVariable Long id) {
        return Result.ok(recordMapper.selectById(id));
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
cd D:/v1.0/backend && mvn compile -q
```

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/pomelo/ai/controller/AdminUserController.java
git commit -m "feat: add admin user management and record query APIs"
```

---

### Task 4: 前端 web/ — 清理管理员相关内容

**Files:**
- Delete: `web/src/views/AdminView.vue`
- Modify: `web/src/router/index.js` — 删除 /admin 路由
- Modify: `web/src/api/request.js` — 删除 admin* 方法
- Modify: `web/src/components/AppHeader.vue` — 删除管理入口（如有）

- [ ] **Step 1: 删除 AdminView.vue**

```bash
rm D:/v1.0/web/src/views/AdminView.vue
```

- [ ] **Step 2: 修改 router/index.js，删除 admin 路由**

将 routes 数组中：
```js
{ path: '/admin', name: 'admin', component: ..., meta: { requiresAuth: true, requiresAdmin: true } },
```
这一行删除。

- [ ] **Step 3: 修改 api/request.js，删除 admin* 方法**

删除以下方法：
- `adminGetProducts`, `adminCreateProduct`, `adminUpdateProduct`, `adminDeleteProduct`
- `adminGetQuestions`, `adminCreateQuestion`, `adminUpdateQuestion`, `adminDeleteQuestion`
- `adminGetOptions`, `adminCreateOption`, `adminUpdateOption`, `adminDeleteOption`
- `adminGetConfig`, `adminUpdateConfig`

- [ ] **Step 4: 修改 AppHeader.vue，删除管理入口**（如果有的话）

- [ ] **Step 5: 构建验证**

```bash
cd D:/v1.0/web && npm run build
```
Expected: 构建成功，无 import 错误

- [ ] **Step 6: Commit**

---

### Task 5: 前端 admin/ — 脚手架新项目

使用 vue-pure-admin 精简版创建管理端项目。

- [ ] **Step 1: 克隆精简版到新目录**

```bash
cd D:/v1.0
git clone https://github.com/pure-admin/vue-pure-admin.git admin
cd admin
# 精简版在 thin 分支或子目录，根据实际结构调整
npm install
```

- [ ] **Step 2: 配置 Vite proxy 指向 8080**

修改 `admin/vite.config.ts`，确保 proxy 配置：
```ts
proxy: { '/api': { target: 'http://127.0.0.1:8080', changeOrigin: true } }
```

- [ ] **Step 3: 配置 Element-Plus 主题色**

在 styles 目录覆盖 CSS 变量：
```scss
:root {
  --el-color-primary: #4a8c5c;
  --el-color-primary-light-3: #6ea678;
  --el-color-primary-light-5: #92bf9a;
  --el-color-primary-light-7: #b7d8bd;
  --el-color-primary-light-8: #c9e5d0;
  --el-color-primary-light-9: #dcf1e2;
  --el-color-primary-dark-2: #3b7049;
  --el-color-warning: #f0853b;
}
```

- [ ] **Step 4: Commit**

---

### Task 6: 管理端 — API 对接层

**Files:**
- Create: `admin/src/api/auth.ts`
- Create: `admin/src/api/product.ts`
- Create: `admin/src/api/question.ts`
- Create: `admin/src/api/user.ts`
- Create: `admin/src/api/dashboard.ts`

- [ ] **Step 1: 创建 auth.ts**（登录 + 权限判断）

对接 POST /api/auth/login，返回 {token, role}，非 ADMIN 拒绝。

- [ ] **Step 2: 创建 product.ts**（产品 CRUD）

对接 /api/admin/products GET/POST/PUT/DELETE + /api/upload POST

- [ ] **Step 3: 创建 question.ts**（题目+选项 CRUD）

对接 /api/admin/quiz/questions GET/POST/PUT/DELETE + /api/admin/quiz/options GET/POST/PUT/DELETE

- [ ] **Step 4: 创建 user.ts**（用户管理）

对接 /api/admin/users GET/PUT + /api/admin/records GET

- [ ] **Step 5: 创建 dashboard.ts**（仪表盘数据）

对接 GET /api/admin/dashboard

- [ ] **Step 6: Commit**

---

### Task 7: 管理端 — 8 个页面构建

基于 vue-pure-admin 精简版的页面模板，构建：

1. **Login** — 手机号+密码登录，role 校验
2. **Dashboard** — 4 统计卡片 + ECharts 图表（折线/柱状/饼图）
3. **Products** — el-table + el-form + el-dialog CRUD
4. **Questions** — 题目列表 + 选项子表格
5. **Users** — 用户列表，支持搜索/禁用
6. **Records** — 推荐记录列表，支持查看详情

- [ ] **Step 1-6: 逐个构建页面**
- [ ] **每完成一个页面 commit 一次**

---

### Task 8: 联调验证

- [ ] **Step 1: 启动后端**

```bash
cd D:/v1.0/backend && mvn spring-boot:run
```

- [ ] **Step 2: 启动管理端**

```bash
cd D:/v1.0/admin && npm run dev
```

- [ ] **Step 3: 测试登录 + 仪表盘 + CRUD 全流程**
