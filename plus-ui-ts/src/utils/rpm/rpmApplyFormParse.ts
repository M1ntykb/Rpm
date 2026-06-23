import type { ApplyFormParseVO } from '@/api/rpm/project/applyForm';

/** OCR 成员表默认可勾选下限（与后端单测 noisy 夹具一致） */
export const OCR_MEMBER_TRUST_COUNT = 7;

export const PARSE_COVER_FIELDS = [
  'projectName',
  'reportingUnit',
  'applyFillDate',
  'leaderName',
  'planStartDate',
  'planEndDate',
  'totalBudgetWan',
  'appliedBudgetWan'
] as const;

export const PARSE_BODY_FIELDS = [
  'backgroundNecessity',
  'researchFoundation',
  'progressPlan',
  'expectedTarget',
  'researchSummary',
  'innovationPoints',
  'technicalRoute',
  'expectedBenefits'
] as const;

export const PARSE_MEMBER_FIELDS = ['memberList'] as const;
export const PARSE_BUDGET_FIELDS = ['budgetLines'] as const;

export const PARSE_FIELD_LABEL_KEYS: Record<string, string> = {
  projectName: 'projectApply.form.projectName.label',
  reportingUnit: 'projectApply.form.reportingUnit.label',
  applyFillDate: 'projectApply.form.applyFillDate.label',
  leaderName: 'projectApply.parse.fields.leaderName',
  planStartDate: 'projectApply.form.planStartDate.label',
  planEndDate: 'projectApply.form.planEndDate.label',
  totalBudgetWan: 'projectApply.form.totalBudgetAmount.label',
  appliedBudgetWan: 'projectApply.form.appliedBudgetAmount.label',
  backgroundNecessity: 'projectApply.form.backgroundNecessity.label',
  researchFoundation: 'projectApply.form.researchFoundation.label',
  progressPlan: 'projectApply.form.progressPlan.label',
  expectedTarget: 'projectApply.form.expectedTarget.label',
  researchSummary: 'projectApply.form.researchSummary.label',
  innovationPoints: 'projectApply.form.innovationPoints.label',
  technicalRoute: 'projectApply.form.technicalRoute.label',
  expectedBenefits: 'projectApply.form.expectedBenefits.label',
  memberList: 'projectApply.parse.fields.memberList',
  budgetLines: 'projectApply.parse.fields.budgetLines'
};

export const parseFieldGroups = [
  { key: 'cover', titleKey: 'projectApply.parse.groups.cover', fields: [...PARSE_COVER_FIELDS] },
  { key: 'body', titleKey: 'projectApply.parse.groups.body', fields: [...PARSE_BODY_FIELDS] },
  { key: 'members', titleKey: 'projectApply.parse.groups.members', fields: [...PARSE_MEMBER_FIELDS] },
  { key: 'budget', titleKey: 'projectApply.parse.groups.budget', fields: [...PARSE_BUDGET_FIELDS] }
];

export function isOcrParseResult(data: ApplyFormParseVO): boolean {
  const name = data.templateName ?? data.originalFileName ?? '';
  const notes = (data.parseNotes ?? []).join(' ');
  return /OCR|ocr|扫描|Tesseract|人工核对/i.test(`${name} ${notes}`);
}

export function isPdfParseResult(data: ApplyFormParseVO): boolean {
  const name = data.templateName ?? data.originalFileName ?? '';
  return /pdf/i.test(name);
}

export function parseNoteAlertType(note: string): 'warning' | 'info' {
  if (/扫描|OCR|人工|核对|异常|scan|ocr|manual|review/i.test(note)) {
    return 'warning';
  }
  return 'info';
}

export function countRecognizedFields(data: ApplyFormParseVO): number {
  return Object.values(data.recognizedFields ?? {}).filter(Boolean).length;
}

export function shouldAutoApplyParseResult(data: ApplyFormParseVO): boolean {
  return !isOcrParseResult(data);
}

export function shouldIncludeMemberListInDefaultSelection(data: ApplyFormParseVO): boolean {
  if (!isOcrParseResult(data)) {
    return true;
  }
  const count = data.memberList?.length ?? 0;
  const flagged = data.recognizedFields?.memberList === true;
  return flagged && count >= OCR_MEMBER_TRUST_COUNT;
}

export function buildPdfDefaultSelection(available: string[], data?: ApplyFormParseVO): string[] {
  const avail = new Set(available);
  const pick: string[] = [];
  const includeMembers = !data || shouldIncludeMemberListInDefaultSelection(data);
  for (const f of [
    ...PARSE_BODY_FIELDS,
    ...(includeMembers ? PARSE_MEMBER_FIELDS : []),
    ...PARSE_BUDGET_FIELDS,
    'leaderName',
    'projectName',
    'planStartDate',
    'planEndDate',
    'totalBudgetWan',
    'appliedBudgetWan'
  ]) {
    if (avail.has(f)) {
      pick.push(f);
    }
  }
  return pick.length ? pick : [...available];
}

export function listAvailableParseFields(data: ApplyFormParseVO): string[] {
  return Object.entries(data.recognizedFields ?? {})
    .filter(([, ok]) => ok)
    .map(([k]) => k);
}

export function needsOcrMemberHint(data: ApplyFormParseVO): boolean {
  if (!isOcrParseResult(data)) {
    return false;
  }
  const count = data.memberList?.length ?? 0;
  return count < OCR_MEMBER_TRUST_COUNT;
}
