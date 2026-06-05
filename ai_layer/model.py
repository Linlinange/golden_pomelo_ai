"""
客都智农 — 混合推荐模型

实现公式:  \hat{r}_{u,i} = MLP(e_u ⊕ e_i ⊕ kg_path ⊕ kg_embed)

- e_u:      用户嵌入 (embed_dim)
- e_i:      物品嵌入 (embed_dim)
- kg_path:  KG 路径特征 (kg_path_dim)
- kg_embed: TransE 预训练嵌入 (kg_embed_dim)
- MLP:      3 个隐藏层 → ReLU → Dropout(0.3) → Sigmoid 输出
"""
from __future__ import annotations

from pathlib import Path

import torch
import torch.nn as nn
from loguru import logger

from config import settings


class HybridModel(nn.Module):
    """
    知识图谱 + 深度协同过滤混合推荐模型。

    Architecture:

        e_u ──┐
              ├──→ Concat ──→ MLP(d1→256→128→64→1) ──→ Sigmoid ──→ \hat{r}
        e_i ──┤
              │
    kg_path ──┤
              │
    kg_embed ─┘

    输入向量的拼接顺序: [e_u | e_i | kg_path | kg_embed]
    """

    def __init__(
        self,
        num_users: int,
        num_items: int,
        embed_dim: int = settings.embed_dim,
        kg_path_dim: int = settings.kg_path_dim,
        kg_embed_dim: int = settings.kg_embed_dim,
        mlp_hidden: list[int] | None = None,
        dropout: float = settings.dropout,
    ):
        super().__init__()
        if mlp_hidden is None:
            mlp_hidden = settings.mlp_hidden

        # ── 嵌入层 ──
        self.user_embedding = nn.Embedding(num_users, embed_dim)
        self.item_embedding = nn.Embedding(num_items, embed_dim)

        # ── MLP ──
        input_dim = embed_dim * 2 + kg_path_dim + kg_embed_dim
        layers: list[nn.Module] = []
        prev = input_dim
        for hidden in mlp_hidden:
            layers.extend([
                nn.Linear(prev, hidden),
                nn.BatchNorm1d(hidden),
                nn.ReLU(),
                nn.Dropout(dropout),
            ])
            prev = hidden
        # 输出层（无激活，外接 Sigmoid）
        layers.append(nn.Linear(prev, 1))

        self.mlp = nn.Sequential(*layers)

        self._init_weights()
        logger.info(
            f"HybridModel 初始化: "
            f"num_users={num_users}, num_items={num_items}, "
            f"embed_dim={embed_dim}, kg_path_dim={kg_path_dim}, "
            f"kg_embed_dim={kg_embed_dim}, "
            f"mlp_input={input_dim}, mlp_hidden={mlp_hidden}"
        )

    def _init_weights(self):
        """Xavier 初始化嵌入层 + MLP 各层。"""
        nn.init.xavier_uniform_(self.user_embedding.weight)
        nn.init.xavier_uniform_(self.item_embedding.weight)
        for m in self.mlp:
            if isinstance(m, nn.Linear):
                nn.init.xavier_uniform_(m.weight)
                if m.bias is not None:
                    nn.init.zeros_(m.bias)

    def forward(
        self,
        user_ids: torch.LongTensor,
        item_ids: torch.LongTensor,
        kg_path: torch.FloatTensor,
        kg_embed: torch.FloatTensor,
    ) -> torch.Tensor:
        """
        Args:
            user_ids: (batch,) 用户索引
            item_ids: (batch,) 物品索引
            kg_path:  (batch, kg_path_dim)  KG 路径特征
            kg_embed: (batch, kg_embed_dim) TransE 嵌入

        Returns:
            (batch,) 预测评分，范围 [0, 1]
        """
        e_u = self.user_embedding(user_ids)       # (B, d)
        e_i = self.item_embedding(item_ids)       # (B, d)

        x = torch.cat([e_u, e_i, kg_path, kg_embed], dim=1)  # (B, 2d + p + k)
        logits = self.mlp(x)                      # (B, 1)
        return torch.sigmoid(logits).squeeze(dim=1)  # (B,)


# ============================================================
# 训练工具函数
# ============================================================

def train_epoch(
    model: HybridModel,
    loader: torch.utils.data.DataLoader,
    optimizer: torch.optim.Optimizer,
    criterion: nn.Module,
    device: torch.device,
) -> float:
    """运行一个训练 epoch，返回平均 loss。"""
    model.train()
    total_loss = 0.0
    for batch in loader:
        user_ids = batch["user_id"].to(device)
        item_ids = batch["item_id"].to(device)
        kg_path = batch["kg_path"].to(device)
        kg_embed = batch["kg_embed"].to(device)
        ratings = batch["rating"].to(device)

        preds = model(user_ids, item_ids, kg_path, kg_embed)
        loss = criterion(preds, ratings)

        optimizer.zero_grad()
        loss.backward()
        optimizer.step()

        total_loss += loss.item()
    return total_loss / len(loader)


@torch.no_grad()
def evaluate(
    model: HybridModel,
    loader: torch.utils.data.DataLoader,
    criterion: nn.Module,
    device: torch.device,
) -> tuple[float, float]:
    """验证集评估，返回 (avg_loss, rmse)。"""
    model.eval()
    total_loss = 0.0
    all_preds: list[float] = []
    all_targets: list[float] = []

    for batch in loader:
        user_ids = batch["user_id"].to(device)
        item_ids = batch["item_id"].to(device)
        kg_path = batch["kg_path"].to(device)
        kg_embed = batch["kg_embed"].to(device)
        ratings = batch["rating"].to(device)

        preds = model(user_ids, item_ids, kg_path, kg_embed)
        loss = criterion(preds, ratings)
        total_loss += loss.item()

        all_preds.extend(preds.cpu().tolist())
        all_targets.extend(ratings.cpu().tolist())

    avg_loss = total_loss / len(loader)
    rmse = (torch.tensor(all_preds) - torch.tensor(all_targets)).pow(2).mean().sqrt().item()
    return avg_loss, rmse


def save_checkpoint(model: HybridModel, path: str = settings.model_checkpoint):
    """保存模型权重。"""
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    torch.save(model.state_dict(), str(path))
    logger.info(f"模型已保存: {path}")
