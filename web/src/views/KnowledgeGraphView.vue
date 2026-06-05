<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'

const router = useRouter()
const loading = ref(true)
const searchText = ref('')
const matchCount = ref(0)
const layoutMode = ref('force')
const graphRef = ref(null)
const selectedProduct = ref(null)
const highlightTarget = ref(null)
let chart = null
let graphData = { nodes: [], edges: [] }
let allNodes = []
let allEdges = []

const CATEGORY_COLORS = {
  '沙田柚': '#d4a843',
  '蜜柚': '#e8684a',
  '嘉应茶': '#38a169',
  '客都米': '#f0d78c'
}
const CATEGORY_BORDERS = {
  '沙田柚': '#b8922e',
  '蜜柚': '#c8553a',
  '嘉应茶': '#2d8a56',
  '客都米': '#d4b860'
}

function getProductColor(node) {
  const cat = node.detail?.category
  for (const [key, color] of Object.entries(CATEGORY_COLORS)) {
    if (cat && cat.includes(key)) return color
  }
  return '#d4a843'
}

const categories = [
  { name: '沙田柚', itemStyle: { color: '#d4a843' } },
  { name: '蜜柚', itemStyle: { color: '#e8684a' } },
  { name: '嘉应茶', itemStyle: { color: '#38a169' } },
  { name: '客都米', itemStyle: { color: '#f0d78c' } },
  { name: '产地', itemStyle: { color: '#4a8c5c' } },
  { name: '口感', itemStyle: { color: '#8b5cf6' } },
  { name: '场景', itemStyle: { color: '#3b82f6' } },
  { name: '价格', itemStyle: { color: '#f59e0b' } },
  { name: '标签', itemStyle: { color: '#9b8b6f' } }
]

function formatGraphData(raw) {
  const nodes = raw.nodes.map(n => {
    const node = { ...n }
    if (n.type === 'product') {
      const color = getProductColor(n)
      node.itemStyle = { color }
      if (CATEGORY_COLORS['客都米'] === color) {
        node.itemStyle = { color, borderColor: '#c4a050', borderWidth: 1 }
      }
      // Map category to correct index
      const cat = n.detail?.category || ''
      if (cat.includes('沙田柚')) node.category = 0
      else if (cat.includes('蜜柚')) node.category = 1
      else if (cat.includes('嘉应茶')) node.category = 2
      else if (cat.includes('客都米')) node.category = 3
      else node.category = 0

      if (n.imageUrl) node.symbol = 'image://' + n.imageUrl
      node.label = { show: true, fontSize: 12, color: '#3d3226', position: 'bottom', distance: 8 }
    } else {
      // Shift non-product categories up by 4
      if (n.category === 1) node.category = 4
      else if (n.category === 2) node.category = 5
      else if (n.category === 3) node.category = 6
      else if (n.category === 4) node.category = 7
      else if (n.category === 5) node.category = 8
      else if (n.category === 6) node.category = 8
    }
    return node
  })

  const edges = raw.edges.map(e => ({
    source: e.source,
    target: e.target,
    label: { show: true, fontSize: 10, color: '#9b8b6f', formatter: e.label },
    lineStyle: { color: '#d4c5a2', curveness: 0.15, opacity: 0.5 }
  }))

  return { nodes, edges }
}

function buildSeriesData() {
  let nodes = allNodes.map(n => ({ ...n }))

  // Search highlighting
  if (searchText.value.trim()) {
    const kw = searchText.value.trim().toLowerCase()
    nodes = nodes.map(n => {
      const match = n.name.toLowerCase().includes(kw)
      if (match) {
        return { ...n, itemStyle: { ...n.itemStyle, borderColor: '#d4a843', borderWidth: 3, shadowBlur: 16, shadowColor: 'rgba(212,168,67,0.5)' }, symbolSize: (n.symbolSize || 18) * 1.3 }
      }
      return { ...n, itemStyle: { ...n.itemStyle, opacity: 0.12 }, label: { show: false } }
    })
    matchCount.value = nodes.filter(n => n.itemStyle?.opacity !== 0.12).length
  } else {
    matchCount.value = 0
  }

  // Path highlighting (clicked attribute node)
  if (highlightTarget.value && !searchText.value.trim()) {
    const targetId = highlightTarget.value
    const connectedProducts = new Set()
    allEdges.forEach(e => {
      if (e.source === targetId) connectedProducts.add(e.target)
      if (e.target === targetId) connectedProducts.add(e.source)
    })
    connectedProducts.add(targetId)
    nodes = nodes.map(n => {
      if (connectedProducts.has(n.id)) {
        return {
          ...n,
          itemStyle: { ...n.itemStyle, borderColor: '#e8684a', borderWidth: 3, shadowBlur: 20, shadowColor: 'rgba(232,104,74,0.4)' },
          symbolSize: (n.symbolSize || 18) * 1.4
        }
      }
      return { ...n, itemStyle: { ...n.itemStyle, opacity: 0.08 }, label: { show: false } }
    })
  }

  // Layout-specific adjustments
  if (layoutMode.value === 'circular') {
    const productNodes = nodes.filter(n => n.type === 'product')
    const attrNodes = nodes.filter(n => n.type !== 'product')
    const cx = 350, cy = 310, innerR = 100, outerR = 260

    productNodes.forEach((n, i) => {
      const angle = (2 * Math.PI * i) / productNodes.length - Math.PI / 2
      n.x = cx + innerR * Math.cos(angle)
      n.y = cy + innerR * Math.sin(angle)
      n.fixed = true
    })
    attrNodes.forEach((n, i) => {
      const angle = (2 * Math.PI * i) / attrNodes.length - Math.PI / 2
      n.x = cx + outerR * Math.cos(angle)
      n.y = cy + outerR * Math.sin(angle)
      n.fixed = true
    })
  } else if (layoutMode.value === 'categorized') {
    const catPositions = { '沙田柚': [-200, -180], '蜜柚': [200, -180], '嘉应茶': [-200, 180], '客都米': [200, 180] }
    nodes.forEach(n => {
      if (n.type === 'product') {
        const cat = n.detail?.category || ''
        let pos = [0, 0]
        for (const [key, p] of Object.entries(catPositions)) {
          if (cat.includes(key)) { pos = p; break }
        }
        n.x = 350 + pos[0] + (Math.random() - 0.5) * 60
        n.y = 310 + pos[1] + (Math.random() - 0.5) * 60
        n.fixed = true
      } else {
        n.fixed = false
      }
    })
  } else {
    nodes.forEach(n => { n.fixed = false; n.x = undefined; n.y = undefined })
  }

  return nodes
}

function renderChart() {
  if (!chart) return
  const nodes = buildSeriesData()
  const layout = layoutMode.value === 'circular' ? 'none' : 'force'

  chart.setOption({
    tooltip: {
      formatter: p => p.dataType === 'node'
        ? `<b>${p.data.name}</b><br/>${categories[p.data.category]?.name || ''}${p.data.degree ? ' · 关联 ' + p.data.degree + ' 项' : ''}`
        : `${p.data.label || ''}`
    },
    legend: {
      data: categories.map(c => c.name),
      bottom: 0,
      textStyle: { color: '#5a4636' },
      itemGap: 16
    },
    animationDuration: 600,
    animationEasingUpdate: 'quinticInOut',
    series: [{
      type: 'graph',
      layout,
      data: nodes,
      edges: allEdges,
      categories,
      roam: true,
      draggable: true,
      force: {
        repulsion: layout === 'force' ? 400 : 200,
        edgeLength: [120, 280],
        gravity: 0.06,
        layoutAnimation: true
      },
      emphasis: {
        focus: 'adjacency',
        lineStyle: { width: 3, opacity: 1 },
        itemStyle: { shadowBlur: 24, shadowColor: 'rgba(0,0,0,0.2)' }
      },
      scaleLimit: { min: 0.4, max: 3 }
    }]
  })
}

function onSearchInput() {
  highlightTarget.value = null
  renderChart()
}

function clearSearch() {
  searchText.value = ''
  highlightTarget.value = null
  renderChart()
}

function setLayout(mode) {
  layoutMode.value = mode
  highlightTarget.value = null
  renderChart()
}

function exportPNG() {
  if (!chart) return
  const url = chart.getDataURL({ type: 'png', backgroundColor: '#fff', pixelRatio: 2 })
  const today = new Date().toISOString().slice(0, 10)
  const a = document.createElement('a')
  a.href = url
  a.download = `知识图谱-客都智农-${today}.png`
  a.click()
}

function closeModal() { selectedProduct.value = null }
function goProduct(id) { router.push('/products/' + id) }
function onKeydown(e) { if (e.key === 'Escape') closeModal() }

onMounted(async () => {
  try {
    const resp = await fetch('/api/knowledge-graph')
    const json = await resp.json()
    const raw = json.data || json
    const formatted = formatGraphData(raw)
    allNodes = formatted.nodes
    allEdges = formatted.edges
    graphData = formatted

    loading.value = false
    await nextTick()
    chart = echarts.init(graphRef.value)
    renderChart()

    chart.on('click', params => {
      if (params.dataType === 'node') {
        const node = params.data
        if (node.type === 'product') {
          selectedProduct.value = { id: node.detail?.productId, name: node.name, imageUrl: node.imageUrl, ...node.detail }
          highlightTarget.value = null
          renderChart()
        } else if (node.type && node.type !== 'product') {
          // Toggle path highlight for attribute nodes
          if (highlightTarget.value === node.id) {
            highlightTarget.value = null
          } else {
            highlightTarget.value = node.id
          }
          selectedProduct.value = null
          renderChart()
        }
      } else {
        highlightTarget.value = null
        selectedProduct.value = null
        renderChart()
      }
    })

    window.addEventListener('resize', () => chart?.resize())
  } catch (e) {
    console.error('Knowledge graph load failed:', e)
    loading.value = false
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', () => chart?.resize())
  chart?.dispose()
})
</script>

<template>
  <div class="page container" @keydown="onKeydown">
    <div class="kg-header">
      <h1>知识图谱</h1>
      <p>梅州特色农产品关系网络 — 拖拽探索产品与品类、产地、口感、场景的关联</p>
    </div>

    <div class="kg-toolbar">
      <div class="kg-search">
        <span class="search-icon">&#128269;</span>
        <input v-model="searchText" class="search-input" placeholder="搜索节点，如 蜜柚、送礼…" @input="onSearchInput" />
        <button v-if="searchText" class="search-clear" @click="clearSearch">×</button>
        <span v-if="matchCount > 0" class="search-hint">找到 {{ matchCount }} 个</span>
      </div>
      <div class="kg-actions">
        <button :class="['layout-btn', { active: layoutMode === 'force' }]" @click="setLayout('force')">力导向</button>
        <button :class="['layout-btn', { active: layoutMode === 'circular' }]" @click="setLayout('circular')">圆形</button>
        <button :class="['layout-btn', { active: layoutMode === 'categorized' }]" @click="setLayout('categorized')">品类分区</button>
        <button class="export-btn" @click="exportPNG">导出 PNG</button>
      </div>
    </div>
    <div v-if="highlightTarget" class="kg-hint">
      &#128269; 已高亮关联路径 · <button class="hint-clear" @click="highlightTarget = null; renderChart()">取消</button>
    </div>

    <div v-if="loading" class="kg-loading">
      <div class="skeleton" style="height:600px;border-radius:var(--radius-lg)"></div>
    </div>
    <div v-else ref="graphRef" class="kg-canvas"></div>

    <Teleport to="body">
      <div v-if="selectedProduct" class="modal-overlay" @click.self="closeModal">
        <div class="modal-card">
          <button class="modal-close" @click="closeModal">×</button>
          <img v-if="selectedProduct.imageUrl" :src="selectedProduct.imageUrl" :alt="selectedProduct.name" class="modal-img" @error="e => e.target.style.display='none'" />
          <h2 class="modal-title">{{ selectedProduct.name }}</h2>
          <div class="modal-meta">
            <div v-if="selectedProduct.category" class="meta-row"><span class="meta-label">品类</span><span class="meta-value">{{ selectedProduct.category }}</span></div>
            <div v-if="selectedProduct.origin" class="meta-row"><span class="meta-label">产地</span><span class="meta-value">{{ selectedProduct.origin }}</span></div>
            <div v-if="selectedProduct.price" class="meta-row"><span class="meta-label">价格</span><span class="meta-value price">{{ selectedProduct.price }}</span></div>
            <div v-if="selectedProduct.taste" class="meta-row"><span class="meta-label">口感</span><span class="meta-value">{{ selectedProduct.taste }}</span></div>
            <div v-if="selectedProduct.brief" class="meta-brief">{{ selectedProduct.brief }}</div>
          </div>
          <button class="btn btn-accent modal-btn" @click="goProduct(selectedProduct.id)">查看完整详情 →</button>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<style scoped>
.kg-header { padding: 20px 0 6px; }
.kg-header h1 { font-size: 1.6rem; font-weight: 700; color: var(--text-primary); margin-bottom: 4px; }
.kg-header p { font-size: .88rem; color: var(--text-hint); }

.kg-toolbar {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  margin: 14px 0 16px; flex-wrap: wrap;
}
.kg-search { display: flex; align-items: center; gap: 8px; flex: 1; min-width: 0; }
.search-icon { font-size: 1rem; opacity: .5; }
.search-input {
  flex: 1; max-width: 260px;
  padding: 8px 14px; border: 1px solid var(--border-card); border-radius: 20px;
  font-size: .88rem; outline: none; font-family: var(--font-body);
  background: var(--bg-card); color: var(--text-primary);
}
.search-input:focus { border-color: var(--color-primary); }
.search-clear { background: none; border: none; font-size: 1.2rem; cursor: pointer; color: var(--text-hint); padding: 0 4px; }
.search-hint { font-size: .8rem; color: var(--color-primary); white-space: nowrap; }

.kg-actions { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
.layout-btn {
  padding: 7px 14px; border-radius: 16px; border: 1px solid var(--border-card);
  background: var(--bg-card); color: var(--text-secondary); font-size: .82rem;
  cursor: pointer; transition: all .2s; font-family: var(--font-body);
}
.layout-btn:hover { border-color: var(--color-primary); color: var(--color-primary); }
.layout-btn.active { background: var(--color-primary); color: #fff; border-color: var(--color-primary); }
.export-btn {
  padding: 7px 16px; border-radius: 16px; border: 1px solid var(--color-accent);
  background: var(--bg-card); color: var(--color-accent); font-size: .82rem;
  cursor: pointer; transition: all .2s; font-family: var(--font-body);
}
.export-btn:hover { background: var(--color-accent); color: #fff; }

.kg-hint {
  font-size: .82rem; color: var(--color-accent); margin-bottom: 8px;
  display: flex; align-items: center; gap: 8px;
}
.hint-clear { background: none; border: none; color: var(--color-primary); cursor: pointer; text-decoration: underline; font-size: .82rem; }

.kg-canvas { width: 100%; height: 600px; border-radius: var(--radius-lg); border: 1px solid var(--border-card); background: var(--bg-card); }

/* Modal */
.modal-overlay { position: fixed; inset: 0; z-index: 1000; background: rgba(0,0,0,.45); display: flex; align-items: center; justify-content: center; animation: fadeIn .2s ease; }
.modal-card { background: #fff; border-radius: var(--radius-lg); padding: 32px; max-width: 420px; width: 90vw; position: relative; box-shadow: 0 16px 48px rgba(0,0,0,.18); animation: slideUp .25s ease; }
.modal-close { position: absolute; top: 12px; right: 16px; background: none; border: none; font-size: 1.5rem; cursor: pointer; color: var(--text-hint); line-height: 1; }
.modal-img { width: 100%; max-height: 180px; object-fit: contain; border-radius: var(--radius-sm); background: var(--bg-page); margin-bottom: 16px; }
.modal-title { font-size: 1.2rem; font-weight: 700; color: var(--text-primary); margin-bottom: 16px; }
.modal-meta { display: flex; flex-direction: column; gap: 8px; margin-bottom: 20px; }
.meta-row { display: flex; justify-content: space-between; font-size: .9rem; }
.meta-label { color: var(--text-hint); }
.meta-value { color: var(--text-primary); font-weight: 500; }
.meta-value.price { color: var(--color-accent); font-weight: 700; }
.meta-brief { font-size: .84rem; color: var(--text-secondary); margin-top: 4px; line-height: 1.6; }
.modal-btn { width: 100%; text-align: center; }

@keyframes fadeIn { from { opacity: 0 } to { opacity: 1 } }
@keyframes slideUp { from { opacity: 0; transform: translateY(24px) } to { opacity: 1; transform: translateY(0) } }
</style>
