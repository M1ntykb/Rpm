<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <search-panel v-show="showSearch" ref="queryFormRef" :model="queryParams" :collapsible="false" @search="handleQuery" @reset="resetQuery">
        <el-form-item :label="t('sysOssConfig.configKey')" prop="configKey">
          <el-input v-model="queryParams.configKey" :placeholder="t('sysOssConfig.configKeyPlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('sysOssConfig.bucketName')" prop="bucketName">
          <el-input v-model="queryParams.bucketName" :placeholder="t('sysOssConfig.bucketNamePlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('sysOssConfig.isDefault')" prop="status">
          <el-select v-model="queryParams.status" :placeholder="t('common.pleaseSelect')" clearable>
            <el-option key="0" :label="t('common.yes')" value="0" />
            <el-option key="1" :label="t('common.no')" value="1" />
          </el-select>
        </el-form-item>
      </search-panel>
    </transition>

    <el-card shadow="hover">
      <template #header>
        <action-bar>
          <el-button v-hasPermi="['system:ossConfig:add']" type="primary" plain icon="Plus" @click="handleAdd">{{ t('common.add') }}</el-button>

          <el-button
            v-if="!isMobile"
            v-hasPermi="['system:ossConfig:edit']"
            type="success"
            plain
            icon="Edit"
            :disabled="single"
            @click="handleUpdate()"
            >{{ t('common.edit') }}</el-button
          >

          <el-button
            v-if="!isMobile"
            v-hasPermi="['system:ossConfig:remove']"
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            @click="handleDelete()"
          >
            {{ t('common.delete') }}
          </el-button>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
          </template>
        </action-bar>
      </template>

      <el-table v-if="!isMobile" v-loading="loading" border :data="ossConfigList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column v-if="columns[0].visible" :label="t('sysOssConfig.primaryKey')" align="center" prop="ossConfigId" />
        <el-table-column v-if="columns[1].visible" :label="t('sysOssConfig.configKey')" align="center" prop="configKey" />
        <el-table-column v-if="columns[2].visible" :label="t('sysOssConfig.endpoint')" align="center" prop="endpoint" width="200" />
        <el-table-column v-if="columns[3].visible" :label="t('sysOssConfig.domain')" align="center" prop="domain" width="200" />
        <el-table-column v-if="columns[4].visible" :label="t('sysOssConfig.bucketName')" align="center" prop="bucketName" />
        <el-table-column v-if="columns[5].visible" :label="t('sysOssConfig.prefix')" align="center" prop="prefix" />
        <el-table-column v-if="columns[6].visible" :label="t('sysOssConfig.region')" align="center" prop="region" />
        <el-table-column v-if="columns[7].visible" :label="t('sysOssConfig.accessPolicy')" align="center" prop="accessPolicy">
          <template #default="scope">
            <el-tag v-if="scope.row.accessPolicy === '0'" type="warning">private</el-tag>
            <el-tag v-if="scope.row.accessPolicy === '1'" type="success">public</el-tag>
            <el-tag v-if="scope.row.accessPolicy === '2'" type="info">custom</el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="columns[8].visible" :label="t('sysOssConfig.isDefault')" align="center" prop="status">
          <template #default="scope">
            <el-switch v-model="scope.row.status" active-value="0" inactive-value="1" @change="handleStatusChange(scope.row)"></el-switch>
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" fixed="right" align="center" width="150" class-name="small-padding">
          <template #default="scope">
            <el-tooltip :content="t('common.edit')" placement="top">
              <el-button v-hasPermi="['system:ossConfig:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('common.delete')" placement="top">
              <el-button v-hasPermi="['system:ossConfig:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in ossConfigList"
          :key="row.ossConfigId"
          :title="row.configKey"
          :subtitle="row.bucketName"
          :fields="[
            { label: t('sysOssConfig.endpoint'), value: row.endpoint },
            { label: t('sysOssConfig.prefix'), value: row.prefix },
            { label: t('sysOssConfig.region'), value: row.region }
          ]"
        >
          <template #status>
            <el-switch v-model="row.status" active-value="0" inactive-value="1" @change="handleStatusChange(row)" />
          </template>
          <template #actions>
            <el-button v-hasPermi="['system:ossConfig:edit']" link type="primary" size="small" @click="handleUpdate(row)">{{
              t('common.edit')
            }}</el-button>
            <el-button v-hasPermi="['system:ossConfig:remove']" link type="danger" size="small" @click="handleDelete(row)">{{
              t('common.delete')
            }}</el-button>
          </template>
        </MobileDataCard>
        <empty-state v-if="!loading && !ossConfigList.length" :description="t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <!-- 添加或修改对象存储配置对话框 -->
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="800px" append-to-body>
      <el-form ref="ossConfigFormRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item :label="t('sysOssConfig.configKey')" prop="configKey">
          <el-input v-model="form.configKey" :placeholder="t('sysOssConfig.configKeyInputPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysOssConfig.endpoint')" prop="endpoint">
          <el-input v-model="form.endpoint" :placeholder="t('sysOssConfig.endpointPlaceholder')">
            <template #prefix>
              <span style="color: var(--el-text-color-secondary)">{{ protocol }}</span>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item :label="t('sysOssConfig.domain')" prop="domain">
          <el-input v-model="form.domain" :placeholder="t('sysOssConfig.domainPlaceholder')">
            <template #prefix>
              <span style="color: var(--el-text-color-secondary)">{{ protocol }}</span>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="accessKey" prop="accessKey">
          <el-input v-model="form.accessKey" :placeholder="t('sysOssConfig.accessKeyPlaceholder')" />
        </el-form-item>
        <el-form-item label="secretKey" prop="secretKey">
          <el-input v-model="form.secretKey" :placeholder="t('sysOssConfig.secretKeyPlaceholder')" show-password />
        </el-form-item>
        <el-form-item :label="t('sysOssConfig.bucketName')" prop="bucketName">
          <el-input v-model="form.bucketName" :placeholder="t('sysOssConfig.bucketNamePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysOssConfig.prefix')" prop="prefix">
          <el-input v-model="form.prefix" :placeholder="t('sysOssConfig.prefixPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysOssConfig.isHttps')">
          <el-radio-group v-model="form.isHttps">
            <el-radio v-for="dict in sys_yes_no" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('sysOssConfig.accessPolicy')">
          <el-radio-group v-model="form.accessPolicy">
            <el-radio value="0">private</el-radio>
            <el-radio value="1">public</el-radio>
            <el-radio value="2">custom</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('sysOssConfig.region')" prop="region">
          <el-input v-model="form.region" :placeholder="t('sysOssConfig.regionPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('common.remark')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :placeholder="t('sysOssConfig.contentPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :loading="buttonLoading" type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="cancel">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="OssConfig" lang="ts">
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { listOssConfig, getOssConfig, delOssConfig, addOssConfig, updateOssConfig, changeOssConfigStatus } from '@/api/system/ossConfig';
import { OssConfigForm, OssConfigQuery, OssConfigVO } from '@/api/system/ossConfig/types';

const { t } = useI18n();
const { isMobile } = useMobileListView();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sys_yes_no } = toRefs<any>(proxy?.useDict('sys_yes_no'));

const ossConfigList = ref<OssConfigVO[]>([]);
const buttonLoading = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref<Array<number | string>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);

const queryFormRef = ref<{ resetFields: () => void }>();
const ossConfigFormRef = ref<ElFormInstance>();

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

// 列显隐信息
const columns = ref<FieldOption[]>([
  { key: 0, label: t('sysOssConfig.primaryKey'), visible: false },
  { key: 1, label: t('sysOssConfig.configKey'), visible: true },
  { key: 2, label: t('sysOssConfig.endpoint'), visible: true },
  { key: 3, label: t('sysOssConfig.domain'), visible: true },
  { key: 4, label: t('sysOssConfig.bucketName'), visible: true },
  { key: 5, label: t('sysOssConfig.prefix'), visible: true },
  { key: 6, label: t('sysOssConfig.region'), visible: true },
  { key: 7, label: t('sysOssConfig.accessPolicy'), visible: true },
  { key: 8, label: t('common.status'), visible: true }
]);

const initFormData: OssConfigForm = {
  ossConfigId: undefined,
  configKey: '',
  accessKey: '',
  secretKey: '',
  bucketName: '',
  prefix: '',
  endpoint: '',
  domain: '',
  isHttps: 'N',
  accessPolicy: '1',
  region: '',
  status: '1',
  remark: ''
};
const data = reactive<PageData<OssConfigForm, OssConfigQuery>>({
  form: { ...initFormData },
  // 查询参数
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    configKey: '',
    bucketName: '',
    status: ''
  },
  rules: {
    configKey: [{ required: true, message: t('sysOssConfig.configKeyRequired'), trigger: 'blur' }],
    accessKey: [
      { required: true, message: t('sysOssConfig.accessKeyRequired'), trigger: 'blur' },
      {
        min: 2,
        max: 200,
        message: t('sysOssConfig.accessKeyLength'),
        trigger: 'blur'
      }
    ],
    secretKey: [
      { required: true, message: t('sysOssConfig.secretKeyRequired'), trigger: 'blur' },
      {
        min: 2,
        max: 100,
        message: t('sysOssConfig.secretKeyLength'),
        trigger: 'blur'
      }
    ],
    bucketName: [
      { required: true, message: t('sysOssConfig.bucketNameRequired'), trigger: 'blur' },
      {
        min: 2,
        max: 100,
        message: t('sysOssConfig.bucketNameLength'),
        trigger: 'blur'
      }
    ],
    endpoint: [
      { required: true, message: t('sysOssConfig.endpointRequired'), trigger: 'blur' },
      {
        min: 2,
        max: 100,
        message: t('sysOssConfig.endpointLength'),
        trigger: 'blur'
      }
    ],
    accessPolicy: [{ required: true, message: t('sysOssConfig.accessPolicyRequired'), trigger: 'blur' }]
  }
});

const { queryParams, form, rules } = toRefs(data);

const protocol = computed(() => (form.value.isHttps === 'Y' ? 'https://' : 'http://'));

/** 查询对象存储配置列表 */
const getList = async () => {
  loading.value = true;
  const res = await listOssConfig(queryParams.value);
  ossConfigList.value = res.rows;
  total.value = res.total;
  loading.value = false;
};
/** 取消按钮 */
const cancel = () => {
  dialog.visible = false;
  reset();
};
/** 表单重置 */
const reset = () => {
  form.value = { ...initFormData };
  ossConfigFormRef.value?.resetFields();
};
/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};
/** 重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value?.resetFields();
  handleQuery();
};
/** 选择条数  */
const handleSelectionChange = (selection: OssConfigVO[]) => {
  ids.value = selection.map((item) => item.ossConfigId);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
};
/** 新增按钮操作 */
const handleAdd = () => {
  reset();
  dialog.visible = true;
  dialog.title = t('sysOssConfig.addConfig');
};
/** 修改按钮操作 */
const handleUpdate = async (row?: OssConfigVO) => {
  reset();
  const ossConfigId = row?.ossConfigId || ids.value[0];
  const res = await getOssConfig(ossConfigId);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = t('sysOssConfig.editConfig');
};
/** 提交按钮 */
const submitForm = () => {
  ossConfigFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      buttonLoading.value = true;
      if (form.value.ossConfigId) {
        await updateOssConfig(form.value).finally(() => (buttonLoading.value = false));
      } else {
        await addOssConfig(form.value).finally(() => (buttonLoading.value = false));
      }
      proxy?.$modal.msgSuccess(t('sysOssConfig.addSuccess'));
      dialog.visible = false;
      await getList();
    }
  });
};
/** 状态修改  */
const handleStatusChange = async (row: OssConfigVO) => {
  const text = row.status === '0' ? t('common.enable') : t('common.disable');
  try {
    await proxy?.$modal.confirm(t('sysOssConfig.statusConfirm', { text, configKey: row.configKey }));
    await changeOssConfigStatus(row.ossConfigId, row.status, row.configKey);
    await getList();
    proxy?.$modal.msgSuccess(t('sysOssConfig.statusSuccess', { text }));
  } catch {
    return;
  } finally {
    row.status = row.status === '0' ? '1' : '0';
  }
};
/** 删除按钮操作 */
const handleDelete = async (row?: OssConfigVO) => {
  const ossConfigIds = row?.ossConfigId || ids.value;
  await proxy?.$modal.confirm(t('sysOssConfig.deleteConfirm', { ossConfigIds }));
  loading.value = true;
  await delOssConfig(ossConfigIds).finally(() => (loading.value = false));
  await getList();
  proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
};

onMounted(() => {
  getList();
});
</script>
