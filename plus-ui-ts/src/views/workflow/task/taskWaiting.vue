<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate?.searchAnimate?.enter" :leave-active-class="proxy?.animate?.searchAnimate?.leave">
      <div v-show="showSearch" class="mb-[10px]">
        <el-card shadow="hover">
          <el-form v-show="showSearch" ref="queryFormRef" :model="queryParams" :inline="true">
            <el-form-item>
              <el-badge :value="userSelectCount" :max="10" class="item">
                <el-button type="primary" @click="openUserSelect">{{ t('workflowTaskWait.selectApplicant') }}</el-button>
              </el-badge>
            </el-form-item>
            <el-form-item :label="t('workflowTaskWait.taskName')" prop="nodeName">
              <el-input v-model="queryParams.nodeName" :placeholder="t('workflowTaskWait.taskNamePh')" @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item :label="t('workflowTaskWait.flowName')" label-width="100" prop="flowName">
              <el-input v-model="queryParams.flowName" :placeholder="t('workflowTaskWait.flowNamePh')" @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item :label="t('workflowTaskWait.flowCode')" label-width="100" prop="flowCode">
              <el-input v-model="queryParams.flowCode" :placeholder="t('workflowTaskWait.flowCodePh')" @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item v-if="canViewAllTasks" :label="t('workflowTaskWait.scopeLabel')" label-width="110">
              <el-radio-group v-model="taskScope" @change="handleQuery">
                <el-radio-button label="mine">{{ t('workflowTaskWait.scopeMine') }}</el-radio-button>
                <el-radio-button label="all">{{ t('workflowTaskWait.scopeAll') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Search" @click="handleQuery">{{ t('workflowTaskWait.search') }}</el-button>
              <el-button icon="Refresh" @click="resetQuery">{{ t('workflowTaskWait.reset') }}</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </div>
    </transition>
    <el-card shadow="hover">
      <template #header>
        <action-bar>
          <el-radio-group v-if="!isMobile" v-model="viewMode" size="small">
            <el-radio-button label="table">{{ t('common.table') }}</el-radio-button>
            <el-radio-button label="card">{{ t('common.card') }}</el-radio-button>
          </el-radio-group>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="handleQuery"></right-toolbar>
          </template>
        </action-bar>
      </template>
      <el-alert v-if="isRpmApprovalFlow" class="mb-3" type="info" show-icon :closable="false" :title="t('workflowTaskWait.rpmApprovalFlowHint')">
        <div class="text-sm mt-1">
          <el-link v-hasPermi="['rpm:approval:list']" type="primary" :underline="false" @click="goApprovalManage">
            {{ t('workflowTaskWait.goApprovalManage') }}
          </el-link>
        </div>
      </el-alert>
      <el-alert
        class="mb-3"
        type="warning"
        show-icon
        :closable="false"
        :title="canViewAllTasks ? t('workflowTaskWait.scopeHintWithMonitor') : t('workflowTaskWait.scopeHintMineOnly')"
      />

      <task-card-list
        v-if="effectiveViewMode === 'card'"
        v-loading="loading"
        :items="taskCardItems"
        @handle="(item) => handleOpen(item.raw)"
        @select="(item) => handleOpen(item.raw)"
      />

      <el-table v-else v-loading="loading" border stripe :data="taskList" @selection-change="handleSelectionChange">
        <template #empty>
          <empty-state :description="t('workflowTaskWait.assigneeNone')" />
        </template>
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column align="center" type="index" :label="t('workflowTaskWait.index')" width="60"></el-table-column>
        <el-table-column
          :show-overflow-tooltip="true"
          prop="businessCode"
          align="center"
          :label="t('workflowTaskWait.businessCode')"
        ></el-table-column>
        <el-table-column
          :show-overflow-tooltip="true"
          prop="businessTitle"
          align="center"
          :label="t('workflowTaskWait.businessTitle')"
        ></el-table-column>
        <el-table-column :show-overflow-tooltip="true" prop="flowName" align="center" :label="t('workflowTaskWait.flowName')"></el-table-column>
        <el-table-column align="center" prop="flowCode" :label="t('workflowTaskWait.flowCode')"></el-table-column>
        <el-table-column align="center" prop="categoryName" :label="t('workflowTaskWait.categoryName')"></el-table-column>
        <el-table-column align="center" prop="nodeName" :label="t('workflowTaskWait.taskName')"></el-table-column>
        <el-table-column align="center" prop="createByName" :label="t('workflowTaskWait.applicant')"></el-table-column>
        <el-table-column align="center" :label="t('workflowTaskWait.assignee')">
          <template #default="scope">
            <template v-if="scope.row.assigneeNames">
              <el-tag v-for="(name, index) in scope.row.assigneeNames.split(',')" :key="index" type="success">
                {{ name }}
              </el-tag>
            </template>
            <template v-else>
              <el-tag type="success">{{ t('workflowTaskWait.assigneeNone') }}</el-tag>
            </template>
          </template>
        </el-table-column>
        <el-table-column align="center" :label="t('workflowTaskWait.flowStatus')" prop="flowStatusName" min-width="70">
          <template #default="scope">
            <dict-tag :options="wf_business_status" :value="scope.row.flowStatus"></dict-tag>
          </template>
        </el-table-column>
        <el-table-column align="center" prop="createTime" :label="t('workflowTaskWait.createTime')" width="160"></el-table-column>
        <el-table-column :label="t('workflowTaskWait.actions')" align="center" width="200">
          <template #default="scope">
            <el-button type="primary" size="small" icon="Edit" v-ripple @click="handleOpen(scope.row)">{{ t('workflowTaskWait.handle') }}</el-button>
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
    <UserSelect ref="userSelectRef" :multiple="true" :data="selectUserIds" @confirm-call-back="userSelectCallBack"></UserSelect>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { useRouter } from 'vue-router';
import { pageByTaskWait, pageByAllTaskWait } from '@/api/workflow/task';
import { TaskQuery, FlowTaskVO } from '@/api/workflow/task/types';
import workflowCommon from '@/api/workflow/workflowCommon';
import { RouterJumpVo } from '@/api/workflow/workflowCommon/types';
import UserSelect from '@/components/UserSelect';
import { UserVO } from '@/api/system/user/types';
import { useUserStore } from '@/store/modules/user';
import type { TaskCardItem } from '@/components/Process/TaskCardList.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { wf_business_status } = toRefs<any>(proxy?.useDict('wf_business_status') ?? { wf_business_status: [] });
const route = useRoute();
const router = useRouter();
const RPM_PROJECT_APPROVAL_FLOW_CODE = 'rpm_project_approval';

const userSelectRef = ref<InstanceType<typeof UserSelect>>();
const queryFormRef = ref<ElFormInstance>();
const loading = ref(true);
const ids = ref<Array<any>>([]);
const single = ref(true);
const multiple = ref(true);
const { isMobile, showSearch } = useMobileListView();
const total = ref(0);
const taskList = ref<FlowTaskVO[]>([]);
const selectUserIds = ref<Array<number | string>>([]);
const userSelectCount = ref(0);
const taskScope = ref<'mine' | 'all'>('mine');
const viewMode = ref<'table' | 'card'>('card');
const effectiveViewMode = computed(() => (isMobile.value ? 'card' : viewMode.value));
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
const canViewAllTasks = computed(() => {
  return (useUserStore().permissions || []).includes('workflow:task:monitor');
});
const isRpmApprovalFlow = computed(() => (queryParams.value.flowCode || '').trim() === RPM_PROJECT_APPROVAL_FLOW_CODE);

const goApprovalManage = () => {
  router.push({ path: '/rpm/approval/manage' });
};
const queryParams = ref<TaskQuery>({
  pageNum: 1,
  pageSize: 10,
  nodeName: undefined,
  flowName: undefined,
  flowCode: undefined,
  createByIds: []
});

onMounted(() => {
  const flowCode = route.query?.flowCode;
  if (typeof flowCode === 'string' && flowCode.trim()) {
    queryParams.value.flowCode = flowCode.trim();
  }
  getWaitingList();
});

const handleQuery = () => {
  getWaitingList();
};

const resetQuery = () => {
  queryFormRef.value?.resetFields();
  queryParams.value.pageNum = 1;
  queryParams.value.pageSize = 10;
  queryParams.value.createByIds = [];
  userSelectCount.value = 0;
  selectUserIds.value = [];
  handleQuery();
};

const handleSelectionChange = (selection: any) => {
  ids.value = selection.map((item: any) => item.id);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const getWaitingList = () => {
  loading.value = true;
  const requestFn = taskScope.value === 'all' ? pageByAllTaskWait : pageByTaskWait;
  requestFn(queryParams.value)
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

const handleOpen = async (row: FlowTaskVO) => {
  const routerJumpVo = reactive<RouterJumpVo>({
    businessId: row.businessId,
    taskId: row.id,
    type: 'approval',
    formCustom: row.formCustom,
    formPath: row.formPath,
    flowCode: row.flowCode
  });
  workflowCommon.routerJump(routerJumpVo, proxy);
};

const openUserSelect = () => {
  userSelectRef.value.open();
};

const userSelectCallBack = (data: UserVO[]) => {
  userSelectCount.value = 0;
  selectUserIds.value = [];
  queryParams.value.createByIds = [];

  if (data && data.length > 0) {
    userSelectCount.value = data.length;
    selectUserIds.value = data.map((item) => item.userId);
    queryParams.value.createByIds = selectUserIds.value;
  }
};
</script>
