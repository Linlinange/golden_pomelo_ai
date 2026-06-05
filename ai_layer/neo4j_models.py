"""
客都智农 — Neo4j 知识图谱 ORM 模型

定义农产品推荐系统所需的全部节点和关系类型。
基于「产品 → 产地/功效/人群/场景/文化」的多维语义网络。
"""
from __future__ import annotations

from dataclasses import dataclass, field
from typing import Optional


# ============================================================
# 节点模型
# ============================================================

@dataclass
class ProductNode:
    """农产品节点"""
    name: str
    category: str               # 主品类：金柚/嘉应茶/客都米
    sub_category: str = ""       # 子品类：沙田柚/蜜柚/绿茶/红茶/丝苗米
    description: str = ""
    price_range: str = ""        # 价格区间描述
    season: str = ""             # 上市季节
    image_url: str = ""
    tags: list[str] = field(default_factory=list)
    # 下方的图谱中存储，不持久化到节点属性
    _id: Optional[int] = None    # MySQL product.id 关联

    @property
    def label(self) -> str:
        return "Product"


@dataclass
class OriginNode:
    """产地节点"""
    name: str                    # 如"梅县区松口镇"
    region: str = ""             # 所属区域：如"梅州市梅县区"
    description: str = ""
    longitude: float = 0.0
    latitude: float = 0.0

    @property
    def label(self) -> str:
        return "Origin"


@dataclass
class EffectNode:
    """功效节点"""
    name: str                    # 如"润肺止咳"、"健脾开胃"
    description: str = ""
    category: str = ""           # 功效类别：保健/食疗/养生

    @property
    def label(self) -> str:
        return "Effect"


@dataclass
class TargetAudienceNode:
    """适用人群节点"""
    name: str                    # 如"老年人"、"上班族"、"儿童"
    description: str = ""
    min_age: int = 0
    max_age: int = 120

    @property
    def label(self) -> str:
        return "TargetAudience"


@dataclass
class SceneNode:
    """使用场景节点"""
    name: str                    # 如"送礼"、"自用"、"商务"、"节日"
    description: str = ""
    icon: str = ""               # 场景图标标识

    @property
    def label(self) -> str:
        return "Scene"


@dataclass
class CultureAttrNode:
    """文化属性节点"""
    name: str                    # 如"客家围龙屋文化"、"世界客都"
    description: str = ""
    dynasty: str = ""            # 相关历史朝代

    @property
    def label(self) -> str:
        return "CultureAttr"


@dataclass
class CategoryNode:
    """品类节点"""
    name: str                    # 如"金柚"、"嘉应茶"、"客都米"
    description: str = ""

    @property
    def label(self) -> str:
        return "Category"


# ============================================================
# 关系类型（字符串常量）
# ============================================================

REL_PRODUCED_IN = "PRODUCED_IN"         # 产品 → 产地
REL_HAS_EFFECT = "HAS_EFFECT"           # 产品 → 功效
REL_SUITABLE_FOR = "SUITABLE_FOR"       # 产品 → 适用人群
REL_FITS_SCENE = "FITS_SCENE"           # 产品 → 场景
REL_HAS_CULTURE = "HAS_CULTURE_ATTR"    # 产品 → 文化属性
REL_BELONGS_TO = "BELONGS_TO"           # 产品 → 品类
REL_PAIRS_WITH = "PAIRS_WITH"           # 产品 ↔ 产品（搭配关系）

# 关系方向映射（用于查询构建）
RELATIONSHIP_MAP = {
    REL_PRODUCED_IN: ("Product", "Origin"),
    REL_HAS_EFFECT: ("Product", "Effect"),
    REL_SUITABLE_FOR: ("Product", "TargetAudience"),
    REL_FITS_SCENE: ("Product", "Scene"),
    REL_HAS_CULTURE: ("Product", "CultureAttr"),
    REL_BELONGS_TO: ("Product", "Category"),
    REL_PAIRS_WITH: ("Product", "Product"),
}
