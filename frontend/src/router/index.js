import { createRouter, createWebHistory } from 'vue-router'
import { authState } from '../stores/auth'
import { fetchMe } from '../api/auth'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    children: [
      { path: '', redirect: '/dashboard' },
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('../views/DashboardView.vue')
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('../views/NotFoundView.vue'),
    meta: { public: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// Navigation guard: block protected routes until we know whether a session
// exists. On the first navigation it calls /api/auth/me once; a 401 means the
// user is logged out and is redirected to the login page.
router.beforeEach(async (to) => {
  if (to.meta.public) return true

  if (!authState.initialized) {
    try {
      authState.user = await fetchMe()
    } catch {
      authState.user = null
    }
    authState.initialized = true
  }

  if (!authState.user) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router
