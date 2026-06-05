import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { api } from '../api/request'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userId = ref(localStorage.getItem('userId') || '')
  const nickname = ref(localStorage.getItem('nickname') || '')
  const avatarUrl = ref(localStorage.getItem('avatarUrl') || '')
  const role = ref(localStorage.getItem('role') || '')

  const isLogin = computed(() => !!token.value)
  const isAdmin = computed(() => role.value === 'ADMIN')

  async function login(phone, password) {
    const data = await api.login(phone, password)
    token.value = data.token
    userId.value = String(data.userId)
    nickname.value = data.nickname || '金柚爱好者'
    avatarUrl.value = data.avatarUrl || ''
    role.value = data.role || 'USER'
    localStorage.setItem('token', data.token)
    localStorage.setItem('userId', String(data.userId))
    localStorage.setItem('nickname', data.nickname || '')
    localStorage.setItem('avatarUrl', data.avatarUrl || '')
    localStorage.setItem('role', data.role || 'USER')
    return data
  }

  async function register(phone, password, nickname) {
    const data = await api.register(phone, password, nickname)
    token.value = data.token
    userId.value = String(data.userId)
    nickname.value = data.nickname || '金柚爱好者'
    avatarUrl.value = data.avatarUrl || ''
    role.value = data.role || 'USER'
    localStorage.setItem('token', data.token)
    localStorage.setItem('userId', String(data.userId))
    localStorage.setItem('nickname', data.nickname || '')
    localStorage.setItem('avatarUrl', data.avatarUrl || '')
    localStorage.setItem('role', data.role || 'USER')
    return data
  }

  function logout() {
    token.value = ''; userId.value = ''; nickname.value = ''; avatarUrl.value = ''; role.value = ''
    localStorage.removeItem('token'); localStorage.removeItem('userId')
    localStorage.removeItem('nickname'); localStorage.removeItem('avatarUrl')
    localStorage.removeItem('role')
  }

  return { token, userId, nickname, avatarUrl, role, isLogin, isAdmin, login, register, logout }
})
