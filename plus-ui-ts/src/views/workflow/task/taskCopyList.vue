<template>
  <page-container :title="t('route.我的传阅')" :subtitle="t('workflowTaskWait.copySubtitle')">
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
        <el-input v-model="queryParams.businessTitle" :placeholder="t('workflowWorkbench.titlePh')" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item :label="t('workflowWorkbench.category')" prop="flowCode">
        <el-select v-model="queryParams.flowCode" clearable :placeholder="t('workflowWorkbench.categoryPh')" style="width: 180px">
          <el-option v-for="opt in rpmFlowOptions" :key="opt.value" :label="flowOptionLabel(opt.value)" :value="opt.value" />
        </el-select>
      </el-form-item>
    </search-panel>
    <el-card shadow="never">
      <template #header>
        <action-bar>
          <span class="list-section-title">{{ t('workflowTaskWait.copyListTitle') }}</span>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="handleQuery"></right-toolbar>
          </template>
        </action-bar>
      </template>

      <task-card-list
        v-if="isMobile"
        v-loading="loading"
        :items="taskCardItems"
        :action-label="t('workflowTaskWait.view')"
        @handle="(item) => handleView(item.raw)"
        @select="(item) => handleView(item.raw)"
      />
      <el-table v-else v-loading="loading" border :data="taskList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column align="center" type="index" :label="t('workflowTaskWait.index')" width="60"></el-table-column>
        <el-table-column :show-overflow-tooltip="true" prop="businessCode" :label="t('workflowWorkbench.processNo')" min-width="140" />
        <el-table-column :show-overflow-tooltip="true" prop="businessTitle" :label="t('workflowWorkbench.subject')" min-width="220">
          <template #default="scope">{{ scope.row.businessTitle || scope.row.flowName }}</template>
        </el-table-column>
        <el-table-column align="center" :label="t('workflowWorkbench.category')" min-width="110">
          <template #default="scope">{{ resolveCategory(scope.row) }}</template>
        </el-table-column>
        <el-table-column align="center" prop="createTime" :label="t('workflowWorkbench.applyDate')" width="170" />
        <el-table-column align="center" :label="t('workflowWorkbench.status')" width="110">
          <template #default="scope">
            <el-tag :type="statusTag(scope.row.flowStatus)">{{ statusText(scope.row.flowStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowTaskWait.actions')" align="center" width="220">
          <template #default="scope">
            <el-button link type="primary" @click="handleView(scope.row)">{{ t('workflowTaskWait.view') }}</el-button>
            <el-button link type="primary" @click="openRoute(scope.row.instanceId)">{{ t('flowRoute.open') }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <pagination
        v-show="total > 0"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        :total="total"
        @pagination="handleQuery"
      />
    </el-card>
    <flow-route-dialog ref="routeDialogRef" />
  </page-container>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { pageByTaskCopy } from '@/api/workflow/task';
import { TaskQuery } from '@/api/workflow/task/types';
import type { TaskCardItem } from '@/components/Process/TaskCardList.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import workflowCommon from '@/api/workflow/workflowCommon';
import { RouterJumpVo } from '@/api/workflow/workflowCommon/types';
import FlowRouteDialog from '@/components/Process/FlowRouteDialog.vue';
import { flowOptionLabel, resolveCategory, rpmFlowOptions, statusTag, statusText as toStatusText } from '@/utils/flowWorkbench';

const routeDialogRef = ref<InstanceType<typeof FlowRouteDialog>>();
const statusText = (status: string) => toStatusText(status, t);
const searchPanelRef = ref<{ resetFields: () => void }>();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { wf_business_status } = toRefs<any>(proxy?.useDict('wf_business_status') ?? { wf_business_status: [] });

const loading = ref(true);
const ids = ref<Array<any>>([]);
const single = ref(true);
const multiple = ref(true);
const showSearch = ref(true);
const { isMobile } = useMobileListView();
const total = ref(0);
const taskList = ref([]);
const taskCardItems = computed<TaskCardItem[]>(() =>
  (taskList.value || []).map((row: any) => ({
    key: row.id,
    title: row.businessTitle || row.flowName || row.nodeName || '-',
    applicant: row.createByName,
    time: row.createTime,
    flowName: row.flowName,
    nodeName: row.nodeName,
    urgent: false,
    raw: row
  }))
);
const queryParams = ref<TaskQuery>({
  pageNum: 1,
  pageSize: 10,
  businessTitle: undefined,
  flowCode: undefined,
  rpmOnly: true
});

const handleQuery = () => {
  getTaskCopyList();
};

const resetQuery = () => {
  searchPanelRef.value?.resetFields();
  queryParams.value.pageNum = 1;
  queryParams.value.pageSize = 10;
  handleQuery();
};

const handleSelectionChange = (selection: any) => {
  ids.value = selection.map((item: any) => item.id);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const getTaskCopyList = () => {
  loading.value = true;
  pageByTaskCopy(queryParams.value)
    .then((resp) => {
      taskList.value = resp.rows;
      total.value = resp.total;
    })
    .catch(() => {
      taskList.value = [];
      total.value = 0;
    })
    .finally(() => {
      loading.value = false;
    });
};

const openRoute = (instanceId?: string | number) => {
  if (instanceId == null) {
    proxy?.$modal.msgError(t('flowRoute.missingInstance'));
    return;
  }
  routeDialogRef.value?.open(instanceId);
};

const handleView = (row) => {
  const routerJumpVo = reactive<RouterJumpVo>({
    businessId: row.businessId,
    taskId: row.id,
    type: 'view',
    formCustom: row.formCustom,
    formPath: row.formPath,
    flowCode: row.flowCode
  });
  workflowCommon.routerJump(routerJumpVo, proxy);
};

onMounted(() => {
  getTaskCopyList();
});
</script>
