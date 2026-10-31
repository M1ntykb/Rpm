<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmNotice.title') }}</span>
          <el-input
            v-model="queryParams.title"
            clearable
            :placeholder="t('rpmNotice.titlePh')"
            class="page-filter-select"
            @keyup.enter="handleQuery"
          />
          <el-select v-model="queryParams.status" clearable :placeholder="t('rpmNotice.status')" class="page-filter-select" @change="handleQuery">
            <el-option v-for="d in rpm_notice_status" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
          <el-button type="primary" icon="Search" @click="handleQuery">{{ t('common.search') }}</el-button>
          <el-button icon="Refresh" @click="resetQuery">{{ t('common.reset') }}</el-button>
        </div>
      </template>

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:notice:add']" type="primary" plain icon="Plus" @click="handleAdd">{{ t('common.add') }}</el-button>
        </el-col>
        <el-col v-if="!isMobile" :span="1.5">
          <el-button v-hasPermi="['rpm:notice:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">{{
            t('common.edit')
          }}</el-button>
        </el-col>
        <el-col v-if="!isMobile" :span="1.5">
          <el-button v-hasPermi="['rpm:notice:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">{{
            t('common.delete')
          }}</el-button>
        </el-col>
      </el-row>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column :label="t('rpmNotice.titleCol')" prop="title" min-width="180" show-overflow-tooltip />
        <el-table-column :label="t('rpmNotice.type')" prop="noticeType" width="100">
          <template #default="scope">
            <dict-tag :options="rpm_notice_type" :value="scope.row.noticeType" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmNotice.status')" prop="status" width="100">
          <template #default="scope">
            <dict-tag :options="rpm_notice_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmNotice.publishTime')" prop="publishTime" width="170" />
        <el-table-column :label="t('workflowTaskWait.actions')" width="220" fixed="right">
          <template #default="scope">
            <el-button
              v-hasPermi="['rpm:notice:edit']"
              link
              type="primary"
              :disabled="scope.row.status === 'PUBLISHED'"
              @click="handleUpdate(scope.row)"
              >{{ t('common.edit') }}</el-button
            >
            <el-button
              v-if="scope.row.status !== 'PUBLISHED'"
              v-hasPermi="['rpm:notice:publish']"
              link
              type="success"
              @click="handlePublish(scope.row)"
              >{{ t('rpmNotice.publish') }}</el-button
            >
            <el-button
              v-if="scope.row.status === 'PUBLISHED'"
              v-hasPermi="['rpm:notice:publish']"
              link
              type="warning"
              @click="handleClose(scope.row)"
              >{{ t('rpmNotice.close') }}</el-button
            >
            <el-button v-hasPermi="['rpm:notice:remove']" link type="danger" @click="handleDelete(scope.row)">{{ t('common.delete') }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.noticeId"
          :title="row.title"
          :subtitle="row.publishTime"
          :fields="[{ label: t('rpmNotice.type'), value: dictLabel(rpm_notice_type, row.noticeType) }]"
        >
          <template #status>
            <dict-tag :options="rpm_notice_status" :value="row.status" />
          </template>
          <template #actions>
            <el-button
              v-hasPermi="['rpm:notice:edit']"
              link
              type="primary"
              size="small"
              :disabled="row.status === 'PUBLISHED'"
              @click="handleUpdate(row)"
              >{{ t('common.edit') }}</el-button
            >
            <el-button
              v-if="row.status !== 'PUBLISHED'"
              v-hasPermi="['rpm:notice:publish']"
              link
              type="success"
              size="small"
              @click="handlePublish(row)"
              >{{ t('rpmNotice.publish') }}</el-button
            >
            <el-button
              v-if="row.status === 'PUBLISHED'"
              v-hasPermi="['rpm:notice:publish']"
              link
              type="warning"
              size="small"
              @click="handleClose(row)"
              >{{ t('rpmNotice.close') }}</el-button
            >
            <el-button v-hasPermi="['rpm:notice:remove']" link type="danger" size="small" @click="handleDelete(row)">{{
              t('common.delete')
            }}</el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" :width="isMobile ? '92%' : '720px'" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" :label-width="isMobile ? 'auto' : '100px'" :label-position="isMobile ? 'top' : 'right'">
        <el-form-item :label="t('rpmNotice.titleCol')" prop="title">
          <el-input v-model="form.title" maxlength="200" />
        </el-form-item>
        <el-form-item :label="t('rpmNotice.type')" prop="noticeType">
          <el-select v-model="form.noticeType" style="width: 100%">
            <el-option v-for="d in rpm_notice_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmNotice.targetDepts')" prop="deptIds">
          <el-tree-select
            v-model="form.deptIds"
            :data="deptOptions"
            :props="{ value: 'id', label: 'label', children: 'children' } as any"
            value-key="id"
            multiple
            show-checkbox
            check-strictly
            clearable
            :placeholder="t('rpmNotice.targetDeptsPh')"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('rpmNotice.content')" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="8" />
        </el-form-item>
        <el-form-item :label="t('rpmNotice.remark')" prop="remark">
          <el-input v-model="form.remark" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
        <el-button @click="dialog.visible = false">{{ t('common.cancel') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="RpmNotice">
import { deptTreeSelect } from '@/api/system/user';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { useI18n } from 'vue-i18n';
import {
  addRpmNotice,
  closeRpmNotice,
  delRpmNotice,
  getRpmNotice,
  listRpmNotice,
  publishRpmNotice,
  updateRpmNotice,
  type RpmNoticeForm,
  type RpmNoticeVO
} from '@/api/rpm/notice';

const { t } = useI18n();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_notice_type, rpm_notice_status } = toRefs<any>(proxy?.useDict('rpm_notice_type', 'rpm_notice_status'));

const dictLabel = (options: Array<{ label: string; value: string }> | undefined, value?: string) => {
  return options?.find((item) => item.value === value)?.label || value || '—';
};

const loading = ref(false);
const dataList = ref<RpmNoticeVO[]>([]);
const total = ref(0);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const deptOptions = ref<any[]>([]);
const formRef = ref<ElFormInstance>();

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: undefined as string | undefined,
  status: undefined as string | undefined
});

const dialog = reactive({
  visible: false,
  title: ''
});

const form = ref<RpmNoticeForm>({
  noticeType: 'NOTICE',
  deptIds: []
});

const rules = {
  title: [{ required: true, message: () => t('rpmNotice.titleRequired'), trigger: 'blur' }],
  deptIds: [{ required: true, type: 'array' as const, min: 1, message: () => t('rpmNotice.deptRequired'), trigger: 'change' }]
};

const getList = async () => {
  loading.value = true;
  try {
    const res = await listRpmNotice(queryParams);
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
  queryParams.title = undefined;
  queryParams.status = undefined;
  handleQuery();
};

const handleSelectionChange = (selection: RpmNoticeVO[]) => {
  ids.value = selection.map((item) => item.noticeId!).filter(Boolean);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const resetForm = () => {
  form.value = { noticeType: 'NOTICE', deptIds: [] };
  formRef.value?.resetFields();
};

const handleAdd = () => {
  resetForm();
  dialog.title = t('rpmNotice.add');
  dialog.visible = true;
};

const handleUpdate = async (row?: RpmNoticeVO) => {
  resetForm();
  const noticeId = row?.noticeId || ids.value[0];
  const res = await getRpmNotice(noticeId);
  form.value = {
    noticeId: res.data.noticeId,
    title: res.data.title,
    content: res.data.content,
    noticeType: res.data.noticeType || 'NOTICE',
    remark: res.data.remark,
    deptIds: res.data.deptIds || []
  };
  dialog.title = t('rpmNotice.edit');
  dialog.visible = true;
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    if (form.value.noticeId) {
      await updateRpmNotice(form.value);
    } else {
      await addRpmNotice(form.value);
    }
    proxy?.$modal.msgSuccess(t('common.success'));
    dialog.visible = false;
    getList();
  });
};

const handleDelete = async (row?: RpmNoticeVO) => {
  const noticeIds = row?.noticeId || ids.value;
  await proxy?.$modal.confirm(t('rpmNotice.deleteConfirm'));
  await delRpmNotice(noticeIds);
  proxy?.$modal.msgSuccess(t('common.success'));
  getList();
};

const handlePublish = async (row: RpmNoticeVO) => {
  await proxy?.$modal.confirm(t('rpmNotice.publishConfirm'));
  await publishRpmNotice(row.noticeId!);
  proxy?.$modal.msgSuccess(t('common.success'));
  getList();
};

const handleClose = async (row: RpmNoticeVO) => {
  await proxy?.$modal.confirm(t('rpmNotice.closeConfirm'));
  await closeRpmNotice(row.noticeId!);
  proxy?.$modal.msgSuccess(t('common.success'));
  getList();
};

const loadDeptTree = async () => {
  const res = await deptTreeSelect();
  deptOptions.value = res.data || [];
};

onMounted(() => {
  loadDeptTree();
  getList();
});
</script>
