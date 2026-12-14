import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { public: true },
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/RegisterView.vue'),
      meta: { public: true },
    },
    {
      path: '/',
      name: 'dimensions',
      component: () => import('../views/DimensionListView.vue'),
    },
    {
      path: '/dimensions/:id',
      name: 'dimension-detail',
      component: () => import('../views/DimensionDetailView.vue'),
    },
    {
      path: '/goals/:id',
      name: 'goal-detail',
      component: () => import('../views/GoalDetailView.vue'),
    },
  ],
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.meta.public === true) {
    if (auth.user) {
      return '/'
    }
    return true
  }
  try {
    await auth.fetchMe()
    return true
  } catch {
    return {
      path: '/login',
      query: to.fullPath === '/' ? {} : { redirect: to.fullPath },
    }
  }
})

export default router
