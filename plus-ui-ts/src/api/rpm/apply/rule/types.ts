export interface ApplyRuleVO {
  ruleId: string | number;
  projectCategories?: string[];
  applyStages?: string[];
  ruleCode: string;
  ruleName: string;
  fieldCode: string;
  checkType: string;
  checkExpr?: string;
  errorMessage: string;
  sortOrder?: number;
  status?: string;
  remark?: string;
  createTime?: string;
  updateTime?: string;
}

export interface ApplyRuleForm extends BaseEntity {
  ruleId?: string | number;
  projectCategories?: string[];
  applyStages?: string[];
  ruleCode?: string;
  ruleName?: string;
  fieldCode?: string;
  checkType?: string;
  checkExpr?: string;
  errorMessage?: string;
  sortOrder?: number;
  status?: string;
  remark?: string;
}

export interface ApplyRuleQuery extends PageQuery {
  ruleName?: string;
  ruleCode?: string;
  projectCategoryEq?: string;
  applyStageEq?: string;
  statusEq?: string;
}
