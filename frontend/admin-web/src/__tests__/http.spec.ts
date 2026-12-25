import { describe, expect, it } from 'vitest'
import { http } from '@/api/http'
import { ADMIN_APP_TOKEN_KEY } from '@/constants/storage'

describe('http client', () => {
  it('uses a 15s timeout and isolated storage key', () => {
    expect(http.defaults.timeout).toBe(15000)
    expect(ADMIN_APP_TOKEN_KEY).toBe('admin_app_token')
  })
})
