/**
 * 客都智农 Pinia 状态管理
 *
 * 管理用户登录态（token）和购物车状态。
 * 持久化到 uni-storage，小程序重启后自动恢复。
 */
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { request } from '@/api/request'

export const useUserStore = defineStore('user', () => {
  // ============================================================
  // State
  // ============================================================

  /** 登录 token */
  const token = ref(uni.getStorageSync('token') || '')
  /** 用户信息 */
  const userInfo = ref(JSON.parse(uni.getStorageSync('userInfo') || '{}'))
  /** 购物车列表 */
  const cart = ref(JSON.parse(uni.getStorageSync('cart') || '[]'))

  // ============================================================
  // Getters
  // ============================================================

  /** 是否已登录 */
  const isLoggedIn = computed(() => !!token.value)

  /** 用户 ID */
  const userId = computed(() => userInfo.value?.id || 0)

  /** 是否为管理员 */
  const isAdmin = computed(() => userInfo.value?.role === 'ADMIN')

  /** 是否为农户 */
  const isFarmer = computed(() => userInfo.value?.role === 'FARMER')

  /** 购物车商品总数 */
  const cartCount = computed(() =>
    cart.value.reduce((sum, item) => sum + (item.quantity || 1), 0)
  )

  /** 购物车总价 */
  const cartTotal = computed(() =>
    cart.value.reduce((sum, item) => {
      const price = parseFloat(item.price || 0)
      return sum + price * (item.quantity || 1)
    }, 0)
  )

  // ============================================================
  // Actions
  // ============================================================

  /**
   * 登录
   * @param {object} credentials - { phone, password }
   */
  async function login(credentials) {
    const data = await request('/auth/login', {
      method: 'POST',
      data: credentials,
    })
    token.value = data.token
    userInfo.value = data.user || {}

    uni.setStorageSync('token', data.token)
    uni.setStorageSync('userInfo', JSON.stringify(data.user || {}))

    return data
  }

  /** 退出登录 */
  function logout() {
    token.value = ''
    userInfo.value = {}

    uni.removeStorageSync('token')
    uni.removeStorageSync('userInfo')

    uni.showToast({ title: '已退出登录' })
  }

  /**
   * 添加商品到购物车
   * @param {object} product - { id, name, price, imageUrl, quantity }
   */
  function addToCart(product) {
    const existing = cart.value.find((item) => item.id === product.id)
    if (existing) {
      existing.quantity = (existing.quantity || 1) + (product.quantity || 1)
    } else {
      cart.value.push({
        id: product.id,
        name: product.name,
        price: product.price,
        imageUrl: product.imageUrl || '',
        quantity: product.quantity || 1,
      })
    }
    _persistCart()
    uni.showToast({ title: '已加入购物车', icon: 'success' })
  }

  /** 移除购物车商品 */
  function removeFromCart(productId) {
    cart.value = cart.value.filter((item) => item.id !== productId)
    _persistCart()
  }

  /** 更新购物车商品数量 */
  function updateCartQuantity(productId, quantity) {
    const item = cart.value.find((item) => item.id === productId)
    if (item) {
      item.quantity = Math.max(1, quantity)
      _persistCart()
    }
  }

  /** 清空购物车 */
  function clearCart() {
    cart.value = []
    uni.removeStorageSync('cart')
  }

  /** 从 storage 恢复登录态（app 启动时调用） */
  function restoreSession() {
    const savedToken = uni.getStorageSync('token')
    const savedUser = uni.getStorageSync('userInfo')
    if (savedToken) token.value = savedToken
    if (savedUser) {
      try {
        userInfo.value = JSON.parse(savedUser)
      } catch {
        userInfo.value = {}
      }
    }
  }

  // ============================================================
  // 内部方法
  // ============================================================

  function _persistCart() {
    uni.setStorageSync('cart', JSON.stringify(cart.value))
  }

  return {
    // state
    token,
    userInfo,
    cart,
    // getters
    isLoggedIn,
    userId,
    isAdmin,
    isFarmer,
    cartCount,
    cartTotal,
    // actions
    login,
    logout,
    addToCart,
    removeFromCart,
    updateCartQuantity,
    clearCart,
    restoreSession,
  }
})
