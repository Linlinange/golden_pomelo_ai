<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api/request'

const route = useRoute()
const router = useRouter()
const trace = ref(null)
const loading = ref(true)
const notFound = ref(false)

onMounted(async () => {
  try {
    trace.value = await api.getTraceabilityByCode(route.params.productCode)
  } catch {
    notFound.value = true
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page trace-page">
    <button class="back-btn" @click="router.back()">← 返回</button>

    <div v-if="loading" class="skeleton-wrap">
      <div class="skeleton" style="height:32px;width:50%;margin-bottom:20px"></div>
      <div class="skeleton" style="height:100px;margin-bottom:16px"></div>
      <div class="skeleton" style="height:80px;margin-bottom:16px"></div>
      <div class="skeleton" style="height:80px;margin-bottom:16px"></div>
      <div class="skeleton" style="height:60px;width:40%"></div>
    </div>

    <div v-else-if="notFound" class="empty-state">
      <div class="empty-icon">🔍</div>
      <h2>未找到溯源信息</h2>
      <p>产品编码：{{ route.params.productCode }}</p>
      <button class="btn btn-primary" @click="router.push('/')">返回首页</button>
    </div>

    <template v-else-if="trace">
      <div class="trace-header">
        <div class="trace-title-group">
          <h1>{{ trace.productName || '农产品' }}</h1>
          <p class="trace-code">产品编码：{{ trace.productCode }}</p>
        </div>
      </div>

      <div class="trace-card">
        <div class="trace-card-title">🔍 产地溯源</div>
        <div class="trace-info">
          <div class="trace-row">
            <span class="trace-label">产地</span>
            <span class="trace-value">{{ trace.origin || '-' }}</span>
          </div>
          <div class="trace-row">
            <span class="trace-label">认证编号</span>
            <span class="trace-value">{{ trace.certificationNo || '-' }}</span>
          </div>
          <div class="trace-row">
            <span class="trace-label">检测日期</span>
            <span class="trace-value">{{ trace.inspectionDate || '-' }}</span>
          </div>
        </div>
      </div>

      <div class="trace-card">
        <div class="trace-card-title">📋 检测报告</div>
        <p class="trace-text">{{ trace.inspectionSummary || '暂无检测数据' }}</p>
      </div>

      <div class="trace-card">
        <div class="trace-card-title">🌱 种植记录</div>
        <p class="trace-text">{{ trace.cultivationLog || '暂无记录' }}</p>
      </div>

      <div class="trace-card">
        <div class="trace-card-title">🚚 物流追溯</div>
        <p class="trace-text">{{ trace.logisticsInfo || '暂无信息' }}</p>
      </div>

      <p class="trace-footer">* 开发展示用，溯源数据为模拟内容</p>
    </template>
  </div>
</template>

<style scoped>
.trace-page { padding-top: 80px; padding-bottom: 60px; max-width: 720px; margin: 0 auto; }
.back-btn {
  background: none; border: none; font-size: .9rem; color: var(--color-primary); cursor: pointer;
  padding: 0 0 20px; font-family: var(--font-body);
}

.trace-header {
  margin-bottom: 28px; border-bottom: 2px solid var(--color-primary-light); padding-bottom: 20px;
}
.trace-title-group h1 { font-size: 1.6rem; margin-bottom: 6px; }
.trace-code { font-size: .82rem; color: var(--text-hint); }

.trace-card {
  background: #fff; border: 1px solid var(--border-light); border-radius: 12px;
  padding: 20px 24px; margin-bottom: 16px; box-shadow: 0 1px 4px rgba(0,0,0,.04);
}
.trace-card-title { font-size: 1rem; font-weight: 700; margin-bottom: 14px; }

.trace-info { display: flex; flex-direction: column; gap: 10px; }
.trace-row { display: flex; align-items: baseline; font-size: .9rem; }
.trace-label { width: 100px; flex-shrink: 0; color: var(--text-hint); font-weight: 500; }
.trace-value { color: var(--text-primary); font-weight: 500; }

.trace-text { font-size: .9rem; color: var(--text-secondary); line-height: 1.7; white-space: pre-wrap; }

.trace-footer {
  margin-top: 36px; text-align: center; font-size: .75rem; color: var(--text-hint);
  border-top: 1px solid var(--border-light); padding-top: 20px;
}

.empty-state { text-align: center; padding: 80px 20px; }
.empty-icon { font-size: 3rem; margin-bottom: 16px; }
.empty-state h2 { font-size: 1.3rem; margin-bottom: 8px; }
.empty-state p { color: var(--text-hint); margin-bottom: 24px; font-size: .9rem; }

.skeleton-wrap { padding-top: 20px; }
</style>
