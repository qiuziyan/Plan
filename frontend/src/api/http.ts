import axios from 'axios'
import { ElMessage } from 'element-plus'

interface Result<T> {
  code: number
  message: string
  data: T
}

export const http = axios.create({
  baseURL: '/api',
  timeout: 15000,
  withCredentials: true,
})

let redirectingToLogin = false

function isAuthRequest(url: string) {
  return url.includes('/auth/login') || url.includes('/auth/register')
}

http.interceptors.response.use(
  (response) => {
    const result = response.data as Result<unknown>
    if (result.code !== 0) {
      ElMessage.error(result.message)
      return Promise.reject(new Error(result.message))
    }
    return result.data as any
  },
  (error) => {
    const status = error.response?.status
    const url = String(error.config?.url ?? '')
    if (status === 401 && !isAuthRequest(url)) {
      if (url.includes('/auth/me')) {
        return Promise.reject(new Error('请先登录'))
      }
      if (!redirectingToLogin) {
        redirectingToLogin = true
        ElMessage.warning('登录已过期，请重新登录')
        const current = `${window.location.pathname}${window.location.search}`
        const target = current.startsWith('/login')
          ? '/login'
          : `/login?redirect=${encodeURIComponent(current)}`
        window.location.replace(target)
      }
      return Promise.reject(new Error('请先登录'))
    }
    const message =
      error.response?.data?.message ||
      error.message ||
      '请求失败，请稍后再试'
    ElMessage.error(message)
    return Promise.reject(new Error(message))
  },
)

export function get<T>(url: string): Promise<T> {
  return http.get(url) as unknown as Promise<T>
}

export function post<T>(url: string, data?: unknown): Promise<T> {
  return http.post(url, data) as unknown as Promise<T>
}

export function put<T>(url: string, data?: unknown): Promise<T> {
  return http.put(url, data) as unknown as Promise<T>
}

export function del<T = void>(url: string): Promise<T> {
  return http.delete(url) as unknown as Promise<T>
}
