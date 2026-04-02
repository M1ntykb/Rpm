<template>
  <div class="p-2">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>项目材料</span>
          <el-select v-model="queryParams.projectId" filterable clearable placeholder="选择项目" style="width: 360px" @change="handleProjectChange">
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <el-row v-if="queryParams.projectId" :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:projectFile:add']" type="primary" plain icon="Plus" @click="handleAdd">上传材料</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:projectFile:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()"
            >修改</el-button
          >
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:projectFile:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()"
            >删除</el-button
          >
        </el-col>
      </el-row>

      <el-empty v-if="!queryParams.projectId" description="请先选择项目" />
      <template v-else>
        <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="材料类型" prop="docTypeName" min-width="160" show-overflow-tooltip />
          <el-table-column label="文件名" prop="fileName" min-width="180" show-overflow-tooltip />
          <el-table-column label="文件" min-width="120">
            <template #default="scope">
              <el-link v-if="scope.row.ossUrl" type="primary" :href="scope.row.ossUrl" target="_blank">下载/打开</el-link>
              <span v-else class="text-gray-400">—</span>
            </template>
          </el-table-column>
          <el-table-column label="上传时间" prop="createTime" width="165" />
          <el-table-column label="备注" prop="remark" min-width="120" show-overflow-tooltip />
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="scope">
              <el-button v-hasPermi="['rpm:projectFile:edit']" link type="primary" @click="handleUpdate(scope.row)">修改</el-button>
              <el-button v-hasPermi="['rpm:projectFile:remove']" link type="danger" @click="handleDelete(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
      </template>
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="560px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="材料类型" prop="docTypeId">
          <el-select v-model="form.docTypeId" placeholder="请选择" filterable style="width: 100%">
            <el-option-group v-for="g in docTypeGroups" :key="g.label" :label="g.label">
              <el-option v-for="t in g.options" :key="t.docTypeId" :label="t.typeName || t.typeCode || String(t.docTypeId)" :value="t.docTypeId!" />
            </el-option-group>
          </el-select>
        </el-form-item>
        <el-form-item label="文件" required>
          <FileUpload v-model="ossIdStr" :limit="1" :file-size="50" />
        </el-form-item>
        <el-form-item label="文件名说明" prop="fileName">
          <el-input v-model="form.fileName" maxlength="500" show-word-limit placeholder="可选，默认可从上传文件带出" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="buttonLoading" type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="dialog.visible = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmProjectFile" lang="ts">
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  addProjectFile,
  delProjectFile,
  getProjectFile,
  listProjectDocTypes,
  listProjectFile,
  ProjectDocTypeVO,
  ProjectFileForm,
  ProjectFileVO,
  updateProjectFile
} from '@/api/rpm/project/projectFile';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const docTypeOptions = ref<ProjectDocTypeVO[]>([]);
const dataList = ref<ProjectFileVO[]>([]);
const loading = ref(false);
const buttonLoading = ref(false);
const total = ref(0);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
/** file-upload 绑定为 OSS id 字符串（单文件） */
const ossIdStr = ref<string | number | object | Array<string | number | object>>('');

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
});

const initForm: ProjectFileForm = {
  fileId: undefined,
  projectId: undefined,
  docTypeId: undefined,
  ossId: undefined,
  fileName: undefined,
  remark: undefined
};

const form = ref<ProjectFileForm>({ ...initForm });

const rules = {
  docTypeId: [{ required: true, message: '请选择材料类型', trigger: 'change' }]
};

/** 与设计图材料阶段一致：立项 / 执行 / 验收结题 / 通用 */
const BIZ_PHASE_ORDER = ['APPLY', 'EXECUTE', 'ACCEPTANCE', 'COMMON'] as const;
const BIZ_PHASE_LABEL: Record<string, string> = {
  APPLY: '立项阶段',
  EXECUTE: '执行阶段',
  ACCEPTANCE: '验收与结题',
  COMMON: '通用'
};

const sortDocTypes = (a: ProjectDocTypeVO, b: ProjectDocTypeVO) => {
  const sa = a.sortOrder ?? 9999;
  const sb = b.sortOrder ?? 9999;
  if (sa !== sb) return sa - sb;
  return String(a.docTypeId ?? '').localeCompare(String(b.docTypeId ?? ''));
};

const docTypeGroups = computed(() => {
  const list = docTypeOptions.value || [];
  const byPhase = new Map<string, ProjectDocTypeVO[]>();
  for (const t of list) {
    const raw = t.bizPhase?.trim();
    const phase = raw && raw.length > 0 ? raw : '_OTHER';
    if (!byPhase.has(phase)) {
      byPhase.set(phase, []);
    }
    byPhase.get(phase)!.push(t);
  }
  const groups: { label: string; options: ProjectDocTypeVO[] }[] = [];
  for (const ph of BIZ_PHASE_ORDER) {
    const opts = byPhase.get(ph);
    if (opts?.length) {
      groups.push({
        label: BIZ_PHASE_LABEL[ph] ?? ph,
        options: [...opts].sort(sortDocTypes)
      });
      byPhase.delete(ph);
    }
  }
  const rest = [...byPhase.keys()].sort();
  for (const k of rest) {
    const opts = byPhase.get(k)!;
    groups.push({
      label: k === '_OTHER' ? '未分类' : k,
      options: [...opts].sort(sortDocTypes)
    });
  }
  return groups;
});

const normalizeOssId = (raw: string | number | object | Array<string | number | object> | undefined): number | undefined => {
  if (raw === undefined || raw === null || raw === '') {
    return undefined;
  }
  if (Array.isArray(raw)) {
    if (!raw.length) return undefined;
    const first = raw[0];
    const n = typeof first === 'object' && first && 'ossId' in first ? Number((first as { ossId?: string | number }).ossId) : Number(first);
    return Number.isNaN(n) ? undefined : n;
  }
  if (typeof raw === 'object') {
    if ('ossId' in (raw as object)) {
      const n = Number((raw as { ossId?: string | number }).ossId);
      return Number.isNaN(n) ? undefined : n;
    }
    return undefined;
  }
  const s = String(raw).trim();
  if (!s) return undefined;
  const parts = s.split(',');
  const n = Number(parts[0]);
  return Number.isNaN(n) ? undefined : n;
};

const loadDocTypes = async () => {
  try {
    const res = (await listProjectDocTypes()) as { data?: ProjectDocTypeVO[] };
    docTypeOptions.value = res.data || [];
  } catch {
    docTypeOptions.value = [];
  }
};

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 400,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_IN_RESEARCH_MODULES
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
    const res = (await listProjectFile({
      projectId: queryParams.projectId,
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    })) as { rows?: ProjectFileVO[]; total?: number };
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

const handleSelectionChange = (selection: ProjectFileVO[]) => {
  ids.value = selection.map((r) => r.fileId!);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const resetForm = () => {
  form.value = { ...initForm, projectId: queryParams.projectId };
  ossIdStr.value = '';
  formRef.value?.resetFields();
};

const handleAdd = () => {
  resetForm();
  dialog.visible = true;
  dialog.title = '上传项目材料';
};

const handleUpdate = async (row?: ProjectFileVO) => {
  resetForm();
  const id = row?.fileId ?? ids.value[0];
  const res = (await getProjectFile(id)) as { data?: ProjectFileForm };
  Object.assign(form.value, res.data || {});
  ossIdStr.value = form.value.ossId != null ? String(form.value.ossId) : '';
  dialog.visible = true;
  dialog.title = '修改项目材料';
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid || !queryParams.projectId) return;
    const oid = normalizeOssId(ossIdStr.value);
    if (oid == null) {
      proxy?.$modal.msgError('请上传文件');
      return;
    }
    buttonLoading.value = true;
    try {
      form.value.projectId = queryParams.projectId;
      form.value.ossId = oid;
      if (form.value.fileId) {
        await updateProjectFile(form.value);
        proxy?.$modal.msgSuccess('修改成功');
      } else {
        await addProjectFile(form.value);
        proxy?.$modal.msgSuccess('上传成功');
      }
      dialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handleDelete = async (row?: ProjectFileVO) => {
  const _ids = row?.fileId ?? ids.value;
  await proxy?.$modal.confirm('是否确认删除该材料记录？');
  await delProjectFile(_ids);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};

onMounted(async () => {
  await loadDocTypes();
  await loadProjectOptions();
  const q = route.query.projectId;
  if (q) {
    const id = Array.isArray(q) ? q[0] : q;
    queryParams.projectId = id as string | number;
    await getList();
  }
});
</script>
