"""
Whisper-small 语音转文本。

针对中老年农户的语音输入（客家话口音的普通话），
使用 OpenAI Whisper small 模型进行语音识别。
"""
from __future__ import annotations

from typing import Optional
import tempfile

from loguru import logger

_whisper_model = None


def _get_whisper():
    """懒初始化 Whisper 模型单例。"""
    global _whisper_model
    if _whisper_model is None:
        try:
            import whisper
            _whisper_model = whisper.load_model("small")
            logger.info("[Whisper] small 模型加载成功")
        except ImportError:
            logger.warning("[Whisper] openai-whisper 未安装")
            return None
        except Exception as e:
            logger.error(f"[Whisper] 模型加载失败: {e}")
            return None
    return _whisper_model


def transcribe_audio(audio_bytes: bytes) -> str:
    """
    将语音音频转写为中文文本。

    Args:
        audio_bytes: 原始音频字节数据
                     (支持 WAV/MP3/M4A/OGG 等 Whisper 支持的所有格式)

    Returns:
        转写后的文本。若失败返回空字符串。
    """
    model = _get_whisper()
    if model is None:
        return ""

    try:
        # 写入临时文件供 Whisper 读取（其 API 接受文件路径）
        suffix = _detect_audio_suffix(audio_bytes)
        with tempfile.NamedTemporaryFile(suffix=suffix, delete=False) as tmp:
            tmp.write(audio_bytes)
            tmp_path = tmp.name

        result = model.transcribe(
            tmp_path,
            language="zh",
            task="transcribe",
            fp16=False,
            initial_prompt="以下是客家农户的语音记录，请转写为普通话。",
        )

        # 清理临时文件
        import os
        os.unlink(tmp_path)

        text = result.get("text", "").strip()
        if text:
            logger.info(f"[Whisper] 转写完成: {text[:80]}...")
        else:
            logger.info("[Whisper] 转写结果为空")
        return text

    except Exception as e:
        logger.error(f"[Whisper] 语音转写失败: {e}")
        return ""


def _detect_audio_suffix(data: bytes) -> str:
    """根据文件头检测音频格式，返回后缀名。"""
    if data[:4] == b"RIFF":
        return ".wav"
    if data[:3] == b"\xff\xfb" or data[:2] == b"\xff\xf3":
        return ".mp3"
    if data[:4] == b"\x66\x74\x79\x70":
        return ".m4a"
    if data[:4] == b"OggS":
        return ".ogg"
    return ".wav"
