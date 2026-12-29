import { describe, expect, it } from 'vitest'
import { refreshKeepingLast } from './repair-refresh'

describe('工单刷新', () => {
  it('刷新失败时保留上次内容并提示失败', async () => {
    const previous = [{ ticketNo: 'WO-1' }]
    const result = await refreshKeepingLast(previous, async () => { throw new Error('offline') })
    expect(result.items).toEqual(previous)
    expect(result.error).toBe(true)
  })
})
