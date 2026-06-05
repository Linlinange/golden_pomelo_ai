<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../api/request'
import PomeloCard from '../components/PomeloCard.vue'

const route = useRoute()
const products = ref([])
const loading = ref(true)
const currentPage = ref(1)
const total = ref(0)
const activeCategory = ref('')
const keyword = ref('')
const sortBy = ref('default')

const categories = ref([{ value: '', label: '全部' }])
const sortOptions = [
  { value: 'default', label: '默认排序' },
  { value: 'popular', label: '最受欢迎' },
  { value: 'price', label: '价格升序' },
  { value: 'newest', label: '最新上架' },
]

let debounceTimer = null

async function loadCategories() {
  try {
    const cats = await api.getCategories()
    if (cats && cats.length) {
      categories.value = [{ value: '', label: '全部' }, ...cats.map(c => ({ value: c, label: c }))]
    }
  } catch {}
}

async function fetchProducts() {
  loading.value = true
  try {
    const params = { page: currentPage.value, size: 12 }
    if (activeCategory.value) params.category = activeCategory.value
    if (keyword.value) params.keyword = keyword.value
    if (sortBy.value !== 'default') params.sort = sortBy.value
    const data = await api.getProducts(params)
    products.value = data.records || []
    total.value = data.total || 0
  } catch {} finally { loading.value = false }
}

function selectCategory(cat) { activeCategory.value = cat; currentPage.value = 1; fetchProducts() }
function setSort(s) { sortBy.value = s; currentPage.value = 1; fetchProducts() }
function search() { currentPage.value = 1; fetchProducts() }
function clearAll() {
  activeCategory.value = ''
  keyword.value = ''
  sortBy.value = 'default'
  currentPage.value = 1
  fetchProducts()
}

const hasFilters = () => activeCategory.value || keyword.value || sortBy.value !== 'default'

// Debounced keyword search
watch(keyword, () => {
  clearTimeout(debounceTimer)
  debounceTimer = setTimeout(() => { currentPage.value = 1; fetchProducts() }, 350)
})

// Listen for URL query params (from homepage category links)
onMounted(() => {
  loadCategories()
  if (route.query.category) activeCategory.value = route.query.category
  fetchProducts()
})

// Watch route query changes
watch(() => route.query.category, (val) => {
  if (val) { activeCategory.value = val; fetchProducts() }
})
</script>

<template>
  <div class="page container">
    <div class="page-header">
      <h1>产品库</h1>
      <p>来自梅州核心产区的金柚 · 嘉应茶 · 客都米</p>
    </div>

    <!-- Search + Categories -->
    <div class="toolbar">
      <div class="categories">
        <button v-for="cat in categories" :key="cat.value"
          class="cat-btn" :class="{ active: activeCategory === cat.value }"
          @click="selectCategory(cat.value)">{{ cat.label }}</button>
      </div>
      <div class="search-box">
        <input v-model="keyword" @keyup.enter="search" placeholder="搜索产品..." class="form-input search-input" />
        <button class="btn btn-primary btn-sm" @click="search">搜索</button>
      </div>
    </div>

    <!-- Sort + Clear -->
    <div class="sort-bar">
      <div class="sort-group">
        <span class="sort-label">排序：</span>
        <button v-for="opt in sortOptions" :key="opt.value"
          class="sort-btn" :class="{ active: sortBy === opt.value }"
          @click="setSort(opt.value)">{{ opt.label }}</button>
      </div>
      <button v-if="hasFilters()" class="clear-btn" @click="clearAll">清除筛选</button>
    </div>

    <!-- Grid -->
    <div v-if="loading" class="skeleton-grid">
      <div class="skeleton" style="height:320px" v-for="i in 6" :key="i"></div>
    </div>
    <div v-else-if="products.length" class="product-grid">
      <PomeloCard v-for="item in products" :key="item.id" :item="item" />
    </div>
    <div v-else class="empty">
      <template v-if="keyword || activeCategory">没有找到匹配的产品</template>
      <template v-else>暂无产品</template>
      <br />
      <button class="btn btn-primary btn-sm" style="margin-top:12px" @click="clearAll">查看全部产品</button>
    </div>
  </div>
</template>

<style scoped>
.page-header { text-align: center; padding: 40px 0 24px; }
.page-header h1 { font-size: 1.8rem; margin-bottom: 6px; }
.page-header p { color: var(--text-secondary); }

.toolbar { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 16px; margin-bottom: 12px; }
.categories { display: flex; gap: 8px; flex-wrap: wrap; }
.cat-btn {
  padding: 6px 18px; border-radius: 20px; border: 1.5px solid var(--border-light);
  background: var(--bg-card); font-size: .85rem; font-weight: 500; color: var(--text-secondary); cursor: pointer;
  transition: all .2s; font-family: var(--font-body);
}
.cat-btn.active, .cat-btn:hover { border-color: var(--color-primary); color: var(--color-primary); background: var(--color-primary-light); }
.search-box { display: flex; gap: 8px; }
.search-input { width: 200px; }

/* Sort */
.sort-bar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 24px; flex-wrap: wrap; gap: 10px; }
.sort-group { display: flex; align-items: center; gap: 6px; }
.sort-label { font-size: .85rem; color: var(--text-hint); }
.sort-btn {
  padding: 4px 14px; border-radius: 14px; border: 1px solid var(--border-light);
  background: var(--bg-card); font-size: .82rem; color: var(--text-secondary); cursor: pointer;
  transition: all .2s; font-family: var(--font-body);
}
.sort-btn.active { background: var(--color-primary); color: #fff; border-color: var(--color-primary); }
.sort-btn:hover:not(.active) { border-color: var(--color-primary); color: var(--color-primary); }
.clear-btn {
  padding: 4px 14px; border: none; background: none; font-size: .82rem;
  color: var(--color-accent); cursor: pointer; text-decoration: underline; font-family: var(--font-body);
}

.product-grid {
  display: grid; grid-template-columns: repeat(4, 1fr); gap: 20px;
}
.skeleton-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 20px; }
.empty { text-align: center; padding: 60px; color: var(--text-hint); }

@media (max-width: 900px) { .product-grid, .skeleton-grid { grid-template-columns: repeat(2, 1fr); } }
@media (max-width: 480px) {
  .product-grid, .skeleton-grid { grid-template-columns: 1fr; }
  .toolbar { flex-direction: column; align-items: stretch; }
  .search-box { width: 100%; }
  .search-input { flex: 1; }
}
</style>
