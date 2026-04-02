<template>
  <div class="p-2">
    <el-card v-if="!projectId" shadow="never">
      <el-empty description="缺少项目参数 projectId，请从「项目管理」或「项目里程碑」入口进入">
        <el-button type="primary" @click="goManage">返回项目管理</el-button>
      </el-empty>
    </el-card>

    <template v-else>
      <el-page-header class="mb-4" @back="goBack">
        <template #content>
          <span class="text-large font-600 mr-3">项目进度与里程碑</span>
          <el-tag v-if="project?.projectNo" type="info">{{ project.projectNo }}</el-tag>
        </template>
        <template #extra>
          <el-button type="primary" link @click="goEditMilestones">维护里程碑记录</el-button>
        </template>
      </el-page-header>

      <el-card shadow="hover" class="mb-3" v-loading="loadingProject">
        <template #header>
          <span>项目基本信息</span>
        </template>
        <el-descriptions v-if="project" :column="2" border size="small">
          <el-descriptions-item label="项目名称">{{ project.projectName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="项目状态">
            <dict-tag :options="rpm_project_status" :value="project.projectStatus" />
          </el-descriptions-item>
          <el-descriptions-item label="负责人">{{ project.leaderNickName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="承担部门">{{ project.undertakingDeptName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="计划周期"> {{ project.planStartDate || '—' }} ~ {{ project.planEndDate || '—' }} </el-descriptions-item>
          <el-descriptions-item label="审批通过">{{ project.approvePassTime || '—' }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card shadow="hover" class="mb-3">
        <template #header>
          <div class="flex flex-wrap items-center justify-between gap-2">
            <span>里程碑与进度记录</span>
            <el-button type="primary" plain icon="Refresh" @click="getList(true)">刷新</el-button>
          </div>
        </template>

        <el-table v-loading="loadingList" border :data="dataList">
          <el-table-column label="节点类型" width="130">
            <template #default="scope">
              <dict-tag v-if="scope.row.milestoneType" :options="rpm_milestone_type" :value="scope.row.milestoneType" />
              <span v-else>—</span>
            </template>
          </el-table-column>
          <el-table-column label="名称" prop="milestoneName" min-width="160" show-overflow-tooltip />
          <el-table-column label="报告周期" prop="reportPeriod" width="120" show-overflow-tooltip />
          <el-table-column label="状态" width="100">
            <template #default="scope">
              <dict-tag :options="rpm_milestone_status" :value="scope.row.milestoneStatus" />
            </template>
          </el-table-column>
          <el-table-column label="计划日期" prop="planDate" width="110" />
          <el-table-column label="实际日期" prop="actualDate" width="110" />
          <el-table-column label="材料" width="100">
            <template #default="scope">
              <el-tag v-if="scope.row.documentUrl || scope.row.attachmentOssIds" size="small" type="success">有</el-tag>
              <span v-else>—</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="scope">
              <el-button link type="primary" @click="openRecordDetail(scope.row)">查看详情</el-button>
            </template>
          </el-table-column>
        </el-table>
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
          <span>结题申请（项目完结）</span>
        </template>
        <el-alert type="warning" show-icon :closable="false" class="mb-3">
          <template #title>申请前请确认</template>
          <ul class="mb-0 pl-4 mt-2 text-sm leading-relaxed">
            <li>已在「项目里程碑」中登记并完成<strong>全部</strong>里程碑（状态均为「已完成」）。</li>
            <li>至少有一条「<strong>结题/验收报告</strong>」类且已完成的里程碑记录。</li>
            <li>成果登记不为空，且预算执行总额不超过项目预算。</li>
            <li>已在「<strong>项目材料</strong>」中上传 <strong>验收资料清单</strong> 与 <strong>科技查新报告</strong>（各至少 1 份）。</li>
          </ul>
        </el-alert>
        <el-button v-hasPermi="['rpm:project:submitClosure']" type="danger" :disabled="!closurePreOk" @click="handleSubmitClosure">
          申请项目完结（结题）
        </el-button>
        <span v-if="!closurePreOk" class="ml-2 text-sm text-gray-500">{{ closurePreHint }}</span>
      </el-card>

      <el-card v-else-if="project && project.projectStatus !== 'IN_PROGRESS'" shadow="hover">
        <el-descriptions title="结题后说明" :column="1" border size="small">
          <el-descriptions-item label="状态">该项目已非「在研」，仅可查阅里程碑记录；如需调整请走管理流程。</el-descriptions-item>
        </el-descriptions>
      </el-card>
    </template>

    <el-drawer v-model="detailDrawer.visible" title="里程碑记录详情" size="520px" destroy-on-close>
      <template v-if="detailRecord">
        <el-descriptions :column="1" border size="small" class="mb-3">
          <el-descriptions-item label="节点类型">
            <dict-tag v-if="detailRecord.milestoneType" :options="rpm_milestone_type" :value="detailRecord.milestoneType" />
            <span v-else>—</span>
          </el-descriptions-item>
          <el-descriptions-item label="名称">{{ detailRecord.milestoneName }}</el-descriptions-item>
          <el-descriptions-item label="报告周期">{{ detailRecord.reportPeriod || '—' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <dict-tag :options="rpm_milestone_status" :value="detailRecord.milestoneStatus" />
          </el-descriptions-item>
          <el-descriptions-item label="计划日期">{{ detailRecord.planDate || '—' }}</el-descriptions-item>
          <el-descriptions-item label="实际日期">{{ detailRecord.actualDate || '—' }}</el-descriptions-item>
          <el-descriptions-item label="描述">{{ detailRecord.milestoneDesc || '—' }}</el-descriptions-item>
          <el-descriptions-item label="完成说明">{{ detailRecord.completionNote || '—' }}</el-descriptions-item>
          <el-descriptions-item label="文档外链">
            <el-link v-if="detailRecord.documentUrl" :href="detailRecord.documentUrl" target="_blank" type="primary">{{
              detailRecord.documentUrl
            }}</el-link>
            <span v-else>—</span>
          </el-descriptions-item>
          <el-descriptions-item label="备注">{{ detailRecord.remark || '—' }}</el-descriptions-item>
        </el-descriptions>
        <div v-if="detailAttachmentIds" class="text-sm text-gray-600 mb-1">附件</div>
        <FileUpload v-if="detailAttachmentIds" v-model="detailAttachmentIds" :disabled="true" />
        <div v-else class="text-gray-400 text-sm">无附件</div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup name="RpmProjectMilestoneDetail" lang="ts">
import { getProject, submitProjectComplete } from '@/api/rpm/project';
import { ProjectVO } from '@/api/rpm/project/types';
import { getProjectMilestone, listProjectMilestone, ProjectMilestoneVO } from '@/api/rpm/project/milestone';
import { listProjectDocTypes, listProjectFile, ProjectDocTypeVO, ProjectFileVO } from '@/api/rpm/project/projectFile';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_milestone_status, rpm_milestone_type, rpm_project_status } = toRefs<any>(
  proxy?.useDict('rpm_milestone_status', 'rpm_milestone_type', 'rpm_project_status')
);

const route = useRoute();
const router = useRouter();

const projectId = computed(() => {
  const raw = route.query.projectId as string | undefined;
  if (!raw) return undefined;
  const n = Number(raw);
  return Number.isFinite(n) && n > 0 ? n : undefined;
});

const project = ref<ProjectVO>();
const loadingProject = ref(false);
const dataList = ref<ProjectMilestoneVO[]>([]);
const loadingList = ref(false);
const total = ref(0);
const closurePreOk = ref(false);
const closurePreHint = ref('当前尚未检测到已完成的「结题/验收报告」类里程碑，请先补充。');
const closureMaterialsOk = ref(false);
const closureMaterialsHint = ref('');
const closureMaterialsChecked = ref(false);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10
});

const detailDrawer = reactive({ visible: false });
const detailRecord = ref<ProjectMilestoneVO | null>(null);
const detailAttachmentIds = ref('');

const showClosureCard = computed(() => project.value?.projectStatus === 'IN_PROGRESS');

const loadProject = async () => {
  if (!projectId.value) return;
  loadingProject.value = true;
  try {
    const res = await getProject(projectId.value);
    project.value = res.data;
  } finally {
    loadingProject.value = false;
  }
};

const refreshClosureFlag = async (checkMaterials = false) => {
  if (!projectId.value) {
    closurePreOk.value = false;
    closurePreHint.value = '缺少项目参数，请从「项目里程碑」入口进入';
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

  // “前种”交互口径：只在页面进入/点击刷新时重新校验材料；翻页分页只刷新里程碑表。
  if (checkMaterials || !closureMaterialsChecked.value) {
    const materials = await refreshClosureRequiredMaterialsOk();
    closureMaterialsOk.value = materials.ok;
    closureMaterialsHint.value = materials.hint;
    closureMaterialsChecked.value = true;
  }

  closurePreOk.value = milestoneOk && closureMaterialsOk.value;
  if (!milestoneOk && !closureMaterialsOk.value) {
    closurePreHint.value = '当前尚未满足结题前置条件（结题/验收里程碑 与 项目材料）。请先补充。';
  } else if (!milestoneOk) {
    closurePreHint.value = '当前尚未检测到已完成的「结题/验收报告」类里程碑，请先补充。';
  } else if (!closureMaterialsOk.value) {
    closurePreHint.value = closureMaterialsHint.value;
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
    return { ok: false, hint: '缺少项目参数，请从「项目里程碑」入口进入' };
  }

  const requiredCodes = ['ACCEPT_MATERIAL_LIST', 'TECH_NOVELTY_SEARCH'] as const;

  // 1) 材料类型必须已在从库 rpm_project_doc_type 配置
  const typesRes = (await listProjectDocTypes()) as { data?: ProjectDocTypeVO[] };
  const types = typesRes.data || [];
  const requiredTypes = requiredCodes.map((code) => types.find((t) => t.typeCode === code));

  const missingTypeCodes = requiredTypes.map((t, idx) => (!t ? requiredCodes[idx] : undefined)).filter((x): x is string => !!x);

  if (missingTypeCodes.length) {
    return {
      ok: false,
      hint: '结题前请先在「项目材料类型」中配置：' + missingTypeCodes.join('、') + '（或先执行补数脚本后重试）'
    };
  }

  const requiredDocTypeIds = requiredTypes.map((t) => Number(t!.docTypeId));

  // 2) 拉取该项目材料列表并按 docTypeId 计数（足够小范围取大 pageSize 避免误判）
  const filesRes = (await listProjectFile({
    projectId: projectId.value,
    pageNum: 1,
    pageSize: 500
  })) as { rows?: ProjectFileVO[] };

  const files = filesRes.rows || [];
  const countByDocTypeId = new Map<number, number>();
  for (const f of files) {
    if (f.docTypeId == null) continue;
    const id = Number(f.docTypeId);
    if (Number.isNaN(id)) continue;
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
    return { ok: false, hint: '当前尚未检测到项目材料中上传：' + missingLabels.join('、') + '（各至少 1 份）' };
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
  await proxy?.$modal.confirm(
    '确认发起<strong>项目完结（结题）</strong>？提交后系统将校验里程碑、成果、预算及<strong>项目材料</strong>（验收资料清单、科技查新报告各至少 1 份），通过后项目将标记为已完结。'
  );
  await submitProjectComplete(projectId.value);
  proxy?.$modal.msgSuccess('结题申请已提交，项目已完结');
  await loadProject();
  await getList(true);
};

const goBack = () => {
  router.back();
};

const goManage = () => {
  router.push('/rpm/projectManage');
};

const goEditMilestones = () => {
  router.push({ path: '/rpm/milestone', query: { projectId: projectId.value ? String(projectId.value) : undefined } });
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
