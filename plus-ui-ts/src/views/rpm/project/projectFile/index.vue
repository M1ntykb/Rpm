<template>
  <div :class="embedded ? 'project-workspace-embedded' : 'page-container'">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmProjectFile.title') }}</span>
          <el-select
            v-if="!boundProject"
            v-model="queryParams.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.filterProjectOptional')"
            style="width: 360px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <feature-hint v-if="!queryParams.projectId" storage-key="rpm-projectFile-portfolio" :title="t('rpmProjectFile.portfolioOverviewHint')" />
      <div v-if="!queryParams.projectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="goProjectManage">{{
          t('rpmProjectFile.goProjectManage')
        }}</el-button>
        <el-button v-hasPermi="['rpm:processRecord:query']" type="primary" plain @click="goProcessTrace">{{
          t('rpmProjectFile.goProcessTrace')
        }}</el-button>
      </div>

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:projectFile:add']" type="primary" plain icon="Plus" @click="handleAdd">{{
            t('rpmProjectFile.uploadMaterial')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:projectFile:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">{{
            t('workflowProcessDefinition.edit')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:projectFile:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">{{
            t('workflowProcessDefinition.delete')
          }}</el-button>
        </el-col>
      </el-row>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmProjectFile.docType')" prop="docTypeName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmProjectFile.fileName')" prop="fileName" min-width="180" show-overflow-tooltip />
        <el-table-column :label="t('rpmProjectFile.file')" min-width="200">
          <template #default="scope">
            <template v-if="scope.row.ossId">
              <el-button v-if="canPreviewRow(scope.row)" link type="primary" @click="handlePreview(scope.row)">{{ t('upload.preview') }}</el-button>
              <el-link v-if="scope.row.ossUrl" type="primary" :href="scope.row.ossUrl" target="_blank" class="ml-2">{{
                t('rpmProjectFile.downloadOpen')
              }}</el-link>
            </template>
            <span v-else class="text-gray-400">{{ t('rpmWorkflowHandle.empty') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmProjectFile.uploadTime')" prop="createTime" width="165" />
        <el-table-column :label="t('workflowSpel.remark')" prop="remark" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('workflowTaskWait.actions')" width="140" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['rpm:projectFile:edit']" link type="primary" @click="handleUpdate(scope.row)">{{
              t('workflowProcessDefinition.edit')
            }}</el-button>
            <el-button v-hasPermi="['rpm:projectFile:remove']" link type="danger" @click="handleDelete(scope.row)">{{
              t('workflowProcessDefinition.delete')
            }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.fileId"
          :title="row.fileName"
          :subtitle="row.projectNo"
          :fields="[
            { label: t('projectManage.tableColumns.projectName'), value: row.projectName },
            { label: t('rpmProjectFile.docType'), value: row.docTypeName },
            { label: t('rpmProjectFile.uploadTime'), value: row.createTime },
            { label: t('workflowSpel.remark'), value: row.remark }
          ]"
        >
          <template #actions>
            <el-button v-if="row.ossId && canPreviewRow(row)" link type="primary" size="small" @click="handlePreview(row)">
              {{ t('upload.preview') }}
            </el-button>
            <el-link v-if="row.ossId && row.ossUrl" type="primary" :href="row.ossUrl" target="_blank" class="text-sm">
              {{ t('rpmProjectFile.downloadOpen') }}
            </el-link>
            <el-button v-hasPermi="['rpm:projectFile:edit']" link type="primary" size="small" @click="handleUpdate(row)">
              {{ t('workflowProcessDefinition.edit') }}
            </el-button>
            <el-button v-hasPermi="['rpm:projectFile:remove']" link type="danger" size="small" @click="handleDelete(row)">
              {{ t('workflowProcessDefinition.delete') }}
            </el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="560px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item v-if="!queryParams.projectId" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select v-model="form.projectId" filterable clearable :placeholder="t('rpmCommon.validationProjectRequired')" style="width: 100%">
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmProjectFile.docType')" prop="docTypeId">
          <el-select v-model="form.docTypeId" :placeholder="t('workflowProcessComponents.selectPh')" filterable style="width: 100%">
            <el-option-group v-for="g in docTypeGroups" :key="g.label" :label="g.label">
              <el-option v-for="t in g.options" :key="t.docTypeId" :label="t.typeName || t.typeCode || String(t.docTypeId)" :value="t.docTypeId!" />
            </el-option-group>
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmProjectFile.file')" required>
          <FileUpload v-model="ossIdStr" :upload-url="rpmOssUploadUrl" :data="rpmOssData" :limit="1" :file-size="50" />
        </el-form-item>
        <el-form-item :label="t('rpmProjectFile.fileNameDesc')" prop="fileName">
          <el-input v-model="form.fileName" maxlength="500" show-word-limit :placeholder="t('rpmProjectFile.fileNameDescPh')" />
        </el-form-item>
        <el-form-item :label="t('workflowSpel.remark')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="buttonLoading" type="primary" @click="submitForm">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
        <el-button @click="dialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmProjectFile" lang="ts">
import { useI18n } from 'vue-i18n';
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
  ProjectFileQuery,
  ProjectFileVO,
  updateProjectFile
} from '@/api/rpm/project/projectFile';
import { isPreviewableFileName, isPreviewEnabled, openFilePreview } from '@/utils/filePreview';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { applyRouteProjectIdToQuery } from '@/utils/rpm/resolveRouteQueryId';
import { resolveWorkspaceProjectId, type ProjectWorkspaceKey } from '@/utils/rpm/projectWorkspace';

const props = withDefaults(defineProps<{ projectId?: string | number; embedded?: boolean }>(), { embedded: false });
const emit = defineEmits<{
  (e: 'changed'): void;
  (e: 'navigate', target: ProjectWorkspaceKey): void;
}>();
const boundProject = computed(() => props.embedded || props.projectId != null);

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const route = useRoute();
const router = useRouter();

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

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
/** file-upload 绑定为 OSS id 字符串（单文件，Long 保真） */
const ossIdStr = ref<string>('');

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: resolveWorkspaceProjectId(props.projectId, undefined) as string | number | undefined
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

const effectiveProjectId = computed(() => queryParams.projectId ?? form.value.projectId);
const rpmOssUploadUrl = computed(() => (effectiveProjectId.value ? import.meta.env.VITE_APP_BASE_API + '/rpm/oss/upload' : ''));
const rpmOssData = computed(() => {
  if (!effectiveProjectId.value) {
    return {};
  }
  const payload: { projectId: string | number; docTypeId?: string | number } = {
    projectId: effectiveProjectId.value
  };
  if (form.value.docTypeId != null && form.value.docTypeId !== '') {
    payload.docTypeId = form.value.docTypeId;
  }
  return payload;
});

const rules = computed(() => ({
  projectId: [
    {
      validator: (_r: unknown, _v: unknown, cb: (e?: Error) => void) => {
        if (!queryParams.projectId && (form.value.projectId === undefined || form.value.projectId === null || form.value.projectId === '')) {
          cb(new Error(t('rpmCommon.validationProjectRequired')));
          return;
        }
        cb();
      },
      trigger: 'change'
    }
  ],
  docTypeId: [{ required: true, message: t('rpmProjectFile.validationDocTypeRequired'), trigger: 'change' }]
}));

/** 与设计图材料阶段一致：立项 / 执行 / 验收结题 / 通用 */
const BIZ_PHASE_ORDER = ['APPLY', 'EXECUTE', 'ACCEPTANCE', 'COMMON'] as const;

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
        label: t(`rpmProjectFile.phase.${ph}`),
        options: [...opts].sort(sortDocTypes)
      });
      byPhase.delete(ph);
    }
  }
  const rest = [...byPhase.keys()].sort();
  for (const k of rest) {
    const opts = byPhase.get(k)!;
    groups.push({
      label: k === '_OTHER' ? t('rpmProjectFile.phase.OTHER') : k,
      options: [...opts].sort(sortDocTypes)
    });
  }
  return groups;
});

const pickOssIdString = (value: unknown): string | undefined => {
  if (value === undefined || value === null || value === '') return undefined;
  if (typeof value === 'object' && value && 'ossId' in value) {
    const oid = (value as { ossId?: string | number }).ossId;
    if (oid === undefined || oid === null || oid === '') return undefined;
    return String(oid);
  }
  const s = String(value).trim();
  if (!s) return undefined;
  return s.split(',')[0]?.trim() || undefined;
};

/** 雪花 ossId 保持字符串，避免 Number() 精度丢失 */
const normalizeOssId = (raw: string | number | object | Array<string | number | object> | undefined): string | undefined => {
  if (raw === undefined || raw === null || raw === '') {
    return undefined;
  }
  if (Array.isArray(raw)) {
    if (!raw.length) return undefined;
    return pickOssIdString(raw[0]);
  }
  return pickOssIdString(raw);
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
  if (boundProject.value && !resolveWorkspaceProjectId(props.projectId, undefined)) {
    dataList.value = [];
    total.value = 0;
    return;
  }
  loading.value = true;
  try {
    const q: ProjectFileQuery = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    };
    if (queryParams.projectId != null && queryParams.projectId !== '') {
      q.projectId = queryParams.projectId;
    }
    const res = (await listProjectFile(q)) as { rows?: ProjectFileVO[]; total?: number };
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

const goProjectManage = () => {
  router.push({ path: '/rpm/execution/projectManage' });
};

const goProcessTrace = () => {
  if (props.embedded) {
    emit('navigate', 'processTrace');
    return;
  }
  const query: Record<string, string> = {};
  const pid = queryParams.projectId;
  if (pid !== undefined && pid !== null && pid !== '') {
    query.projectId = String(pid);
  }
  router.push({ path: '/rpm/execution/processTrace', query });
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
  dialog.title = t('rpmProjectFile.dialogAdd');
};

const handleUpdate = async (row?: ProjectFileVO) => {
  resetForm();
  const id = row?.fileId ?? ids.value[0];
  const res = (await getProjectFile(id)) as { data?: ProjectFileForm };
  Object.assign(form.value, res.data || {});
  ossIdStr.value = form.value.ossId != null ? String(form.value.ossId) : '';
  dialog.visible = true;
  dialog.title = t('rpmProjectFile.dialogEdit');
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const effectivePid = queryParams.projectId ?? form.value.projectId;
    if (effectivePid === undefined || effectivePid === null || effectivePid === '') return;
    const oid = normalizeOssId(ossIdStr.value);
    if (oid == null) {
      proxy?.$modal.msgError(t('rpmProjectFile.validationUploadRequired'));
      return;
    }
    buttonLoading.value = true;
    try {
      form.value.projectId = effectivePid;
      form.value.ossId = oid;
      if (form.value.fileId) {
        await updateProjectFile(form.value);
        proxy?.$modal.msgSuccess(t('rpmMilestone.updateSuccess'));
      } else {
        await addProjectFile(form.value);
        proxy?.$modal.msgSuccess(t('rpmProjectFile.uploadSuccess'));
      }
      dialog.visible = false;
      await getList();
      emit('changed');
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handleDelete = async (row?: ProjectFileVO) => {
  const _ids = row?.fileId ?? ids.value;
  await proxy?.$modal.confirm(t('rpmProjectFile.deleteConfirm'));
  await delProjectFile(_ids);
  proxy?.$modal.msgSuccess(t('rpmMilestone.deleteSuccess'));
  await getList();
  emit('changed');
};

const canPreviewRow = (row: ProjectFileVO) => {
  if (!isPreviewEnabled() || row.ossId == null) {
    return false;
  }
  return isPreviewableFileName(row.fileName || row.ossUrl || '');
};

const handlePreview = async (row: ProjectFileVO) => {
  if (row.ossId == null) {
    return;
  }
  await openFilePreview(row.ossId);
};

const applyProjectIdFromRoute = (): boolean =>
  applyRouteProjectIdToQuery(
    resolveWorkspaceProjectId(props.projectId, route.query.projectId, props.embedded),
    queryParams.projectId,
    (id) => {
      queryParams.projectId = id;
    },
    projectOptions.value
  );

onMounted(async () => {
  await loadDocTypes();
  if (!boundProject.value) await loadProjectOptions();
  applyProjectIdFromRoute();
  await getList();
});

watch(
  () => [props.projectId, boundProject.value ? undefined : route.query.projectId],
  async () => {
    if (boundProject.value && !resolveWorkspaceProjectId(props.projectId, undefined)) {
      queryParams.projectId = undefined;
      dataList.value = [];
      total.value = 0;
      return;
    }
    if (!applyProjectIdFromRoute()) {
      return;
    }
    queryParams.pageNum = 1;
    await getList();
  }
);
</script>
