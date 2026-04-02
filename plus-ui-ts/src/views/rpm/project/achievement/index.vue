<template>
  <div class="p-2">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>成果登记</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            placeholder="选择在研项目"
            style="width: 320px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <div v-if="queryParams.projectId && achievementStats" class="mb-3 flex flex-wrap items-center gap-2">
        <span class="text-gray-600">成果归集</span>
        <el-tag type="primary" effect="plain">合计 {{ achievementStats.totalCount ?? 0 }}</el-tag>
        <template v-for="t in achievementStats.byType || []" :key="t.achvType || ''">
          <dict-tag :options="rpm_achv_type" :value="t.achvType" />
          <span class="text-gray-500">× {{ t.count ?? 0 }}</span>
        </template>
      </div>

      <el-row v-if="queryParams.projectId" :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:achievement:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:achievement:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()"
            >修改</el-button
          >
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:achievement:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()"
            >删除</el-button
          >
        </el-col>
        <el-col :span="1.5">
          <el-button
            v-hasPermi="['rpm:achievement:export']"
            type="warning"
            plain
            icon="Download"
            :disabled="!queryParams.projectId"
            @click="handleExportCollection"
            >导出归集</el-button
          >
        </el-col>
      </el-row>

      <el-empty v-if="!queryParams.projectId" description="请先选择在研项目" />
      <template v-else>
        <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="成果名称" prop="achvTitle" min-width="180" show-overflow-tooltip />
          <el-table-column label="类型" prop="achvType" width="120">
            <template #default="scope">
              <dict-tag :options="rpm_achv_type" :value="scope.row.achvType" />
            </template>
          </el-table-column>
          <el-table-column label="登记号/编号" prop="achvNo" min-width="120" show-overflow-tooltip />
          <el-table-column label="发布日期" prop="publishDate" width="120" />
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="scope">
              <el-button v-hasPermi="['rpm:achievement:edit']" link type="primary" @click="handleUpdate(scope.row)">修改</el-button>
              <el-button v-hasPermi="['rpm:achievement:remove']" link type="danger" @click="handleDelete(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
      </template>
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="640px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="成果类型" prop="achvType">
          <el-select v-model="form.achvType" style="width: 100%">
            <el-option v-for="d in rpm_achv_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="成果名称" prop="achvTitle">
          <el-input v-model="form.achvTitle" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="登记号" prop="achvNo">
          <el-input v-model="form.achvNo" maxlength="128" />
        </el-form-item>
        <el-form-item label="级别" prop="achvLevel">
          <el-input v-model="form.achvLevel" maxlength="64" />
        </el-form-item>
        <el-form-item label="发表/授予单位" prop="publishOrg">
          <el-input v-model="form.publishOrg" maxlength="200" />
        </el-form-item>
        <el-form-item label="发布日期" prop="publishDate">
          <el-date-picker v-model="form.publishDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="作者" prop="authors">
          <el-input v-model="form.authors" type="textarea" :rows="2" maxlength="1000" show-word-limit />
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

<script setup name="RpmProjectAchievement" lang="ts">
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  AchievementForm,
  AchievementStatsVO,
  AchievementVO,
  addAchievement,
  delAchievement,
  getAchievement,
  getAchievementStats,
  listAchievement,
  updateAchievement
} from '@/api/rpm/project/achievement';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_achv_type } = toRefs<any>(proxy?.useDict('rpm_achv_type'));
const route = useRoute();

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const achievementStats = ref<AchievementStatsVO | null>(null);
const dataList = ref<AchievementVO[]>([]);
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

const initForm: AchievementForm = {
  achievementId: undefined,
  projectId: undefined,
  achvType: undefined,
  achvTitle: undefined,
  achvNo: undefined,
  achvLevel: undefined,
  publishOrg: undefined,
  publishDate: undefined,
  authors: undefined,
  remark: undefined
};

const form = ref<AchievementForm>({ ...initForm });

const rules = {
  achvType: [{ required: true, message: '类型不能为空', trigger: 'change' }],
  achvTitle: [{ required: true, message: '名称不能为空', trigger: 'blur' }]
};

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 300,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_IN_RESEARCH_MODULES
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const loadStats = async () => {
  if (!queryParams.projectId) {
    achievementStats.value = null;
    return;
  }
  try {
    const res = await getAchievementStats(queryParams.projectId);
    achievementStats.value = res.data || null;
  } catch {
    achievementStats.value = null;
  }
};

const getList = async () => {
  if (!queryParams.projectId) return;
  loading.value = true;
  try {
    const res = await listAchievement({
      projectId: queryParams.projectId,
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    });
    dataList.value = res.rows || [];
    total.value = res.total || 0;
    await loadStats();
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
  if (!queryParams.projectId) {
    achievementStats.value = null;
    dataList.value = [];
    total.value = 0;
    return;
  }
  getList();
};

const handleSelectionChange = (selection: AchievementVO[]) => {
  ids.value = selection.map((r) => r.achievementId!);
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
  dialog.title = '新增成果';
};

const handleUpdate = async (row?: AchievementVO) => {
  resetForm();
  const id = row?.achievementId ?? ids.value[0];
  const res = await getAchievement(id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = '修改成果';
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid || !queryParams.projectId) return;
    buttonLoading.value = true;
    try {
      form.value.projectId = queryParams.projectId;
      if (form.value.achievementId) {
        await updateAchievement(form.value);
        proxy?.$modal.msgSuccess('修改成功');
      } else {
        await addAchievement(form.value);
        proxy?.$modal.msgSuccess('新增成功');
      }
      dialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handleDelete = async (row?: AchievementVO) => {
  const _ids = row?.achievementId ?? ids.value;
  await proxy?.$modal.confirm('是否确认删除？');
  await delAchievement(_ids);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};

const handleExportCollection = () => {
  if (!queryParams.projectId) return;
  proxy?.download(
    '/rpm/project/achievement/export/' + queryParams.projectId,
    {},
    `rpm_achievement_collection_${queryParams.projectId}_${new Date().getTime()}.xlsx`
  );
};

onMounted(async () => {
  await loadProjectOptions();
  const q = route.query.projectId;
  if (q) {
    const id = Array.isArray(q) ? q[0] : q;
    queryParams.projectId = id as string | number;
    await getList();
  }
});
</script>
