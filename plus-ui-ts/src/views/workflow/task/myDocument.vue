<template>
  <page-container :title="t('workflowMyDocument.pageTitle')" :subtitle="t('workflowMyDocument.pageSubtitle')">
    <search-panel
      v-show="showSearch"
      ref="searchPanelRef"
      :model="queryParams"
      :collapsible="false"
      :search-text="t('workflowTaskWait.search')"
      :reset-text="t('workflowTaskWait.reset')"
      @search="handleQuery"
      @reset="resetQuery"
    >
      <el-form-item :label="t('workflowTaskWait.businessTitle')" prop="businessTitle">
        <el-input v-model="queryParams.businessTitle" :placeholder="t('workflowWorkbench.titlePh')" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item :label="t('workflowWorkbench.category')" prop="flowCode">
        <el-select v-model="queryParams.flowCode" clearable :placeholder="t('workflowWorkbench.categoryPh')" style="width: 180px">
          <el-option v-for="opt in rpmFlowOptions" :key="opt.value" :label="flowOptionLabel(opt.value)" :value="opt.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('workflowWorkbench.applyDate')">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD HH:mm:ss"
          :default-time="defaultTime"
          :start-placeholder="t('workflowWorkbench.startDate')"
          :end-placeholder="t('workflowWorkbench.endDate')"
        />
      </el-form-item>
    </search-panel>
    <el-card shadow="never">
      <template #header>
        <action-bar>
          <span class="list-section-title">{{ t('workflowMyDocument.listTitle') }}</span>
          <el-radio-group v-model="statusTab" @change="handleQuery">
            <el-radio-button label="waiting,draft">{{ t('workflowWorkbench.tabRunning') }}</el-radio-button>
            <el-radio-button label="finish">{{ t('workflowWorkbench.tabFinished') }}</el-radio-button>
            <el-radio-button label="cancel,back">{{ t('workflowWorkbench.tabCancelled') }}</el-radio-button>
          </el-radio-group>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="handleQuery"></right-toolbar>
          </template>
        </action-bar>
      </template>

      <el-table v-if="!isMobile" v-loading="loading" border :data="processInstanceList">
        <el-table-column align="center" type="index" :label="t('workflowTaskWait.index')" width="60" />
        <el-table-column :show-overflow-tooltip="true" prop="businessCode" :label="t('workflowWorkbench.processNo')" min-width="140" />
        <el-table-column :show-overflow-tooltip="true" prop="businessTitle" :label="t('workflowWorkbench.subject')" min-width="220">
          <template #default="scope">{{ scope.row.businessTitle || scope.row.flowName }}</template>
        </el-table-column>
        <el-table-column align="center" :label="t('workflowWorkbench.category')" min-width="110">
          <template #default="scope">{{ resolveCategory(scope.row) }}</template>
        </el-table-column>
        <el-table-column align="center" prop="createTime" :label="t('workflowWorkbench.applyDate')" width="170" />
        <el-table-column align="center" prop="updateTime" :label="t('workflowWorkbench.approveDate')" width="170" />
        <el-table-column align="center" :label="t('workflowWorkbench.status')" width="110">
          <template #default="scope">
            <el-tag :type="statusTag(scope.row.flowStatus)">{{ statusText(scope.row.flowStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowTaskWait.actions')" align="center" width="280">
          <template #default="scope">
            <el-button link type="primary" @click="handleOpen(scope.row, 'view')">{{ t('workflowTaskWait.view') }}</el-button>
            <el-button link type="primary" @click="openRoute(scope.row.id)">{{ t('flowRoute.open') }}</el-button>
            <el-button link type="primary" @click="openOpinions(scope.row)">{{ t('workflowWorkbench.opinions') }}</el-button>
            <el-button v-if="scope.row.flowStatus === 'waiting'" link type="danger" @click="handleCancelProcessApply(scope.row.businessId)">{{
              t('workflowMyDocument.revoke')
            }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in processInstanceList"
          :key="row.id"
          :title="row.businessTitle || row.flowName"
          :subtitle="row.createTime"
          :fields="[
            { label: t('workflowWorkbench.processNo'), value: row.businessCode },
            { label: t('workflowWorkbench.category'), value: resolveCategory(row) }
          ]"
        >
          <template #status>
            <el-tag :type="statusTag(row.flowStatus)">{{ statusText(row.flowStatus) }}</el-tag>
          </template>
          <template #actions>
            <el-button link type="primary" @click="handleOpen(row, 'view')">{{ t('workflowTaskWait.view') }}</el-button>
            <el-button link type="primary" @click="openRoute(row.id)">{{ t('flowRoute.open') }}</el-button>
            <el-button v-if="row.flowStatus === 'waiting'" link type="danger" @click="handleCancelProcessApply(row.businessId)">{{
              t('workflowMyDocument.revoke')
            }}</el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !processInstanceList.length" :description="t('common.empty')" />
      </div>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <flow-route-dialog ref="routeDialogRef" />
    <approval-record ref="approvalRecordRef" />
  </page-container>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { pageByCurrent, cancelProcessApply } from '@/api/workflow/instance';
import { FlowInstanceQuery, FlowInstanceVO } from '@/api/workflow/instance/types';
import workflowCommon from '@/api/workflow/workflowCommon';
import { RouterJumpVo } from '@/api/workflow/workflowCommon/types';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import FlowRouteDialog from '@/components/Process/FlowRouteDialog.vue';
import ApprovalRecord from '@/components/Process/approvalRecord.vue';
import { flowOptionLabel, resolveCategory, rpmFlowOptions, statusTag, statusText as toStatusText } from '@/utils/flowWorkbench';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { isMobile } = useMobileListView();
const searchPanelRef = ref<{ resetFields: () => void }>();
const routeDialogRef = ref<InstanceType<typeof FlowRouteDialog>>();
const approvalRecordRef = ref<InstanceType<typeof ApprovalRecord>>();
const loading = ref(true);
const showSearch = ref(true);
const total = ref(0);
const processInstanceList = ref<FlowInstanceVO[]>([]);
const statusTab = ref('waiting,draft');
const dateRange = ref<[string, string] | undefined>(undefined);
const defaultTime: [Date, Date] = [new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)];
const queryParams = ref<FlowInstanceQuery>({
  pageNum: 1,
  pageSize: 10,
  businessTitle: undefined,
  flowCode: undefined,
  flowStatus: 'waiting,draft',
  rpmOnly: true
});

const statusText = (status: string) => toStatusText(status, t);

onMounted(() => {
  getList();
});

const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};

const resetQuery = () => {
  searchPanelRef.value?.resetFields();
  dateRange.value = undefined;
  queryParams.value.pageNum = 1;
  queryParams.value.pageSize = 10;
  handleQuery();
};

const getList = () => {
  loading.value = true;
  queryParams.value.flowStatus = statusTab.value;
  if (dateRange.value?.length === 2) {
    queryParams.value.beginTime = dateRange.value[0];
    queryParams.value.endTime = dateRange.value[1];
  } else {
    queryParams.value.beginTime = undefined;
    queryParams.value.endTime = undefined;
  }
  pageByCurrent(queryParams.value)
    .then((resp) => {
      processInstanceList.value = resp.rows;
      total.value = resp.total;
    })
    .catch(() => {
      processInstanceList.value = [];
      total.value = 0;
    })
    .finally(() => {
      loading.value = false;
    });
};

const handleCancelProcessApply = async (businessId: string) => {
  await proxy?.$modal.confirm(t('workflowMyDocument.confirmRevoke'));
  loading.value = true;
  await cancelProcessApply({
    businessId,
    message: t('workflowMyDocument.revokeMessage')
  }).finally(() => (loading.value = false));
  getList();
  proxy?.$modal.msgSuccess(t('workflowMyDocument.revokeSuccess'));
};

const handleOpen = async (row: FlowInstanceVO, type: string) => {
  const fc = row.flowCode != null ? String(row.flowCode) : '';
  const isRpm = fc.startsWith('rpm_');
  const routerJumpVo = reactive<RouterJumpVo>({
    businessId: row.businessId,
    taskId: isRpm ? undefined : row.id,
    type,
    formCustom: (row as any).formCustom,
    formPath: (row as any).formPath,
    flowCode: row.flowCode
  });
  workflowCommon.routerJump(routerJumpVo, proxy);
};

const openRoute = (id: string | number) => {
  routeDialogRef.value?.open(id);
};

const openOpinions = (row: FlowInstanceVO) => {
  approvalRecordRef.value?.init(row.businessId);
};
</script>
