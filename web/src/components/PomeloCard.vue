<script setup>
import { computed } from 'vue'

const props = defineProps({
  item: { type: Object, required: true }
})

const tagList = computed(() => {
  if (!props.item.tags) return []
  return props.item.tags.split(',').filter(Boolean).slice(0, 3)
})
</script>

<template>
  <div class="pomelo-card card" role="link" tabindex="0" @click="$router.push('/products/' + item.id)" @keydown.enter="$router.push('/products/' + item.id)" @keydown.space.prevent="$router.push('/products/' + item.id)">
    <div class="card-img">
      <img :src="item.imageUrl || '/placeholder.svg'" :alt="item.pomeloName" loading="lazy" @error="e => e.target.src = '/placeholder.svg'" />
      <span v-if="item.stockStatus === 0" class="stock-badge">售罄</span>
    </div>
    <div class="card-body">
      <h3 class="card-title">{{ item.pomeloName }}</h3>
      <p class="card-origin">{{ item.origin }}</p>
      <div class="card-tags" v-if="tagList.length">
        <span class="tag" v-for="t in tagList" :key="t">{{ t }}</span>
      </div>
      <div class="card-footer">
        <span class="card-price">{{ item.priceRange }}</span>
        <span class="card-arrow">→</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.pomelo-card { cursor: pointer; }
.card-img {
  position: relative; width: 100%; height: 200px; overflow: hidden;
  background: var(--bg-image-placeholder);
}
.card-img img { width: 100%; height: 100%; object-fit: cover; }
.stock-badge {
  position: absolute; top: 8px; right: 8px;
  padding: 2px 8px; border-radius: 4px; background: rgba(0,0,0,.5); color: #fff; font-size: .75rem;
}
.card-body { padding: 14px; }
.card-title { font-size: .95rem; font-weight: 700; margin-bottom: 4px; color: var(--text-primary); }
.card-origin { font-size: .78rem; color: var(--text-hint); margin-bottom: 8px; }
.card-tags { display: flex; gap: 4px; flex-wrap: wrap; margin-bottom: 10px; }
.card-footer { display: flex; align-items: center; justify-content: space-between; }
.card-price { font-size: .9rem; font-weight: 700; color: var(--color-accent); }
.card-arrow { font-size: 18px; color: var(--text-hint); transition: transform .2s; }
.pomelo-card:hover .card-arrow { transform: translateX(4px); color: var(--color-primary); }
</style>
