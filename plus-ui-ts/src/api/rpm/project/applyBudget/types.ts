/** 申报 PDF 为万元，接口明细与项目总经费存「元」 */
export const BUDGET_YUAN_PER_WAN = 10000;

/** 项目类别：字典外扩展「其他」（计划下拉展示全部已发布计划） */
export const RPM_PROJECT_CATEGORY_OTHER = 'OTHER';

/**
 * 与《科技研发项目申报表》附件「科研项目费用预算表」一致（华北有色工程勘察院有限公司样表）；
 * I01/I02 为专项拨款行，不计入支出合计；封面「申请经费」= 支出类合计（项目总经费）+ 专项拨款合计。
 * 有固定子项的大类汇总行展示为「总计」（大类全称见分区标题）；小项名称不含序号。
 * 各大类「其他」族（*_OTHER / *_OTHER_N）按需动态新增，不预置占位行。
 */
export const DEFAULT_APPLY_BUDGET_TEMPLATE: ApplyBudgetLine[] = [
  { subjectCode: 'D01', subjectName: '总计', amountWan: 0, sortOrder: 1 },
  { subjectCode: 'D02', subjectName: '材料', amountWan: 0, sortOrder: 2 },
  { subjectCode: 'D03', subjectName: '燃料', amountWan: 0, sortOrder: 3 },
  { subjectCode: 'D04', subjectName: '动力费用', amountWan: 0, sortOrder: 4 },
  { subjectCode: 'D05', subjectName: '总计', amountWan: 0, sortOrder: 5 },
  { subjectCode: 'D06', subjectName: '工资、薪金', amountWan: 0, sortOrder: 6 },
  { subjectCode: 'D07', subjectName: '津贴、补贴', amountWan: 0, sortOrder: 7 },
  { subjectCode: 'D08', subjectName: '奖金', amountWan: 0, sortOrder: 8 },
  { subjectCode: 'D09', subjectName: '差旅', amountWan: 0, sortOrder: 9 },
  { subjectCode: 'D10', subjectName: '总计', amountWan: 0, sortOrder: 10 },
  { subjectCode: 'D11', subjectName: '仪器', amountWan: 0, sortOrder: 11 },
  { subjectCode: 'D12', subjectName: '设备', amountWan: 0, sortOrder: 12 },
  { subjectCode: 'D13', subjectName: '总计', amountWan: 0, sortOrder: 13 },
  { subjectCode: 'D14', subjectName: '仪器', amountWan: 0, sortOrder: 14 },
  { subjectCode: 'D15', subjectName: '设备', amountWan: 0, sortOrder: 15 },
  { subjectCode: 'D16', subjectName: '总计', amountWan: 0, sortOrder: 16 },
  { subjectCode: 'D17', subjectName: '软件', amountWan: 0, sortOrder: 17 },
  { subjectCode: 'D18', subjectName: '专利权', amountWan: 0, sortOrder: 18 },
  { subjectCode: 'D19', subjectName: '非专利技术', amountWan: 0, sortOrder: 19 },
  { subjectCode: 'D20', subjectName: '六、专门用于中间试验和产品试制的模具、工艺装备开发及制造费', amountWan: 0, sortOrder: 20 },
  { subjectCode: 'D21', subjectName: '总计', amountWan: 0, sortOrder: 21 },
  { subjectCode: 'D22', subjectName: '论文版面费', amountWan: 0, sortOrder: 22 },
  { subjectCode: 'D23', subjectName: '查新费', amountWan: 0, sortOrder: 23 },
  { subjectCode: 'D24', subjectName: '评审费', amountWan: 0, sortOrder: 24 },
  { subjectCode: 'D25', subjectName: '总计', amountWan: 0, sortOrder: 25 },
  { subjectCode: 'D26', subjectName: '新产品设计费', amountWan: 0, sortOrder: 26 },
  { subjectCode: 'D27', subjectName: '新工艺规程制定费', amountWan: 0, sortOrder: 27 },
  { subjectCode: 'D28', subjectName: '技术图书资料费', amountWan: 0, sortOrder: 28 },
  { subjectCode: 'D29', subjectName: '资料翻译费', amountWan: 0, sortOrder: 29 },
  { subjectCode: 'D30', subjectName: '九、外委费用', amountWan: 0, sortOrder: 30 },
  { subjectCode: 'D31', subjectName: '十、劳务费用', amountWan: 0, sortOrder: 31 },
  { subjectCode: 'I01', subjectName: '从有关部门（市场资金）取得的研究开发费专项拨款', amountWan: 0, sortOrder: 32 },
  { subjectCode: 'I02', subjectName: '院取得的研究开发费专项拨款', amountWan: 0, sortOrder: 33 }
];

/** 大类分区标题（与纸质表大项名称一致；表内汇总行另用「总计」） */
export const APPLY_BUDGET_MAJOR_TITLES: Record<string, string> = {
  D01: '一、研发活动直接消耗的材料、燃料和动力费用',
  D05: '二、直接从事研发活动的本企业在职人员费用',
  D10: '三、专门用于研发活动的有关折旧费（按规定一次或分次摊入管理费的仪器和设备除外）',
  D13: '四、专门用于研发活动的有关租赁费',
  D16: '五、专门用于研发活动的有关无形资产摊销费',
  D20: '六、专门用于中间试验和产品试制的模具、工艺装备开发及制造费',
  D21: '七、研发成果论证、鉴定、评审、验收费用',
  D25: '八、与研发活动直接相关的其它费用',
  D30: '九、外委费用',
  D31: '十、劳务费用',
  INCOME_GRANT: '专项拨款（收入类）'
};

/** 费用预算表大类行 subjectCode → 固定小类编码（不含 OTHER 族；OTHER 按族动态汇总） */
export const APPLY_BUDGET_PARENT_CHILDREN: Record<string, string[]> = {
  D01: ['D02', 'D03', 'D04'],
  D05: ['D06', 'D07', 'D08', 'D09'],
  D10: ['D11', 'D12'],
  D13: ['D14', 'D15'],
  D16: ['D17', 'D18', 'D19'],
  D21: ['D22', 'D23', 'D24'],
  D25: ['D26', 'D27', 'D28', 'D29']
};

export const APPLY_BUDGET_EXPENSE_PARENT_CODES = new Set(Object.keys(APPLY_BUDGET_PARENT_CHILDREN));

/** 各大类「其他」族基码（与后端 RpmApplyBudgetSubjectRules.OTHER_FAMILY_BASES 一致） */
export const APPLY_BUDGET_OTHER_FAMILY_BASES = [
  'D01_OTHER',
  'D05_OTHER',
  'D10_OTHER',
  'D13_OTHER',
  'D16_OTHER',
  'D20_OTHER',
  'D21_OTHER',
  'D25_OTHER',
  'D30_OTHER',
  'D31_OTHER',
  'I03_OTHER'
] as const;

const APPLY_BUDGET_OTHER_FAMILY_BASE_SET: ReadonlySet<string> = new Set(APPLY_BUDGET_OTHER_FAMILY_BASES);

/** OTHER 族合法编码：基码本身，或 `_`+整数且 ≥ 2（禁止前导 0） */
const APPLY_BUDGET_OTHER_FAMILY_PATTERN = /^(D\d+|I03)_OTHER(_([2-9]|[1-9]\d+))?$/;

export function isApplyBudgetOtherFamilyCode(code?: string): boolean {
  if (!code || !APPLY_BUDGET_OTHER_FAMILY_PATTERN.test(code)) return false;
  const base = applyBudgetOtherFamilyBase(code);
  return base != null && APPLY_BUDGET_OTHER_FAMILY_BASE_SET.has(base);
}

/**
 * 返回 OTHER 族基码（如 `D16_OTHER_2` → `D16_OTHER`）；非法编码返回 undefined。
 */
export function applyBudgetOtherFamilyBase(code: string): string | undefined {
  const m = APPLY_BUDGET_OTHER_FAMILY_PATTERN.exec(code);
  if (!m) return undefined;
  return `${m[1]}_OTHER`;
}

/**
 * 在已用编码集合上分配下一 OTHER 族编码：基码未占用则返回基码，否则取已用最大后缀 + 1。
 */
export function nextApplyBudgetOtherFamilyCode(base: string, usedCodes: Iterable<string>): string {
  const used = new Set(usedCodes);
  if (!used.has(base)) return base;
  let maxSuffix = 1;
  const prefix = `${base}_`;
  for (const code of used) {
    if (!code?.startsWith(prefix)) continue;
    const suffixPart = code.slice(prefix.length);
    if (!/^([2-9]|[1-9]\d+)$/.test(suffixPart)) continue;
    const n = Number(suffixPart);
    if (n > maxSuffix) maxSuffix = n;
  }
  return `${base}_${maxSuffix + 1}`;
}

/** 科目是否允许在申报/预算表中直接编辑费用项目名称（自定义「其他」族行） */
export function isApplyBudgetCustomSubjectRow(subjectCode?: string): boolean {
  return isApplyBudgetOtherFamilyCode(subjectCode);
}

/**
 * OTHER 族行是否应展示：金额 > 0，或名称非空且非旧占位「可修改费用项目名称」。
 */
export function shouldDisplayOtherFamilyRow(row: {
  subjectName?: string;
  amountWan?: number;
  amount?: number;
}): boolean {
  const name = (row.subjectName ?? '').trim();
  const amt = Number(row.amountWan ?? row.amount ?? 0);
  if (amt > 0) return true;
  if (!name) return false;
  if (name.includes('可修改费用项目名称')) return false;
  return true;
}

/** 预算执行可关联的明细行：排除费用大类汇总行与专项拨款 I 行（含 I03_OTHER*） */
export function isExecutableBudgetItemSubjectCode(subjectCode?: string): boolean {
  if (!subjectCode) return false;
  if (subjectCode.startsWith('I')) return false;
  if (APPLY_BUDGET_EXPENSE_PARENT_CODES.has(subjectCode)) return false;
  return true;
}

/** 申报表预算「大类」分区（与纸质表顺序一致） */
export interface ApplyBudgetMajorBlock {
  key: string;
  parentCode: string;
  childCodes: string[];
  /** 与 standaloneLeaf 同块展示的可选附加行；已弃用静态 *_OTHER，请用 otherFamilyBase */
  extraLeafCodes?: string[];
  /** OTHER 族基码，如 D16_OTHER / I03_OTHER */
  otherFamilyBase?: string;
  /** 专项拨款 I 行，无大类汇总行 */
  incomeBlock?: boolean;
  /** D20/D30/D31 等与「主行」并列的叶子行，无父子汇总 */
  standaloneLeaf?: boolean;
}

function collectOtherFamilyCodes(lines: ApplyBudgetLine[] | undefined, otherFamilyBase?: string): string[] {
  if (!lines?.length || !otherFamilyBase) return [];
  const out: string[] = [];
  const seen = new Set<string>();
  for (const r of lines) {
    const code = r.subjectCode;
    if (!code || applyBudgetOtherFamilyBase(code) !== otherFamilyBase) continue;
    if (seen.has(code)) continue;
    seen.add(code);
    out.push(code);
  }
  return out;
}

function collectOtherFamilyRows(lines: ApplyBudgetLine[], otherFamilyBase?: string): ApplyBudgetLine[] {
  if (!otherFamilyBase) return [];
  return lines.filter((r) => r.subjectCode != null && applyBudgetOtherFamilyBase(r.subjectCode) === otherFamilyBase);
}

/** 某大类「预算小项」多选下拉的候选 subjectCode（不含大类汇总行；含当前已存在的 OTHER 族码） */
export function getApplyBudgetBlockFilterOptionCodes(block: ApplyBudgetMajorBlock, lines?: ApplyBudgetLine[]): string[] {
  let fixed: string[];
  if (block.incomeBlock) {
    fixed = [...block.childCodes];
  } else if (block.standaloneLeaf) {
    fixed = [block.parentCode, ...(block.extraLeafCodes ?? [])];
  } else {
    fixed = [...block.childCodes];
  }
  const others = collectOtherFamilyCodes(lines, block.otherFamilyBase);
  if (others.length === 0) return fixed;
  const seen = new Set(fixed);
  const out = [...fixed];
  for (const c of others) {
    if (seen.has(c)) continue;
    seen.add(c);
    out.push(c);
  }
  return out;
}

/** 某大类是否已有非零预算（用于识别后自动展开大类开关） */
export function blockHasRecognizedAmount(lines: ApplyBudgetLine[], block: ApplyBudgetMajorBlock): boolean {
  return getApplyBudgetBlockFilterOptionCodes(block, lines).some((code) => {
    const row = lines.find((x) => x.subjectCode === code);
    return row != null && Number(row.amountWan ?? 0) > 0;
  });
}

export const APPLY_BUDGET_MAJOR_BLOCKS: ApplyBudgetMajorBlock[] = [
  { key: 'D01', parentCode: 'D01', childCodes: ['D02', 'D03', 'D04'], otherFamilyBase: 'D01_OTHER' },
  { key: 'D05', parentCode: 'D05', childCodes: ['D06', 'D07', 'D08', 'D09'], otherFamilyBase: 'D05_OTHER' },
  { key: 'D10', parentCode: 'D10', childCodes: ['D11', 'D12'], otherFamilyBase: 'D10_OTHER' },
  { key: 'D13', parentCode: 'D13', childCodes: ['D14', 'D15'], otherFamilyBase: 'D13_OTHER' },
  { key: 'D16', parentCode: 'D16', childCodes: ['D17', 'D18', 'D19'], otherFamilyBase: 'D16_OTHER' },
  { key: 'D20', parentCode: 'D20', childCodes: [], standaloneLeaf: true, otherFamilyBase: 'D20_OTHER' },
  { key: 'D21', parentCode: 'D21', childCodes: ['D22', 'D23', 'D24'], otherFamilyBase: 'D21_OTHER' },
  { key: 'D25', parentCode: 'D25', childCodes: ['D26', 'D27', 'D28', 'D29'], otherFamilyBase: 'D25_OTHER' },
  { key: 'D30', parentCode: 'D30', childCodes: [], standaloneLeaf: true, otherFamilyBase: 'D30_OTHER' },
  { key: 'D31', parentCode: 'D31', childCodes: [], standaloneLeaf: true, otherFamilyBase: 'D31_OTHER' },
  { key: 'INCOME_GRANT', parentCode: 'I01', childCodes: ['I01', 'I02'], incomeBlock: true, otherFamilyBase: 'I03_OTHER' }
];

/** 某大类下完整明细行（未按多选筛选）：固定结构 + 该块 OTHER 族动态行 */
export function getApplyBudgetRowsForBlockFull(lines: ApplyBudgetLine[], block: ApplyBudgetMajorBlock): ApplyBudgetLine[] {
  const by = new Map<string, ApplyBudgetLine>();
  for (const r of lines) {
    if (r.subjectCode) by.set(r.subjectCode, r);
  }
  const pick = (code: string) => by.get(code);
  const otherRows = collectOtherFamilyRows(lines, block.otherFamilyBase);
  if (block.incomeBlock) {
    return [...(block.childCodes.map((c) => pick(c)).filter(Boolean) as ApplyBudgetLine[]), ...otherRows];
  }
  if (block.standaloneLeaf) {
    const rows = [pick(block.parentCode), ...(block.extraLeafCodes ?? []).map((c) => pick(c)).filter(Boolean)].filter(
      Boolean
    ) as ApplyBudgetLine[];
    return [...rows, ...otherRows];
  }
  const parent = pick(block.parentCode);
  if (!parent) return [];
  return [parent, ...(block.childCodes.map((c) => pick(c)).filter(Boolean) as ApplyBudgetLine[]), ...otherRows];
}

/**
 * 某大类下展示的明细行。
 * childFilterCodes 非空时：仅显示选中的小项，且对有子项的大类始终带上大类汇总行（若存在选中子项/OTHER）。
 */
export function getApplyBudgetRowsForBlock(lines: ApplyBudgetLine[], block: ApplyBudgetMajorBlock, childFilterCodes?: string[]): ApplyBudgetLine[] {
  const all = getApplyBudgetRowsForBlockFull(lines, block);
  const filter = (childFilterCodes ?? []).filter(Boolean);
  if (filter.length === 0) return all;

  const sel = new Set(filter);
  const out: ApplyBudgetLine[] = [];

  for (const r of all) {
    const code = r.subjectCode;
    if (!code) continue;
    if (APPLY_BUDGET_EXPENSE_PARENT_CODES.has(code)) {
      const children = block.childCodes;
      const anyChild = children.some((ch) => sel.has(ch));
      const anyOther =
        block.otherFamilyBase != null && [...sel].some((c) => applyBudgetOtherFamilyBase(c) === block.otherFamilyBase);
      if (anyChild || anyOther) out.push(r);
      continue;
    }
    if (sel.has(code)) out.push(r);
  }
  return out;
}

/** 关闭某大类时清零该块固定行金额与依据，并移除该块全部 OTHER 族行 */
export function clearApplyBudgetBlockAmounts(lines: ApplyBudgetLine[], block: ApplyBudgetMajorBlock): void {
  const by = new Map<string, ApplyBudgetLine>();
  for (const r of lines) {
    if (r.subjectCode) by.set(r.subjectCode, r);
  }
  let codes: string[];
  if (block.incomeBlock) {
    codes = [...block.childCodes];
  } else if (block.standaloneLeaf) {
    codes = [block.parentCode, ...(block.extraLeafCodes ?? [])];
  } else {
    codes = [block.parentCode, ...block.childCodes];
  }
  for (const c of codes) {
    const r = by.get(c);
    if (r) {
      r.amountWan = 0;
      r.remark = '';
    }
  }
  const base = block.otherFamilyBase;
  if (!base) return;
  for (let i = lines.length - 1; i >= 0; i--) {
    const code = lines[i]?.subjectCode;
    if (code && applyBudgetOtherFamilyBase(code) === base) {
      lines.splice(i, 1);
    }
  }
}

/** 将小类万元金额汇总回写各大类行（原地修改）：固定 children + 同族 OTHER */
export function recomputeApplyBudgetParentAmountsWan(lines: ApplyBudgetLine[]): void {
  const by = new Map<string, ApplyBudgetLine>();
  for (const r of lines) {
    if (r.subjectCode) by.set(r.subjectCode, r);
  }
  for (const [parent, children] of Object.entries(APPLY_BUDGET_PARENT_CHILDREN)) {
    let s = 0;
    for (const c of children) {
      s += Number(by.get(c)?.amountWan ?? 0);
    }
    const otherBase = `${parent}_OTHER`;
    for (const r of lines) {
      const code = r.subjectCode;
      if (!code || !isApplyBudgetOtherFamilyCode(code)) continue;
      if (applyBudgetOtherFamilyBase(code) !== otherBase) continue;
      s += Number(r.amountWan ?? 0);
    }
    const p = by.get(parent);
    if (p) {
      p.amountWan = Math.round(s * 1e6) / 1e6;
    }
  }
}

export interface ApplyBudgetLine {
  itemId?: string | number;
  subjectCode?: string;
  subjectName?: string;
  /** 预算额（万元），与 PDF 一致；保存时换算为元 */
  amountWan?: number;
  sortOrder?: number;
  /** 预算依据 */
  remark?: string;
}

export interface ApplyBudgetVO {
  projectId?: string | number;
  budgetId?: string | number;
  budgetName?: string;
  versionNo?: number;
  budgetStatus?: string;
  totalAmount?: number;
  editable?: boolean;
  items?: ApplyBudgetLine[];
}
