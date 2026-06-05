"""
客都智农 — AI 算法层全局配置

从环境变量或 .env 文件加载所有可配置参数。
"""
from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    # ── MySQL 业务数据库 ──
    mysql_host: str = "127.0.0.1"
    mysql_port: int = 3306
    mysql_user: str = "root"
    mysql_password: str = ""
    mysql_db: str = "golden_pomelo_ai"

    # ── Neo4j 知识图谱 ──
    neo4j_uri: str = "bolt://127.0.0.1:7687"
    neo4j_user: str = "neo4j"
    neo4j_password: str = "neo4j123"

    # ── 模型超参数 ──
    embed_dim: int = 64          # 用户/物品嵌入维度（e_u / e_i）
    kg_path_dim: int = 32        # KG 路径特征维度（kg_path）
    kg_embed_dim: int = 64       # TransE 预训练嵌入维度（kg_embed）

    # MLP 结构：3 个隐藏层
    mlp_hidden: list = [256, 128, 64]
    dropout: float = 0.3

    # ── 训练参数 ──
    batch_size: int = 256
    lr: float = 0.001
    weight_decay: float = 1e-5
    num_epochs: int = 50
    train_val_ratio: float = 0.8

    # ── 文件路径 ──
    transe_embed_path: str = "data/transe_item_embeddings.npy"
    model_checkpoint: str = "data/hybrid_model.pt"
    item_kg_attrs_path: str = "data/item_kg_attrs.npy"

    class Config:
        env_file = ".env"
        extra = "ignore"


settings = Settings()
