<template>
  <div>
    <el-divider content-position="left">{{ t('projectApply.budget.divider') }}</el-divider>
    <div class="flex flex-wrap items-center justify-between gap-2 mb-2">
      <p class="text-gray-500 text-xs mb-0 flex-1 min-w-[200px]">
        <span>{{ t('projectApply.budget.descriptionHtml') }}</span>
      </p>
      <el-button
        v-if="showExport && projectId"
        v-hasPermi="['rpm:project:export']"
        type="primary"
        plain
        size="small"
        icon="Download"
        @click="handleExportApplyBudget"
      >
        {{ t('projectApply.budget.exportButton') }}
      </el-button>
    </div>
    <div v-for="block in APPLY_BUDGET_MAJOR_BLOCKS" :key="block.key" class="mb-4 rounded border border-[var(--el-border-color-lighter)] p-3">
      <div class="flex flex-wrap items-center gap-3 mb-2">
        <el-switch
          v-model="majorEnabled[block.key]"
          :disabled="!editable"
          inline-prompt
          :active-text="t('projectApply.budget.switch.activeText')"
          :inactive-text="t('projectApply.budget.switch.inactiveText')"
          @change="(v: string | number | boolean) => onMajorEnabledChange(block, !!v)"
        />
        <span class="font-medium text-sm">{{ majorBlockTitle(block) }}</span>
        <el-select
          v-if="getApplyBudgetBlockFilterOptionCodes(block, lines).length >= 2"
          v-model="blockChildFilterMulti[block.key]"
          multiple
          collapse-tags
          collapse-tags-tooltip
          clearable
          filterable
          :placeholder="t('projectApply.budget.childSelect.placeholder')"
          style="width: min(100%, 420px)"
          size="small"
        >
          <el-option
            v-for="c in getApplyBudgetBlockFilterOptionCodes(block, lines)"
            :key="c"
            :label="applyLineLabel(c)"
            :value="c"
          />
        </el-select>
      </div>
      <el-table v-show="majorEnabled[block.key]" :data="budgetRowsForBlock(block)" border size="small" max-height="360" class="mb-0">
        <el-table-column :label="t('projectApply.budget.tableColumns.index')" type="index" width="50" align="center" />
        <el-table-column :label="t('projectApply.budget.tableColumns.subject')" min-width="260">
          <template #default="scope">
            <el-input
              v-if="editable && isApplyBudgetCustomSubjectRow(scope.row.subjectCode)"
              v-model="scope.row.subjectName"
              :placeholder="t('projectApply.budget.customSubjectPlaceholder')"
              maxlength="200"
              size="small"
              show-word-limit
            />
            <span
              v-else
              :class="{
                'text-primary font-medium': scope.row.subjectCode?.startsWith('I'),
                'font-medium': isApplyBudgetExpenseParentRow(scope.row.subjectCode)
              }"
              >{{ scope.row.subjectName }}</span
            >
          </template>
        </el-table-column>
        <el-table-column :label="t('projectApply.budget.tableColumns.amountWan')" width="130" align="right">
          <template #default="scope">
            <el-input-number
              v-if="editable"
              v-model="scope.row.amountWan"
              :min="0"
              :precision="4"
              :step="0.1"
              :disabled="isApplyBudgetExpenseParentRow(scope.row.subjectCode)"
              controls-position="right"
              style="width: 118px"
              @change="syncTotalFromLines"
            />
            <div v-if="editable && Number(scope.row.amountWan ?? 0) > 0" class="text-xs text-[var(--el-text-color-secondary)] mt-1">
              {{ t('rpmBudgetItem.amountWanYuanHint', { yuan: formatAmount(Number(scope.row.amountWan) * BUDGET_YUAN_PER_WAN) }) }}
            </div>
            <span v-else>{{ formatBudgetWan(Number(scope.row.amountWan ?? 0)) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('projectApply.budget.tableColumns.remark')" min-width="140">
          <template #default="scope">
            <el-input
              v-if="editable"
              v-model="scope.row.remark"
              :placeholder="t('projectApply.budget.placeholders.optional')"
              maxlength="500"
            />
            <span v-else>{{ scope.row.remark || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column
          v-if="editable"
          :label="t('projectApply.budget.tableColumns.actions')"
          width="90"
          align="center"
        >
          <template #default="scope">
            <el-button
              v-if="isApplyBudgetCustomSubjectRow(scope.row.subjectCode)"
              link
              type="danger"
              icon="Delete"
              @click="removeCustomOtherRow(scope.row.subjectCode!)"
            >
              {{ t('projectApply.budget.removeCustomLine') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="editable && majorEnabled[block.key]" class="mt-2">
        <el-button type="primary" link icon="Plus" size="small" @click="addCustomOtherRow(block)">
          {{ t('projectApply.budget.addCustomLine') }}
        </el-button>
      </div>
    </div>
    <div class="flex flex-wrap gap-6 text-sm mb-2">
      <span>
        {{ t('projectApply.budget.summary.expenseTotalPrefix') }}<b>{{ formatBudgetWan(totalBudgetWanFromExpense) }}</b>
        {{ t('projectApply.budget.summary.correspondsTo') }} <b>{{ formatAmount(totalBudgetAmount) }}</b
        >{{ t('projectApply.budget.summary.yuanSuffix') }}
      </span>
      <span>
        {{ t('projectApply.budget.summary.specialGrantTotalPrefix') }}<b>{{ formatBudgetWan(incomeGrantWan) }}</b>
      </span>
      <span>
        {{ t('projectApply.budget.summary.appliedBudgetTotalPrefix') }}<b>{{ formatBudgetWan(appliedBudgetWan) }}</b>
        {{ t('projectApply.budget.summary.correspondsTo') }} <b>{{ formatAmount(appliedBudgetAmount) }}</b
        >{{ t('projectApply.budget.summary.yuanSuffix') }}
      </span>
    </div>
  </div>
</template>

<script setup lang="ts">
import {
  APPLY_BUDGET_EXPENSE_PARENT_CODES,
  BUDGET_YUAN_PER_WAN,
  getApplyBudgetBlockFilterOptionCodes,
  isApplyBudgetCustomSubjectRow,
  recomputeApplyBudgetParentAmountsWan,
  type ApplyBudgetLine
} from '@/api/rpm/project/applyBudget/types';
import { useApplyBudgetMajorBlocks } from '@/composables/rpm/useApplyBudgetMajorBlocks';
import { useI18n } from 'vue-i18n';

const props = withDefaults(
  defineProps<{
    editable?: boolean;
    showExport?: boolean;
    projectId?: string | number;
  }>(),
  { editable: true, showExport: false }
);

const lines = defineModel<ApplyBudgetLine[]>('lines', { required: true });
const totalBudgetAmount = defineModel<number>('totalBudgetAmount', { default: 0 });
const appliedBudgetAmount = defineModel<number>('appliedBudgetAmount', { default: 0 });

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();

const amountFormatter = new Intl.NumberFormat('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

const isApplyBudgetExpenseParentRow = (code?: string) => (code ? APPLY_BUDGET_EXPENSE_PARENT_CODES.has(code) : false);

const totalBudgetWanFromExpense = computed(() => {
  let s = 0;
  for (const r of lines.value) {
    const code = r.subjectCode ?? '';
    if (code.startsWith('I')) continue;
    if (APPLY_BUDGET_EXPENSE_PARENT_CODES.has(code)) continue;
    s += Number(r.amountWan ?? 0);
  }
  return s;
});

const incomeGrantWan = computed(() => {
  let s = 0;
  for (const r of lines.value) {
    if (!r.subjectCode?.startsWith('I')) continue;
    s += Number(r.amountWan ?? 0);
  }
  return s;
});

const appliedBudgetWan = computed(() => totalBudgetWanFromExpense.value + incomeGrantWan.value);

const formatBudgetWan = (v: number) => {
  if (v == null || Number.isNaN(Number(v))) return '0.00';
  return new Intl.NumberFormat('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 4 }).format(Number(v));
};

const formatAmount = (value?: number | string) => {
  if (value === null || value === undefined || value === '') return '-';
  const num = Number(value);
  return Number.isNaN(num) ? '-' : amountFormatter.format(num);
};

const syncTotalFromLines = () => {
  recomputeApplyBudgetParentAmountsWan(lines.value);
  const expenseYuan = Math.round(totalBudgetWanFromExpense.value * BUDGET_YUAN_PER_WAN * 100) / 100;
  totalBudgetAmount.value = expenseYuan;
  const grantYuan = Math.round(incomeGrantWan.value * BUDGET_YUAN_PER_WAN * 100) / 100;
  appliedBudgetAmount.value = Math.round((expenseYuan + grantYuan) * 100) / 100;
};

const {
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
} = useApplyBudgetMajorBlocks(lines, { onBlockCleared: syncTotalFromLines });

const handleExportApplyBudget = () => {
  if (!props.projectId) return;
  proxy?.download('rpm/project/applyBudget/export/' + props.projectId, {}, `rpm_apply_budget_${props.projectId}_${new Date().getTime()}.xlsx`);
};

onMounted(() => {
  syncMajorEnabledFromLines();
  syncTotalFromLines();
});

defineExpose({ resetMajorAndFilters, syncMajorEnabledFromLines, syncTotalFromLines });
</script>
