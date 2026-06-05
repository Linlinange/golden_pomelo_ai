"""
客都智农 — 混合推荐 API 服务

基于知识图谱 + 深度协同过滤的 FastAPI 推荐服务。

核心接口:
  POST /api/recommend  — 个性化推荐（含冷启动降级）
  GET  /api/health     — 健康检查
"""
from __future__ import annotations

import os
from contextlib import asynccontextmanager
from typing import Any, Optional

import numpy as np
import pymysql
import torch
import torch.nn as nn
from fastapi import FastAPI, HTTPException
from loguru import logger
from pydantic import BaseModel, Field

from config import settings
from dataset import (
    compute_kg_path_features,
    fetch_item_kg_attributes,
    load_interactions_from_mysql,
    load_transe_embeddings,
)
from knowledge_graph import Neo4jClient
from model import HybridModel

# ──────────────────────────────────────────────
# 全局单例（lifespan 中初始化）
# ──────────────────────────────────────────────

DEVICE = torch.device("cuda" if torch.cuda.is_available() else "cpu")

model: Optional[HybridModel] = None
user2idx: dict[int, int] = {}
item2idx: dict[int, int] = {}
idx2item: dict[int, int] = {}
item_transe: Optional[np.ndarray] = None
item_kg_attrs: dict[str, dict[str, list[str]]] = {}
product_id_to_name: dict[int, str] = {}
product_name_to_id: dict[str, int] = {}
all_item_indices: Optional[torch.LongTensor] = None


# ============================================================
# Schema
# ============================================================

class RecommendRequest(BaseModel):
    user_id: int = Field(..., description="消费者用户 ID")
    top_k: int = Field(default=10, ge=1, le=50, description="推荐数量")


class RecommendItem(BaseModel):
    product_id: int
    score: float
    explanation_paths: list[str] = Field(
        ..., description="如 ['秋季养生场景→润肺功效→金柚实体']"
    )


class RecommendResponse(BaseModel):
    code: int = 200
    data: list[RecommendItem]
    message: str = "success"
    is_cold_start: bool = False


# ============================================================
# 冷启动：KG 多跳推理
# ============================================================

async def _cold_start_recommend(
    neo4j: Neo4jClient,
    top_k: int,
) -> list[dict[str, Any]]:
    """
    冷启动推荐：通过 KG 多跳推理返回热门场景产品。

    策略：
      1. 查询热度最高的场景（关联产品最多的 Scene）
      2. 沿 FITS_SCENE 边跳转到产品
      3. 再沿 HAS_EFFECT 边获取功效，生成解释路径

    返回 [{product_id, score, product_name, scenes, effects, origins}]
    """
    async with neo4j.session() as s:
        # Step 1: 找热门场景（按关联产品数降序）
        result = await s.run(
            """
            MATCH (s:Scene)<-[:FITS_SCENE]-(p:Product)
            WITH s, count(p) AS product_count
            ORDER BY product_count DESC
            RETURN s.name AS scene, product_count
            """
        )
        hot_scenes = [record async for record in result]

        if not hot_scenes:
            logger.warning("KG 中无场景数据，回退到 MySQL 热门商品")
            return _mysql_hot_fallback(top_k)

        # Step 2: 从热门场景出发，多跳获取产品 + 属性
        scene_names = [r["scene"] for r in hot_scenes[:5]]
        placeholders = ", ".join(f"${i}" for i in range(len(scene_names)))
        params = {str(i): name for i, name in enumerate(scene_names)}

        result = await s.run(
            f"""
            MATCH (p:Product)
            OPTIONAL MATCH (p)-[:FITS_SCENE]->(s:Scene)
            WHERE s.name IN [{placeholders}]
            OPTIONAL MATCH (p)-[:HAS_EFFECT]->(eff:Effect)
            OPTIONAL MATCH (p)-[:PRODUCED_IN]->(o:Origin)
            WITH p, collect(DISTINCT s.name) AS scenes,
                 collect(DISTINCT eff.name) AS effects,
                 collect(DISTINCT o.name) AS origins
            WHERE size(scenes) > 0
            RETURN p.name AS product_name,
                   scenes, effects, origins
            LIMIT $top_k
            """,
            **params, top_k=top_k,
        )
        records = [record async for record in result]

        if not records:
            logger.warning("KG 场景跳转无结果，回退 MySQL 热门")
            return _mysql_hot_fallback(top_k)

        # Step 3: 构建结果，映射回 MySQL product ID
        results = []
        for r in records:
            pname = r["product_name"]
            pid = product_name_to_id.get(pname)
            if pid is None:
                continue
            results.append({
                "product_id": pid,
                "score": 1.0,
                "product_name": pname,
                "scenes": r["scenes"],
                "effects": r["effects"],
                "origins": r["origins"],
            })
        return results


def _mysql_hot_fallback(top_k: int) -> list[dict[str, Any]]:
    """兜底：直接从 MySQL product 表按销量取热门商品。"""
    try:
        conn = pymysql.connect(
            host=settings.mysql_host,
            port=settings.mysql_port,
            user=settings.mysql_user,
            password=settings.mysql_password,
            database=settings.mysql_db,
            charset="utf8mb4",
        )
        with conn.cursor(pymysql.cursors.DictCursor) as cur:
            cur.execute(
                "SELECT id, name FROM product "
                "WHERE shelf_status = 1 "
                "ORDER BY sales_volume DESC, rating DESC "
                "LIMIT %s", (top_k,)
            )
            rows = cur.fetchall()
        conn.close()
        return [
            {
                "product_id": r["id"],
                "score": 1.0,
                "product_name": r["name"],
                "scenes": [],
                "effects": [],
                "origins": [],
            }
            for r in rows
        ]
    except Exception as e:
        logger.error(f"MySQL 热门回退失败: {e}")
        return []


# ============================================================
# 解释路径生成
# ============================================================

def _build_explanation_paths(
    product_name: str,
    scenes: list[str],
    effects: list[str],
    origins: list[str],
    audiences: list[str] | None = None,
) -> list[str]:
    """
    从 KG 属性组装用户可读的解释路径。

    例如:
      "秋季养生场景→润肺功效→金柚实体"
      "大埔县产地→红肉蜜柚→送礼场景"
    """
    paths: list[str] = []

    # 模式 1: 场景 → 功效 → 产品
    if scenes and effects:
        for s in scenes[:1]:
            for e in effects[:1]:
                paths.append(f"{s}场景→{e}功效→{product_name}")

    # 模式 2: 功效 → 适用人群 → 产品
    if effects and audiences:
        for e in effects[:1]:
            for a in audiences[:1]:
                paths.append(f"{e}→适合{a}→{product_name}")

    # 模式 3: 产地 → 场景 → 产品
    if origins and scenes:
        for o in origins[:1]:
            for s in scenes[:1]:
                paths.append(f"{o}产地→{s}场景→{product_name}")

    # 模式 4: 场景 → 产品（简版）
    if scenes and not paths:
        for s in scenes[:2]:
            paths.append(f"{s}场景→{product_name}")

    # 兜底
    if not paths:
        paths.append(f"热门推荐→{product_name}")

    return paths[:3]  # 最多 3 条


# ============================================================
# 模型推理：已有用户
# ============================================================

async def _model_recommend(
    user_id: int,
    top_k: int,
    neo4j: Neo4jClient,
) -> list[dict[str, Any]]:
    """
    基于混合模型的个性化推荐。

    流程：
      1. 获取用户的交互历史
      2. 构建候选物品池（全量上架商品）
      3. 为每个候选计算 kg_path 特征
      4. 批量模型推理
      5. 过滤已交互物品，取 top_k
      6. 生成解释路径
    """
    global model, user2idx, item2idx, idx2item, item_transe, all_item_indices

    # Step 1: 获取用户历史
    try:
        conn = pymysql.connect(
            host=settings.mysql_host,
            port=settings.mysql_port,
            user=settings.mysql_user,
            password=settings.mysql_password,
            database=settings.mysql_db,
            charset="utf8mb4",
        )
        with conn.cursor() as cur:
            cur.execute(
                "SELECT DISTINCT product_id FROM interaction WHERE consumer_id = %s",
                (user_id,),
            )
            interacted = {row[0] for row in cur.fetchall()}
        conn.close()
    except Exception as e:
        logger.error(f"获取用户历史失败: {e}")
        interacted = set()

    if user_id not in user2idx:
        # 用户不在训练集中 → 降级为冷启动
        logger.info(f"用户 {user_id} 不在训练集，降级为冷启动")
        return await _cold_start_recommend(neo4j, top_k)

    uid = user2idx[user_id]

    # Step 2: 候选物品（排除已交互）
    candidate_items = [
        item_id for item_id in item2idx
        if item_id not in interacted
    ]
    candidate_indices = [item2idx[pid] for pid in candidate_items]
    candidate_item_ids = [pid for pid in candidate_items]

    if not candidate_indices:
        logger.warning(f"用户 {user_id} 已交互所有物品，降级冷启动")
        return await _cold_start_recommend(neo4j, top_k)

    # Step 3: 计算候选物品的 kg_path
    # 构造一个伪交互 DataFrame 供 compute_kg_path_features 使用
    import pandas as pd
    pseudo_df = pd.DataFrame({
        "consumer_id": [user_id] * len(candidate_items),
        "product_id": candidate_items,
        "rating": [1.0] * len(candidate_items),
    })

    idx2product_name = {pid: product_id_to_name.get(pid, "") for pid in candidate_items}
    kg_path_feats = await compute_kg_path_features(
        pseudo_df, item_kg_attrs,
        {user_id: uid},  # user2idx
        {pid: item2idx[pid] for pid in candidate_items},  # item2idx
        idx2product_name,
        kg_path_dim=settings.kg_path_dim,
    )
    kg_path_tensor = torch.FloatTensor(kg_path_feats).to(DEVICE)
    item_idx_tensor = torch.LongTensor(candidate_indices).to(DEVICE)
    kg_embed_tensor = torch.FloatTensor(item_transe[candidate_indices]).to(DEVICE)

    # Step 4: 模型推理
    model.eval()
    with torch.no_grad():
        scores = (
            model(
                torch.full((len(candidate_indices),), uid, dtype=torch.long).to(DEVICE),
                item_idx_tensor,
                kg_path_tensor,
                kg_embed_tensor,
            )
            .cpu()
            .numpy()
        )

    # Step 5: 取 top_k
    top_indices = np.argsort(scores)[::-1][:top_k]
    results = []
    for i in top_indices:
        pid = candidate_item_ids[i]
        pname = product_id_to_name.get(pid, "")

        # 从 KG 获取属性（用于解释路径）
        attrs = item_kg_attrs.get(pname, {})
        scenes = attrs.get("scenes", [])
        effects = attrs.get("effects", [])
        origins = attrs.get("origins", [])
        audiences = attrs.get("audiences", [])

        results.append({
            "product_id": pid,
            "score": float(scores[i]),
            "product_name": pname,
            "scenes": scenes,
            "effects": effects,
            "origins": origins,
            "audiences": audiences,
        })

    return results


# ============================================================
# 模型初始化
# ============================================================

def _load_model():
    """加载模型权重，构建 id 映射。"""
    global model, user2idx, item2idx, idx2item
    global item_transe, all_item_indices, item_kg_attrs
    global product_id_to_name, product_name_to_id

    checkpoint = settings.model_checkpoint
    if not os.path.exists(checkpoint):
        logger.warning(f"模型权重不存在 ({checkpoint})，仅冷启动模式可用")
        return

    logger.info(f"加载模型权重: {checkpoint}")

    # 重建映射（从 MySQL 加载用户和物品列表）
    try:
        conn = pymysql.connect(
            host=settings.mysql_host,
            port=settings.mysql_port,
            user=settings.mysql_user,
            password=settings.mysql_password,
            database=settings.mysql_db,
            charset="utf8mb4",
        )
        with conn.cursor() as cur:
            cur.execute("SELECT DISTINCT consumer_id FROM interaction")
            users = sorted({row[0] for row in cur.fetchall()})
        with conn.cursor() as cur:
            cur.execute("SELECT id, name FROM product WHERE shelf_status = 1")
            products = list(cur.fetchall())
        conn.close()
    except Exception as e:
        logger.error(f"从 MySQL 加载映射失败: {e}")
        return

    user2idx = {uid: i for i, uid in enumerate(users)}
    item2idx = {pid: i for i, (pid, _) in enumerate(products)}
    idx2item = {i: pid for pid, i in item2idx.items()}
    product_id_to_name = {pid: name for pid, name in products}
    product_name_to_id = {name: pid for pid, name in products}

    num_users = len(user2idx)
    num_items = len(item2idx)

    # 加载 TransE 嵌入
    item_transe = load_transe_embeddings(num_items)
    all_item_indices = torch.arange(num_items, dtype=torch.long)

    # 初始化模型
    model = HybridModel(
        num_users=num_users,
        num_items=num_items,
    ).to(DEVICE)

    try:
        state_dict = torch.load(checkpoint, map_location=DEVICE, weights_only=True)
        model.load_state_dict(state_dict)
        logger.info("模型权重加载成功")
    except Exception as e:
        logger.warning(f"权重加载失败，使用随机初始化: {e}")

    model.eval()


async def _load_kg_attrs():
    """加载 KG 物品属性到全局缓存。"""
    global item_kg_attrs
    async with Neo4jClient() as neo4j:
        item_kg_attrs = await fetch_item_kg_attributes(
            list(item2idx.keys()), neo4j,
        )
    logger.info(f"加载了 {len(item_kg_attrs)} 个物品的 KG 属性")


# ============================================================
# FastAPI Lifespan
# ============================================================

@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info("客都智农推荐服务启动中...")
    _load_model()
    if item_kg_attrs:
        await _load_kg_attrs()
    logger.info(f"服务就绪，设备: {DEVICE}")
    yield
    logger.info("服务关闭")


app = FastAPI(
    title="客都智农 - 推荐系统 API",
    description="知识图谱 + 深度协同过滤混合推荐",
    version="1.0.0",
    lifespan=lifespan,
)


# ============================================================
# API 端点
# ============================================================

@app.get("/api/health")
async def health():
    return {
        "status": "ok",
        "device": str(DEVICE),
        "model_loaded": model is not None,
        "num_users": len(user2idx),
        "num_items": len(item2idx),
        "cold_start_only": model is None,
    }


@app.post("/api/recommend", response_model=RecommendResponse)
async def recommend(req: RecommendRequest):
    """
    核心推荐接口。

    1. 如果 user_id 为新用户 → 冷启动：KG 多跳推理。
    2. 如果已有用户且模型已加载 → 混合模型推理。
    3. 如果已有用户但模型未加载 → 热榜降级。
    """
    is_cold = req.user_id not in user2idx

    async with Neo4jClient() as neo4j:
        if is_cold:
            logger.info(f"冷启动用户 {req.user_id}，执行 KG 多跳推理")
            raw = await _cold_start_recommend(neo4j, req.top_k)
        elif model is not None:
            logger.info(f"已有用户 {req.user_id}，执行模型推理")
            raw = await _model_recommend(req.user_id, req.top_k, neo4j)
        else:
            logger.warning("模型未加载，降级为 KG 冷启动")
            raw = await _cold_start_recommend(neo4j, req.top_k)
            is_cold = True

    if not raw:
        raise HTTPException(status_code=404, detail="无推荐结果")

    items = []
    for r in raw:
        paths = _build_explanation_paths(
            r.get("product_name", ""),
            r.get("scenes", []),
            r.get("effects", []),
            r.get("origins", []),
            r.get("audiences", []),
        )
        items.append(RecommendItem(
            product_id=r["product_id"],
            score=float(r.get("score", 1.0)),
            explanation_paths=paths,
        ))

    logger.info(f"用户 {req.user_id} 推荐完成: {len(items)} 条")
    return RecommendResponse(
        data=items,
        is_cold_start=is_cold,
    )


# ============================================================
# 启动入口
# ============================================================

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(
        "main:app",
        host="0.0.0.0",
        port=5000,
        reload=True,
        log_level="info",
    )
