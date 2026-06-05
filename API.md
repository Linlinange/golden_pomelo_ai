# API 接口文档

Base URL: `http://localhost:8080/api`

所有接口统一响应格式：

```json
{
  "code": 200,
  "data": { ... },
  "message": "success"
}
```

| code | 说明 |
|:----:|------|
| 200  | 成功 |
| 400  | 参数错误 |
| 401  | 未认证 |
| 403  | 权限不足 |
| 404  | 资源不存在 |
| 429  | 请求过频（触发限流） |
| 500  | 服务器错误 |

---

## 1. 健康检查

```
GET /api/health
```

**无需认证**

**响应** `data.status = "running"`

---

## 2. AI 智荐推荐

```
POST /api/recommend
```

**无需认证**

| 参数 | 类型 | 必填 | 说明 |
|------|------|:--:|------|
| query | string | ✓ | 用户选购需求，如"200元中秋送礼" |
| userId | number | | 用户ID |
| sessionId | string | | 会话ID，用于多轮对话 |
| skipCache | boolean | | 跳过Redis缓存 |

**响应 data：**

| 字段 | 类型 | 说明 |
|------|------|------|
| intent.intent | string | BUY / QA |
| intent.confidence | number | 置信度 0-1 |
| intent.constraints | object | 预算/场景/送礼对象 |
| recommendations[] | array | 推荐金柚列表 |
| recommendations[].pomelo_name | string | 品名 |
| recommendations[].final_score | number | 融合分数 |
| recommendations[].reason | string | 推荐理由 |
| count | number | 推荐数量 |
| costMs | number | 耗时(ms) |
| fromCache | boolean | 是否来自缓存 |

**示例：**

```bash
curl -X POST http://localhost:8080/api/recommend \
  -H "Content-Type: application/json" \
  -d '{"query":"200元中秋送礼客家亲友"}'
```

---

## 3. 智能问答

```
POST /api/qa
```

**无需认证**

| 参数 | 类型 | 必填 | 说明 |
|------|------|:--:|------|
| question | string | ✓ | 用户问题 |
| userId | number | | 用户ID |
| sessionId | string | | 会话ID |

**响应：**

| 字段 | 说明 |
|------|------|
| answer | 回答内容 |
| source | "knowledge_base" / "llm" / "fallback" |
| intent | 意图识别结果 |
| refs[] | 知识库引用（仅 knowledge_base 来源） |

---

## 4. 文案生成

```
POST /api/content
```

**无需认证**

| 参数 | 类型 | 必填 | 说明 |
|------|------|:--:|------|
| scene | string | ✓ | "ecommerce" 或 "social" |
| pomeloName | string | | 金柚品名，默认"客家金柚" |
| prompt | string | | 自定义要求 |
| style | string | | 文案风格 |

**响应：**

| 字段 | 说明 |
|------|------|
| content | 生成的文案 |
| scene | 场景类型 |
| pomelo_name | 金柚品名 |
| created_at | 生成时间 |

---

## 5. 意图识别（独立）

```
POST /api/intent
```

**无需认证**

| 参数 | 类型 | 必填 | 说明 |
|------|------|:--:|------|
| query | string | ✓ | 用户输入 |

**响应 data：**

| 字段 | 说明 |
|------|------|
| intent | BUY / QA |
| confidence | 置信度 0-1 |
| constraints | 预算/场景/送礼对象等 |
| is_confident | 是否需要二次确认 |
| keywords[] | 提取的关键词 |

---

## 6. 用户系统

### 登录

```
POST /api/login
```

| 参数 | 类型 | 必填 | 说明 |
|------|------|:--:|------|
| code | string | ✓ | 微信 wx.login() 返回的 code |

**响应：** `{ token, userId, nickname, avatarUrl }`

### 获取个人信息

```
GET /api/user
Authorization: Bearer <token>
```

### 修改个人信息

```
PUT /api/user
Authorization: Bearer <token>
```

| 参数 | 类型 | 说明 |
|------|------|------|
| nickname | string | 昵称 |
| avatarUrl | string | 头像URL |
| phone | string | 手机号 |

### 浏览历史

```
GET /api/user/history
Authorization: Bearer <token>
```

---

## 7. 知识库管理

### 获取列表

```
GET /api/knowledge
GET /api/knowledge?category=沙田柚&keyword=梅县
```

### 获取单条

```
GET /api/knowledge/{id}
```

### 新增（管理员）

```
POST /api/knowledge
Authorization: Bearer <admin-token>
```

**Body：** `{ pomeloName, category, origin, priceRange, tasteDescription, ... }`

### 修改（管理员）

```
PUT /api/knowledge/{id}
Authorization: Bearer <admin-token>
```

### 删除（管理员）

```
DELETE /api/knowledge/{id}
Authorization: Bearer <admin-token>
```

---

## 8. Prompt 模板管理

```
GET    /api/prompt              # 获取列表
GET    /api/prompt?scene=BUY    # 按场景筛选
POST   /api/prompt              # 新增（Admin）
PUT    /api/prompt/{id}         # 修改（Admin）
DELETE /api/prompt/{id}         # 删除（Admin）
```

---

## 9. 算法参数管理

```
GET /api/algo-params            # 获取全部参数
GET /api/algo-params?group=WEIGHT # 按分组筛选
PUT /api/algo-params/{id}       # 修改参数值（Admin）
```

**已有参数：**

| param_key | 默认值 | 分组 | 说明 |
|-----------|:-----:|------|------|
| weight_requirement_match | 0.40 | REQUIREMENT_MATCH | 需求匹配度权重 |
| weight_scene_fit | 0.35 | SCENE_FIT | 场景适配度权重 |
| weight_hakka_feature | 0.25 | HAKKA_FEATURE | 客家特色贴合度权重 |
| weight_fusion_rule | 0.50 | FUSION | 融合公式-规则分权重 |
| weight_fusion_llm | 0.50 | FUSION | 融合公式-LLM分权重 |

---

## 10. 农户端上传（新增）

```
POST /api/farmer/upload
Authorization: Bearer <token>
Content-Type: multipart/form-data
```

**限流：** 同一 IP 60 秒内最多 20 次

| 参数 | 类型 | 必填 | 说明 |
|------|------|:--:|------|
| image | file | | 产品图片（JPEG/PNG） |
| audio | file | | 语音描述（MP3/WAV） |
| productName | string | | 产品名称 |

> 至少上传 image 或 audio 其中之一。

**处理流程：**
1. 保存图片/音频到本地或 MinIO
2. 调农情 NLP 引擎（:5001）进行 OCR / 语音转文字 + 知识图谱增强 + ChatGLM LoRA 生成多风格文案
3. 保存上传记录到 `farmer_upload_record` 表
4. 返回三种风格文案（朴实乡土 / 温情故事 / 专业品质）及知识图谱标签

**响应 data：**

| 字段 | 类型 | 说明 |
|------|------|------|
| recordId | number | 上传记录 ID |
| productName | string | 产品名称 |
| imageUrl | string | 图片访问 URL |
| audioUrl | string | 音频访问 URL |
| generatedCopies.rustic | string | 朴实乡土风格文案 |
| generatedCopies.warmStory | string | 温情故事风格文案 |
| generatedCopies.professional | string | 专业品质风格文案 |
| kgEffects[] | array | 知识图谱功效标签 |
| kgOrigins[] | array | 知识图谱产地标签 |
| kgScenes[] | array | 知识图谱场景标签 |
| kgCultures[] | array | 知识图谱文化标签 |

---

## 11. 消费者端场景导购（新增）

```
GET /api/consumer/scene-recommend?scene_id=<sceneId>
```

**无需认证**

**限流：** 同一 IP 60 秒内最多 30 次

| 参数 | 类型 | 必填 | 说明 |
|------|------|:--:|------|
| scene_id | string | ✓ | 场景 ID，可选值见下表 |

**场景列表：**

| scene_id | 场景名称 | 说明 |
|----------|----------|------|
| autumn_health | 秋季养生 | 润燥滋补类产品 |
| gift | 走亲访友 | 送礼场景 |
| business | 商务送礼 | 商务礼品场景 |
| festival | 节日团圆 | 节庆家庭场景 |
| family | 家庭自用 | 日常家庭消费 |
| health_care | 养生保健 | 健康养生需求 |
| taste | 尝鲜体验 | 新品尝鲜 |
| hakka_culture | 客家文化 | 客家文化特色产品 |

**处理流程：**
1. 查 Redis 缓存（key=`scene:{sceneId}:products`，TTL 30 分钟）
2. 未命中 → 调 AI 推荐服务 → 查询 MySQL 产品详情 + 溯源二维码
3. 写入缓存 → 返回

**响应 data：**

| 字段 | 类型 | 说明 |
|------|------|------|
| sceneId | string | 场景 ID |
| sceneName | string | 场景中文名称 |
| products[] | array | 推荐产品列表 |
| products[].productId | number | 产品 ID |
| products[].productName | string | 产品名称 |
| products[].category | string | 品类 |
| products[].origin | string | 产地 |
| products[].priceRange | string | 价格区间 |
| products[].imageUrl | string | 产品图片 |
| products[].tags | string | 标签（逗号分隔） |
| products[].briefDesc | string | 简介 |
| products[].score | number | 推荐分数 |
| products[].reason | string | AI 推荐理由 |
| products[].traceabilityQrUrl | string | 溯源二维码 URL |
| products[].effects[] | array | 功效标签 |
| products[].cultures[] | array | 文化标签 |
| fromCache | boolean | 是否来自缓存 |

---

## 12. 溯源管理（新增）

### 根据产品 ID 查询

```
GET /api/traceability/product/{productId}
```

**无需认证**

### 根据溯源码查询

```
GET /api/traceability/code/{productCode}
```

**无需认证**

### 绑定二维码（管理员）

```
POST /api/traceability/bind-qr/{productId}
Authorization: Bearer <admin-token>
```

生成并绑定产品溯源二维码。

### 刷新全部溯源信息（管理员）

```
POST /api/traceability/refresh
Authorization: Bearer <admin-token>
```

> 系统每日凌晨 2:00 自动执行刷新任务（@Scheduled）。

**响应 data（通用溯源信息结构）：**

| 字段 | 类型 | 说明 |
|------|------|------|
| productCode | string | 产品溯源码 |
| productName | string | 产品名称 |
| origin | string | 产地 |
| qrCodeUrl | string | 二维码图片 URL |
| certificationNo | string | 认证编号 |
| inspectionSummary | string | 检测摘要 |
| inspectionDate | string | 检测日期 |
| cultivationLog | string | 种植日志 |
| logisticsInfo | string | 物流信息 |
| createTime | string | 创建时间 |

---

## 13. 限流机制

部分接口使用 `@RateLimiter` 注解进行限流保护：

| 接口 | 限流规则 | 存储 |
|------|----------|------|
| `POST /api/farmer/upload` | 20 次 / 60 秒 / IP | Redis（优先）或本地内存 |
| `GET /api/consumer/scene-recommend` | 30 次 / 60 秒 / IP | Redis（优先）或本地内存 |

超过限额返回 `HTTP 429 Too Many Requests`，body 中 `message` 为限流提示信息。

**限流实现：**
- 注解 `@RateLimiter(key, maxRequests, windowSec, message)`
- AOP 切面 `RateLimiterAspect`：支持 SpEL 动态 key 解析
- Redis 路径：`INCR + EXPIRE` 滑动窗口
- 本地兜底：`ConcurrentHashMap<String, LocalCounter>` 同步固定窗口
- Redis 不可用时自动降级为本地限流
