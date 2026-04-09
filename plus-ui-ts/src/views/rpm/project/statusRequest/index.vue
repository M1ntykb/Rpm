<template>
  <div class="p-2">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>项目状态变更申请</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            placeholder="选择项目（非草稿、非结题/归档；目标状态不可选筹备/立项审批中）"
            style="width: 360px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <el-alert
        type="info"
        :closable="false"
        show-icon
        class="mb-3"
        title="非草稿且未结题/归档的项目均可发起（含筹备、立项审批中、变更审批中等）。目标状态不可选「筹备」「立项审批中」。每次仅可有一条待审批申请；审批由科研管理员办理，通过后写入项目状态履历。"
      />

      <el-row v-if="queryParams.projectId" :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:statusReq:add']" type="primary" plain icon="Plus" @click="openSubmit">提交申请</el-button>
        </el-col>
      </el-row>

      <el-empty v-if="!queryParams.projectId" description="请先选择项目" />
      <template v-else>
        <el-table v-loading="loading" border :data="dataList">
          <el-table-column label="目标状态" prop="toProjectStatus" width="120">
            <template #default="scope">
              <dict-tag :options="rpm_project_status" :value="scope.row.toProjectStatus" />
            </template>
          </el-table-column>
          <el-table-column label="原状态快照" prop="fromProjectStatus" width="120">
            <template #default="scope">
              <dict-tag :options="rpm_project_status" :value="scope.row.fromProjectStatus" />
            </template>
          </el-table-column>
          <el-table-column label="申请说明" prop="applyReason" min-width="200" show-overflow-tooltip />
          <el-table-column label="申请状态" prop="requestStatus" width="110">
            <template #default="scope">
              <el-tag v-if="scope.row.requestStatus === 'SUBMITTED'" type="warning">待审批</el-tag>
              <el-tag v-else-if="scope.row.requestStatus === 'APPROVED'" type="success">已通过</el-tag>
              <el-tag v-else-if="scope.row.requestStatus === 'REJECTED'" type="danger">已驳回</el-tag>
              <span v-else>{{ scope.row.requestStatus }}</span>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" prop="submitTime" width="170" />
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="scope">
              <el-button
                v-if="scope.row.requestStatus === 'SUBMITTED'"
                v-hasPermi="['rpm:statusReq:approve']"
                link
                type="primary"
                @click="openApprove(scope.row)"
                >审批</el-button
              >
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
      </template>
    </el-card>

    <el-dialog v-model="submitDialog.visible" title="提交状态变更申请" width="520px" append-to-body destroy-on-close>
      <el-form ref="submitRef" :model="submitForm" :rules="submitRules" label-width="110px">
        <el-form-item label="目标状态" prop="toProjectStatus">
          <el-select v-model="submitForm.toProjectStatus" placeholder="选择与当前状态匹配的目标（不含筹备/立项审批中）" style="width: 100%">
            <el-option v-for="d in targetProjectStatusOptions" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="申请说明" prop="applyReason">
          <el-input v-model="submitForm.applyReason" type="textarea" :rows="4" maxlength="2000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="submitLoading" type="primary" @click="doSubmit">提 交</el-button>
        <el-button @click="submitDialog.visible = false">取 消</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="approveDialog.visible" title="状态变更审批" width="480px" append-to-body destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="结论">
          <el-radio-group v-model="approveForm.approved">
            <el-radio :label="true">通过</el-radio>
            <el-radio :label="false">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审批意见">
          <el-input v-model="approveForm.approveRemark" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="approveLoading" type="primary" @click="doApprove">确 定</el-button>
        <el-button @click="approveDialog.visible = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmProjectStatusRequest" lang="ts">
import { listProject } from '@/api/rpm/project';
import {
  RPM_PROJECT_STATUS_FORBIDDEN_STATUS_REQUEST_TARGET,
  RPM_PROJECT_STATUS_STATUS_REQUEST_DROPDOWN
} from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { approveStatusRequest, listStatusRequest, StatusRequestForm, StatusRequestVO, submitStatusRequest } from '@/api/rpm/project/statusRequest';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_project_status } = toRefs<any>(proxy?.useDict('rpm_project_status'));

const forbiddenTargetSet = new Set<string>(RPM_PROJECT_STATUS_FORBIDDEN_STATUS_REQUEST_TARGET);

const targetProjectStatusOptions = computed(() => {
  const opts = (rpm_project_status.value || []) as { label: string; value: string }[];
  return opts.filter((d) => d.value && !forbiddenTargetSet.has(String(d.value)));
});

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const dataList = ref<StatusRequestVO[]>([]);
const loading = ref(false);
const total = ref(0);
const submitLoading = ref(false);
const approveLoading = ref(false);
const submitRef = ref<ElFormInstance>();

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
});

const submitDialog = reactive({ visible: false });
const approveDialog = reactive({ visible: false });

const submitForm = reactive<StatusRequestForm>({
  projectId: undefined,
  toProjectStatus: undefined,
  applyReason: undefined
});

const submitRules = {
  toProjectStatus: [{ required: true, message: '请选择目标状态', trigger: 'change' }],
  applyReason: [{ required: true, message: '请填写申请说明', trigger: 'blur' }]
};

const approveForm = reactive({
  requestId: undefined as string | number | undefined,
  approved: true,
  approveRemark: undefined as string | undefined
});

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 200,
    applyStatusNe: '0',
    projectStatusIn: RPM_PROJECT_STATUS_STATUS_REQUEST_DROPDOWN
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const getList = async () => {
  if (!queryParams.projectId) return;
  loading.value = true;
  try {
    const res = await listStatusRequest({
      projectId: queryParams.projectId,
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    });
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
  getList();
};

const openSubmit = () => {
  submitForm.projectId = queryParams.projectId;
  submitForm.toProjectStatus = undefined;
  submitForm.applyReason = undefined;
  submitDialog.visible = true;
  nextTick(() => submitRef.value?.resetFields());
};

const doSubmit = () => {
  submitRef.value?.validate(async (valid: boolean) => {
    if (!valid || !queryParams.projectId) return;
    submitLoading.value = true;
    try {
      submitForm.projectId = queryParams.projectId;
      await submitStatusRequest(submitForm);
      proxy?.$modal.msgSuccess('提交成功');
      submitDialog.visible = false;
      await getList();
    } finally {
      submitLoading.value = false;
    }
  });
};

const openApprove = (row: StatusRequestVO) => {
  approveForm.requestId = row.requestId;
  approveForm.approved = true;
  approveForm.approveRemark = undefined;
  approveDialog.visible = true;
};

const doApprove = async () => {
  if (!approveForm.requestId) return;
  approveLoading.value = true;
  try {
    await approveStatusRequest({
      requestId: approveForm.requestId,
      approved: approveForm.approved,
      approveRemark: approveForm.approveRemark
    });
    proxy?.$modal.msgSuccess('已处理');
    approveDialog.visible = false;
    await getList();
  } finally {
    approveLoading.value = false;
  }
};

onMounted(loadProjectOptions);
</script>
