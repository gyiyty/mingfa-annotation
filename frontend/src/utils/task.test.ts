import { describe, expect, it } from 'vitest'
import { taskStatusLabel, taskStatusType } from './task'

describe('task status presentation', () => {
  it('maps every backend state to a visible label', () => {
    expect(Object.keys(taskStatusLabel)).toHaveLength(6)
    expect(taskStatusLabel.REJECTED).toBe('已退回')
  })
  it('uses warning for submitted tasks and success for approved tasks', () => {
    expect(taskStatusType('SUBMITTED')).toBe('warning')
    expect(taskStatusType('APPROVED')).toBe('success')
  })
})
