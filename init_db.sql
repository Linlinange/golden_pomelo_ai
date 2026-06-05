-- ============================================================
-- 客家金柚展示型官网 - MySQL数据库初始化脚本
-- 版本：V2.0
-- ============================================================

CREATE DATABASE IF NOT EXISTS `golden_pomelo_ai` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `golden_pomelo_ai`;

SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 1. 用户表（sys_user）— 手机号+密码注册
-- ============================================================
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id`                BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '用户主键ID',
    `phone`             VARCHAR(20)     NOT NULL                 COMMENT '手机号（登录账号）',
    `password_hash`     VARCHAR(256)    NOT NULL                 COMMENT 'BCrypt密码哈希',
    `nickname`          VARCHAR(64)     DEFAULT NULL             COMMENT '用户昵称',
    `avatar_url`        VARCHAR(512)    DEFAULT NULL             COMMENT '头像URL',
    `role`              VARCHAR(16)     DEFAULT 'USER'           COMMENT '角色：USER/ADMIN',
    `gender`            TINYINT(1)      DEFAULT 0                COMMENT '性别：0-未知 1-男 2-女',
    `province`          VARCHAR(32)     DEFAULT NULL             COMMENT '省份',
    `city`              VARCHAR(32)     DEFAULT NULL             COMMENT '城市',
    `status`            TINYINT(1)      DEFAULT 1                COMMENT '用户状态：0-禁用 1-正常',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`        TINYINT(1)      DEFAULT 0                COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_phone` (`phone`),
    KEY `idx_role` (`role`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- 默认管理员：phone=13800000000, 密码=admin123
INSERT INTO `sys_user` (`phone`, `password_hash`, `nickname`, `role`, `status`) VALUES
('13800000000', '$2b$10$dshABcMrf0f/2j2jzW2bauubw9jZ/GGO4lysMbpcZa7idVjYJbYa6', '管理员', 'ADMIN', 1);

-- ============================================================
-- 2. 产品表（golden_pomelo_knowledge 复用）
-- ============================================================
DROP TABLE IF EXISTS `golden_pomelo_knowledge`;
CREATE TABLE `golden_pomelo_knowledge` (
    `id`                    BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '产品主键ID',
    `product_code`          VARCHAR(32)     DEFAULT NULL             COMMENT '产品编码',
    `pomelo_name`           VARCHAR(128)    NOT NULL                 COMMENT '产品名称',
    `category`              VARCHAR(32)     DEFAULT NULL             COMMENT '品类：沙田柚/蜜柚/礼盒装',
    `origin`                VARCHAR(256)    NOT NULL                 COMMENT '产地',
    `specification`         VARCHAR(128)    DEFAULT NULL             COMMENT '规格描述（果径/果重/包装）',
    `weight_range`          VARCHAR(64)     DEFAULT NULL             COMMENT '单果/整箱重量范围',
    `price_range`           VARCHAR(64)     DEFAULT NULL             COMMENT '参考价格区间',
    `season_info`           VARCHAR(128)    DEFAULT NULL             COMMENT '上市季节',
    `taste_description`     VARCHAR(512)    DEFAULT NULL             COMMENT '口感描述（甜度、水分、化渣度）',
    `gift_scene_tags`       VARCHAR(256)    DEFAULT NULL             COMMENT '适用场景标签（送礼/自用/商务/探亲）',
    `brief_desc`            VARCHAR(256)    DEFAULT NULL             COMMENT '一句话简介（小程序卡片用）',
    `story_content`         TEXT            DEFAULT NULL             COMMENT '产地故事/文化背景',
    `image_url`             VARCHAR(512)    DEFAULT NULL             COMMENT '产品主图URL',
    `tags`                  VARCHAR(256)    DEFAULT NULL             COMMENT '标签（如\"有机种植\"\"地标产品\"）',
    `stock_status`          TINYINT(1)      DEFAULT 1                COMMENT '库存状态：0-售罄 1-有货',
    `sort_order`            INT             DEFAULT 0                COMMENT '排序权重',
    `status`                TINYINT(1)      DEFAULT 1                COMMENT '上架状态：0-下架 1-上架',
    `view_count`            INT             DEFAULT 0                COMMENT '浏览次数',
    `rec_count`             INT             DEFAULT 0                COMMENT '被推荐次数',
    `is_deleted`            TINYINT(1)      DEFAULT 0                COMMENT '逻辑删除',
    `create_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_category` (`category`),
    KEY `idx_status_sort` (`status`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='产品信息表';

-- ============================================================
-- 3. 答题题目表（quiz_question）
-- ============================================================
DROP TABLE IF EXISTS `quiz_question`;
CREATE TABLE `quiz_question` (
    `id`                BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '题目主键ID',
    `question_text`     VARCHAR(256)    NOT NULL                 COMMENT '题目内容',
    `question_type`     VARCHAR(16)     DEFAULT 'SINGLE'         COMMENT '题型：SINGLE单选',
    `platform`          VARCHAR(16)     DEFAULT 'BOTH'           COMMENT '适用平台：WEB/MINI/BOTH',
    `sort_order`        INT             DEFAULT 0                COMMENT '排序序号',
    `status`            TINYINT(1)      DEFAULT 1                COMMENT '状态：0-禁用 1-启用',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_platform_sort` (`platform`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='答题题目表';

-- ============================================================
-- 4. 答题选项表（quiz_option）
-- ============================================================
DROP TABLE IF EXISTS `quiz_option`;
CREATE TABLE `quiz_option` (
    `id`                BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '选项主键ID',
    `question_id`       BIGINT          NOT NULL                 COMMENT '所属题目ID',
    `option_text`       VARCHAR(256)    NOT NULL                 COMMENT '选项文字',
    `option_icon`       VARCHAR(32)     DEFAULT NULL             COMMENT '选项图标emoji',
    `mapped_attrs`      JSON            DEFAULT NULL             COMMENT '产品属性映射（如{"category":"蜜柚","gift_scene":"送礼"}）',
    `score_weight`      DECIMAL(3,2)    DEFAULT 1.00             COMMENT '匹配得分权重',
    `sort_order`        INT             DEFAULT 0                COMMENT '排序序号',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_question` (`question_id`),
    CONSTRAINT `fk_option_question` FOREIGN KEY (`question_id`) REFERENCES `quiz_question`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='答题选项表';

-- ============================================================
-- 5. 推荐记录表（recommend_record）
-- ============================================================
DROP TABLE IF EXISTS `recommend_record`;
CREATE TABLE `recommend_record` (
    `id`                    BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '记录主键ID',
    `user_id`               BIGINT          DEFAULT NULL             COMMENT '用户ID（小程序为NULL）',
    `platform`              VARCHAR(16)     DEFAULT 'WEB'            COMMENT '平台：WEB/MINI',
    `quiz_answers`          JSON            DEFAULT NULL             COMMENT '答题结果（问题ID+选项ID数组）',
    `recommend_product_ids` JSON            DEFAULT NULL             COMMENT '推荐产品ID列表',
    `create_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_time` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='推荐记录表';

-- ============================================================
-- 6. 农户上传记录表（farmer_upload_record）
-- ============================================================
DROP TABLE IF EXISTS `farmer_upload_record`;
CREATE TABLE `farmer_upload_record` (
    `id`                BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '记录主键ID',
    `farmer_id`         BIGINT          DEFAULT NULL             COMMENT '农户用户ID',
    `product_name`      VARCHAR(128)    DEFAULT NULL             COMMENT '产品名称',
    `image_url`         VARCHAR(512)    DEFAULT NULL             COMMENT '图片文件URL',
    `audio_url`         VARCHAR(512)    DEFAULT NULL             COMMENT '音频文件URL',
    `ocr_text`          TEXT            DEFAULT NULL             COMMENT 'OCR提取文本',
    `transcription`     TEXT            DEFAULT NULL             COMMENT '语音转写文本',
    `generated_copies`  JSON            DEFAULT NULL             COMMENT 'AI生成文案JSON',
    `kg_tags`           JSON            DEFAULT NULL             COMMENT '知识图谱标签JSON',
    `status`            TINYINT(1)      DEFAULT 0                COMMENT '状态：0-处理中 1-完成 2-失败',
    `error_msg`         VARCHAR(256)    DEFAULT NULL             COMMENT '失败原因',
    `is_deleted`        TINYINT(1)      DEFAULT 0                COMMENT '逻辑删除',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_farmer_id` (`farmer_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='农户上传记录表';

-- ============================================================
-- 7. 产品溯源信息表（product_traceability）
-- ============================================================
DROP TABLE IF EXISTS `product_traceability`;
CREATE TABLE `product_traceability` (
    `id`                    BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '记录主键ID',
    `product_id`            BIGINT          DEFAULT NULL             COMMENT '关联产品ID',
    `product_code`          VARCHAR(32)     DEFAULT NULL             COMMENT '产品编码',
    `certification_no`      VARCHAR(64)     DEFAULT NULL             COMMENT '农科院认证编号',
    `qr_code_url`           VARCHAR(512)    DEFAULT NULL             COMMENT '溯源二维码链接',
    `inspection_summary`    TEXT            DEFAULT NULL             COMMENT '检测报告摘要',
    `inspection_date`       VARCHAR(32)     DEFAULT NULL             COMMENT '检测日期',
    `cultivation_log`       TEXT            DEFAULT NULL             COMMENT '种植记录',
    `logistics_info`        TEXT            DEFAULT NULL             COMMENT '物流追溯',
    `data_source`           VARCHAR(16)     DEFAULT 'MOCK'           COMMENT '数据来源：MOCK/API',
    `is_deleted`            TINYINT(1)      DEFAULT 0                COMMENT '逻辑删除',
    `create_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_product_id` (`product_id`),
    KEY `idx_product_code` (`product_code`),
    KEY `idx_certification` (`certification_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='产品溯源信息表';

-- ============================================================
-- 8. 系统配置表（sys_config）
-- ============================================================
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config` (
    `id`                BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '配置主键ID',
    `config_key`        VARCHAR(64)     NOT NULL                 COMMENT '配置键',
    `config_value`      TEXT                                     COMMENT '配置值',
    `config_desc`       VARCHAR(256)    DEFAULT NULL             COMMENT '配置说明',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';

INSERT INTO `sys_config` (`config_key`, `config_value`, `config_desc`) VALUES
('site_name', '客家金柚', '网站名称'),
('hero_title', '梅州山水间，一颗好金柚', '首页Hero标题'),
('hero_subtitle', '来自世界客都的甜蜜馈赠，AI 帮你选对那一颗', '首页Hero副标题'),
('contact_phone', '400-888-6666', '联系电话');

-- ============================================================
-- 初始化：答题题目 + 选项
-- ============================================================

-- Q1: 购买用途（双端共用）
INSERT INTO `quiz_question` (`id`, `question_text`, `platform`, `sort_order`) VALUES
(1, '你买金柚主要是为了？', 'BOTH', 1);

INSERT INTO `quiz_option` (`question_id`, `option_text`, `option_icon`, `mapped_attrs`, `score_weight`, `sort_order`) VALUES
(1, '自己吃，好吃就行', '😋', '{"gift_scene_tags":"自用"}', 1.0, 1),
(1, '送亲朋好友', '🎁', '{"gift_scene_tags":"送礼"}', 1.0, 2),
(1, '商务送礼', '💼', '{"gift_scene_tags":"商务"}', 1.0, 3),
(1, '节日团圆', '🏮', '{"gift_scene_tags":"节日"}', 1.0, 4);

-- Q2: 预算范围（双端共用）
INSERT INTO `quiz_question` (`id`, `question_text`, `platform`, `sort_order`) VALUES
(2, '你的预算大概多少？', 'BOTH', 2);

INSERT INTO `quiz_option` (`question_id`, `option_text`, `option_icon`, `mapped_attrs`, `score_weight`, `sort_order`) VALUES
(2, '50元以内', '💰', '{"price_range":"50以内"}', 1.0, 1),
(2, '50-100元', '💰', '{"price_range":"50-100"}', 1.0, 2),
(2, '100-200元', '💰', '{"price_range":"100-200"}', 1.0, 3),
(2, '200元以上，品质优先', '✨', '{"price_range":"200以上"}', 1.0, 4);

-- Q3: 口感偏好（双端共用）
INSERT INTO `quiz_question` (`id`, `question_text`, `platform`, `sort_order`) VALUES
(3, '你喜欢什么口感的金柚？', 'BOTH', 3);

INSERT INTO `quiz_option` (`question_id`, `option_text`, `option_icon`, `mapped_attrs`, `score_weight`, `sort_order`) VALUES
(3, '甜到心里', '🍯', '{"taste_description":"纯甜"}', 1.0, 1),
(3, '酸甜适中', '🍋', '{"taste_description":"酸甜"}', 1.0, 2),
(3, '清爽微甜', '💧', '{"taste_description":"清甜"}', 1.0, 3),
(3, '果汁超多', '🧃', '{"taste_description":"多汁"}', 1.0, 4);

-- Q4: 品种偏好（双端共用）
INSERT INTO `quiz_question` (`id`, `question_text`, `platform`, `sort_order`) VALUES
(4, '对金柚品种有偏好吗？', 'BOTH', 4);

INSERT INTO `quiz_option` (`question_id`, `option_text`, `option_icon`, `mapped_attrs`, `score_weight`, `sort_order`) VALUES
(4, '沙田柚（经典香甜）', '🍐', '{"category":"沙田柚"}', 1.0, 1),
(4, '蜜柚（多汁爽口）', '🍊', '{"category":"蜜柚"}', 1.0, 2),
(4, '不在乎品种，好吃就行', '🤷', '{}', 0.3, 3);

-- Q5: 包装需求（双端共用）
INSERT INTO `quiz_question` (`id`, `question_text`, `platform`, `sort_order`) VALUES
(5, '需要什么包装？', 'BOTH', 5);

INSERT INTO `quiz_option` (`question_id`, `option_text`, `option_icon`, `mapped_attrs`, `score_weight`, `sort_order`) VALUES
(5, '散装就好', '📦', '{"specification":"散装"}', 1.0, 1),
(5, '精美礼盒', '🎀', '{"specification":"礼盒"}', 1.0, 2),
(5, '高档礼品装', '🏆', '{"specification":"高档礼盒"}', 1.0, 3);

-- Q6-Q7 仅网页版
INSERT INTO `quiz_question` (`id`, `question_text`, `platform`, `sort_order`) VALUES
(6, '更看重金柚的哪些特质？', 'WEB', 6);

INSERT INTO `quiz_option` (`question_id`, `option_text`, `option_icon`, `mapped_attrs`, `score_weight`, `sort_order`) VALUES
(6, '客家地标产品', '🏔️', '{"tags":"地标产品"}', 1.0, 1),
(6, '有机种植', '🌿', '{"tags":"有机种植"}', 1.0, 2),
(6, '外观漂亮', '👀', '{"tags":"精选果"}', 1.0, 3),
(6, '文化故事', '📖', '{"tags":"文化传承"}', 1.0, 4);

INSERT INTO `quiz_question` (`id`, `question_text`, `platform`, `sort_order`) VALUES
(7, '购买数量？', 'WEB', 7);

INSERT INTO `quiz_option` (`question_id`, `option_text`, `option_icon`, `mapped_attrs`, `score_weight`, `sort_order`) VALUES
(7, '尝尝鲜（1-2个）', '🛒', '{"weight_range":"单品"}', 1.0, 1),
(7, '家庭装（一箱）', '📦', '{"weight_range":"箱装"}', 1.0, 2),
(7, '批量采购', '🏭', '{"weight_range":"批量"}', 1.0, 3);

-- ============================================================
-- 初始化：示例产品数据
-- ============================================================
INSERT INTO `golden_pomelo_knowledge` (`product_code`, `pomelo_name`, `category`, `origin`, `specification`, `weight_range`, `price_range`, `season_info`, `taste_description`, `gift_scene_tags`, `brief_desc`, `story_content`, `image_url`, `tags`, `sort_order`) VALUES
('SZ001', '梅州沙田柚·经典装', '沙田柚', '梅州市梅县区松口镇', '散装/简装', '1.2-1.8kg/个', '50以内', '11月至次年3月', '纯甜', '自用', '客家经典沙田柚，甜而不腻，老饕最爱', '松口镇是梅州沙田柚的核心产区，百年种植历史。这里的沙田柚果形端正、皮薄肉厚，每一颗都经过果农手工挑选。', '/uploads/202606/shatianyou-1.jpg', '地标产品,经典款', 1),
('SZ002', '梅州沙田柚·礼盒装', '沙田柚', '梅州市梅县区', '精美礼盒 6枚装', '1.2-1.5kg/个×6', '100-200', '11月至次年3月', '纯甜', '送礼,节日,商务', '6枚精选沙田柚礼盒，送礼体面大气', '精选梅县核心产区沙田柚，每颗果径均在12cm以上，手工甄选、独立包裹。礼盒设计融入客家围龙屋元素，传递浓浓乡情。', '/uploads/202606/shatianyou-2.jpg', '地标产品,精选果,礼盒', 2),
('SZ003', '梅州沙田柚·高端礼品装', '沙田柚', '梅州市梅县区雁洋镇', '高档礼盒 4枚装', '1.5-2.0kg/个×4', '200以上', '11月至次年3月', '纯甜', '商务,高端送礼', '雁洋镇特级沙田柚，高端礼品首选', '来自雁洋镇的顶级沙田柚，果肉晶莹剔透、甜度高达15°以上。每颗均有独立编码，配以客家非遗文化手册，是真正意义上的梅州名片。', '/uploads/202606/shatianyou-3.jpg', '地标产品,特级果,文化传承', 3),
('MY001', '梅州蜜柚·家庭装', '蜜柚', '梅州市大埔县', '箱装 4枚', '1.0-1.5kg/个×4', '50-100', '9月至12月', '酸甜', '自用,家庭', '大埔蜜柚酸甜多汁，全家都爱的好柚子', '大埔县是中国蜜柚之乡，红肉蜜柚色泽诱人、汁水丰沛。果农遵循古法种植，自然成熟采摘，每一口都是阳光的味道。', '/uploads/202606/miyou-1.jpg', '有机种植,家庭装', 4),
('MY002', '梅州蜜柚·礼盒装', '蜜柚', '梅州市大埔县', '精美礼盒 6枚装', '1.0-1.3kg/个×6', '100-200', '9月至12月', '酸甜', '送礼,节日', '大埔红肉蜜柚礼盒，色彩喜庆好意头', '红肉蜜柚因其果肉粉红如玛瑙，在客家地区被视为吉祥之果。六枚装礼盒寓意六六大顺，是中秋、春节等节日的热门伴手礼。', '/uploads/202606/miyou-2.jpg', '有机种植,礼盒,精选果', 5),
('MY003', '梅州三红蜜柚·甄选装', '蜜柚', '梅州市', '高档礼盒 2枚装', '1.5-2.0kg/个×2', '100-200', '9月至12月', '清甜', '送礼,商务', '三红蜜柚甄选装，果肉红润晶莹如宝石', '三红蜜柚是蜜柚中的珍品，皮红、瓤红、肉红，故称\"三红\"。果肉晶莹剔透，口感清爽回甘，是高端健康水果的代表。', '/uploads/202606/miyou-3.jpg', '特级果,有机种植', 6),
('JY001', '梅州嘉应茶·经典单丛', '嘉应茶', '梅州市梅县区雁洋镇', '散装 250g', '250g/袋', '50-100', '全年', '醇厚回甘', '自用', '客家经典单丛茶，醇厚回甘，日常品饮首选', '梅州种茶历史可追溯至唐代，雁洋镇的高山茶园海拔800米以上，云雾缭绕、昼夜温差大，造就了嘉应茶独特的"高山韵"。单丛茶条索紧结、汤色橙黄明亮。', '/uploads/202606/jiayingcha-1.jpg', '地标产品,经典款', 7),
('JY002', '梅州嘉应茶·礼盒装', '嘉应茶', '梅州市', '精美礼盒 200g×2罐', '200g×2罐', '100-200', '全年', '花香蜜韵', '送礼,节日,商务', '双罐礼盒嘉应茶，花香蜜韵，送礼体面', '精选明前单丛嫩芽，经传统炭焙工艺精制。双罐礼盒融入客家围龙屋窗花纹样，既是一份茶礼，更是一份客家文化的传递。', '/uploads/202606/jiayingcha-2.png', '地标产品,礼盒,精选', 8),
('JY003', '梅州嘉应茶·高山云雾茶', '嘉应茶', '梅州市大埔县西岩山', '高档礼盒 150g', '150g/罐', '200以上', '春季', '清雅兰香', '高端送礼,商务', '西岩山高山云雾茶，清雅兰香，茶中珍品', '西岩山海拔1200米，常年云雾缭绕。高山云雾茶采摘一芽一叶初展嫩芽，手工炒制而成。茶汤清澈透亮，兰花香幽长，是嘉应茶中的顶级之作。', '/uploads/202606/jiayingcha-3.jpg', '特级,高山茶,文化传承', 9),
('KD001', '梅州客都米·家庭装', '客都米', '梅州市蕉岭县', '袋装 5kg', '5kg/袋', '50以内', '全年', '软糯香甜', '自用,家庭', '蕉岭丝苗米，软糯香甜，全家都爱的好米饭', '蕉岭县是世界长寿乡，富硒土壤孕育出的丝苗米粒粒晶莹、饭香四溢。客家人世代以米饭为主食，对米的品质有着执着的追求。', '/uploads/202606/kedumi-1.png', '地标产品,富硒,家庭装', 10),
('KD002', '梅州客都米·礼盒装', '客都米', '梅州市蕉岭县', '精美礼盒 2.5kg×2袋', '2.5kg×2袋', '50-100', '全年', '软糯香甜', '送礼,节日', '蕉岭富硒丝苗米礼盒，健康好礼送长辈', '精选蕉岭世界长寿乡核心产区富硒丝苗米，每一粒米都经过严格筛选。礼盒设计融入客家围屋元素，传递食米安康的美好祝愿。', '/uploads/202606/kedumi-2.png', '地标产品,富硒,礼盒,精选', 11);;

-- ============================================================
-- 初始化：产品溯源数据（关联产品编码，含 QR URL）
-- 格式：https://trace.pomelo.com/qr/{productCode}?t={token}
-- ============================================================
INSERT INTO `product_traceability` (`product_id`, `product_code`, `certification_no`, `qr_code_url`, `inspection_summary`, `inspection_date`, `cultivation_log`, `logistics_info`, `data_source`) VALUES
(1, 'SZ001', 'MZ-NKY-SZ-2025-0001',
 'https://trace.pomelo.com/qr/SZ001?t=seed001a',
 '经检测，梅州沙田柚·经典装符合《绿色食品 柑橘类水果》标准，农药残留未检出，甜度14.2°，水分含量89.3%。',
 '2025-10-15',
 '2025年3月修剪，4月授粉，7月套袋，10月人工采摘。施用有机肥，采用生物防治技术。',
 '产地：梅州市梅县区松口镇 → 梅州农产品集散中心 → 全国分销仓',
 'MOCK'),
(2, 'SZ002', 'MZ-NKY-SZ-2025-0002',
 'https://trace.pomelo.com/qr/SZ002?t=seed002b',
 '经检测，梅州沙田柚·礼盒装农残未检出，甜度14.8°，果径12.5-13.0cm，果形指数≥0.95，一级果标准。',
 '2025-10-18',
 '2025年3月修剪，4月授粉，6月疏果（每枝保留1-2果），7月套袋，10月人工采摘。手工精选，单果称重分拣。',
 '产地：梅州市梅县区 → 梅州精选加工中心 → 礼盒包装 → 全国配送',
 'MOCK'),
(3, 'SZ003', 'MZ-NKY-SZ-2025-0003',
 'https://trace.pomelo.com/qr/SZ003?t=seed003c',
 '经检测，梅州沙田柚·高端礼品装农残未检出，甜度15.6°，果径≥13.5cm，特级果标准。附独立编码溯源。',
 '2025-10-20',
 '2025年3月修剪，4月人工授粉（精选优质花粉），6月严格疏果（每枝保留1果），7月套袋，10月下旬手工采摘。全程有机种植。',
 '产地：梅州市梅县区雁洋镇 → 果品分级中心 → 特级果独立包装 → 冷链直达',
 'MOCK'),
(4, 'MY001', 'MZ-NKY-MY-2025-0004',
 'https://trace.pomelo.com/qr/MY001?t=seed004d',
 '经检测，梅州蜜柚·家庭装农残未检出，甜度11.5°，酸度0.6°，汁水率92%，维C含量52mg/100g。',
 '2025-09-10',
 '2025年2月春剪，3月促花，5月疏果，8月转色期增施钾肥，9月上旬采摘。大埔蜜柚核心产区。',
 '产地：梅州市大埔县 → 产地直发 → 全国分拨',
 'MOCK'),
(5, 'MY002', 'MZ-NKY-MY-2025-0005',
 'https://trace.pomelo.com/qr/MY002?t=seed005e',
 '经检测，梅州蜜柚·礼盒装农残未检出，甜度12.0°，果肉粉红色度佳，单果重1.1-1.3kg，一级果标准。',
 '2025-09-12',
 '2025年2月春剪，3月促花，5月疏果，8月控水增甜，9月上旬采摘。手工精选红肉蜜柚。',
 '产地：梅州市大埔县 → 分拣中心 → 礼盒包装 → 冷链配送',
 'MOCK'),
(6, 'MY003', 'MZ-NKY-MY-2025-0006',
 'https://trace.pomelo.com/qr/MY003?t=seed006f',
 '经检测，梅州三红蜜柚·甄选装农残未检出，甜度12.8°，酸度0.4°，三红特征明显（皮红/瓤红/肉红），特级果。',
 '2025-09-15',
 '2025年2月春剪，3月人工授粉，5月疏果（每枝保留1果），8月套袋防虫、控水增甜，9月中下旬采摘。',
 '产地：梅州市 → 分选包装线 → 甄选果独立编码 → 冷链直达',
 'MOCK'),
(7, 'JY001', 'MZ-NKY-CY-2025-0007',
 'https://trace.pomelo.com/qr/JY001?t=seed007g',
 '经检测，梅州嘉应茶·经典单丛符合GB/T 30357.2标准，水分含量4.2%，水浸出物38.5%，铅/镉未超标。',
 '2025-04-20',
 '2025年3月20日采摘一芽二三叶，传统晒青→晾青→摇青→杀青→揉捻→干燥六道工艺，炭焙提香。',
 '产地：梅州市梅县区雁洋镇高山茶园 → 茶厂初制 → 精制加工 → 出厂包装',
 'MOCK'),
(8, 'JY002', 'MZ-NKY-CY-2025-0008',
 'https://trace.pomelo.com/qr/JY002?t=seed008h',
 '经检测，梅州嘉应茶·礼盒装符合GB/T 30357.2标准，水分含量3.8%，水浸出物40.2%，花香成分检测达标。',
 '2025-04-22',
 '2025年3月25日采摘一芽一二叶嫩芽，传统手工炭焙工艺，文火慢焙36小时，花香蜜韵突出。',
 '产地：梅州市 → 茶厂精制 → 双罐分装 → 礼盒组装 → 全国配送',
 'MOCK'),
(9, 'JY003', 'MZ-NKY-CY-2025-0009',
 'https://trace.pomelo.com/qr/JY003?t=seed009i',
 '经检测，梅州嘉应茶·高山云雾茶符合有机茶标准，水分含量3.5%，水浸出物42.6%，氨基酸含量4.2%，兰香物质丰富。',
 '2025-04-25',
 '2025年4月5日西岩山海拔1200米茶园采摘一芽一叶初展嫩芽，手工炒制，每斤干茶约5万个芽头。',
 '产地：梅州市大埔县西岩山有机茶园 → 手工炒制作坊 → 真空包装 → 冷链配送',
 'MOCK'),
(10, 'KD001', 'MZ-NKY-KD-2025-0010',
 'https://trace.pomelo.com/qr/KD001?t=seed010j',
 '经检测，梅州客都米·家庭装符合GB/T 1354标准，富硒含量0.15mg/kg，水分14.2%，直链淀粉含量17.8%。',
 '2025-07-20',
 '2025年3月育秧，4月插秧，6月晒田控蘖，7月抽穗扬花，8月灌浆期，10月中旬收割。富硒土壤种植。',
 '产地：梅州市蕉岭县（世界长寿乡） → 稻谷烘干 → 砻谷碾米 → 色选包装 → 电商发货',
 'MOCK'),
(11, 'KD002', 'MZ-NKY-KD-2025-0011',
 'https://trace.pomelo.com/qr/KD002?t=seed011k',
 '经检测，梅州客都米·礼盒装符合绿色食品标准，富硒含量0.18mg/kg，水分13.8%，直链淀粉含量16.5%，一级米标准。',
 '2025-07-22',
 '2025年3月育秧，4月插秧，有机施肥，6月生物防治病虫害，10月中旬收割，低温烘干保存留胚。',
 '产地：梅州市蕉岭县世界长寿乡核心产区 → 低温加工 → 真空包装 → 礼盒组装 → 全国配送',
 'MOCK');

-- ============================================================
-- 完成
-- ============================================================

SET FOREIGN_KEY_CHECKS = 1;
