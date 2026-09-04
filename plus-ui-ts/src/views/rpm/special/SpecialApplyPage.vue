<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>{{ title }}</template>
      <el-alert class="mb-3" type="info" show-icon :closable="false" :title="hint" />
      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="[addPerm]" type="primary" plain icon="Plus" @click="handleAdd">{{
            t('projectApply.actions.addDraft')
          }}</el-button>
        </el-col>
      </el-row>
      <el-table v-loading="loading" border :data="dataList">
        <el-table-column :label="t('projectApply.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('projectApply.tableColumns.projectName')" prop="projectName" min-width="180" show-overflow-tooltip />
        <el-table-column :label="t('projectApply.tableColumns.applyStatus')" prop="applyStatus" width="100" align="center">
          <template #default="scope">
            <dict-tag :options="rpm_apply_status" :value="scope.row.applyStatus" />
          </template>
        </el-table-column>
        <el-table-column :label="t('projectApply.tableColumns.projectStatus')" prop="projectStatus" width="110" align="center">
          <template #default="scope">
            <dict-tag :options="rpm_project_status" :value="scope.row.projectStatus" />
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowTaskWait.actions')" width="260" fixed="right">
          <template #default="scope">
            <el-button v-if="scope.row.editable" link type="primary" @click="handleUpdate(scope.row)">{{
              t('projectApply.actions.edit')
            }}</el-button>
            <el-button
              v-if="scope.row.editable && scope.row.applyStatus === '0'"
              v-hasPermi="['rpm:project:submitPre']"
              link
              type="success"
              @click="handleSubmitPre(scope.row)"
              >{{ t('projectApply.actions.submitPre') }}</el-button
            >
            <el-button
              v-if="scope.row.editable && scope.row.applyStatus === '1'"
              v-hasPermi="['rpm:project:submitFormal']"
              link
              type="success"
              @click="handleSubmitFormal(scope.row)"
              >{{ t('projectApply.actions.submitFormal') }}</el-button
            >
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="860px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="130px">
        <el-form-item :label="t('projectApply.form.projectName.label')" prop="projectName">
          <el-input v-model="form.projectName" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item :label="t('projectApply.form.plan.label')" prop="planId">
          <el-select v-model="form.planId" filterable :placeholder="t('projectApply.form.plan.placeholder')" style="width: 100%">
            <el-option v-for="p in planOptions" :key="p.planId" :label="`${p.planName}（${p.planYear}）`" :value="p.planId" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('projectApply.form.leaderUserId.label')" prop="leaderUserId">
          <el-select v-model="form.leaderUserId" filterable style="width: 100%">
            <el-option v-for="u in leaderOptions" :key="u.userId" :label="u.nickName" :value="u.userId" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('projectApply.form.undertakingDept.label')" prop="undertakingDeptId">
          <el-tree-select
            v-model="form.undertakingDeptId"
            :data="deptOptions"
            :props="{ value: 'id', label: 'label', children: 'children' } as any"
            value-key="id"
            check-strictly
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('projectApply.form.planStartDate.label')">
          <el-date-picker v-model="form.planStartDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="t('projectApply.form.planEndDate.label')">
          <el-date-picker v-model="form.planEndDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="t('projectApply.form.researchSummary.label')">
          <el-input v-model="form.researchSummary" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item :label="t('projectApply.form.expectedTarget.label')">
          <el-input v-model="form.expectedTarget" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item :label="t('projectApply.form.totalBudgetAmount.label')">
          <el-input-number v-model="form.totalBudgetAmount" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>

        <template v-if="kind === 'OPEN_TOPIC'">
          <el-form-item :label="t('rpmSpecial.openYear')">
            <el-input-number v-model="form.openExt!.openYear" :min="2000" :max="2100" style="width: 100%" />
          </el-form-item>
          <el-form-item :label="t('rpmSpecial.guideName')">
            <el-input v-model="form.openExt!.guideName" maxlength="200" />
          </el-form-item>
          <el-form-item :label="t('rpmSpecial.hostUnit')">
            <el-input v-model="form.openExt!.hostUnit" maxlength="200" />
          </el-form-item>
          <el-form-item :label="t('rpmSpecial.applicantOrg')">
            <el-input v-model="form.openExt!.applicantOrg" maxlength="200" />
          </el-form-item>
          <el-form-item :label="t('rpmSpecial.eligibilityNote')">
            <el-input v-model="form.openExt!.eligibilityNote" type="textarea" :rows="2" />
          </el-form-item>
        </template>
        <template v-else>
          <el-form-item :label="t('rpmSpecial.partnerOrgName')">
            <el-input v-model="form.coopExt!.partnerOrgName" maxlength="200" />
          </el-form-item>
          <el-form-item :label="t('rpmSpecial.partnerContact')">
            <el-input v-model="form.coopExt!.partnerContact" maxlength="100" />
          </el-form-item>
          <el-form-item :label="t('rpmSpecial.cooperationMode')">
            <el-select v-model="form.coopExt!.cooperationMode" style="width: 100%">
              <el-option v-for="d in rpm_coop_mode" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('rpmSpecial.ipArrangement')">
            <el-input v-model="form.coopExt!.ipArrangement" type="textarea" :rows="2" />
          </el-form-item>
          <el-form-item :label="t('rpmSpecial.selfFunding')">
            <el-input-number v-model="form.coopExt!.selfFunding" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
          <el-form-item :label="t('rpmSpecial.partnerFunding')">
            <el-input-number v-model="form.coopExt!.partnerFunding" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
        </template>

        <ApplyFormMembersSection
          v-model:member-list="form.memberList"
          :dept-options="deptOptions"
          :default-dept-id="form.undertakingDeptId"
        />
        <el-form-item :label="t('projectApply.form.applyAttachment.label')">
          <FileUpload v-model="form.applyAttachmentOssIds" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">{{ t('common.save') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { addProject, getProject, listProject, submitFormalApply, submitPreApply, updateProject } from '@/api/rpm/project';
import { listPublishedApplyPlans } from '@/api/rpm/apply/plan';
import type { ApplyPlanOption } from '@/api/rpm/apply/plan/types';
import type { ProjectForm, ProjectVO } from '@/api/rpm/project/types';
import { deptTreeSelect, listUserByDeptId } from '@/api/system/user';
import type { DeptTreeVO } from '@/api/system/dept/types';
import type { UserVO } from '@/api/system/user/types';
import FileUpload from '@/components/FileUpload/index.vue';
import ApplyFormMembersSection from '@/views/rpm/project/components/ApplyFormMembersSection.vue';
import { useI18n } from 'vue-i18n';

const props = defineProps<{
  kind: 'OPEN_TOPIC' | 'COOP_RD';
}>();

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { rpm_apply_status, rpm_project_status, rpm_coop_mode } = toRefs<any>(
  proxy?.useDict('rpm_apply_status', 'rpm_project_status', 'rpm_coop_mode')
);

const title = computed(() => (props.kind === 'OPEN_TOPIC' ? t('rpmSpecial.openApplyTitle') : t('rpmSpecial.coopApplyTitle')));
const hint = computed(() => (props.kind === 'OPEN_TOPIC' ? t('rpmSpecial.openHint') : t('rpmSpecial.coopHint')));
const addPerm = computed(() => (props.kind === 'OPEN_TOPIC' ? 'rpm:openTopic:add' : 'rpm:coopRd:add'));
const planPurpose = computed(() => props.kind);

const loading = ref(false);
const saving = ref(false);
const total = ref(0);
const dataList = ref<ProjectVO[]>([]);
const planOptions = ref<ApplyPlanOption[]>([]);
const deptOptions = ref<DeptTreeVO[]>([]);
const leaderOptions = ref<UserVO[]>([]);
const formRef = ref<ElFormInstance>();
const dialog = reactive({ visible: false, title: '' });
const queryParams = reactive({ pageNum: 1, pageSize: 10, projectKind: props.kind });
const form = ref<ProjectForm>({
  projectKind: props.kind,
  projectCategory: 'O',
  memberList: [],
  openExt: {},
  coopExt: {}
});

const rules = computed(() => ({
  projectName: [{ required: true, message: t('projectApply.validation.projectNameRequired'), trigger: 'blur' }]
}));

const getList = async () => {
  loading.value = true;
  try {
    const res = await listProject(queryParams);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const loadMeta = async () => {
  const [plans, depts] = await Promise.all([listPublishedApplyPlans(planPurpose.value), deptTreeSelect()]);
  planOptions.value = plans.data || [];
  deptOptions.value = depts.data || [];
};

const loadLeaders = async (deptId?: string | number) => {
  if (!deptId) {
    leaderOptions.value = [];
    return;
  }
  const res = await listUserByDeptId(deptId);
  leaderOptions.value = res.data || [];
};

const resetForm = () => {
  form.value = {
    projectKind: props.kind,
    projectCategory: 'O',
    memberList: [],
    openExt: {},
    coopExt: {},
    totalBudgetAmount: 0
  };
};

const handleAdd = async () => {
  resetForm();
  await loadMeta();
  dialog.title = t('projectApply.dialog.titleDraft');
  dialog.visible = true;
};

const handleUpdate = async (row: ProjectVO) => {
  const res = await getProject(row.projectId!);
  form.value = {
    ...res.data,
    projectKind: props.kind,
    projectCategory: 'O',
    openExt: res.data.openExt || {},
    coopExt: res.data.coopExt || {},
    memberList: res.data.memberList || []
  };
  await loadMeta();
  await loadLeaders(form.value.undertakingDeptId);
  dialog.title = t('projectApply.dialog.titleFormal');
  dialog.visible = true;
};

const submitForm = async () => {
  await formRef.value?.validate();
  saving.value = true;
  try {
    const payload: ProjectForm = {
      ...form.value,
      projectKind: props.kind,
      projectCategory: 'O'
    };
    if (payload.projectId) {
      await updateProject(payload);
    } else {
      await addProject(payload);
    }
    proxy?.$modal.msgSuccess(t('common.saveSuccess') || '保存成功');
    dialog.visible = false;
    await getList();
  } finally {
    saving.value = false;
  }
};

const handleSubmitPre = async (row: ProjectVO) => {
  await proxy?.$modal.confirm(t('projectApply.modal.confirm.submitPre', { projectName: row.projectName }));
  await submitPreApply(row.projectId!);
  proxy?.$modal.msgSuccess(t('projectApply.modal.success.submitPre'));
  await getList();
};

const handleSubmitFormal = async (row: ProjectVO) => {
  await proxy?.$modal.confirm(t('projectApply.modal.confirm.submitFormal', { projectName: row.projectName }));
  await submitFormalApply(row.projectId!);
  proxy?.$modal.msgSuccess(t('projectApply.modal.success.submitFormal'));
  await getList();
};

watch(
  () => form.value.undertakingDeptId,
  (id) => {
    void loadLeaders(id);
  }
);

onMounted(() => {
  void getList();
});
</script>
