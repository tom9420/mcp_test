import axios, { type AxiosInstance, type InternalAxiosRequestConfig } from 'axios'
import { clearClientToken, readClientToken } from '@/utils/storage'

export const http: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 15000,
})

http.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = readClientToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      clearClientToken()
    }
    return Promise.reject(error)
  },
)
