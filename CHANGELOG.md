# Changelog

## V1.2.1 (2026-06-05)

### 修复
- `RegisterView` 注册时 `Cannot create property 'value' on string '用户昵称'` — `stores/user.js` 中 `register()` 参数名 `nickname` 与 `ref('nickname')` 同名冲突，重命名为 `nick`
- 管理后台数据概览"用户场景偏好"和"用户预算偏好"饼图始终灰色无数据 — `QuizServiceImpl` 保存 `quiz_answers` 时格式不匹配 Dashboard 解析逻辑，现写入时一并解析选项 `mapped_attrs` 合并存储
- 答题提交未传 `userId` — `stores/quiz.js` 的 `submit()` 增加从 `userStore` 获取 `userId`

### 优化
- 数据概览切换子页切回时图表空白 — `AdminView.vue` 中 `watch(activeTab)` 增加 `dashboard` 时 `nextTick(renderCharts)`
- 饼图标签增加数值显示 `formatter: '{b}: {c}'`
- 数据概览新增"用户预算偏好"饼图（`budgetDistribution`）

---

## V1.2 (2026-06-04)

### 新增

#### 农情 NLP 文案生成引擎（`ai_layer/copy_engine/`）
- ChatGLM-6B Int4 量化加载 + LoRA 微调（PeftModel → merge_and_unload）
- PaddleOCR 图片文字提取（use_angle_cls，置信度 > 0.3）
- Whisper-small 语音转文字（中文增强，方言引导）
- Neo4j 知识图谱产品标签查询（6 种关系聚合）
- Few-shot + CoT 提示词构建（3 个金柚示例 + 3 步推理 + 3 种风格定义）
- FastAPI 服务 `POST /api/generate_copy`（端口 5001）
- 三种文案风格：朴实乡土 / 温情故事 / 专业品质

#### 农户端上传与推荐业务（Spring Boot）
- `FarmerController` — `POST /api/farmer/upload` 多表单上传
- `ConsumerController` — `GET /api/consumer/scene-recommend` 场景导购
- `TraceabilityController` — 溯源查询 / 二维码绑定 / 每日定时刷新
- `FarmerService` — 四步流程：保存文件 → 调用文案引擎 → 入库 → 组装 VO
- `ConsumerService` — Redis 缓存 + AI 推荐 + MySQL 详情 + 溯源关联
- `TraceabilityService` — 溯源信息获取、刷新、二维码生成
- `AiServiceClient` — 统一 HTTP 客户端，三组调用（推荐 :5000 / 文案引擎 :5001 / 模拟溯源），2 次重试 + 指数退避
- `@RateLimiter` 注解 + AOP 切面（Redis 分布式优先，ConcurrentHashMap 本地兜底）
- MinIO 可选集成（默认回退本地文件系统）
- `@EnableScheduling` 每日 2:00 自动刷新溯源信息

#### 数据库
- `farmer_upload_record` 表 — 农户上传记录（文件路径、OCR 文本、生成文案、状态）
- `product_traceability` 表 — 产品溯源信息（认证、检测、种植、物流）
- `init_db.sql` 从 5 张表扩充至 7 张表

#### Uni-app 双端页面
- `uniapp/api/request.js` — API 请求封装（JWT 自动附加、401 处理）
- `uniapp/stores/user.js` — Pinia 状态管理（登录态 + 购物车持久化）
- `uniapp/pages/farmer/publish.vue` — 农户端上传页（拍照/录音/多风格文案展示）
- `uniapp/pages/consumer/scene-recommend.vue` — 消费者场景导购页（8 场景 / 搜索 / 语音 / 瀑布流）
- 适老化设计（20px+ 字体、260rpx 触控区域、高对比度配色）

### 修复
- `ConsumerServiceImpl` 中 `@RequiredArgsConstructor` 导致 RedisTemplate 注入 NPE → 改为 `@Autowired(required = false)` 显式构造
- `RateLimiterAspect` 中 RedisTemplate 非必需依赖注入失败 → 添加 `@Autowired(required = false)`
- `FarmerController.upload()` 中 `@RateLimiter(key="#userId")` SpEL 参数不存在 → 默认 IP 限流
- `copy_engine/config.py` 与 `ai_layer/config.py` 文件名冲突 → 更名为 `engine_config.py`

### 优化
- `AiServiceClient` 统一封装三组 AI 服务调用，消除重复 HTTP 逻辑
- 推荐 / 场景导购均实现 fallback 兜底（AI 不可用 → MySQL 热门产品）
- Redis 不可用时全部自动降级（缓存跳过 / 本地限流）
- Spring Security 配置放行新增公开接口

### 依赖
- `spring-boot-starter-aop` — 用于限流注解 AOP 实现
- `minio` 8.5.12（optional）— 对象存储

---

## V1.1 (2026-05-26)

### 新增
- `.env.example` 统一三层环境变量配置文档
- `CLAUDE.md` AI 辅助开发指引
- `README.md` 项目首页说明
- `API.md` 完整接口文档（22 个接口）
- `ai_layer/db.py` 统一数据库连接模块
- `ai_layer/tests/` 46 个单元测试 + 7 个 LLM 集成测试
- `backend/src/test/` 10 个 Spring Boot 单元测试
- Spring Boot demo 模式（H2 + 零 Redis），一条命令零依赖启动
- 融合权重 `weight_fusion_rule` / `weight_fusion_llm` 入库，可在线调参
- `CHANGELOG.md`

### 修复
- Vite 代理目标从 Flask :5000 改为 Spring Boot :8080，修复 CRUD 接口 404
- `_load_knowledge_from_db()` 中 `get_config()` 未 import 导致 MySQL 路径永远失败的 bug
- Spring Boot demo 模式中 Redis mock 导致 NPE 的问题
- H2 schema 缺少 `weight_range`、`season_info` 等字段，补齐到与 Entity 一致
- QaServiceImpl 中 H2 不支持 `MATCH AGAINST` 全文搜索的问题，增加异常兜底

### 优化
- 删除 `style.css` 死代码，全部 CSS 统一到 `hakka-theme.css` 变量体系
- Jackson 全局 `SNAKE_CASE` 序列化，删除 Python 侧 20 字段 camelCase 映射字典
- 小程序 `apiBaseUrl` 外提到 `app.js globalData`，生产部署一键切换
- 删除 6 条静态知识库兜底数据，DB 不可用时返回空列表
- 所有前端 View 硬编码颜色替换为 `hakka-theme.css` 变量
- 小程序全部 wxss/wxml/json 颜色统一为围屋红主题
- `landing.html` 颜色更新至 hakka 主题
- 使用说明书更新至 V1.1（demo 模式、环境变量、测试命令、GitHub 链接）

### 测试
- Python：46 单元 + 7 集成 = 53 个测试，全通过
- Java：10 个单元测试，全通过

---

## V1.0 (2026-05-22)

### 初始版本
- 四层架构：Vue 3 Web + 微信小程序 + Spring Boot + Python Flask
- 意图识别：LLM 两层分类 + 关键词规则兜底
- 融合推荐排序：规则式三维度打分 + LLM 语义增强 50/50 融合
- 多模型适配器：DeepSeek / ChatGLM-4 / 讯飞星火
- 智能问答 + 文案生成
- JWT Token 认证 + Redis 缓存
- MySQL 5 张核心表 + 种子数据
- 管理后台：知识库 / Prompt / 算法参数 CRUD
