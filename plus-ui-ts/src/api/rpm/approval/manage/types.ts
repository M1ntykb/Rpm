import type { ProjectCorrectionItem } from '@/api/rpm/project/correction';

export interface ApprovalManageVO extends BaseEntity {
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  projectCategory?: string;
  applyStatus?: string;
  projectStatus?: string;
  /** 正式申报若已起工作流，非超管应去流程待办办理 */
  flowInstanceId?: string | number;
  /** 后端计算：正式申报且已写 flow_instance_id */
  formalWorkflowLinked?: boolean;
  /**
   * 正式申报办理渠道：FLOW_CENTER=已起流走待办；APPROVAL_PAGE=未起流走审批管理；NA=非正式申报
   */
  formalApprovalChannel?: 'FLOW_CENTER' | 'APPROVAL_PAGE' | 'NA';
  approveStatus?: string;
  leaderNickName?: string;
  undertakingDeptName?: string;
  formalApplyTime?: string;
  approvalTime?: string;
  approvalOpinion?: string;
  unitOpinion?: string;
  committeeOpinion?: string;
  committeeDirectorOpinion?: string;
  remark?: string;
}

/** 审批留痕记录 */
export interface ProjectApprovalHistoryVO extends BaseEntity {
  approvalId?: string | number;
  projectId?: string | number;
  approvalStage?: string;
  approvalTitle?: string;
  approvalResult?: string;
  approvalOpinion?: string;
  unitOpinion?: string;
  committeeOpinion?: string;
  committeeDirectorOpinion?: string;
  approvalTime?: string;
  approverUserId?: string | number;
  approverNickName?: string;
  remark?: string;
}

export interface ApprovalManageQuery extends PageQuery {
  projectName?: string;
  applyStatusEq?: string;
  approveStatusEq?: string;
}

export interface ApprovalForm extends BaseEntity {
  projectId?: string | number;
  approveResult?: 'PASS' | 'REJECT';
  unitOpinion?: string;
  committeeOpinion?: string;
  committeeDirectorOpinion?: string;
  remark?: string;
  correctionItems?: ProjectCorrectionItem[];
}

/** 批量审批请求 */
export interface ApprovalBatchForm {
  projectIds: (string | number)[];
  approveResult: 'PASS' | 'REJECT';
  /** 驳回时必填（后端强制） */
  remark?: string;
}

/** 批量审批结果（逐条容错） */
export interface BatchApproveResultVO {
  totalCount: number;
  successCount: number;
  failCount: number;
  failures: { id: string | number; reason: string; errorCode?: string }[];
}
