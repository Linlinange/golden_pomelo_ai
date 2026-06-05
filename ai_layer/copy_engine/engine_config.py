"""
农情NLP文案生成引擎 — 独立配置
"""
from __future__ import annotations

from pydantic_settings import BaseSettings


class CopyEngineSettings(BaseSettings):
    """文案引擎配置，从环境变量或 .env 加载。"""

    # ── ChatGLM 模型 ──
    chatglm_model_name: str = "THUDM/chatglm-6b-int4"
    chatglm_cache_dir: str = "models/chatglm"
    lora_weights_path: str = "models/copy_lora"

    # ── 生成参数 ──
    max_input_length: int = 1024
    max_new_tokens: int = 512
    temperature: float = 0.85
    top_p: float = 0.9
    repetition_penalty: float = 1.1

    # ── 服务端口 ──
    service_host: str = "0.0.0.0"
    service_port: int = 5001

    # ── Neo4j 知识图谱 ──
    neo4j_uri: str = "bolt://127.0.0.1:7687"
    neo4j_user: str = "neo4j"
    neo4j_password: str = "neo4j123"

    # ── 文件上传限制 ──
    max_file_size_mb: int = 10

    class Config:
        env_file = ".env"
        env_prefix = "COPY_ENGINE_"
        extra = "ignore"


settings = CopyEngineSettings()
