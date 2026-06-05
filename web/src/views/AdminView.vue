<script setup>
import { ref, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useUserStore } from '../stores/user'
import { api } from '../api/request'
import * as echarts from 'echarts'

const user = useUserStore()

const activeTab = ref('dashboard')
const tabs = [
  { key: 'dashboard', label: '数据概览', icon: '📊' },
  { key: 'products', label: '产品管理', icon: '🍐' },
  { key: 'traceability', label: '溯源管理', icon: '🔍' },
  { key: 'quiz', label: '答题管理', icon: '❓' },
  { key: 'config', label: '系统配置', icon: '⚙️' },
  { key: 'records', label: '推荐记录', icon: '📋' },
  { key: 'users', label: '用户管理', icon: '👥' },
]

// ==================== Products ====================
const products = ref([])
const productForm = ref({})
const editingProductId = ref(null)
const showProductForm = ref(false)
const productLoading = ref(false)
const message = ref('')

function initProductForm() {
  return {
    productCode: '', pomeloName: '', category: '', origin: '', specification: '',
    weightRange: '', priceRange: '', seasonInfo: '', tasteDescription: '',
    giftSceneTags: '', briefDesc: '', storyContent: '', imageUrl: '', tags: '',
    stockStatus: 1, sortOrder: 0, status: 1,
  }
}

function openProductForm(p) {
  if (p) {
    editingProductId.value = p.id
    productForm.value = { ...p }
  } else {
    editingProductId.value = null
    productForm.value = initProductForm()
  }
  showProductForm.value = true
}

function closeProductForm() {
  showProductForm.value = false
  editingProductId.value = null
  productForm.value = initProductForm()
}

async function saveProduct() {
  productLoading.value = true
  try {
    if (editingProductId.value) {
      await api.updateProduct(editingProductId.value, productForm.value)
      message.value = '更新成功'
    } else {
      await api.createProduct(productForm.value)
      message.value = '创建成功'
    }
    closeProductForm()
    await loadProducts()
  } catch (e) {
    message.value = '操作失败: ' + e.message
  } finally {
    productLoading.value = false
    setTimeout(() => message.value = '', 3000)
  }
}

async function deleteProduct(id) {
  if (!confirm('确认删除该产品？')) return
  try {
    await api.deleteProduct(id)
    message.value = '删除成功'
    await loadProducts()
  } catch (e) {
    message.value = '删除失败: ' + e.message
  }
  setTimeout(() => message.value = '', 3000)
}

async function loadProducts() {
  try { products.value = await api.getAdminProducts() } catch {}
}

// File upload
const uploadLoading = ref(false)
async function handleUpload(e) {
  const file = e.target.files[0]
  if (!file) return
  uploadLoading.value = true
  try {
    const result = await api.uploadFile(file)
    productForm.value.imageUrl = result.url
  } catch (err) {
    message.value = '上传失败: ' + err.message
  } finally {
    uploadLoading.value = false
  }
}

// ==================== Quiz ====================
const questions = ref([])
const editingQuestionId = ref(null)
const questionForm = ref({ questionText: '', platform: 'BOTH', sortOrder: 0 })
const showQuestionForm = ref(false)

const optionsMap = ref({})
const showOptionsModal = ref(false)
const currentQid = ref(null)
const optionForm = ref({ optionText: '', optionIcon: '', mappedAttrs: '{}', scoreWeight: 1.0, sortOrder: 0 })
const editingOptionId = ref(null)

function initQuestionForm() {
  return { questionText: '', questionType: 'SINGLE', platform: 'BOTH', sortOrder: 0, status: 1 }
}

function openQuestionForm(q) {
  if (q) {
    editingQuestionId.value = q.id
    questionForm.value = { ...q }
  } else {
    editingQuestionId.value = null
    questionForm.value = initQuestionForm()
  }
  showQuestionForm.value = true
}

function closeQuestionForm() {
  showQuestionForm.value = false
  editingQuestionId.value = null
  questionForm.value = initQuestionForm()
}

async function saveQuestion() {
  try {
    if (editingQuestionId.value) {
      await api.updateQuestion(editingQuestionId.value, questionForm.value)
    } else {
      await api.createQuestion(questionForm.value)
    }
    closeQuestionForm()
    await loadQuestions()
    message.value = '题目保存成功'
  } catch (e) {
    message.value = '操作失败: ' + e.message
  }
  setTimeout(() => message.value = '', 3000)
}

async function deleteQuestion(id) {
  if (!confirm('确认删除该题目及所有选项？')) return
  try { await api.deleteQuestion(id); await loadQuestions(); message.value = '删除成功' } catch {}
  setTimeout(() => message.value = '', 3000)
}

async function loadQuestions() {
  try { questions.value = await api.getAdminQuestions() } catch {}
}

async function openOptions(qid) {
  currentQid.value = qid
  showOptionsModal.value = true
  try { optionsMap.value[qid] = await api.getAdminOptions(qid) } catch { optionsMap.value[qid] = [] }
}

function closeOptions() {
  showOptionsModal.value = false
  currentQid.value = null
  editingOptionId.value = null
  optionForm.value = { optionText: '', optionIcon: '', mappedAttrs: '{}', scoreWeight: 1.0, sortOrder: 0 }
}

function initOptionForm() {
  return { optionText: '', optionIcon: '', mappedAttrs: '{}', scoreWeight: 1.0, sortOrder: 0 }
}

function openOptionForm(opt) {
  if (opt) {
    editingOptionId.value = opt.id
    optionForm.value = {
      optionText: opt.optionText,
      optionIcon: opt.optionIcon || '',
      mappedAttrs: typeof opt.mappedAttrs === 'string' ? opt.mappedAttrs : JSON.stringify(opt.mappedAttrs),
      scoreWeight: opt.scoreWeight || 1.0,
      sortOrder: opt.sortOrder || 0,
    }
  } else {
    editingOptionId.value = null
    optionForm.value = initOptionForm()
  }
}

async function saveOption() {
  try {
    const data = {
      ...optionForm.value,
      questionId: currentQid.value,
      mappedAttrs: optionForm.value.mappedAttrs,
    }
    if (editingOptionId.value) {
      await api.updateOption(editingOptionId.value, data)
    } else {
      await api.createOption(data)
    }
    editingOptionId.value = null
    optionForm.value = initOptionForm()
    await openOptions(currentQid.value)
    message.value = '选项保存成功'
  } catch (e) {
    message.value = '操作失败: ' + e.message
  }
  setTimeout(() => message.value = '', 3000)
}

async function deleteOption(id) {
  if (!confirm('确认删除该选项？')) return
  try { await api.deleteOption(id); await openOptions(currentQid.value); message.value = '删除成功' } catch {}
  setTimeout(() => message.value = '', 3000)
}

// ==================== Config ====================
const configs = ref([])
const editingConfigId = ref(null)
const editingConfigValue = ref('')

async function loadConfigs() {
  try { configs.value = await api.getAdminConfig() } catch {}
}

function editConfig(c) {
  editingConfigId.value = c.id
  editingConfigValue.value = c.configValue
}

async function saveConfig() {
  if (!editingConfigId.value) return
  try {
    await api.updateConfig(editingConfigId.value, { configValue: editingConfigValue.value })
    editingConfigId.value = null
    await loadConfigs()
    message.value = '配置更新成功'
  } catch (e) {
    message.value = '更新失败: ' + e.message
  }
  setTimeout(() => message.value = '', 3000)
}

// ==================== Records ====================
const records = ref([])
async function loadRecords() {
  try { records.value = await api.getAdminRecords() } catch {}
}

// ==================== Seed Reset & DB Export ====================
const resetLoading = ref(false)

async function handleResetSeed() {
  if (!confirm('确认重置种子数据？\n\n这将删除 11 条种子产品（SZ001-SZ003, MY001-MY003, JY001-JY003, KD001-KD002），仅影响通过 data.sql 导入的初始产品。\n\n用户上传的图片和自定义产品不会被删除。重启后端后种子数据会自动重新插入。')) return
  resetLoading.value = true
  try {
    const result = await api.resetSeed()
    message.value = result
  } catch (e) {
    message.value = '重置失败: ' + e.message
  } finally {
    resetLoading.value = false
    setTimeout(() => message.value = '', 5000)
  }
}

function handleExportDb() {
  const token = localStorage.getItem('token') || ''
  const url = api.exportDatabase
  // Use fetch directly to trigger browser download
  fetch(url, { headers: { 'Authorization': 'Bearer ' + token } })
    .then(resp => {
      if (!resp.ok) throw new Error('导出失败')
      return resp.blob()
    })
    .then(blob => {
      const a = document.createElement('a')
      a.href = URL.createObjectURL(blob)
      const today = new Date().toISOString().slice(0, 10)
      a.download = `golden_pomelo_ai-backup-${today}.mv.db`
      a.click()
      URL.revokeObjectURL(a.href)
      message.value = '数据库备份导出成功'
    })
    .catch(e => { message.value = '导出失败: ' + e.message })
  setTimeout(() => message.value = '', 3000)
}

// ==================== Users ====================
const users = ref([])
async function loadUsers() {
  try {
    const data = await api.getAdminUsers({ page: 1, size: 50 })
    users.value = data.records || []
  } catch {}
}

async function toggleUserStatus(u) {
  const newStatus = u.status === 1 ? 0 : 1
  try {
    await api.updateUser(u.id, { status: newStatus })
    u.status = newStatus
    message.value = newStatus === 1 ? '账号已启用' : '账号已禁用'
  } catch (e) {
    message.value = '操作失败: ' + e.message
  }
  setTimeout(() => message.value = '', 3000)
}

// ==================== Traceability ====================
const traceRecords = ref([])
const traceLoading = ref(false)
const refreshTraceLoading = ref(false)
const bindingProductId = ref(null)

async function loadTraceability() {
  if (!products.value.length) return
  traceLoading.value = true
  try {
    const results = []
    for (const p of products.value) {
      try {
        const trace = await api.getTraceability(p.id)
        results.push({ product: p, trace })
      } catch {
        results.push({ product: p, trace: null })
      }
    }
    traceRecords.value = results
  } catch (e) {
    console.warn('加载溯源数据失败:', e)
  } finally {
    traceLoading.value = false
  }
}

async function handleBindQr(productId) {
  bindingProductId.value = productId
  try {
    const qrUrl = await api.bindQrCode(productId)
    message.value = '二维码绑定成功'
    await loadTraceability()
  } catch (e) {
    message.value = '绑定失败: ' + e.message
  } finally {
    bindingProductId.value = null
  }
  setTimeout(() => message.value = '', 3000)
}

async function handleRefreshAllTrace() {
  refreshTraceLoading.value = true
  try {
    const result = await api.refreshAllTraceability()
    message.value = result
    await loadTraceability()
  } catch (e) {
    message.value = '刷新失败: ' + e.message
  } finally {
    refreshTraceLoading.value = false
  }
  setTimeout(() => message.value = '', 3000)
}

// ==================== Dashboard ====================
const dashboard = ref(null)
const chartRefs = {}

async function loadDashboard() {
  try { dashboard.value = await api.getDashboard() } catch {}
}

function setChartRef(key, el) {
  if (el) chartRefs[key] = el
}

function renderCharts() {
  if (!dashboard.value) return
  const d = dashboard.value

  // Trend line chart
  const trendEl = chartRefs['trend']
  if (trendEl) {
    const chart = echarts.init(trendEl)
    chart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 20, top: 20, bottom: 30 },
      xAxis: { type: 'category', data: (d.recommendTrend || []).map(t => t.date), axisLabel: { fontSize: 10 } },
      yAxis: { type: 'value', minInterval: 1 },
      series: [{
        name: '推荐数', type: 'line', data: (d.recommendTrend || []).map(t => t.count),
        smooth: true, symbol: 'circle', symbolSize: 4,
        lineStyle: { color: '#d4a843', width: 2 },
        itemStyle: { color: '#d4a843' },
        areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(212,168,67,0.25)' }, { offset: 1, color: 'rgba(212,168,67,0.02)' }
        ])}
      }]
    })
    chartRefs['_trend'] = chart
  }

  // Category pie
  const catEl = chartRefs['cat']
  if (catEl) {
    const chart = echarts.init(catEl)
    chart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0, textStyle: { fontSize: 11 } },
      series: [{
        type: 'pie', radius: ['45%', '72%'], center: ['50%', '45%'],
        data: (d.categoryDistribution || []).map(c => ({ name: c.category, value: c.count })),
        label: { fontSize: 11, formatter: '{b}: {c}' }, emphasis: { label: { fontSize: 16, fontWeight: 'bold' } },
        color: ['#d4a843', '#e8684a', '#3d3226', '#f6d98a', '#f5997e']
      }]
    })
    chartRefs['_cat'] = chart
  }

  // Product ranking bar
  const barEl = chartRefs['bar']
  if (barEl) {
    const chart = echarts.init(barEl)
    const names = (d.productRanking || []).map(p => p.productName.length > 8 ? p.productName.substring(0, 8) + '...' : p.productName)
    chart.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: 100, right: 30, top: 10, bottom: 20 },
      xAxis: { type: 'value', axisLabel: { fontSize: 10 } },
      yAxis: { type: 'category', data: names.reverse(), axisLabel: { fontSize: 10 }, inverse: true },
      series: [{
        type: 'bar', data: (d.productRanking || []).map(p => p.count).reverse(),
        barWidth: 16, itemStyle: {
          borderRadius: [0, 6, 6, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#d4a843' }, { offset: 1, color: '#e8684a' }
          ])
        }
      }]
    })
    chartRefs['_bar'] = chart
  }

  // Scene pie
  const sceneEl = chartRefs['scene']
  if (sceneEl) {
    const chart = echarts.init(sceneEl)
    chart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0, textStyle: { fontSize: 11 } },
      series: [{
        type: 'pie', radius: ['45%', '72%'], center: ['50%', '45%'],
        data: (d.sceneDistribution || []).map(s => ({ name: s.scene, value: s.count })),
        label: { fontSize: 11, formatter: '{b}: {c}' }, emphasis: { label: { fontSize: 16, fontWeight: 'bold' } },
        color: ['#e8684a', '#d4a843', '#f5997e', '#f6d98a', '#3d3226']
      }]
    })
    chartRefs['_scene'] = chart
  }

  // Budget distribution pie
  const budgetEl = chartRefs['budget']
  if (budgetEl) {
    const chart = echarts.init(budgetEl)
    chart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0, textStyle: { fontSize: 11 } },
      series: [{
        type: 'pie', radius: ['45%', '72%'], center: ['50%', '45%'],
        data: (d.budgetDistribution || []).map(b => ({ name: b.range, value: b.count })),
        label: { fontSize: 11, formatter: '{b}: {c}' }, emphasis: { label: { fontSize: 16, fontWeight: 'bold' } },
        color: ['#3d3226', '#d4a843', '#e8684a', '#f6d98a', '#f5997e']
      }]
    })
    chartRefs['_budget'] = chart
  }
}

function disposeCharts() {
  ['_trend', '_cat', '_bar', '_scene', '_budget'].forEach(k => {
    if (chartRefs[k]) { chartRefs[k].dispose(); delete chartRefs[k] }
  })
}

function resizeCharts() {
  ['_trend', '_cat', '_bar', '_scene', '_budget'].forEach(k => {
    if (chartRefs[k]) chartRefs[k].resize()
  })
}

watch(dashboard, () => { nextTick(renderCharts) })
watch(activeTab, (tab) => {
  if (tab === 'traceability') loadTraceability()
  if (tab === 'dashboard') nextTick(renderCharts)
})
onMounted(() => {
  loadDashboard()
  loadProducts()
  loadQuestions()
  loadConfigs()
  loadRecords()
  loadUsers()
  window.addEventListener('resize', resizeCharts)
})

onUnmounted(() => {
  disposeCharts()
  window.removeEventListener('resize', resizeCharts)
})
</script>

<template>
  <div class="admin-page container">
    <div class="admin-header">
      <h1>管理后台</h1>
    </div>

    <div v-if="message" class="toast" :class="{ error: message.includes('失败') || message.includes('错误') }">
      {{ message }}
    </div>

    <!-- Tabs -->
    <div class="tabs">
      <button v-for="tab in tabs" :key="tab.key" class="tab-btn" :class="{ active: activeTab === tab.key }" @click="activeTab = tab.key">
        <span>{{ tab.icon }}</span> {{ tab.label }}
      </button>
    </div>

    <!-- ==================== Dashboard Tab ==================== -->
    <div v-if="activeTab === 'dashboard'">
      <!-- Stats Cards -->
      <div class="stats-row" v-if="dashboard">
        <div class="stat-card">
          <div class="stat-icon" style="background:#e8f5ec">🍐</div>
          <div class="stat-body">
            <div class="stat-value">{{ dashboard.stats.productCount }}</div>
            <div class="stat-label">产品总数</div>
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-icon" style="background:#e3f2fd">👥</div>
          <div class="stat-body">
            <div class="stat-value">{{ dashboard.stats.userCount }}</div>
            <div class="stat-label">活跃用户</div>
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-icon" style="background:#fff3e0">📋</div>
          <div class="stat-body">
            <div class="stat-value">{{ dashboard.stats.totalRecommendCount }}</div>
            <div class="stat-label">累计推荐</div>
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-icon" style="background:#fce4ec">🔥</div>
          <div class="stat-body">
            <div class="stat-value">{{ dashboard.stats.todayRecommendCount }}</div>
            <div class="stat-label">今日推荐</div>
          </div>
        </div>
      </div>

      <!-- Charts Grid -->
      <div class="charts-grid" v-if="dashboard">
        <div class="chart-card">
          <h3 class="chart-title">近 30 天推荐趋势</h3>
          <div :ref="el => setChartRef('trend', el)" class="chart-box"></div>
        </div>
        <div class="chart-card">
          <h3 class="chart-title">产品品类分布</h3>
          <div :ref="el => setChartRef('cat', el)" class="chart-box"></div>
        </div>
        <div class="chart-card">
          <h3 class="chart-title">产品推荐排行</h3>
          <div :ref="el => setChartRef('bar', el)" class="chart-box"></div>
        </div>
        <div class="chart-card">
          <h3 class="chart-title">用户场景偏好</h3>
          <div :ref="el => setChartRef('scene', el)" class="chart-box"></div>
        </div>
        <div class="chart-card">
          <h3 class="chart-title">用户预算偏好</h3>
          <div :ref="el => setChartRef('budget', el)" class="chart-box"></div>
        </div>
      </div>

      <!-- Recent Records -->
      <div class="chart-card" v-if="dashboard" style="margin-top:20px">
        <h3 class="chart-title">最近推荐记录</h3>
        <div v-if="!dashboard.recentRecords?.length" class="empty" style="padding:24px">暂无记录</div>
        <table v-else class="admin-table">
          <thead>
            <tr><th>ID</th><th>用户手机</th><th>推荐产品</th><th>时间</th></tr>
          </thead>
          <tbody>
            <tr v-for="r in dashboard.recentRecords" :key="r.id">
              <td>{{ r.id }}</td>
              <td>{{ r.phone || '匿名' }}</td>
              <td>{{ r.productNames || '-' }}</td>
              <td style="font-size:.82rem">{{ r.createTime }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- ==================== Products Tab ==================== -->
    <div v-if="activeTab === 'products'">
      <div class="toolbar">
        <h2>产品列表 ({{ products.length }})</h2>
        <button class="btn btn-accent" @click="openProductForm(null)">+ 新增产品</button>
      </div>

      <!-- Product Form Modal -->
      <div v-if="showProductForm" class="modal-overlay" @click.self="closeProductForm">
        <div class="modal modal-lg">
          <div class="modal-header">
            <h3>{{ editingProductId ? '编辑产品' : '新增产品' }}</h3>
            <button class="modal-close" @click="closeProductForm">&times;</button>
          </div>
          <div class="modal-body form-grid">
            <label class="field">
              <span>产品名称 *</span>
              <input v-model="productForm.pomeloName" class="form-input" placeholder="如：梅州沙田柚·经典装" />
            </label>
            <label class="field">
              <span>产品编码</span>
              <input v-model="productForm.productCode" class="form-input" placeholder="如：SZ001" />
            </label>
            <label class="field">
              <span>品类</span>
              <select v-model="productForm.category" class="form-input">
                <option value="">不限</option>
                <option value="沙田柚">沙田柚</option>
                <option value="蜜柚">蜜柚</option>
                <option value="礼盒装">礼盒装</option>
              </select>
            </label>
            <label class="field">
              <span>产地 *</span>
              <input v-model="productForm.origin" class="form-input" placeholder="如：梅州市梅县区松口镇" />
            </label>
            <label class="field">
              <span>规格描述</span>
              <input v-model="productForm.specification" class="form-input" placeholder="如：精美礼盒 6枚装" />
            </label>
            <label class="field">
              <span>重量范围</span>
              <input v-model="productForm.weightRange" class="form-input" placeholder="如：1.2-1.5kg/个×6" />
            </label>
            <label class="field">
              <span>价格区间</span>
              <input v-model="productForm.priceRange" class="form-input" placeholder="如：100-200" />
            </label>
            <label class="field">
              <span>上市季节</span>
              <input v-model="productForm.seasonInfo" class="form-input" placeholder="如：11月至次年3月" />
            </label>
            <label class="field">
              <span>口感描述</span>
              <input v-model="productForm.tasteDescription" class="form-input" placeholder="如：纯甜/酸甜/清甜" />
            </label>
            <label class="field">
              <span>场景标签</span>
              <input v-model="productForm.giftSceneTags" class="form-input" placeholder="如：送礼,节日,商务" />
            </label>
            <label class="field">
              <span>一句话简介</span>
              <input v-model="productForm.briefDesc" class="form-input" placeholder="小程序卡片用" />
            </label>
            <label class="field">
              <span>标签</span>
              <input v-model="productForm.tags" class="form-input" placeholder="如：地标产品,有机种植" />
            </label>
            <label class="field">
              <span>图片</span>
              <div class="upload-row">
                <input v-model="productForm.imageUrl" class="form-input" placeholder="图片URL" />
                <label class="btn btn-sm btn-outline upload-btn" :class="{ loading: uploadLoading }">
                  {{ uploadLoading ? '上传中...' : '本地上传' }}
                  <input type="file" accept="image/*" style="display:none" @change="handleUpload" />
                </label>
              </div>
              <img v-if="productForm.imageUrl" :src="productForm.imageUrl" class="img-preview" />
            </label>
            <label class="field field-span">
              <span>产地故事</span>
              <textarea v-model="productForm.storyContent" class="form-input" rows="3" placeholder="产地故事/文化背景"></textarea>
            </label>
            <label class="field">
              <span>排序序号</span>
              <input v-model.number="productForm.sortOrder" type="number" class="form-input" />
            </label>
            <label class="field">
              <span>状态</span>
              <select v-model.number="productForm.status" class="form-input">
                <option :value="1">上架</option>
                <option :value="0">下架</option>
              </select>
            </label>
            <label class="field">
              <span>库存</span>
              <select v-model.number="productForm.stockStatus" class="form-input">
                <option :value="1">有货</option>
                <option :value="0">售罄</option>
              </select>
            </label>
          </div>
          <div class="modal-footer">
            <button class="btn btn-outline" @click="closeProductForm">取消</button>
            <button class="btn btn-accent" @click="saveProduct" :disabled="productLoading">
              {{ productLoading ? '保存中...' : '保存' }}
            </button>
          </div>
        </div>
      </div>

      <div v-if="!products.length" class="empty">暂无产品</div>
      <table v-else class="admin-table">
        <thead>
          <tr>
            <th>ID</th><th>名称</th><th>品类</th><th>产地</th><th>价格</th><th>状态</th><th>图片</th><th>排序</th><th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in products" :key="p.id">
            <td>{{ p.id }}</td>
            <td><strong>{{ p.pomeloName }}</strong></td>
            <td>{{ p.category || '-' }}</td>
            <td>{{ p.origin?.substring(0, 8) }}{{ p.origin?.length > 8 ? '...' : '' }}</td>
            <td>{{ p.priceRange || '-' }}</td>
            <td>
              <span class="tag" :class="p.status === 1 ? 'tag-on' : 'tag-off'">
                {{ p.status === 1 ? '上架' : '下架' }}
              </span>
            </td>
            <td>
              <img v-if="p.imageUrl" :src="p.imageUrl" class="thumb" />
              <span v-else>-</span>
            </td>
            <td>{{ p.sortOrder }}</td>
            <td class="actions">
              <button class="btn btn-sm btn-outline" @click="openProductForm(p)">编辑</button>
              <button class="btn btn-sm btn-outline" @click="handleBindQr(p.id)" :disabled="bindingProductId === p.id">
                {{ bindingProductId === p.id ? '绑定中...' : '绑定二维码' }}
              </button>
              <button class="btn btn-sm btn-danger" @click="deleteProduct(p.id)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- ==================== Traceability Tab ==================== -->
    <div v-if="activeTab === 'traceability'">
      <div class="toolbar">
        <h2>溯源管理 ({{ traceRecords.length }})</h2>
        <button class="btn btn-accent" @click="handleRefreshAllTrace" :disabled="refreshTraceLoading">
          {{ refreshTraceLoading ? '刷新中...' : '刷新全部溯源' }}
        </button>
      </div>

      <div v-if="traceLoading" class="empty" style="padding:40px">加载中...</div>
      <div v-else-if="!traceRecords.length" class="empty">暂无产品数据</div>
      <table v-else class="admin-table" style="margin-top:16px">
        <thead>
          <tr>
            <th>产品</th><th>编码</th><th>溯源二维码</th><th>认证编号</th><th>检测日期</th><th>数据来源</th><th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in traceRecords" :key="item.product.id">
            <td><strong>{{ item.product.pomeloName }}</strong></td>
            <td><code>{{ item.product.productCode || '-' }}</code></td>
            <td>
              <span v-if="item.trace?.qrCodeUrl" class="trace-qr-url" :title="item.trace.qrCodeUrl">
                {{ item.trace.qrCodeUrl.length > 40 ? item.trace.qrCodeUrl.substring(0, 40) + '...' : item.trace.qrCodeUrl }}
              </span>
              <span v-else class="trace-unbound">未绑定</span>
            </td>
            <td>{{ item.trace?.certificationNo || '-' }}</td>
            <td>{{ item.trace?.inspectionDate || '-' }}</td>
            <td>
              <span class="tag" :class="item.trace?.dataSource === 'API' ? 'tag-on' : ''">
                {{ item.trace?.dataSource || '-' }}
              </span>
            </td>
            <td class="actions">
              <button class="btn btn-sm btn-accent" @click="handleBindQr(item.product.id)"
                      :disabled="bindingProductId === item.product.id">
                {{ bindingProductId === item.product.id ? '绑定中...' : '绑定二维码' }}
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- ==================== Quiz Tab ==================== -->
    <div v-if="activeTab === 'quiz'">
      <div class="toolbar">
        <h2>答题题目 ({{ questions.length }})</h2>
        <button class="btn btn-accent" @click="openQuestionForm(null)">+ 新增题目</button>
      </div>

      <!-- Question Form -->
      <div v-if="showQuestionForm" class="modal-overlay" @click.self="closeQuestionForm">
        <div class="modal">
          <div class="modal-header">
            <h3>{{ editingQuestionId ? '编辑题目' : '新增题目' }}</h3>
            <button class="modal-close" @click="closeQuestionForm">&times;</button>
          </div>
          <div class="modal-body">
            <label class="field">
              <span>题目内容 *</span>
              <input v-model="questionForm.questionText" class="form-input" placeholder="如：你想购买什么类型的梅州特产？" />
            </label>
            <label class="field">
              <span>适用平台</span>
              <select v-model="questionForm.platform" class="form-input">
                <option value="WEB">仅Web</option>
                <option value="MINI">仅小程序</option>
                <option value="BOTH">双端</option>
              </select>
            </label>
            <label class="field">
              <span>排序序号</span>
              <input v-model.number="questionForm.sortOrder" type="number" class="form-input" />
            </label>
            <label class="field">
              <span>状态</span>
              <select v-model.number="questionForm.status" class="form-input">
                <option :value="1">启用</option>
                <option :value="0">禁用</option>
              </select>
            </label>
          </div>
          <div class="modal-footer">
            <button class="btn btn-outline" @click="closeQuestionForm">取消</button>
            <button class="btn btn-accent" @click="saveQuestion">保存</button>
          </div>
        </div>
      </div>

      <div v-if="!questions.length" class="empty">暂无题目</div>
      <div v-else class="quiz-list">
        <div v-for="q in questions" :key="q.id" class="quiz-card card">
          <div class="quiz-info">
            <span class="q-num">第 {{ q.sortOrder }} 题</span>
            <span class="q-text">{{ q.questionText }}</span>
            <span class="q-platform">[{{ q.platform === 'BOTH' ? '双端' : q.platform }}]</span>
            <span class="tag" :class="q.status === 1 ? 'tag-on' : 'tag-off'">{{ q.status === 1 ? '启用' : '禁用' }}</span>
          </div>
          <div class="quiz-actions actions">
            <button class="btn btn-sm btn-outline" @click="openQuestionForm(q)">编辑</button>
            <button class="btn btn-sm btn-outline" @click="openOptions(q.id)">选项管理</button>
            <button class="btn btn-sm btn-danger" @click="deleteQuestion(q.id)">删除</button>
          </div>
        </div>
      </div>

      <!-- Options Modal -->
      <div v-if="showOptionsModal" class="modal-overlay" @click.self="closeOptions">
        <div class="modal modal-lg">
          <div class="modal-header">
            <h3>选项管理</h3>
            <button class="modal-close" @click="closeOptions">&times;</button>
          </div>
          <div class="modal-body">
            <div v-if="editingOptionId != null || editingOptionId === 0 ? false : true" style="margin-bottom:12px">
              <button class="btn btn-sm btn-accent" @click="openOptionForm(null)">+ 新增选项</button>
            </div>

            <!-- Option Form -->
            <div v-if="editingOptionId != null" class="option-form card" style="padding:16px;margin-bottom:16px">
              <h4 style="margin-bottom:12px">{{ editingOptionId ? '编辑选项' : '新增选项' }}</h4>
              <div class="form-grid">
                <label class="field">
                  <span>选项文字 *</span>
                  <input v-model="optionForm.optionText" class="form-input" placeholder="如：自己吃，好吃就行" />
                </label>
                <label class="field">
                  <span>图标Emoji</span>
                  <input v-model="optionForm.optionIcon" class="form-input" placeholder="如：😋" />
                </label>
                <label class="field">
                  <span>排序</span>
                  <input v-model.number="optionForm.sortOrder" type="number" class="form-input" />
                </label>
                <label class="field">
                  <span>匹配权重</span>
                  <input v-model.number="optionForm.scoreWeight" type="number" step="0.1" class="form-input" />
                </label>
                <label class="field field-span">
                  <span>属性映射 (JSON)</span>
                  <textarea v-model="optionForm.mappedAttrs" class="form-input" rows="3"
                    placeholder='如：{"gift_scene_tags":"自用","category":"沙田柚"}'></textarea>
                </label>
              </div>
              <div style="display:flex;gap:8px;margin-top:12px">
                <button class="btn btn-accent btn-sm" @click="saveOption">保存选项</button>
                <button class="btn btn-outline btn-sm" @click="editingOptionId = null; optionForm = initOptionForm()">取消</button>
              </div>
            </div>

            <table v-if="optionsMap[currentQid]?.length" class="admin-table">
              <thead>
                <tr><th>ID</th><th>图标</th><th>选项文字</th><th>映射属性</th><th>权重</th><th>排序</th><th>操作</th></tr>
              </thead>
              <tbody>
                <tr v-for="opt in optionsMap[currentQid]" :key="opt.id">
                  <td>{{ opt.id }}</td>
                  <td>{{ opt.optionIcon || '-' }}</td>
                  <td>{{ opt.optionText }}</td>
                  <td><code>{{ typeof opt.mappedAttrs === 'string' ? opt.mappedAttrs : JSON.stringify(opt.mappedAttrs) }}</code></td>
                  <td>{{ opt.scoreWeight }}</td>
                  <td>{{ opt.sortOrder }}</td>
                  <td class="actions">
                    <button class="btn btn-sm btn-outline" @click="openOptionForm(opt)">编辑</button>
                    <button class="btn btn-sm btn-danger" @click="deleteOption(opt.id)">删除</button>
                  </td>
                </tr>
              </tbody>
            </table>
            <div v-else class="empty">暂无选项</div>
          </div>
        </div>
      </div>
    </div>

    <!-- ==================== Config Tab ==================== -->
    <div v-if="activeTab === 'config'">
      <h2>系统配置</h2>
      <table class="admin-table" style="margin-top:16px">
        <thead>
          <tr><th>ID</th><th>配置键</th><th>当前值</th><th>说明</th><th>操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="c in configs" :key="c.id">
            <td>{{ c.id }}</td>
            <td><code>{{ c.configKey }}</code></td>
            <td>
              <span v-if="editingConfigId !== c.id">{{ c.configValue }}</span>
              <input v-else v-model="editingConfigValue" class="form-input" style="width:200px" />
            </td>
            <td>{{ c.configDesc }}</td>
            <td class="actions">
              <button v-if="editingConfigId !== c.id" class="btn btn-sm btn-outline" @click="editConfig(c)">编辑</button>
              <template v-else>
                <button class="btn btn-sm btn-accent" @click="saveConfig">保存</button>
                <button class="btn btn-sm btn-outline" @click="editingConfigId = null">取消</button>
              </template>
            </td>
          </tr>
        </tbody>
      </table>

      <div class="maintain-cards">
        <div class="maintain-card">
          <div class="maintain-icon">🔄</div>
          <div class="maintain-info">
            <h3>重置种子数据</h3>
            <p>删除 11 条种子产品（SZ001-SZ003, MY001-MY003, JY001-JY003, KD001-KD002），仅影响 data.sql 导入的初始数据。用户上传的图片和自定义产品不受影响。重启后端后种子数据自动重新插入。</p>
          </div>
          <button class="btn btn-danger" :disabled="resetLoading" @click="handleResetSeed">
            {{ resetLoading ? '重置中...' : '重置种子数据' }}
          </button>
        </div>
        <div class="maintain-card">
          <div class="maintain-icon">💾</div>
          <div class="maintain-info">
            <h3>导出数据库备份</h3>
            <p>下载 H2 数据库文件（.mv.db）到本地，用于定期备份。建议每次重要数据变更后导出一次。</p>
          </div>
          <button class="btn btn-accent" @click="handleExportDb">导出数据库</button>
        </div>
      </div>
    </div>

    <!-- ==================== Records Tab ==================== -->
    <div v-if="activeTab === 'records'">
      <h2>推荐记录 (最近50条)</h2>
      <div v-if="!records.length" class="empty">暂无记录</div>
      <table v-else class="admin-table" style="margin-top:16px">
        <thead>
          <tr><th>ID</th><th>用户ID</th><th>平台</th><th>推荐产品</th><th>时间</th></tr>
        </thead>
        <tbody>
          <tr v-for="r in records" :key="r.id">
            <td>{{ r.id }}</td>
            <td>{{ r.userId || '匿名' }}</td>
            <td>{{ r.platform }}</td>
            <td><code>{{ r.recommendProductIds }}</code></td>
            <td style="font-size:.82rem">{{ r.createTime }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- ==================== Users Tab ==================== -->
    <div v-if="activeTab === 'users'">
      <h2>用户管理</h2>
      <div v-if="!users.length" class="empty">暂无用户</div>
      <table v-else class="admin-table" style="margin-top:16px">
        <thead>
          <tr><th>ID</th><th>手机号</th><th>昵称</th><th>角色</th><th>状态</th><th>注册时间</th><th>操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="u in users" :key="u.id">
            <td>{{ u.id }}</td>
            <td>{{ u.phone }}</td>
            <td>{{ u.nickname }}</td>
            <td>
              <span class="tag" :class="u.role === 'ADMIN' ? 'tag-on' : ''">{{ u.role }}</span>
            </td>
            <td>
              <span class="tag" :class="u.status === 1 ? 'tag-on' : 'tag-off'">
                {{ u.status === 1 ? '正常' : '禁用' }}
              </span>
            </td>
            <td style="font-size:.82rem">{{ u.createTime }}</td>
            <td class="actions">
              <button class="btn btn-sm" :class="u.status === 1 ? 'btn-danger' : 'btn-accent'" @click="toggleUserStatus(u)">
                {{ u.status === 1 ? '禁用' : '启用' }}
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.admin-page { padding-top: 80px; padding-bottom: 60px; }
.admin-header { margin-bottom: 24px; }
.admin-header h1 { font-size: 1.6rem; }

.toast {
  position: fixed; top: 80px; right: 24px; z-index: 999;
  padding: 10px 20px; border-radius: 8px; background: #e8f5ec; color: #2d6a4f;
  font-weight: 500; box-shadow: 0 2px 12px rgba(0,0,0,.1);
}
.toast.error { background: #fdecea; color: #c62828; }

.tabs { display: flex; gap: 4px; margin-bottom: 24px; background: var(--bg-card); border-radius: 12px; padding: 4px; border: 1px solid var(--border-light); }
.tab-btn { padding: 8px 20px; border: none; background: transparent; border-radius: 8px; cursor: pointer; font-weight: 600; font-size: .88rem; color: var(--text-secondary); transition: all .2s; font-family: var(--font-body); }
.tab-btn.active { background: var(--color-accent); color: #fff; }
.tab-btn:hover:not(.active) { background: var(--color-primary-light); }

.toolbar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.toolbar h2 { font-size: 1.1rem; }

.admin-table { width: 100%; border-collapse: collapse; font-size: .88rem; }
.admin-table th, .admin-table td { padding: 10px 12px; text-align: left; border-bottom: 1px solid var(--border-light); }
.admin-table th { font-weight: 600; color: var(--text-secondary); font-size: .78rem; text-transform: uppercase; background: var(--color-primary-light); }
.admin-table td { vertical-align: middle; }
.admin-table code { font-size: .75rem; background: var(--color-primary-light); padding: 2px 6px; border-radius: 4px; word-break: break-all; }

.thumb { width: 48px; height: 48px; border-radius: 6px; object-fit: cover; }
.img-preview { width: 120px; height: 120px; border-radius: 8px; object-fit: cover; margin-top: 8px; border: 1px solid var(--border-light); }

.tag { display: inline-block; padding: 2px 10px; border-radius: 12px; font-size: .75rem; font-weight: 600; }
.tag-on { background: #e8f5ec; color: #2d6a4f; }
.tag-off { background: #f5f5f5; color: #999; }

.actions { display: flex; gap: 6px; flex-wrap: wrap; }

.upload-row { display: flex; gap: 8px; align-items: center; }
.upload-btn { position: relative; cursor: pointer; }
.upload-btn:hover { border-color: var(--color-primary); }

/* Modal */
.modal-overlay { position: fixed; inset: 0; z-index: 200; background: rgba(0,0,0,.4); display: flex; align-items: center; justify-content: center; padding: 20px; }
.modal { background: #fff; border-radius: 16px; width: 100%; max-width: 520px; max-height: 80vh; overflow-y: auto; box-shadow: 0 8px 40px rgba(0,0,0,.15); }
.modal-lg { max-width: 760px; }
.modal-header { display: flex; align-items: center; justify-content: space-between; padding: 20px 24px 0; }
.modal-header h3 { font-size: 1.15rem; }
.modal-close { background: none; border: none; font-size: 1.5rem; cursor: pointer; color: var(--text-hint); padding: 0; line-height: 1; }
.modal-body { padding: 20px 24px; }
.modal-footer { display: flex; justify-content: flex-end; gap: 10px; padding: 16px 24px; border-top: 1px solid var(--border-light); }

.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.field { display: flex; flex-direction: column; gap: 4px; }
.field span { font-size: .82rem; font-weight: 600; color: var(--text-secondary); }
.field-span { grid-column: span 2; }
.field input, .field select, .field textarea { font-family: var(--font-body); }

.quiz-list { display: flex; flex-direction: column; gap: 10px; }
.quiz-card { display: flex; align-items: center; justify-content: space-between; padding: 14px 18px; flex-wrap: wrap; gap: 10px; }
.quiz-info { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.q-num { font-weight: 700; color: var(--color-accent); font-size: .82rem; }
.q-text { font-weight: 500; }
.q-platform { font-size: .78rem; color: var(--text-hint); }

.empty { text-align: center; padding: 40px; color: var(--text-hint); }

/* Dashboard */
.stats-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 24px; }
.stat-card {
  display: flex; gap: 14px; padding: 20px; border-radius: 12px; background: #fff;
  border: 1px solid var(--border-light); align-items: center; transition: box-shadow .2s;
}
.stat-card:hover { box-shadow: var(--shadow-md); }
.stat-icon { width: 48px; height: 48px; border-radius: 12px; display: flex; align-items: center; justify-content: center; font-size: 1.3rem; flex-shrink: 0; }
.stat-value { font-size: 1.6rem; font-weight: 800; color: var(--text-primary); line-height: 1.2; }
.stat-label { font-size: .8rem; color: var(--text-hint); margin-top: 2px; }

.charts-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
.chart-card { background: #fff; border-radius: 12px; padding: 20px; border: 1px solid var(--border-light); }
.chart-title { font-size: .95rem; font-weight: 700; margin-bottom: 12px; color: var(--text-primary); }
.chart-box { width: 100%; height: 280px; }

@media (max-width: 768px) {
  .stats-row { grid-template-columns: repeat(2, 1fr); }
  .charts-grid { grid-template-columns: 1fr; }
  .form-grid { grid-template-columns: 1fr; }
  .field-span { grid-column: span 1; }
  .admin-table { font-size: .78rem; }
  .admin-table th, .admin-table td { padding: 8px 6px; }
  .tabs { overflow-x: auto; }
}

.maintain-cards { display: flex; flex-direction: column; gap: 14px; margin-top: 24px; }
.maintain-card {
  display: flex; align-items: center; gap: 18px;
  padding: 20px 24px; border-radius: 12px; background: #fff;
  border: 1px solid var(--border-light);
}
.maintain-icon { font-size: 2rem; flex-shrink: 0; }
.maintain-info { flex: 1; }
.maintain-info h3 { font-size: 1rem; font-weight: 700; margin-bottom: 4px; }
.maintain-info p { font-size: .82rem; color: var(--text-hint); line-height: 1.5; }
.maintain-card .btn { flex-shrink: 0; white-space: nowrap; }
</style>
