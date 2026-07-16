<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmAchievement.title') }}</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.filterProjectOptional')"
            style="width: 320px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <el-alert
        v-if="!queryParams.projectId"
        type="info"
        :closable="false"
        show-icon
        class="mb-3"
        :title="t('rpmAchievementCollection.portfolioOverviewHint')"
      />

      <div v-if="queryParams.projectId && achievementStats" class="mb-3 flex flex-wrap items-center gap-2">
        <span class="text-gray-600">{{ t('rpmAchievement.summaryTitle') }}</span>
        <el-tag type="primary" effect="plain">{{ t('rpmAchievement.totalCount') }} {{ achievementStats.totalCount ?? 0 }}</el-tag>
        <template v-for="tc in achievementStats.byType || []" :key="tc.achvType || ''">
          <dict-tag :options="rpm_achv_type" :value="tc.achvType" />
          <span class="text-gray-500">× {{ tc.count ?? 0 }}</span>
        </template>
      </div>

      <div v-else-if="portfolioSummary?.stats" class="mb-3 flex flex-wrap items-center gap-2">
        <span class="text-gray-600">{{ t('rpmAchievement.summaryTitle') }}</span>
        <el-tag type="primary" effect="plain">{{ t('rpmAchievement.totalCount') }} {{ portfolioSummary.stats.totalCount ?? 0 }}</el-tag>
        <template v-for="tc in portfolioSummary.stats.byType || []" :key="tc.achvType || ''">
          <dict-tag :options="rpm_achv_type" :value="tc.achvType" />
          <span class="text-gray-500">× {{ tc.count ?? 0 }}</span>
        </template>
      </div>

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:achievement:add']" type="primary" plain icon="Plus" @click="handleAdd">{{
            t('workflowProcessDefinition.add')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:achievement:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">{{
            t('workflowProcessDefinition.edit')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:achievement:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">{{
            t('workflowProcessDefinition.delete')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button
            v-hasPermi="['rpm:achievement:export']"
            type="warning"
            plain
            icon="Download"
            :disabled="!queryParams.projectId"
            @click="handleExportCollection"
            >{{ t('rpmAchievement.exportCollection') }}</el-button
          >
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:achievementCollection:query']" type="primary" plain @click="goAchievementCollection">{{
            t('rpmAchievement.goCollection')
          }}</el-button>
        </el-col>
      </el-row>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmAchievement.achvTitle')" prop="achvTitle" min-width="180" show-overflow-tooltip />
        <el-table-column :label="t('rpmAchievement.achvType')" prop="achvType" width="120">
          <template #default="scope">
            <dict-tag :options="rpm_achv_type" :value="scope.row.achvType" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmAchievement.achvNo')" prop="achvNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('rpmAchievement.publishDate')" prop="publishDate" width="120" />
        <el-table-column :label="t('rpmAchievement.portalStatus')" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.isPublished === '1'" type="success" size="small">{{ t('rpmAchievement.published') }}</el-tag>
            <el-tag v-else type="info" size="small">{{ t('rpmAchievement.unpublished') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowTaskWait.actions')" width="200" fixed="right">
          <template #default="scope">
            <el-button
              v-if="scope.row.isPublished !== '1'"
              v-hasPermi="['rpm:achievement:publish']"
              link
              type="warning"
              @click="handlePublish(scope.row)"
              >{{ t('rpmAchievement.publish') }}</el-button
            >
            <el-button v-hasPermi="['rpm:achievement:edit']" link type="primary" @click="handleUpdate(scope.row)">{{
              t('workflowProcessDefinition.edit')
            }}</el-button>
            <el-button v-hasPermi="['rpm:achievement:remove']" link type="danger" @click="handleDelete(scope.row)">{{
              t('workflowProcessDefinition.delete')
            }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.achievementId"
          :title="row.achvTitle"
          :subtitle="row.achvNo || row.projectNo"
          :fields="[
            { label: t('projectManage.tableColumns.projectName'), value: row.projectName },
            { label: t('rpmAchievement.achvType'), value: dictLabel(rpm_achv_type, row.achvType) },
            { label: t('rpmAchievement.publishDate'), value: row.publishDate },
            { label: t('projectManage.tableColumns.projectNo'), value: row.projectNo }
          ]"
        >
          <template #status>
            <el-tag v-if="row.isPublished === '1'" type="success" size="small">{{ t('rpmAchievement.published') }}</el-tag>
            <el-tag v-else type="info" size="small">{{ t('rpmAchievement.unpublished') }}</el-tag>
          </template>
          <template #actions>
            <el-button
              v-if="row.isPublished !== '1'"
              v-hasPermi="['rpm:achievement:publish']"
              link
              type="warning"
              size="small"
              @click="handlePublish(row)"
            >
              {{ t('rpmAchievement.publish') }}
            </el-button>
            <el-button v-hasPermi="['rpm:achievement:edit']" link type="primary" size="small" @click="handleUpdate(row)">
              {{ t('workflowProcessDefinition.edit') }}
            </el-button>
            <el-button v-hasPermi="['rpm:achievement:remove']" link type="danger" size="small" @click="handleDelete(row)">
              {{ t('workflowProcessDefinition.delete') }}
            </el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="640px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item v-if="!queryParams.projectId" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select
            v-model="form.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.validationProjectRequired')"
            style="width: 100%"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmAchievement.achvType')" prop="achvType">
          <el-select v-model="form.achvType" style="width: 100%">
            <el-option v-for="d in rpm_achv_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmAchievement.achvTitle')" prop="achvTitle">
          <el-input v-model="form.achvTitle" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item :label="t('rpmAchievement.achvNoShort')" prop="achvNo">
          <el-input v-model="form.achvNo" maxlength="128" />
        </el-form-item>
        <el-form-item :label="t('rpmAchievement.achvLevel')" prop="achvLevel">
          <el-input v-model="form.achvLevel" maxlength="64" />
        </el-form-item>
        <el-form-item :label="t('rpmAchievement.publishOrg')" prop="publishOrg">
          <el-input v-model="form.publishOrg" maxlength="200" />
        </el-form-item>
        <el-form-item :label="t('rpmAchievement.publishDate')" prop="publishDate">
          <el-date-picker v-model="form.publishDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="t('rpmAchievement.authors')" prop="authors">
          <el-input v-model="form.authors" type="textarea" :rows="2" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item :label="t('workflowSpel.remark')" prop="remark">
          <el-input v-model="form.remark" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="buttonLoading" type="primary" @click="submitForm">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
        <el-button @click="dialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmProjectAchievement" lang="ts">
import { useI18n } from 'vue-i18n';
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
  publishAchievement,
  updateAchievement
} from '@/api/rpm/project/achievement';
import { AchievementCollectionSummaryVO, getAchievementCollectionPortfolioSummary } from '@/api/rpm/project/achievementCollection';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { rpm_achv_type } = toRefs<any>(proxy?.useDict('rpm_achv_type'));
const route = useRoute();
const router = useRouter();

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const dictLabel = (options: Array<{ label: string; value: string | number }> | undefined, value?: string | number | null) => {
  if (value === undefined || value === null || value === '') return undefined;
  const hit = (options || []).find((d) => String(d.value) === String(value));
  return hit?.label ?? String(value);
};

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const achievementStats = ref<AchievementStatsVO | null>(null);
/** 未选项目时与成果归集同一套跨项目汇总（需具备 achievementCollection:query 时由接口返回；无权限则静默为空） */
const portfolioSummary = ref<AchievementCollectionSummaryVO | null>(null);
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
  achvType: [{ required: true, message: t('rpmAchievement.validationTypeRequired'), trigger: 'change' }],
  achvTitle: [{ required: true, message: t('rpmAchievement.validationTitleRequired'), trigger: 'blur' }]
}));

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
  if (queryParams.projectId) {
    portfolioSummary.value = null;
    try {
      const res = await getAchievementStats(queryParams.projectId);
      achievementStats.value = res.data || null;
    } catch {
      achievementStats.value = null;
    }
    return;
  }
  achievementStats.value = null;
  try {
    const res = await getAchievementCollectionPortfolioSummary();
    portfolioSummary.value = res.data || null;
  } catch {
    portfolioSummary.value = null;
  }
};

const goAchievementCollection = () => {
  router.push({ path: '/rpm/achv/achievementCollection' });
};

const getList = async () => {
  loading.value = true;
  try {
    const params: Record<string, unknown> = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    };
    if (queryParams.projectId != null && queryParams.projectId !== '') {
      params.projectId = queryParams.projectId;
    }
    const res = await listAchievement(params);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
    await loadStats();
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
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
  dialog.title = t('rpmAchievement.dialogAdd');
};

const handleUpdate = async (row?: AchievementVO) => {
  resetForm();
  const id = row?.achievementId ?? ids.value[0];
  const res = await getAchievement(id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = t('rpmAchievement.dialogEdit');
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const effectivePid = queryParams.projectId ?? form.value.projectId;
    if (effectivePid === undefined || effectivePid === null || effectivePid === '') return;
    buttonLoading.value = true;
    try {
      form.value.projectId = effectivePid;
      if (form.value.achievementId) {
        await updateAchievement(form.value);
        proxy?.$modal.msgSuccess(t('rpmMilestone.updateSuccess'));
      } else {
        await addAchievement(form.value);
        proxy?.$modal.msgSuccess(t('rpmMilestone.addSuccess'));
      }
      dialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handlePublish = async (row: AchievementVO) => {
  await proxy?.$modal.confirm(t('rpmAchievement.publishConfirm', { title: row.achvTitle || '' }));
  await publishAchievement(row.achievementId!);
  proxy?.$modal.msgSuccess(t('rpmAchievement.publishSuccess'));
  await getList();
};

const handleDelete = async (row?: AchievementVO) => {
  const _ids = row?.achievementId ?? ids.value;
  await proxy?.$modal.confirm(t('rpmMilestone.deleteConfirm'));
  await delAchievement(_ids);
  proxy?.$modal.msgSuccess(t('rpmMilestone.deleteSuccess'));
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
    if (id != null && String(id) !== '') {
      queryParams.projectId = id as string | number;
    }
  }
  await getList();
});
</script>
