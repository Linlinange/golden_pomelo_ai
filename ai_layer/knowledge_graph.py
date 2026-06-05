"""
客都智农 — 知识图谱操作层

提供 Neo4j 图数据库的 CRUD、语义查询、以及示例数据写入。
基于官方 neo4j Python 驱动。
"""
from __future__ import annotations

import os
from typing import Any, Optional

from dotenv import load_dotenv
from neo4j import AsyncGraphDatabase, AsyncSession, Record
from loguru import logger

from neo4j_models import (
    ProductNode, OriginNode, EffectNode,
    TargetAudienceNode, SceneNode, CultureAttrNode, CategoryNode,
    REL_PRODUCED_IN, REL_HAS_EFFECT, REL_SUITABLE_FOR,
    REL_FITS_SCENE, REL_HAS_CULTURE, REL_BELONGS_TO, REL_PAIRS_WITH,
)

load_dotenv()

# ============================================================
# 连接管理
# ============================================================

NEO4J_URI = os.getenv("NEO4J_URI", "bolt://127.0.0.1:7687")
NEO4J_USER = os.getenv("NEO4J_USER", "neo4j")
NEO4J_PASSWORD = os.getenv("NEO4J_PASSWORD", "neo4j123")


class Neo4jClient:
    """异步 Neo4j 客户端，封装常用图谱操作。"""

    def __init__(self, uri: str = NEO4J_URI,
                 user: str = NEO4J_USER,
                 password: str = NEO4J_PASSWORD):
        self._driver = AsyncGraphDatabase.driver(uri, auth=(user, password))

    async def close(self):
        await self._driver.close()

    async def __aenter__(self):
        return self

    async def __aexit__(self, *args):
        await self.close()

    def session(self) -> AsyncSession:
        return self._driver.session()

    # ============================================================
    # 节点写入
    # ============================================================

    async def merge_product(self, product: ProductNode) -> None:
        """合并（创建或更新）一个产品节点。"""
        async with self.session() as s:
            await s.run(
                """
                MERGE (p:Product {name: $name})
                SET p += {
                    category: $category,
                    sub_category: $sub_category,
                    description: $description,
                    price_range: $price_range,
                    season: $season,
                    image_url: $image_url,
                    tags: $tags
                }
                """,
                name=product.name,
                category=product.category,
                sub_category=product.sub_category,
                description=product.description,
                price_range=product.price_range,
                season=product.season,
                image_url=product.image_url,
                tags=product.tags,
            )

    async def merge_node(self, label: str, name: str,
                         extra: dict[str, Any] | None = None) -> None:
        """通用合并节点。"""
        props = {k: v for k, v in (extra or {}).items() if v}
        async with self.session() as s:
            await s.run(
                f"MERGE (n:{label} {{name: $name}}) SET n += $props",
                name=name,
                props=props,
            )

    # ============================================================
    # 关系写入
    # ============================================================

    async def create_relationship(
        self,
        from_label: str,
        from_name: str,
        rel_type: str,
        to_label: str,
        to_name: str,
        props: dict[str, Any] | None = None,
    ) -> None:
        """在两个节点之间创建/合并关系。"""
        props_str = ""
        if props:
            set_clause = "SET r += $props"
            props_str = set_clause
        else:
            props = {}

        cypher = f"""
        MATCH (a:{from_label} {{name: $from_name}})
        MATCH (b:{to_label} {{name: $to_name}})
        MERGE (a)-[r:{rel_type}]->(b)
        {props_str}
        """
        async with self.session() as s:
            await s.run(cypher, from_name=from_name,
                        to_name=to_name, props=props)

    # ============================================================
    # 语义查询
    # ============================================================

    async def find_products_by_scene(self, scene: str) -> list[Record]:
        """通过使用场景查找关联产品（含场景、功效、人群信息）。"""
        async with self.session() as s:
            result = await s.run(
                """
                MATCH (p:Product)-[:FITS_SCENE]->(s:Scene {name: $scene})
                OPTIONAL MATCH (p)-[:HAS_EFFECT]->(e:Effect)
                OPTIONAL MATCH (p)-[:SUITABLE_FOR]->(a:TargetAudience)
                OPTIONAL MATCH (p)-[:PRODUCED_IN]->(o:Origin)
                RETURN p.name AS product,
                       p.category AS category,
                       p.price_range AS price,
                       p.season AS season,
                       collect(DISTINCT e.name) AS effects,
                       collect(DISTINCT a.name) AS audiences,
                       collect(DISTINCT o.name) AS origins
                """,
                scene=scene,
            )
            return [record async for record in result]

    async def find_products_by_effect(self, effect: str) -> list[Record]:
        """通过功效查找产品。"""
        async with self.session() as s:
            result = await s.run(
                """
                MATCH (p:Product)-[:HAS_EFFECT]->(e:Effect {name: $effect})
                OPTIONAL MATCH (p)-[:FITS_SCENE]->(s:Scene)
                OPTIONAL MATCH (p)-[:SUITABLE_FOR]->(a:TargetAudience)
                RETURN p.name AS product,
                       p.category AS category,
                       collect(DISTINCT s.name) AS scenes,
                       collect(DISTINCT a.name) AS audiences
                """,
                effect=effect,
            )
            return [record async for record in result]

    async def recommend_by_preferences(
        self,
        scenes: list[str] | None = None,
        audiences: list[str] | None = None,
        effects: list[str] | None = None,
        limit: int = 10,
    ) -> list[Record]:
        """
        多条件语义推荐：根据场景+人群+功效联合筛选产品。
        返回按匹配度排序的产品列表。
        """
        clauses = []
        params: dict[str, Any] = {"limit": limit}

        if scenes:
            clauses.append(
                "MATCH (p)-[:FITS_SCENE]->(s:Scene) "
                "WHERE s.name IN $scenes"
            )
            params["scenes"] = scenes
        if audiences:
            clauses.append(
                "MATCH (p)-[:SUITABLE_FOR]->(a:TargetAudience) "
                "WHERE a.name IN $audiences"
            )
            params["audiences"] = audiences
        if effects:
            clauses.append(
                "MATCH (p)-[:HAS_EFFECT]->(e:Effect) "
                "WHERE e.name IN $effects"
            )
            params["effects"] = effects

        match_clause = "\n".join(clauses)

        cypher = f"""
        MATCH (p:Product)
        {match_clause}
        OPTIONAL MATCH (p)-[:PRODUCED_IN]->(o:Origin)
        OPTIONAL MATCH (p)-[:HAS_EFFECT]->(eff:Effect)
        OPTIONAL MATCH (p)-[:FITS_SCENE]->(sc:Scene)
        OPTIONAL MATCH (p)-[:SUITABLE_FOR]->(au:TargetAudience)
        RETURN p.name AS product,
               p.category AS category,
               p.description AS description,
               p.season AS season,
               collect(DISTINCT o.name) AS origins,
               collect(DISTINCT eff.name) AS effects,
               collect(DISTINCT sc.name) AS scenes,
               collect(DISTINCT au.name) AS audiences
        ORDER BY size(collect(DISTINCT eff.name)) + size(collect(DISTINCT sc.name)) DESC
        LIMIT $limit
        """
        async with self.session() as s:
            result = await s.run(cypher, **params)
            return [record async for record in result]

    async def find_paired_products(self, product_name: str) -> list[Record]:
        """查找与指定产品有搭配关系的其他产品及搭配原因。"""
        async with self.session() as s:
            result = await s.run(
                """
                MATCH (p:Product {name: $name})-[r:PAIRS_WITH]->(paired:Product)
                RETURN paired.name AS paired_product,
                       paired.category AS category,
                       r.reason AS reason,
                       r.description AS description
                """,
                name=product_name,
            )
            return [record async for record in result]

    async def get_full_product_graph(self, product_name: str) -> dict:
        """
        获取某个产品的完整知识图谱（所有关联节点和关系）。
        返回结构化 JSON，供前端知识图谱可视化。
        """
        async with self.session() as s:
            result = await s.run(
                """
                MATCH (p:Product {name: $name})
                OPTIONAL MATCH (p)-[r]->(n)
                RETURN p, collect({rel: type(r), node: n}) AS connections
                """,
                name=product_name,
            )
            record = await result.single()
            if not record:
                return {"product": None, "relations": []}

            product = record["p"]
            relations = []
            for conn in record["connections"]:
                relations.append({
                    "relation": conn["rel"],
                    "target_label": list(conn["node"].labels)[0],
                    "target_name": conn["node"]["name"],
                })
            return {
                "product": {
                    "name": product["name"],
                    "category": product.get("category"),
                    "description": product.get("description"),
                },
                "relations": relations,
            }


# ============================================================
# 示例数据写入函数
# ============================================================

async def seed_example_data(client: Neo4jClient):
    """
    写入「梅州金柚」及其关联节点和关系的完整示例数据。
    """
    logger.info("开始写入 Neo4j 示例数据...")

    # ── 品类 ──
    categories = [
        CategoryNode(name="金柚", description="梅州特产柚子，包括沙田柚和蜜柚"),
        CategoryNode(name="嘉应茶", description="梅州客家传统茶叶"),
        CategoryNode(name="客都米", description="梅州富硒大米"),
    ]
    for c in categories:
        await client.merge_node("Category", c.name, {
            "description": c.description,
        })

    # ── 产地 ──
    origins = [
        OriginNode(name="梅县区松口镇", region="梅州市梅县区",
                   description="梅州沙田柚核心产区，百年种植历史"),
        OriginNode(name="大埔县", region="梅州市大埔县",
                   description="中国蜜柚之乡"),
        OriginNode(name="丰顺县", region="梅州市丰顺县",
                   description="高山茶产区"),
        OriginNode(name="兴宁市", region="梅州市兴宁市",
                   description="广东省重要的优质稻生产基地"),
    ]
    for o in origins:
        await client.merge_node("Origin", o.name, {
            "region": o.region,
            "description": o.description,
        })

    # ── 功效 ──
    effects = [
        EffectNode(name="润肺止咳", category="保健"),
        EffectNode(name="健脾开胃", category="食疗"),
        EffectNode(name="富含维C", category="营养"),
        EffectNode(name="清热降火", category="保健"),
        EffectNode(name="消食解腻", category="食疗"),
        EffectNode(name="抗氧化", category="营养"),
        EffectNode(name="补气养胃", category="养生"),
        EffectNode(name="富硒营养", category="营养"),
    ]
    for e in effects:
        await client.merge_node("Effect", e.name, {
            "description": e.description,
            "category": e.category,
        })

    # ── 适用人群 ──
    audiences = [
        TargetAudienceNode(name="老年人", description="注重养生保健的老年群体"),
        TargetAudienceNode(name="上班族", description="关注健康饮食的职场人群"),
        TargetAudienceNode(name="送礼需求者", description="需要送礼的用户"),
        TargetAudienceNode(name="家庭用户", description="注重家庭日常饮食"),
        TargetAudienceNode(name="茶饮爱好者", description="喜欢品茶的人群"),
    ]
    for a in audiences:
        await client.merge_node("TargetAudience", a.name)

    # ── 场景 ──
    scenes = [
        SceneNode(name="送礼", description="节日、探亲、商务送礼场景"),
        SceneNode(name="自用", description="家庭日常消费"),
        SceneNode(name="商务", description="商务伴手礼、企业采购"),
        SceneNode(name="节日", description="中秋、春节等传统节日"),
        SceneNode(name="养生", description="日常食疗养生"),
    ]
    for s in scenes:
        await client.merge_node("Scene", s.name)

    # ── 文化属性 ──
    cultures = [
        CultureAttrNode(name="世界客都", description="梅州是世界客家人聚集地"),
        CultureAttrNode(name="围龙屋文化",
                        description="客家传统建筑文化，\"圆中方正\"的空间哲学"),
        CultureAttrNode(name="千年嘉应",
                        description="梅州古称嘉应州，茶文化源远流长"),
    ]
    for c in cultures:
        await client.merge_node("CultureAttr", c.name)

    # ── 核心产品：梅州金柚 ──
    jin_you = ProductNode(
        name="梅州金柚·沙田柚",
        category="金柚",
        sub_category="沙田柚",
        description="梅州沙田柚果形端正、皮薄肉厚、纯甜不腻，是国家地理标志产品",
        price_range="45-198",
        season="11月至次年3月",
        tags=["地标产品", "纯甜", "经典"],
    )
    await client.merge_product(jin_you)

    # 金柚 → 产地
    await client.create_relationship(
        "Product", jin_you.name, REL_PRODUCED_IN, "Origin", "梅县区松口镇",
    )
    # 金柚 → 功效
    for effect_name in ["润肺止咳", "富含维C", "清热降火"]:
        await client.create_relationship(
            "Product", jin_you.name, REL_HAS_EFFECT, "Effect", effect_name,
        )
    # 金柚 → 适用人群
    for audience in ["老年人", "送礼需求者", "家庭用户"]:
        await client.create_relationship(
            "Product", jin_you.name, REL_SUITABLE_FOR,
            "TargetAudience", audience,
        )
    # 金柚 → 场景
    for scene in ["送礼", "自用", "节日"]:
        await client.create_relationship(
            "Product", jin_you.name, REL_FITS_SCENE, "Scene", scene,
        )
    # 金柚 → 文化
    await client.create_relationship(
        "Product", jin_you.name, REL_HAS_CULTURE, "CultureAttr", "世界客都",
    )
    await client.create_relationship(
        "Product", jin_you.name, REL_HAS_CULTURE,
        "CultureAttr", "围龙屋文化",
    )
    # 金柚 → 品类
    await client.create_relationship(
        "Product", jin_you.name, REL_BELONGS_TO, "Category", "金柚",
    )

    # ── 产品：嘉应茶 ──
    jia_ying_cha = ProductNode(
        name="嘉应茶·明前绿茶",
        category="嘉应茶",
        sub_category="绿茶",
        description="清明前一芽一叶采摘，高山云雾滋养，清香回甘",
        price_range="98-158",
        season="3月至5月",
        tags=["明前茶", "高山茶", "客家工艺"],
    )
    await client.merge_product(jia_ying_cha)

    await client.create_relationship(
        "Product", jia_ying_cha.name, REL_PRODUCED_IN, "Origin", "丰顺县",
    )
    for effect_name in ["消食解腻", "抗氧化", "清热降火"]:
        await client.create_relationship(
            "Product", jia_ying_cha.name, REL_HAS_EFFECT, "Effect", effect_name,
        )
    for audience in ["上班族", "茶饮爱好者", "送礼需求者"]:
        await client.create_relationship(
            "Product", jia_ying_cha.name, REL_SUITABLE_FOR,
            "TargetAudience", audience,
        )
    for scene in ["送礼", "自用", "商务"]:
        await client.create_relationship(
            "Product", jia_ying_cha.name, REL_FITS_SCENE, "Scene", scene,
        )
    await client.create_relationship(
        "Product", jia_ying_cha.name, REL_HAS_CULTURE,
        "CultureAttr", "千年嘉应",
    )
    await client.create_relationship(
        "Product", jia_ying_cha.name, REL_BELONGS_TO, "Category", "嘉应茶",
    )

    # ── 产品：客都米 ──
    ke_du_mi = ProductNode(
        name="客都丝苗米",
        category="客都米",
        sub_category="丝苗米",
        description="梅州富硒丝苗米，米粒细长、饭香四溢",
        price_range="38-55",
        season="全年",
        tags=["富硒", "地理标志", "健康主食"],
    )
    await client.merge_product(ke_du_mi)

    await client.create_relationship(
        "Product", ke_du_mi.name, REL_PRODUCED_IN, "Origin", "兴宁市",
    )
    for effect_name in ["补气养胃", "富硒营养"]:
        await client.create_relationship(
            "Product", ke_du_mi.name, REL_HAS_EFFECT, "Effect", effect_name,
        )
    for audience in ["家庭用户", "老年人"]:
        await client.create_relationship(
            "Product", ke_du_mi.name, REL_SUITABLE_FOR,
            "TargetAudience", audience,
        )
    for scene in ["自用", "养生"]:
        await client.create_relationship(
            "Product", ke_du_mi.name, REL_FITS_SCENE, "Scene", scene,
        )
    await client.create_relationship(
        "Product", ke_du_mi.name, REL_BELONGS_TO, "Category", "客都米",
    )

    # ── 产品搭配关系 ──
    # 金柚 + 嘉应茶（送礼组合）
    await client.create_relationship(
        "Product", jin_you.name, REL_PAIRS_WITH, "Product", jia_ying_cha.name,
        props={
            "reason": "客家经典送礼组合",
            "description": "金柚+嘉应茶，客家两大特产齐聚，送礼寓意\"甜甜蜜蜜、回味悠长\"",
        },
    )
    # 金柚 + 客都米（养生组合）
    await client.create_relationship(
        "Product", jin_you.name, REL_PAIRS_WITH, "Product", ke_du_mi.name,
        props={
            "reason": "日常养生搭档",
            "description": "金柚富含维C，客都米富硒营养，一日三餐+水果的黄金搭配",
        },
    )

    logger.info("示例数据写入完成！")


# ============================================================
# CLI 入口：写入示例数据
# ============================================================

if __name__ == "__main__":
    import asyncio

    async def main():
        async with Neo4jClient() as client:
            await seed_example_data(client)
        print("✅ Neo4j 示例知识图谱已写入，共写入 3 个产品、17 个关联节点、27+ 条关系。")

    asyncio.run(main())
