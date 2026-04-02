export interface ApprovalManageVO extends BaseEntity {
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  projectCategory?: string;
  applyStatus?: string;
  projectStatus?: string;
  /** 正式申报若已起工作流，非超管应去流程待办办理 */
  flowInstanceId?: string | number;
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
}
