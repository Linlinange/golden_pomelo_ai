<template>
  <view class="farmer-page">
    <!-- 顶部标题 -->
    <view class="page-header">
      <text class="page-title">📸 农情发布</text>
      <text class="page-desc">拍照或录音，AI 自动生成营销文案</text>
    </view>

    <!-- 操作按钮区 -->
    <view class="action-area">
      <!-- 拍照上传 -->
      <view class="action-btn photo-btn" @tap="takePhoto">
        <text class="action-icon">📷</text>
        <text class="action-label">拍照上传</text>
        <text class="action-hint">拍摄产品包装或农事记录</text>
      </view>

      <!-- 语音录制 -->
      <view
        class="action-btn record-btn"
        :class="{ recording: isRecording }"
        @touchstart="startRecord"
        @touchend="stopRecord"
        @touchcancel="cancelRecord"
      >
        <text class="action-icon">{{ isRecording ? '🔴' : '🎤' }}</text>
        <text class="action-label">{{ isRecording ? '正在录音...' : '按住说话' }}</text>
        <text class="action-hint">{{ isRecording ? '松手结束' : '说出农产品信息' }}</text>
      </view>
    </view>

    <!-- 预览区 -->
    <view v-if="previewImage" class="preview-area">
      <image class="preview-image" :src="previewImage" mode="aspectFill" />
      <view class="preview-remove" @tap="removeImage">✕</view>
    </view>

    <view v-if="audioDuration > 0 && !previewImage" class="preview-area audio-preview">
      <text class="audio-icon">🎵</text>
      <text class="audio-text">录音 {{ audioDuration }} 秒</text>
      <view class="preview-remove" @tap="removeAudio">✕</view>
    </view>

    <!-- 产品名称输入 -->
    <view v-if="previewImage || audioDuration > 0" class="input-area">
      <text class="input-label">产品名称（可选）</text>
      <input
        class="product-input"
        v-model="productName"
        placeholder="如：梅州金柚、沙田柚..."
        placeholder-class="input-placeholder"
        maxlength="50"
      />
    </view>

    <!-- 提交按钮 -->
    <view v-if="previewImage || audioDuration > 0" class="submit-area">
      <button
        class="submit-btn"
        :disabled="isSubmitting"
        :loading="isSubmitting"
        @tap="submitUpload"
      >
        {{ isSubmitting ? 'AI 生成中...' : '🚀 AI 生成文案' }}
      </button>
    </view>

    <!-- 加载状态 -->
    <view v-if="isSubmitting" class="loading-area">
      <view class="loading-spinner" />
      <text class="loading-text">AI 正在分析素材并生成文案...</text>
      <text class="loading-hint">请耐心等待，大约需要 10-20 秒</text>
    </view>

    <!-- 结果展示：AI 生成文案 -->
    <view v-if="result" class="result-area">
      <view class="result-header">
        <text class="result-title">✨ AI 营销文案</text>
        <text class="result-product" v-if="result.productName">
          产品：{{ result.productName }}
        </text>
      </view>

      <!-- 风格1：朴实乡土 -->
      <view class="copy-card card-rustic">
        <view class="copy-card-header">
          <text class="copy-style-icon">🌾</text>
          <text class="copy-style-name">朴实乡土</text>
        </view>
        <text class="copy-content">{{ result.copies.rustic }}</text>
        <button class="copy-btn" @tap="copyText(result.copies.rustic, '朴实乡土')">
          📋 复制文案
        </button>
      </view>

      <!-- 风格2：温情故事 -->
      <view class="copy-card card-story">
        <view class="copy-card-header">
          <text class="copy-style-icon">💛</text>
          <text class="copy-style-name">温情故事</text>
        </view>
        <text class="copy-content">{{ result.copies.warmStory }}</text>
        <button class="copy-btn" @tap="copyText(result.copies.warmStory, '温情故事')">
          📋 复制文案
        </button>
      </view>

      <!-- 风格3：专业品质 -->
      <view class="copy-card card-pro">
        <view class="copy-card-header">
          <text class="copy-style-icon">📊</text>
          <text class="copy-style-name">专业品质</text>
        </view>
        <text class="copy-content">{{ result.copies.professional }}</text>
        <button class="copy-btn" @tap="copyText(result.copies.professional, '专业品质')">
          📋 复制文案
        </button>
      </view>

      <!-- 知识图谱标签 -->
      <view v-if="result.kgEffects && result.kgEffects.length" class="kg-tags">
        <text class="kg-title">🏷️ 产品标签</text>
        <view class="kg-tag-list">
          <text v-for="effect in result.kgEffects" :key="effect" class="kg-tag">
            {{ effect }}
          </text>
          <text v-for="origin in result.kgOrigins" :key="origin" class="kg-tag kg-tag-origin">
            {{ origin }}
          </text>
          <text v-for="scene in result.kgScenes" :key="scene" class="kg-tag kg-tag-scene">
            {{ scene }}
          </text>
          <text v-for="culture in result.kgCultures" :key="culture" class="kg-tag kg-tag-culture">
            {{ culture }}
          </text>
        </view>
      </view>
    </view>

    <!-- 错误提示 -->
    <view v-if="errorMsg" class="error-area">
      <text class="error-text">⚠️ {{ errorMsg }}</text>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { request } from '@/api/request'

// ============================================================
// State
// ============================================================

const previewImage = ref('')
const audioTempPath = ref('')
const audioDuration = ref(0)
const isRecording = ref(false)
const productName = ref('')
const isSubmitting = ref(false)
const result = ref(null)
const errorMsg = ref('')

let recorderManager = null
let startTime = 0
let recordTimer = null

// ============================================================
// 拍照上传
// ============================================================

async function takePhoto() {
  try {
    const res = await uni.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['camera', 'album'],
    })
    const tempFile = res.tempFiles[0]
    previewImage.value = tempFile.path
    audioTempPath.value = '' // 清除之前音频
    audioDuration.value = 0
    errorMsg.value = ''

    uni.showToast({
      title: '图片已选择',
      icon: 'success',
      duration: 1500,
    })
  } catch (err) {
    if (err.errMsg && err.errMsg.includes('cancel')) return
    errorMsg.value = '拍照/选择图片失败，请重试'
  }
}

// ============================================================
// 语音录制
// ============================================================

function startRecord() {
  isRecording.value = true
  errorMsg.value = ''

  // 请求麦克风权限
  uni.authorize({
    scope: 'scope.record',
    success: () => {
      if (!recorderManager) {
        recorderManager = uni.getRecorderManager()

        recorderManager.onStop((res) => {
          audioTempPath.value = res.tempFilePath
          audioDuration.value = Math.round(res.duration / 1000)
          previewImage.value = '' // 清除之前图片
          isRecording.value = false

          if (audioDuration.value > 0) {
            uni.showToast({
              title: '录音完成：' + audioDuration.value + '秒',
              icon: 'success',
              duration: 2000,
            })
          }
        })

        recorderManager.onError(() => {
          isRecording.value = false
          errorMsg.value = '录音失败，请检查麦克风权限'
        })
      }

      startTime = Date.now()
      recorderManager.start({
        format: 'mp3',
        sampleRate: 16000,
        numberOfChannels: 1,
        encodeBitRate: 24000,
      })

      // 录音计时（最长 60 秒自动停止）
      if (recordTimer) clearInterval(recordTimer)
      recordTimer = setInterval(() => {
        const elapsed = Math.round((Date.now() - startTime) / 1000)
        if (elapsed >= 60) {
          stopRecord()
        }
      }, 1000)
    },
    fail: () => {
      isRecording.value = false
      errorMsg.value = '需要麦克风权限才能录音'
      uni.showModal({
        title: '提示',
        content: '请在设置中允许使用麦克风',
        showCancel: false,
      })
    },
  })
}

function stopRecord() {
  if (!isRecording.value) return
  isRecording.value = false
  if (recordTimer) {
    clearInterval(recordTimer)
    recordTimer = null
  }
  if (recorderManager) {
    recorderManager.stop()
  }
}

function cancelRecord() {
  stopRecord()
  uni.showToast({ title: '已取消录音', icon: 'none' })
  audioDuration.value = 0
}

// ============================================================
// 清除预览
// ============================================================

function removeImage() {
  previewImage.value = ''
  result.value = null
  errorMsg.value = ''
}

function removeAudio() {
  audioTempPath.value = ''
  audioDuration.value = 0
  result.value = null
  errorMsg.value = ''
}

// ============================================================
// 上传 & 调用 AI
// ============================================================

async function submitUpload() {
  if (isSubmitting.value) return

  isSubmitting.value = true
  errorMsg.value = ''
  result.value = null

  try {
    const formData = new FormData()

    if (previewImage.value) {
      // 需要先通过 uni.uploadFile 处理文件
      // 但为了统一接口，这里调用封装的上传
      const token = uni.getStorageSync('token') || ''

      // 使用传统方式：先获取文件内容再上传
      const uploadResult = await uploadFile(
        '/farmer/upload',
        previewImage.value,
        audioTempPath.value,
        productName.value,
        token,
      )
      result.value = uploadResult
    } else if (audioTempPath.value) {
      const token = uni.getStorageSync('token') || ''
      const uploadResult = await uploadFile(
        '/farmer/upload',
        '',
        audioTempPath.value,
        productName.value,
        token,
      )
      result.value = uploadResult
    } else {
      // 仅有产品名称
      const data = await request('/farmer/upload', {
        method: 'POST',
        data: { product_name: productName.value || '' },
        timeout: 60000,
      })
      result.value = data
    }

    uni.showToast({
      title: '文案生成成功！',
      icon: 'success',
      duration: 2000,
    })
  } catch (err) {
    errorMsg.value = err.message || '文案生成失败，请稍后再试'
    uni.showToast({ title: '生成失败', icon: 'error' })
  } finally {
    isSubmitting.value = false
  }
}

/**
 * Uni-app multipart 文件上传
 */
function uploadFile(path, imagePath, audioPath, name, token) {
  return new Promise((resolve, reject) => {
    // 优先上传图片
    const filePath = imagePath || audioPath
    const fileKey = imagePath ? 'image' : 'audio'

    const formData = {}
    if (name) formData.product_name = name

    // 如果有两个文件需要分别上传
    if (imagePath && audioPath) {
      formData.product_name = name || ''
    }

    uni.uploadFile({
      url: 'http://127.0.0.1:8080/api' + path,
      filePath,
      name: fileKey,
      formData,
      header: {
        Authorization: token ? 'Bearer ' + token : '',
      },
      timeout: 60000,
      success(res) {
        if (res.statusCode === 200) {
          try {
            const body = JSON.parse(res.data)
            if (body.code === 200) {
              resolve(body.data)
            } else {
              reject(new Error(body.message || '上传失败'))
            }
          } catch {
            reject(new Error('解析响应失败'))
          }
        } else {
          reject(new Error('上传失败: HTTP ' + res.statusCode))
        }
      },
      fail(err) {
        reject(new Error(err.errMsg || '网络请求失败'))
      },
    })
  })
}

// ============================================================
// 一键复制
// ============================================================

function copyText(text, styleName) {
  uni.setClipboardData({
    data: text,
    success() {
      uni.showToast({
        title: styleName + '文案已复制',
        icon: 'success',
        duration: 2000,
      })
    },
    fail() {
      uni.showToast({ title: '复制失败，请手动复制', icon: 'none' })
    },
  })
}
</script>

<style scoped>
/* ============================================================
   适老化设计：大字体（20px ≈ 40rpx）、高对比度、大触控区域
   ============================================================ */

.farmer-page {
  min-height: 100vh;
  background: #f6f3ea;
  padding-bottom: 48rpx;
}

/* ---- 顶部标题 ---- */
.page-header {
  padding: 48rpx 40rpx 32rpx;
  background: linear-gradient(135deg, #d4a843 0%, #e8c56d 100%);
}
.page-title {
  display: block;
  font-size: 44rpx;
  font-weight: 800;
  color: #ffffff;
  margin-bottom: 12rpx;
}
.page-desc {
  display: block;
  font-size: 28rpx;
  color: rgba(255, 255, 255, 0.9);
}

/* ---- 操作按钮区 ---- */
.action-area {
  display: flex;
  gap: 24rpx;
  padding: 40rpx 32rpx;
}

.action-btn {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48rpx 24rpx;
  border-radius: 24rpx;
  min-height: 260rpx;
  transition: transform 0.15s;
}
.action-btn:active {
  transform: scale(0.96);
}

.photo-btn {
  background: linear-gradient(135deg, #fef9ed 0%, #fff8e7 100%);
  border: 4rpx solid #d4a843;
}
.record-btn {
  background: linear-gradient(135deg, #fef0eb 0%, #fde8e1 100%);
  border: 4rpx solid #e8684a;
}
.record-btn.recording {
  background: #e8684a;
  border-color: #d45a3e;
  animation: pulse 1s infinite;
}
@keyframes pulse {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.03); }
}

.action-icon {
  font-size: 72rpx;
  margin-bottom: 16rpx;
}
.recording .action-icon {
  font-size: 48rpx;
}
.action-label {
  font-size: 36rpx;
  font-weight: 700;
  color: #3d3226;
  margin-bottom: 8rpx;
}
.record-btn.recording .action-label {
  color: #ffffff;
}
.action-hint {
  font-size: 24rpx;
  color: #9b8b6f;
}
.record-btn.recording .action-hint {
  color: rgba(255, 255, 255, 0.8);
}

/* ---- 预览区 ---- */
.preview-area {
  position: relative;
  margin: 0 32rpx 24rpx;
  border-radius: 20rpx;
  overflow: hidden;
}
.preview-image {
  width: 100%;
  height: 360rpx;
  display: block;
}
.audio-preview {
  display: flex;
  align-items: center;
  padding: 48rpx 32rpx;
  background: #ffffff;
  border: 4rpx solid #e5ddcc;
  border-radius: 20rpx;
}
.audio-icon {
  font-size: 64rpx;
  margin-right: 24rpx;
}
.audio-text {
  font-size: 36rpx;
  font-weight: 600;
  color: #3d3226;
  flex: 1;
}
.preview-remove {
  position: absolute;
  top: 16rpx;
  right: 16rpx;
  width: 56rpx;
  height: 56rpx;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.6);
  color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32rpx;
  font-weight: 700;
}

/* ---- 输入区 ---- */
.input-area {
  margin: 0 32rpx 24rpx;
}
.input-label {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #5a4636;
  margin-bottom: 12rpx;
}
.product-input {
  width: 100%;
  height: 88rpx;
  padding: 0 32rpx;
  background: #ffffff;
  border: 4rpx solid #e5ddcc;
  border-radius: 16rpx;
  font-size: 32rpx;
  color: #3d3226;
  box-sizing: border-box;
}
.input-placeholder {
  color: #9b8b6f;
  font-size: 32rpx;
}

/* ---- 提交按钮 ---- */
.submit-area {
  margin: 0 32rpx 32rpx;
}
.submit-btn {
  width: 100%;
  height: 96rpx;
  background: linear-gradient(135deg, #d4a843, #e8c56d);
  color: #ffffff;
  font-size: 36rpx;
  font-weight: 700;
  border-radius: 48rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8rpx 32rpx rgba(212, 168, 67, 0.35);
}
.submit-btn[disabled] {
  opacity: 0.5;
}

/* ---- 加载状态 ---- */
.loading-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 80rpx 40rpx;
}
.loading-spinner {
  width: 80rpx;
  height: 80rpx;
  border: 8rpx solid #e5ddcc;
  border-top-color: #d4a843;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin-bottom: 32rpx;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
.loading-text {
  font-size: 32rpx;
  font-weight: 600;
  color: #3d3226;
  margin-bottom: 12rpx;
}
.loading-hint {
  font-size: 26rpx;
  color: #9b8b6f;
}

/* ---- 结果区 ---- */
.result-area {
  padding: 0 32rpx;
}
.result-header {
  margin-bottom: 32rpx;
}
.result-title {
  display: block;
  font-size: 40rpx;
  font-weight: 800;
  color: #3d3226;
  margin-bottom: 8rpx;
}
.result-product {
  display: block;
  font-size: 28rpx;
  color: #d4a843;
  font-weight: 600;
}

/* ---- 文案卡片 ---- */
.copy-card {
  background: #ffffff;
  border-radius: 24rpx;
  padding: 32rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 4rpx 20rpx rgba(0, 0, 0, 0.06);
}
.copy-card-header {
  display: flex;
  align-items: center;
  margin-bottom: 20rpx;
  padding-bottom: 20rpx;
  border-bottom: 2rpx solid #f0ebe0;
}
.copy-style-icon {
  font-size: 40rpx;
  margin-right: 12rpx;
}
.copy-style-name {
  font-size: 34rpx;
  font-weight: 700;
  color: #3d3226;
}
.copy-content {
  display: block;
  font-size: 30rpx;
  line-height: 1.8;
  color: #5a4636;
  margin-bottom: 24rpx;
  white-space: pre-line;
}
.copy-btn {
  width: 100%;
  height: 80rpx;
  border-radius: 40rpx;
  font-size: 30rpx;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 各风格配色 */
.card-rustic {
  border-left: 8rpx solid #5a8a5a;
}
.card-rustic .copy-btn {
  background: #5a8a5a;
  color: #ffffff;
}

.card-story {
  border-left: 8rpx solid #e8a84a;
}
.card-story .copy-btn {
  background: #e8a84a;
  color: #ffffff;
}

.card-pro {
  border-left: 8rpx solid #4a7a9a;
}
.card-pro .copy-btn {
  background: #4a7a9a;
  color: #ffffff;
}

/* ---- 标签区 ---- */
.kg-tags {
  margin-top: 16rpx;
}
.kg-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #5a4636;
  margin-bottom: 16rpx;
}
.kg-tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}
.kg-tag {
  display: inline-block;
  padding: 12rpx 24rpx;
  background: #fef9ed;
  border: 2rpx solid #e5ddcc;
  border-radius: 32rpx;
  font-size: 24rpx;
  color: #5a4636;
}
.kg-tag-origin {
  background: #e8f5ec;
  border-color: #a8cfb0;
}
.kg-tag-scene {
  background: #fef0eb;
  border-color: #f0c0b0;
}
.kg-tag-culture {
  background: #ede8f5;
  border-color: #c8b8d8;
}

/* ---- 错误提示 ---- */
.error-area {
  margin: 32rpx;
  padding: 32rpx;
  background: #fef0eb;
  border: 4rpx solid #e8684a;
  border-radius: 20rpx;
}
.error-text {
  font-size: 30rpx;
  color: #e8684a;
  font-weight: 600;
}
</style>
