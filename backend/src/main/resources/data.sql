-- H2 数据库初始化脚本（演示环境 V2.0）
-- 所有 INSERT 均使用 WHERE NOT EXISTS 保证幂等，重复启动不会产生重复数据

-- 1. 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    phone             VARCHAR(20)     NOT NULL,
    password_hash     VARCHAR(256)    NOT NULL,
    nickname          VARCHAR(64)     DEFAULT NULL,
    avatar_url        VARCHAR(512)    DEFAULT NULL,
    role              VARCHAR(16)     DEFAULT 'USER',
    gender            TINYINT         DEFAULT 0,
    province          VARCHAR(32)     DEFAULT NULL,
    city              VARCHAR(32)     DEFAULT NULL,
    status            TINYINT         DEFAULT 1,
    create_time       TIMESTAMP       DEFAULT CURRENT_TIMESTAMP,
    update_time       TIMESTAMP       DEFAULT CURRENT_TIMESTAMP,
    is_deleted        TINYINT         DEFAULT 0
);

-- 默认管理员
INSERT INTO sys_user (phone, password_hash, nickname, role, status)
SELECT '13800000000', '$2b$10$dshABcMrf0f/2j2jzW2bauubw9jZ/GGO4lysMbpcZa7idVjYJbYa6', '管理员', 'ADMIN', 1
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE phone = '13800000000');

-- 2. 产品表
CREATE TABLE IF NOT EXISTS golden_pomelo_knowledge (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_code          VARCHAR(32)     DEFAULT NULL,
    pomelo_name           VARCHAR(128)    NOT NULL,
    category              VARCHAR(32)     DEFAULT NULL,
    origin                VARCHAR(256)    NOT NULL,
    specification         VARCHAR(128)    DEFAULT NULL,
    weight_range          VARCHAR(64)     DEFAULT NULL,
    price_range           VARCHAR(64)     DEFAULT NULL,
    season_info           VARCHAR(128)    DEFAULT NULL,
    taste_description     VARCHAR(512)    DEFAULT NULL,
    gift_scene_tags       VARCHAR(256)    DEFAULT NULL,
    brief_desc            VARCHAR(256)    DEFAULT NULL,
    story_content         TEXT            DEFAULT NULL,
    image_url             VARCHAR(512)    DEFAULT NULL,
    tags                  VARCHAR(256)    DEFAULT NULL,
    stock_status          TINYINT         DEFAULT 1,
    sort_order            INT             DEFAULT 0,
    status                TINYINT         DEFAULT 1,
    view_count            INT             DEFAULT 0,
    rec_count             INT             DEFAULT 0,
    is_deleted            TINYINT         DEFAULT 0,
    create_time           TIMESTAMP       DEFAULT CURRENT_TIMESTAMP,
    update_time           TIMESTAMP       DEFAULT CURRENT_TIMESTAMP
);

-- 初始产品数据
INSERT INTO golden_pomelo_knowledge (product_code, pomelo_name, category, origin, specification, weight_range, price_range, season_info, taste_description, gift_scene_tags, brief_desc, story_content, image_url, tags, sort_order)
SELECT * FROM (
    SELECT 'SZ001', '梅州沙田柚·经典装', '沙田柚', '梅州市梅县区松口镇', '散装/简装', '1.2-1.8kg/个', '50以内', '11月至次年3月', '纯甜', '自用', '客家经典沙田柚，甜而不腻，老饕最爱', '松口镇是梅州沙田柚的核心产区，百年种植历史。这里的沙田柚果形端正、皮薄肉厚，每一颗都经过果农手工挑选。', '/uploads/demo/shatianyou-1.svg', '地标产品,经典款', 1
) AS t WHERE NOT EXISTS (SELECT 1 FROM golden_pomelo_knowledge WHERE product_code = 'SZ001');

INSERT INTO golden_pomelo_knowledge (product_code, pomelo_name, category, origin, specification, weight_range, price_range, season_info, taste_description, gift_scene_tags, brief_desc, story_content, image_url, tags, sort_order)
SELECT * FROM (
    SELECT 'SZ002', '梅州沙田柚·礼盒装', '沙田柚', '梅州市梅县区', '精美礼盒 6枚装', '1.2-1.5kg/个×6', '100-200', '11月至次年3月', '纯甜', '送礼,节日,商务', '6枚精选沙田柚礼盒，送礼体面大气', '精选梅县核心产区沙田柚，每颗果径均在12cm以上，手工甄选、独立包裹。礼盒设计融入客家围龙屋元素，传递浓浓乡情。', '/uploads/demo/shatianyou-2.svg', '地标产品,精选果,礼盒', 2
) AS t WHERE NOT EXISTS (SELECT 1 FROM golden_pomelo_knowledge WHERE product_code = 'SZ002');

INSERT INTO golden_pomelo_knowledge (product_code, pomelo_name, category, origin, specification, weight_range, price_range, season_info, taste_description, gift_scene_tags, brief_desc, story_content, image_url, tags, sort_order)
SELECT * FROM (
    SELECT 'SZ003', '梅州沙田柚·高端礼品装', '沙田柚', '梅州市梅县区雁洋镇', '高档礼盒 4枚装', '1.5-2.0kg/个×4', '200以上', '11月至次年3月', '纯甜', '商务,高端送礼', '雁洋镇特级沙田柚，高端礼品首选', '来自雁洋镇的顶级沙田柚，果肉晶莹剔透、甜度高达15°以上。每颗均有独立编码，配以客家非遗文化手册，是真正意义上的梅州名片。', '/uploads/demo/shatianyou-3.svg', '地标产品,特级果,文化传承', 3
) AS t WHERE NOT EXISTS (SELECT 1 FROM golden_pomelo_knowledge WHERE product_code = 'SZ003');

INSERT INTO golden_pomelo_knowledge (product_code, pomelo_name, category, origin, specification, weight_range, price_range, season_info, taste_description, gift_scene_tags, brief_desc, story_content, image_url, tags, sort_order)
SELECT * FROM (
    SELECT 'MY001', '梅州蜜柚·家庭装', '蜜柚', '梅州市大埔县', '箱装 4枚', '1.0-1.5kg/个×4', '50-100', '9月至12月', '酸甜', '自用,家庭', '大埔蜜柚酸甜多汁，全家都爱的好柚子', '大埔县是中国蜜柚之乡，红肉蜜柚色泽诱人、汁水丰沛。果农遵循古法种植，自然成熟采摘，每一口都是阳光的味道。', '/uploads/demo/miyou-1.svg', '有机种植,家庭装', 4
) AS t WHERE NOT EXISTS (SELECT 1 FROM golden_pomelo_knowledge WHERE product_code = 'MY001');

INSERT INTO golden_pomelo_knowledge (product_code, pomelo_name, category, origin, specification, weight_range, price_range, season_info, taste_description, gift_scene_tags, brief_desc, story_content, image_url, tags, sort_order)
SELECT * FROM (
    SELECT 'MY002', '梅州蜜柚·礼盒装', '蜜柚', '梅州市大埔县', '精美礼盒 6枚装', '1.0-1.3kg/个×6', '100-200', '9月至12月', '酸甜', '送礼,节日', '大埔红肉蜜柚礼盒，色彩喜庆好意头', '红肉蜜柚因其果肉粉红如玛瑙，在客家地区被视为吉祥之果。六枚装礼盒寓意六六大顺，是中秋、春节等节日的热门伴手礼。', '/uploads/demo/miyou-2.svg', '有机种植,礼盒,精选果', 5
) AS t WHERE NOT EXISTS (SELECT 1 FROM golden_pomelo_knowledge WHERE product_code = 'MY002');

INSERT INTO golden_pomelo_knowledge (product_code, pomelo_name, category, origin, specification, weight_range, price_range, season_info, taste_description, gift_scene_tags, brief_desc, story_content, image_url, tags, sort_order)
SELECT * FROM (
    SELECT 'MY003', '梅州三红蜜柚·甄选装', '蜜柚', '梅州市', '高档礼盒 2枚装', '1.5-2.0kg/个×2', '100-200', '9月至12月', '清甜', '送礼,商务', '三红蜜柚甄选装，果肉红润晶莹如宝石', '三红蜜柚是蜜柚中的珍品，皮红、瓤红、肉红，故称"三红"。果肉晶莹剔透，口感清爽回甘，是高端健康水果的代表。', '/uploads/demo/miyou-3.svg', '特级果,有机种植', 6
) AS t WHERE NOT EXISTS (SELECT 1 FROM golden_pomelo_knowledge WHERE product_code = 'MY003');

-- 嘉应茶产品
INSERT INTO golden_pomelo_knowledge (product_code, pomelo_name, category, origin, specification, weight_range, price_range, season_info, taste_description, gift_scene_tags, brief_desc, story_content, image_url, tags, sort_order)
SELECT * FROM (
    SELECT 'JY001', '梅州嘉应茶·经典单丛', '嘉应茶', '梅州市梅县区雁洋镇', '散装 250g', '250g/袋', '50-100', '全年', '醇厚回甘', '自用', '客家经典单丛茶，醇厚回甘，日常品饮首选', '梅州种茶历史可追溯至唐代，雁洋镇的高山茶园海拔800米以上，云雾缭绕、昼夜温差大，造就了嘉应茶独特的"高山韵"。单丛茶条索紧结、汤色橙黄明亮。', '/uploads/demo/jiayingcha-1.svg', '地标产品,经典款', 7
) AS t WHERE NOT EXISTS (SELECT 1 FROM golden_pomelo_knowledge WHERE product_code = 'JY001');

INSERT INTO golden_pomelo_knowledge (product_code, pomelo_name, category, origin, specification, weight_range, price_range, season_info, taste_description, gift_scene_tags, brief_desc, story_content, image_url, tags, sort_order)
SELECT * FROM (
    SELECT 'JY002', '梅州嘉应茶·礼盒装', '嘉应茶', '梅州市', '精美礼盒 200g×2罐', '200g×2罐', '100-200', '全年', '花香蜜韵', '送礼,节日,商务', '双罐礼盒嘉应茶，花香蜜韵，送礼体面', '精选明前单丛嫩芽，经传统炭焙工艺精制。双罐礼盒融入客家围龙屋窗花纹样，既是一份茶礼，更是一份客家文化的传递。', '/uploads/demo/jiayingcha-2.svg', '地标产品,礼盒,精选', 8
) AS t WHERE NOT EXISTS (SELECT 1 FROM golden_pomelo_knowledge WHERE product_code = 'JY002');

INSERT INTO golden_pomelo_knowledge (product_code, pomelo_name, category, origin, specification, weight_range, price_range, season_info, taste_description, gift_scene_tags, brief_desc, story_content, image_url, tags, sort_order)
SELECT * FROM (
    SELECT 'JY003', '梅州嘉应茶·高山云雾茶', '嘉应茶', '梅州市大埔县西岩山', '高档礼盒 150g', '150g/罐', '200以上', '春季', '清雅兰香', '高端送礼,商务', '西岩山高山云雾茶，清雅兰香，茶中珍品', '西岩山海拔1200米，常年云雾缭绕。高山云雾茶采摘一芽一叶初展嫩芽，手工炒制而成。茶汤清澈透亮，兰花香幽长，是嘉应茶中的顶级之作。', '/uploads/demo/jiayingcha-3.svg', '特级,高山茶,文化传承', 9
) AS t WHERE NOT EXISTS (SELECT 1 FROM golden_pomelo_knowledge WHERE product_code = 'JY003');

-- 客都米产品
INSERT INTO golden_pomelo_knowledge (product_code, pomelo_name, category, origin, specification, weight_range, price_range, season_info, taste_description, gift_scene_tags, brief_desc, story_content, image_url, tags, sort_order)
SELECT * FROM (
    SELECT 'KD001', '梅州客都米·家庭装', '客都米', '梅州市蕉岭县', '袋装 5kg', '5kg/袋', '50以内', '全年', '软糯香甜', '自用,家庭', '蕉岭丝苗米，软糯香甜，全家都爱的好米饭', '蕉岭县是世界长寿乡，富硒土壤孕育出的丝苗米粒粒晶莹、饭香四溢。客家人世代以米饭为主食，对米的品质有着执着的追求。', '/uploads/demo/kedumi-1.svg', '地标产品,富硒,家庭装', 10
) AS t WHERE NOT EXISTS (SELECT 1 FROM golden_pomelo_knowledge WHERE product_code = 'KD001');

INSERT INTO golden_pomelo_knowledge (product_code, pomelo_name, category, origin, specification, weight_range, price_range, season_info, taste_description, gift_scene_tags, brief_desc, story_content, image_url, tags, sort_order)
SELECT * FROM (
    SELECT 'KD002', '梅州客都米·礼盒装', '客都米', '梅州市蕉岭县', '精美礼盒 2.5kg×2袋', '2.5kg×2袋', '50-100', '全年', '软糯香甜', '送礼,节日', '蕉岭富硒丝苗米礼盒，健康好礼送长辈', '精选蕉岭世界长寿乡核心产区富硒丝苗米，每一粒米都经过严格筛选。礼盒设计融入客家围屋元素，传递"食米安康"的美好祝愿。', '/uploads/demo/kedumi-2.svg', '地标产品,富硒,礼盒,精选', 11
) AS t WHERE NOT EXISTS (SELECT 1 FROM golden_pomelo_knowledge WHERE product_code = 'KD002');

-- 3. 答题题目表
CREATE TABLE IF NOT EXISTS quiz_question (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    question_text     VARCHAR(256)    NOT NULL,
    question_type     VARCHAR(16)     DEFAULT 'SINGLE',
    platform          VARCHAR(16)     DEFAULT 'BOTH',
    sort_order        INT             DEFAULT 0,
    status            TINYINT         DEFAULT 1,
    create_time       TIMESTAMP       DEFAULT CURRENT_TIMESTAMP,
    update_time       TIMESTAMP       DEFAULT CURRENT_TIMESTAMP
);

-- 4. 答题选项表
CREATE TABLE IF NOT EXISTS quiz_option (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    question_id       BIGINT          NOT NULL,
    option_text       VARCHAR(256)    NOT NULL,
    option_icon       VARCHAR(32)     DEFAULT NULL,
    mapped_attrs      VARCHAR(1024)   DEFAULT NULL,
    score_weight      DECIMAL(3,2)    DEFAULT 1.00,
    sort_order        INT             DEFAULT 0,
    create_time       TIMESTAMP       DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_option_question FOREIGN KEY (question_id) REFERENCES quiz_question(id) ON DELETE CASCADE
);

-- 初始题目
INSERT INTO quiz_question (id, question_text, platform, sort_order)
SELECT 1, '你想购买什么类型的梅州特产？', 'BOTH', 1
WHERE NOT EXISTS (SELECT 1 FROM quiz_question WHERE id = 1);

INSERT INTO quiz_question (id, question_text, platform, sort_order)
SELECT 2, '你的预算大概多少？', 'BOTH', 2
WHERE NOT EXISTS (SELECT 1 FROM quiz_question WHERE id = 2);

INSERT INTO quiz_question (id, question_text, platform, sort_order)
SELECT 3, '你喜欢什么口感风味？', 'BOTH', 3
WHERE NOT EXISTS (SELECT 1 FROM quiz_question WHERE id = 3);

INSERT INTO quiz_question (id, question_text, platform, sort_order)
SELECT 4, '对品类有偏好吗？', 'BOTH', 4
WHERE NOT EXISTS (SELECT 1 FROM quiz_question WHERE id = 4);

INSERT INTO quiz_question (id, question_text, platform, sort_order)
SELECT 5, '需要什么包装？', 'BOTH', 5
WHERE NOT EXISTS (SELECT 1 FROM quiz_question WHERE id = 5);

INSERT INTO quiz_question (id, question_text, platform, sort_order)
SELECT 6, '更看重产品的哪些特质？', 'WEB', 6
WHERE NOT EXISTS (SELECT 1 FROM quiz_question WHERE id = 6);

INSERT INTO quiz_question (id, question_text, platform, sort_order)
SELECT 7, '购买数量？', 'WEB', 7
WHERE NOT EXISTS (SELECT 1 FROM quiz_question WHERE id = 7);

-- 初始选项
INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 1, '自己吃，好吃就行', '😋', '{"gift_scene_tags":"自用"}', 1.0, 1
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 1 AND option_text = '自己吃，好吃就行');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 1, '送亲朋好友', '🎁', '{"gift_scene_tags":"送礼"}', 1.0, 2
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 1 AND option_text = '送亲朋好友');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 1, '商务送礼', '💼', '{"gift_scene_tags":"商务"}', 1.0, 3
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 1 AND option_text = '商务送礼');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 1, '节日团圆', '🏮', '{"gift_scene_tags":"节日"}', 1.0, 4
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 1 AND option_text = '节日团圆');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 2, '50元以内', '💰', '{"price_range":"50以内"}', 1.0, 1
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 2 AND option_text = '50元以内');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 2, '50-100元', '💰', '{"price_range":"50-100"}', 1.0, 2
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 2 AND option_text = '50-100元');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 2, '100-200元', '💰', '{"price_range":"100-200"}', 1.0, 3
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 2 AND option_text = '100-200元');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 2, '200元以上，品质优先', '✨', '{"price_range":"200以上"}', 1.0, 4
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 2 AND option_text = '200元以上，品质优先');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 3, '甜到心里', '🍯', '{"taste_description":"纯甜"}', 1.0, 1
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 3 AND option_text = '甜到心里');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 3, '酸甜适中', '🍋', '{"taste_description":"酸甜"}', 1.0, 2
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 3 AND option_text = '酸甜适中');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 3, '清爽微甜', '💧', '{"taste_description":"清甜"}', 1.0, 3
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 3 AND option_text = '清爽微甜');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 3, '果汁超多', '🧃', '{"taste_description":"多汁"}', 1.0, 4
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 3 AND option_text = '果汁超多');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 4, '沙田柚（经典香甜）', '🍐', '{"category":"沙田柚"}', 1.0, 1
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 4 AND option_text = '沙田柚（经典香甜）');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 4, '蜜柚（多汁爽口）', '🍊', '{"category":"蜜柚"}', 1.0, 2
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 4 AND option_text = '蜜柚（多汁爽口）');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 4, '不在乎品种，好吃就行', '🤷', '{}', 0.3, 3
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 4 AND option_text = '不在乎品种，好吃就行');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 5, '散装就好', '📦', '{"specification":"散装"}', 1.0, 1
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 5 AND option_text = '散装就好');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 5, '精美礼盒', '🎀', '{"specification":"礼盒"}', 1.0, 2
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 5 AND option_text = '精美礼盒');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 5, '高档礼品装', '🏆', '{"specification":"高档礼盒"}', 1.0, 3
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 5 AND option_text = '高档礼品装');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 6, '客家地标产品', '🏔️', '{"tags":"地标产品"}', 1.0, 1
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 6 AND option_text = '客家地标产品');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 6, '有机种植', '🌿', '{"tags":"有机种植"}', 1.0, 2
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 6 AND option_text = '有机种植');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 6, '外观漂亮', '👀', '{"tags":"精选果"}', 1.0, 3
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 6 AND option_text = '外观漂亮');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 6, '文化故事', '📖', '{"tags":"文化传承"}', 1.0, 4
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 6 AND option_text = '文化故事');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 7, '尝尝鲜（1-2个）', '🛒', '{"weight_range":"单品"}', 1.0, 1
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 7 AND option_text = '尝尝鲜（1-2个）');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 7, '家庭装（一箱）', '📦', '{"weight_range":"箱装"}', 1.0, 2
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 7 AND option_text = '家庭装（一箱）');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 7, '批量采购', '🏭', '{"weight_range":"批量"}', 1.0, 3
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 7 AND option_text = '批量采购');

-- 扩展选项：茶和米品类
INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 3, '醇厚回甘', '🍵', '{"taste_description":"醇厚回甘"}', 1.0, 5
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 3 AND option_text = '醇厚回甘');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 3, '花香蜜韵', '🌸', '{"taste_description":"花香蜜韵"}', 1.0, 6
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 3 AND option_text = '花香蜜韵');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 3, '清雅兰香', '🌱', '{"taste_description":"清雅兰香"}', 1.0, 7
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 3 AND option_text = '清雅兰香');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 3, '软糯香甜', '🍚', '{"taste_description":"软糯香甜"}', 1.0, 8
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 3 AND option_text = '软糯香甜');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 4, '嘉应茶（客家单丛）', '🍵', '{"category":"嘉应茶"}', 1.0, 4
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 4 AND option_text = '嘉应茶（客家单丛）');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 4, '客都米（丝苗米）', '🍚', '{"category":"客都米"}', 1.0, 5
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 4 AND option_text = '客都米（丝苗米）');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 6, '富硒健康', '💪', '{"tags":"富硒"}', 1.0, 5
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 6 AND option_text = '富硒健康');

INSERT INTO quiz_option (question_id, option_text, option_icon, mapped_attrs, score_weight, sort_order)
SELECT 6, '高山好茶', '⛰️', '{"tags":"高山茶"}', 1.0, 6
WHERE NOT EXISTS (SELECT 1 FROM quiz_option WHERE question_id = 6 AND option_text = '高山好茶');

-- 5. 推荐记录表
CREATE TABLE IF NOT EXISTS recommend_record (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id               BIGINT          DEFAULT NULL,
    platform              VARCHAR(16)     DEFAULT 'WEB',
    quiz_answers          TEXT            DEFAULT NULL,
    recommend_product_ids TEXT            DEFAULT NULL,
    create_time           TIMESTAMP       DEFAULT CURRENT_TIMESTAMP
);

-- 6. 系统配置表
CREATE TABLE IF NOT EXISTS sys_config (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_key        VARCHAR(64)     NOT NULL,
    config_value      TEXT,
    config_desc       VARCHAR(256)    DEFAULT NULL,
    create_time       TIMESTAMP       DEFAULT CURRENT_TIMESTAMP,
    update_time       TIMESTAMP       DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO sys_config (config_key, config_value, config_desc)
SELECT 'site_name', '客都智农', '网站名称'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'site_name');

INSERT INTO sys_config (config_key, config_value, config_desc)
SELECT 'hero_title', '客都智农，梅州特色农产品智能推荐', '首页Hero标题'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'hero_title');

INSERT INTO sys_config (config_key, config_value, config_desc)
SELECT 'hero_subtitle', '金柚·嘉应茶·客都米，AI 帮你选对梅州特产', '首页Hero副标题'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'hero_subtitle');

INSERT INTO sys_config (config_key, config_value, config_desc)
SELECT 'contact_phone', '400-888-6666', '联系电话'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'contact_phone');
