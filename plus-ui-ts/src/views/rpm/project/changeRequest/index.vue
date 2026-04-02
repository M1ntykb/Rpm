<template>
  <div class="p-2">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>项目字段变更申请</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            placeholder="选择项目（含待审批；提交仍须满足在研等业务规则）"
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
        title="用于发起字段级变更申请（预算总额、负责人、承担部门、计划截止日期、任务安排）。审批通过后自动写入项目字段并留痕到变更履历。"
      />

      <el-row v-if="queryParams.projectId" :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:changeReq:add']" type="primary" plain icon="Plus" @click="openSubmit">提交申请</el-button>
        </el-col>
      </el-row>

      <el-empty v-if="!queryParams.projectId" description="请先选择项目" />
      <template v-else>
        <el-table v-loading="loading" border :data="dataList">
          <el-table-column label="标题" prop="changeTitle" min-width="220" show-overflow-tooltip />
          <el-table-column label="申请说明" prop="changeContent" min-width="180" show-overflow-tooltip />
          <el-table-column label="申请状态" prop="changeStatus" width="110">
            <template #default="scope">
              <el-tag v-if="scope.row.changeStatus === 'APPROVING'" type="warning">待审批</el-tag>
              <el-tag v-else-if="scope.row.changeStatus === 'APPROVED'" type="success">已通过</el-tag>
              <el-tag v-else-if="scope.row.changeStatus === 'REJECTED'" type="danger">已驳回</el-tag>
              <span v-else>{{ scope.row.changeStatus }}</span>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" prop="applyTime" width="170" />
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="scope">
              <el-button v-hasPermi="['rpm:changeReq:query']" link type="primary" @click="openDetail(scope.row)">详情</el-button>
              <el-button
                v-if="scope.row.changeStatus === 'APPROVING'"
                v-hasPermi="['rpm:changeReq:approve']"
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

    <el-dialog v-model="submitDialog.visible" title="提交字段变更申请" width="680px" append-to-body destroy-on-close>
      <el-form ref="submitRef" :model="submitForm" :rules="submitRules" label-width="130px">
        <el-form-item label="申请说明" prop="changeContent">
          <el-input v-model="submitForm.changeContent" type="textarea" :rows="3" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item label="目标负责人ID">
          <el-input-number v-model="submitForm.targetLeaderUserId" :min="1" controls-position="right" style="width: 220px" />
        </el-form-item>
        <el-form-item label="目标承担部门ID">
          <el-input-number v-model="submitForm.targetUndertakingDeptId" :min="1" controls-position="right" style="width: 220px" />
        </el-form-item>
        <el-form-item label="目标计划截止日期">
          <el-date-picker v-model="submitForm.targetPlanEndDate" type="date" value-format="YYYY-MM-DD" style="width: 220px" />
        </el-form-item>
        <el-form-item label="目标预算总额(元)">
          <el-input-number v-model="submitForm.targetTotalBudgetAmount" :min="0" :precision="2" controls-position="right" style="width: 220px" />
        </el-form-item>
        <el-form-item label="目标任务安排">
          <el-input v-model="submitForm.targetProgressPlan" type="textarea" :rows="3" maxlength="4000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="submitLoading" type="primary" @click="doSubmit">提 交</el-button>
        <el-button @click="submitDialog.visible = false">取 消</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="approveDialog.visible" title="字段变更审批" width="480px" append-to-body destroy-on-close>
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

    <el-dialog v-model="detailDialog.visible" title="申请详情" width="760px" append-to-body destroy-on-close>
      <el-descriptions v-if="detailRow" :column="1" border size="small">
        <el-descriptions-item label="标题">{{ detailRow.changeTitle || '—' }}</el-descriptions-item>
        <el-descriptions-item label="申请说明">{{ detailRow.changeContent || '—' }}</el-descriptions-item>
        <el-descriptions-item label="变更前快照">
          <pre class="snapshot-pre">{{ detailRow.beforeSnapshot || '—' }}</pre>
        </el-descriptions-item>
        <el-descriptions-item label="变更后快照">
          <pre class="snapshot-pre">{{ detailRow.afterSnapshot || '—' }}</pre>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailDialog.visible = false">关 闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmProjectChangeRequest" lang="ts">
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  approveProjectChangeRequest,
  getProjectChangeRequest,
  listProjectChangeRequest,
  ProjectChangeApproveForm,
  ProjectChangeRequestForm,
  ProjectChangeRequestVO,
  submitProjectChangeRequest
} from '@/api/rpm/project/changeRequest';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const dataList = ref<ProjectChangeRequestVO[]>([]);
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
const detailDialog = reactive({ visible: false });
const detailRow = ref<ProjectChangeRequestVO>();

const submitForm = reactive<ProjectChangeRequestForm>({
  projectId: undefined,
  changeContent: undefined,
  targetLeaderUserId: undefined,
  targetUndertakingDeptId: undefined,
  targetPlanEndDate: undefined,
  targetTotalBudgetAmount: undefined,
  targetProgressPlan: undefined
});

const submitRules = {
  changeContent: [{ required: true, message: '请填写申请说明', trigger: 'blur' }]
};

const approveForm = reactive({
  changeId: undefined as string | number | undefined,
  approved: true,
  approveRemark: undefined
});

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 200,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL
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
    const res = await listProjectChangeRequest({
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
  submitForm.changeContent = undefined;
  submitForm.targetLeaderUserId = undefined;
  submitForm.targetUndertakingDeptId = undefined;
  submitForm.targetPlanEndDate = undefined;
  submitForm.targetTotalBudgetAmount = undefined;
  submitForm.targetProgressPlan = undefined;
  submitDialog.visible = true;
  nextTick(() => submitRef.value?.resetFields());
};

const doSubmit = () => {
  submitRef.value?.validate(async (valid: boolean) => {
    if (!valid || !queryParams.projectId) return;
    submitLoading.value = true;
    try {
      submitForm.projectId = queryParams.projectId;
      await submitProjectChangeRequest(submitForm);
      proxy?.$modal.msgSuccess('提交成功');
      submitDialog.visible = false;
      await getList();
    } finally {
      submitLoading.value = false;
    }
  });
};

const openApprove = (row: ProjectChangeRequestVO) => {
  approveForm.changeId = row.changeId!;
  approveForm.approved = true;
  approveForm.approveRemark = undefined;
  approveDialog.visible = true;
};

const doApprove = async () => {
  if (!approveForm.changeId) return;
  approveLoading.value = true;
  try {
    await approveProjectChangeRequest({
      changeId: approveForm.changeId as string | number,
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

const openDetail = async (row: ProjectChangeRequestVO) => {
  const res = await getProjectChangeRequest(row.changeId!);
  detailRow.value = res.data;
  detailDialog.visible = true;
};

onMounted(loadProjectOptions);
</script>

<style scoped>
.snapshot-pre {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
