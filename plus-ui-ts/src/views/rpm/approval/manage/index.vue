<template>
  <div class="p-2">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <div v-show="showSearch" class="mb-[10px]">
        <el-card shadow="hover">
          <el-form ref="queryFormRef" :model="queryParams" :inline="true">
            <el-form-item label="项目名称" prop="projectName">
              <el-input v-model="queryParams.projectName" placeholder="模糊查询" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="申报阶段" prop="applyStatusEq">
              <el-select v-model="queryParams.applyStatusEq" placeholder="全部" clearable>
                <el-option v-for="d in rpm_apply_status" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="审批状态" prop="approveStatusEq">
              <el-select v-model="queryParams.approveStatusEq" placeholder="全部" clearable>
                <el-option v-for="d in approveStatusOptions" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button v-hasPermi="['rpm:approval:query']" type="primary" icon="Search" @click="handleQuery">搜索</el-button>
              <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </div>
    </transition>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb8">
          <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
        </el-row>
      </template>

      <el-table v-loading="loading" border :data="dataList">
        <el-table-column label="项目编号" align="center" prop="projectNo" min-width="140" show-overflow-tooltip />
        <el-table-column label="项目名称" align="center" prop="projectName" min-width="180" show-overflow-tooltip />
        <el-table-column label="申报阶段" align="center" prop="applyStatus" width="100">
          <template #default="scope">
            <dict-tag :options="rpm_apply_status" :value="scope.row.applyStatus" />
          </template>
        </el-table-column>
        <el-table-column label="审批状态" align="center" prop="approveStatus" width="110">
          <template #default="scope">
            <el-tag :type="getApproveStatusTagType(scope.row.approveStatus)" effect="light">
              {{ getApproveStatusLabel(scope.row.approveStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="立项流程" align="center" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.applyStatus === '2' && scope.row.flowInstanceId" type="info" effect="plain">已发起</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="负责人" align="center" prop="leaderNickName" width="100" />
        <el-table-column label="承担部门" align="center" prop="undertakingDeptName" width="130" show-overflow-tooltip />
        <el-table-column label="提交时间" align="center" prop="formalApplyTime" width="170" />
        <el-table-column label="审批时间" align="center" prop="approvalTime" width="170" />
        <el-table-column label="操作" align="center" width="210" fixed="right">
          <template #default="scope">
            <el-space :size="8" wrap>
              <el-button v-hasPermi="['rpm:approval:query']" link type="primary" @click="handleOpenDetail(scope.row)">详情</el-button>
              <el-button v-hasPermi="['rpm:approval:query']" link type="info" @click="handleOpenHistory(scope.row)">审批记录</el-button>
              <el-button v-if="canApprove(scope.row)" v-hasPermi="['rpm:approval:approve']" link type="warning" @click="handleOpenApprove(scope.row)">
                审批
              </el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-drawer v-model="detailVisible" title="审批详情" size="50%" destroy-on-close>
      <el-alert
        v-if="detailData && detailData.applyStatus === '2' && detailData.flowInstanceId && !isSuperAdmin"
        type="warning"
        show-icon
        :closable="false"
        class="mb-3"
        title="该项目已发起立项工作流，请到「我的任务 → 我的待办」办理；超级管理员仍可使用本页「审批」兜底。"
      />
      <el-alert
        v-if="detailData && detailData.applyStatus === '2' && detailData.flowInstanceId && isSuperAdmin"
        type="info"
        show-icon
        :closable="false"
        class="mb-3"
        title="已关联流程实例，建议优先在流程中心办理；当前账号可使用本页兜底审批。"
      />
      <el-descriptions v-if="detailData" :column="2" border>
        <el-descriptions-item label="项目编号">{{ detailData.projectNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="项目名称">{{ detailData.projectName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="申报阶段">
          <dict-tag :options="rpm_apply_status" :value="detailData.applyStatus" />
        </el-descriptions-item>
        <el-descriptions-item label="项目状态">{{ detailData.projectStatus || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审批状态">{{ getApproveStatusLabel(detailData.approveStatus) }}</el-descriptions-item>
        <el-descriptions-item label="流程实例ID">{{ detailData.flowInstanceId || '-' }}</el-descriptions-item>
        <el-descriptions-item label="负责人">{{ detailData.leaderNickName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="承担部门">{{ detailData.undertakingDeptName || '-' }}</el-descriptions-item>
        <el-descriptions-item :span="2" label="综合审批意见">{{ detailData.approvalOpinion || '-' }}</el-descriptions-item>
        <el-descriptions-item :span="2" label="申报单位意见">{{ detailData.unitOpinion || '-' }}</el-descriptions-item>
        <el-descriptions-item :span="2" label="科技创新委员会（专家组）意见">{{ detailData.committeeOpinion || '-' }}</el-descriptions-item>
        <el-descriptions-item :span="2" label="科技创新委员会主任意见">{{ detailData.committeeDirectorOpinion || '-' }}</el-descriptions-item>
        <el-descriptions-item :span="2" label="备注">{{ detailData.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-drawer>

    <el-dialog v-model="approveDialog.visible" :title="approveDialog.title" width="760px" append-to-body destroy-on-close>
      <el-form ref="approveFormRef" :model="approveForm" :rules="approveRules" label-width="220px">
        <el-form-item label="审批结果" prop="approveResult">
          <el-radio-group v-model="approveForm.approveResult">
            <el-radio label="PASS">通过</el-radio>
            <el-radio label="REJECT">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="申报单位意见" prop="unitOpinion">
          <el-input v-model="approveForm.unitOpinion" type="textarea" :rows="3" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item label="科技创新委员会（专家组）意见" prop="committeeOpinion">
          <el-input v-model="approveForm.committeeOpinion" type="textarea" :rows="3" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item label="科技创新委员会主任意见" prop="committeeDirectorOpinion">
          <el-input v-model="approveForm.committeeDirectorOpinion" type="textarea" :rows="3" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item label="通用备注" prop="remark">
          <el-input v-model="approveForm.remark" type="textarea" :rows="3" maxlength="1000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :loading="buttonLoading" type="primary" @click="submitApprove">确 定</el-button>
          <el-button @click="approveDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <el-drawer v-model="historyVisible" title="审批记录" size="55%" destroy-on-close>
      <el-table v-loading="historyLoading" border :data="historyList" max-height="520">
        <el-table-column label="时间" prop="approvalTime" width="170" />
        <el-table-column label="阶段" prop="approvalStage" width="120">
          <template #default="scope">
            {{ formatApprovalStage(scope.row.approvalStage) }}
          </template>
        </el-table-column>
        <el-table-column label="结果" prop="approvalResult" width="90">
          <template #default="scope">
            {{ formatApprovalResult(scope.row.approvalResult) }}
          </template>
        </el-table-column>
        <el-table-column label="办理人" prop="approverNickName" width="100" />
        <el-table-column label="意见摘要" prop="approvalOpinion" min-width="200" show-overflow-tooltip />
      </el-table>
    </el-drawer>
  </div>
</template>

<script setup name="RpmApprovalManage" lang="ts">
import { getApprovalManageDetail, listApprovalHistory, listApprovalManage, submitApproval } from '@/api/rpm/approval/manage';
import type { ApprovalForm, ApprovalManageQuery, ApprovalManageVO, ProjectApprovalHistoryVO } from '@/api/rpm/approval/manage/types';
import { useUserStore } from '@/store/modules/user';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_apply_status } = toRefs<any>(proxy?.useDict('rpm_apply_status'));

const loading = ref(false);
const buttonLoading = ref(false);
const showSearch = ref(true);
const total = ref(0);
const dataList = ref<ApprovalManageVO[]>([]);
const detailVisible = ref(false);
const detailData = ref<ApprovalManageVO>();
const historyVisible = ref(false);
const historyLoading = ref(false);
const historyList = ref<ProjectApprovalHistoryVO[]>([]);

const isSuperAdmin = computed(() => (useUserStore().roles || []).includes('admin'));
const queryFormRef = ref<ElFormInstance>();
const approveFormRef = ref<ElFormInstance>();

const approveStatusOptions = [
  { label: '待审批', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' }
];

const approveDialog = reactive<DialogOption>({
  visible: false,
  title: '审批办理'
});

const initApprovalForm: ApprovalForm = {
  projectId: undefined,
  approveResult: 'PASS',
  unitOpinion: undefined,
  committeeOpinion: undefined,
  committeeDirectorOpinion: undefined,
  remark: undefined
};

const approveForm = ref<ApprovalForm>({ ...initApprovalForm });

const approveRules = {
  approveResult: [{ required: true, message: '请选择审批结果', trigger: 'change' }]
};

const getDefaultApplyStatusByRole = (): string | undefined => {
  const roles = useUserStore().roles || [];
  if (roles.includes('rpm_admin')) return '2';
  if (roles.includes('rpm_manager')) return '1';
  return undefined;
};

const queryParams = reactive<ApprovalManageQuery>({
  pageNum: 1,
  pageSize: 10,
  projectName: undefined,
  applyStatusEq: getDefaultApplyStatusByRole(),
  approveStatusEq: undefined
});

const getApproveStatusLabel = (status?: string) => {
  if (status === 'APPROVED') return '已通过';
  if (status === 'REJECTED') return '已驳回';
  return '待审批';
};

const getApproveStatusTagType = (status?: string) => {
  if (status === 'APPROVED') return 'success';
  if (status === 'REJECTED') return 'danger';
  return 'warning';
};

const canApprove = (row: ApprovalManageVO) => {
  if (row.approveStatus === 'APPROVED' || row.approveStatus === 'REJECTED') return false;
  if (row.applyStatus === '2' && row.flowInstanceId != null && row.flowInstanceId !== '' && !isSuperAdmin.value) return false;
  return true;
};

const formatApprovalStage = (stage?: string) => {
  if (stage === 'PRE_APPLY') return '预申报';
  if (stage === 'FORMAL_APPLY') return '正式申报';
  return stage || '-';
};

const formatApprovalResult = (r?: string) => {
  if (r === '1') return '通过';
  if (r === '2') return '驳回';
  if (r === '0') return '待处理';
  return r || '-';
};

const getList = async () => {
  loading.value = true;
  try {
    const res = await listApprovalManage(queryParams);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryFormRef.value?.resetFields();
  queryParams.applyStatusEq = getDefaultApplyStatusByRole();
  handleQuery();
};

const handleOpenDetail = async (row: ApprovalManageVO) => {
  const res = await getApprovalManageDetail(row.projectId as string | number);
  detailData.value = res.data;
  detailVisible.value = true;
};

const handleOpenHistory = async (row: ApprovalManageVO) => {
  historyVisible.value = true;
  historyLoading.value = true;
  historyList.value = [];
  try {
    const res = await listApprovalHistory(row.projectId as string | number);
    historyList.value = res.data || [];
  } finally {
    historyLoading.value = false;
  }
};

const handleOpenApprove = (row: ApprovalManageVO) => {
  approveForm.value = {
    ...initApprovalForm,
    projectId: row.projectId
  };
  approveDialog.visible = true;
  approveDialog.title = `审批办理 - ${row.projectName || ''}`;
};

const submitApprove = () => {
  approveFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    buttonLoading.value = true;
    try {
      await submitApproval(approveForm.value);
      proxy?.$modal.msgSuccess('审批提交成功');
      approveDialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

onMounted(() => {
  getList();
});
</script>
