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

/**
 * 项目状态变更申请 · 项目下拉：与后端 {@code ensureEligibleForStatusRequest} 一致 — 非草稿申报 + 未结题/归档/完结（不含 ARCHIVED/COMPLETED/CLOSED）。
 */
export const RPM_PROJECT_STATUS_STATUS_REQUEST_DROPDOWN = 'PREPARING,APPROVING,CHANGING,IN_PROGRESS,SUSPENDED,PENDING_ACCEPTANCE';

/** 状态变更申请「目标状态」下拉中排除（不可选为变更目标） */
export const RPM_PROJECT_STATUS_FORBIDDEN_STATUS_REQUEST_TARGET = ['PREPARING', 'APPROVING'] as const;
