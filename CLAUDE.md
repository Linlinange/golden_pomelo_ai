# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

客都智农 — 梅州特色农产品智能推荐系统 (KeDu ZhiNong — Meizhou Specialty Agricultural Products AI Recommendation System) — a university innovation project (嘉应学院) for the "Internet+" competition. An intelligent recommendation and digital showcase platform for Meizhou's three core specialties: golden pomelos (金柚), Jiaying tea (嘉应茶), and Kedu rice (客都米). Built around AI-powered recommendation quizzes, product browsing, and an admin panel. No commercial transactions or payments.

## Commands

All environment variables are documented in `.env.example`.

### Python AI Layer (port 5000)

**Python 版本要求：≥ 3.9**（numpy/pandas/scikit-learn/scipy 等依赖要求 ≥ 3.9）。
使用 `pyenv` 或 `conda` 创建 Python 3.9 环境后执行以下命令。

```bash
# Install deps
pip install -r ai_layer/requirements.txt

# Dev server
set DEEPSEEK_API_KEY=sk-<key>   # Windows CMD
python ai_layer/main.py

# Production
gunicorn -w 2 -b 0.0.0.0:5000 "run:app"

# Run fusion ranking demo (no API key needed)
python -m ai_layer.demo_fusion
```

### 农情NLP文案生成引擎 (port 5001)

```bash
# Same requirements as AI layer (extra deps for OCR/audio)
pip install -r ai_layer/requirements.txt

# Start the copy engine service
cd ai_layer/copy_engine
python api.py

# Or via uvicorn directly
uvicorn copy_engine.api:app --port 5001

# Requires: Neo4j running with seed data (for KG tags)
# Requires: ChatGLM-6B model weights (download from HuggingFace)
```

| 环境变量 | 默认值 | 说明 |
|----------|--------|------|
| `COPY_ENGINE_CHATGLM_MODEL_NAME` | `THUDM/chatglm-6b-int4` | 模型名称或本地路径 |
| `COPY_ENGINE_SERVICE_PORT` | `5001` | 服务端口 |
| `COPY_ENGINE_NEO4J_URI` | `bolt://127.0.0.1:7687` | Neo4j 地址 |

### Spring Boot Backend (port 8080)

```bash
cd backend
mvn spring-boot:run
```

Environment: JDK 21+, Maven 3.6+, MySQL 8.0, Redis 7.0. Default MySQL connection expects `root` with empty password on `127.0.0.1:3306`. Edit `backend/src/main/resources/application.properties` if different.

### Vue 3 Web Frontend (port 3000)

```bash
cd web
npm install        # first time only
npm run dev        # dev server
npm run build      # production build
```

### Database

**IMPORTANT: 禁止删除 `backend/data/` 目录。** H2 文件数据库 (`golden_pomelo_ai.mv.db`) 保存所有用户数据（产品、用户、推荐记录等）。删除该文件将导致数据永久丢失。种子数据通过 `data.sql` 中的 `WHERE NOT EXISTS` 模式在启动时自动检查并补充，不会覆盖已有数据，因此无需为了"重置"而删除数据库文件。

```bash
mysql -u root -p < init_db.sql
```

Creates database `golden_pomelo_ai` with 5 tables: `sys_user`, `golden_pomelo_knowledge`, `pomelo_prompt_library`, `algo_rule_params`, `llm_invoke_log`.

## Architecture

```
Vue 3 Web (:3000) ──┐
                     ├──> Spring Boot (:8080) ──> Python Flask (:5000) ──> DeepSeek API
WeChat MiniApp ──────┘         │                        │
                          MySQL (:3306)            Intent Recognition
                          Redis (:6379)            Fusion Ranking
                                                   Content Generation
                                                   
                          ┌──────────────────────────────────────────────┐
                          │ 农情NLP文案生成引擎 (:5001)                  │
                          │  ChatGLM-6B Int4 + LoRA                     │
                          │  ↑ PaddleOCR / Whisper-small                │
                          │  ↑ Neo4j KG                                 │
                          └──────────────────────────────────────────────┘
```

**Dev routing**: The Vite dev server (`vite.config.js`) proxies `/api` to Spring Boot on port 8080, which then calls Flask on port 5000 for AI features (recommend/QA) and the copy engine on port 5001 for copy generation. All three must be running for full functionality.

### New Business APIs (Spring Boot)

| 端点 | 方法 | 说明 | 限流 |
|------|------|------|------|
| `/api/farmer/upload` | POST | 农户上传图片/语音 → MinIO + 文案引擎 → 返回 3 种风格文案 | IP 维度 20次/分钟 |
| `/api/consumer/scene-recommend` | GET | 场景导购（Redis 缓存 + AI 推荐 + MySQL 详情 + 溯源二维码） | IP 维度 30次/分钟 |
| `/api/traceability/product/{id}` | GET | 按产品 ID 查询溯源（首次自动调用模拟农科院 API 并缓存） | 无 |
| `/api/traceability/code/{code}` | GET | 按产品编码查询溯源 | 无 |
| `/api/traceability/bind-qr/{id}` | POST | (管理员) 绑定溯源二维码 | 无 |
| `/api/traceability/refresh` | POST | (管理员) 手动触发所有产品溯源刷新 | 无 |

### 溯源定时任务
- `TraceabilityServiceImpl.scheduledRefresh()` — 每天凌晨 2:00 自动刷新所有活跃产品的溯源数据（模拟调用农科院 API）。
- 启用 `@EnableScheduling`（已在 `PomeloAiApplication` 配置）。

### 限流机制

| 组件 | 说明 |
|------|------|
| `@RateLimiter` 注解 | SpEL key 表达式 + 时间窗口 + 最大请求数 |
| `RateLimiterAspect` | AOP 切面，优先使用 Redis INCR+EXPIRE 分布式限流；Redis 不可用降级本地 ConcurrentHashMap |
| 默认 key | 客户端 IP（`X-Forwarded-For` → `X-Real-IP` → `remoteAddr`） |

### Layers

**`ai_layer/`** — Python Flask AI algorithm layer. 11 files. Core modules:
- `intent_recognizer.py` — Two-tier intent classification: LLM-based (reads prompt templates from `pomelo_prompt_library` table, falls back to built-in defaults) + keyword-weighted rule-based fallback when LLM is unavailable. Classifies input as BUY or QA and extracts constraints (budget, scene, recipient, etc.).
- `fusion_ranker.py` — Hybrid recommendation engine: rule-based 3-factor scoring (price match × 0.40 + scene fit × 0.35 + Hakka feature × 0.25, weights loaded from `algo_rule_params` table) combined with LLM semantic scoring (50/50 fusion). Top-N pre-filtered by rule score before LLM evaluation. Top-3 get personalized recommendation reasons.
- `llm_adapter.py` — Multi-provider LLM abstraction: `DeepSeekAdapter`, `ChatGLM4Adapter`, `SparkAdapter` all implement `LLMAdapter.invoke()` with exponential backoff retry. `create_adapter()` factory selects by model name. Default: DeepSeek.
- `config.py` — All config via environment variables. `DEEPSEEK_API_KEY` is the only required one for full functionality. DB credentials for AI layer's direct MySQL reads also from env vars.
- `flask_routes.py` — 6 endpoints: `/api/recommend`, `/api/qa`, `/api/intent`, `/api/content`, `/api/knowledge` (read-only, with static fallback data), `/api/health`. Content generation uses higher temperature (0.85) for creative output.

**`backend/`** — Spring Boot 3.2.5 Java backend (54 files). Standard layered architecture:
- `controller/` — REST controllers: Recommend, Qa, Content, Knowledge, Prompt, AlgoParams, User, **Farmer, Consumer, Traceability**
- `service/impl/` — RecommendServiceImpl (Redis caching with 30-min TTL, MySQL candidate recall, delegates to Flask for AI), QaServiceImpl, ContentServiceImpl, **FarmerServiceImpl, ConsumerServiceImpl, TraceabilityServiceImpl**
- `mapper/` — MyBatis-Plus mappers for 7 tables (+ `farmer_upload_record`, `product_traceability`)
- `utils/AiServiceClient.java` — HTTP client to Python AI layer with retry (2 attempts, exponential backoff). 3 组接口：推荐 `POST /api/recommend`（:5000）、文案生成 `POST /api/generate_copy`（:5001，multipart 上传）、溯源 `mock`（模拟农科院 API）
- `annotation/RateLimiter.java` + `aspect/RateLimiterAspect.java` — 自定义限流注解，SpEL key + Redis INCR/EXPIRE 分布式限流，Redis 不可用降级本地 ConcurrentHashMap
- `config/SecurityConfig.java` — JWT token-based auth via Redis token storage
- Redis used for: recommend result caching, token storage, rate limiting

**`web/`** — Vue 3 + Vite + Vue Router + Pinia (17 source files):
- `src/router/index.js` — 7 routes: home, chat (AI recommend), content (copy generation), detail/:id, login, profile, admin
- `src/api/request.js` — Unified fetch wrapper, auto-attaches Bearer token, unwraps `{code: 200, data}` envelope
- `src/stores/user.js` — Pinia store for auth state (token/userId/nickname), persisted to localStorage
- `src/views/` — 7 page components, ChatView.vue is the core recommend/QA interface

**`ai_layer/copy_engine/`** — 农情NLP文案生成引擎（独立服务，端口 5001）。8 files:
- `engine_config.py` — 独立配置（模型路径、生成参数、Neo4j 地址），环境变量前缀 `COPY_ENGINE_`
- `model_loader.py` — ChatGLM-6B Int4 量化加载 (BitsAndBytesConfig) + PEFT LoRA (rank=8, alpha=16) 挂载，带生成函数
- `ocr_processor.py` — PaddleOCR 懒加载单例，`extract_text_from_image(bytes)` → 中文文本
- `audio_processor.py` — Whisper-small 懒加载单例，`transcribe_audio(bytes)` → 普通话文本
- `kg_querier.py` — Neo4j 查询器，`get_product_kg_tags(name)` 返回功效/产地/场景/文化标签，`search_products_by_keyword()` 模糊匹配
- `prompt_builder.py` — 系统角色 + Few-shot 示例（金柚参考文案）+ CoT 三步推理（分析→融合→生成），3 种风格定义（朴实乡土、温情故事、专业品质）
- `api.py` — FastAPI 应用。`POST /api/generate_copy` 接收图片/音频/产品名，返回 3 种风格文案。LLM 不可用时降级为 KG 模板兜底

**`miniapp/`** — WeChat Mini Program (31 files). Mirrors web functionality: index (home), recommend (chat bubbles with buy/QA mode), content (copy generation), mine (profile + history), plus login, admin, detail pages. Tab bar: 首页, AI智荐, 文案, 我的. Uses `wx.request` via `utils/request.js`.

**`uniapp/`** — Uni-app + Vue 3 适老化双端页面（农户端/消费者端）：
- `pages/farmer/publish.vue` — 农户发布页：大按钮"拍照上传"+"按住说话"（uni.chooseImage + uni.getRecorderManager），3 种 AI 文案卡片 + 一键复制，字体 20px+
- `pages/consumer/scene-recommend.vue` — 场景导购首页：搜索栏 + 8 场景横向滚动 + 瀑布流商品卡片 + AI 推荐理由 + 语音搜索入口
- `stores/user.js` — Pinia 状态管理（token、userInfo、购物车），持久化到 uni-storage
- `api/request.js` — API 封装（自动附加 JWT、FormData 上传、统一错误处理）

### Database schema (init_db.sql)

5 tables in `golden_pomelo_ai`:
- `sys_user` — WeChat OAuth users (openid, unionid, profile fields)
- `golden_pomelo_knowledge` — Pomelo knowledge base with 3 pre-scored dimensions (requirement_match, scene_fit, hakka_feature), gift scene tags, cultural descriptions, cultivation/preservation/nutrition text fields
- `pomelo_prompt_library` — Versioned LLM prompt templates by scene_category (INTENT, RECOMMEND, QA), with `is_current` and `priority` for A/B switching
- `algo_rule_params` — Runtime-tunable algorithm parameters (3 weight dimensions, editable from admin UI)
- `llm_invoke_log` — Audit log for every LLM call

### Brand & Design

The project has a formal design system defined in `BRAND_GUIDELINES.md` and `DESIGN_PHILOSOPHY.md`. Key tokens:
- Primary: 金柚金 `#d4a843`, 客家米白 `#f6f3ea` (page bg), 柚皮红 `#e8684a` (accent), 客家棕 `#3d3226` (text)
- Typography: PingFang SC / Microsoft YaHei, rpx-based sizing (38/30/28/24)
- Design metaphor: Hakka "围龙屋" (dragon-roundhouse) — circular, layered spatial logic, "round within square"
- CSS variables defined in `web/src/assets/style.css` (`:root`) and `miniapp/app.wxss`

### Admin system

Default `userId=1` has admin privileges. Admin UI (web: `/admin`, miniapp: `pages/admin`) manages knowledge entries, Prompt templates, and algorithm parameters — all hot-reloaded (AI layer reads from DB with 5-min cache TTL).

### Key dependencies

- Flask routes: `requests`, `pymysql`, `flask`, `flask-cors`, `gunicorn`
- Spring Boot: spring-boot-starter-web, mybatis-plus 3.5.6, mysql-connector, redis (jedis), lombok, jackson
- Web: vue 3.4, vue-router 4.3, pinia 2.1, vite 5.4
- External: DeepSeek API (required), ChatGLM and 讯飞星火 (optional)
