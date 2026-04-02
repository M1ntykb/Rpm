<template>
  <div class="p-2">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>月度 / 阶段填报</span>
          <el-select v-model="queryParams.projectId" filterable clearable placeholder="选择项目" style="width: 380px" @change="handleProjectChange">
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <el-alert
        type="info"
        :closable="false"
        show-icon
        class="mb-3"
        title="项目下拉包含筹备、待审批、在研、暂停、待验收等未结题项目；已完结、结题或归档的项目不在此列表中。"
      />

      <el-row v-if="queryParams.projectId" :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:periodRecord:add']" type="primary" plain icon="Plus" @click="handleAdd">新增填报</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:periodRecord:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()"
            >修改</el-button
          >
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:periodRecord:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()"
            >删除</el-button
          >
        </el-col>
      </el-row>

      <el-empty v-if="!queryParams.projectId" description="请先选择项目" />
      <template v-else>
        <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="类型" prop="recordMode" width="100">
            <template #default="scope">
              <dict-tag :options="rpm_period_record_mode" :value="scope.row.recordMode" />
            </template>
          </el-table-column>
          <el-table-column label="归属年月" prop="bizYearMonth" width="110" />
          <el-table-column label="阶段名称" prop="phaseName" min-width="140" show-overflow-tooltip />
          <el-table-column label="填报日期" prop="reportDate" width="120" />
          <el-table-column label="进展摘要" prop="progressSummary" min-width="200" show-overflow-tooltip />
          <el-table-column label="填写时间" prop="createTime" width="165" />
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="scope">
              <el-button v-hasPermi="['rpm:periodRecord:edit']" link type="primary" @click="handleUpdate(scope.row)">修改</el-button>
              <el-button v-hasPermi="['rpm:periodRecord:remove']" link type="danger" @click="handleDelete(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
      </template>
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="640px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="填报类型" prop="recordMode">
          <el-select v-model="form.recordMode" placeholder="请选择" style="width: 100%" @change="onModeChange">
            <el-option v-for="d in rpm_period_record_mode" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.recordMode === 'MONTHLY'" label="归属年月" prop="bizYearMonth">
          <el-date-picker v-model="form.bizYearMonth" type="month" value-format="YYYY-MM" placeholder="选择自然月" style="width: 100%" />
        </el-form-item>
        <el-form-item v-if="form.recordMode === 'PHASE'" label="阶段名称" prop="phaseName">
          <el-input v-model="form.phaseName" maxlength="200" show-word-limit placeholder="如：中期检查、年度总结" />
        </el-form-item>
        <el-form-item label="填报日期" prop="reportDate">
          <el-date-picker v-model="form.reportDate" type="date" value-format="YYYY-MM-DD" placeholder="可选" style="width: 100%" />
        </el-form-item>
        <el-form-item label="进展与问题" prop="progressSummary">
          <el-input
            v-model="form.progressSummary"
            type="textarea"
            :rows="4"
            maxlength="4000"
            show-word-limit
            placeholder="阶段性成果、问题与下步计划"
          />
        </el-form-item>
        <el-form-item label="设备使用情况" prop="equipmentUsage">
          <el-input v-model="form.equipmentUsage" type="textarea" :rows="2" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item label="人员投入说明" prop="personnelNote">
          <el-input v-model="form.personnelNote" type="textarea" :rows="2" maxlength="2000" show-word-limit />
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

<script setup name="RpmPeriodRecord" lang="ts">
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  addPeriodRecord,
  delPeriodRecord,
  getPeriodRecord,
  listPeriodRecord,
  PeriodRecordForm,
  PeriodRecordVO,
  updatePeriodRecord
} from '@/api/rpm/project/periodRecord';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();
const { rpm_period_record_mode } = toRefs<any>(proxy?.useDict('rpm_period_record_mode'));

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const dataList = ref<PeriodRecordVO[]>([]);
const loading = ref(false);
const buttonLoading = ref(false);
const total = ref(0);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
});

const initForm: PeriodRecordForm = {
  recordId: undefined,
  projectId: undefined,
  recordMode: 'MONTHLY',
  bizYearMonth: undefined,
  phaseName: undefined,
  reportDate: undefined,
  progressSummary: undefined,
  equipmentUsage: undefined,
  personnelNote: undefined,
  remark: undefined
};

const form = ref<PeriodRecordForm>({ ...initForm });

const rules = {
  recordMode: [{ required: true, message: '请选择填报类型', trigger: 'change' }],
  bizYearMonth: [
    {
      validator: (_r: unknown, _v: unknown, cb: (e?: Error) => void) => {
        if (form.value.recordMode === 'MONTHLY' && !form.value.bizYearMonth) {
          cb(new Error('请选择归属年月'));
          return;
        }
        cb();
      },
      trigger: 'change'
    }
  ],
  phaseName: [
    {
      validator: (_r: unknown, _v: unknown, cb: (e?: Error) => void) => {
        if (form.value.recordMode === 'PHASE' && !form.value.phaseName?.trim()) {
          cb(new Error('请填写阶段名称'));
          return;
        }
        cb();
      },
      trigger: 'blur'
    }
  ]
};

const onModeChange = () => {
  if (form.value.recordMode === 'MONTHLY') {
    form.value.phaseName = undefined;
  } else {
    form.value.bizYearMonth = undefined;
  }
};

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 400,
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
    const res = (await listPeriodRecord({
      projectId: queryParams.projectId,
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    })) as { rows?: PeriodRecordVO[]; total?: number };
    dataList.value = res.rows || [];
    total.value = res.total ?? 0;
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
  getList();
};

const handleSelectionChange = (selection: PeriodRecordVO[]) => {
  ids.value = selection.map((r) => r.recordId!);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const resetForm = () => {
  form.value = { ...initForm, projectId: queryParams.projectId };
  formRef.value?.resetFields();
};

const handleAdd = () => {
  resetForm();
  dialog.visible = true;
  dialog.title = '新增填报';
};

const handleUpdate = async (row?: PeriodRecordVO) => {
  resetForm();
  const id = row?.recordId ?? ids.value[0];
  const res = (await getPeriodRecord(id)) as { data?: PeriodRecordForm };
  Object.assign(form.value, res.data || {});
  dialog.visible = true;
  dialog.title = '修改填报';
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid || !queryParams.projectId) return;
    buttonLoading.value = true;
    try {
      form.value.projectId = queryParams.projectId;
      if (form.value.recordMode === 'PHASE') {
        form.value.bizYearMonth = undefined;
      }
      if (form.value.recordMode === 'MONTHLY') {
        form.value.phaseName = undefined;
      }
      if (form.value.recordId) {
        await updatePeriodRecord(form.value);
        proxy?.$modal.msgSuccess('修改成功');
      } else {
        await addPeriodRecord(form.value);
        proxy?.$modal.msgSuccess('保存成功');
      }
      dialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handleDelete = async (row?: PeriodRecordVO) => {
  const _ids = row?.recordId ?? ids.value;
  await proxy?.$modal.confirm('是否确认删除该填报记录？');
  await delPeriodRecord(_ids);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};

onMounted(async () => {
  await loadProjectOptions();
  const q = route.query.projectId;
  if (q) {
    const id = Array.isArray(q) ? q[0] : q;
    const inList = projectOptions.value.some((o) => String(o.value) === String(id));
    if (inList) {
      queryParams.projectId = id as string | number;
      await getList();
    } else if (id != null && String(id) !== '') {
      proxy?.$modal.msgWarning('该项目不在填报范围内（通常已结题或已归档），请从列表中选择在研项目');
    }
  }
});
</script>
