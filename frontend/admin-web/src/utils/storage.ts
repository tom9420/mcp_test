import { ADMIN_APP_TOKEN_KEY } from '@/constants/storage'

export function readAdminToken(): string | null {
  return window.localStorage.getItem(ADMIN_APP_TOKEN_KEY)
}

export function writeAdminToken(token: string): void {
  window.localStorage.setItem(ADMIN_APP_TOKEN_KEY, token)
}

export function clearAdminToken(): void {
  window.localStorage.removeItem(ADMIN_APP_TOKEN_KEY)
}
