import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { api } from '../api'
import type { AuthPayload, User } from '../types'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<User | null>(null)
  const loading = ref(false)
  let loaded = false

  const isAuthenticated = computed(() => user.value !== null)

  async function fetchMe(force = false) {
    if (loaded && !force) {
      return user.value
    }
    loading.value = true
    try {
      user.value = await api.me()
      loaded = true
      return user.value
    } finally {
      loading.value = false
    }
  }

  async function login(payload: AuthPayload) {
    user.value = await api.login(payload)
    loaded = true
    return user.value
  }

  async function register(payload: AuthPayload) {
    user.value = await api.register(payload)
    loaded = true
    return user.value
  }

  async function logout() {
    try {
      await api.logout()
    } finally {
      user.value = null
      loaded = false
    }
  }

  return {
    user,
    loading,
    isAuthenticated,
    fetchMe,
    login,
    register,
    logout,
  }
})
