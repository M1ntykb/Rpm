/** 项目组主要成员（与后端 RpmProjectMemberBo / Vo 字段一致） */
export interface ProjectMemberRow {
  name?: string;
  gender?: string;
  age?: number;
  education?: string;
  major?: string;
  title?: string;
  position?: string;
  projectRole?: string;
  deptId?: string | number;
  deptName?: string;
}

export interface ProjectVO extends BaseEntity {
  planId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  projectCategory?: string;
  projectKind?: string;
  subjectAttribute?: string;
  applyStatus?: string;
  projectStatus?: string;
  leaderUserId?: string | number;
  leaderNickName?: string;
  undertakingDeptId?: string | number;
  undertakingDeptName?: string;
  reportingUnit?: string;
  partnerDeptIds?: string;
  planStartDate?: string;
  planEndDate?: string;
  applyFillDate?: string;
  actualStartDate?: string;
  actualEndDate?: string;
  researchSummary?: string;
  backgroundNecessity?: string;
  researchFoundation?: string;
  progressPlan?: string;
  expectedTarget?: string;
  technicalRoute?: string;
  innovationPoints?: string;
  expectedBenefits?: string;
  keywords?: string;
  totalBudgetAmount?: number;
  appliedBudgetAmount?: number;
  applicantUserId?: string | number;
  applicantName?: string;
  applyAttachmentOssIds?: string;
  flowInstanceId?: string | number;
  preApplyTime?: string;
  formalApplyTime?: string;
  approvePassTime?: string;
  version?: number;
  remark?: string;
  memberList?: ProjectMemberRow[];
  entrySource?: string;
  archiveConfirmTime?: string;
  archiveConfirmByName?: string;
  /** 当前登录用户是否可编辑/申报该项目（后端按负责人/创建人/申报人+rpm_admin+超管计算） */
  editable?: boolean;
  deletable?: boolean;
  openExt?: ProjectOpenExt;
  coopExt?: ProjectCoopExt;
}

export interface ProjectForm extends BaseEntity {
  /** 申报计划（rpm_project_apply） */
  planId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  projectCategory?: string;
  projectKind?: string;
  subjectAttribute?: string;
  applyStatus?: string;
  projectStatus?: string;
  leaderUserId?: string | number;
  undertakingDeptId?: string | number;
  reportingUnit?: string;
  planStartDate?: string;
  planEndDate?: string;
  applyFillDate?: string;
  actualStartDate?: string;
  actualEndDate?: string;
  researchSummary?: string;
  backgroundNecessity?: string;
  researchFoundation?: string;
  progressPlan?: string;
  expectedTarget?: string;
  technicalRoute?: string;
  innovationPoints?: string;
  expectedBenefits?: string;
  keywords?: string;
  totalBudgetAmount?: number;
  appliedBudgetAmount?: number;
  remark?: string;
  applicantUserId?: string | number;
  applicantName?: string;
  applyAttachmentOssIds?: string;
  memberList?: ProjectMemberRow[];
  openExt?: ProjectOpenExt;
  coopExt?: ProjectCoopExt;
}

export interface ProjectQuery extends PageQuery {
  projectName?: string;
  projectNo?: string;
  applyStatusEq?: string;
  projectStatusEq?: string;
  /** 逗号分隔多状态，如 CLOSED,ARCHIVED（项目管理-结题归档分页） */
  projectStatusIn?: string;
  /** 排除指定申报阶段，如 "0" 排除草稿（与 applyStatusEq 可同时用于列表筛选） */
  applyStatusNe?: string;
  undertakingDeptId?: string | number;
  leaderUserId?: string | number;
  approvePassTimeBegin?: string;
  approvePassTimeEnd?: string;
  projectCategory?: string;
  subjectAttribute?: string;
  projectKind?: string;
}

export interface ProjectOpenExt {
  openYear?: number;
  guideName?: string;
  hostUnit?: string;
  applicantOrg?: string;
  eligibilityNote?: string;
  guideOssIds?: string;
}

export interface ProjectCoopExt {
  partnerOrgName?: string;
  partnerContact?: string;
  cooperationMode?: string;
  ipArrangement?: string;
  selfFunding?: number;
  partnerFunding?: number;
  agreementOssIds?: string;
}

export interface ProjectManageOverviewVO {
  projectId?: string | number;
  milestoneCount?: number;
  milestoneCompletedCount?: number;
  budgetExecutionCount?: number;
  budgetExecutionTotalAmount?: number;
  achievementCount?: number;
}

/** 项目结构化变更履历（rpm_project_status_log，与概要设计变更留痕一致） */
export interface ProjectStatusLogVO {
  logId?: string | number;
  projectId?: string | number;
  changeType?: string;
  fieldCode?: string;
  beforeValue?: string;
  afterValue?: string;
  changeReason?: string;
  operatorId?: string | number;
  operatorNickName?: string;
  operateTime?: string;
  remark?: string;
}

/** 流程与留痕时间线（后端 RpmProjectProcessTraceVo） */
export interface ProjectProcessTraceVO {
  traceType?: string;
  refId?: string | number;
  occurTime?: string;
  title?: string;
  summary?: string;
  operatorUserId?: string | number;
  operatorNickName?: string;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  flowInstanceId?: string | number;
  workflowWaiting?: boolean;
}
