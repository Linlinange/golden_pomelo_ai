"""
客都智农 — 推荐系统数据集

加载 MySQL 用户-物品交互数据，结合 Neo4j 知识图谱计算路径特征，
并加载预训练 TransE 嵌入向量。为 HybridModel 提供训练与推理数据。
"""
from __future__ import annotations

from pathlib import Path
from typing import Optional

import numpy as np
import pandas as pd
import pymysql
import torch
from loguru import logger
from sklearn.model_selection import train_test_split
from torch.utils.data import DataLoader, Dataset

from config import settings
from knowledge_graph import Neo4jClient


# ============================================================
# 1. MySQL 交互数据加载
# ============================================================

def load_interactions_from_mysql(
    db_config: Optional[dict] = None,
) -> pd.DataFrame:
    """
    从 MySQL interaction 表加载用户交互数据。

    返回 DataFrame，列: consumer_id, product_id, interaction_type,
    interaction_value, create_time。

    隐式反馈编码规则：
      VIEW=1, FAVORITE=2, CART=3, PURCHASE=4, RATING={1-5}
    最终评分 = max(interaction_value 或 类型映射值)
    """
    cfg = db_config or {
        "host": settings.mysql_host,
        "port": settings.mysql_port,
        "user": settings.mysql_user,
        "password": settings.mysql_password,
        "database": settings.mysql_db,
        "charset": "utf8mb4",
    }

    type_weights = {"VIEW": 1, "FAVORITE": 2, "CART": 3, "PURCHASE": 4}

    conn = pymysql.connect(**cfg)
    try:
        with conn.cursor(pymysql.cursors.DictCursor) as cur:
            cur.execute("""
                SELECT consumer_id, product_id, interaction_type,
                       interaction_value, scene, create_time
                FROM interaction
                ORDER BY consumer_id, create_time
            """)
            rows = cur.fetchall()

        df = pd.DataFrame(rows)
        if df.empty:
            logger.warning("interaction 表为空，返回空 DataFrame")
            return df

        # 将交互类型映射为数值评分
        df["rating"] = df.apply(
            lambda r: r["interaction_value"]
            if r["interaction_type"] == "RATING" and r["interaction_value"] is not None
            else type_weights.get(r["interaction_type"], 1),
            axis=1,
        )

        # 同一 (consumer, product) 取最高评分（正样本归一）
        df = df.groupby(["consumer_id", "product_id"], as_index=False)["rating"].max()

        logger.info(f"从 MySQL 加载 {len(df)} 条交互记录，"
                    f"涉及 {df['consumer_id'].nunique()} 用户，"
                    f"{df['product_id'].nunique()} 商品")
        return df
    finally:
        conn.close()


# ============================================================
# 2. TransE 嵌入加载
# ============================================================

def load_transe_embeddings(
    num_items: int,
    embed_dim: int = settings.kg_embed_dim,
    file_path: str = settings.transe_embed_path,
) -> np.ndarray:
    """
    加载预训练 TransE 物品嵌入。

    如果文件不存在，用正态分布随机初始化（用于 demo / 冷启动场景），
    此时会记录警告。
    """
    path = Path(file_path)
    if path.exists():
        embeddings = np.load(str(path))
        logger.info(f"加载 TransE 嵌入: {path}, shape={embeddings.shape}")
        if embeddings.shape[0] < num_items:
            # 补齐缺失物品
            pad = np.random.randn(num_items - embeddings.shape[0], embed_dim).astype(np.float32)
            embeddings = np.vstack([embeddings, pad])
        return embeddings[:num_items].astype(np.float32)

    logger.warning(f"TransE 嵌入文件不存在 ({file_path})，使用随机初始化")
    return np.random.randn(num_items, embed_dim).astype(np.float32) * 0.1


# ============================================================
# 3. KG 路径特征计算
# ============================================================

async def fetch_item_kg_attributes(
    product_ids: list[int],
    neo4j_client: Neo4jClient,
) -> dict[int, dict[str, list[str]]]:
    """
    批量从 Neo4j 查询每个产品的 KG 属性。

    返回: {product_id: {scenes:[], effects:[], audiences:[], origins:[]}}
    """
    attrs: dict = {}
    # 通过产品名称匹配（产品在 Neo4j 中按 name 存储；
    # 实际生产环境建议存 MySQL product.id 到 Neo4j 的映射）
    async with neo4j_client.session() as s:
        result = await s.run(
            """
            MATCH (p:Product)
            OPTIONAL MATCH (p)-[:FITS_SCENE]->(sc:Scene)
            OPTIONAL MATCH (p)-[:HAS_EFFECT]->(eff:Effect)
            OPTIONAL MATCH (p)-[:SUITABLE_FOR]->(aud:TargetAudience)
            OPTIONAL MATCH (p)-[:PRODUCED_IN]->(o:Origin)
            RETURN p.name AS name,
                   collect(DISTINCT sc.name) AS scenes,
                   collect(DISTINCT eff.name) AS effects,
                   collect(DISTINCT aud.name) AS audiences,
                   collect(DISTINCT o.name) AS origins
            """
        )
        async for record in result:
            attrs[record["name"]] = {
                "scenes": [s for s in record["scenes"] if s],
                "effects": [e for e in record["effects"] if e],
                "audiences": [a for a in record["audiences"] if a],
                "origins": [o for o in record["origins"] if o],
            }
    return attrs


async def compute_kg_path_features(
    interactions: pd.DataFrame,
    item_kg_attrs: dict[str, dict[str, list[str]]],
    user2idx: dict[int, int],
    item2idx: dict[int, int],
    idx2product_name: dict[int, str],
    kg_path_dim: int = settings.kg_path_dim,
) -> np.ndarray:
    """
    为每个 (user, item) 交互对计算 KG 路径特征向量。

    方法：
    1. 对每个用户，聚合其交互历史中各 KG 属性的 TF 频率作为偏好向量。
    2. 对每个物品，将其 KG 属性编码为二进制特征向量。
    3. kg_path = 用户偏好 × 物品属性（逐元素），再投影到 kg_path_dim。

    返回 shape (N, kg_path_dim) 的 numpy 数组。
    """
    # ── 构建 KG 属性词表 ──
    all_scenes: list[str] = []
    all_effects: list[str] = []
    all_audiences: list[str] = []
    all_origins: list[str] = []

    for attrs in item_kg_attrs.values():
        all_scenes.extend(attrs["scenes"])
        all_effects.extend(attrs["effects"])
        all_audiences.extend(attrs["audiences"])
        all_origins.extend(attrs["origins"])

    scene_vocab = {s: i for i, s in enumerate(sorted(set(all_scenes)))}
    effect_vocab = {e: i for i, e in enumerate(sorted(set(all_effects)))}
    audience_vocab = {a: i for i, a in enumerate(sorted(set(all_audiences)))}
    origin_vocab = {o: i for i, o in enumerate(sorted(set(all_origins)))}

    n_scenes = len(scene_vocab)
    n_effects = len(effect_vocab)
    n_audiences = len(audience_vocab)
    n_origins = len(origin_vocab)
    total_attr_dim = n_scenes + n_effects + n_audiences + n_origins
    logger.info(f"KG 属性维度: scenes={n_scenes}, effects={n_effects}, "
                f"audiences={n_audiences}, origins={n_origins}, "
                f"total={total_attr_dim}")

    # ── 物品 KG 属性矩阵 (num_items, total_attr_dim) ──
    item_attr_mat = np.zeros((len(item2idx), total_attr_dim), dtype=np.float32)
    item_name_set = set(item_kg_attrs.keys())

    for pid, idx in item2idx.items():
        pname = idx2product_name.get(pid, "")
        if pname not in item_name_set:
            continue
        attrs = item_kg_attrs[pname]
        offset = 0
        for s in attrs["scenes"]:
            if s in scene_vocab:
                item_attr_mat[idx, offset + scene_vocab[s]] = 1.0
        offset += n_scenes
        for e in attrs["effects"]:
            if e in effect_vocab:
                item_attr_mat[idx, offset + effect_vocab[e]] = 1.0
        offset += n_effects
        for a in attrs["audiences"]:
            if a in audience_vocab:
                item_attr_mat[idx, offset + audience_vocab[a]] = 1.0
        offset += n_audiences
        for o in attrs["origins"]:
            if o in origin_vocab:
                item_attr_mat[idx, offset + origin_vocab[o]] = 1.0

    # ── 用户偏好向量（交互历史中属性频次的 TF 归一化） ──
    user_pref_mat = np.zeros((len(user2idx), total_attr_dim), dtype=np.float32)
    for _, row in interactions.iterrows():
        uid = user2idx[row["consumer_id"]]
        pid = row["product_id"]
        if pid not in item2idx:
            continue
        idx = item2idx[pid]
        rating = row["rating"]
        # 用评分加权属性
        user_pref_mat[uid] += item_attr_mat[idx] * rating

    # L2 归一化（避免长尾用户噪声）
    user_norm = np.linalg.norm(user_pref_mat, axis=1, keepdims=True)
    user_norm[user_norm == 0] = 1.0
    user_pref_mat = user_pref_mat / user_norm

    # ── 为每对交互计算 kg_path ──
    N = len(interactions)
    raw_path_feats = np.zeros((N, total_attr_dim), dtype=np.float32)

    for i, (_, row) in enumerate(interactions.iterrows()):
        uid = user2idx[row["consumer_id"]]
        pid = row["product_id"]
        if pid not in item2idx:
            continue
        idx = item2idx[pid]
        # 用户偏好 × 物品属性的逐元素乘积（关注匹配的属性）
        raw_path_feats[i] = user_pref_mat[uid] * item_attr_mat[idx]

    # ── 用随机投影降维到 kg_path_dim ──
    if total_attr_dim <= kg_path_dim:
        # 直接 padding 或截断
        result = np.zeros((N, kg_path_dim), dtype=np.float32)
        result[:, :total_attr_dim] = raw_path_feats
    else:
        # 随机投影矩阵 (kg_path_dim, total_attr_dim)
        rng = np.random.RandomState(42)
        proj = rng.randn(kg_path_dim, total_attr_dim).astype(np.float32)
        proj /= np.linalg.norm(proj, axis=1, keepdims=True) + 1e-8
        result = raw_path_feats @ proj.T

    logger.info(f"KG 路径特征计算完成: shape={result.shape}")
    return result


# ============================================================
# 4. PyTorch Dataset
# ============================================================

class RecommendDataset(Dataset):
    """
    混合推荐数据集。

    每个样本包含：
      - user_id:  用户索引 (LongTensor)
      - item_id:  物品索引 (LongTensor)
      - kg_path:  KG 路径特征向量 (FloatTensor)
      - kg_embed: TransE 物品嵌入 (FloatTensor)
      - rating:   评分标签 (FloatTensor)
    """

    def __init__(
        self,
        user_ids: torch.LongTensor,
        item_ids: torch.LongTensor,
        kg_path_feats: torch.FloatTensor,
        kg_embeddings: torch.FloatTensor,
        ratings: torch.FloatTensor,
    ):
        self.user_ids = user_ids
        self.item_ids = item_ids
        self.kg_path_feats = kg_path_feats
        self.kg_embeddings = kg_embeddings
        self.ratings = ratings

    def __len__(self) -> int:
        return len(self.ratings)

    def __getitem__(self, idx: int) -> dict:
        return {
            "user_id": self.user_ids[idx],
            "item_id": self.item_ids[idx],
            "kg_path": self.kg_path_feats[idx],
            "kg_embed": self.kg_embeddings[self.item_ids[idx]],  # 按 item_idx 索引
            "rating": self.ratings[idx],
        }


# ============================================================
# 5. 工厂函数
# ============================================================

async def create_dataloaders(
    db_config: Optional[dict] = None,
    batch_size: int = settings.batch_size,
    train_ratio: float = settings.train_val_ratio,
    kg_path_dim: int = settings.kg_path_dim,
) -> tuple[DataLoader, DataLoader, dict, dict, int, int, np.ndarray]:
    """
    完整数据加载流程：
      MySQL → 交互数据 → KG 特征 → TransE 嵌入 → Dataset → DataLoader

    返回:
      train_loader, val_loader, user2idx, item2idx,
      num_users, num_items, item_transe_embeddings
    """
    # 5a. 加载交互
    interactions = load_interactions_from_mysql(db_config)
    if interactions.empty:
        raise ValueError("交互数据为空，无法训练")

    # 5b. 构建 id 映射
    unique_users = sorted(interactions["consumer_id"].unique())
    unique_items = sorted(interactions["product_id"].unique())
    user2idx = {uid: i for i, uid in enumerate(unique_users)}
    item2idx = {pid: i for i, pid in enumerate(unique_items)}
    idx2product = {i: pid for pid, i in item2idx.items()}
    num_users = len(unique_users)
    num_items = len(unique_items)
    logger.info(f"用户数={num_users}, 物品数={num_items}")

    # 5c. 获取物品名称映射（从 MySQL product 表）
    product_id_to_name: dict[int, str] = {}
    try:
        cfg = db_config or {
            "host": settings.mysql_host,
            "port": settings.mysql_port,
            "user": settings.mysql_user,
            "password": settings.mysql_password,
            "database": settings.mysql_db,
            "charset": "utf8mb4",
        }
        conn = pymysql.connect(**cfg)
        with conn.cursor() as cur:
            cur.execute("SELECT id, name FROM product WHERE id IN ({})".format(
                ",".join(str(pid) for pid in unique_items)
            ))
            for row in cur.fetchall():
                product_id_to_name[int(row[0])] = row[1]
        conn.close()
    except Exception as e:
        logger.warning(f"无法加载产品名称映射: {e}")

    # 5d. 从 Neo4j 获取物品 KG 属性
    async with Neo4jClient() as neo4j:
        item_kg_attrs = await fetch_item_kg_attributes(unique_items, neo4j)

    # 5e. 计算 KG 路径特征
    kg_path_feats = await compute_kg_path_features(
        interactions, item_kg_attrs, user2idx, item2idx,
        idx2product, kg_path_dim,
    )

    # 5f. 加载 TransE 嵌入
    item_transe = load_transe_embeddings(num_items)

    # 5g. 构建 Dataset
    user_ids = torch.LongTensor([user2idx[uid] for uid in interactions["consumer_id"]])
    item_ids = torch.LongTensor([item2idx[pid] for pid in interactions["product_id"]])
    ratings = torch.FloatTensor(interactions["rating"].values)
    kg_path_tensor = torch.FloatTensor(kg_path_feats)
    kg_embed_tensor = torch.FloatTensor(item_transe)

    # 5h. 切分训练/验证
    indices = list(range(len(ratings)))
    train_idx, val_idx = train_test_split(
        indices, train_size=train_ratio, random_state=42,
    )

    train_ds = RecommendDataset(
        user_ids[train_idx], item_ids[train_idx],
        kg_path_tensor[train_idx], kg_embed_tensor, ratings[train_idx],
    )
    val_ds = RecommendDataset(
        user_ids[val_idx], item_ids[val_idx],
        kg_path_tensor[val_idx], kg_embed_tensor, ratings[val_idx],
    )

    train_loader = DataLoader(train_ds, batch_size=batch_size, shuffle=True)
    val_loader = DataLoader(val_ds, batch_size=batch_size, shuffle=False)

    logger.info(f"DataLoader 创建完成: train={len(train_ds)}, val={len(val_ds)}")
    return train_loader, val_loader, user2idx, item2idx, num_users, num_items, item_transe
