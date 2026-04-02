<template>
  <div class="p-2">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>项目进度与里程碑</span>
          <el-select v-model="queryParams.projectId" filterable clearable placeholder="选择项目" style="width: 320px" @change="handleProjectChange">
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <el-button type="primary" link :disabled="!queryParams.projectId" @click="openProjectProgressDetail">本项目进度详情页</el-button>
        </div>
      </template>

      <el-alert
        type="info"
        :closable="false"
        show-icon
        class="mb-3"
        title="用于过程留痕：在研阶段可登记报告、中期检查、结题材料等节点；项目结题或归档后仍可补充、修正里程碑记录，便于后续补档与检索。"
      />

      <el-descriptions v-if="queryParams.projectId && milestoneSummary" title="进度概览" :column="4" border size="small" class="mb-3">
        <el-descriptions-item label="节点总数">{{ milestoneSummary.totalCount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="已完成">{{ milestoneSummary.completedCount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="逾期(未完成)">{{ milestoneSummary.overdueCount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="结题类节点已完成">
          <el-tag :type="milestoneSummary.finalClosureCompleted ? 'success' : 'info'" size="small">
            {{ milestoneSummary.finalClosureCompleted ? '是' : '否' }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>

      <el-form v-if="queryParams.projectId" :inline="true" class="mb-2">
        <el-form-item label="名称">
          <el-input v-model="filters.milestoneName" placeholder="模糊" clearable style="width: 160px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="节点类型">
          <el-select v-model="filters.milestoneType" placeholder="全部" clearable style="width: 150px">
            <el-option v-for="d in rpm_milestone_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filters.milestoneStatus" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="d in rpm_milestone_status" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="报告周期">
          <el-input v-model="filters.reportPeriod" placeholder="如 2024-03" clearable style="width: 130px" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleSearch">搜索</el-button>
          <el-button icon="Refresh" @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>

      <el-row v-if="queryParams.projectId" :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:milestone:add']" type="primary" plain icon="Plus" :disabled="!canEdit" @click="handleAdd">新增</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:milestone:edit']" type="success" plain icon="Edit" :disabled="!canEdit || single" @click="handleUpdate()"
            >修改</el-button
          >
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:milestone:remove']" type="danger" plain icon="Delete" :disabled="!canEdit || multiple" @click="handleDelete()"
            >删除</el-button
          >
        </el-col>
      </el-row>

      <el-empty v-if="!queryParams.projectId" description="请先选择项目" />
      <template v-else>
        <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="节点类型" prop="milestoneType" width="130">
            <template #default="scope">
              <dict-tag v-if="scope.row.milestoneType" :options="rpm_milestone_type" :value="scope.row.milestoneType" />
              <span v-else>—</span>
            </template>
          </el-table-column>
          <el-table-column label="里程碑/材料名称" prop="milestoneName" min-width="160" show-overflow-tooltip />
          <el-table-column label="报告周期" prop="reportPeriod" width="120" show-overflow-tooltip />
          <el-table-column label="状态" prop="milestoneStatus" width="100">
            <template #default="scope">
              <dict-tag :options="rpm_milestone_status" :value="scope.row.milestoneStatus" />
            </template>
          </el-table-column>
          <el-table-column label="计划日期" prop="planDate" width="110" />
          <el-table-column label="实际日期" prop="actualDate" width="110" />
          <el-table-column label="材料" min-width="100">
            <template #default="scope">
              <el-link v-if="scope.row.documentUrl" :href="scope.row.documentUrl" target="_blank" type="primary">外链</el-link>
              <el-tag v-if="scope.row.attachmentOssIds" size="small" class="ml-1" type="info">附件</el-tag>
              <span v-if="!scope.row.documentUrl && !scope.row.attachmentOssIds">—</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="scope">
              <el-button v-hasPermi="['rpm:milestone:edit']" link type="primary" :disabled="!canEdit" @click="handleUpdate(scope.row)"
                >修改</el-button
              >
              <el-button v-hasPermi="['rpm:milestone:remove']" link type="danger" :disabled="!canEdit" @click="handleDelete(scope.row)"
                >删除</el-button
              >
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
      </template>
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="720px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="节点类型" prop="milestoneType">
          <el-select v-model="form.milestoneType" clearable placeholder="可选，便于归类检索" style="width: 100%">
            <el-option v-for="d in rpm_milestone_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称" prop="milestoneName">
          <el-input v-model="form.milestoneName" maxlength="200" show-word-limit placeholder="如：2024年3月月度科研报告、中期验收意见表" />
        </el-form-item>
        <el-form-item label="报告周期/期次" prop="reportPeriod">
          <el-input v-model="form.reportPeriod" maxlength="64" show-word-limit placeholder="如：2024-03、2024-W12、2024年上半年" />
        </el-form-item>
        <el-form-item label="描述" prop="milestoneDesc">
          <el-input
            v-model="form.milestoneDesc"
            type="textarea"
            :rows="2"
            maxlength="1000"
            show-word-limit
            placeholder="主要内容、提交对象、批复情况等"
          />
        </el-form-item>
        <el-form-item label="状态" prop="milestoneStatus">
          <el-select v-model="form.milestoneStatus" style="width: 100%">
            <el-option v-for="d in rpm_milestone_status" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划日期" prop="planDate">
          <el-date-picker v-model="form.planDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" placeholder="计划提交或计划节点日期" />
        </el-form-item>
        <el-form-item label="实际日期" prop="actualDate">
          <el-date-picker v-model="form.actualDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" placeholder="状态为「已完成」时填写" />
        </el-form-item>
        <el-form-item label="完成说明" prop="completionNote">
          <el-input v-model="form.completionNote" type="textarea" :rows="2" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item label="文档外链" prop="documentUrl">
          <el-input v-model="form.documentUrl" maxlength="500" show-word-limit placeholder="可填网盘、/wiki、制度库等链接" />
        </el-form-item>
        <el-form-item label="附件" prop="attachmentOssIds">
          <FileUpload v-model="form.attachmentOssIds" :limit="5" :file-size="20" />
        </el-form-item>
        <el-form-item label="排序" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" controls-position="right" style="width: 160px" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="buttonLoading" type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="dialog.visible = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmProjectMilestone" lang="ts">
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  addProjectMilestone,
  delProjectMilestone,
  getMilestoneSummary,
  getProjectMilestone,
  listProjectMilestone,
  ProjectMilestoneForm,
  ProjectMilestoneSummaryVO,
  ProjectMilestoneVO,
  updateProjectMilestone
} from '@/api/rpm/project/milestone';

const route = useRoute();
const router = useRouter();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_milestone_status, rpm_milestone_type } = toRefs<any>(proxy?.useDict('rpm_milestone_status', 'rpm_milestone_type'));

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const milestoneSummary = ref<ProjectMilestoneSummaryVO | null>(null);
const dataList = ref<ProjectMilestoneVO[]>([]);
const loading = ref(false);
const buttonLoading = ref(false);
const total = ref(0);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
/** 已选项目即可维护里程碑（含已结题/归档项目的补录） */
const canEdit = computed(() => queryParams.projectId != null && queryParams.projectId !== '');
const formRef = ref<ElFormInstance>();

const dialog = reactive<DialogOption>({ visible: false, title: '' });

const filters = reactive({
  milestoneName: '',
  milestoneType: '',
  milestoneStatus: '',
  reportPeriod: ''
});

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
});

const initForm: ProjectMilestoneForm = {
  milestoneId: undefined,
  projectId: undefined,
  milestoneName: undefined,
  milestoneDesc: undefined,
  milestoneType: undefined,
  reportPeriod: undefined,
  milestoneStatus: '0',
  planDate: undefined,
  actualDate: undefined,
  completionNote: undefined,
  documentUrl: undefined,
  attachmentOssIds: undefined,
  sortOrder: 0,
  remark: undefined
};

const form = ref<ProjectMilestoneForm>({ ...initForm });

const rules = {
  milestoneName: [{ required: true, message: '名称不能为空', trigger: 'blur' }],
  documentUrl: [{ max: 500, message: '外链长度不能超过 500', trigger: 'blur' }]
};

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 200,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_IN_RESEARCH_MODULES
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const buildListQuery = () => {
  const q: Record<string, unknown> = {
    projectId: queryParams.projectId,
    pageNum: queryParams.pageNum,
    pageSize: queryParams.pageSize
  };
  if (filters.milestoneName?.trim()) {
    q.milestoneName = filters.milestoneName.trim();
  }
  if (filters.milestoneType) {
    q.milestoneType = filters.milestoneType;
  }
  if (filters.milestoneStatus) {
    q.milestoneStatus = filters.milestoneStatus;
  }
  if (filters.reportPeriod?.trim()) {
    q.reportPeriod = filters.reportPeriod.trim();
  }
  return q;
};

const loadSummary = async () => {
  if (!queryParams.projectId) {
    milestoneSummary.value = null;
    return;
  }
  try {
    const res = await getMilestoneSummary(queryParams.projectId);
    milestoneSummary.value = res.data || null;
  } catch {
    milestoneSummary.value = null;
  }
};

const getList = async () => {
  if (!queryParams.projectId) return;
  loading.value = true;
  try {
    const res = await listProjectMilestone(buildListQuery());
    dataList.value = res.rows || [];
    total.value = res.total || 0;
    await loadSummary();
  } finally {
    loading.value = false;
  }
};

const handleSearch = () => {
  queryParams.pageNum = 1;
  getList();
};

const resetFilters = () => {
  filters.milestoneName = '';
  filters.milestoneType = '';
  filters.milestoneStatus = '';
  filters.reportPeriod = '';
  handleSearch();
};

const handleProjectChange = async () => {
  queryParams.pageNum = 1;
  if (!queryParams.projectId) {
    dataList.value = [];
    total.value = 0;
    milestoneSummary.value = null;
    filters.milestoneName = '';
    filters.milestoneType = '';
    filters.milestoneStatus = '';
    filters.reportPeriod = '';
    return;
  }
  resetFilters();
};

const handleSelectionChange = (selection: ProjectMilestoneVO[]) => {
  ids.value = selection.map((r) => r.milestoneId!);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const resetForm = () => {
  form.value = { ...initForm, projectId: queryParams.projectId, milestoneStatus: '0', sortOrder: 0 };
  formRef.value?.resetFields();
};

const handleAdd = () => {
  resetForm();
  dialog.visible = true;
  dialog.title = '新增进度记录';
};

const handleUpdate = async (row?: ProjectMilestoneVO) => {
  resetForm();
  const id = row?.milestoneId ?? ids.value[0];
  const res = await getProjectMilestone(id);
  Object.assign(form.value, res.data);
  if (form.value.sortOrder === undefined || form.value.sortOrder === null) {
    form.value.sortOrder = 0;
  }
  dialog.visible = true;
  dialog.title = '修改进度记录';
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid || !queryParams.projectId) return;
    buttonLoading.value = true;
    try {
      form.value.projectId = queryParams.projectId;
      if (form.value.milestoneId) {
        await updateProjectMilestone(form.value);
        proxy?.$modal.msgSuccess('修改成功');
      } else {
        await addProjectMilestone(form.value);
        proxy?.$modal.msgSuccess('新增成功');
      }
      dialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handleDelete = async (row?: ProjectMilestoneVO) => {
  const _ids = row?.milestoneId ?? ids.value;
  await proxy?.$modal.confirm('是否确认删除？');
  await delProjectMilestone(_ids);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};

const openProjectProgressDetail = () => {
  if (!queryParams.projectId) return;
  router.push({ path: '/rpm/milestoneDetail', query: { projectId: String(queryParams.projectId) } });
};

onMounted(async () => {
  await loadProjectOptions();
  const qid = route.query.projectId as string | undefined;
  if (qid) {
    const n = Number(qid);
    if (Number.isFinite(n) && n > 0) {
      queryParams.projectId = n;
      queryParams.pageNum = 1;
      await getList();
    }
  }
});
</script>
