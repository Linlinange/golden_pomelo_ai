# AGENTS.md

This file provides guidance to Codex (Codex.ai/code) when working with code in this repository.

## Project

客都智农 — 梅州特色农产品 AI 智能推荐系统 (KeDu ZhiNong — Meizhou Specialty Agricultural Products AI Recommendation System) — a university innovation project (嘉应学院). An intelligent recommendation and digital showcase platform for Meizhou's three core specialties: golden pomelos (金柚), Jiaying tea (嘉应茶), and Kedu rice (客都米). Built around AI-powered recommendation quizzes, product browsing, and an admin panel. No commercial transactions or payments.

## Commands

All environment variables are documented in `.env.example`.

### Python AI Layer (port 5000)

```bash
# Install deps
pip install -r ai_layer/requirements.txt

# Dev server
set DEEPSEEK_API_KEY=sk-<key>   # Windows CMD
python run.py

# Production
gunicorn -w 2 -b 0.0.0.0:5000 "run:app"

# Run fusion ranking demo (no API key needed)
python -m ai_layer.demo_fusion
```

### Python Copy Engine (port 5001)

```bash
cd ai_layer/copy_engine
pip install -r requirements.txt
python api.py
```

Requires: PyTorch (CUDA recommended), ChatGLM-6B checkpoint, Neo4j (optional, falls back gracefully).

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

Creates database `golden_pomelo_ai` with 7 tables: `sys_user`, `golden_pomelo_knowledge`, `pomelo_prompt_library`, `algo_rule_params`, `llm_invoke_log`, `farmer_upload_record`, `product_traceability`.

## Architecture

```
Vue 3 Web (:3000) ──┐
                     ├──> Spring Boot (:8080) ──> Python Flask (:5000) ──> DeepSeek API
WeChat MiniApp ──────┘         │                        │
Uni-app (双端) ────────────────┤                   Intent Recognition
                                │                   Fusion Ranking
                          MySQL (:3306)             Content Generation
                          Redis (:6379)
                                                    Python Copy Engine (:5001)
                                                         │
                                                    ChatGLM-6B (LoRA)
                                                    PaddleOCR / Whisper
                                                    Neo4j 知识图谱
```

**Dev routing**: The Vite dev server (`vite.config.js`) proxies `/api` to Spring Boot on port 8080, which then calls Flask on port 5000 for AI features. The copy engine runs as a separate service on port 5001, called directly by Spring Boot via `AiServiceClient`. Both Flask services must be running for full functionality.

### Layers

**`ai_layer/`** — Python Flask AI algorithm layer. 11 files. Core modules:
- `intent_recognizer.py` — Two-tier intent classification: LLM-based (reads prompt templates from `pomelo_prompt_library` table, falls back to built-in defaults) + keyword-weighted rule-based fallback when LLM is unavailable. Classifies input as BUY or QA and extracts constraints (budget, scene, recipient, etc.).
- `fusion_ranker.py` — Hybrid recommendation engine: rule-based 3-factor scoring (price match × 0.40 + scene fit × 0.35 + Hakka feature × 0.25, weights loaded from `algo_rule_params` table) combined with LLM semantic scoring (50/50 fusion). Top-N pre-filtered by rule score before LLM evaluation. Top-3 get personalized recommendation reasons.
- `llm_adapter.py` — Multi-provider LLM abstraction: `DeepSeekAdapter`, `ChatGLM4Adapter`, `SparkAdapter` all implement `LLMAdapter.invoke()` with exponential backoff retry. `create_adapter()` factory selects by model name. Default: DeepSeek.
- `config.py` — All config via environment variables. `DEEPSEEK_API_KEY` is the only required one for full functionality. DB credentials for AI layer's direct MySQL reads also from env vars.
- `flask_routes.py` — 6 endpoints: `/api/recommend`, `/api/qa`, `/api/intent`, `/api/content`, `/api/knowledge` (read-only, with static fallback data), `/api/health`. Content generation uses higher temperature (0.85) for creative output.

**`ai_layer/copy_engine/`** — 农情 NLP 文案生成引擎 (6 files):
- `api.py` — FastAPI service on port 5001, `POST /api/generate_copy` accepts image/audio/product_name, returns 3-style generated copies. Preloads model on startup via lifespan.
- `model_loader.py` — `load_model()` singleton: ChatGLM-6B Int4 via BitsAndBytesConfig (NF4, double quant) + LoRA (r=8, alpha=16), PeftModel → merge_and_unload. `generate_text()` with configurable temperature/top_p.
- `ocr_processor.py` — Lazy PaddleOCR singleton, `extract_text_from_image()` via cv2, confidence > 0.3.
- `audio_processor.py` — Lazy Whisper-small singleton, `transcribe_audio()` with zh language + dialect guidance prompt, tempfile workaround.
- `kg_querier.py` — Neo4j async driver, `get_product_kg_tags()` aggregates 6 relation types, `search_products_by_keyword()`.
- `prompt_builder.py` — Few-shot + CoT prompts: 3 golden pomelo examples, 3-step reasoning (analyze→merge→generate), 3 style definitions (朴实乡土/温情故事/专业品质).

**`backend/`** — Spring Boot 3.2.5 Java backend (54 files). Standard layered architecture:
- `controller/` — 10 REST controllers: Recommend, Qa, Content, Knowledge, Prompt, AlgoParams, User, **Farmer**, **Consumer**, **Traceability**
- `service/impl/` — 6 service implementations: RecommendServiceImpl (Redis caching with 30-min TTL, MySQL candidate recall, delegates to Flask for AI), QaServiceImpl, ContentServiceImpl, **FarmerServiceImpl** (4-step upload flow), **ConsumerServiceImpl** (scene recommend with cache+fallback), **TraceabilityServiceImpl** (QR code + scheduled refresh)
- `mapper/` — MyBatis-Plus mappers for 7 tables (+ **FarmerUploadRecordMapper**, **ProductTraceabilityMapper**)
- `annotation/` — **@RateLimiter** annotation with SpEL key support
- `aspect/` — **RateLimiterAspect** AOP: Redis INCR+EXPIRE (distributed) / ConcurrentHashMap (single-instance fallback)
- `utils/AiServiceClient.java` — Unified HTTP client with 3 call groups (recommend :5000, copy engine :5001 multipart, mock traceability), 2 retries + exponential backoff
- `config/SecurityConfig.java` — JWT token-based auth via Redis token storage
- Redis used for: recommend result caching, token storage, distributed rate limiting

**`web/`** — Vue 3 + Vite + Vue Router + Pinia (17 source files):
- `src/router/index.js` — 7 routes: home, chat (AI recommend), content (copy generation), detail/:id, login, profile, admin
- `src/api/request.js` — Unified fetch wrapper, auto-attaches Bearer token, unwraps `{code: 200, data}` envelope
- `src/stores/user.js` — Pinia store for auth state (token/userId/nickname), persisted to localStorage
- `src/views/` — 7 page components, ChatView.vue is the core recommend/QA interface

**`miniapp/`** — WeChat Mini Program (31 files). Mirrors web functionality: index (home), recommend (chat bubbles with buy/QA mode), content (copy generation), mine (profile + history), plus login, admin, detail pages. Tab bar: 首页, AI智荐, 文案, 我的. Uses `wx.request` via `utils/request.js`.

**`uniapp/`** — Uni-app dual-platform pages (Vue 3, 4 files):
- `api/request.js` — API wrapper for uni-app: JWT auto-attach, 401 handling, multipart upload via uni.uploadFile
- `stores/user.js` — Pinia store: token/userInfo/cart with uni.setStorageSync persistence
- `pages/farmer/publish.vue` — 适老化农户端上传页: photo/record → preview → submit → 3-style copy cards + KG tags
- `pages/consumer/scene-recommend.vue` — 适老化场景导购页: sticky search → voice → 8 scene cards → 2-column product grid with AI reasons + cart

### Database schema (init_db.sql)

7 tables in `golden_pomelo_ai`:
- `sys_user` — WeChat OAuth users (openid, unionid, profile fields)
- `golden_pomelo_knowledge` — Pomelo knowledge base with 3 pre-scored dimensions (requirement_match, scene_fit, hakka_feature), gift scene tags, cultural descriptions, cultivation/preservation/nutrition text fields
- `pomelo_prompt_library` — Versioned LLM prompt templates by scene_category (INTENT, RECOMMEND, QA), with `is_current` and `priority` for A/B switching
- `algo_rule_params` — Runtime-tunable algorithm parameters (3 weight dimensions, editable from admin UI)
- `llm_invoke_log` — Audit log for every LLM call
- `farmer_upload_record` — Upload records (image/audio paths, OCR text, transcription, generated copies JSON, KG tags JSON, status/error)
- `product_traceability` — Product traceability info (certification, inspection, cultivation log, logistics, QR code URL, data source)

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
- Copy engine: `fastapi`, `uvicorn`, `torch`, `transformers`, `peft`, `bitsandbytes`, `paddleocr`, `openai-whisper`, `neo4j`
- Spring Boot: spring-boot-starter-web, mybatis-plus 3.5.6, mysql-connector, redis (jedis), lombok, jackson, spring-boot-starter-aop, minio 8.5.12 (optional)
- Web: vue 3.4, vue-router 4.3, pinia 2.1, vite 5.4
- External: DeepSeek API (required), ChatGLM and 讯飞星火 (optional)
