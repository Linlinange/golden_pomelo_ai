<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'

const router = useRouter()
const user = useUserStore()

const phone = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')

async function handleLogin() {
  if (!phone.value || !password.value) { error.value = '请填写手机号和密码'; return }
  loading.value = true; error.value = ''
  try {
    await user.login(phone.value, password.value)
    router.push('/')
  } catch (e) {
    error.value = e.message || '登录失败'
  } finally { loading.value = false }
}
</script>

<template>
  <div class="page container auth-page">
    <div class="auth-card card anim-fade-up">
      <h1>登录</h1>
      <p class="auth-sub">欢迎回到客都智农</p>

      <form @submit.prevent="handleLogin">
        <div class="form-group">
          <label class="form-label" for="login-phone">手机号</label>
          <input id="login-phone" v-model="phone" class="form-input" type="tel" placeholder="请输入手机号" maxlength="11" autocomplete="tel" />
        </div>

        <div class="form-group">
          <label class="form-label" for="login-password">密码</label>
          <input id="login-password" v-model="password" class="form-input" type="password" placeholder="请输入密码" autocomplete="current-password" />
        </div>

        <p v-if="error" class="error">{{ error }}</p>

        <button class="btn btn-accent btn-lg btn-block" type="submit" :disabled="loading">
          {{ loading ? '登录中...' : '登录' }}
        </button>
      </form>

      <p class="auth-switch">
        还没有账号？<router-link to="/register">立即注册</router-link>
      </p>
    </div>
  </div>
</template>

<style scoped>
.auth-page { display: flex; justify-content: center; padding-top: 120px; }
.auth-card { width: 400px; padding: 40px 32px; }
.auth-card h1 { font-size: 1.5rem; text-align: center; margin-bottom: 4px; }
.auth-sub { text-align: center; color: var(--text-hint); margin-bottom: 28px; }
.btn-block { width: 100%; }
.error { color: var(--color-error); font-size: .85rem; margin-bottom: 12px; text-align: center; }
.auth-switch { text-align: center; margin-top: 20px; font-size: .88rem; color: var(--text-hint); }
@media (max-width: 460px) { .auth-card { width: 100%; } }
</style>
