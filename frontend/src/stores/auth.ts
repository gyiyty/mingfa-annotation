import { defineStore } from 'pinia'
import { api, ensureCsrf } from '../api'
import type { Principal } from '../types'

export const useAuthStore = defineStore('auth', {
  state: () => ({ principal: null as Principal | null, initialized: false }),
  getters: { isAdmin: (state) => state.principal?.role === 'ADMIN', authenticated: (state) => !!state.principal },
  actions: {
    async bootstrap() {
      await ensureCsrf()
      try { this.principal = (await api.get<Principal>('/auth/me')).data } catch { this.principal = null }
      this.initialized = true
    },
    async login(username: string, password: string) {
      await ensureCsrf()
      this.principal = (await api.post<Principal>('/auth/login', { username, password })).data
    },
    async logout() {
      await api.post('/auth/logout')
      this.principal = null
    },
    async changePassword(oldPassword: string, newPassword: string) {
      this.principal = (await api.post<Principal>('/auth/change-password', { oldPassword, newPassword })).data
    },
  },
})
