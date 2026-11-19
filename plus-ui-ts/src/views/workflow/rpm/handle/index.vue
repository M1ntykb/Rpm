<template>
  <div class="page-container rpm-workflow-handle">
    <div class="handle-header">
      <div class="handle-header__text">
        <h2 class="handle-header__title">{{ t('rpmWorkflowHandle.pageTitle') }}</h2>
        <p class="handle-header__subtitle">{{ pageSubtitle }}</p>
      </div>
      <approvalButton
        align="end"
        @submitForm="() => {}"
        @approvalVerifyOpen="approvalVerifyOpen"
        @handleApprovalRecord="handleApprovalRecord"
        :button-loading="buttonLoading"
        :id="workflowBizId"
        :status="approvalUiStatus"
        :page-type="pageTypeStr"
        :mode="false"
      >
        <el-button v-if="routeInstanceId" @click="openRoute">{{ t('flowRoute.open') }}</el-button>
      </approvalButton>
    </div>
    <el-card shadow="never" class="rpm-flow-card" v-loading="pageLoading">
      <el-alert v-if="taskBanner" class="mb-3" type="info" show-icon :closable="false" :title="taskBanner.title">
        <template #default>
          <span class="task-banner-desc">{{ taskBanner.desc }}</span>
        </template>
      </el-alert>
      <el-empty v-if="loadError" :description="loadError" />
      <template v-else-if="projectDetail">
        <el-descriptions :title="cardTitle" :column="descColumns" border>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.flowCode')">{{ resolvedFlowCode || dash }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.businessId')">{{ workflowBizId || dash }}</el-descriptions-item>
          <template v-if="statusRequestSummary">
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.statusFrom')">
              <dict-tag :options="rpm_project_status" :value="statusRequestSummary.fromProjectStatus" />
            </el-descriptions-item>
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.statusTo')">
              <dict-tag :options="rpm_project_status" :value="statusRequestSummary.toProjectStatus" />
            </el-descriptions-item>
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.applyReason')" :span="2">{{
              statusRequestSummary.applyReason || dash
            }}</el-descriptions-item>
          </template>
          <template v-if="changeRequestSummary">
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.changeTitle')" :span="2">{{
              changeRequestSummary.changeTitle || dash
            }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.changeContent')" :span="2">{{
              changeRequestSummary.changeContent || dash
            }}</el-descriptions-item>
          </template>
          <template v-if="closureRequestSummary">
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.closureReason')" :span="2">{{
              closureRequestSummary.applyReason || dash
            }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.closureRequestStatus')">{{
              closureRequestSummary.requestStatus || dash
            }}</el-descriptions-item>
          </template>
          <template v-if="upgradeRequestSummary">
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.fromCategory')">{{
              upgradeRequestSummary.fromCategory || dash
            }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.toCategory')">{{
              upgradeRequestSummary.toCategory || dash
            }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.upgradeReason')" :span="2">{{
              upgradeRequestSummary.upgradeReason || dash
            }}</el-descriptions-item>
          </template>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.projectNo')">{{ projectDetail.projectNo || dash }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.projectName')">{{ projectDetail.projectName || dash }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.applyStatus')">
            <dict-tag :options="rpm_apply_status" :value="projectDetail.applyStatus" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.lifecycle')">
            <dict-tag :options="rpm_project_status" :value="projectDetail.projectStatus" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.leader')">{{ projectDetail.leaderNickName || dash }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.undertakingDept')">{{
            projectDetail.undertakingDeptName || dash
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.totalBudgetYuan')">{{
            projectDetail.totalBudgetAmount ?? dash
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.appliedBudgetYuan')">{{
            projectDetail.appliedBudgetAmount ?? dash
          }}</el-descriptions-item>
        </el-descriptions>

        <template
          v-if="
            (resolvedFlowCode === FLOW_PROJECT_APPROVAL || resolvedFlowCode === FLOW_PRE_APPLY || resolvedFlowCode === FLOW_UPGRADE) &&
            showProjectExtraCollapse
          "
        >
          <el-divider content-position="left">{{ t('rpmWorkflowHandle.sections.projectExtra') }}</el-divider>
          <el-collapse>
            <el-collapse-item :title="t('rpmWorkflowHandle.sections.projectExtraCollapse')" name="projExtra">
              <el-descriptions :column="1" border size="small">
                <el-descriptions-item :label="t('rpmWorkflowHandle.formLabels.researchSummary')">{{
                  projectDetail.researchSummary || dash
                }}</el-descriptions-item>
                <el-descriptions-item :label="t('rpmWorkflowHandle.formLabels.backgroundNecessity')">{{
                  projectDetail.backgroundNecessity || dash
                }}</el-descriptions-item>
                <el-descriptions-item :label="t('rpmWorkflowHandle.formLabels.expectedTarget')">{{
                  projectDetail.expectedTarget || dash
                }}</el-descriptions-item>
              </el-descriptions>
            </el-collapse-item>
          </el-collapse>
        </template>

        <template v-if="statusRequestAttachments.length > 0">
          <el-divider content-position="left">{{ t('rpmWorkflowHandle.sections.statusAttachments') }}</el-divider>
          <div class="oss-link-row">
            <span v-for="f in statusRequestAttachments" :key="String(f.ossId)" class="oss-link-item mr-3 mb-1">
              <el-link type="primary" @click="proxy?.$download.oss(f.ossId)">
                {{ f.originalName || f.fileName || f.ossId }}
              </el-link>
              <el-button v-if="canPreviewAttachment(f)" type="primary" link class="ml-1" @click="handleAttachmentPreview(f.ossId)">
                {{ t('upload.preview') }}
              </el-button>
            </span>
          </div>
        </template>

        <template v-if="changeSnapshotBefore || changeSnapshotAfter">
          <el-divider content-position="left">{{ t('rpmWorkflowHandle.sections.changeSnapshots') }}</el-divider>
          <el-alert
            v-if="changeDiffRows.length"
            class="mb-2"
            type="success"
            :closable="false"
            show-icon
            :title="t('rpmWorkflowHandle.sections.changeDiffTitle')"
          />
          <el-table v-if="changeDiffRows.length" :data="changeDiffRows" border size="small" class="mb-2">
            <el-table-column :label="t('rpmWorkflowHandle.labels.diffField')" prop="field" :min-width="isMobile ? 100 : 220" show-overflow-tooltip />
            <el-table-column
              :label="t('rpmWorkflowHandle.labels.diffBefore')"
              prop="before"
              :min-width="isMobile ? 100 : 220"
              show-overflow-tooltip
            />
            <el-table-column :label="t('rpmWorkflowHandle.labels.diffAfter')" prop="after" :min-width="isMobile ? 100 : 220" show-overflow-tooltip />
          </el-table>
          <el-collapse>
            <el-collapse-item v-if="changeSnapshotBefore" :title="t('rpmWorkflowHandle.sections.snapshotBefore')" name="before">
              <pre class="snapshot-pre">{{ changeSnapshotBefore }}</pre>
            </el-collapse-item>
            <el-collapse-item v-if="changeSnapshotAfter" :title="t('rpmWorkflowHandle.sections.snapshotAfter')" name="after">
              <pre class="snapshot-pre">{{ changeSnapshotAfter }}</pre>
            </el-collapse-item>
          </el-collapse>
        </template>
      </template>
    </el-card>
    <ProjectCorrectionHistory v-if="isApplicationFlow && projectDetail" :project-id="projectDetail.projectId" :can-locate="false" class="mt-4" />
    <submitVerify
      ref="submitVerifyRef"
      :task-variables="taskVariables"
      :reject-variables="correctionRejectVariables"
      :validate-reject="validateCorrectionReject"
      @submit-callback="submitCallback"
    >
      <template v-if="isApplicationFlow" #reject-content>
        <ProjectCorrectionEditor ref="correctionEditorRef" v-model="correctionItems" />
      </template>
    </submitVerify>
    <approvalRecord ref="approvalRecordRef" />
    <flow-route-dialog ref="routeDialogRef" />
  </div>
</template>

<script setup lang="ts" name="RpmWorkflowHandle">
import { useI18n } from 'vue-i18n';
import { useRoute } from 'vue-router';
import { getProject } from '@/api/rpm/project';
import type { ProjectVO } from '@/api/rpm/project/types';
import { getProjectChangeRequest } from '@/api/rpm/project/changeRequest';
import type { ProjectChangeDiffItemVO, ProjectChangeRequestVO } from '@/api/rpm/project/changeRequest';
import { getStatusRequest } from '@/api/rpm/project/statusRequest';
import type { StatusRequestVO } from '@/api/rpm/project/statusRequest';
import { getClosureRequest } from '@/api/rpm/project/closureRequest';
import type { ClosureRequestVO } from '@/api/rpm/project/closureRequest';
import { getProjectUpgrade } from '@/api/rpm/project/upgrade';
import type { ProjectUpgradeVO } from '@/api/rpm/project/upgrade';
import { listByIds } from '@/api/system/oss';
import type { OssVO } from '@/api/system/oss/types';
import { getTask } from '@/api/workflow/task';
import type { FlowTaskVO } from '@/api/workflow/task/types';
import SubmitVerify from '@/components/Process/submitVerify.vue';
import ProjectCorrectionEditor from '@/components/rpm/ProjectCorrectionEditor.vue';
import ProjectCorrectionHistory from '@/components/rpm/ProjectCorrectionHistory.vue';
import type { ProjectCorrectionItem } from '@/api/rpm/project/correction';
import ApprovalRecord from '@/components/Process/approvalRecord.vue';
import ApprovalButton from '@/components/Process/approvalButton.vue';
import FlowRouteDialog from '@/components/Process/FlowRouteDialog.vue';
import { isPreviewableFileName, isPreviewEnabled, openFilePreview } from '@/utils/filePreview';
import { useAppStore } from '@/store/modules/app';

const FLOW_PROJECT_APPROVAL = 'rpm_project_approval';
const FLOW_STATUS_REQUEST = 'rpm_project_status_request';
const FLOW_PROJECT_CHANGE = 'rpm_project_change';
const FLOW_PRE_APPLY = 'rpm_project_pre_apply';
const FLOW_CLOSURE = 'rpm_project_closure';
const FLOW_UPGRADE = 'rpm_project_upgrade';

/** 业务键是 entityId:flowCode[:version]，详情接口只要实体主键。历史纯数字主键保持不变。 */
const entityIdOf = (businessId: string) => {
  const trimmed = businessId.trim();
  const colon = trimmed.indexOf(':');
  return colon < 0 ? trimmed : trimmed.slice(0, colon);
};

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();
const { t, locale } = useI18n();
const { rpm_apply_status, rpm_project_status } = toRefs<any>(proxy?.useDict('rpm_apply_status', 'rpm_project_status'));
const appStore = useAppStore();
const isMobile = computed(() => appStore.device === 'mobile');
const descColumns = computed(() => (isMobile.value ? 1 : 2));

const dash = computed(() => t('rpmWorkflowHandle.empty'));

const buttonLoading = ref(false);
const pageLoading = ref(true);
const loadError = ref('');
const workflowBizId = ref('');
const resolvedFlowCode = ref('');
const pageTypeStr = ref('');
const projectDetail = ref<ProjectVO | null>(null);
const statusRequestSummary = ref<StatusRequestVO | null>(null);
const changeRequestSummary = ref<ProjectChangeRequestVO | null>(null);
const closureRequestSummary = ref<ClosureRequestVO | null>(null);
const upgradeRequestSummary = ref<ProjectUpgradeVO | null>(null);
const taskVariables = ref<Record<string, unknown>>({});
const correctionItems = ref<ProjectCorrectionItem[]>([]);
const correctionEditorRef = ref<InstanceType<typeof ProjectCorrectionEditor>>();
const isApplicationFlow = computed(() => [FLOW_PROJECT_APPROVAL, FLOW_PRE_APPLY].includes(resolvedFlowCode.value));
const correctionRejectVariables = computed(() => (isApplicationFlow.value ? { rpmCorrectionItems: correctionItems.value } : undefined));
const validateCorrectionReject = () => !isApplicationFlow.value || Boolean(correctionEditorRef.value?.validate());
const taskBanner = ref<{ title: string; desc: string } | null>(null);
const statusRequestAttachments = ref<OssVO[]>([]);

const submitVerifyRef = ref<InstanceType<typeof SubmitVerify>>();
const approvalRecordRef = ref<InstanceType<typeof ApprovalRecord>>();
const routeDialogRef = ref<InstanceType<typeof FlowRouteDialog>>();
const routeInstanceId = ref<string | number | null>(null);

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
  locale.value;
  if (resolvedFlowCode.value === FLOW_PROJECT_APPROVAL) {
    return t('rpmWorkflowHandle.titles.projectApproval');
  }
  if (resolvedFlowCode.value === FLOW_PRE_APPLY) {
    return t('rpmWorkflowHandle.titles.preApply');
  }
  if (resolvedFlowCode.value === FLOW_STATUS_REQUEST) {
    return t('rpmWorkflowHandle.titles.statusRequest');
  }
  if (resolvedFlowCode.value === FLOW_PROJECT_CHANGE) {
    return t('rpmWorkflowHandle.titles.projectChange');
  }
  if (resolvedFlowCode.value === FLOW_CLOSURE) {
    return t('rpmWorkflowHandle.titles.closure');
  }
  if (resolvedFlowCode.value === FLOW_UPGRADE) {
    return t('rpmWorkflowHandle.titles.upgrade');
  }
  return t('rpmWorkflowHandle.titles.generic');
});

const pageSubtitle = computed(() => {
  const flow = cardTitle.value.replace(/ · 项目概要$/, '').replace(/ · summary$/, '');
  const name = projectDetail.value?.projectName;
  return name ? `${flow} · ${name}` : flow;
});

const showProjectExtraCollapse = computed(() => {
  const p = projectDetail.value;
  if (!p) {
    return false;
  }
  return !!(p.researchSummary || p.backgroundNecessity || p.expectedTarget);
});

const changeSnapshotBefore = computed(() =>
  formatMaybeJson(changeRequestSummary.value?.beforeSnapshot || upgradeRequestSummary.value?.beforeSnapshot)
);
const changeSnapshotAfter = computed(() => formatMaybeJson(changeRequestSummary.value?.afterSnapshot || upgradeRequestSummary.value?.afterSnapshot));
const changeDiffRows = computed(() => {
  const serverRows = buildDiffRowsFromServer(changeRequestSummary.value?.snapshotDiffs);
  if (serverRows.length) {
    return serverRows;
  }
  return buildDiffRows(
    changeRequestSummary.value?.beforeSnapshot || upgradeRequestSummary.value?.beforeSnapshot,
    changeRequestSummary.value?.afterSnapshot || upgradeRequestSummary.value?.afterSnapshot
  );
});

function formatMaybeJson(raw?: string): string {
  const txt = raw?.trim();
  if (!txt) {
    return '';
  }
  try {
    return JSON.stringify(JSON.parse(txt), null, 2);
  } catch {
    return txt;
  }
}

function buildDiffRows(beforeRaw?: string, afterRaw?: string): Array<{ field: string; before: string; after: string }> {
  const beforeObj = parseJsonObject(beforeRaw);
  const afterObj = parseJsonObject(afterRaw);
  if (!beforeObj && !afterObj) {
    return [];
  }
  const beforeMap = flattenForDiff(beforeObj || {}, '');
  const afterMap = flattenForDiff(afterObj || {}, '');
  const allKeys = Array.from(new Set([...Object.keys(beforeMap), ...Object.keys(afterMap)])).sort();
  return allKeys
    .filter((k) => (beforeMap[k] ?? '') !== (afterMap[k] ?? ''))
    .map((k) => ({
      field: k,
      before: beforeMap[k] ?? dash.value,
      after: afterMap[k] ?? dash.value
    }));
}

function buildDiffRowsFromServer(items?: ProjectChangeDiffItemVO[]): Array<{ field: string; before: string; after: string }> {
  if (!items?.length) {
    return [];
  }
  return items.map((item) => ({
    field: resolveDiffFieldLabel(item.fieldKey || ''),
    before: item.beforeValue || dash.value,
    after: item.afterValue || dash.value
  }));
}

function resolveDiffFieldLabel(fieldKey: string): string {
  const maybeTranslated = t(`rpmWorkflowHandle.diffFields.${fieldKey}`);
  return maybeTranslated === `rpmWorkflowHandle.diffFields.${fieldKey}` ? fieldKey : maybeTranslated;
}

function parseJsonObject(raw?: string): Record<string, unknown> | null {
  const txt = raw?.trim();
  if (!txt) {
    return null;
  }
  try {
    const parsed = JSON.parse(txt);
    return parsed && typeof parsed === 'object' ? (parsed as Record<string, unknown>) : null;
  } catch {
    return null;
  }
}

function flattenForDiff(input: unknown, prefix: string): Record<string, string> {
  const out: Record<string, string> = {};
  if (input === null || input === undefined) {
    if (prefix) {
      out[prefix] = '';
    }
    return out;
  }
  if (Array.isArray(input)) {
    out[prefix] = JSON.stringify(input);
    return out;
  }
  if (typeof input !== 'object') {
    out[prefix] = String(input);
    return out;
  }
  const obj = input as Record<string, unknown>;
  const keys = Object.keys(obj);
  if (!keys.length && prefix) {
    out[prefix] = '{}';
    return out;
  }
  for (const key of keys) {
    const next = prefix ? `${prefix}.${key}` : key;
    const value = obj[key];
    if (value !== null && typeof value === 'object' && !Array.isArray(value)) {
      Object.assign(out, flattenForDiff(value, next));
    } else if (Array.isArray(value)) {
      out[next] = JSON.stringify(value);
    } else if (value === null || value === undefined) {
      out[next] = '';
    } else {
      out[next] = String(value);
    }
  }
  return out;
}

async function loadTaskBanner(taskId?: string) {
  taskBanner.value = null;
  if (!taskId) {
    return;
  }
  try {
    const res = await getTask(String(taskId));
    const d = res.data as FlowTaskVO;
    if (d.instanceId != null) {
      routeInstanceId.value = d.instanceId;
    }
    const parts = [
      d.businessTitle && `${t('rpmWorkflowHandle.taskBanner.titlePrefix')}${d.businessTitle}`,
      d.businessCode && `${t('rpmWorkflowHandle.taskBanner.codePrefix')}${d.businessCode}`
    ].filter(Boolean) as string[];
    taskBanner.value = {
      title: `${d.flowName || t('rpmWorkflowHandle.taskBanner.flowFallback')} · ${d.nodeName || t('rpmWorkflowHandle.taskBanner.nodeFallback')}`,
      desc: parts.length ? parts.join('\u3000') : t('rpmWorkflowHandle.empty')
    };
  } catch {
    taskBanner.value = null;
  }
}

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
  routeInstanceId.value = null;
  projectDetail.value = null;
  statusRequestSummary.value = null;
  changeRequestSummary.value = null;
  closureRequestSummary.value = null;
  upgradeRequestSummary.value = null;

  const q = proxy.$route.query as Record<string, string>;
  pageTypeStr.value = q.type || '';
  workflowBizId.value = q.id != null && q.id !== '' ? String(q.id) : '';
  statusRequestAttachments.value = [];
  void loadTaskBanner(q.taskId);

  if (!workflowBizId.value) {
    loadError.value = t('rpmWorkflowHandle.errors.missingBusinessId');
    pageLoading.value = false;
    return;
  }

  const fc = await resolveFlowCode(q.taskId, q.flowCode);
  resolvedFlowCode.value = fc;

  if (!fc) {
    loadError.value = t('rpmWorkflowHandle.errors.cannotResolveFlow');
    pageLoading.value = false;
    return;
  }

  const entityId = entityIdOf(workflowBizId.value);

  try {
    if (fc === FLOW_PROJECT_APPROVAL || fc === FLOW_PRE_APPLY) {
      const res = await getProject(entityId);
      projectDetail.value = res.data;
    } else if (fc === FLOW_STATUS_REQUEST) {
      const sr = await getStatusRequest(entityId);
      statusRequestSummary.value = sr.data;
      const idList = sr.data?.attachmentOssIdList || [];
      const ids = idList.length ? idList.join(',') : sr.data?.attachmentOssIds?.replace(/\s+/g, '').trim();
      if (ids) {
        try {
          const att = await listByIds(ids);
          statusRequestAttachments.value = att.data || [];
        } catch {
          statusRequestAttachments.value = [];
        }
      }
      const pid = sr.data?.projectId;
      if (!pid) {
        loadError.value = t('rpmWorkflowHandle.errors.statusRequestNoProject');
      } else {
        const pr = await getProject(pid);
        projectDetail.value = pr.data;
      }
    } else if (fc === FLOW_PROJECT_CHANGE) {
      const cr = await getProjectChangeRequest(entityId);
      changeRequestSummary.value = cr.data;
      const pid = cr.data?.projectId;
      if (!pid) {
        loadError.value = t('rpmWorkflowHandle.errors.changeNoProject');
      } else {
        const pr = await getProject(pid);
        projectDetail.value = pr.data;
      }
    } else if (fc === FLOW_CLOSURE) {
      const cr = await getClosureRequest(entityId);
      closureRequestSummary.value = cr.data;
      const pid = cr.data?.projectId;
      if (!pid) {
        loadError.value = t('rpmWorkflowHandle.errors.closureNoProject');
      } else {
        const pr = await getProject(pid);
        projectDetail.value = pr.data;
      }
    } else if (fc === FLOW_UPGRADE) {
      const ur = await getProjectUpgrade(entityId);
      upgradeRequestSummary.value = ur.data;
      const pid = ur.data?.projectId;
      if (!pid) {
        loadError.value = t('rpmWorkflowHandle.errors.upgradeNoProject');
      } else {
        const pr = await getProject(pid);
        projectDetail.value = pr.data;
      }
    } else {
      loadError.value = t('rpmWorkflowHandle.errors.unsupportedFlow', { code: fc });
    }
    if (routeInstanceId.value == null && projectDetail.value?.flowInstanceId) {
      routeInstanceId.value = projectDetail.value.flowInstanceId;
    }
  } catch (e: unknown) {
    loadError.value = (e as Error)?.message?.trim() || t('rpmWorkflowHandle.errors.loadFailed');
  } finally {
    pageLoading.value = false;
  }
};

const handleApprovalRecord = () => {
  approvalRecordRef.value?.init(workflowBizId.value);
};

const openRoute = () => {
  if (routeInstanceId.value != null) {
    routeDialogRef.value?.open(routeInstanceId.value);
  }
};

const approvalVerifyOpen = () => {
  const taskId = (proxy.$route.query.taskId as string) || '';
  if (!taskId) {
    proxy?.$modal.msgError(t('rpmWorkflowHandle.errors.missingTaskId'));
    return;
  }
  submitVerifyRef.value?.openDialog(taskId);
};

const submitCallback = async () => {
  await proxy?.$tab.closePage(proxy.$route);
  proxy?.$router.go(-1);
};

const canPreviewAttachment = (file: OssVO) => {
  return isPreviewEnabled() && isPreviewableFileName(file.originalName || file.fileName);
};

const handleAttachmentPreview = async (ossId: string | number) => {
  await openFilePreview(ossId);
};

watch(
  () => [route.query.id, route.query.taskId, route.query.type, route.query.flowCode].join('|'),
  () => {
    void loadPage();
  },
  { immediate: true }
);

watch(locale, () => {
  void loadPage();
});
</script>

<style scoped>
.rpm-workflow-handle {
  background: transparent;
}

.handle-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.handle-header__title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  line-height: 1.4;
  color: var(--text-primary, #1e293b);
}

.handle-header__subtitle {
  margin: 4px 0 0;
  font-size: 13px;
  line-height: 1.5;
  color: var(--text-secondary, #64748b);
}

.handle-header :deep(.approval-button-bar) {
  width: auto;
}

.rpm-flow-card {
  border-radius: var(--card-radius, 12px);
  border: 1px solid var(--border-light, #e2e8f0);
}

.rpm-flow-card {
  max-height: 78vh;
  overflow-y: auto;
}

@media (max-width: 991px) {
  .rpm-flow-card {
    max-height: none;
  }

  .handle-header {
    position: sticky;
    top: 0;
    z-index: 5;
    padding-bottom: 8px;
    background: var(--bg-page, #f5f7fa);
  }
}
.task-banner-desc {
  font-size: 13px;
  color: var(--text-secondary, #64748b);
}
.snapshot-pre {
  margin: 0;
  max-height: 42vh;
  overflow: auto;
  padding: 10px;
  font-size: 12px;
  line-height: 1.45;
  background: var(--bg-elevated, #f8fafc);
  border-radius: var(--input-radius, 6px);
  white-space: pre-wrap;
  word-break: break-word;
}
.oss-link-row {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 0;
}
.oss-link-item {
  display: inline-flex;
  align-items: center;
}
</style>
