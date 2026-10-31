<template>
  <div class="page-container">
    <search-panel :collapsible="false" @search="searchBudgetItems" @reset="resetBudgetItemFilter">
      <el-form-item :label="t('rpmCommon.ownerProject')">
        <el-select
          v-model="projectId"
          filterable
          clearable
          :placeholder="t('rpmCommon.filterProjectOptional')"
          style="width: 280px"
          @change="onProjectChange"
        >
          <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('rpmBudgetItem.budgetVersionPlaceholder')">
        <el-select
          v-model="queryParams.budgetId"
          filterable
          clearable
          :placeholder="t('rpmBudgetItem.budgetVersionPlaceholder')"
          style="width: 260px"
          :disabled="!projectId"
          @change="handleBudgetChange"
        >
          <el-option v-for="b in budgetOptions" :key="b.budgetId" :label="budgetLabel(b)" :value="b.budgetId!" />
        </el-select>
      </el-form-item>
    </search-panel>

    <el-card shadow="hover">
      <template v-if="queryParams.budgetId" #header>
        <action-bar>
          <el-button
            v-hasPermi="['rpm:budgetItem:edit']"
            type="primary"
            :loading="saveLoading"
            :disabled="!budgetSaveEnabled"
            @click="handleSaveTable"
          >
            {{ t('rpmBudgetItem.saveBudgetTable') }}
          </el-button>
        </action-bar>
      </template>

      <feature-hint v-if="!projectId" storage-key="rpm-budgetItem-portfolio" :title="t('rpmBudgetManage.portfolioOverviewHint')" />
      <feature-hint v-if="projectId" storage-key="rpm-budgetItem-inherit" :title="t('rpmBudget.inheritApplyHint')" />
      <div v-if="!projectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:budgetManage:query']" type="primary" plain @click="goBudgetManage">{{
          t('rpmBudget.goBudgetManage')
        }}</el-button>
        <el-button v-hasPermi="['rpm:budget:list']" type="primary" plain @click="goBudgetList">{{ t('rpmBudget.goProjectBudget') }}</el-button>
      </div>

      <div v-if="!projectId" class="mb-4">
        <div class="text-sm text-gray-600 mb-2">{{ t('rpmBudgetItem.portfolioBrowseTitle') }}</div>
        <el-table v-if="!isMobile" v-loading="portfolioLoading" border stripe size="small" :data="portfolioRecentBudgets">
          <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
          <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="140" show-overflow-tooltip />
          <el-table-column :label="t('rpmBudget.versionNo')" prop="versionNo" width="88" />
          <el-table-column :label="t('rpmBudget.budgetName')" prop="budgetName" min-width="120" show-overflow-tooltip />
          <el-table-column :label="t('rpmBudget.totalAmountYuanShort')" prop="totalAmount" width="120">
            <template #default="scope">
              {{ formatAmountYuan(Number(scope.row.totalAmount ?? 0)) }}
            </template>
          </el-table-column>
          <el-table-column :label="t('rpmMilestone.status')" prop="budgetStatus" width="100">
            <template #default="scope">
              <dict-tag v-if="scope.row.budgetStatus != null" :options="rpm_budget_status" :value="scope.row.budgetStatus" />
              <span v-else>{{ t('rpmWorkflowHandle.empty') }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('workflowTaskWait.actions')" width="120" fixed="right" align="center">
            <template #default="scope">
              <el-button v-hasPermi="['rpm:budgetItem:list']" link type="primary" @click="goMaintainBudgetItems(scope.row)">{{
                t('rpmBudgetItem.openItemEditor')
              }}</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div v-else v-loading="portfolioLoading" class="mobile-card-list">
          <MobileDataCard
            v-for="row in portfolioRecentBudgets"
            :key="row.budgetId"
            :title="row.projectName || row.budgetName"
            :subtitle="row.projectNo"
            :fields="[
              { label: t('rpmBudget.budgetName'), value: row.budgetName },
              { label: t('rpmBudget.versionNo'), value: row.versionNo != null ? `V${row.versionNo}` : '—' },
              { label: t('rpmBudget.totalAmountYuanShort'), value: formatAmountYuan(Number(row.totalAmount ?? 0)) },
              {
                label: t('rpmMilestone.status'),
                value: row.budgetStatus != null ? dictLabel(rpm_budget_status, row.budgetStatus) : t('rpmWorkflowHandle.empty')
              }
            ]"
          >
            <template #status>
              <dict-tag v-if="row.budgetStatus != null" :options="rpm_budget_status" :value="row.budgetStatus" />
            </template>
            <template #actions>
              <el-button v-hasPermi="['rpm:budgetItem:list']" link type="primary" size="small" @click="goMaintainBudgetItems(row)">
                {{ t('rpmBudgetItem.openItemEditor') }}
              </el-button>
            </template>
          </MobileDataCard>
          <el-empty
            v-if="!portfolioLoading && (!portfolioRecentBudgets || portfolioRecentBudgets.length === 0)"
            class="mt-2"
            :description="t('rpmBudgetItem.portfolioBrowseEmpty')"
          />
        </div>
        <el-empty
          v-if="!isMobile && !portfolioLoading && (!portfolioRecentBudgets || portfolioRecentBudgets.length === 0)"
          class="mt-2"
          :description="t('rpmBudgetItem.portfolioBrowseEmpty')"
        />
      </div>

      <el-empty v-else-if="!queryParams.budgetId" :description="t('rpmBudgetItem.emptySelectProjectAndBudget')" />
      <template v-else>
        <p class="text-gray-600 text-sm mb-2">{{ t('rpmBudgetItem.descriptionHtml') }}</p>
        <div v-loading="loading" class="min-h-[120px]">
          <div v-for="block in APPLY_BUDGET_MAJOR_BLOCKS" :key="block.key" class="mb-4 rounded border border-[var(--el-border-color-lighter)] p-3">
            <div class="flex flex-wrap items-center gap-3 mb-2">
              <el-switch
                v-model="majorEnabled[block.key]"
                :disabled="!budgetSaveEnabled"
                inline-prompt
                :active-text="t('rpmBudgetItem.enableMajor')"
                :inactive-text="t('rpmBudgetItem.disableMajor')"
                @change="(v: string | number | boolean) => onMajorEnabledChange(block, !!v)"
              />
              <span class="font-medium text-sm">{{ majorBlockTitle(block) }}</span>
              <el-select
                v-if="getApplyBudgetBlockFilterOptionCodes(block, applyBudgetLines).length >= 2"
                v-model="blockChildFilterMulti[block.key]"
                multiple
                collapse-tags
                collapse-tags-tooltip
                clearable
                filterable
                :placeholder="t('rpmBudgetItem.childSelectPlaceholder')"
                style="width: min(100%, 420px)"
                size="small"
              >
                <el-option
                  v-for="c in getApplyBudgetBlockFilterOptionCodes(block, applyBudgetLines)"
                  :key="c"
                  :label="applyLineLabel(c)"
                  :value="c"
                />
              </el-select>
            </div>
            <el-table v-show="majorEnabled[block.key]" :data="budgetRowsForBlock(block)" border size="small" max-height="360" class="mb-0">
              <el-table-column :label="t('rpmBudgetItem.index')" type="index" width="50" align="center" />
              <el-table-column :label="t('rpmBudgetItem.subjectName')" min-width="260">
                <template #default="scope">
                  <el-input
                    v-if="budgetSaveEnabled && isApplyBudgetCustomSubjectRow(scope.row.subjectCode)"
                    v-model="scope.row.subjectName"
                    :placeholder="t('rpmBudgetItem.customSubjectPlaceholder')"
                    maxlength="200"
                    size="small"
                    show-word-limit
                  />
                  <span
                    v-else
                    :class="{
                      'text-primary font-medium': scope.row.subjectCode?.startsWith('I'),
                      'font-medium': isExpenseParentRow(scope.row.subjectCode)
                    }"
                    >{{ scope.row.subjectName }}</span
                  >
                </template>
              </el-table-column>
              <el-table-column :label="t('rpmBudgetItem.amountWan')" width="130" align="right">
                <template #default="scope">
                  <el-input-number
                    v-model="scope.row.amountWan"
                    :min="0"
                    :precision="4"
                    :step="0.1"
                    :disabled="!budgetSaveEnabled || isExpenseParentRow(scope.row.subjectCode)"
                    controls-position="right"
                    style="width: 118px"
                    @change="onLineAmountChange"
                  />
                  <div v-if="Number(scope.row.amountWan ?? 0) > 0" class="text-xs text-[var(--el-text-color-secondary)] mt-1">
                    {{ t('rpmBudgetItem.amountWanYuanHint', { yuan: formatAmountYuan(Number(scope.row.amountWan) * 10000) }) }}
                  </div>
                </template>
              </el-table-column>
              <el-table-column :label="t('rpmBudgetItem.budgetBasis')" min-width="140">
                <template #default="scope">
                  <el-input v-model="scope.row.remark" :placeholder="t('rpmBudgetItem.optional')" maxlength="500" :disabled="!budgetSaveEnabled" />
                </template>
              </el-table-column>
              <el-table-column v-if="budgetSaveEnabled" :label="t('rpmBudgetItem.actions')" width="90" align="center">
                <template #default="scope">
                  <el-button
                    v-if="isApplyBudgetCustomSubjectRow(scope.row.subjectCode)"
                    link
                    type="danger"
                    icon="Delete"
                    @click="removeCustomOtherRow(scope.row.subjectCode!)"
                  >
                    {{ t('rpmBudgetItem.removeCustomLine') }}
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
            <div v-if="budgetSaveEnabled && majorEnabled[block.key]" class="mt-2">
              <el-button type="primary" link icon="Plus" size="small" @click="addCustomOtherRow(block)">
                {{ t('rpmBudgetItem.addCustomLine') }}
              </el-button>
            </div>
          </div>
        </div>
        <div class="flex flex-wrap gap-6 text-sm">
          <span
            >{{ t('rpmBudgetItem.expenseTotalPrefix') }}<b>{{ formatBudgetWan(totalBudgetWanFromExpense) }}</b>
            {{ t('rpmBudgetItem.expenseTotalMiddle') }}<b>{{ formatAmountYuan(currentBudgetTotalYuan) }}</b> {{ t('rpmBudgetItem.yuan') }}</span
          >
          <span
            >{{ t('rpmBudgetItem.grantTotalPrefix') }}<b>{{ formatBudgetWan(incomeGrantWan) }}</b></span
          >
        </div>
      </template>
    </el-card>
  </div>
</template>

<script setup name="RpmProjectBudgetItem" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject, getProject } from '@/api/rpm/project';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { listProjectBudget, ProjectBudgetVO } from '@/api/rpm/project/budget';
import { getBudgetManagePortfolioDashboard } from '@/api/rpm/project/budgetManage';
import { listProjectBudgetItem, ProjectBudgetItemVO, saveProjectBudgetApplyTable } from '@/api/rpm/project/budgetItem';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import {
  APPLY_BUDGET_EXPENSE_PARENT_CODES,
  BUDGET_YUAN_PER_WAN,
  DEFAULT_APPLY_BUDGET_TEMPLATE,
  getApplyBudgetBlockFilterOptionCodes,
  isApplyBudgetCustomSubjectRow,
  isApplyBudgetOtherFamilyCode,
  recomputeApplyBudgetParentAmountsWan,
  shouldDisplayOtherFamilyRow,
  type ApplyBudgetLine
} from '@/api/rpm/project/applyBudget/types';
import { useApplyBudgetMajorBlocks } from '@/composables/rpm/useApplyBudgetMajorBlocks';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t, locale } = useI18n();
const route = useRoute();
const router = useRouter();
const { rpm_budget_status } = toRefs<any>(proxy?.useDict('rpm_budget_status'));
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const dictLabel = (options: Array<{ label: string; value: string | number }> | undefined, value: string | number | undefined) => {
  if (value === undefined || value === null || value === '') return '—';
  const hit = (options || []).find((d) => String(d.value) === String(value));
  return hit?.label ?? String(value);
};

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const budgetOptions = ref<ProjectBudgetVO[]>([]);
const portfolioRecentBudgets = ref<ProjectBudgetVO[]>([]);
const portfolioLoading = ref(false);
const projectId = ref<string | number | undefined>(undefined);
const applyBudgetLines = ref<ApplyBudgetLine[]>([]);
const loading = ref(false);
const saveLoading = ref(false);
const budgetSaveEnabled = ref(false);
const currentBudgetTotalYuan = ref(0);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 500,
  budgetId: undefined as string | number | undefined
});

const budgetLabel = (b: ProjectBudgetVO) => {
  const ta = b.totalAmount ?? 0;
  return `V${b.versionNo ?? '-'} ${b.budgetName || ''} (${t('rpmBudgetItem.expenseTotalShort')} ${ta} ${t('rpmBudgetItem.yuan')})`;
};

const isExpenseParentRow = (code?: string) => (code ? APPLY_BUDGET_EXPENSE_PARENT_CODES.has(code) : false);

const totalBudgetWanFromExpense = computed(() => {
  let s = 0;
  for (const r of applyBudgetLines.value) {
    const code = r.subjectCode ?? '';
    if (code.startsWith('I')) continue;
    if (APPLY_BUDGET_EXPENSE_PARENT_CODES.has(code)) continue;
    s += Number(r.amountWan ?? 0);
  }
  return s;
});

const incomeGrantWan = computed(() => {
  let s = 0;
  for (const r of applyBudgetLines.value) {
    if (!r.subjectCode?.startsWith('I')) continue;
    s += Number(r.amountWan ?? 0);
  }
  return s;
});

const formatBudgetWan = (v: number) => {
  if (v == null || Number.isNaN(Number(v))) return '0.00';
  const localeTag = locale.value === 'en_US' ? 'en-US' : 'zh-CN';
  return new Intl.NumberFormat(localeTag, { minimumFractionDigits: 2, maximumFractionDigits: 4 }).format(Number(v));
};

const formatAmountYuan = (v: number) => {
  if (v == null || Number.isNaN(Number(v))) return '0.00';
  const localeTag = locale.value === 'en_US' ? 'en-US' : 'zh-CN';
  return new Intl.NumberFormat(localeTag, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(Number(v));
};

const onLineAmountChange = () => {
  recomputeApplyBudgetParentAmountsWan(applyBudgetLines.value);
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
} = useApplyBudgetMajorBlocks(applyBudgetLines);

const cloneTemplateLines = (): ApplyBudgetLine[] =>
  DEFAULT_APPLY_BUDGET_TEMPLATE.map((r) => ({
    subjectCode: r.subjectCode,
    subjectName: r.subjectName,
    amountWan: r.amountWan ?? 0,
    sortOrder: r.sortOrder,
    remark: r.remark
  }));

const mergeTemplateWithApiRows = (rows: ProjectBudgetItemVO[]): ApplyBudgetLine[] => {
  const byCode = new Map<string, ProjectBudgetItemVO>();
  for (const r of rows || []) {
    if (r.subjectCode) {
      byCode.set(r.subjectCode, r);
    }
  }
  const fixed = DEFAULT_APPLY_BUDGET_TEMPLATE.map((t) => {
    const db = byCode.get(t.subjectCode!);
    const base: ApplyBudgetLine = {
      itemId: db?.itemId,
      subjectCode: t.subjectCode,
      subjectName: t.subjectName,
      amountWan: t.amountWan ?? 0,
      sortOrder: t.sortOrder,
      remark: db?.remark
    };
    if (db?.amount != null) {
      base.amountWan = Math.round((Number(db.amount) / BUDGET_YUAN_PER_WAN) * 1e6) / 1e6;
    }
    return base;
  });
  const others: ApplyBudgetLine[] = [];
  for (const r of rows || []) {
    const code = r.subjectCode != null ? String(r.subjectCode) : '';
    if (!isApplyBudgetOtherFamilyCode(code)) continue;
    const amountWan = r.amount != null ? Math.round((Number(r.amount) / BUDGET_YUAN_PER_WAN) * 1e6) / 1e6 : 0;
    const row: ApplyBudgetLine = {
      itemId: r.itemId,
      subjectCode: code,
      subjectName: r.subjectName ?? '',
      amountWan,
      sortOrder: r.sortOrder,
      remark: r.remark
    };
    if (!shouldDisplayOtherFamilyRow(row)) continue;
    others.push(row);
  }
  others.sort((a, b) => Number(a.sortOrder ?? 0) - Number(b.sortOrder ?? 0));
  return [...fixed, ...others];
};

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 300,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_IN_RESEARCH_MODULES
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const refreshBudgetSaveEnabled = async () => {
  if (!projectId.value) {
    budgetSaveEnabled.value = false;
    return;
  }
  try {
    const res = await getProject(projectId.value);
    budgetSaveEnabled.value = res.data?.projectStatus === 'IN_PROGRESS';
  } catch {
    budgetSaveEnabled.value = false;
  }
};

const fetchBudgetOptions = async () => {
  if (!projectId.value) {
    budgetOptions.value = [];
    return;
  }
  const res = await listProjectBudget({ projectId: projectId.value, pageNum: 1, pageSize: 100 });
  budgetOptions.value = res.rows || [];
};

const loadPortfolioRecentBudgets = async () => {
  if (projectId.value) {
    portfolioRecentBudgets.value = [];
    return;
  }
  portfolioLoading.value = true;
  try {
    const res = await getBudgetManagePortfolioDashboard(12);
    portfolioRecentBudgets.value = res.data?.recentBudgets || [];
  } catch {
    portfolioRecentBudgets.value = [];
  } finally {
    portfolioLoading.value = false;
  }
};

const goMaintainBudgetItems = async (row: ProjectBudgetVO) => {
  if (row.projectId == null || row.budgetId == null) {
    proxy?.$modal.msgWarning(t('rpmBudgetItem.openItemEditorMissingIds'));
    return;
  }
  // 已在本页时 router.push 同路由不会再次 onMounted，需直接切入项目/版本并加载明细
  await openBudgetEditor(row.projectId, row.budgetId);
};

/** 选中项目+预算版本并加载费用预算表（同步 URL query，便于刷新/外链） */
const openBudgetEditor = async (pid: string | number, bid: string | number) => {
  const matchedProject = projectOptions.value.find((o) => String(o.value) === String(pid));
  projectId.value = matchedProject?.value ?? pid;
  portfolioRecentBudgets.value = [];
  queryParams.pageNum = 1;
  applyBudgetLines.value = [];
  resetMajorAndFilters();
  await refreshBudgetSaveEnabled();
  await fetchBudgetOptions();
  const matched = budgetOptions.value.find((x) => String(x.budgetId) === String(bid));
  queryParams.budgetId = matched?.budgetId ?? bid;
  currentBudgetTotalYuan.value = matched != null ? Number(matched.totalAmount ?? 0) : 0;
  await getList();
  const nextQuery = { projectId: String(pid), budgetId: String(bid) };
  const sameQuery = String(route.query.projectId ?? '') === nextQuery.projectId && String(route.query.budgetId ?? '') === nextQuery.budgetId;
  if (!sameQuery) {
    await router.replace({ path: route.path, query: nextQuery });
  }
};

const applyQueryFromRoute = async () => {
  const qp = route.query.projectId;
  const qb = route.query.budgetId;
  if (!qp) {
    if (!projectId.value) {
      await loadPortfolioRecentBudgets();
    }
    return;
  }
  const pid = Array.isArray(qp) ? qp[0] : qp;
  const bidRaw = qb ? (Array.isArray(qb) ? qb[0] : qb) : undefined;
  if (bidRaw) {
    // 已选中同一组合则跳过，避免与 openBudgetEditor 的 replace 重复拉数
    if (String(projectId.value ?? '') === String(pid) && String(queryParams.budgetId ?? '') === String(bidRaw) && applyBudgetLines.value.length) {
      return;
    }
    await openBudgetEditor(pid as string | number, bidRaw as string | number);
    return;
  }
  projectId.value = pid as string | number;
  portfolioRecentBudgets.value = [];
  await refreshBudgetSaveEnabled();
  await fetchBudgetOptions();
};

const goBudgetManage = () => {
  router.push({ path: '/rpm/funding/budgetManage' });
};

const goBudgetList = () => {
  router.push({ path: '/rpm/funding/budget' });
};

const resetBudgetItemFilter = () => {
  projectId.value = undefined;
  void onProjectChange();
};

const searchBudgetItems = () => {
  if (queryParams.budgetId) {
    getList();
    return;
  }
  void onProjectChange();
};

const onProjectChange = async () => {
  queryParams.pageNum = 1;
  queryParams.budgetId = undefined;
  budgetOptions.value = [];
  applyBudgetLines.value = [];
  currentBudgetTotalYuan.value = 0;
  resetMajorAndFilters();
  if (!projectId.value) {
    await loadPortfolioRecentBudgets();
    return;
  }
  portfolioRecentBudgets.value = [];
  await refreshBudgetSaveEnabled();
  await fetchBudgetOptions();
  if (budgetOptions.value.length === 1) {
    queryParams.budgetId = budgetOptions.value[0].budgetId;
    currentBudgetTotalYuan.value = Number(budgetOptions.value[0].totalAmount ?? 0);
    await getList();
  }
};

const handleBudgetChange = () => {
  queryParams.pageNum = 1;
  const b = budgetOptions.value.find((x) => x.budgetId === queryParams.budgetId);
  currentBudgetTotalYuan.value = b != null ? Number(b.totalAmount ?? 0) : 0;
  getList();
};

const getList = async () => {
  if (!queryParams.budgetId) return;
  loading.value = true;
  try {
    const res = await listProjectBudgetItem({
      budgetId: queryParams.budgetId,
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    });
    const rows = (res as any).rows ?? [];
    if (rows.length) {
      applyBudgetLines.value = mergeTemplateWithApiRows(rows);
    } else {
      applyBudgetLines.value = cloneTemplateLines();
    }
    recomputeApplyBudgetParentAmountsWan(applyBudgetLines.value);
    // 与申报弹窗一致：按已有金额自动展开大类；勿用 reset（会把全部开关置为「不填报」导致明细被隐藏）
    syncMajorEnabledFromLines();
  } finally {
    loading.value = false;
  }
};

const handleSaveTable = async () => {
  if (!queryParams.budgetId) return;
  recomputeApplyBudgetParentAmountsWan(applyBudgetLines.value);
  for (const r of applyBudgetLines.value) {
    if (!isApplyBudgetOtherFamilyCode(r.subjectCode)) continue;
    const name = (r.subjectName ?? '').trim();
    const amt = Number(r.amountWan ?? 0);
    if (amt > 0 && !name) {
      proxy?.$modal.msgError(t('rpmBudgetItem.customNameRequired'));
      return;
    }
  }
  const linesToSave = applyBudgetLines.value.filter((r) => {
    if (!isApplyBudgetOtherFamilyCode(r.subjectCode)) return true;
    const name = (r.subjectName ?? '').trim();
    const amt = Number(r.amountWan ?? 0);
    return name !== '' || amt !== 0;
  });
  saveLoading.value = true;
  try {
    await saveProjectBudgetApplyTable({
      budgetId: queryParams.budgetId,
      items: linesToSave.map((r) => ({
        itemId: r.itemId,
        subjectCode: r.subjectCode,
        subjectName: r.subjectName,
        amount: Math.round(Number(r.amountWan ?? 0) * BUDGET_YUAN_PER_WAN * 100) / 100,
        sortOrder: r.sortOrder,
        remark: r.remark
      }))
    });
    proxy?.$modal.msgSuccess(t('rpmBudgetItem.saveSuccess'));
    await fetchBudgetOptions();
    const b = budgetOptions.value.find((x) => x.budgetId === queryParams.budgetId);
    currentBudgetTotalYuan.value = b != null ? Number(b.totalAmount ?? 0) : 0;
    await getList();
  } finally {
    saveLoading.value = false;
  }
};

onMounted(async () => {
  await loadProjectOptions();
  await applyQueryFromRoute();
});

watch(
  () => [route.query.projectId, route.query.budgetId] as const,
  async ([pid, bid], [prevPid, prevBid]) => {
    if (String(pid ?? '') === String(prevPid ?? '') && String(bid ?? '') === String(prevBid ?? '')) {
      return;
    }
    // 仅处理外链/其它页带参进入；本页 openBudgetEditor 已加载时可被 applyQueryFromRoute 短路
    await applyQueryFromRoute();
  }
);
</script>
