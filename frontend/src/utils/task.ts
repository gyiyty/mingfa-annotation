import type { TaskStatus } from '../types'

export const taskStatusLabel: Record<TaskStatus, string> = {
  ASSIGNED: '待开始', IN_PROGRESS: '进行中', SUBMITTED: '待审核', APPROVED: '已通过', REJECTED: '已退回', CANCELLED: '已取消',
}

export function taskStatusType(status: TaskStatus): 'primary'|'warning'|'success'|'danger'|'info' {
  return ({ ASSIGNED: 'info', IN_PROGRESS: 'primary', SUBMITTED: 'warning', APPROVED: 'success', REJECTED: 'danger', CANCELLED: 'info' } as const)[status]
}
