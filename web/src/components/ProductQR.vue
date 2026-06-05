<!--
  @deprecated 本组件的前端URL生成方式已弃用。
  请通过 traceabilityUrl prop 传入后端生成的溯源URL作为二维码内容。
  旧方式（通过 productId 拼接前端URL）仅作为向后兼容保留，将在后续版本移除。
  届时本组件将简化为纯展示组件（只接收 url prop 渲染二维码），或由后端直接返回二维码图片替代。
-->
<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { toDataURL } from 'qrcode'

const props = defineProps({
  productId: { type: Number, required: true },
  productName: { type: String, default: '' },
  size: { type: Number, default: 200 },
  /** 后端生成的溯源二维码 URL，优先级高于前端拼接的 productId URL */
  traceabilityUrl: { type: String, default: '' }
})

const qrDataUrl = ref('')
const loading = ref(true)
const error = ref(false)

const baseUrl = import.meta.env.VITE_APP_BASE_URL || window.location.origin
const isLocalhost = computed(() => {
  const url = baseUrl.toLowerCase()
  return url.includes('localhost') || url.includes('127.0.0.1')
})

/**
 * @deprecated 前端拼接URL生成二维码的方式已弃用。
 * 应优先使用后端提供的 traceabilityUrl。
 */
const qrContent = computed(() => {
  if (props.traceabilityUrl) {
    return props.traceabilityUrl
  }
  // ⚠️ 弃用路径：通过 productId 拼接前端 URL
  console.warn('[ProductQR] 使用前端拼接URL生成二维码（已弃用），请传入 traceabilityUrl')
  return `${baseUrl}/products/${props.productId}`
})

async function generateQR() {
  loading.value = true
  error.value = false
  try {
    qrDataUrl.value = await toDataURL(qrContent.value, {
      errorCorrectionLevel: 'H',
      width: props.size,
      margin: 2,
      color: { dark: '#3d3226', light: '#ffffff' }
    })
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}

function downloadQR() {
  if (!qrDataUrl.value) return
  const name = (props.productName || 'product').replace(/[^一-龥a-zA-Z0-9]/g, '_').slice(0, 30)
  const a = document.createElement('a')
  a.href = qrDataUrl.value
  a.download = `qr-${name}-${props.productId}.png`
  a.click()
}

onMounted(generateQR)
watch(() => props.productId, generateQR)
watch(() => props.traceabilityUrl, generateQR)
</script>

<template>
  <div class="product-qr">
    <div v-if="loading" class="qr-loading">
      <div class="qr-skeleton"></div>
    </div>
    <div v-else-if="isLocalhost" class="qr-warning">
      <div class="qr-warn-icon">&#9888;</div>
      <p>当前为本地开发环境</p>
      <p class="qr-warn-hint">请在 web/.env 中设置 VITE_APP_BASE_URL 为您的局域网 IP（如 http://192.168.1.x:5173），否则手机扫码无法访问。</p>
    </div>
    <div v-else-if="error" class="qr-error">
      <span>二维码生成失败</span>
    </div>
    <template v-else>
      <img :src="qrDataUrl" :width="size" :height="size" :alt="`${productName} 二维码`" class="qr-image" />
      <p class="qr-label">扫码查看溯源信息</p>
      <button class="btn btn-outline btn-sm qr-download" @click="downloadQR">下载二维码</button>
    </template>
  </div>
</template>

<style scoped>
.product-qr {
  text-align: center;
  padding: 20px;
  background: var(--bg-card);
  border-radius: var(--radius-md);
  border: 1px solid var(--border-card);
}
.qr-image {
  display: block;
  margin: 0 auto;
  border-radius: var(--radius-sm);
}
.qr-label {
  margin-top: 10px;
  font-size: .82rem;
  color: var(--text-hint);
}
.qr-download {
  margin-top: 10px;
}
.qr-loading {
  display: flex;
  justify-content: center;
}
.qr-skeleton {
  width: 200px;
  height: 200px;
  background: linear-gradient(90deg, #efe9db 25%, #f6f3ea 50%, #efe9db 75%);
  background-size: 200% 100%;
  animation: shimmer 1.5s infinite;
  border-radius: var(--radius-sm);
}
.qr-error {
  color: var(--text-hint);
  font-size: .85rem;
  padding: 24px 0;
}
.qr-warning {
  width: 200px;
  margin: 0 auto;
  padding: 16px 12px;
  background: #fff8e1;
  border: 1px solid #f0c040;
  border-radius: var(--radius-sm);
  font-size: .78rem;
  color: #8d6e00;
  text-align: center;
  line-height: 1.5;
}
.qr-warn-icon { font-size: 1.5rem; margin-bottom: 6px; }
.qr-warn-hint { font-size: .72rem; color: #a08830; margin-top: 6px; }
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
</style>
