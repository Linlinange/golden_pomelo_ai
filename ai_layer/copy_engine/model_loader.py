"""
ChatGLM-6B Int4 量化加载 + LoRA 微调权重合并推理。

支持:
  - 4-bit NF4 量化加载 (BitsAndBytesConfig)
  - PEFT LoRA (rank=8, alpha=16) 权重挂载
  - 生成时可控参数 (temperature, top_p, repetition_penalty)
"""
from __future__ import annotations

from pathlib import Path
from typing import Optional

import torch
from loguru import logger
from transformers import (
    AutoModel,
    AutoTokenizer,
    BitsAndBytesConfig,
    GenerationConfig,
)
from peft import PeftModel

from engine_config import settings

# ============================================================
# 全局单例
# ============================================================

_model: Optional[AutoModel] = None
_tokenizer: Optional[AutoTokenizer] = None

DEVICE = "cuda" if torch.cuda.is_available() else "cpu"
DTYPE = torch.float16 if DEVICE == "cuda" else torch.float32


def _build_quant_config() -> BitsAndBytesConfig:
    """构建 4-bit NF4 双重量化配置。"""
    return BitsAndBytesConfig(
        load_in_4bit=True,
        bnb_4bit_quant_type="nf4",
        bnb_4bit_use_double_quant=True,
        bnb_4bit_compute_dtype=DTYPE,
    )


def load_model() -> tuple[AutoTokenizer, AutoModel]:
    """
    加载 ChatGLM-6B Int4 量化模型 + LoRA 权重。

    1. 用 BitsAndBytesConfig 以 4-bit NF4 加载基座模型
    2. 挂载 PEFT LoRA adapter (rank=8, alpha=16)
    3. 合并权重并切换为评估模式

    模型全局缓存，重复调用返回同一实例。
    """
    global _model, _tokenizer
    if _model is not None and _tokenizer is not None:
        return _tokenizer, _model

    model_name = settings.chatglm_model_name
    cache_dir = settings.chatglm_cache_dir
    lora_path = settings.lora_weights_path

    logger.info(f"[文案引擎] 加载 ChatGLM 模型: {model_name}")
    logger.info(f"[文案引擎] 设备: {DEVICE}, dtype: {DTYPE}")

    # ── 加载 tokenizer ──
    _tokenizer = AutoTokenizer.from_pretrained(
        model_name,
        cache_dir=cache_dir,
        trust_remote_code=True,
        encoding="utf-8",
    )

    # ── 4-bit 量化加载基座模型 ──
    try:
        quant_config = _build_quant_config()
        _model = AutoModel.from_pretrained(
            model_name,
            cache_dir=cache_dir,
            trust_remote_code=True,
            quantization_config=quant_config,
            device_map="auto" if DEVICE == "cuda" else None,
            torch_dtype=DTYPE,
            low_cpu_mem_usage=True,
        )
        logger.info("[文案引擎] 基座模型 4-bit 量化加载成功")
    except Exception as e:
        logger.warning(f"[文案引擎] 量化加载失败，回退 CPU fp32: {e}")
        _model = AutoModel.from_pretrained(
            model_name,
            cache_dir=cache_dir,
            trust_remote_code=True,
            device_map=None,
            torch_dtype=torch.float32,
            low_cpu_mem_usage=True,
        )
        _model = _model.float()
        logger.info("[文案引擎] 基座模型 CPU fp32 加载成功")

    # ── 挂载 LoRA 微调权重 ──
    if Path(lora_path).exists():
        try:
            _model = PeftModel.from_pretrained(_model, lora_path)
            _model = _model.merge_and_unload()
            logger.info(f"[文案引擎] LoRA 权重加载成功: {lora_path}")
        except Exception as e:
            logger.warning(f"[文案引擎] LoRA 加载失败，仅使用基座模型: {e}")
    else:
        logger.info(f"[文案引擎] LoRA 权重路径不存在 ({lora_path})，仅使用基座模型")

    _model.eval()
    logger.info("[文案引擎] 模型就绪")
    return _tokenizer, _model


def unload_model():
    """释放模型显存。"""
    global _model, _tokenizer
    _model = None
    _tokenizer = None
    if DEVICE == "cuda":
        torch.cuda.empty_cache()
    logger.info("[文案引擎] 模型已释放")


@torch.inference_mode()
def generate_text(
    prompt: str,
    tokenizer: Optional[AutoTokenizer] = None,
    model: Optional[AutoModel] = None,
    max_new_tokens: int = 0,
    temperature: float = 0.0,
    top_p: float = 0.0,
    repetition_penalty: float = 0.0,
) -> str:
    """
    统一的文本生成接口。

    Args:
        prompt: 输入 prompt
        tokenizer/model: 若为 None 则使用全局单例
        max_new_tokens: 最大生成长度，0 用 settings 默认
        temperature: 采样温度，0 用 settings 默认

    Returns:
        生成的文本（已移除输入 prompt 前缀）
    """
    if tokenizer is None or model is None:
        tokenizer, model = load_model()

    max_new_tokens = max_new_tokens or settings.max_new_tokens
    temperature = temperature or settings.temperature
    top_p = top_p or settings.top_p
    repetition_penalty = repetition_penalty or settings.repetition_penalty

    inputs = tokenizer(prompt, return_tensors="pt", truncation=True,
                       max_length=settings.max_input_length)
    input_ids = inputs["input_ids"].to(model.device)

    gen_config = GenerationConfig(
        max_new_tokens=max_new_tokens,
        temperature=temperature,
        top_p=top_p,
        repetition_penalty=repetition_penalty,
        do_sample=temperature > 0,
        pad_token_id=tokenizer.pad_token_id or tokenizer.eos_token_id,
        eos_token_id=tokenizer.eos_token_id,
    )

    outputs = model.generate(
        input_ids=input_ids,
        generation_config=gen_config,
    )

    # 解码并移除输入部分
    generated = outputs[0][input_ids.shape[1]:]
    result = tokenizer.decode(generated, skip_special_tokens=True)
    return result.strip()
