export interface ApplyPlanOption {
  planId: string | number;
  planName: string;
  planYear: number;
  planCode?: string;
  projectCategory: string;
  planPurpose?: string;
  applyStartTime?: string;
  applyEndTime?: string;
  planStatus?: string;
}

export interface ApplyPlanVO extends ApplyPlanOption {
  undertakingDeptId?: string | number;
  publishTime?: string;
  canPreApply?: string;
  canFormalApply?: string;
  annualBudgetLimit?: number;
  singleBudgetLimit?: number;
  guideContent?: string;
  attachmentOssIds?: string;
  remark?: string;
  createTime?: string;
  updateTime?: string;
}

export interface ApplyPlanForm extends BaseEntity {
  planId?: string | number;
  planName?: string;
  planYear?: number;
  planCode?: string;
  projectCategory?: string;
  planPurpose?: string;
  undertakingDeptId?: string | number;
  publishTime?: string;
  applyStartTime?: string;
  applyEndTime?: string;
  planStatus?: string;
  canPreApply?: string;
  canFormalApply?: string;
  annualBudgetLimit?: number;
  singleBudgetLimit?: number;
  guideContent?: string;
  attachmentOssIds?: string;
  remark?: string;
}

export interface ApplyPlanQuery extends PageQuery {
  planName?: string;
  planYear?: number;
  planStatusEq?: string;
  projectCategory?: string;
  planPurposeEq?: string;
}
