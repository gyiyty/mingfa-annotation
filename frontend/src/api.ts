import axios from 'axios'

export const api = axios.create({ baseURL: '/api/v1', withCredentials: true, withXSRFToken: true, timeout: 15000 })

let csrfReady = false
export async function ensureCsrf() {
  if (!csrfReady) {
    await api.get('/auth/csrf')
    csrfReady = true
  }
}

export function errorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const fields = error.response?.data?.fieldErrors as Record<string, string> | undefined
    if (fields) return Object.values(fields)[0]
    return error.response?.data?.message || error.message
  }
  return error instanceof Error ? error.message : '操作失败'
}
