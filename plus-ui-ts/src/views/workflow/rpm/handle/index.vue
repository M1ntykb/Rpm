<template>
  <div class="p-2">
    <el-card shadow="never">
      <approvalButton
        @submitForm="() => {}"
        @approvalVerifyOpen="approvalVerifyOpen"
        @handleApprovalRecord="handleApprovalRecord"
        :button-loading="buttonLoading"
        :id="workflowBizId"
        :status="approvalUiStatus"
        :page-type="pageTypeStr"
        :mode="false"
      />
    </el-card>
    <el-card shadow="never" class="mt-2 rpm-flow-card" v-loading="pageLoading">
      <el-empty v-if="loadError" :description="loadError" />
      <template v-else-if="projectDetail">
        <el-descriptions :title="cardTitle" :column="2" border>
          <el-descriptions-item label="流程编码">{{ resolvedFlowCode || '—' }}</el-descriptions-item>
          <el-descriptions-item label="业务主键">{{ workflowBizId || '—' }}</el-descriptions-item>
          <template v-if="statusRequestSummary">
            <el-descriptions-item label="状态变更（自）">
              <dict-tag :options="rpm_project_status" :value="statusRequestSummary.fromProjectStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="状态变更（至）">
              <dict-tag :options="rpm_project_status" :value="statusRequestSummary.toProjectStatus" />
            </el-descriptions-item>
            <el-descriptions-item label="申请理由" :span="2">{{ statusRequestSummary.applyReason || '—' }}</el-descriptions-item>
          </template>
          <template v-if="changeRequestSummary">
            <el-descriptions-item label="变更标题" :span="2">{{ changeRequestSummary.changeTitle || '—' }}</el-descriptions-item>
            <el-descriptions-item label="变更说明" :span="2">{{ changeRequestSummary.changeContent || '—' }}</el-descriptions-item>
          </template>
          <el-descriptions-item label="项目编号">{{ projectDetail.projectNo || '—' }}</el-descriptions-item>
          <el-descriptions-item label="项目名称">{{ projectDetail.projectName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="申报阶段">
            <dict-tag :options="rpm_apply_status" :value="projectDetail.applyStatus" />
          </el-descriptions-item>
          <el-descriptions-item label="生命周期">
            <dict-tag :options="rpm_project_status" :value="projectDetail.projectStatus" />
          </el-descriptions-item>
          <el-descriptions-item label="负责人">{{ projectDetail.leaderNickName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="承担部门">{{ projectDetail.undertakingDeptName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="总经费(元)">{{ projectDetail.totalBudgetAmount ?? '—' }}</el-descriptions-item>
          <el-descriptions-item label="申请经费(元)">{{ projectDetail.appliedBudgetAmount ?? '—' }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-card>
    <submitVerify ref="submitVerifyRef" :task-variables="taskVariables" @submit-callback="submitCallback" />
    <approvalRecord ref="approvalRecordRef" />
  </div>
</template>

<script setup lang="ts" name="RpmWorkflowHandle">
import { useRoute } from 'vue-router';
import { getProject } from '@/api/rpm/project';
import type { ProjectVO } from '@/api/rpm/project/types';
import { getProjectChangeRequest } from '@/api/rpm/project/changeRequest';
import type { ProjectChangeRequestVO } from '@/api/rpm/project/changeRequest';
import { getStatusRequest } from '@/api/rpm/project/statusRequest';
import type { StatusRequestVO } from '@/api/rpm/project/statusRequest';
import { getTask } from '@/api/workflow/task';
import SubmitVerify from '@/components/Process/submitVerify.vue';
import ApprovalRecord from '@/components/Process/approvalRecord.vue';
import ApprovalButton from '@/components/Process/approvalButton.vue';

const FLOW_PROJECT_APPROVAL = 'rpm_project_approval';
const FLOW_STATUS_REQUEST = 'rpm_project_status_request';
const FLOW_PROJECT_CHANGE = 'rpm_project_change';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();
const { rpm_apply_status, rpm_project_status } = toRefs<any>(proxy?.useDict('rpm_apply_status', 'rpm_project_status'));

const buttonLoading = ref(false);
const pageLoading = ref(true);
const loadError = ref('');
const workflowBizId = ref('');
const resolvedFlowCode = ref('');
const pageTypeStr = ref('');
const projectDetail = ref<ProjectVO | null>(null);
const statusRequestSummary = ref<StatusRequestVO | null>(null);
const changeRequestSummary = ref<ProjectChangeRequestVO | null>(null);
const taskVariables = ref<Record<string, unknown>>({});

const submitVerifyRef = ref<InstanceType<typeof SubmitVerify>>();
const approvalRecordRef = ref<InstanceType<typeof ApprovalRecord>>();

/** 与 approvalButton 约定：待办审批显示「审批」；查看显示「流程进度」 */
const approvalUiStatus = computed(() => {
  if (pageTypeStr.value === 'approval') {
    return 'waiting';
  }
  if (pageTypeStr.value === 'view' || pageTypeStr.value === 'update') {
    return 'finish';
  }
  return '';
});

const cardTitle = computed(() => {
  if (resolvedFlowCode.value === FLOW_PROJECT_APPROVAL) {
    return '立项审批 · 项目概要';
  }
  if (resolvedFlowCode.value === FLOW_STATUS_REQUEST) {
    return '项目状态变更申请';
  }
  if (resolvedFlowCode.value === FLOW_PROJECT_CHANGE) {
    return '项目变更申请';
  }
  return '科研流程办理';
});

const resolveFlowCode = async (taskId: string | undefined, qFlow: string | undefined): Promise<string> => {
  if (qFlow) {
    return String(qFlow);
  }
  if (taskId) {
    try {
      const res = await getTask(String(taskId));
      return (res.data as { flowCode?: string })?.flowCode || '';
    } catch {
      return '';
    }
  }
  return '';
};

const loadPage = async () => {
  pageLoading.value = true;
  loadError.value = '';
  projectDetail.value = null;
  statusRequestSummary.value = null;
  changeRequestSummary.value = null;

  const q = proxy.$route.query as Record<string, string>;
  pageTypeStr.value = q.type || '';
  workflowBizId.value = q.id != null && q.id !== '' ? String(q.id) : '';

  if (!workflowBizId.value) {
    loadError.value = '缺少业务主键参数 id';
    pageLoading.value = false;
    return;
  }

  const fc = await resolveFlowCode(q.taskId, q.flowCode);
  resolvedFlowCode.value = fc;

  if (!fc) {
    loadError.value = '无法解析流程编码（请从待办进入或确保 URL 含 flowCode）';
    pageLoading.value = false;
    return;
  }

  try {
    if (fc === FLOW_PROJECT_APPROVAL) {
      const res = await getProject(workflowBizId.value);
      projectDetail.value = res.data;
    } else if (fc === FLOW_STATUS_REQUEST) {
      const sr = await getStatusRequest(workflowBizId.value);
      statusRequestSummary.value = sr.data;
      const pid = sr.data?.projectId;
      if (!pid) {
        loadError.value = '状态变更申请缺少 projectId';
      } else {
        const pr = await getProject(pid);
        projectDetail.value = pr.data;
      }
    } else if (fc === FLOW_PROJECT_CHANGE) {
      const cr = await getProjectChangeRequest(workflowBizId.value);
      changeRequestSummary.value = cr.data;
      const pid = cr.data?.projectId;
      if (!pid) {
        loadError.value = '变更申请缺少 projectId';
      } else {
        const pr = await getProject(pid);
        projectDetail.value = pr.data;
      }
    } else {
      loadError.value = `暂不支持的流程类型：${fc}，请在流程设计器中为节点配置专用表单路径`;
    }
  } catch (e: unknown) {
    loadError.value = (e as Error)?.message || '加载业务数据失败';
  } finally {
    pageLoading.value = false;
  }
};

const handleApprovalRecord = () => {
  approvalRecordRef.value?.init(workflowBizId.value);
};

const approvalVerifyOpen = () => {
  const taskId = (proxy.$route.query.taskId as string) || '';
  if (!taskId) {
    proxy?.$modal.msgError('缺少任务 taskId，无法打开审批');
    return;
  }
  submitVerifyRef.value?.openDialog(taskId);
};

const submitCallback = async () => {
  await proxy?.$tab.closePage(proxy.$route);
  proxy?.$router.go(-1);
};

watch(
  () => [route.query.id, route.query.taskId, route.query.type, route.query.flowCode].join('|'),
  () => {
    void loadPage();
  },
  { immediate: true }
);
</script>

<style scoped>
.rpm-flow-card {
  max-height: 78vh;
  overflow-y: auto;
}
</style>
