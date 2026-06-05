"""
Few-shot + Chain-of-Thought Prompt 模板。

将 OCR/Whisper 提取的非结构化文本与 Neo4j 知识图谱标签结合，
组装成结构化 prompt，引导 ChatGLM 生成 3 种风格的营销文案。
"""
from __future__ import annotations

from typing import Optional

# ============================================================
# 3 种营销风格定义
# ============================================================

STYLES = {
    "朴实乡土": {
        "description": "地道客家话口吻，平实温暖，突出农人匠心与土地情怀",
        "keywords": "农家、手工、祖辈传承、土生土长、实在",
    },
    "温情故事": {
        "description": "叙事风格，以小故事切入，情感细腻，引发共鸣",
        "keywords": "故事、记忆、情怀、一家人、老味道",
    },
    "专业品质": {
        "description": "权威数据驱动，突出地理标志、营养指标、科学种植",
        "keywords": "地理标志、富含、检测认证、科学种植、营养",
    },
}

# ============================================================
# 系统角色定义
# ============================================================

SYSTEM_PROMPT = """你是一位「客都智农」—— 梅州客家农产品 AI 营销文案专家。

你深谙客家文化，熟悉梅州金柚、嘉应茶、客都米等农产品的产地背景、
功效价值、文化底蕴。你能根据零散的农情信息（图片上的文字、农户的语音记录），
结合专业知识，生成接地气、有温度、有卖点的营销文案。

【核心原则】
1. 真实可信：基于提供的产品信息，不虚构产地和功效
2. 客家特色：融入客家文化元素（围龙屋、世界客都、千年嘉应等）
3. 通俗易懂：用简单直白的语言，中老年农户和城市消费者都能理解
4. 对象意识：文案面向两大群体——城市消费者（强调品质）和回乡青年（强调乡情）"""

# ============================================================
# Few-shot 示例
# ============================================================

FEW_SHOT_EXAMPLES = """
==============================
【参考示例】
==============================

产品：梅州金柚·沙田柚
产地：梅县区松口镇
功效：润肺止咳、富含维C、清热降火
场景：送礼、自用、节日
文化：世界客都

风格1 - 朴实乡土：
「松口镇的沙田柚，老树结的果，皮薄肉厚，一口下去纯甜不酸。
客家祖辈传下来的手艺，不打蜡、不催熟，树上自然熟。
现在下单，产地直发，每一颗都是老农亲手摘的。

一颗金柚，一份客家真心。」

风格2 - 温情故事：
「记得小时候，每到冬天，阿婆总会从灶台底下拿出一个沙田柚，
用柴刀小心地切开，分给我们几兄妹。
那清甜的香味，从嘴里甜到心里。

如今在异乡打拼，最想念的还是那一口梅州柚。
这不是普通的水果，是客家人走再远也忘不了的家乡味。」

风格3 - 专业品质：
「梅州金柚·沙田柚——国家地理标志产品。
产自北纬24°黄金柚带·梅县区松口镇。

✓ 果形端正，皮薄肉厚，可食率高达55%
✓ 纯甜不腻，含糖量12-15%，富含天然果酸
✓ 维C含量是普通柚子的1.5倍，清热润肺
✓ 11月至次年3月新鲜上市，现摘现发

世界客都出品，品质有保证。」
"""

# ============================================================
# CoT 推理引导
# ============================================================

COT_STEPS = """
【推理步骤】
请严格按以下步骤思考并生成：

第一步 - 信息分析：
  分析 OCR 或语音中提取的农情信息，提取核心关键词：
  - 提到了什么农产品？
  - 提到了什么产地、品质特征？
  - 用户关心的是价格、口感，还是功效？

第二步 - 知识融合：
  将以上信息与知识图谱中的结构化数据结合：
  - 产地：{origins_text}
  - 功效：{effects_text}
  - 适用场景：{scenes_text}
  - 文化标签：{cultures_text}
  找出最有亮点的2-3个卖点。

第三步 - 风格化生成：
  分别用以下三种风格撰写营销文案。每种风格150字以内。

{styles_section}
"""

# ============================================================
# Prompt 组装器
# ============================================================


def build_prompt(
    ocr_text: str = "",
    transcription: str = "",
    kg_tags: Optional[dict] = None,
    product_name: str = "",
) -> str:
    """
    组装完整的 Few-shot + CoT 推理 prompt。

    Args:
        ocr_text: 从图片提取的文本（如有）
        transcription: 语音识别的文本（如有）
        kg_tags: Neo4j 查询到的产品 KG 标签
        product_name: 产品名称（如有）

    Returns:
        完整的 prompt 字符串，可直接输入 ChatGLM
    """
    if kg_tags is None:
        kg_tags = {}

    # ── 信息源汇总 ──
    source_parts = []
    if ocr_text:
        source_parts.append(f"【图片文字提取】\n{ocr_text.strip()}")
    if transcription:
        source_parts.append(f"【语音转写内容】\n{transcription.strip()}")
    if product_name:
        source_parts.append(f"【产品名称】{product_name}")
    if not source_parts:
        source_parts.append("【信息来源】用户直接请求文案生成（无图片或语音输入）")

    source_block = "\n\n".join(source_parts)

    # ── KG 标签格式化 ──
    effects_text = "、".join(kg_tags.get("effects", [])) or "（暂无数据）"
    origins_text = "、".join(kg_tags.get("origins", [])) or "（暂无数据）"
    scenes_text = "、".join(kg_tags.get("scenes", [])) or "（暂无数据）"
    cultures_text = "、".join(kg_tags.get("cultures", [])) or "（暂无数据）"
    season_text = kg_tags.get("season", "") or "（暂无数据）"
    description_text = kg_tags.get("description", "") or "（暂无数据）"
    category_text = kg_tags.get("category", "") or "（暂未分类）"

    # ── 风格说明 ──
    style_lines = []
    for i, (style_name, style_info) in enumerate(STYLES.items(), 1):
        style_lines.append(
            f"风格{i} - {style_name}（{style_info['description']}）:\n"
            f"  关键词：{style_info['keywords']}"
        )
    styles_section = "\n\n".join(style_lines)

    # ── 组装完整 prompt ──
    prompt = f"""{SYSTEM_PROMPT}

==============================
【输入信息】
==============================

{source_block}

==============================
【知识图谱 - {category_text}{f' · {product_name}' if product_name else ''}】
==============================

【产地】{origins_text}
【功效】{effects_text}
【适用场景】{scenes_text}
【文化底蕴】{cultures_text}
【上市季节】{season_text}
【产品描述】{description_text}

==============================
【任务要求】
==============================

{FEW_SHOT_EXAMPLES}

以上是参考示例。现在请根据本次提供的信息生成文案。

{COT_STEPS.format(
    origins_text=origins_text,
    effects_text=effects_text,
    scenes_text=scenes_text,
    cultures_text=cultures_text,
    styles_section=styles_section,
)}

==============================
【本次待生成的文案】
==============================

风格1 - 朴实乡土：
"""
    return prompt


def parse_styles_from_response(raw_response: str) -> dict[str, str]:
    """
    从模型回复中解析出 3 种风格的文案。

    Args:
        raw_response: 模型输出的完整文本

    Returns:
        {"朴实乡土": "...", "温情故事": "...", "专业品质": "..."}
        解析失败的风格会填充默认提示。
    """
    styles = {name: "" for name in STYLES}

    current_style = None
    current_lines: list[str] = []

    for line in raw_response.split("\n"):
        stripped = line.strip()

        # 检测风格标题行
        matched_style = None
        for style_name in STYLES:
            if stripped.startswith(f"风格") and style_name in stripped:
                matched_style = style_name
                break

        if matched_style:
            # 保存上一风格内容
            if current_style and current_lines:
                styles[current_style] = "\n".join(current_lines).strip()
            current_style = matched_style
            current_lines = []
        elif current_style:
            current_lines.append(stripped)

    # 保存最后一个风格
    if current_style and current_lines:
        styles[current_style] = "\n".join(current_lines).strip()

    # 对未解析到的风格填充提示
    for name in styles:
        if not styles[name]:
            styles[name] = f"（{name}风格文案生成中，请重试）"

    return styles
