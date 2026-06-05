"""
Neo4j 知识图谱标签查询。

从知识图谱中查询指定农产品的 KG 属性标签（功效、产地、场景、文化等），
为 prompt 组装提供结构化的领域知识。
"""
from __future__ import annotations

from typing import Optional

from loguru import logger
from neo4j import AsyncGraphDatabase


class KGQuerier:
    """知识图谱查询器，封装农产品实体及其关联属性的查询。"""

    def __init__(
        self,
        uri: str = "bolt://127.0.0.1:7687",
        user: str = "neo4j",
        password: str = "neo4j123",
    ):
        self._uri = uri
        self._user = user
        self._password = password
        self._driver = None

    async def _connect(self):
        if self._driver is None:
            self._driver = AsyncGraphDatabase.driver(
                self._uri, auth=(self._user, self._password)
            )

    async def close(self):
        if self._driver:
            await self._driver.close()
            self._driver = None

    async def __aenter__(self):
        await self._connect()
        return self

    async def __aexit__(self, *args):
        await self.close()

    async def get_product_kg_tags(self, product_name: str) -> dict:
        """
        获取指定产品在知识图谱中的完整标签信息。

        Args:
            product_name: 产品名称（如"梅州金柚·沙田柚"）

        Returns:
            {
                "effects": ["润肺止咳", "富含维C", ...],       # 功效
                "origins": ["梅县区松口镇", ...],               # 产地
                "scenes": ["送礼", "自用", ...],                # 使用场景
                "audiences": ["老年人", ...],                   # 适用人群
                "cultures": ["世界客都", "围龙屋文化", ...],     # 文化属性
                "category": "金柚",                             # 品类
                "description": "...",                           # 产品描述
                "season": "11月至次年3月",                      # 季节
                "tags": ["地标产品", "纯甜", ...],              # 标签
                "paired_products": ["嘉应茶·明前绿茶", ...],     # 搭配产品
            }
            若查询失败或无结果，返回仅含空列表的字典。
        """
        await self._connect()
        base_attrs = {
            "effects": [],
            "origins": [],
            "scenes": [],
            "audiences": [],
            "cultures": [],
            "description": "",
            "season": "",
            "tags": [],
            "category": "",
            "paired_products": [],
        }

        try:
            async with self._driver.session() as s:
                result = await s.run(
                    """
                    MATCH (p:Product {name: $name})
                    OPTIONAL MATCH (p)-[:HAS_EFFECT]->(eff:Effect)
                    OPTIONAL MATCH (p)-[:PRODUCED_IN]->(o:Origin)
                    OPTIONAL MATCH (p)-[:FITS_SCENE]->(sc:Scene)
                    OPTIONAL MATCH (p)-[:SUITABLE_FOR]->(aud:TargetAudience)
                    OPTIONAL MATCH (p)-[:HAS_CULTURE_ATTR]->(cul:CultureAttr)
                    OPTIONAL MATCH (p)-[:BELONGS_TO]->(cat:Category)
                    OPTIONAL MATCH (p)-[r:PAIRS_WITH]->(paired:Product)
                    RETURN p.description AS description,
                           p.season AS season,
                           p.tags AS tags,
                           p.category AS category,
                           collect(DISTINCT eff.name) AS effects,
                           collect(DISTINCT o.name) AS origins,
                           collect(DISTINCT sc.name) AS scenes,
                           collect(DISTINCT aud.name) AS audiences,
                           collect(DISTINCT cul.name) AS cultures,
                           collect(DISTINCT paired.name) AS paired_products
                    """
                    ,
                    name=product_name,
                )
                record = await result.single()
                if record:
                    base_attrs["description"] = record.get("description") or ""
                    base_attrs["season"] = record.get("season") or ""
                    base_attrs["tags"] = [t for t in (record.get("tags") or []) if t]
                    base_attrs["category"] = record.get("category") or ""
                    base_attrs["effects"] = [e for e in (record.get("effects") or []) if e]
                    base_attrs["origins"] = [o for o in (record.get("origins") or []) if o]
                    base_attrs["scenes"] = [s for s in (record.get("scenes") or []) if s]
                    base_attrs["audiences"] = [a for a in (record.get("audiences") or []) if a]
                    base_attrs["cultures"] = [c for c in (record.get("cultures") or []) if c]
                    base_attrs["paired_products"] = [
                        p for p in (record.get("paired_products") or []) if p
                    ]

                    logger.info(
                        f"[KG] 查询产品「{product_name}」: "
                        f"{len(base_attrs['effects'])}个功效, "
                        f"{len(base_attrs['origins'])}个产地, "
                        f"{len(base_attrs['scenes'])}个场景, "
                        f"{len(base_attrs['cultures'])}个文化标签"
                    )
                else:
                    logger.warning(f"[KG] 未找到产品「{product_name}」的图谱数据")

        except Exception as e:
            logger.error(f"[KG] 查询失败: {e}")

        return base_attrs

    async def search_products_by_keyword(self, keyword: str) -> list[str]:
        """
        按关键词模糊搜索产品名称。

        用于当用户未指定产品名称时，从 OCR/Whisper 文本中
        提取关键词后进行辅助匹配。
        """
        await self._connect()
        try:
            async with self._driver.session() as s:
                result = await s.run(
                    """
                    MATCH (p:Product)
                    WHERE p.name CONTAINS $keyword
                       OR p.category CONTAINS $keyword
                       OR any(tag IN p.tags WHERE tag CONTAINS $keyword)
                    RETURN p.name AS name
                    LIMIT 5
                    """,
                    keyword=keyword,
                )
                return [r["name"] async for r in result]
        except Exception as e:
            logger.error(f"[KG] 关键词搜索失败: {e}")
            return []

    def format_tags_for_prompt(self, tags: dict) -> str:
        """
        将 KG 标签字典格式化为 prompt 中的结构化文本块。

        Args:
            tags: get_product_kg_tags() 返回的字典

        Returns:
            "【产地】梅县区松口镇
             【功效】润肺止咳、富含维C、清热降火
             【适用场景】送礼、自用、节日
             【适用人群】老年人、送礼需求者、家庭用户
             【文化底蕴】世界客都、围龙屋文化
             【上市季节】11月至次年3月
             【产品描述】梅州沙田柚果形端正、皮薄肉厚..."
        """
        sections = []

        mapping = {
            "origins": ("产地", "、"),
            "effects": ("功效", "、"),
            "scenes": ("适用场景", "、"),
            "audiences": ("适用人群", "、"),
            "cultures": ("文化底蕴", "、"),
            "tags": ("产品标签", "、"),
        }

        for key, (label, joiner) in mapping.items():
            values = tags.get(key, [])
            if values:
                sections.append(f"【{label}】{joiner.join(values)}")

        if tags.get("season"):
            sections.append(f"【上市季节】{tags['season']}")
        if tags.get("description"):
            sections.append(f"【产品描述】{tags['description']}")
        if tags.get("category"):
            sections.append(f"【品类】{tags['category']}")
        if tags.get("paired_products"):
            sections.append(f"【搭配推荐】{'、'.join(tags['paired_products'])}")

        return "\n".join(sections)
