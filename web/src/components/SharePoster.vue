<script setup>
import { ref, nextTick } from 'vue'
import html2canvas from 'html2canvas'

const props = defineProps({
  recommendations: { type: Array, required: true }
})
const emit = defineEmits(['close'])

const posterRef = ref(null)
const generating = ref(false)
const imageUrl = ref('')

async function generate() {
  generating.value = true
  await nextTick()
  try {
    const canvas = await html2canvas(posterRef.value, {
      backgroundColor: '#f6f3ea',
      scale: 2,
      useCORS: true,
    })
    imageUrl.value = canvas.toDataURL('image/png')
  } catch (e) {
    console.error('Poster generation failed:', e)
  } finally {
    generating.value = false
  }
}

function download() {
  const a = document.createElement('a')
  a.href = imageUrl.value
  a.download = '客都智农-我的推荐.png'
  a.click()
}

generate()
</script>

<template>
  <div class="poster-overlay" @click.self="emit('close')">
    <div class="poster-modal">
      <button class="poster-close" @click="emit('close')">&times;</button>
      <h3 v-if="!imageUrl" class="poster-title">生成中...</h3>
      <h3 v-else class="poster-title">长按保存图片，分享给朋友</h3>

      <div v-if="generating && !imageUrl" class="poster-loading">
        <span class="spinner"></span> 正在生成海报...
      </div>

      <!-- Hidden render area -->
      <div ref="posterRef" class="poster-render" :style="{ position: imageUrl ? 'static' : 'absolute', left: imageUrl ? 'auto' : '-9999px', top: imageUrl ? 'auto' : '-9999px' }">
        <div class="poster-inner">
          <div class="poster-brand">
            <span class="poster-logo">🏠</span>
            <span class="poster-app">客都智农</span>
            <span class="poster-tagline">梅州特色农产品智能推荐</span>
          </div>

          <div class="poster-body">
            <div class="poster-label">🎉 我的专属推荐</div>
            <div v-for="(item, i) in recommendations.slice(0, 3)" :key="item.productId" class="poster-item">
              <div class="poster-rank" :class="'pr-' + (i + 1)">{{ i + 1 }}</div>
              <div class="poster-info">
                <div class="poster-name">{{ item.productName }}</div>
                <div class="poster-meta">{{ item.origin }} · {{ item.priceRange }}</div>
                <div class="poster-reason" v-if="item.reason">"{{ item.reason }}"</div>
              </div>
            </div>
          </div>

          <div class="poster-footer">
            <div class="poster-qr-hint">扫码体验客都智农</div>
            <div class="poster-url">梅州金柚 · 嘉应茶 · 客都米</div>
          </div>
        </div>
      </div>

      <img v-if="imageUrl" :src="imageUrl" class="poster-preview" alt="分享海报" />

      <div v-if="imageUrl" class="poster-actions">
        <button class="btn btn-accent" @click="download">📥 保存图片</button>
        <button class="btn btn-outline" @click="emit('close')">关闭</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.poster-overlay {
  position: fixed; inset: 0; z-index: 1100; background: rgba(0,0,0,.5);
  display: flex; align-items: center; justify-content: center; padding: 20px;
}
.poster-modal {
  background: #fff; border-radius: var(--radius-lg); padding: 24px;
  max-width: 420px; width: 95vw; max-height: 90vh; overflow-y: auto;
  box-shadow: 0 16px 48px rgba(0,0,0,.18); position: relative;
}
.poster-close {
  position: absolute; top: 12px; right: 16px; background: none; border: none;
  font-size: 1.5rem; cursor: pointer; color: var(--text-hint); z-index: 1;
}
.poster-title { text-align: center; font-size: 1rem; margin-bottom: 16px; color: var(--text-primary); }

.poster-loading { text-align: center; padding: 40px; color: var(--text-secondary); display: flex; align-items: center; justify-content: center; gap: 10px; }

/* Render area — 375x667 for phone poster */
.poster-render { width: 375px; }
.poster-inner {
  width: 375px; padding: 28px 24px 20px;
  background: linear-gradient(160deg, #fef9ed 0%, #f6f3ea 50%, #fef0eb 100%);
  font-family: "PingFang SC", "Microsoft YaHei", sans-serif;
}
.poster-brand { text-align: center; margin-bottom: 20px; }
.poster-logo { font-size: 2rem; }
.poster-app { display: block; font-size: 1.3rem; font-weight: 700; color: #3d3226; margin: 4px 0; }
.poster-tagline { font-size: .78rem; color: #9b8b6f; }

.poster-body { margin-bottom: 18px; }
.poster-label { font-size: .9rem; font-weight: 700; color: #e8684a; text-align: center; margin-bottom: 14px; }

.poster-item { display: flex; gap: 12px; margin-bottom: 12px; align-items: flex-start; }
.poster-rank {
  width: 28px; height: 28px; border-radius: 50%; display: flex; align-items: center;
  justify-content: center; font-size: .8rem; font-weight: 700; color: #fff; flex-shrink: 0;
}
.pr-1 { background: #e8684a; } .pr-2 { background: #d4a843; } .pr-3 { background: #b8922e; }

.poster-info { flex: 1; }
.poster-name { font-size: .95rem; font-weight: 700; color: #3d3226; margin-bottom: 2px; }
.poster-meta { font-size: .75rem; color: #9b8b6f; margin-bottom: 2px; }
.poster-reason { font-size: .78rem; color: #5a4636; font-style: italic; }

.poster-footer { text-align: center; border-top: 1px solid #e5ddcc; padding-top: 14px; }
.poster-qr-hint { font-size: .78rem; color: #9b8b6f; margin-bottom: 2px; }
.poster-url { font-size: .72rem; color: #d4a843; }

.poster-preview { width: 100%; border-radius: var(--radius-sm); margin-bottom: 16px; box-shadow: var(--shadow-md); }
.poster-actions { display: flex; gap: 10px; justify-content: center; }
</style>
