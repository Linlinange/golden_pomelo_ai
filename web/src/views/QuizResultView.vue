<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useQuizStore } from '../stores/quiz'
import SharePoster from '../components/SharePoster.vue'

const router = useRouter()
const quiz = useQuizStore()
const showPoster = ref(false)

onMounted(() => {
  if (!quiz.result) router.replace('/quiz')
})

function goProduct(id) { router.push('/products/' + id) }
function retry() { quiz.reset(); router.push('/quiz') }
</script>

<template>
  <div class="page container result-page" v-if="quiz.result">
    <div class="result-header anim-fade-up">
      <span class="result-badge">🎉 你的专属推荐</span>
      <h1 v-if="quiz.result.recommendations?.length">为你找到 {{ quiz.result.recommendations.length }} 款好产品</h1>
      <h1 v-else>暂无匹配推荐</h1>
      <p v-if="quiz.result.recommendations?.length">根据你的偏好，以下产品最适合你</p>
      <p v-else>试试调整你的选择，我们帮你找到更合适的产品</p>
    </div>

    <!-- Empty State -->
    <div v-if="!quiz.result.recommendations?.length" class="empty-state anim-fade-up">
      <div class="empty-icon">🔍</div>
      <p>当前偏好组合暂未匹配到产品，换个角度试试？</p>
      <button class="btn btn-accent btn-lg" @click="retry" style="margin-top:20px">🔄 重新答题</button>
    </div>

    <!-- Results List -->
    <div v-else class="result-list">
      <div v-for="(item, i) in quiz.result.recommendations" :key="item.productId"
        class="result-card card anim-fade-up" :style="{ animationDelay: i * 0.12 + 's' }">
        <div class="rank-badge" :class="'rank-' + (i + 1)">{{ i + 1 }}</div>
        <router-link :to="'/products/' + item.productId" class="rc-img">
          <img :src="item.imageUrl || '/placeholder.png'" :alt="item.productName" />
        </router-link>
        <div class="rc-body">
          <router-link :to="'/products/' + item.productId" class="rc-name">{{ item.productName }}</router-link>
          <p class="rc-origin">📍 {{ item.origin }}</p>
          <div class="rc-score">
            <span class="score-bar" :style="{ width: (item.matchScore || 0) * 10 + '%' }"></span>
            <span class="score-text">匹配度 {{ item.matchScore || '0' }} 分</span>
          </div>
          <p class="rc-reason" v-if="item.reason">"{{ item.reason }}"</p>
          <div class="rc-footer">
            <span class="rc-price">{{ item.priceRange }}</span>
            <button class="btn btn-primary btn-sm" @click="goProduct(item.productId)">查看详情</button>
          </div>
        </div>
      </div>
    </div>

    <div v-if="quiz.result.recommendations?.length" class="result-actions anim-fade-up">
      <button class="btn btn-accent btn-lg" @click="retry">🔄 重新答题</button>
      <button class="btn btn-outline btn-lg" @click="router.push('/products')">浏览更多产品</button>
      <button class="btn btn-primary btn-lg" @click="showPoster = true">📸 生成分享海报</button>
    </div>

    <!-- Share Poster Modal -->
    <Teleport to="body">
      <SharePoster v-if="showPoster" :recommendations="quiz.result.recommendations" @close="showPoster = false" />
    </Teleport>
  </div>
</template>

<style scoped>
.result-page { max-width: 720px; padding-top: 90px; padding-bottom: 60px; }

.result-header { text-align: center; margin-bottom: 36px; }
.result-badge {
  display: inline-block; padding: 4px 16px; border-radius: 20px;
  background: var(--color-accent-light); color: var(--color-accent); font-weight: 600; font-size: .88rem; margin-bottom: 16px;
}
.result-header h1 { font-size: 1.6rem; margin-bottom: 6px; }
.result-header p { color: var(--text-secondary); }

.result-list { display: flex; flex-direction: column; gap: 20px; }

.result-card {
  display: flex; gap: 20px; padding: 20px; position: relative;
}
.rank-badge {
  position: absolute; top: -10px; left: -10px;
  width: 32px; height: 32px; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  font-size: .85rem; font-weight: 700; color: var(--bg-card);
}
.rank-1 { background: var(--color-accent); }
.rank-2 { background: var(--color-primary); }
.rank-3 { background: var(--color-primary-dark); }

.rc-img {
  width: 140px; height: 140px; border-radius: var(--radius-sm); overflow: hidden;
  flex-shrink: 0; background: var(--bg-image-placeholder);
}
.rc-img img { width: 100%; height: 100%; object-fit: cover; }

.rc-body { flex: 1; }
.rc-name { font-size: 1.1rem; font-weight: 700; cursor: pointer; margin-bottom: 4px; }
.rc-name:hover { color: var(--color-primary); }
.rc-origin { font-size: .82rem; color: var(--text-hint); margin-bottom: 10px; }

.rc-score {
  height: 8px; background: var(--border-light); border-radius: 4px;
  margin-bottom: 4px; position: relative;
}
.score-bar {
  height: 100%; background: linear-gradient(90deg, var(--color-primary), var(--color-accent));
  border-radius: 4px; transition: width 1s var(--ease-out);
}
.score-text { font-size: .75rem; color: var(--text-hint); }

.rc-reason { font-size: .85rem; color: var(--text-secondary); font-style: italic; margin: 8px 0; }
.rc-footer { display: flex; align-items: center; justify-content: space-between; margin-top: 8px; }
.rc-price { font-size: 1rem; font-weight: 700; color: var(--color-accent); }

.result-actions {
  display: flex; justify-content: center; gap: 16px; margin-top: 40px;
  flex-wrap: wrap;
}

.empty-state { text-align: center; padding: 40px 0; }
.empty-icon { font-size: 3rem; margin-bottom: 16px; }
.empty-state p { color: var(--text-secondary); font-size: 1rem; }

@media (max-width: 480px) {
  .result-card { flex-direction: column; }
  .rc-img { width: 100%; height: 180px; }
}
</style>
