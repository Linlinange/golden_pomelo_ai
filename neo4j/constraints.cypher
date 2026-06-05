-- ============================================================
-- 客都智农 Neo4j 知识图谱约束
-- 为农产品推荐系统定义节点唯一性约束
-- ============================================================

-- 1. Products — 农产品节点
CREATE CONSTRAINT product_name_unique IF NOT EXISTS
FOR (p:Product) REQUIRE p.name IS UNIQUE;

-- 2. Origins — 产地节点
CREATE CONSTRAINT origin_name_unique IF NOT EXISTS
FOR (o:Origin) REQUIRE o.name IS UNIQUE;

-- 3. Effects — 功效节点
CREATE CONSTRAINT effect_name_unique IF NOT EXISTS
FOR (e:Effect) REQUIRE e.name IS UNIQUE;

-- 4. TargetAudience — 适用人群节点
CREATE CONSTRAINT audience_name_unique IF NOT EXISTS
FOR (a:TargetAudience) REQUIRE a.name IS UNIQUE;

-- 5. Scene — 场景节点
CREATE CONSTRAINT scene_name_unique IF NOT EXISTS
FOR (s:Scene) REQUIRE s.name IS UNIQUE;

-- 6. CultureAttr — 文化属性节点
CREATE CONSTRAINT culture_name_unique IF NOT EXISTS
FOR (c:CultureAttr) REQUIRE c.name IS UNIQUE;

-- 7. Category — 品类节点
CREATE CONSTRAINT category_name_unique IF NOT EXISTS
FOR (cat:Category) REQUIRE cat.name IS UNIQUE;
