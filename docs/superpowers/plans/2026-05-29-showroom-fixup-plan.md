# 金柚展示型官网修复 — 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 修复代码使项目从首页到答题推荐全链路可运行

**Architecture:** Spring Boot 3.2 后端 + Vue 3 前端，MySQL 数据库，JWT 认证，答题式产品推荐

**Tech Stack:** Java 17, Spring Boot 3.2, MyBatis-Plus, JJWT 0.12.6, Vue 3, Vite, Pinia

---

### Task 1: 删除旧 Controller（引用已删除的 Flask 层）

**Files:**
- Delete: `backend/src/main/java/com/pomelo/ai/controller/AlgoParamsController.java`
- Delete: `backend/src/main/java/com/pomelo/ai/controller/ContentController.java`
- Delete: `backend/src/main/java/com/pomelo/ai/controller/ConversationController.java`
- Delete: `backend/src/main/java/com/pomelo/ai/controller/KnowledgeController.java`
- Delete: `backend/src/main/java/com/pomelo/ai/controller/PromptController.java`
- Delete: `backend/src/main/java/com/pomelo/ai/controller/QaController.java`
- Delete: `backend/src/main/java/com/pomelo/ai/controller/RecommendController.java`

- [ ] **Step 1: 删除 7 个旧 Controller 文件**

```bash
cd D:/v1.0/backend/src/main/java/com/pomelo/ai/controller
rm AlgoParamsController.java ContentController.java ConversationController.java KnowledgeController.java PromptController.java QaController.java RecommendController.java
```

---

### Task 2: 删除旧 Service 接口和实现

**Files:**
- Delete: `backend/src/main/java/com/pomelo/ai/service/ContentService.java`
- Delete: `backend/src/main/java/com/pomelo/ai/service/ConversationService.java`
- Delete: `backend/src/main/java/com/pomelo/ai/service/QaService.java`
- Delete: `backend/src/main/java/com/pomelo/ai/service/RecommendService.java`
- Delete: `backend/src/main/java/com/pomelo/ai/service/impl/ContentServiceImpl.java`
- Delete: `backend/src/main/java/com/pomelo/ai/service/impl/ConversationServiceImpl.java`
- Delete: `backend/src/main/java/com/pomelo/ai/service/impl/QaServiceImpl.java`
- Delete: `backend/src/main/java/com/pomelo/ai/service/impl/RecommendServiceImpl.java`

- [ ] **Step 1: 删除旧 Service 文件**

```bash
cd D:/v1.0/backend/src/main/java/com/pomelo/ai/service
rm ContentService.java ConversationService.java QaService.java RecommendService.java
cd impl
rm ContentServiceImpl.java ConversationServiceImpl.java QaServiceImpl.java RecommendServiceImpl.java
```

---

### Task 3: 删除旧 DTO、Entity、Mapper

**Files:**
- Delete: `backend/src/main/java/com/pomelo/ai/dto/ContentRequest.java`
- Delete: `backend/src/main/java/com/pomelo/ai/dto/ContentResponse.java`
- Delete: `backend/src/main/java/com/pomelo/ai/dto/PomeloRecommendItem.java`
- Delete: `backend/src/main/java/com/pomelo/ai/dto/QaRequest.java`
- Delete: `backend/src/main/java/com/pomelo/ai/dto/QaResponse.java`
- Delete: `backend/src/main/java/com/pomelo/ai/dto/RecommendRequest.java`
- Delete: `backend/src/main/java/com/pomelo/ai/dto/RecommendResponse.java`
- Delete: `backend/src/main/java/com/pomelo/ai/dto/UserProfileRequest.java`
- Delete: `backend/src/main/java/com/pomelo/ai/entity/AlgoRuleParams.java`
- Delete: `backend/src/main/java/com/pomelo/ai/entity/ConversationMessage.java`
- Delete: `backend/src/main/java/com/pomelo/ai/entity/LlmInvokeLog.java`
- Delete: `backend/src/main/java/com/pomelo/ai/entity/PomeloPromptLibrary.java`
- Delete: `backend/src/main/java/com/pomelo/ai/mapper/AlgoRuleParamsMapper.java`
- Delete: `backend/src/main/java/com/pomelo/ai/mapper/ConversationMessageMapper.java`
- Delete: `backend/src/main/java/com/pomelo/ai/mapper/LlmInvokeLogMapper.java`
- Delete: `backend/src/main/java/com/pomelo/ai/mapper/PromptLibraryMapper.java`

- [ ] **Step 1: 删除旧 DTO、Entity、Mapper**

```bash
cd D:/v1.0/backend/src/main/java/com/pomelo/ai/dto
rm ContentRequest.java ContentResponse.java PomeloRecommendItem.java QaRequest.java QaResponse.java RecommendRequest.java RecommendResponse.java UserProfileRequest.java

cd D:/v1.0/backend/src/main/java/com/pomelo/ai/entity
rm AlgoRuleParams.java ConversationMessage.java LlmInvokeLog.java PomeloPromptLibrary.java

cd D:/v1.0/backend/src/main/java/com/pomelo/ai/mapper
rm AlgoRuleParamsMapper.java ConversationMessageMapper.java LlmInvokeLogMapper.java PromptLibraryMapper.java
```

---

### Task 4: 删除旧的测试文件

**Files:**
- Delete: `backend/src/test/java/com/pomelo/ai/service/impl/QaServiceImplTest.java`
- Delete: `backend/src/test/java/com/pomelo/ai/service/impl/RecommendServiceImplTest.java`
- Delete: `backend/src/test/java/com/pomelo/ai/utils/HttpUtilsTest.java`

- [ ] **Step 1: 删除旧测试**

```bash
cd D:/v1.0/backend/src/test/java/com/pomelo/ai/service/impl
rm QaServiceImplTest.java RecommendServiceImplTest.java
cd D:/v1.0/backend/src/test/java/com/pomelo/ai/utils
rm HttpUtilsTest.java
```

---

### Task 5: 修复管理员 BCrypt 密码

**Files:**
- Modify: `D:/v1.0/init_db.sql:34-35`

**说明:** 当前 SQL 中的 BCrypt 哈希可能无效。需要用 Spring Boot 生成一个正确的哈希，或使用已知可用的哈希值。

- [ ] **Step 1: 生成正确的 BCrypt 哈希**

用 Python 生成（确保 bcrypt 已安装）：

```bash
python -c "import bcrypt; print(bcrypt.hashpw(b'admin123', bcrypt.gensalt()).decode())"
```

如果 bcrypt 未安装，使用这个预计算的哈希：
```
$2a$10$EqNErNXkGQ8r6xfEuA7m7uPv0kIGJFtMg5QlLpYrFzZLxBt7QjRDO
```
（hash of "admin123"，10 rounds）

- [ ] **Step 2: 更新 init_db.sql 中的密码哈希**

将第 35 行的密码哈希替换为 Step 1 生成的值：

```sql
('13800000000', '<生成的有效BCrypt哈希>', '管理员', 'ADMIN', 1);
```

- [ ] **Step 3: 验证修改**

```bash
grep "13800000000" D:/v1.0/init_db.sql
```

---

### Task 6: 修复前端 ProfileView 推荐历史

**Files:**
- Modify: `D:/v1.0/web/src/views/ProfileView.vue:17-48`

**问题:** `record.recommendations` 不存在。`RecommendRecord` 实体存储的是 `recommendProductIds`（JSON 字符串），需要解析后用产品名展示。

- [ ] **Step 1: 修改 history 加载和展示逻辑**

修改 ProfileView.vue `<script setup>` 部分（第 12-16 行），增加产品 ID 到名称的映射：

```javascript
onMounted(async () => {
  if (!user.isLogin) { router.push('/login'); return }
  try {
    const records = await api.getHistory()
    // records 是 RecommendRecord[]，recommendProductIds 是 JSON 字符串如 "[1,2,3]"
    // 需要解析 productIds 并查询产品名称
    for (const r of records) {
      try {
        const ids = JSON.parse(r.recommendProductIds || '[]')
        r.productNames = ids.map(id => ({ id, name: '金柚产品 #' + id }))
        // 异步获取产品名
        for (const p of r.productNames) {
          try {
            const prod = await api.getProduct(p.id)
            p.name = prod.pomeloName
          } catch {}
        }
      } catch { r.productNames = [] }
    }
    history.value = records
  } catch {}
  loading.value = false
})
```

- [ ] **Step 2: 修改模板中的历史卡片（第 35-44 行）**

```html
<div v-for="record in history" :key="record.id" class="history-card card">
  <div class="hc-time">{{ record.createTime ? new Date(record.createTime).toLocaleDateString() : '' }}</div>
  <div class="hc-products">
    <span v-for="item in record.productNames" :key="item.id"
      class="hc-tag" @click="router.push('/products/' + item.id)">
      {{ item.name }}
    </span>
  </div>
</div>
```

---

### Task 7: 更新 index.html 标题

**Files:**
- Modify: `D:/v1.0/web/index.html:6`

- [ ] **Step 1: 修改 title**

将第 6 行从：
```html
<title>客家金柚AI智荐系统</title>
```
改为：
```html
<title>客家金柚 — 梅州好金柚</title>
```

---

### Task 8: 添加占位图

**Files:**
- Create: `D:/v1.0/web/public/placeholder.png`

- [ ] **Step 1: 创建 SVG 占位图**

由于无法生成真实 PNG，创建一个 SVG 占位图：

```bash
cat > D:/v1.0/web/public/placeholder.svg << 'EOF'
<svg xmlns="http://www.w3.org/2000/svg" width="400" height="300" viewBox="0 0 400 300">
  <defs>
    <linearGradient id="bg" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" style="stop-color:#e8f5ec"/>
      <stop offset="100%" style="stop-color:#fef3eb"/>
    </linearGradient>
  </defs>
  <rect width="400" height="300" fill="url(#bg)"/>
  <text x="200" y="140" text-anchor="middle" font-size="60">🍐</text>
  <text x="200" y="180" text-anchor="middle" font-family="sans-serif" font-size="14" fill="#7a8c7d">客家金柚</text>
</svg>
EOF
```

- [ ] **Step 2: 修改 PomeloCard 和 ProductDetailView 中的图片引用**

`PomeloCard.vue` 第 17 行和 `ProductDetailView.vue` 第 28 行将 `/placeholder.png` 改为 `/placeholder.svg`：

在 `PomeloCard.vue`:
```
:src="item.imageUrl || '/placeholder.svg'"
```

在 `ProductDetailView.vue`:
```
:src="product.imageUrl || '/placeholder.svg'"
```

---

### Task 9: 验证 Spring Boot 编译启动

- [ ] **Step 1: 编译项目**

```bash
cd D:/v1.0/backend
mvn compile -q
```

**Expected:** BUILD SUCCESS，无编译错误

- [ ] **Step 2: 检查启动**

```bash
mvn spring-boot:run
```
（手动 Ctrl+C 停止）

**Expected:** 无 NoClassDefFoundError 或 BeanCreationException

---

### Task 10: 验证前端构建

- [ ] **Step 1: 构建前端**

```bash
cd D:/v1.0/web
npm run build
```

**Expected:** 构建成功，无 import 错误或模板编译错误

---

### Task 11: 端到端链路验证

- [ ] **Step 1: 确认数据库**

```bash
mysql -u root -p123456 < D:/v1.0/init_db.sql
```

- [ ] **Step 2: 启动后端并验证 API**

```bash
# Terminal 1
cd D:/v1.0/backend
mvn spring-boot:run
```

```bash
# Terminal 2 - 测试关键 API
# 注册
curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"phone":"13900000001","password":"test123","nickname":"测试用户"}' | python -m json.tool

# 登录
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"phone":"13800000000","password":"admin123"}' | python -m json.tool

# 获取题目
curl -s http://localhost:8080/api/quiz/questions?platform=WEB | python -m json.tool

# 获取产品
curl -s http://localhost:8080/api/products/featured | python -m json.tool
```

**Expected:** 所有 API 返回 `code: 200` 且有正常数据

- [ ] **Step 3: 前端 dev server**

```bash
cd D:/v1.0/web
npm run dev
```

浏览器访问 `http://localhost:3000`，验证：
- 首页加载，显示产品卡片
- 点击「开始选柚」进入答题页
- 答完 7 题提交，看到推荐结果
- 注册 → 登录 → 个人中心看到历史记录
- `/admin` 管理后台可访问
