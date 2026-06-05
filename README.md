# 客都智农 — 梅州特色农产品 AI 智能推荐系统

> 大模型驱动 · 精准推荐 · 客家文化传承

基于 DeepSeek 大模型与融合推荐算法的梅州特色农产品（金柚、嘉应茶、客都米）数字化展示与智能推荐平台。聚焦 **AI 智荐推荐、智能问答、文案生成、场景导购** 四大功能。

嘉应学院 · 大学生创新训练计划项目（2026.03 — 2027.03）

## 架构

```
Vue 3 Web (:3000) ──┐
                     ├──> Spring Boot (:8080) ──> Python Flask AI (:5000) ──> DeepSeek API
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

## 快速启动

### 演示模式（零外部依赖）

只需 JDK 21+ + Python 3.9+ + Node.js 18+：

```bash
# 终端 1：AI 算法层（推荐/问答）
set DEEPSEEK_API_KEY=sk-your-key
pip install -r ai_layer/requirements.txt
python ai_layer/main.py

# 终端 2：农情 NLP 文案引擎（多模态生成）
pip install -r ai_layer/requirements.txt
python ai_layer/copy_engine/api.py

# 终端 3：后端（H2 内存数据库，无需 MySQL/Redis）
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=demo

# 终端 4：Web 前端
cd web
npm install
npm run dev
```

浏览器打开 http://localhost:3000

### 完整模式

需要 MySQL 8.0+ + Redis 7.0+。详见 [使用说明书](./使用说明书.md)。

## 测试

```bash
# 全部单元测试
python -m pytest ai_layer/tests/ -v

# LLM 集成测试（需要 DEEPSEEK_API_KEY）
python -m pytest ai_layer/tests/test_llm_integration.py -v
```

## 核心功能

| 功能 | 说明 |
|------|------|
| AI 智荐推荐 | 意图识别 + 大模型语义打分 + 规则式多因子评分融合排序 |
| 智能问答 | 知识库检索 + LLM 生成回答，三层降级兜底 |
| 文案生成 | 电商详情页 / 朋友圈推文双场景 AI 创作 |
| **农情 NLP 引擎** | 图片 OCR / 语音转文字 + 知识图谱增强 + ChatGLM LoRA 文案生成 |
| **场景导购** | 8 大消费场景（送礼/养生/节日等），智能推荐对应农产品 |
| **溯源管理** | 产品溯源二维码生成、每日定时刷新 |
| **农户端上传** | 拍照/录音上传，AI 自动生成多风格营销文案 |
| 管理后台 | 知识库 / Prompt 模板 / 算法参数在线调优 |

## 技术栈

| 层 | 技术 |
|----|------|
| Web 前端 | Vue 3 · Vite · Vue Router · Pinia |
| 小程序 | 微信小程序原生框架 |
| **Uni-app 双端** | **Uni-app (Vue 3) · 适老化设计** |
| 后端 | Spring Boot 3.2 · MyBatis-Plus · Redis · MinIO |
| AI 层 | Python Flask · DeepSeek API · ChatGLM-6B (LoRA) |
| AI 工具 | PaddleOCR · Whisper · Neo4j 知识图谱 |
| 数据库 | MySQL 8.0 · H2 (demo) · Redis 7.0 |
| 算法 | 意图识别 · 融合排序 · 语义打分 · Few-shot CoT 推理 |

## 项目结构

```
├── ai_layer/                  # Python AI 算法层
│   ├── fusion_ranker.py           # 融合推荐排序核心
│   ├── intent_recognizer.py       # 意图识别
│   ├── llm_adapter.py             # 多模型适配器
│   ├── copy_engine/               # 农情 NLP 文案生成引擎
│   │   ├── api.py                 # FastAPI 服务 (port 5001)
│   │   ├── model_loader.py        # ChatGLM-6B LoRA 加载
│   │   ├── ocr_processor.py       # PaddleOCR 图片文字提取
│   │   ├── audio_processor.py     # Whisper 语音转文字
│   │   ├── kg_querier.py          # Neo4j 知识图谱查询
│   │   └── prompt_builder.py      # Few-shot + CoT 提示词构建
│   └── tests/                     # 单元 + 集成测试
├── backend/                   # Spring Boot 后端 (54 files)
│   ├── src/main/java/com/pomelo/ai/
│   │   ├── controller/            # 10 个 REST 控制器
│   │   ├── service/impl/          # 6 个服务实现
│   │   ├── mapper/                # 7 个 MyBatis-Plus 映射
│   │   ├── annotation/            # @RateLimiter 注解
│   │   ├── aspect/                # RateLimiter AOP 切面
│   │   └── utils/                 # AiServiceClient 等
│   └── src/main/resources/
├── web/                       # Vue 3 Web 前端 (17 files)
├── miniapp/                   # 微信小程序 (31 files)
├── uniapp/                    # Uni-app 双端页面 (Vue 3)
│   ├── pages/
│   │   ├── farmer/publish.vue        # 农户端上传页
│   │   └── consumer/scene-recommend.vue # 消费者场景导购页
│   ├── api/request.js           # API 请求封装
│   └── stores/user.js           # Pinia 状态管理
├── init_db.sql                # 数据库建表 + 种子数据 (7 张表)
├── .env.example               # 环境变量配置模板
└── 使用说明书.md               # 完整使用手册
```

## 文档

- [使用说明书](./使用说明书.md) — 完整安装、使用、管理指南
- [API 文档](./API.md) — 全部接口说明（含新增业务端）
- [变更日志](./CHANGELOG.md) — 版本历史
- [BRAND_GUIDELINES.md](./BRAND_GUIDELINES.md) — 品牌视觉规范
- [DESIGN_PHILOSOPHY.md](./DESIGN_PHILOSOPHY.md) — "金色围屋"设计哲学

## License

本项目为嘉应学院大学生创新训练计划项目，仅供学习交流使用。
