<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api/request'
import PomeloCard from '../components/PomeloCard.vue'

const router = useRouter()
const featured = ref([])
const loading = ref(true)
const stats = ref({ productCount: 0, recommendCount: 0 })
const statsEl = ref(null)
let observer = null

const categories = [
  { name: '沙田柚', icon: '🍐', desc: '清甜多汁，梅州金柚经典', color: '#d4a843' },
  { name: '蜜柚', icon: '🍊', desc: '酸甜可口，红肉诱人', color: '#e8684a' },
  { name: '嘉应茶', icon: '🍵', desc: '客家单丛，高山韵味', color: '#38a169' },
  { name: '客都米', icon: '🍚', desc: '富硒丝苗，世界长寿乡', color: '#c4a050' },
]

const displayStats = ref({ productCount: 0, recommendCount: 0 })

function animateNumbers() {
  const duration = 1500
  const start = performance.now()
  const from = { productCount: 0, recommendCount: 0 }
  const to = { ...stats.value }
  function tick(now) {
    const progress = Math.min((now - start) / duration, 1)
    const ease = 1 - Math.pow(1 - progress, 3)
    displayStats.value.productCount = Math.floor(ease * (to.productCount - from.productCount) + from.productCount)
    displayStats.value.recommendCount = Math.floor(ease * (to.recommendCount - from.recommendCount) + from.recommendCount)
    if (progress < 1) requestAnimationFrame(tick)
  }
  requestAnimationFrame(tick)
}

onMounted(async () => {
  try {
    const [feat, st] = await Promise.all([
      api.getFeaturedProducts(),
      api.getPublicStats()
    ])
    featured.value = feat
    stats.value = st
  } catch {}
  loading.value = false

  // IntersectionObserver for stats animation
  if (statsEl.value) {
    observer = new IntersectionObserver((entries) => {
      if (entries[0].isIntersecting) {
        animateNumbers()
        observer.disconnect()
      }
    }, { threshold: 0.5 })
    observer.observe(statsEl.value)
  }
})

onUnmounted(() => { observer?.disconnect() })
</script>

<template>
  <div class="home">
    <!-- Hero -->
    <section class="hero">
      <div class="hero-bg"></div>
      <div class="hero-content container">
        <div class="hero-badge anim-fade-up">
          <span class="badge-dot"></span>梅州·世界客都
        </div>
        <h1 class="hero-title anim-fade-up" style="animation-delay:.1s">
          客都智农<br/>梅州<span class="hero-hl">特色农产品</span>智能推荐
        </h1>
        <p class="hero-desc anim-fade-up" style="animation-delay:.2s">
          金柚 · 嘉应茶 · 客都米 — AI 驱动的梅州特产推荐系统，答几道题，找到最适合你的那一款
        </p>
        <div class="hero-actions anim-fade-up" style="animation-delay:.3s">
          <button class="btn btn-accent btn-lg pulse-cta" @click="router.push('/quiz')">
            开始智能推荐
          </button>
          <button class="btn btn-outline btn-lg" @click="router.push('/products')">
            浏览产品库
          </button>
        </div>
      </div>
    </section>

    <!-- Stats Counter -->
    <section ref="statsEl" class="stats-section container">
      <div class="stats-grid">
        <div class="stat-card">
          <span class="stat-num">{{ displayStats.productCount }}+</span>
          <span class="stat-label">款梅州特产</span>
        </div>
        <div class="stat-card">
          <span class="stat-num">{{ displayStats.recommendCount }}+</span>
          <span class="stat-label">次智能推荐</span>
        </div>
        <div class="stat-card">
          <span class="stat-num">4</span>
          <span class="stat-label">大核心品类</span>
        </div>
      </div>
    </section>

    <!-- Category Navigation -->
    <section class="section container">
      <div class="section-head">
        <h2 class="section-title">📂 按品类浏览</h2>
      </div>
      <div class="cat-grid">
        <router-link v-for="cat in categories" :key="cat.name" :to="'/products?category=' + encodeURIComponent(cat.name)" class="cat-card card">
          <span class="cat-icon">{{ cat.icon }}</span>
          <div class="cat-info">
            <h3 class="cat-name">{{ cat.name }}</h3>
            <p class="cat-desc">{{ cat.desc }}</p>
          </div>
          <span class="cat-arrow">→</span>
        </router-link>
      </div>
    </section>

    <!-- Features -->
    <section class="features container">
      <div class="feature-item anim-fade-up">
        <span class="feature-icon">🤖</span>
        <h3>AI 智能推荐</h3>
        <p>回答几道选择题，AI 精准匹配最适合你的梅州特产</p>
      </div>
      <div class="feature-item anim-fade-up" style="animation-delay:.1s">
        <span class="feature-icon">🌿</span>
        <h3>产地直选</h3>
        <p>金柚·嘉应茶·客都米，全部来自梅州核心产区</p>
      </div>
      <div class="feature-item anim-fade-up" style="animation-delay:.2s">
        <span class="feature-icon">📦</span>
        <h3>场景化推荐</h3>
        <p>送礼/自用/商务/节日，多种场景精准匹配</p>
      </div>
    </section>

    <!-- Featured Products -->
    <section class="section container">
      <div class="section-head">
        <h2 class="section-title">🌟 精选推荐</h2>
        <router-link to="/products" class="section-more">查看全部 →</router-link>
      </div>

      <div v-if="loading" class="skeleton-grid">
        <div class="skeleton" style="height:200px" v-for="i in 3" :key="i"></div>
      </div>

      <div v-else-if="featured.length" class="product-grid">
        <PomeloCard v-for="item in featured" :key="item.id" :item="item" />
      </div>

      <div v-else class="empty">
        <p>暂无产品，请通过管理后台添加</p>
      </div>
    </section>

    <!-- Hakka Culture -->
    <section class="hakka-culture">
      <div class="container hakka-grid">
        <div class="hakka-text">
          <span class="hakka-badge">🏯 客家文化</span>
          <h2>千年客家，百年金柚</h2>
          <p>梅州是世界客都，客家围龙屋、客家娘酒、客家山歌等非遗文化源远流长。梅州金柚种植始于清代，百年传承造就了皮薄肉厚、清甜多汁的优质金柚。</p>
          <p>嘉应茶可追溯至唐代，西岩山高山茶园云雾缭绕，单丛茶条索紧结、汤色橙黄明亮。客都米产自世界长寿乡蕉岭，富硒土壤孕育出粒粒晶莹的丝苗米。</p>
        </div>
        <div class="hakka-visual">
          <div class="hakka-circle"></div>
          <div class="hakka-circle sm"></div>
        </div>
      </div>
    </section>

    <!-- CTA -->
    <section class="cta-section">
      <div class="container">
        <h2>不确定选哪款？让 AI 帮你挑</h2>
        <p>花 1 分钟答题，获得专属梅州特产推荐</p>
        <button class="btn btn-accent btn-lg" @click="router.push('/quiz')">开始答题</button>
      </div>
    </section>

    <footer class="footer">
      <div class="container">
        <p>&copy; 2024 客都智农 · 梅州嘉应学院创新项目</p>
      </div>
    </footer>
  </div>
</template>

<style scoped>
.hero {
  position: relative; min-height: 85vh; display: flex; align-items: center;
  overflow: hidden;
}
.hero-bg {
  position: absolute; inset: 0;
  background:
    radial-gradient(circle at 20% 30%, rgba(212,168,67,0.08) 0%, transparent 50%),
    radial-gradient(circle at 80% 70%, rgba(232,104,74,0.06) 0%, transparent 50%),
    var(--bg-hero);
}
.hero-bg::after {
  content: ''; position: absolute; right: -10%; top: 50%; transform: translateY(-50%);
  width: 400px; height: 400px; border-radius: 50%;
  background: radial-gradient(circle, rgba(232,104,74,.08), transparent 70%);
}
.hero-content { position: relative; z-index: 1; text-align: center; padding: 60px 0; }
.hero-badge {
  display: inline-flex; align-items: center; gap: 8px;
  padding: 6px 16px; border-radius: 20px; background: rgba(255,255,255,.8);
  font-size: .82rem; color: var(--text-secondary); margin-bottom: 24px;
  border: 1px solid var(--border-light);
}
.badge-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--color-accent); }
.hero-title {
  font-size: 2.8rem; font-weight: 900; line-height: 1.25; color: var(--text-primary); margin-bottom: 18px;
}
.hero-hl {
  background: linear-gradient(180deg, transparent 55%, var(--color-accent-light) 55%);
  padding: 0 4px;
}
.hero-desc {
  font-size: 1.05rem; color: var(--text-secondary); max-width: 460px;
  margin: 0 auto 36px; line-height: 1.7;
}
.hero-actions { display: flex; justify-content: center; gap: 16px; flex-wrap: wrap; }

/* Stats */
.stats-section { padding: 40px 0 50px; }
.stats-grid {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px;
}
.stat-card {
  text-align: center; padding: 28px 20px; border-radius: var(--radius-md);
  background: var(--bg-card); border: 1px solid var(--border-card);
  transition: box-shadow .3s;
}
.stat-card:hover { box-shadow: var(--shadow-md); }
.stat-num {
  display: block; font-size: 2.2rem; font-weight: 900;
  background: linear-gradient(135deg, var(--color-primary), var(--color-accent));
  -webkit-background-clip: text; -webkit-text-fill-color: transparent;
  background-clip: text; line-height: 1.2;
}
.stat-label { font-size: .88rem; color: var(--text-hint); margin-top: 4px; display: block; }

/* Category Cards */
.cat-grid {
  display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px;
}
.cat-card {
  display: flex; align-items: center; gap: 14px; padding: 18px 20px;
  cursor: pointer; text-decoration: none;
}
.cat-icon { font-size: 2rem; flex-shrink: 0; }
.cat-info { flex: 1; min-width: 0; }
.cat-name { font-size: .95rem; font-weight: 700; color: var(--text-primary); margin-bottom: 2px; }
.cat-desc { font-size: .78rem; color: var(--text-hint); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.cat-arrow { color: var(--color-primary); font-size: 1.1rem; flex-shrink: 0; transition: transform .2s; }
.cat-card:hover .cat-arrow { transform: translateX(4px); }

/* Features */
.features {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 24px;
  padding-top: 60px; padding-bottom: 60px;
}
.feature-item { text-align: center; padding: 24px; }
.feature-icon { font-size: 40px; display: block; margin-bottom: 12px; }
.feature-item h3 { font-size: 1rem; margin-bottom: 6px; }
.feature-item p { font-size: .85rem; color: var(--text-secondary); }

/* Section */
.section { padding: 48px 0; }
.section-head { display: flex; align-items: baseline; justify-content: space-between; margin-bottom: 20px; }
.section-title { font-size: 1.25rem; font-weight: 700; }
.section-more { font-size: .88rem; color: var(--color-primary); font-weight: 600; text-decoration: none; }

.product-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px; }
.skeleton-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px; }
.empty { text-align: center; padding: 40px; color: var(--text-hint); }

/* Hakka Culture */
.hakka-culture {
  padding: 60px 0; margin-top: 20px;
  background: linear-gradient(135deg, rgba(212,168,67,0.05), rgba(232,104,74,0.04));
  border-top: 1px solid var(--border-light); border-bottom: 1px solid var(--border-light);
}
.hakka-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 40px; align-items: center; }
.hakka-text { }
.hakka-badge {
  display: inline-block; padding: 4px 14px; border-radius: 20px;
  background: var(--color-primary-light); color: var(--color-primary); font-weight: 600;
  font-size: .82rem; margin-bottom: 12px;
}
.hakka-text h2 { font-size: 1.5rem; margin-bottom: 14px; font-weight: 800; }
.hakka-text p { font-size: .92rem; color: var(--text-secondary); line-height: 1.8; margin-bottom: 10px; }

.hakka-visual { position: relative; height: 240px; display: flex; align-items: center; justify-content: center; }
.hakka-circle {
  width: 200px; height: 200px; border-radius: 50%;
  background: conic-gradient(from 0deg, var(--color-primary) 0deg, var(--color-accent-light) 120deg, var(--color-primary-light) 240deg, var(--color-primary) 360deg);
  opacity: .25; animation: rotate-slow 20s linear infinite;
}
.hakka-circle.sm { width: 120px; height: 120px; position: absolute; opacity: .18; animation-direction: reverse; animation-duration: 14s; }
@keyframes rotate-slow { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }

/* CTA */
.cta-section {
  text-align: center; padding: 60px 20px;
  background: var(--bg-image-placeholder);
  margin-top: 20px;
}
.cta-section h2 { font-size: 1.5rem; margin-bottom: 8px; }
.cta-section p { color: var(--text-secondary); margin-bottom: 24px; }

.footer { text-align: center; padding: 30px 0; color: var(--text-hint); font-size: .82rem; border-top: 1px solid var(--border-light); margin-top: 20px; }

@media (max-width: 768px) {
  .hero-title { font-size: 2rem; }
  .hero-desc { font-size: .95rem; }
  .features { grid-template-columns: 1fr; }
  .product-grid { grid-template-columns: 1fr 1fr; }
  .cat-grid { grid-template-columns: 1fr 1fr; }
  .hakka-grid { grid-template-columns: 1fr; }
  .hakka-visual { display: none; }
  .stats-grid { grid-template-columns: repeat(3, 1fr); gap: 10px; }
  .stat-num { font-size: 1.6rem; }
}
@media (max-width: 480px) {
  .product-grid { grid-template-columns: 1fr; }
  .cat-grid { grid-template-columns: 1fr; }
  .stats-grid { grid-template-columns: repeat(2, 1fr); }
  .stats-grid .stat-card:last-child { grid-column: span 2; }
}
</style>
