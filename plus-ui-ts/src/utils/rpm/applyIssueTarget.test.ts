import { describe, expect, it } from 'vitest';
import { resolveApplyIssueTarget } from './applyIssueTarget';

describe('申报问题定位', () => {
  it('分别定位申报附件和项目材料，不把材料编码当表单字段', () => {
    expect(resolveApplyIssueTarget('material:APPLY_FORM')).toEqual({ tab: 'attachment' });
    expect(resolveApplyIssueTarget('material:applyAttachmentOssIds')).toEqual({ tab: 'attachment' });
    expect(resolveApplyIssueTarget('material:TASK_BOOK')).toEqual({ tab: 'materials' });
  });
  it('兼容后端字段编码并定位正文和预算', () => {
    expect(resolveApplyIssueTarget('expected_target')).toEqual({ tab: 'body', field: 'expectedTarget' });
    expect(resolveApplyIssueTarget('total_budget_amount')).toEqual({ tab: 'budget', field: 'totalBudgetAmount' });
    expect(resolveApplyIssueTarget('memberList')).toEqual({ tab: 'members' });
  });
  it('计划及未知规则回到基本信息，不构造CSS选择器', () => {
    expect(resolveApplyIssueTarget('')).toEqual({ tab: 'basic', field: 'planId' });
    expect(resolveApplyIssueTarget('unknown')).toEqual({ tab: 'basic', field: 'unknown' });
  });
});
