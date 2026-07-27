import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

const { api, ensureCsrf } = vi.hoisted(() => ({
  api: { get: vi.fn(), post: vi.fn() },
  ensureCsrf: vi.fn(),
}))
vi.mock('../api', () => ({ api, ensureCsrf }))

import { useAuthStore } from './auth'

const principal = { id: 'u1', username: 'admin', displayName: '管理员', role: 'ADMIN', mustChangePassword: false } as const

describe('authentication store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    api.get.mockReset()
    api.post.mockReset()
    ensureCsrf.mockReset()
  })

  it('bootstraps an authenticated session', async () => {
    api.get.mockResolvedValue({ data: principal })
    const store = useAuthStore()
    await store.bootstrap()
    expect(ensureCsrf).toHaveBeenCalledOnce()
    expect(store.authenticated).toBe(true)
    expect(store.isAdmin).toBe(true)
    expect(store.initialized).toBe(true)
  })

  it('treats a failed session lookup as anonymous', async () => {
    api.get.mockRejectedValue(new Error('unauthorized'))
    const store = useAuthStore()
    await store.bootstrap()
    expect(store.principal).toBeNull()
    expect(store.initialized).toBe(true)
  })

  it('logs in, changes password, and logs out', async () => {
    api.post.mockResolvedValueOnce({ data: principal })
      .mockResolvedValueOnce({ data: { ...principal, mustChangePassword: false } })
      .mockResolvedValueOnce({ data: undefined })
    const store = useAuthStore()
    await store.login('admin', 'Admin@12345')
    expect(api.post).toHaveBeenNthCalledWith(1, '/auth/login', { username: 'admin', password: 'Admin@12345' })
    await store.changePassword('Admin@12345', 'Changed@123')
    await store.logout()
    expect(store.principal).toBeNull()
  })
})
