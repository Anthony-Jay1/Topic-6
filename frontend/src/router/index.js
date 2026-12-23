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
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/DashboardView.vue'), meta: { title: 'Dashboard' } },
      { path: 'profile', name: 'profile', component: () => import('../views/ProfileView.vue'), meta: { title: 'My Profile' } },
      { path: 'org/mine', name: 'my-org', component: () => import('../views/org/MyOrgView.vue'), meta: { title: 'My Organization' } },
      { path: 'categories', name: 'categories', component: () => import('../views/org/BrowseCategoriesView.vue'), meta: { title: 'Categories & Rules' } },

      // student
      { path: 'applications/mine', name: 'my-applications', component: () => import('../views/application/MyApplicationsView.vue'), meta: { title: 'My Applications', roles: ['STUDENT', 'CLASS_REPRESENTATIVE'] } },
      { path: 'scores/mine', name: 'my-scores', component: () => import('../views/score/MyScoresView.vue'), meta: { title: 'My Scores', roles: ['STUDENT', 'CLASS_REPRESENTATIVE'] } },

      // class representative
      { path: 'reviews/first-tier', name: 'first-tier', component: () => import('../views/review/FirstTierView.vue'), meta: { title: 'First-tier Review', roles: ['CLASS_REPRESENTATIVE'] } },

      // advisor
      { path: 'reviews/second-tier', name: 'second-tier', component: () => import('../views/review/SecondTierView.vue'), meta: { title: 'Second-tier Review', roles: ['ADVISOR'] } },

      // advisor / admin
      { path: 'scores', name: 'base-scores', component: () => import('../views/score/BaseScoresView.vue'), meta: { title: 'Base Scores', roles: ['ADVISOR', 'ADMINISTRATOR'] } },
      { path: 'deductions', name: 'deductions', component: () => import('../views/score/DeductionsView.vue'), meta: { title: 'Deductions', roles: ['ADVISOR', 'ADMINISTRATOR'] } },
      { path: 'ranking', name: 'ranking', component: () => import('../views/ranking/RankingView.vue'), meta: { title: 'Ranking', roles: ['ADVISOR', 'ADMINISTRATOR'] } },
      { path: 'statistics', name: 'statistics', component: () => import('../views/report/StatisticsView.vue'), meta: { title: 'Statistics', roles: ['ADVISOR', 'ADMINISTRATOR'] } },

      // admin
      { path: 'admin/majors', name: 'majors', component: () => import('../views/admin/MajorsView.vue'), meta: { title: 'Majors', roles: ['ADMINISTRATOR'] } },
      { path: 'admin/classes', name: 'classes', component: () => import('../views/admin/ClassesView.vue'), meta: { title: 'Classes', roles: ['ADMINISTRATOR'] } },
      { path: 'admin/students', name: 'students', component: () => import('../views/admin/StudentsView.vue'), meta: { title: 'Students', roles: ['ADMINISTRATOR'] } },
      { path: 'admin/representatives', name: 'representatives', component: () => import('../views/admin/RepresentativesView.vue'), meta: { title: 'Class Representatives', roles: ['ADMINISTRATOR'] } },
      { path: 'admin/advisors', name: 'advisors', component: () => import('../views/admin/AdvisorsView.vue'), meta: { title: 'Advisors', roles: ['ADMINISTRATOR'] } },
      { path: 'admin/users', name: 'users', component: () => import('../views/admin/UsersView.vue'), meta: { title: 'User Accounts', roles: ['ADMINISTRATOR'] } },
      { path: 'admin/categories', name: 'admin-categories', component: () => import('../views/admin/CategoriesView.vue'), meta: { title: 'Categories & Rules', roles: ['ADMINISTRATOR'] } }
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

// Navigation guard: restore the session once, then enforce any role
// restriction declared in the route's meta (defence in depth — the backend
// performs the authoritative authorisation on every request).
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

  if (to.meta.roles && !to.meta.roles.some((r) => authState.user.roles.includes(r))) {
    return { name: 'dashboard' }
  }
  return true
})

export default router
