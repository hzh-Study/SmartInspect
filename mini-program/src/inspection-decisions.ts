export type InspectionDecision = { outcome: string; description?: string; decision?: string; decisionReason?: string; repairGroup?: string; ticketNo?: string }
export function validateDecision(item: InspectionDecision): string {
  if (!item.outcome) return '请完成每项检查'
  if (item.outcome !== 'ABNORMAL') return ''
  if (!item.description?.trim()) return '异常结果需要填写描述'
  if (!item.decision) return '请选择异常处置'
  if (item.decision === 'DEFER' && !item.decisionReason?.trim()) return '请填写暂不报修原因'
  if (item.decision === 'LINK' && !item.ticketNo?.trim()) return '请选择关联工单'
  if (item.decision === 'REPORT' && !item.repairGroup?.trim()) return '请填写故障分组'
  return ''
}
