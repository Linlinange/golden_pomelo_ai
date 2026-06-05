# 金柚展示型官网 — 修复与串联设计

日期：2026-05-29 | 状态：已批准

## 目标

将当前已重构但未完整的代码修复到**可端到端运行**的状态：
首页 → 产品库 → 产品详情 → 注册/登录 → 答题 → 推荐结果 → 历史记录 → 管理后台

## 修复清单

### Phase 1: 后端清理

删除以下残留旧代码（引用已删除的 Flask AI 层，会导致编译失败）：

- **Controllers**: AlgoParamsController, ContentController, ConversationController, KnowledgeController, PromptController, QaController, RecommendController
- **Services**: ContentServiceImpl, ConversationServiceImpl, QaServiceImpl, RecommendServiceImpl（及对应接口）
- **DTOs**: ContentRequest, ContentResponse, PomeloRecommendItem, QaRequest, QaResponse, RecommendRequest, RecommendResponse, UserProfileRequest
- **Entities**: AlgoRuleParams, ConversationMessage, LlmInvokeLog, PomeloPromptLibrary
- **Mappers**: AlgoRuleParamsMapper, ConversationMessageMapper, LlmInvokeLogMapper, PromptLibraryMapper

### Phase 2: 数据库修复

- 修正 `init_db.sql` 中管理员的 BCrypt 密码哈希（当前值被截断）
- 添加 7 道示例答题题目 + 选项（覆盖预算、场景、品类、口感、包装、送礼对象等维度）
- 每个选项配置 `mapped_attrs` JSON（映射到产品属性用于打分匹配）
- 添加 3-4 条示例产品数据

### Phase 3: 前端修复

- **ProfileView.vue** — `record.recommendations` → 解析 `recommendProductIds` JSON 字符串，关联查询产品名
- **index.html** — title 改为「客家金柚 — 梅州好金柚」
- 添加 `public/placeholder.png` 占位图（纯色 SVG 或 CSS 渐变）
- **LoginView** 登录成功后存储 `role` 到 localStorage

### Phase 4: 验证

- Spring Boot 启动无报错
- 注册 → 登录 → 答题 → 查看结果 → 查看历史 完整链路可走通
- 管理后台可增删改查产品和题目

## 不做

- 不新增页面或功能
- 不修改小程序端
- 不优化视觉细节（当前 global.css 设计系统已足够）
