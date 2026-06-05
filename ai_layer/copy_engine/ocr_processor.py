"""
PaddleOCR 图片文字提取。

针对中老年农户上传的农情图片（包装盒照片、农事记录、标签等），
提取其中的中文文字特征用于后续文案生成。
"""
from __future__ import annotations

from typing import Optional
from loguru import logger

# ── 延迟导入：PaddleOCR 首次 import 较慢 ──
_ocr_instance = None


def _get_ocr():
    """懒初始化 PaddleOCR 单例。"""
    global _ocr_instance
    if _ocr_instance is None:
        try:
            from paddleocr import PaddleOCR
            # 使用 ch 模型（中文），启用表格结构识别
            _ocr_instance = PaddleOCR(
                use_angle_cls=True,
                lang="ch",
                use_gpu=False,
                show_log=False,
                use_space_before_char=False,
            )
            logger.info("[OCR] PaddleOCR 初始化完成 (CPU)")
        except ImportError:
            logger.warning("[OCR] paddleocr 未安装，OCR 功能不可用")
            return None
        except Exception as e:
            logger.error(f"[OCR] PaddleOCR 初始化失败: {e}")
            return None
    return _ocr_instance


def extract_text_from_image(image_bytes: bytes) -> str:
    """
    从图片字节数据中提取文字。

    Args:
        image_bytes: 原始图片字节数据 (PNG/JPG/JPEG)

    Returns:
        拼接后的文字内容，每行用换行分隔。
        若 OCR 不可用或无法识别，返回空字符串。
    """
    ocr = _get_ocr()
    if ocr is None:
        return ""

    import numpy as np
    import cv2

    try:
        # bytes → numpy array (CV2 BGR format)
        nparr = np.frombuffer(image_bytes, np.uint8)
        img = cv2.imdecode(nparr, cv2.IMREAD_COLOR)

        if img is None:
            logger.warning("[OCR] 图片解码失败")
            return ""

        results = ocr.ocr(img, cls=True)
        if not results or not results[0]:
            return ""

        lines: list[str] = []
        for line_group in results:
            if not line_group:
                continue
            for item in line_group:
                text = item[1][0] if len(item) > 1 else ""
                confidence = item[1][1] if len(item) > 1 else 0.0
                if text and confidence > 0.3:
                    lines.append(text.strip())

        extracted = "\n".join(lines)
        if extracted:
            logger.info(f"[OCR] 提取到 {len(lines)} 行文字: {extracted[:80]}...")
        else:
            logger.info("[OCR] 未识别到文字内容")
        return extracted

    except Exception as e:
        logger.error(f"[OCR] 图片文字提取失败: {e}")
        return ""
