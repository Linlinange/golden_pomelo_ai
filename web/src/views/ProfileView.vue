<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import { api } from '../api/request'

const router = useRouter()
const user = useUserStore()
const history = ref([])
const loading = ref(true)

onMounted(async () => {
  if (!user.isLogin) { router.push('/login'); return }
  try {
    const records = await api.getHistory()
    for (const r of records) {
      try {
        const ids = JSON.parse(r.recommendProductIds || '[]')
        r.productNames = []
        for (const pid of ids) {
          try {
            const prod = await api.getProduct(pid)
            r.productNames.push({ id: pid, name: prod.pomeloName || '产品 #' + pid })
          } catch {
            r.productNames.push({ id: pid, name: '产品 #' + pid })
          }
        }
      } catch { r.productNames = [] }
    }
    history.value = records
  } catch {} finally { loading.value = false }
})
</script>

<template>
  <div class="page container profile-page">
    <div class="profile-header">
      <div class="avatar">🍐</div>
      <h1>{{ user.nickname }}</h1>
      <p class="phone">{{ user.userId ? '已认证用户' : '' }}</p>
      <button class="btn btn-outline btn-sm" @click="confirm('确认退出登录？') && (user.logout(), router.push('/'))">退出登录</button>
    </div>

    <div class="section">
      <h2 class="section-title">📋 推荐历史</h2>

      <div v-if="loading" class="skeleton-list">
        <div class="skeleton" style="height:80px" v-for="i in 3" :key="i"></div>
      </div>

      <div v-else-if="history.length" class="history-list">
        <div v-for="record in history" :key="record.id" class="history-card card">
          <div class="hc-time">{{ record.createTime ? new Date(record.createTime).toLocaleDateString() : '' }}</div>
          <div class="hc-products">
            <span v-for="item in (record.productNames || [])" :key="item.id"
              class="hc-tag" @click="router.push('/products/' + item.id)">
              {{ item.name }}
            </span>
          </div>
          <div v-if="!record.productNames || !record.productNames.length" class="hc-empty">无推荐产品记录</div>
        </div>
      </div>

      <div v-else class="empty">暂无推荐记录，去答个题试试？<br/><br/>
        <button class="btn btn-accent" @click="router.push('/quiz')">🍊 开始答题</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.profile-page { max-width: 600px; padding-top: 100px; }
.profile-header { text-align: center; margin-bottom: 40px; }
.avatar {
  width: 72px; height: 72px; border-radius: 50%; background: var(--color-primary-light);
  display: flex; align-items: center; justify-content: center; font-size: 36px;
  margin: 0 auto 12px;
}
.profile-header h1 { font-size: 1.3rem; }
.phone { color: var(--text-hint); font-size: .85rem; margin-bottom: 12px; }

.section-title { font-size: 1.1rem; margin-bottom: 16px; }

.history-list { display: flex; flex-direction: column; gap: 12px; }
.history-card { padding: 16px; }
.hc-time { font-size: .78rem; color: var(--text-hint); margin-bottom: 8px; }
.hc-products { display: flex; gap: 8px; flex-wrap: wrap; }
.hc-tag {
  padding: 4px 12px; border-radius: 20px; background: var(--color-primary-light);
  color: var(--color-primary); font-size: .82rem; font-weight: 500; cursor: pointer;
}
.hc-tag:hover { background: var(--color-primary); color: #fff; }
.hc-empty { color: var(--text-hint); font-size: .82rem; }
.skeleton-list { display: flex; flex-direction: column; gap: 12px; }
.empty { text-align: center; padding: 40px 0; color: var(--text-hint); }
</style>
