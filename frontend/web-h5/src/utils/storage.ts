import { C_APP_TOKEN_KEY } from '@/constants/storage'

export function readClientToken(): string | null {
  return window.localStorage.getItem(C_APP_TOKEN_KEY)
}

export function writeClientToken(token: string): void {
  window.localStorage.setItem(C_APP_TOKEN_KEY, token)
}

export function clearClientToken(): void {
  window.localStorage.removeItem(C_APP_TOKEN_KEY)
}
