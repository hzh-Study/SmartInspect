import { describe, expect, it } from 'vitest'
import { validateDecision } from './inspection-decisions'

describe('异常处置', () => {
  it('要求明确选择，暂不报修需要原因', () => {
    expect(validateDecision({ outcome: 'ABNORMAL', description: '异响' })).toBe('请选择异常处置')
    expect(validateDecision({ outcome: 'ABNORMAL', description: '异响', decision: 'DEFER' })).toBe('请填写暂不报修原因')
    expect(validateDecision({ outcome: 'ABNORMAL', description: '异响', decision: 'DEFER', decisionReason: '继续观察' })).toBe('')
  })
})
