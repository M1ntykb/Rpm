import { reactive, type Ref } from 'vue';
import { useI18n } from 'vue-i18n';
import {
  APPLY_BUDGET_MAJOR_BLOCKS,
  APPLY_BUDGET_MAJOR_TITLES,
  blockHasRecognizedAmount,
  clearApplyBudgetBlockAmounts,
  getApplyBudgetRowsForBlock,
  isApplyBudgetOtherFamilyCode,
  nextApplyBudgetOtherFamilyCode,
  recomputeApplyBudgetParentAmountsWan,
  type ApplyBudgetLine,
  type ApplyBudgetMajorBlock
} from '@/api/rpm/project/applyBudget/types';

/**
 * 科研项目费用预算表：大类开关 + 小项多选筛选，与申报弹窗 / 预算明细页共用。
 */
export function useApplyBudgetMajorBlocks(lines: Ref<ApplyBudgetLine[]>, options?: { onBlockCleared?: () => void }) {
  const { t } = useI18n();
  const majorEnabled = reactive<Record<string, boolean>>({});
  /** 各大类选中的预算小项 subjectCode；空数组表示不筛选（展示该块全部行） */
  const blockChildFilterMulti = reactive<Record<string, string[]>>({});

  const resetMajorAndFilters = () => {
    for (const b of APPLY_BUDGET_MAJOR_BLOCKS) {
      majorEnabled[b.key] = false;
      blockChildFilterMulti[b.key] = [];
    }
  };

  /** 按各行金额自动展开/收起大类开关（识别或加载预算后调用） */
  const syncMajorEnabledFromLines = () => {
    for (const b of APPLY_BUDGET_MAJOR_BLOCKS) {
      majorEnabled[b.key] = blockHasRecognizedAmount(lines.value, b);
      blockChildFilterMulti[b.key] = [];
    }
  };

  const majorBlockTitle = (block: ApplyBudgetMajorBlock) => {
    if (block.incomeBlock) return APPLY_BUDGET_MAJOR_TITLES.INCOME_GRANT;
    return APPLY_BUDGET_MAJOR_TITLES[block.key] ?? block.parentCode;
  };

  const applyLineLabel = (code: string) => {
    const r = lines.value.find((x) => x.subjectCode === code);
    const name = (r?.subjectName ?? '').trim();
    if (name) return name;
    if (isApplyBudgetOtherFamilyCode(code)) return t('projectApply.budget.customItemFallback');
    return code;
  };

  const budgetRowsForBlock = (block: ApplyBudgetMajorBlock) => getApplyBudgetRowsForBlock(lines.value, block, blockChildFilterMulti[block.key]);

  const recomputeAfterMutation = () => {
    if (options?.onBlockCleared) {
      options.onBlockCleared();
    } else {
      recomputeApplyBudgetParentAmountsWan(lines.value);
    }
  };

  const onMajorEnabledChange = (block: ApplyBudgetMajorBlock, enabled: boolean) => {
    if (!enabled) {
      clearApplyBudgetBlockAmounts(lines.value, block);
      recomputeAfterMutation();
    }
  };

  /** 各大类加号：追加一条空名称 OTHER 族自定义行 */
  const addCustomOtherRow = (block: ApplyBudgetMajorBlock) => {
    const base = block.otherFamilyBase;
    if (!base) return;
    const used = lines.value.map((l) => l.subjectCode!).filter(Boolean);
    const code = nextApplyBudgetOtherFamilyCode(base, used);
    const maxSort = lines.value.reduce((m, l) => Math.max(m, Number(l.sortOrder ?? 0)), 0);
    lines.value.push({
      subjectCode: code,
      subjectName: '',
      amountWan: 0,
      sortOrder: maxSort + 1,
      remark: ''
    });
    majorEnabled[block.key] = true;
    // 确保「总计」行已按固定小项 + 自定义项重算（金额为 0 时结果不变，但保持口径一致）
    recomputeAfterMutation();
  };

  /** 删除一条 OTHER 族自定义行 */
  const removeCustomOtherRow = (subjectCode: string) => {
    if (!isApplyBudgetOtherFamilyCode(subjectCode)) return;
    const i = lines.value.findIndex((l) => l.subjectCode === subjectCode);
    if (i < 0) return;
    lines.value.splice(i, 1);
    recomputeAfterMutation();
  };

  return {
    APPLY_BUDGET_MAJOR_BLOCKS,
    majorEnabled,
    blockChildFilterMulti,
    resetMajorAndFilters,
    syncMajorEnabledFromLines,
    majorBlockTitle,
    applyLineLabel,
    budgetRowsForBlock,
    onMajorEnabledChange,
    addCustomOtherRow,
    removeCustomOtherRow
  };
}
