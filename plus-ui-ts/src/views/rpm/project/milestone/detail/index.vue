<template>
  <div class="page-container">
    <el-card v-if="!projectId" shadow="never">
      <el-alert
        type="info"
        show-icon
        :closable="false"
        class="mb-4"
        :title="paramIssue === 'invalid' ? t('rpmMilestoneDetail.invalidProjectIdHint') : t('rpmMilestoneDetail.missingProjectIdHint')"
      />
      <el-empty
        :description="paramIssue === 'invalid' ? t('rpmMilestoneDetail.invalidProjectId') : t('rpmMilestoneDetail.missingProjectId')"
      >
        <div class="mt-2 flex flex-wrap justify-center gap-2">
          <el-button type="primary" @click="goManage">{{ t('rpmMilestoneDetail.backProjectManage') }}</el-button>
          <el-button v-hasPermi="['rpm:milestone:list']" plain type="primary" @click="goMilestoneList">{{
            t('rpmMilestoneDetail.goMilestoneList')
          }}</el-button>
        </div>
      </el-empty>
    </el-card>

    <template v-else>
      <el-page-header class="mb-4" @back="goBack">
        <template #content>
          <span class="text-large font-600 mr-3">{{ t('rpmMilestone.title') }}</span>
          <el-tag v-if="project?.projectNo" type="info">{{ project.projectNo }}</el-tag>
        </template>
        <template #extra>
          <el-button type="primary" link @click="goEditMilestones">{{ t('rpmMilestoneDetail.editMilestones') }}</el-button>
        </template>
      </el-page-header>

      <el-card shadow="hover" class="mb-3" v-loading="loadingProject">
        <template #header>
          <span>{{ t('rpmMilestoneDetail.projectBasicInfo') }}</span>
        </template>
        <el-descriptions v-if="project" :column="2" border size="small">
          <el-descriptions-item :label="t('rpmApproval.detail.projectName')">{{
            project.projectName || t('rpmWorkflowHandle.empty')
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmApproval.detail.projectStatus')">
            <dict-tag :options="rpm_project_status" :value="project.projectStatus" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmApproval.detail.leader')">{{
            project.leaderNickName || t('rpmWorkflowHandle.empty')
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmApproval.detail.undertakingDept')">{{
            project.undertakingDeptName || t('rpmWorkflowHandle.empty')
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestoneDetail.planPeriod')">
            {{ project.planStartDate || t('rpmWorkflowHandle.empty') }} ~ {{ project.planEndDate || t('rpmWorkflowHandle.empty') }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestoneDetail.approvePassTime')">{{
            project.approvePassTime || t('rpmWorkflowHandle.empty')
          }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card shadow="hover" class="mb-3">
        <template #header>
          <div class="flex flex-wrap items-center justify-between gap-2">
            <span>{{ t('rpmMilestoneDetail.milestoneRecords') }}</span>
            <el-button type="primary" plain icon="Refresh" @click="getList(true)">{{ t('rightToolbar.refresh') }}</el-button>
          </div>
        </template>

        <el-table v-if="!isMobile" v-loading="loadingList" border :data="dataList">
          <el-table-column :label="t('rpmMilestone.nodeType')" width="130">
            <template #default="scope">
              <dict-tag v-if="scope.row.milestoneType" :options="rpm_milestone_type" :value="scope.row.milestoneType" />
              <span v-else>{{ t('rpmWorkflowHandle.empty') }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('rpmMilestone.name')" prop="milestoneName" min-width="160" show-overflow-tooltip />
          <el-table-column :label="t('rpmMilestone.reportPeriod')" prop="reportPeriod" width="120" show-overflow-tooltip />
          <el-table-column :label="t('rpmMilestone.status')" width="100">
            <template #default="scope">
              <dict-tag :options="rpm_milestone_status" :value="scope.row.milestoneStatus" />
            </template>
          </el-table-column>
          <el-table-column :label="t('rpmMilestone.planDate')" prop="planDate" width="110" />
          <el-table-column :label="t('rpmMilestone.actualDate')" prop="actualDate" width="110" />
          <el-table-column :label="t('rpmMilestone.material')" width="100">
            <template #default="scope">
              <el-tag v-if="scope.row.documentUrl || scope.row.attachmentOssIds" size="small" type="success">{{
                t('rpmMilestoneDetail.has')
              }}</el-tag>
              <span v-else>{{ t('rpmWorkflowHandle.empty') }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('workflowTaskWait.actions')" width="120" fixed="right">
            <template #default="scope">
              <el-button link type="primary" @click="openRecordDetail(scope.row)">{{ t('rpmApproval.table.detail') }}</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div v-else v-loading="loadingList" class="mobile-card-list">
          <MobileDataCard
            v-for="row in dataList"
            :key="row.milestoneId"
            :title="row.milestoneName"
            :subtitle="row.reportPeriod"
            :fields="[
              { label: t('rpmMilestone.nodeType'), value: dictLabel(rpm_milestone_type, row.milestoneType) },
              { label: t('rpmMilestone.planDate'), value: row.planDate },
              { label: t('rpmMilestone.actualDate'), value: row.actualDate },
              {
                label: t('rpmMilestone.material'),
                value: row.documentUrl || row.attachmentOssIds ? t('rpmMilestoneDetail.has') : t('rpmWorkflowHandle.empty')
              }
            ]"
          >
            <template #status>
              <dict-tag :options="rpm_milestone_status" :value="row.milestoneStatus" />
            </template>
            <template #actions>
              <el-button link type="primary" size="small" @click="openRecordDetail(row)">
                {{ t('rpmApproval.table.detail') }}
              </el-button>
            </template>
          </MobileDataCard>
          <el-empty v-if="!loadingList && !dataList.length" :description="$t('common.empty')" />
        </div>

        <pagination
          v-show="total > 0"
          v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize"
          :total="total"
          @pagination="handlePagination"
        />
      </el-card>

      <el-card v-if="showClosureCard" shadow="hover" class="mb-3">
        <template #header>
          <span>{{ t('rpmMilestoneDetail.closureTitle') }}</span>
        </template>
        <el-alert type="warning" show-icon :closable="false" class="mb-3">
          <template #title>{{ t('rpmMilestoneDetail.beforeApplyConfirm') }}</template>
          <ul class="mb-0 pl-4 mt-2 text-sm leading-relaxed">
            <li>{{ t('rpmMilestoneDetail.closureRule1') }}</li>
            <li>{{ t('rpmMilestoneDetail.closureRule2') }}</li>
            <li>{{ t('rpmMilestoneDetail.closureRule3') }}</li>
            <li>{{ t('rpmMilestoneDetail.closureRule4') }}</li>
          </ul>
        </el-alert>
        <el-descriptions :title="t('rpmMilestoneDetail.checklistTitle')" :column="1" border size="small" class="mb-3">
          <el-descriptions-item :label="t('rpmMilestoneDetail.checklistMilestone')">
            <el-tag :type="checklistMilestoneOk ? 'success' : 'warning'" size="small">{{
              checklistMilestoneOk ? t('rpmMilestoneDetail.checklistOk') : t('rpmMilestoneDetail.checklistMissing')
            }}</el-tag>
            <el-button class="ml-2" link type="primary" @click="goEditMilestones">{{ t('rpmMilestoneDetail.editMilestones') }}</el-button>
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestoneDetail.checklistMaterials')">
            <el-tag :type="closureMaterialsOk ? 'success' : 'warning'" size="small">{{
              closureMaterialsOk ? t('rpmMilestoneDetail.checklistOk') : t('rpmMilestoneDetail.checklistMissing')
            }}</el-tag>
            <span v-if="closureMaterialsHint" class="ml-2 text-xs text-gray-500">{{ closureMaterialsHint }}</span>
            <el-button class="ml-2" link type="primary" @click="goProjectFile">{{ t('rpmMilestoneDetail.goProjectFile') }}</el-button>
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestoneDetail.checklistAchievements')">
            <el-tag :type="checklistAchievementOk ? 'success' : 'warning'" size="small">{{
              checklistAchievementOk ? t('rpmMilestoneDetail.checklistOk') : t('rpmMilestoneDetail.checklistMissing')
            }}</el-tag>
            <span class="ml-2 text-xs text-gray-500">{{
              checklistAchievementOk
                ? t('rpmMilestoneDetail.achievementCount', { count: checklistAchievementCount })
                : t('rpmMilestoneDetail.achievementEmpty')
            }}</span>
            <el-button class="ml-2" link type="primary" @click="goAchievement">{{ t('rpmMilestoneDetail.goAchievement') }}</el-button>
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestoneDetail.checklistBudget')">
            <el-tag :type="checklistBudgetOk ? 'success' : 'warning'" size="small">{{
              checklistBudgetOk ? t('rpmMilestoneDetail.checklistOk') : t('rpmMilestoneDetail.checklistMissing')
            }}</el-tag>
            <span class="ml-2 text-xs text-gray-500">{{ checklistBudgetText }}</span>
            <el-button class="ml-2" link type="primary" @click="goBudgetExecution">{{ t('rpmMilestoneDetail.goBudgetExecution') }}</el-button>
          </el-descriptions-item>
        </el-descriptions>
        <el-button v-hasPermi="['rpm:project:submitClosure']" type="danger" :disabled="!closurePreOk" @click="handleSubmitClosure">
          {{ t('rpmMilestoneDetail.applyClosure') }}
        </el-button>
        <span v-if="!closurePreOk" class="ml-2 text-sm text-gray-500">{{ closurePreHint }}</span>
      </el-card>

      <el-card v-if="showClosingPending" shadow="hover" class="mb-3">
        <template #header>
          <span>{{ t('rpmMilestoneDetail.closureTitle') }}</span>
        </template>
        <el-alert type="info" show-icon :closable="false" :title="t('rpmMilestoneDetail.closurePendingNote')" />
      </el-card>

      <el-card v-if="showClosureCard" shadow="hover" class="mb-3">
        <template #header>
          <span>{{ t('rpmMilestoneDetail.terminateTitle') }}</span>
        </template>
        <el-alert type="warning" show-icon :closable="false" class="mb-3" :title="t('rpmMilestoneDetail.terminateHint')" />
        <el-button v-hasPermi="['rpm:project:submitTerminate']" type="warning" @click="handleSubmitTerminate">
          {{ t('rpmMilestoneDetail.applyTerminate') }}
        </el-button>
      </el-card>

      <el-card v-else-if="project && !showClosureCard && !showClosingPending" shadow="hover">
        <el-descriptions :title="t('rpmMilestoneDetail.afterClosureNote')" :column="1" border size="small">
          <el-descriptions-item :label="t('rpmMilestone.status')">{{ t('rpmMilestoneDetail.afterClosureStatusDesc') }}</el-descriptions-item>
        </el-descriptions>
      </el-card>
    </template>

    <el-drawer v-model="detailDrawer.visible" :title="t('rpmMilestoneDetail.recordDetailTitle')" size="520px" destroy-on-close>
      <template v-if="detailRecord">
        <el-descriptions :column="1" border size="small" class="mb-3">
          <el-descriptions-item :label="t('rpmMilestone.nodeType')">
            <dict-tag v-if="detailRecord.milestoneType" :options="rpm_milestone_type" :value="detailRecord.milestoneType" />
            <span v-else>{{ t('rpmWorkflowHandle.empty') }}</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestone.name')">{{ detailRecord.milestoneName }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestone.reportPeriod')">{{
            detailRecord.reportPeriod || t('rpmWorkflowHandle.empty')
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestone.status')">
            <dict-tag :options="rpm_milestone_status" :value="detailRecord.milestoneStatus" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestone.planDate')">{{ detailRecord.planDate || t('rpmWorkflowHandle.empty') }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestone.actualDate')">{{
            detailRecord.actualDate || t('rpmWorkflowHandle.empty')
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestone.description')">{{
            detailRecord.milestoneDesc || t('rpmWorkflowHandle.empty')
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestone.completionNote')">{{
            detailRecord.completionNote || t('rpmWorkflowHandle.empty')
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmMilestone.documentUrl')">
            <template v-if="detailRecord.documentUrl">
              <el-link
                v-if="safeExternalHttpUrl(detailRecord.documentUrl)"
                :href="safeExternalHttpUrl(detailRecord.documentUrl)"
                target="_blank"
                rel="noopener noreferrer"
                type="primary"
                >{{ detailRecord.documentUrl }}</el-link
              >
              <span v-else>{{ detailRecord.documentUrl }}</span>
            </template>
            <span v-else>{{ t('rpmWorkflowHandle.empty') }}</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('workflowSpel.remark')">{{ detailRecord.remark || t('rpmWorkflowHandle.empty') }}</el-descriptions-item>
        </el-descriptions>
        <div v-if="detailAttachmentIds" class="text-sm text-gray-600 mb-1">{{ t('workflowProcessComponents.attachment') }}</div>
        <FileUpload v-if="detailAttachmentIds" v-model="detailAttachmentIds" :disabled="true" />
        <div v-else class="text-gray-400 text-sm">{{ t('rpmMilestoneDetail.noAttachment') }}</div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup name="RpmProjectMilestoneDetail" lang="ts">
import { useI18n } from 'vue-i18n';
import { ElMessageBox } from 'element-plus';
import { getProject, submitProjectComplete, submitProjectTerminate } from '@/api/rpm/project';
import { ProjectVO } from '@/api/rpm/project/types';
import { getProjectMilestone, listProjectMilestone, ProjectMilestoneVO } from '@/api/rpm/project/milestone';
import { listProjectDocTypes, listProjectFile, ProjectDocTypeVO, ProjectFileVO } from '@/api/rpm/project/projectFile';
import { getAchievementStats } from '@/api/rpm/project/achievement';
import { getBudgetOverview } from '@/api/rpm/project/budget';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { safeExternalHttpUrl } from '@/utils/validate';
import { resolveRouteEntityId, resolveRouteQueryId } from '@/utils/rpm/resolveRouteQueryId';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { rpm_milestone_status, rpm_milestone_type, rpm_project_status } = toRefs<any>(
  proxy?.useDict('rpm_milestone_status', 'rpm_milestone_type', 'rpm_project_status')
);

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const dictLabel = (options: Array<{ label: string; value: string | number }> | undefined, value?: string | number | null) => {
  if (value === undefined || value === null || value === '') return undefined;
  const hit = (options || []).find((d) => String(d.value) === String(value));
  return hit?.label ?? String(value);
};

const route = useRoute();
const router = useRouter();

const projectId = computed(() => resolveRouteEntityId(route.query.projectId));

const paramIssue = computed<'missing' | 'invalid'>(() => {
  const raw = resolveRouteQueryId(route.query.projectId);
  if (raw == null) {
    return 'missing';
  }
  return projectId.value == null ? 'invalid' : 'missing';
});

const project = ref<ProjectVO>();
const loadingProject = ref(false);
const dataList = ref<ProjectMilestoneVO[]>([]);
const loadingList = ref(false);
const total = ref(0);
const closurePreOk = ref(false);
const closurePreHint = ref(t('rpmMilestoneDetail.hintNeedFinalClosureMilestone'));
const closureMaterialsOk = ref(false);
const closureMaterialsHint = ref('');
const closureMaterialsChecked = ref(false);
const checklistMilestoneOk = ref(false);
const checklistAchievementOk = ref(false);
const checklistAchievementCount = ref(0);
const checklistBudgetOk = ref(false);
const checklistBudgetText = ref('');

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10
});

const detailDrawer = reactive({ visible: false });
const detailRecord = ref<ProjectMilestoneVO | null>(null);
const detailAttachmentIds = ref('');

const showClosureCard = computed(() => project.value?.projectStatus === 'IN_PROGRESS');
const showClosingPending = computed(() => project.value?.projectStatus === 'CLOSING');

const loadProject = async () => {
  if (!projectId.value) return;
  loadingProject.value = true;
  try {
    const res = await getProject(projectId.value);
    project.value = res.data;
  } catch {
    project.value = undefined;
  } finally {
    loadingProject.value = false;
  }
};

const refreshClosureFlag = async (checkMaterials = false) => {
  if (!projectId.value) {
    closurePreOk.value = false;
    closurePreHint.value = t('rpmMilestoneDetail.missingProjectIdFromMilestone');
    return;
  }

  const res = await listProjectMilestone({
    projectId: projectId.value,
    milestoneType: 'FINAL_CLOSURE',
    milestoneStatus: '2',
    pageNum: 1,
    pageSize: 1
  });

  const milestoneOk = (res.total ?? 0) > 0;
  checklistMilestoneOk.value = milestoneOk;

  if (checkMaterials || !closureMaterialsChecked.value) {
    const materials = await refreshClosureRequiredMaterialsOk();
    closureMaterialsOk.value = materials.ok;
    closureMaterialsHint.value = materials.hint;
    closureMaterialsChecked.value = true;
  }

  checklistAchievementOk.value = false;
  checklistAchievementCount.value = 0;
  try {
    const achvRes = await getAchievementStats(projectId.value);
    checklistAchievementCount.value = achvRes.data?.totalCount ?? 0;
    checklistAchievementOk.value = checklistAchievementCount.value > 0;
  } catch {
    checklistAchievementOk.value = false;
  }

  checklistBudgetOk.value = false;
  checklistBudgetText.value = t('rpmMilestoneDetail.budgetUnknown');
  try {
    const budRes = await getBudgetOverview(projectId.value);
    const ov = budRes.data;
    const total = Number(ov?.budgetTotalAmount ?? 0);
    const executed = Number(ov?.executedAmount ?? 0);
    const rate = ov?.executionRatePercent != null ? String(ov.executionRatePercent) : '0';
    if (ov == null) {
      checklistBudgetText.value = t('rpmMilestoneDetail.budgetUnknown');
    } else if (executed > total) {
      checklistBudgetText.value = t('rpmMilestoneDetail.budgetExceeded');
      checklistBudgetOk.value = false;
    } else {
      checklistBudgetText.value = t('rpmMilestoneDetail.budgetRate', {
        rate,
        executed,
        total
      });
      checklistBudgetOk.value = true;
    }
  } catch {
    checklistBudgetOk.value = false;
  }

  closurePreOk.value = milestoneOk && closureMaterialsOk.value && checklistAchievementOk.value && checklistBudgetOk.value;
  if (!milestoneOk && !closureMaterialsOk.value) {
    closurePreHint.value = t('rpmMilestoneDetail.hintNeedMilestoneAndMaterials');
  } else if (!milestoneOk) {
    closurePreHint.value = t('rpmMilestoneDetail.hintNeedFinalClosureMilestone');
  } else if (!closureMaterialsOk.value) {
    closurePreHint.value = closureMaterialsHint.value;
  } else if (!checklistAchievementOk.value) {
    closurePreHint.value = t('rpmMilestoneDetail.achievementEmpty');
  } else if (!checklistBudgetOk.value) {
    closurePreHint.value = checklistBudgetText.value;
  } else {
    closurePreHint.value = '';
  }
};

/**
 * 结题材料预检：
 * - 验收资料清单：typeCode=ACCEPT_MATERIAL_LIST
 * - 科技查新报告：typeCode=TECH_NOVELTY_SEARCH
 */
const refreshClosureRequiredMaterialsOk = async (): Promise<{ ok: boolean; hint: string }> => {
  if (!projectId.value) {
    return { ok: false, hint: t('rpmMilestoneDetail.missingProjectIdFromMilestone') };
  }

  const requiredCodes = ['ACCEPT_MATERIAL_LIST', 'TECH_NOVELTY_SEARCH'] as const;

  // 1) 材料类型必须已在从库 rpm_project_doc_type 配置
  const typesRes = (await listProjectDocTypes()) as { data?: ProjectDocTypeVO[] };
  const types = typesRes.data || [];
  const requiredTypes = requiredCodes.map((code) => types.find((t) => t.typeCode === code));

  const missingTypeCodes = requiredTypes
    .map((t, idx) => (!t ? requiredCodes[idx] : undefined))
    .filter((x): x is (typeof requiredCodes)[number] => x != null);

  if (missingTypeCodes.length) {
    return {
      ok: false,
      hint: t('rpmMilestoneDetail.missingDocTypes', { codes: missingTypeCodes.join('、') })
    };
  }

  const requiredDocTypeIds = requiredTypes.map((t) => String(t!.docTypeId));

  // 2) 拉取该项目材料列表并按 docTypeId 计数（足够小范围取大 pageSize 避免误判）
  const filesRes = (await listProjectFile({
    projectId: projectId.value,
    pageNum: 1,
    pageSize: 500
  })) as { rows?: ProjectFileVO[] };

  const files = filesRes.rows || [];
  const countByDocTypeId = new Map<string, number>();
  for (const f of files) {
    if (f.docTypeId == null || f.docTypeId === '') continue;
    const id = String(f.docTypeId);
    countByDocTypeId.set(id, (countByDocTypeId.get(id) || 0) + 1);
  }

  const missingLabels: string[] = [];
  for (let i = 0; i < requiredDocTypeIds.length; i++) {
    const dtId = requiredDocTypeIds[i];
    const type = requiredTypes[i];
    const n = countByDocTypeId.get(dtId) || 0;
    if (n <= 0) {
      missingLabels.push(type?.typeName || type?.typeCode || String(dtId));
    }
  }

  if (missingLabels.length) {
    return { ok: false, hint: t('rpmMilestoneDetail.missingUploadedMaterials', { labels: missingLabels.join('、') }) };
  }

  return { ok: true, hint: '' };
};

const getList = async (checkMaterials = false) => {
  if (!projectId.value) return;
  loadingList.value = true;
  try {
    const res = await listProjectMilestone({
      projectId: projectId.value,
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    });
    dataList.value = res.rows || [];
    total.value = res.total || 0;
    await refreshClosureFlag(checkMaterials);
  } finally {
    loadingList.value = false;
  }
};

const handlePagination = () => {
  getList(false);
};

const openRecordDetail = async (row: ProjectMilestoneVO) => {
  const res = await getProjectMilestone(row.milestoneId!);
  detailRecord.value = res.data;
  detailAttachmentIds.value = res.data?.attachmentOssIds ?? '';
  detailDrawer.visible = true;
};

const handleSubmitClosure = async () => {
  if (!projectId.value) return;
  await proxy?.$modal.confirm(t('rpmMilestoneDetail.confirmClosureHtml'));
  await submitProjectComplete(projectId.value);
  proxy?.$modal.msgSuccess(t('rpmMilestoneDetail.closureSubmitSuccess'));
  await loadProject();
  await getList(true);
};

const handleSubmitTerminate = async () => {
  if (!projectId.value) return;
  let remark: string | undefined;
  try {
    const { value } = await ElMessageBox.prompt(t('rpmMilestoneDetail.terminateRemarkPrompt'), t('rpmMilestoneDetail.terminateTitle'), {
      confirmButtonText: t('workflowProcessDefinition.msgBoxConfirm'),
      cancelButtonText: t('workflowProcessDefinition.dialogCancel'),
      inputPlaceholder: t('rpmMilestoneDetail.terminateRemarkOptional'),
      inputType: 'textarea'
    });
    remark = value?.trim() || undefined;
  } catch {
    return;
  }
  await proxy?.$modal.confirm(t('rpmMilestoneDetail.confirmTerminateHtml'));
  await submitProjectTerminate(projectId.value, remark);
  proxy?.$modal.msgSuccess(t('rpmMilestoneDetail.terminateSubmitSuccess'));
  await loadProject();
  await getList(false);
};

const goBack = () => {
  router.back();
};

const goManage = () => {
  router.push('/rpm/execution/projectManage');
};

const goMilestoneList = () => {
  router.push({ path: '/rpm/execution/milestone' });
};

const goEditMilestones = () => {
  router.push({ path: '/rpm/execution/milestone', query: { projectId: projectId.value ? String(projectId.value) : undefined } });
};

const goAchievement = () => {
  router.push({
    path: '/rpm/achv/achievement',
    query: projectId.value ? { projectId: String(projectId.value) } : {}
  });
};

const goBudgetExecution = () => {
  router.push({
    path: '/rpm/funding/budgetExecution',
    query: projectId.value ? { projectId: String(projectId.value) } : {}
  });
};

const goProjectFile = () => {
  router.push({
    path: '/rpm/execution/projectFile',
    query: projectId.value ? { projectId: String(projectId.value) } : {}
  });
};

watch(
  () => projectId.value,
  async (id) => {
    if (!id) {
      project.value = undefined;
      dataList.value = [];
      total.value = 0;
      closurePreOk.value = false;
      closureMaterialsOk.value = false;
      closureMaterialsHint.value = '';
      closureMaterialsChecked.value = false;
      return;
    }
    queryParams.pageNum = 1;
    await loadProject();
    await getList(true);
  },
  { immediate: true }
);
</script>
