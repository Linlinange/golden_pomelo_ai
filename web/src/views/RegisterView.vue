<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'

const router = useRouter()
const user = useUserStore()

const phone = ref('')
const password = ref('')
const confirmPassword = ref('')
const nickname = ref('')
const loading = ref(false)
const error = ref('')

async function handleRegister() {
  if (!phone.value || !password.value) { error.value = '请填写手机号和密码'; return }
  if (password.value.length < 6) { error.value = '密码至少6位'; return }
  if (password.value !== confirmPassword.value) { error.value = '两次密码不一致'; return }
  loading.value = true; error.value = ''
  try {
    await user.register(phone.value, password.value, nickname.value || undefined)
    router.push('/')
  } catch (e) {
    error.value = e.message || '注册失败'
  } finally { loading.value = false }
}
</script>

<template>
  <div class="page container auth-page">
    <div class="auth-card card anim-fade-up">
      <h1>注册</h1>
      <p class="auth-sub">加入客都智农，享受专属推荐</p>

      <form @submit.prevent="handleRegister">
        <div class="form-group">
          <label class="form-label" for="reg-phone">手机号</label>
          <input id="reg-phone" v-model="phone" class="form-input" type="tel" placeholder="请输入手机号" maxlength="11" autocomplete="tel" />
        </div>

        <div class="form-group">
          <label class="form-label" for="reg-nickname">昵称（选填）</label>
          <input id="reg-nickname" v-model="nickname" class="form-input" placeholder="给自己取个名字吧" autocomplete="nickname" />
        </div>

        <div class="form-group">
          <label class="form-label" for="reg-password">密码</label>
          <input id="reg-password" v-model="password" class="form-input" type="password" placeholder="至少6位密码" autocomplete="new-password" />
        </div>

        <div class="form-group">
          <label class="form-label" for="reg-confirm">确认密码</label>
          <input id="reg-confirm" v-model="confirmPassword" class="form-input" type="password" placeholder="再次输入密码" autocomplete="new-password" />
          <p v-if="confirmPassword && password !== confirmPassword" class="error-inline">两次密码不一致</p>
        </div>

        <p v-if="error" class="error">{{ error }}</p>

        <button class="btn btn-accent btn-lg btn-block" type="submit" :disabled="loading">
          {{ loading ? '注册中...' : '注册' }}
        </button>
      </form>

      <p class="auth-switch">
        已有账号？<router-link to="/login">去登录</router-link>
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
.error-inline { color: var(--color-error); font-size: .8rem; margin-top: 4px; }
.auth-switch { text-align: center; margin-top: 20px; font-size: .88rem; color: var(--text-hint); }
@media (max-width: 460px) { .auth-card { width: 100%; } }
</style>
