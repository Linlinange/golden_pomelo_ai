<script setup>
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '../stores/user'

const router = useRouter()
const route = useRoute()
const user = useUserStore()
const menuOpen = ref(false)

const isHome = computed(() => route.path === '/')
const isTransparent = computed(() => isHome.value)

function toggleMenu() { menuOpen.value = !menuOpen.value }
function closeMenu() { menuOpen.value = false }
function onNavClick(fn) { closeMenu(); fn?.() }
</script>

<template>
  <header class="header" :class="{ transparent: isTransparent }">
    <div class="header-inner container">
      <router-link to="/" class="logo" @click="closeMenu">
        <span class="logo-icon">🏠</span>
        <span class="logo-text">客都智农</span>
      </router-link>

      <!-- Desktop nav -->
      <nav class="nav">
        <router-link to="/products" class="nav-link">产品库</router-link>
        <router-link to="/knowledge-graph" class="nav-link">知识图谱</router-link>
        <router-link to="/quiz" class="nav-link">AI 智荐</router-link>
        <router-link v-if="user.isAdmin" to="/admin" class="nav-link">管理后台</router-link>
        <template v-if="user.isLogin">
          <router-link to="/profile" class="nav-link">{{ user.nickname }}</router-link>
          <button class="nav-link nav-btn" @click="user.logout(); router.push('/')">退出</button>
        </template>
        <template v-else>
          <router-link to="/login" class="nav-link nav-btn">登录</router-link>
        </template>
      </nav>

      <!-- Hamburger button (mobile only) -->
      <button class="hamburger" @click="toggleMenu" :aria-expanded="menuOpen" aria-label="菜单">
        <span></span><span></span><span></span>
      </button>
    </div>

    <!-- Mobile drawer -->
    <Transition name="drawer">
      <div v-if="menuOpen" class="drawer-overlay" @click.self="closeMenu">
        <nav class="drawer">
          <div class="drawer-head">
            <span class="drawer-title">客都智农</span>
            <button class="drawer-close" @click="closeMenu">&times;</button>
          </div>
          <router-link to="/products" class="drawer-link" @click="closeMenu">🍐 产品库</router-link>
          <router-link to="/knowledge-graph" class="drawer-link" @click="closeMenu">🔗 知识图谱</router-link>
          <router-link to="/quiz" class="drawer-link" @click="closeMenu">🤖 AI 智荐</router-link>
          <router-link v-if="user.isAdmin" to="/admin" class="drawer-link" @click="closeMenu">⚙️ 管理后台</router-link>
          <div class="drawer-divider"></div>
          <template v-if="user.isLogin">
            <router-link to="/profile" class="drawer-link" @click="closeMenu">👤 {{ user.nickname }}</router-link>
            <button class="drawer-link drawer-btn" @click="onNavClick(() => { user.logout(); router.push('/') })">退出登录</button>
          </template>
          <template v-else>
            <router-link to="/login" class="drawer-link drawer-btn" @click="closeMenu">登录</router-link>
          </template>
        </nav>
      </div>
    </Transition>
  </header>
</template>

<style scoped>
.header {
  position: fixed; top: 0; left: 0; right: 0; z-index: 100;
  background: rgba(255,255,255,.92); backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--border-light);
  transition: all .3s var(--ease-out);
}
.header.transparent {
  background: transparent; backdrop-filter: none; border-bottom-color: transparent;
}
.header-inner {
  display: flex; align-items: center; justify-content: space-between;
  height: 56px;
}
.logo { display: flex; align-items: center; gap: 8px; text-decoration: none; }
.logo-icon { font-size: 28px; }
.logo-text { font-size: 1.15rem; font-weight: 700; color: var(--text-primary); font-family: var(--font-heading); }

.nav { display: flex; align-items: center; gap: 24px; }
.nav-link {
  font-size: .88rem; font-weight: 500; color: var(--text-secondary); cursor: pointer;
  transition: color .2s; text-decoration: none;
}
.nav-link:hover, .nav-link.router-link-active { color: var(--color-primary); }
.nav-btn {
  padding: 6px 16px; border-radius: var(--radius-sm); border: none;
  background: var(--color-primary); color: var(--bg-card);
  font-family: var(--font-body); font-size: .88rem; font-weight: 500; cursor: pointer;
}
.nav-btn:hover { background: var(--color-primary-dark); }

/* Hamburger */
.hamburger {
  display: none; flex-direction: column; gap: 4px; background: none; border: none;
  cursor: pointer; padding: 4px; z-index: 110;
}
.hamburger span { width: 22px; height: 2px; background: var(--text-primary); border-radius: 1px; transition: all .2s; }

/* Drawer */
.drawer-overlay {
  position: fixed; inset: 0; z-index: 105; background: rgba(0,0,0,.35);
}
.drawer {
  position: fixed; top: 0; right: 0; bottom: 0; width: 280px; max-width: 85vw;
  background: var(--bg-card); padding: 20px; display: flex; flex-direction: column; gap: 6px;
  box-shadow: -4px 0 24px rgba(0,0,0,.12); overflow-y: auto;
}
.drawer-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.drawer-title { font-size: 1.1rem; font-weight: 700; color: var(--text-primary); font-family: var(--font-heading); }
.drawer-close { background: none; border: none; font-size: 1.6rem; cursor: pointer; color: var(--text-hint); line-height: 1; }
.drawer-link {
  display: block; padding: 12px 16px; border-radius: var(--radius-sm); font-size: .95rem;
  font-weight: 500; color: var(--text-primary); text-decoration: none; transition: background .15s;
}
.drawer-link:hover, .drawer-link.router-link-active { background: var(--color-primary-light); color: var(--color-primary); }
.drawer-divider { height: 1px; background: var(--border-light); margin: 8px 0; }
.drawer-btn {
  background: var(--color-primary); color: #fff; border: none; text-align: center;
  font-family: var(--font-body); cursor: pointer;
}
.drawer-btn:hover { background: var(--color-primary-dark); color: #fff; }

/* Drawer transitions */
.drawer-enter-active, .drawer-leave-active { transition: all .25s var(--ease-out); }
.drawer-enter-active .drawer, .drawer-leave-active .drawer { transition: transform .25s var(--ease-out); }
.drawer-enter-from, .drawer-leave-to { opacity: 0; }
.drawer-enter-from .drawer, .drawer-leave-to .drawer { transform: translateX(100%); }

@media (max-width: 768px) {
  .nav { display: none; }
  .hamburger { display: flex; }
}
</style>
