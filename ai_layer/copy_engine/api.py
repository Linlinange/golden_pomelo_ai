"""
农情NLP文案生成引擎 — FastAPI 服务。

接口:
  POST /api/generate_copy   — 多模态输入 → 3 种风格营销文案
  GET  /api/health          — 健康检查
"""
from __future__ import annotations

import os
import uuid
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from loguru import logger
from pydantic import BaseModel, Field

from engine_config import settings
from kg_querier import KGQuerier
from model_loader import generate_text, load_model, unload_model
from prompt_builder import build_prompt, parse_styles_from_response

# ============================================================
# Schema
# ============================================================


class CopyResponse(BaseModel):
    code: int = 200
    message: str = "success"
    data: dict = Field(
        ...,
        description={
            "product_name": "识别到的产品名称",
            "source_info": {"ocr": "...", "transcription": "..."},
            "kg_tags": { ... },
            "copies": {
                "朴实乡土": "...",
                "温情故事": "...",
                "专业品质": "...",
            },
        },
    )
    request_id: str = ""


class HealthResponse(BaseModel):
    status: str = "ok"
    model_loaded: bool = False
    device: str = "cpu"
    model_name: str = ""


# ============================================================
# 全局状态
# ============================================================

request_count: int = 0

# 上传目录
UPLOAD_DIR = Path("uploads/copy_engine")
UPLOAD_DIR.mkdir(parents=True, exist_ok=True)

# ============================================================
# 核心处理逻辑
# ============================================================


async def _identify_product_from_text(
    text: str,
    kg: KGQuerier,
) -> tuple[str, dict]:
    """
    从 OCR/Whisper 文本中识别产品名称并查询 KG 标签。

    策略:
      1. 在文本中搜索已知产品名
      2. 若未匹配到，尝试用关键词搜索
      3. 兜底返回空产品名和空标签
    """
    if not text:
        return "", {}

    # 已知产品列表（与 Neo4j seed data 一致）
    known_products = [
        "梅州金柚·沙田柚",
        "嘉应茶·明前绿茶",
        "客都丝苗米",
    ]

    for pname in known_products:
        if pname in text:
            tags = await kg.get_product_kg_tags(pname)
            return pname, tags

    # 尝试关键词模糊搜索
    for keyword in ["金柚", "沙田柚", "蜜柚", "嘉应茶", "绿茶",
                    "客都米", "丝苗米", "梅州"]:
        if keyword in text:
            results = await kg.search_products_by_keyword(keyword)
            if results:
                pname = results[0]
                tags = await kg.get_product_kg_tags(pname)
                return pname, tags

    return "", {}


async def _process_image(file_bytes: bytes) -> str:
    """处理图片文件，返回 OCR 文本。"""
    try:
        from ocr_processor import extract_text_from_image
        return extract_text_from_image(file_bytes)
    except ImportError:
        logger.warning("[API] OCR 模块不可用")
        return ""
    except Exception as e:
        logger.error(f"[API] OCR 处理失败: {e}")
        return ""


async def _process_audio(file_bytes: bytes) -> str:
    """处理音频文件，返回转写文本。"""
    try:
        from audio_processor import transcribe_audio
        return transcribe_audio(file_bytes)
    except ImportError:
        logger.warning("[API] Whisper 模块不可用")
        return ""
    except Exception as e:
        logger.error(f"[API] 语音转写失败: {e}")
        return ""


async def _generate_copies(
    ocr_text: str,
    transcription: str,
    product_name: str,
    kg_tags: dict,
) -> dict[str, str]:
    """
    调用 ChatGLM 生成 3 种风格文案。

    若 LLM 不可用，返回兜底文案。
    """
    prompt = build_prompt(
        ocr_text=ocr_text,
        transcription=transcription,
        kg_tags=kg_tags,
        product_name=product_name,
    )

    try:
        raw = generate_text(prompt)
        styles = parse_styles_from_response(raw)
        logger.info(f"[API] 文案生成完成: {sum(1 for v in styles.values() if v)} 种风格")
        return styles
    except Exception as e:
        logger.error(f"[API] ChatGLM 生成失败: {e}")
        return _fallback_copies(product_name, kg_tags)


def _fallback_copies(product_name: str, kg_tags: dict) -> dict[str, str]:
    """
    当 LLM 不可用时的兜底文案模板。

    基于 KG 标签模板化填充，确保即使模型离线也能返回结构化结果。
    """
    name = product_name or kg_tags.get("category", "梅州农产品")
    origins = "、".join(kg_tags.get("origins", [])) or "梅州"
    effects = "、".join(kg_tags.get("effects", [])) or "营养丰富"
    cultures = "、".join(kg_tags.get("cultures", [])) or "客家特产"

    return {
        "朴实乡土": (
            f"【{name}】\n"
            f"产自{origins}，地道客家味。\n"
            f"祖辈传下来的种植手艺，每一颗都是自然的馈赠。\n"
            f"{effects}，老少皆宜。\n"
            f"现在下单，产地直发到家。"
        ),
        "温情故事": (
            f"《客家人的{name}情》\n"
            f"在{origins}，家家户户都离不开{name}。\n"
            f"它是{cultures}的缩影，是客家人餐桌上的日常。\n"
            f"一口下去，是记忆中的老味道。\n"
            f"送给远方的亲人，让乡味传递思念。"
        ),
        "专业品质": (
            f"【{name} · 产品档案】\n"
            f"产地：{origins}\n"
            f"核心功效：{effects}\n"
            f"文化底蕴：{cultures}\n\n"
            f"█ 地理标志产品，品质可追溯\n"
            f"█ 传统种植，现代品控\n"
            f"█ 新鲜采摘，冷链直达"
        ),
    }


async def _save_upload(file: UploadFile) -> tuple[str, bytes]:
    """保存上传文件到临时目录，返回 (保存路径, 字节数据)。"""
    ext = os.path.splitext(file.filename or "upload")[1] or ".bin"
    safe_name = f"{uuid.uuid4().hex}{ext}"
    save_path = str(UPLOAD_DIR / safe_name)

    content = await file.read()
    # 写入磁盘作为备份
    with open(save_path, "wb") as f:
        f.write(content)

    return save_path, content


# ============================================================
# FastAPI Lifespan
# ============================================================


@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info("=" * 50)
    logger.info("农情NLP文案生成引擎启动中...")
    logger.info(f"模型: {settings.chatglm_model_name}")
    logger.info(f"端口: {settings.service_port}")

    # 预加载 ChatGLM（可能较慢，异步后台加载）
    try:
        load_model()
    except Exception as e:
        logger.error(f"模型加载失败: {e}")
        logger.warning("引擎将以降级模式运行（仅兜底文案）")

    logger.info("文案生成引擎就绪")
    yield

    unload_model()
    logger.info("文案生成引擎关闭")


# ============================================================
# FastAPI 应用
# ============================================================

app = FastAPI(
    title="客都智农 - 农情NLP文案生成引擎",
    description="多模态输入（图片/语音）→ 知识图谱增强 → ChatGLM-6B LoRA → 3种营销风格文案",
    version="1.0.0",
    lifespan=lifespan,
)


# ============================================================
# API 端点
# ============================================================


@app.get("/api/health", response_model=HealthResponse)
async def health():
    """健康检查接口。"""
    from model_loader import _model, DEVICE
    return HealthResponse(
        status="ok",
        model_loaded=_model is not None,
        device=DEVICE,
        model_name=settings.chatglm_model_name,
    )


@app.post("/api/generate_copy", response_model=CopyResponse)
async def generate_copy(
    image: UploadFile = File(None, description="农情图片（包装、标签、农事记录等）"),
    audio: UploadFile = File(None, description="农户语音记录（中文普通话）"),
    product_name: str = Form("", description="产品名称（可选，用于 KG 精确匹配）"),
):
    """
    核心接口：多模态输入 → 3 种风格营销文案。

    支持传入图片（PaddleOCR 提取文字）和/或语音（Whisper 转写文本），
    结合 Neo4j 知识图谱中的产品标签，通过 ChatGLM-6B LoRA 生成文案。

    返回 3 种风格的文案：朴实乡土、温情故事、专业品质。
    """
    global request_count
    request_count += 1
    rid = f"req_{uuid.uuid4().hex[:12]}"
    logger.info(f"[{rid}] 收到文案生成请求 #{request_count}")

    if not image and not audio and not product_name:
        raise HTTPException(
            status_code=400,
            detail="至少需要提供图片、语音或产品名称中的一项",
        )

    # ── Step 1: 处理多模态输入 ──
    ocr_text = ""
    transcription = ""

    if image:
        img_path, img_bytes = await _save_upload(image)
        logger.info(f"[{rid}] 图片已保存: {img_path} ({len(img_bytes)} bytes)")
        ocr_text = await _process_image(img_bytes)

    if audio:
        aud_path, aud_bytes = await _save_upload(audio)
        logger.info(f"[{rid}] 音频已保存: {aud_path} ({len(aud_bytes)} bytes)")
        transcription = await _process_audio(aud_bytes)

    # ── Step 2: 识别产品并查询 KG 标签 ──
    combined_text = f"{ocr_text} {transcription}".strip()

    async with KGQuerier(
        uri=settings.neo4j_uri,
        user=settings.neo4j_user,
        password=settings.neo4j_password,
    ) as kg:
        if product_name:
            # 用户明确指定了产品名
            kg_tags = await kg.get_product_kg_tags(product_name)
        elif combined_text:
            product_name, kg_tags = await _identify_product_from_text(combined_text, kg)
        else:
            kg_tags = {}

    logger.info(
        f"[{rid}] 产品识别: {product_name or '未识别'}, "
        f"KG 标签: {len(kg_tags.get('effects', []))}个功效"
    )

    # ── Step 3: 生成文案 ──
    copies = await _generate_copies(ocr_text, transcription, product_name, kg_tags)

    logger.info(
        f"[{rid}] 文案生成完毕: "
        f"OCR={len(ocr_text)}字, "
        f"语音={len(transcription)}字, "
        f"产品={product_name or '未识别'}"
    )

    return CopyResponse(
        data={
            "product_name": product_name or "",
            "source_info": {
                "ocr": ocr_text,
                "transcription": transcription,
            },
            "kg_tags": {
                "effects": kg_tags.get("effects", []),
                "origins": kg_tags.get("origins", []),
                "scenes": kg_tags.get("scenes", []),
                "audiences": kg_tags.get("audiences", []),
                "cultures": kg_tags.get("cultures", []),
                "season": kg_tags.get("season", ""),
                "description": kg_tags.get("description", ""),
                "category": kg_tags.get("category", ""),
            },
            "copies": copies,
        },
        request_id=rid,
    )


# ============================================================
# 启动入口
# ============================================================

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(
        "api:app",
        host=settings.service_host,
        port=settings.service_port,
        reload=False,
        log_level="info",
    )
