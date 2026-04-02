/**
 * 与后端 {@code RpmProjectServiceImpl#allowsInResearchBusinessRead} 对齐：
 * 筹备 / 待审批(立项审批中) / 变更审批中 / 在研及之后状态，在各业务模块项目下拉中统一可选（写入仍由后端按状态校验）。
 */
export const RPM_PROJECT_STATUS_IN_RESEARCH_MODULES =
  'PREPARING,APPROVING,CHANGING,IN_PROGRESS,SUSPENDED,PENDING_ACCEPTANCE,COMPLETED,CLOSED,ARCHIVED';

/**
 * 未进入结题/归档/完结终态 — 用于填报、状态/字段变更等入口（与历史「在研/暂停/待验收」口径相比，补充筹备与待审批等）。
 */
export const RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL = 'PREPARING,APPROVING,CHANGING,IN_PROGRESS,SUSPENDED,PENDING_ACCEPTANCE';
