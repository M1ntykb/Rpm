<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <search-panel v-show="showSearch" ref="queryFormRef" :model="queryParams" :collapsible="false" @search="handleQuery" @reset="resetQuery">
        <el-form-item :label="t('sysConfig.configName')" prop="configName">
          <el-input v-model="queryParams.configName" :placeholder="t('sysConfig.configNamePlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('sysConfig.configKey')" prop="configKey">
          <el-input v-model="queryParams.configKey" :placeholder="t('sysConfig.configKeyPlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('sysConfig.configBuiltIn')" prop="configType">
          <el-select v-model="queryParams.configType" :placeholder="t('sysConfig.configBuiltIn')" clearable>
            <el-option v-for="dict in sys_yes_no" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('sysConfig.createTime')" style="width: 308px">
          <el-date-picker
            v-model="dateRange"
            value-format="YYYY-MM-DD HH:mm:ss"
            type="daterange"
            range-separator="-"
            :start-placeholder="t('common.startDate')"
            :end-placeholder="t('common.endDate')"
            :default-time="[new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)]"
          ></el-date-picker>
        </el-form-item>
      </search-panel>
    </transition>
    <el-card shadow="hover">
      <template #header>
        <action-bar>
          <el-button v-hasPermi="['system:config:add']" type="primary" plain icon="Plus" @click="handleAdd">{{ t('common.add') }}</el-button>

          <el-button v-if="!isMobile" v-hasPermi="['system:config:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">
            {{ t('common.edit') }}
          </el-button>

          <el-button
            v-if="!isMobile"
            v-hasPermi="['system:config:remove']"
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            @click="handleDelete()"
          >
            {{ t('common.delete') }}
          </el-button>

          <el-button v-hasPermi="['system:config:export']" type="warning" plain icon="Download" @click="handleExport">{{
            t('common.export')
          }}</el-button>

          <el-button v-hasPermi="['system:config:remove']" type="danger" plain icon="Refresh" @click="handleRefreshCache">{{
            t('sysConfig.refreshCache')
          }}</el-button>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
          </template>
        </action-bar>
      </template>

      <el-table v-if="!isMobile" v-loading="loading" border :data="configList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column v-if="false" :label="t('sysConfig.configId')" align="center" prop="configId" />
        <el-table-column :label="t('sysConfig.configName')" align="center" prop="configName" :show-overflow-tooltip="true" />
        <el-table-column :label="t('sysConfig.configKey')" align="center" prop="configKey" :show-overflow-tooltip="true" />
        <el-table-column :label="t('sysConfig.configValue')" align="center" prop="configValue" :show-overflow-tooltip="true" />
        <el-table-column :label="t('sysConfig.configBuiltIn')" align="center" prop="configType">
          <template #default="scope">
            <dict-tag :options="sys_yes_no" :value="scope.row.configType" />
          </template>
        </el-table-column>
        <el-table-column :label="t('sysConfig.remark')" align="center" prop="remark" :show-overflow-tooltip="true" />
        <el-table-column :label="t('sysConfig.createTime')" align="center" prop="createTime" width="180">
          <template #default="scope">
            <span>{{ proxy.parseTime(scope.row.createTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('sysConfig.operation')" align="center" width="150" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip :content="t('common.edit')" placement="top">
              <el-button v-hasPermi="['system:config:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('common.delete')" placement="top">
              <el-button v-hasPermi="['system:config:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in configList"
          :key="row.configId"
          :title="row.configName"
          :subtitle="row.configKey"
          :fields="[
            { label: t('sysConfig.configValue'), value: row.configValue },
            { label: t('sysConfig.configBuiltIn'), value: proxy.selectDictLabel(sys_yes_no, row.configType) },
            { label: t('sysConfig.createTime'), value: proxy.parseTime(row.createTime) }
          ]"
        >
          <template #actions>
            <el-button v-hasPermi="['system:config:edit']" link type="primary" size="small" @click="handleUpdate(row)">{{
              t('common.edit')
            }}</el-button>
            <el-button v-hasPermi="['system:config:remove']" link type="danger" size="small" @click="handleDelete(row)">{{
              t('common.delete')
            }}</el-button>
          </template>
        </MobileDataCard>
        <empty-state v-if="!loading && !configList.length" :description="t('common.empty')" />
      </div>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <!-- 添加或修改参数配置对话框 -->
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="500px" append-to-body>
      <el-form ref="configFormRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item :label="t('sysConfig.configName')" prop="configName">
          <el-input v-model="form.configName" :placeholder="t('sysConfig.configNamePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysConfig.configKey')" prop="configKey">
          <el-input v-model="form.configKey" :placeholder="t('sysConfig.configKeyPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysConfig.configValue')" prop="configValue">
          <el-input v-model="form.configValue" type="textarea" :placeholder="t('sysConfig.configValuePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysConfig.configBuiltIn')" prop="configType">
          <el-radio-group v-model="form.configType">
            <el-radio v-for="dict in sys_yes_no" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('sysConfig.remark')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :placeholder="t('sysConfig.contentPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="cancel">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Config" lang="ts">
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { listConfig, getConfig, delConfig, addConfig, updateConfig, refreshCache } from '@/api/system/config';
import { ConfigForm, ConfigQuery, ConfigVO } from '@/api/system/config/types';

const { t } = useI18n();
const { isMobile } = useMobileListView();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sys_yes_no } = toRefs<any>(proxy?.useDict('sys_yes_no'));

const configList = ref<ConfigVO[]>([]);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref<Array<number | string>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const dateRange = ref<[string, string]>(['', '']);

const queryFormRef = ref<{ resetFields: () => void }>();
const configFormRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});
const initFormData: ConfigForm = {
  configId: undefined,
  configName: '',
  configKey: '',
  configValue: '',
  configType: 'Y',
  remark: ''
};
const data = reactive<PageData<ConfigForm, ConfigQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    configName: '',
    configKey: '',
    configType: ''
  },
  rules: {
    configName: [{ required: true, message: t('sysConfig.configNameRequired'), trigger: 'blur' }],
    configKey: [{ required: true, message: t('sysConfig.configKeyRequired'), trigger: 'blur' }],
    configValue: [{ required: true, message: t('sysConfig.configValueRequired'), trigger: 'blur' }]
  }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询参数列表 */
const getList = async () => {
  loading.value = true;
  const res = await listConfig(proxy?.addDateRange(queryParams.value, dateRange.value));
  configList.value = res.rows;
  total.value = res.total;
  loading.value = false;
};
/** 取消按钮 */
const cancel = () => {
  reset();
  dialog.visible = false;
};
/** 表单重置 */
const reset = () => {
  form.value = { ...initFormData };
  configFormRef.value?.resetFields();
};
/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};
/** 重置按钮操作 */
const resetQuery = () => {
  dateRange.value = ['', ''];
  queryFormRef.value?.resetFields();
  handleQuery();
};
/** 多选框选中数据 */
const handleSelectionChange = (selection: ConfigVO[]) => {
  ids.value = selection.map((item) => item.configId);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
};
/** 新增按钮操作 */
const handleAdd = () => {
  reset();
  dialog.visible = true;
  dialog.title = t('sysConfig.addConfig');
};
/** 修改按钮操作 */
const handleUpdate = async (row?: ConfigVO) => {
  reset();
  const configId = row?.configId || ids.value[0];
  const res = await getConfig(configId);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = t('sysConfig.editConfig');
};
/** 提交按钮 */
const submitForm = () => {
  configFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      form.value.configId ? await updateConfig(form.value) : await addConfig(form.value);
      proxy?.$modal.msgSuccess(t('common.operationSuccess'));
      dialog.visible = false;
      await getList();
    }
  });
};
/** 删除按钮操作 */
const handleDelete = async (row?: ConfigVO) => {
  const configIds = row?.configId || ids.value;
  await proxy?.$modal.confirm(t('sysConfig.deleteConfirm', { configIds }));
  await delConfig(configIds);
  await getList();
  proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
};
/** 导出按钮操作 */
const handleExport = () => {
  proxy?.download(
    'system/config/export',
    {
      ...queryParams.value
    },
    `config_${new Date().getTime()}.xlsx`
  );
};
/** 刷新缓存按钮操作 */
const handleRefreshCache = async () => {
  await refreshCache();
  proxy?.$modal.msgSuccess(t('sysConfig.refreshCacheSuccess'));
};

onMounted(() => {
  getList();
});
</script>
