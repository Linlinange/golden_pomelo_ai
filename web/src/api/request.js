const BASE = '/api'

function getToken() { return localStorage.getItem('token') || '' }

async function request(path, options = {}) {
  const { method = 'GET', body, silent = false } = options
  const headers = {}
  if (!(body instanceof FormData)) headers['Content-Type'] = 'application/json'
  const token = getToken()
  if (token) headers['Authorization'] = 'Bearer ' + token

  try {
    const resp = await fetch(BASE + path, { method, headers, body: body instanceof FormData ? body : (body ? JSON.stringify(body) : undefined) })
    if (!resp.ok) {
      const err = await resp.json().catch(() => ({}))
      if (!silent) console.warn('API Error:', err.message || resp.status)
      throw new Error(err.message || 'HTTP ' + resp.status)
    }
    const json = await resp.json()
    if (json.code === 200) return json.data
    if (!silent) console.warn('API Error:', json.message)
    throw new Error(json.message || 'Request failed')
  } catch (e) {
    if (!silent) console.warn('Network error:', e.message)
    throw e
  }
}

export const api = {
  register: (phone, password, nickname) =>
    request('/auth/register', { method: 'POST', body: { phone, password, nickname } }),
  login: (phone, password) =>
    request('/auth/login', { method: 'POST', body: { phone, password } }),
  getProfile: () => request('/auth/profile'),

  getProducts: (params = {}) => {
    const qs = new URLSearchParams()
    if (params.page) qs.set('page', params.page)
    if (params.size) qs.set('size', params.size)
    if (params.category) qs.set('category', params.category)
    if (params.keyword) qs.set('keyword', params.keyword)
    if (params.sort) qs.set('sort', params.sort)
    const qstr = qs.toString()
    return request('/products' + (qstr ? '?' + qstr : ''))
  },
  getProduct: (id) => request('/products/' + id),
  getFeaturedProducts: () => request('/products/featured'),
  getCategories: () => request('/products/categories'),
  getPublicStats: () => request('/products/stats'),

  getQuizQuestions: (platform = 'WEB') =>
    request('/quiz/questions?platform=' + platform),
  submitQuiz: (data) => request('/quiz/submit', { method: 'POST', body: data }),

  getHistory: () => request('/recommend/history'),
  saveRecord: (data, platform = 'MINI') =>
    request('/recommend/record?platform=' + platform, { method: 'POST', body: data }),

  // Admin: Products
  getAdminProducts: () => request('/admin/products'),
  createProduct: (data) => request('/admin/products', { method: 'POST', body: data }),
  updateProduct: (id, data) => request('/admin/products/' + id, { method: 'PUT', body: data }),
  deleteProduct: (id) => request('/admin/products/' + id, { method: 'DELETE' }),

  // Admin: Quiz Questions
  getAdminQuestions: () => request('/admin/quiz/questions'),
  createQuestion: (data) => request('/admin/quiz/questions', { method: 'POST', body: data }),
  updateQuestion: (id, data) => request('/admin/quiz/questions/' + id, { method: 'PUT', body: data }),
  deleteQuestion: (id) => request('/admin/quiz/questions/' + id, { method: 'DELETE' }),

  // Admin: Quiz Options
  getAdminOptions: (questionId) => request('/admin/quiz/questions/' + questionId + '/options'),
  createOption: (data) => request('/admin/quiz/options', { method: 'POST', body: data }),
  updateOption: (id, data) => request('/admin/quiz/options/' + id, { method: 'PUT', body: data }),
  deleteOption: (id) => request('/admin/quiz/options/' + id, { method: 'DELETE' }),

  // Admin: Upload
  uploadFile: (file) => {
    const form = new FormData()
    form.append('file', file)
    return request('/upload', { method: 'POST', body: form })
  },

  // Admin: Config
  getAdminConfig: () => request('/admin/config'),
  updateConfig: (id, data) => request('/admin/config/' + id, { method: 'PUT', body: data }),

  // Admin: Records
  getAdminRecords: () => request('/admin/records'),

  // Admin: Dashboard
  getDashboard: () => request('/admin/dashboard'),

  // Admin: Seed Reset & DB Export
  resetSeed: () => request('/admin/reset-seed', { method: 'POST' }),
  exportDatabase: () => BASE + '/admin/export-db',

  // Admin: Users
  getAdminUsers: (params = {}) => {
    const qs = new URLSearchParams(params).toString()
    return request('/admin/users' + (qs ? '?' + qs : ''))
  },
  updateUser: (id, data) => request('/admin/users/' + id, { method: 'PUT', body: data }),

  // Traceability
  getTraceability: (productId) => request('/traceability/product/' + productId),
  getTraceabilityByCode: (code) => request('/traceability/code/' + code),
  bindQrCode: (productId) => request('/traceability/bind-qr/' + productId, { method: 'POST' }),
  refreshAllTraceability: () => request('/traceability/refresh', { method: 'POST' }),

  // AI Q&A
  qaAsk: (productId, question, sessionId) =>
    request('/qa/ask?sessionId=' + encodeURIComponent(sessionId || ''), {
      method: 'POST',
      body: { productId, question }
    }),
}
