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
        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5" v-if="tab === 'waiting'">
            <el-button type="primary" plain icon="Edit" :disabled="multiple" @click="handleUserOpen()">{{
              t('workflowTaskWait.modifyAssignee')
            }}</el-button>
            <el-button type="primary" plain icon="Bell" :disabled="multiple" @click="handleUrgeTaskOpen()">{{
              t('workflowTaskWait.urge')
            }}</el-button>
          </el-col>
          <right-toolbar v-model:show-search="showSearch" @query-table="handleQuery"></right-toolbar>
        </el-row>
      </template>
      <el-tabs v-model="tab" @tab-click="changeTab">
        <el-tab-pane name="waiting" :label="t('workflowTaskWait.tabWaiting')"> </el-tab-pane>
        <el-tab-pane name="finish" :label="t('workflowTaskWait.tabFinished')"> </el-tab-pane>
        <el-table v-if="!isMobile" v-loading="loading" border :data="taskList" @selection-change="handleSelectionChange">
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
          <el-table-column
            :show-overflow-tooltip="true"
            prop="flowName"
            align="center"
            width="120"
            :label="t('workflowTaskWait.flowName')"
          ></el-table-column>
          <el-table-column align="center" prop="flowCode" width="120" :label="t('workflowTaskWait.flowCode')"></el-table-column>
          <el-table-column align="center" prop="categoryName" :label="t('workflowTaskWait.categoryName')"></el-table-column>
          <el-table-column align="center" prop="version" :label="t('workflowTaskWait.version')" width="90">
            <template #default="scope"> v{{ scope.row.version }}.0</template>
          </el-table-column>
          <el-table-column align="center" prop="nodeName" :show-overflow-tooltip="true" :label="t('workflowTaskWait.taskName')"></el-table-column>
          <el-table-column
            align="center"
            prop="createByName"
            :show-overflow-tooltip="true"
            :label="t('workflowTaskWait.applicant')"
          ></el-table-column>
          <el-table-column align="center" :label="t('workflowTaskWait.assignee')">
            <template #default="scope">
              <template v-if="tab === 'waiting'">
                <template v-if="scope.row.assigneeNames">
                  <el-tag v-for="(name, index) in scope.row.assigneeNames.split(',')" :key="index" type="success">
                    {{ name }}
                  </el-tag>
                </template>
                <template v-else>
                  <el-tag type="success">{{ t('workflowTaskWait.assigneeNone') }}</el-tag>
                </template>
              </template>
              <template v-else>
                <el-tag type="success"> {{ scope.row.approveName }}</el-tag>
              </template>
            </template>
          </el-table-column>
          <el-table-column align="center" :label="t('workflowTaskWait.flowStatus')" prop="flowStatus" min-width="70">
            <template #default="scope">
              <dict-tag :options="wf_business_status" :value="scope.row.flowStatus"></dict-tag>
            </template>
          </el-table-column>
          <el-table-column v-if="tab === 'finish'" align="center" :label="t('workflowTaskWait.flowTaskStatus')" prop="flowTaskStatus" min-width="70">
            <template #default="scope">
              <dict-tag :options="wf_task_status" :value="scope.row.flowTaskStatus"></dict-tag>
            </template>
          </el-table-column>
          <el-table-column align="center" prop="createTime" :label="t('workflowTaskWait.createTime')" width="160"></el-table-column>
          <el-table-column :label="t('workflowTaskWait.actions')" align="center" :width="tab === 'finish' ? '88' : '188'">
            <template #default="scope">
              <el-row :gutter="10" class="mb8">
                <el-col :span="1.5" v-if="tab === 'waiting' || tab === 'finish'">
                  <el-button type="primary" size="small" icon="View" @click="handleView(scope.row)">{{ t('workflowTaskWait.view') }}</el-button>
                </el-col>
                <el-col :span="1.5" v-if="tab === 'waiting'">
                  <el-button type="primary" size="small" icon="Setting" @click="handleMeddle(scope.row)">{{
                    t('workflowTaskWait.processMeddle')
                  }}</el-button>
                </el-col>
              </el-row>
            </template>
          </el-table-column>
        </el-table>
        <div v-else v-loading="loading" class="mobile-card-list">
          <MobileDataCard
            v-for="row in taskList"
            :key="row.id"
            :title="row.businessTitle || row.flowName || row.nodeName || '-'"
            :subtitle="row.createTime"
            :fields="[
              { label: t('workflowTaskWait.flowName'), value: row.flowName },
              { label: t('workflowTaskWait.taskName'), value: row.nodeName },
              { label: t('workflowTaskWait.applicant'), value: row.createByName }
            ]"
          >
            <template #actions>
              <el-button type="primary" size="small" icon="View" @click="handleView(row)">{{ t('workflowTaskWait.view') }}</el-button>
              <el-button v-if="tab === 'waiting'" type="primary" size="small" icon="Setting" @click="handleMeddle(row)">{{
                t('workflowTaskWait.processMeddle')
              }}</el-button>
            </template>
          </MobileDataCard>
          <el-empty v-if="!loading && !taskList.length" :description="t('common.empty')" />
        </div>
        <pagination
          v-show="total > 0"
          v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize"
          :total="total"
          @pagination="handleQuery"
        />
      </el-tabs>
    </el-card>
    <UserSelect ref="userSelectRef" :multiple="userMultiple" @confirm-call-back="submitCallback"></UserSelect>
    <processMeddle ref="processMeddleRef" @submitCallback="getWaitingList"></processMeddle>
    <UserSelect ref="applyUserSelectRef" :multiple="true" :data="selectUserIds" @confirm-call-back="userSelectCallBack"></UserSelect>
    <messageType ref="messageTypeRef" @submitCallback="handleUserTask"></messageType>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { TabsPaneContext } from 'element-plus';
import { pageByAllTaskWait, pageByAllTaskFinish, updateAssignee, urgeTask } from '@/api/workflow/task';
import UserSelect from '@/components/UserSelect';
import { TaskQuery } from '@/api/workflow/task/types';
import workflowCommon from '@/api/workflow/workflowCommon';
import { RouterJumpVo } from '@/api/workflow/workflowCommon/types';
import processMeddle from '@/components/Process/processMeddle';
import messageType from '@/components/Process/MessageType';
import { UserVO } from '@/api/system/user/types';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const userSelectRef = ref<InstanceType<typeof UserSelect>>();
const processMeddleRef = ref<InstanceType<typeof processMeddle>>();
const applyUserSelectRef = ref<InstanceType<typeof UserSelect>>();
const messageTypeRef = ref<InstanceType<typeof messageType>>();
const queryFormRef = ref<ElFormInstance>();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { wf_business_status } = toRefs<any>(proxy?.useDict('wf_business_status') ?? { wf_business_status: [] });
const { wf_task_status } = toRefs<any>(proxy?.useDict('wf_task_status') ?? { wf_task_status: [] });

const loading = ref(true);
const ids = ref<Array<any>>([]);
const single = ref(true);
const multiple = ref(true);
const userMultiple = ref(false);
const showSearch = ref(true);
const { isMobile } = useMobileListView();
const total = ref(0);
const taskList = ref([]);
const buttonType = ref('');
const selectUserIds = ref<Array<number | string>>([]);
const userSelectCount = ref(0);
const queryParams = ref<TaskQuery>({
  pageNum: 1,
  pageSize: 10,
  nodeName: undefined,
  flowName: undefined,
  flowCode: undefined,
  createByIds: []
});
const tab = ref('waiting');

const handleQuery = () => {
  if ('waiting' === tab.value) {
    getWaitingList();
  } else {
    getFinishList();
  }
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

const changeTab = async (data: TabsPaneContext) => {
  taskList.value = [];
  queryParams.value.pageNum = 1;
  if ('waiting' === data.paneName) {
    getWaitingList();
  } else {
    getFinishList();
  }
};

const getWaitingList = () => {
  loading.value = true;
  pageByAllTaskWait(queryParams.value)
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

const getFinishList = () => {
  loading.value = true;
  pageByAllTaskFinish(queryParams.value)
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

const handleUrgeTaskOpen = () => {
  messageTypeRef.value.open();
};

const handleUserOpen = () => {
  userSelectRef.value.open();
};

const handleUserTask = async (data) => {
  await proxy?.$modal.confirm(t('workflowTaskWait.confirmSubmit'));
  data.taskIdList = ids.value;
  await urgeTask(data);
  messageTypeRef.value.close();
  proxy?.$modal.msgSuccess(t('workflowTaskWait.operationSuccess'));
  handleQuery();
};

const submitCallback = async (data) => {
  if (data && data.length > 0) {
    await proxy?.$modal.confirm(t('workflowTaskWait.confirmSubmit'));
    loading.value = true;
    await updateAssignee(ids.value, data[0].userId);
    handleQuery();
    proxy?.$modal.msgSuccess(t('workflowTaskWait.operationSuccess'));
  } else {
    proxy?.$modal.msgWarning(t('workflowTaskWait.selectUserRequired'));
  }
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

const handleMeddle = (row) => {
  processMeddleRef.value.open(row.id);
};

const openUserSelect = () => {
  applyUserSelectRef.value.open();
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

onMounted(() => {
  getWaitingList();
});
</script>
