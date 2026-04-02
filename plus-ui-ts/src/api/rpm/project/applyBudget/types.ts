/** 申报 PDF 为万元，接口明细与项目总经费存「元」 */
export const BUDGET_YUAN_PER_WAN = 10000;

/**
 * 与《科技研发项目申报表》附件「科研项目费用预算表」一致（华北有色工程勘察院有限公司样表）；
 * I01/I02 为专项拨款行，不计入支出合计；封面「申请经费」= 支出类合计（项目总经费）+ 专项拨款合计。
 */
export const DEFAULT_APPLY_BUDGET_TEMPLATE: ApplyBudgetLine[] = [
  { subjectCode: 'D01', subjectName: '一、研发活动直接消耗的材料、燃料和动力费用', amountWan: 0, sortOrder: 1 },
  { subjectCode: 'D02', subjectName: '　1.材料', amountWan: 0, sortOrder: 2 },
  { subjectCode: 'D03', subjectName: '　2.燃料', amountWan: 0, sortOrder: 3 },
  { subjectCode: 'D04', subjectName: '　3.动力费用', amountWan: 0, sortOrder: 4 },
  { subjectCode: 'D05', subjectName: '二、直接从事研发活动的本企业在职人员费用', amountWan: 0, sortOrder: 5 },
  { subjectCode: 'D06', subjectName: '　1.工资、薪金', amountWan: 0, sortOrder: 6 },
  { subjectCode: 'D07', subjectName: '　2.津贴、补贴', amountWan: 0, sortOrder: 7 },
  { subjectCode: 'D08', subjectName: '　3.奖金', amountWan: 0, sortOrder: 8 },
  { subjectCode: 'D09', subjectName: '　4.差旅', amountWan: 0, sortOrder: 9 },
  {
    subjectCode: 'D10',
    subjectName: '三、专门用于研发活动的有关折旧费（按规定一次或分次摊入管理费的仪器和设备除外）',
    amountWan: 0,
    sortOrder: 10
  },
  { subjectCode: 'D11', subjectName: '　1.仪器', amountWan: 0, sortOrder: 11 },
  { subjectCode: 'D12', subjectName: '　2.设备', amountWan: 0, sortOrder: 12 },
  { subjectCode: 'D13', subjectName: '四、专门用于研发活动的有关租赁费', amountWan: 0, sortOrder: 13 },
  { subjectCode: 'D14', subjectName: '　1.仪器', amountWan: 0, sortOrder: 14 },
  { subjectCode: 'D15', subjectName: '　2.设备', amountWan: 0, sortOrder: 15 },
  { subjectCode: 'D16', subjectName: '五、专门用于研发活动的有关无形资产摊销费', amountWan: 0, sortOrder: 16 },
  { subjectCode: 'D17', subjectName: '　1.软件', amountWan: 0, sortOrder: 17 },
  { subjectCode: 'D18', subjectName: '　2.专利权', amountWan: 0, sortOrder: 18 },
  { subjectCode: 'D19', subjectName: '　3.非专利技术', amountWan: 0, sortOrder: 19 },
  { subjectCode: 'D20', subjectName: '六、专门用于中间试验和产品试制的模具、工艺装备开发及制造费', amountWan: 0, sortOrder: 20 },
  { subjectCode: 'D21', subjectName: '七、研发成果论证、鉴定、评审、验收费用', amountWan: 0, sortOrder: 21 },
  { subjectCode: 'D22', subjectName: '　1.论文版面费', amountWan: 0, sortOrder: 22 },
  { subjectCode: 'D23', subjectName: '　2.查新费', amountWan: 0, sortOrder: 23 },
  { subjectCode: 'D24', subjectName: '　3.评审费', amountWan: 0, sortOrder: 24 },
  { subjectCode: 'D25', subjectName: '八、与研发活动直接相关的其它费用', amountWan: 0, sortOrder: 25 },
  { subjectCode: 'D26', subjectName: '　1.新产品设计费', amountWan: 0, sortOrder: 26 },
  { subjectCode: 'D27', subjectName: '　2.新工艺规程制定费', amountWan: 0, sortOrder: 27 },
  { subjectCode: 'D28', subjectName: '　3.技术图书资料费', amountWan: 0, sortOrder: 28 },
  { subjectCode: 'D29', subjectName: '　4.资料翻译费', amountWan: 0, sortOrder: 29 },
  { subjectCode: 'D30', subjectName: '九、外委费用', amountWan: 0, sortOrder: 30 },
  { subjectCode: 'D31', subjectName: '十、劳务费用', amountWan: 0, sortOrder: 31 },
  { subjectCode: 'I01', subjectName: '从有关部门（市场资金）取得的研究开发费专项拨款', amountWan: 0, sortOrder: 32 },
  { subjectCode: 'I02', subjectName: '院取得的研究开发费专项拨款', amountWan: 0, sortOrder: 33 }
];

/** 费用预算表大类行 subjectCode → 小类编码；大类预算额由小类相加，不可手填 */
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

/** 申报表预算「大类」分区（与纸质表顺序一致） */
export interface ApplyBudgetMajorBlock {
  key: string;
  parentCode: string;
  childCodes: string[];
  /** 专项拨款 I01/I02，无大类汇总行 */
  incomeBlock?: boolean;
  /** D20/D30/D31 等仅一行可填 */
  standaloneLeaf?: boolean;
}

export const APPLY_BUDGET_MAJOR_BLOCKS: ApplyBudgetMajorBlock[] = [
  { key: 'D01', parentCode: 'D01', childCodes: ['D02', 'D03', 'D04'] },
  { key: 'D05', parentCode: 'D05', childCodes: ['D06', 'D07', 'D08', 'D09'] },
  { key: 'D10', parentCode: 'D10', childCodes: ['D11', 'D12'] },
  { key: 'D13', parentCode: 'D13', childCodes: ['D14', 'D15'] },
  { key: 'D16', parentCode: 'D16', childCodes: ['D17', 'D18', 'D19'] },
  { key: 'D20', parentCode: 'D20', childCodes: [], standaloneLeaf: true },
  { key: 'D21', parentCode: 'D21', childCodes: ['D22', 'D23', 'D24'] },
  { key: 'D25', parentCode: 'D25', childCodes: ['D26', 'D27', 'D28', 'D29'] },
  { key: 'D30', parentCode: 'D30', childCodes: [], standaloneLeaf: true },
  { key: 'D31', parentCode: 'D31', childCodes: [], standaloneLeaf: true },
  { key: 'INCOME_GRANT', parentCode: 'I01', childCodes: ['I01', 'I02'], incomeBlock: true }
];

/** 某大类下展示的明细行（childFilter 有值时仅显示该小项 + 大类汇总行） */
export function getApplyBudgetRowsForBlock(lines: ApplyBudgetLine[], block: ApplyBudgetMajorBlock, childFilter?: string): ApplyBudgetLine[] {
  const by = new Map<string, ApplyBudgetLine>();
  for (const r of lines) {
    if (r.subjectCode) by.set(r.subjectCode, r);
  }
  const pick = (code: string) => by.get(code);
  if (block.incomeBlock) {
    return block.childCodes.map((c) => pick(c)).filter(Boolean) as ApplyBudgetLine[];
  }
  if (block.standaloneLeaf) {
    const r = pick(block.parentCode);
    return r ? [r] : [];
  }
  const parent = pick(block.parentCode);
  if (!parent) return [];
  const filter = childFilter?.trim();
  if (filter && block.childCodes.includes(filter)) {
    const ch = pick(filter);
    return ch ? [parent, ch] : [parent];
  }
  return [parent, ...block.childCodes.map((c) => pick(c)).filter(Boolean)] as ApplyBudgetLine[];
}

/** 关闭某大类时清零该块内行金额与依据 */
export function clearApplyBudgetBlockAmounts(lines: ApplyBudgetLine[], block: ApplyBudgetMajorBlock): void {
  const by = new Map<string, ApplyBudgetLine>();
  for (const r of lines) {
    if (r.subjectCode) by.set(r.subjectCode, r);
  }
  const codes: string[] = block.incomeBlock
    ? [...block.childCodes]
    : block.standaloneLeaf
      ? [block.parentCode]
      : [block.parentCode, ...block.childCodes];
  for (const c of codes) {
    const r = by.get(c);
    if (r) {
      r.amountWan = 0;
      r.remark = '';
    }
  }
}

/** 将小类万元金额汇总回写各大类行（原地修改） */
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
