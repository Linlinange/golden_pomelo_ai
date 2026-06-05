<template>
  <view class="scene-page">
    <!-- 顶部搜索栏 -->
    <view class="search-bar">
      <view class="search-box">
        <text class="search-icon">🔍</text>
        <input
          class="search-input"
          v-model="searchKeyword"
          placeholder="搜索金柚、嘉应茶、客都米..."
          placeholder-class="search-placeholder"
          @confirm="handleSearch"
          confirm-type="search"
        />
        <text v-if="searchKeyword" class="search-clear" @tap="clearSearch">✕</text>
      </view>
    </view>

    <!-- 语音搜索入口 -->
    <view class="voice-search-btn" @tap="startVoiceSearch">
      <text>🎤 语音搜索</text>
    </view>

    <!-- 场景分类（横向滚动） -->
    <view class="scene-section">
      <text class="section-title">📂 选择场景</text>
      <scroll-view
        class="scene-scroll"
        scroll-x
        enhanced
        show-scrollbar="false"
      >
        <view
          v-for="scene in sceneList"
          :key="scene.id"
          class="scene-card"
          :class="{ active: activeScene === scene.id }"
          @tap="selectScene(scene.id)"
        >
          <text class="scene-emoji">{{ scene.emoji }}</text>
          <text class="scene-name">{{ scene.name }}</text>
        </view>
      </scroll-view>
    </view>

    <!-- 当前场景标题 -->
    <view v-if="activeScene" class="active-scene-header">
      <text class="active-scene-title">
        {{ getActiveSceneName }}
      </text>
      <text v-if="resultInfo" class="active-scene-status">
        {{ resultInfo.fromCache ? '（缓存）' : '' }}
      </text>
    </view>

    <!-- 加载状态 -->
    <view v-if="isLoading" class="loading-area">
      <view class="loading-spinner" />
      <text class="loading-text">AI 智能推荐中...</text>
    </view>

    <!-- 空状态 -->
    <view v-if="!isLoading && products.length === 0 && activeScene" class="empty-state">
      <text class="empty-icon">📭</text>
      <text class="empty-text">该场景暂无推荐商品</text>
    </view>

    <!-- 产品瀑布流 -->
    <view v-if="products.length > 0" class="product-grid">
      <view
        v-for="product in products"
        :key="product.productId"
        class="product-card"
        @tap="goDetail(product.productId)"
      >
        <!-- 产品图片 -->
        <image
          class="product-image"
          :src="product.imageUrl || '/static/images/default_product.png'"
          mode="aspectFill"
          lazy-load
        />

        <!-- 产品信息 -->
        <view class="product-info">
          <text class="product-name">{{ product.productName }}</text>
          <text class="product-brief">{{ product.briefDesc }}</text>

          <view class="product-meta">
            <text class="product-origin">📍 {{ product.origin }}</text>
            <text class="product-price">{{ product.priceRange }}</text>
          </view>

          <!-- 标签 -->
          <view v-if="product.tags" class="product-tags">
            <text
              v-for="tag in parseTags(product.tags).slice(0, 3)"
              :key="tag"
              class="product-tag"
            >
              {{ tag }}
            </text>
          </view>

          <!-- AI 推荐理由 -->
          <view v-if="product.reason" class="ai-reason">
            <text class="ai-label">🤖 AI 推荐理由</text>
            <text class="ai-text">{{ product.reason }}</text>
          </view>

          <!-- 功效与文化标签 -->
          <view v-if="product.effects && product.effects.length" class="effect-tags">
            <text
              v-for="effect in product.effects.slice(0, 2)"
              :key="effect"
              class="effect-tag"
            >
              {{ effect }}
            </text>
            <text
              v-for="culture in product.cultures.slice(0, 1)"
              :key="culture"
              class="culture-tag"
            >
              {{ culture }}
            </text>
          </view>

          <!-- 加入购物车 -->
          <button class="cart-btn" @tap.stop="addToCart(product)">
            🛒 加入购物车
          </button>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { sceneRecommend } from '@/api/request'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

// ============================================================
// 数据
// ============================================================

const searchKeyword = ref('')
const activeScene = ref('')
const products = ref([])
const isLoading = ref(false)
const resultInfo = ref(null)

/** 8 大场景 */
const sceneList = [
  { id: 'autumn_health', name: '秋季养生', emoji: '🍂' },
  { id: 'gift', name: '走亲访友', emoji: '🎁' },
  { id: 'business', name: '商务送礼', emoji: '💼' },
  { id: 'festival', name: '节日团圆', emoji: '🏮' },
  { id: 'family', name: '家庭自用', emoji: '🏠' },
  { id: 'health_care', name: '养生保健', emoji: '💚' },
  { id: 'taste', name: '尝鲜体验', emoji: '😋' },
  { id: 'hakka_culture', name: '客家文化', emoji: '🏔️' },
]

const getActiveSceneName = computed(() => {
  const scene = sceneList.find((s) => s.id === activeScene.value)
  return scene ? scene.emoji + ' ' + scene.name : ''
})

// ============================================================
// 场景选择
// ============================================================

async function selectScene(sceneId) {
  if (isLoading.value) return

  activeScene.value = sceneId
  isLoading.value = true
  products.value = []
  resultInfo.value = null

  try {
    const data = await sceneRecommend(sceneId)
    products.value = data.products || []
    resultInfo.value = { fromCache: data.fromCache || false }

    if (products.value.length === 0) {
      uni.showToast({ title: '该场景暂无推荐', icon: 'none' })
    }
  } catch (err) {
    uni.showToast({ title: err.message || '推荐失败', icon: 'none' })
  } finally {
    isLoading.value = false
  }
}

// ============================================================
// 搜索
// ============================================================

function handleSearch() {
  if (!searchKeyword.value.trim()) return
  // 匹配场景名称
  const matched = sceneList.find(
    (s) => s.name.includes(searchKeyword.value) || searchKeyword.value.includes(s.name),
  )
  if (matched) {
    selectScene(matched.id)
  } else {
    uni.showToast({ title: '未找到匹配场景，请重试', icon: 'none' })
  }
}

function clearSearch() {
  searchKeyword.value = ''
}

// ============================================================
// 语音搜索
// ============================================================

function startVoiceSearch() {
  uni.authorize({
    scope: 'scope.record',
    success() {
      const recorder = uni.getRecorderManager()
      recorder.start({ format: 'mp3' })

      uni.showToast({ title: '请说出场景名称', icon: 'none', duration: 3000 })

      setTimeout(() => {
        recorder.stop()
      }, 3000)

      recorder.onStop(() => {
        // 语音识别需要服务端支持，此处简化为弹出选择
        uni.showActionSheet({
          itemList: sceneList.map((s) => s.emoji + ' ' + s.name),
          success(res) {
            const scene = sceneList[res.tapIndex]
            if (scene) selectScene(scene.id)
          },
        })
      })
    },
    fail() {
      uni.showModal({
        title: '提示',
        content: '请在设置中允许使用麦克风',
        showCancel: false,
      })
    },
  })
}

// ============================================================
// 工具
// ============================================================

function parseTags(tags) {
  if (!tags) return []
  return tags.split(',').map((t) => t.trim()).filter(Boolean)
}

// ============================================================
// 跳转
// ============================================================

function goDetail(productId) {
  uni.navigateTo({ url: '/pages/detail/detail?id=' + productId })
}

function addToCart(product) {
  if (!userStore.isLoggedIn) {
    uni.showModal({
      title: '提示',
      content: '请先登录后再加入购物车',
      success(res) {
        if (res.confirm) {
          uni.navigateTo({ url: '/pages/login/login' })
        }
      },
    })
    return
  }

  userStore.addToCart({
    id: product.productId,
    name: product.productName,
    price: parseFloat(product.priceRange) || 0,
    imageUrl: product.imageUrl,
    quantity: 1,
  })
}
</script>

<style scoped>
/* ============================================================
   适老化设计：大字体（20px ≈ 40rpx）、高对比度、大触控区域
   ============================================================ */

.scene-page {
  min-height: 100vh;
  background: #f6f3ea;
  padding-bottom: 120rpx;
}

/* ---- 搜索栏 ---- */
.search-bar {
  position: sticky;
  top: 0;
  z-index: 10;
  padding: 24rpx 32rpx;
  background: linear-gradient(135deg, #d4a843 0%, #e8c56d 100%);
}
.search-box {
  display: flex;
  align-items: center;
  height: 88rpx;
  padding: 0 28rpx;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 44rpx;
}
.search-icon {
  font-size: 32rpx;
  margin-right: 16rpx;
}
.search-input {
  flex: 1;
  height: 100%;
  font-size: 32rpx;
  color: #3d3226;
}
.search-placeholder {
  color: #9b8b6f;
  font-size: 32rpx;
}
.search-clear {
  width: 44rpx;
  height: 44rpx;
  border-radius: 50%;
  background: #e5ddcc;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24rpx;
  color: #ffffff;
}

/* ---- 语音搜索入口 ---- */
.voice-search-btn {
  margin: 0 32rpx;
  padding: 24rpx;
  background: #fef9ed;
  border: 4rpx solid #d4a843;
  border-radius: 20rpx;
  text-align: center;
  font-size: 32rpx;
  font-weight: 700;
  color: #d4a843;
}
.voice-search-btn:active {
  background: #d4a843;
  color: #ffffff;
}

/* ---- 场景分类 ---- */
.scene-section {
  padding: 32rpx 0 24rpx;
}
.section-title {
  display: block;
  padding: 0 32rpx 20rpx;
  font-size: 34rpx;
  font-weight: 700;
  color: #3d3226;
}
.scene-scroll {
  white-space: nowrap;
  padding: 0 24rpx;
}
.scene-card {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 200rpx;
  height: 180rpx;
  margin: 0 12rpx;
  background: #ffffff;
  border: 4rpx solid #e5ddcc;
  border-radius: 24rpx;
  transition: all 0.2s;
}
.scene-card.active {
  background: linear-gradient(135deg, #d4a843, #e8c56d);
  border-color: #d4a843;
  box-shadow: 0 8rpx 32rpx rgba(212, 168, 67, 0.35);
}
.scene-card:active {
  transform: scale(0.95);
}
.scene-emoji {
  font-size: 56rpx;
  margin-bottom: 12rpx;
}
.scene-name {
  font-size: 26rpx;
  font-weight: 600;
  color: #3d3226;
}
.scene-card.active .scene-name {
  color: #ffffff;
}

/* ---- 当前场景标题 ---- */
.active-scene-header {
  display: flex;
  align-items: baseline;
  padding: 16rpx 32rpx 8rpx;
}
.active-scene-title {
  font-size: 36rpx;
  font-weight: 800;
  color: #3d3226;
}
.active-scene-status {
  font-size: 24rpx;
  color: #9b8b6f;
  margin-left: 12rpx;
}

/* ---- 加载状态 ---- */
.loading-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 120rpx 40rpx;
}
.loading-spinner {
  width: 80rpx;
  height: 80rpx;
  border: 8rpx solid #e5ddcc;
  border-top-color: #d4a843;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin-bottom: 24rpx;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
.loading-text {
  font-size: 32rpx;
  font-weight: 600;
  color: #3d3226;
}

/* ---- 空状态 ---- */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 160rpx 40rpx;
}
.empty-icon {
  font-size: 96rpx;
  margin-bottom: 24rpx;
}
.empty-text {
  font-size: 32rpx;
  color: #9b8b6f;
}

/* ---- 产品瀑布流 ---- */
.product-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24rpx;
  padding: 16rpx 24rpx 32rpx;
}

/* ---- 产品卡片 ---- */
.product-card {
  background: #ffffff;
  border-radius: 24rpx;
  overflow: hidden;
  box-shadow: 0 4rpx 20rpx rgba(0, 0, 0, 0.06);
  transition: transform 0.2s;
}
.product-card:active {
  transform: scale(0.97);
}
.product-image {
  width: 100%;
  height: 320rpx;
  display: block;
  background: #f0ebe0;
}
.product-info {
  padding: 24rpx;
}
.product-name {
  display: block;
  font-size: 30rpx;
  font-weight: 700;
  color: #3d3226;
  margin-bottom: 8rpx;
  /* 最多两行 */
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.product-brief {
  display: block;
  font-size: 24rpx;
  color: #5a4636;
  margin-bottom: 12rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.product-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12rpx;
}
.product-origin {
  font-size: 22rpx;
  color: #9b8b6f;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.product-price {
  font-size: 28rpx;
  font-weight: 700;
  color: #e8684a;
}

/* ---- 产品标签 ---- */
.product-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-bottom: 12rpx;
}
.product-tag {
  padding: 4rpx 16rpx;
  font-size: 20rpx;
  background: #fef9ed;
  border: 2rpx solid #e5ddcc;
  border-radius: 20rpx;
  color: #5a4636;
}

/* ---- AI 推荐理由 ---- */
.ai-reason {
  padding: 16rpx;
  background: #fef9ed;
  border-left: 6rpx solid #d4a843;
  border-radius: 8rpx;
  margin-bottom: 12rpx;
}
.ai-label {
  display: block;
  font-size: 22rpx;
  font-weight: 600;
  color: #d4a843;
  margin-bottom: 6rpx;
}
.ai-text {
  display: block;
  font-size: 22rpx;
  line-height: 1.6;
  color: #5a4636;
}

/* ---- 功效/文化标签 ---- */
.effect-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-bottom: 16rpx;
}
.effect-tag {
  padding: 4rpx 16rpx;
  font-size: 20rpx;
  background: #e8f5ec;
  border: 2rpx solid #a8cfb0;
  border-radius: 20rpx;
  color: #2d6a3a;
}
.culture-tag {
  padding: 4rpx 16rpx;
  font-size: 20rpx;
  background: #ede8f5;
  border: 2rpx solid #c8b8d8;
  border-radius: 20rpx;
  color: #5a3a7a;
}

/* ---- 加入购物车 ---- */
.cart-btn {
  width: 100%;
  height: 72rpx;
  background: linear-gradient(135deg, #d4a843, #e8c56d);
  color: #ffffff;
  font-size: 28rpx;
  font-weight: 600;
  border-radius: 36rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
.cart-btn:active {
  opacity: 0.85;
}
</style>
