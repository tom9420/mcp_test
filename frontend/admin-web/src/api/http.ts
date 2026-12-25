import axios, { type AxiosInstance, type InternalAxiosRequestConfig } from 'axios'
import { clearAdminToken, readAdminToken } from '@/utils/storage'

export const http: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 15000,
})

http.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = readAdminToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      clearAdminToken()
    }
    return Promise.reject(error)
  },
)
