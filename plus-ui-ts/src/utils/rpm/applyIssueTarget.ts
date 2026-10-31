export type ApplyIssueTab = 'basic' | 'body' | 'members' | 'budget' | 'attachment' | 'materials' | 'special';

/** 后端规则支持 snake_case；只使用已知分区，不把任意配置当 DOM 选择器。 */
export const resolveApplyIssueTarget = (code: string): { tab: ApplyIssueTab; field?: string } => {
  if (code.startsWith('material:')) {
    return { tab: ['APPLY_FORM', 'applyAttachmentOssIds'].includes(code.slice(9)) ? 'attachment' : 'materials' };
  }
  const field = code.replace(/_([a-z])/g, (_, letter: string) => letter.toUpperCase());
  if (field === 'specialExt') return { tab: 'special' };
  if (field === 'memberList' || field === 'members') return { tab: 'members' };
  if (field === 'applyAttachmentOssIds') return { tab: 'attachment', field };
  if (['totalBudgetAmount', 'appliedBudgetAmount', 'budget'].includes(field)) return { tab: 'budget', field };
  if (
    [
      'researchSummary',
      'backgroundNecessity',
      'researchFoundation',
      'progressPlan',
      'expectedTarget',
      'technicalRoute',
      'innovationPoints',
      'expectedBenefits'
    ].includes(field)
  )
    return { tab: 'body', field };
  return { tab: 'basic', field: field || 'planId' };
};
