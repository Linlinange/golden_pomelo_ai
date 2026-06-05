import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/',                name: 'home',           component: () => import('../views/HomeView.vue') },
  { path: '/products',        name: 'products',       component: () => import('../views/ProductsView.vue') },
  { path: '/products/:id',    name: 'product-detail', component: () => import('../views/ProductDetailView.vue') },
  { path: '/quiz',            name: 'quiz',           component: () => import('../views/QuizView.vue') },
  { path: '/quiz/result',     name: 'quiz-result',    component: () => import('../views/QuizResultView.vue') },
  { path: '/knowledge-graph',  name: 'knowledge-graph', component: () => import('../views/KnowledgeGraphView.vue') },
  { path: '/login',           name: 'login',          component: () => import('../views/LoginView.vue') },
  { path: '/register',        name: 'register',       component: () => import('../views/RegisterView.vue') },
  { path: '/profile',         name: 'profile',        component: () => import('../views/ProfileView.vue'), meta: { requiresAuth: true } },
  { path: '/admin',           name: 'admin',          component: () => import('../views/AdminView.vue'), meta: { requiresAuth: true } },
  { path: '/traceability/:productCode', name: 'traceability', component: () => import('../views/TraceabilityPage.vue') },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() { return { top: 0 } }
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.meta.requiresAuth && !token) next('/login')
  else next()
})

export default router
