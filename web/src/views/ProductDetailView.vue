<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api/request'
import ProductQR from '../components/ProductQR.vue'
import ProductChat from '../components/ProductChat.vue'

const route = useRoute()
const router = useRouter()
const product = ref(null)
const traceabilityUrl = ref('')
const loading = ref(true)

onMounted(async () => {
  try {
    product.value = await api.getProduct(route.params.id)
    // 构建前端溯源页面 URL（占位页面），二维码指向该页面
    if (product.value?.productCode) {
      traceabilityUrl.value = `${window.location.origin}/traceability/${product.value.productCode}`
    }
  } catch {}
  loading.value = false
})
</script>

<template>
  <div class="page container">
    <button class="back-btn" @click="router.back()">← 返回</button>

    <div v-if="loading" class="skeleton-detail">
      <div class="skeleton" style="height:400px"></div>
      <div class="skeleton" style="height:24px;margin-top:20px"></div>
      <div class="skeleton" style="height:18px;margin-top:12px;width:60%"></div>
      <div class="skeleton" style="height:18px;margin-top:12px;width:40%"></div>
      <div class="skeleton" style="height:50px;margin-top:20px"></div>
      <div class="skeleton" style="height:80px;margin-top:16px"></div>
      <div class="skeleton" style="height:80px;margin-top:12px"></div>
      <div class="skeleton" style="height:48px;margin-top:24px;width:50%"></div>
    </div>

    <div v-else-if="product">
      <div class="detail">
        <div class="detail-left">
          <div class="detail-img">
            <img :src="product.imageUrl || '/placeholder.svg'" :alt="product.pomeloName" @error="e => e.target.src = '/placeholder.svg'" />
          </div>
          <ProductQR v-if="product.id" :product-id="product.id" :product-name="product.pomeloName" :traceability-url="traceabilityUrl" />
        </div>
        <div class="detail-info">
          <div class="tags" v-if="product.tags">
            <span class="tag" v-for="t in product.tags.split(',').filter(Boolean)" :key="t">{{ t }}</span>
          </div>
          <h1>{{ product.pomeloName }}</h1>
          <p class="brief" v-if="product.briefDesc">{{ product.briefDesc }}</p>
          <p class="origin">📍 {{ product.origin }}</p>
          <p class="price">{{ product.priceRange }}</p>

          <div class="specs">
            <div class="spec"><span class="spec-label">品类</span><span>{{ product.category }}</span></div>
            <div class="spec"><span class="spec-label">规格</span><span>{{ product.specification }}</span></div>
            <div class="spec"><span class="spec-label">重量</span><span>{{ product.weightRange }}</span></div>
            <div class="spec"><span class="spec-label">季节</span><span>{{ product.seasonInfo }}</span></div>
          </div>

          <div class="desc" v-if="product.tasteDescription">
            <h3>口感</h3>
            <p>{{ product.tasteDescription }}</p>
          </div>

          <div class="desc scene-tags" v-if="product.giftSceneTags">
            <h3>🎯 适用场景</h3>
            <div class="scene-list">
              <span class="scene-tag" v-for="s in product.giftSceneTags.split(',').filter(Boolean)" :key="s">{{ s }}</span>
            </div>
          </div>

          <div class="desc traceability" v-if="product.origin && product.productCode">
            <h3>🔍 产地溯源</h3>
            <p>本产品产自{{ product.origin }}，每一份产品都承载着客家山水的美好馈赠。扫码可查看完整溯源信息（检测报告、种植记录、物流追溯）。</p>
            <router-link :to="'/traceability/' + product.productCode" class="trace-link">查看溯源详情 →</router-link>
          </div>

          <div class="desc" v-if="product.storyContent">
            <h3>产地故事</h3>
            <p>{{ product.storyContent }}</p>
          </div>

          <button class="btn btn-accent btn-lg" @click="router.push('/quiz')">AI 智荐，找到适合你的</button>
        </div>
      </div>

      <ProductChat :product-id="product.id" :product-name="product.pomeloName" />
    </div>

    <div v-else class="empty">产品不存在或已下架
      <br /><button class="btn btn-primary btn-sm" style="margin-top:12px" @click="router.push('/products')">返回产品库</button>
    </div>
  </div>
</template>

<style scoped>
.back-btn {
  background: none; border: none; font-size: .9rem; color: var(--color-primary); cursor: pointer;
  padding: 20px 0 10px; font-family: var(--font-body);
}
.detail { display: grid; grid-template-columns: 1fr 1fr; gap: 40px; padding-bottom: 40px; }
.detail-left { display: flex; flex-direction: column; gap: 24px; }
.detail-img { border-radius: var(--radius-lg); overflow: hidden; background: var(--bg-image-placeholder); }
.detail-img img { width: 100%; display: block; }
.detail-info h1 { font-size: 1.8rem; margin-bottom: 8px; }
.origin { color: var(--text-hint); margin-bottom: 8px; }
.brief { color: var(--text-secondary); font-size: .92rem; margin-bottom: 8px; line-height: 1.5; }
.price { font-size: 1.3rem; font-weight: 700; color: var(--color-accent); margin-bottom: 20px; }
.tags { display: flex; gap: 6px; margin-bottom: 12px; flex-wrap: wrap; }

.scene-list { display: flex; gap: 8px; flex-wrap: wrap; }
.scene-tag {
  padding: 4px 14px; border-radius: 20px; background: var(--color-primary-light);
  color: var(--color-primary-dark); font-size: .82rem; font-weight: 600;
}
.traceability { background: var(--bg-page); padding: 14px 16px; border-radius: var(--radius-sm); border-left: 3px solid var(--color-primary); }
.trace-link { display: inline-block; margin-top: 8px; font-size: .85rem; color: var(--color-primary); font-weight: 600; }

.specs { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-bottom: 24px; }
.spec { padding: 10px 14px; background: var(--bg-page); border-radius: var(--radius-sm); display: flex; justify-content: space-between; font-size: .88rem; }
.spec-label { color: var(--text-hint); }

.desc { margin-bottom: 16px; }
.desc h3 { font-size: .95rem; margin-bottom: 6px; }
.desc p { font-size: .88rem; color: var(--text-secondary); line-height: 1.7; }

.skeleton-detail { padding-top: 20px; }

@media (max-width: 768px) { .detail { grid-template-columns: 1fr; gap: 24px; } }
</style>
