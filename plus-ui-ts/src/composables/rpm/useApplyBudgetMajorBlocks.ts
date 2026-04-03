import { reactive, type Ref } from 'vue';
import {
  APPLY_BUDGET_MAJOR_BLOCKS,
  clearApplyBudgetBlockAmounts,
  getApplyBudgetRowsForBlock,
  recomputeApplyBudgetParentAmountsWan,
  type ApplyBudgetLine,
  type ApplyBudgetMajorBlock
} from '@/api/rpm/project/applyBudget/types';

/**
 * 科研项目费用预算表：大类开关 + 小项多选筛选，与申报弹窗 / 预算明细页共用。
 */
export function useApplyBudgetMajorBlocks(lines: Ref<ApplyBudgetLine[]>, options?: { onBlockCleared?: () => void }) {
  const majorEnabled = reactive<Record<string, boolean>>({});
  /** 各大类选中的预算小项 subjectCode；空数组表示不筛选（展示该块全部行） */
  const blockChildFilterMulti = reactive<Record<string, string[]>>({});

  const resetMajorAndFilters = () => {
    for (const b of APPLY_BUDGET_MAJOR_BLOCKS) {
      majorEnabled[b.key] = true;
      blockChildFilterMulti[b.key] = [];
    }
  };

  const majorBlockTitle = (block: ApplyBudgetMajorBlock) => {
    if (block.incomeBlock) return '专项拨款（收入类）';
    const r = lines.value.find((x) => x.subjectCode === block.parentCode);
    return r?.subjectName ?? block.parentCode;
  };

  const applyLineLabel = (code: string) => {
    const r = lines.value.find((x) => x.subjectCode === code);
    return (r?.subjectName ?? code).trim() || code;
  };

  const budgetRowsForBlock = (block: ApplyBudgetMajorBlock) => getApplyBudgetRowsForBlock(lines.value, block, blockChildFilterMulti[block.key]);

  const onMajorEnabledChange = (block: ApplyBudgetMajorBlock, enabled: boolean) => {
    if (!enabled) {
      clearApplyBudgetBlockAmounts(lines.value, block);
      if (options?.onBlockCleared) {
        options.onBlockCleared();
      } else {
        recomputeApplyBudgetParentAmountsWan(lines.value);
      }
    }
  };

  return {
    APPLY_BUDGET_MAJOR_BLOCKS,
    majorEnabled,
    blockChildFilterMulti,
    resetMajorAndFilters,
    majorBlockTitle,
    applyLineLabel,
    budgetRowsForBlock,
    onMajorEnabledChange
  };
}
