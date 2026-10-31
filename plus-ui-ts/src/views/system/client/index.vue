<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <search-panel v-show="showSearch" ref="queryFormRef" :model="queryParams" :collapsible="false" @search="handleQuery" @reset="resetQuery">
        <el-form-item :label="t('sysClient.clientKey')" prop="clientKey">
          <el-input v-model="queryParams.clientKey" :placeholder="t('sysClient.clientKeyPlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('sysClient.clientSecret')" prop="clientSecret">
          <el-input v-model="queryParams.clientSecret" :placeholder="t('sysClient.clientSecretPlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('common.status')" prop="status">
          <el-select v-model="queryParams.status" :placeholder="t('common.status')" clearable>
            <el-option v-for="dict in sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
      </search-panel>
    </transition>

    <el-card shadow="never">
      <template #header>
        <action-bar>
          <el-button v-hasPermi="['system:client:add']" type="primary" plain icon="Plus" @click="handleAdd">{{ t('common.add') }}</el-button>

          <el-button v-if="!isMobile" v-hasPermi="['system:client:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">
            {{ t('common.edit') }}
          </el-button>

          <el-button
            v-if="!isMobile"
            v-hasPermi="['system:client:remove']"
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            @click="handleDelete()"
          >
            {{ t('common.delete') }}
          </el-button>

          <el-button v-hasPermi="['system:client:export']" type="warning" plain icon="Download" @click="handleExport">{{
            t('common.export')
          }}</el-button>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
          </template>
        </action-bar>
      </template>

      <el-table v-if="!isMobile" v-loading="loading" :data="clientList" border @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column v-if="true" label="id" align="center" prop="id" />
        <el-table-column :label="t('sysClient.clientId')" align="center" prop="clientId" />
        <el-table-column :label="t('sysClient.clientKey')" align="center" prop="clientKey" />
        <el-table-column :label="t('sysClient.clientSecret')" align="center" prop="clientSecret" />
        <el-table-column :label="t('sysClient.grantType')" align="center">
          <template #default="scope">
            <dict-tag :options="sys_grant_type" :value="scope.row.grantTypeList" />
          </template>
        </el-table-column>
        <el-table-column :label="t('sysClient.deviceType')" align="center">
          <template #default="scope">
            <dict-tag :options="sys_device_type" :value="scope.row.deviceType" />
          </template>
        </el-table-column>
        <el-table-column :label="t('sysClient.activeTimeout')" align="center" prop="activeTimeout" />
        <el-table-column :label="t('sysClient.timeout')" align="center" prop="timeout" />
        <el-table-column key="status" :label="t('common.status')" align="center">
          <template #default="scope">
            <el-switch v-model="scope.row.status" active-value="0" inactive-value="1" @change="handleStatusChange(scope.row)"></el-switch>
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" align="center" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip :content="t('common.edit')" placement="top">
              <el-button v-hasPermi="['system:client:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('common.delete')" placement="top">
              <el-button v-hasPermi="['system:client:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in clientList"
          :key="row.id"
          :title="row.clientKey"
          :subtitle="row.clientId"
          :fields="[
            { label: t('sysClient.grantType'), value: proxy.selectDictLabels(sys_grant_type, row.grantTypeList, ',') },
            { label: t('sysClient.deviceType'), value: proxy.selectDictLabel(sys_device_type, row.deviceType) },
            { label: t('sysClient.activeTimeout'), value: row.activeTimeout },
            { label: t('sysClient.timeout'), value: row.timeout }
          ]"
        >
          <template #status>
            <el-switch v-model="row.status" active-value="0" inactive-value="1" @change="handleStatusChange(row)" />
          </template>
          <template #actions>
            <el-button v-hasPermi="['system:client:edit']" link type="primary" size="small" @click="handleUpdate(row)">{{
              t('common.edit')
            }}</el-button>
            <el-button v-hasPermi="['system:client:remove']" link type="danger" size="small" @click="handleDelete(row)">{{
              t('common.delete')
            }}</el-button>
          </template>
        </MobileDataCard>
        <empty-state v-if="!loading && !clientList.length" :description="t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <!-- 添加或修改客户端管理对话框 -->
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="500px" append-to-body>
      <el-form ref="clientFormRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item :label="t('sysClient.clientKey')" prop="clientKey">
          <el-input v-model="form.clientKey" :disabled="form.id != null" :placeholder="t('sysClient.clientKeyPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysClient.clientSecret')" prop="clientSecret">
          <el-input v-model="form.clientSecret" :disabled="form.id != null" :placeholder="t('sysClient.clientSecretPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysClient.grantType')" prop="grantTypeList">
          <el-select v-model="form.grantTypeList" multiple :placeholder="t('sysClient.grantTypePlaceholder')">
            <el-option v-for="dict in sys_grant_type" :key="dict.value" :label="dict.label" :value="dict.value"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item :label="t('sysClient.deviceType')" prop="deviceType">
          <el-select v-model="form.deviceType" :placeholder="t('sysClient.deviceTypePlaceholder')">
            <el-option v-for="dict in sys_device_type" :key="dict.value" :label="dict.label" :value="dict.value"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item prop="activeTimeout" label-width="auto">
          <template #label>
            <span>
              <el-tooltip :content="t('sysClient.activeTimeoutTip')" placement="top">
                <el-icon><question-filled /></el-icon>
              </el-tooltip>
              {{ t('sysClient.activeTimeout') }}
            </span>
          </template>
          <el-input v-model="form.activeTimeout" :placeholder="t('sysClient.activeTimeoutPlaceholder')" />
        </el-form-item>
        <el-form-item prop="timeout" label-width="auto">
          <template #label>
            <span>
              <el-tooltip :content="t('sysClient.timeoutTip')" placement="top">
                <el-icon><question-filled /></el-icon>
              </el-tooltip>
              {{ t('sysClient.timeout') }}
            </span>
          </template>
          <el-input v-model="form.timeout" :placeholder="t('sysClient.timeoutPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-radio-group v-model="form.status">
            <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :value="dict.value">
              {{ dict.label }}
            </el-radio>
          </el-radio-group>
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

<script setup name="Client" lang="ts">
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { listClient, getClient, delClient, addClient, updateClient, changeStatus } from '@/api/system/client';
import { ClientVO, ClientQuery, ClientForm } from '@/api/system/client/types';

const { t } = useI18n();
const { isMobile } = useMobileListView();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sys_normal_disable } = toRefs<any>(proxy?.useDict('sys_normal_disable'));
const { sys_grant_type } = toRefs<any>(proxy?.useDict('sys_grant_type'));
const { sys_device_type } = toRefs<any>(proxy?.useDict('sys_device_type'));

const clientList = ref<ClientVO[]>([]);
const buttonLoading = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);

const queryFormRef = ref<{ resetFields: () => void }>();
const clientFormRef = ref<ElFormInstance>();

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

const initFormData: ClientForm = {
  id: undefined,
  clientId: undefined,
  clientKey: undefined,
  clientSecret: undefined,
  grantTypeList: undefined,
  deviceType: undefined,
  activeTimeout: undefined,
  timeout: undefined,
  status: undefined
};
const data = reactive<PageData<ClientForm, ClientQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    clientId: undefined,
    clientKey: undefined,
    clientSecret: undefined,
    grantType: undefined,
    deviceType: undefined,
    activeTimeout: undefined,
    timeout: undefined,
    status: undefined
  },
  rules: {
    id: [{ required: true, message: t('sysClient.idRequired'), trigger: 'blur' }],
    clientId: [{ required: true, message: t('sysClient.clientIdRequired'), trigger: 'blur' }],
    clientKey: [{ required: true, message: t('sysClient.clientKeyRequired'), trigger: 'blur' }],
    clientSecret: [{ required: true, message: t('sysClient.clientSecretRequired'), trigger: 'blur' }],
    grantTypeList: [{ required: true, message: t('sysClient.grantTypeRequired'), trigger: 'change' }],
    deviceType: [{ required: true, message: t('sysClient.deviceTypeRequired'), trigger: 'change' }]
  }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询客户端管理列表 */
const getList = async () => {
  loading.value = true;
  const res = await listClient(queryParams.value);
  clientList.value = res.rows;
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
  clientFormRef.value?.resetFields();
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

/** 多选框选中数据 */
const handleSelectionChange = (selection: ClientVO[]) => {
  ids.value = selection.map((item) => item.id);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
};

/** 新增按钮操作 */
const handleAdd = () => {
  reset();
  dialog.visible = true;
  dialog.title = t('sysClient.addClient');
};

/** 修改按钮操作 */
const handleUpdate = async (row?: ClientVO) => {
  reset();
  const _id = row?.id || ids.value[0];
  const res = await getClient(_id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = t('sysClient.editClient');
};

/** 提交按钮 */
const submitForm = () => {
  clientFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      buttonLoading.value = true;
      if (form.value.id) {
        await updateClient(form.value).finally(() => (buttonLoading.value = false));
      } else {
        await addClient(form.value).finally(() => (buttonLoading.value = false));
      }
      proxy?.$modal.msgSuccess(t('sysClient.editSuccess'));
      dialog.visible = false;
      await getList();
    }
  });
};

/** 删除按钮操作 */
const handleDelete = async (row?: ClientVO) => {
  const _ids = row?.id || ids.value;
  await proxy?.$modal.confirm(t('sysClient.deleteConfirm', { ids: _ids })).finally(() => (loading.value = false));
  await delClient(_ids);
  proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
  await getList();
};

/** 导出按钮操作 */
const handleExport = () => {
  proxy?.download(
    'system/client/export',
    {
      ...queryParams.value
    },
    `client_${new Date().getTime()}.xlsx`
  );
};

/** 状态修改  */
const handleStatusChange = async (row: ClientVO) => {
  const text = row.status === '0' ? t('common.enable') : t('common.disable');
  try {
    await proxy?.$modal.confirm(t('sysClient.statusConfirm', { text }));
    await changeStatus(row.clientId, row.status);
    proxy?.$modal.msgSuccess(t('sysClient.statusSuccess', { text }));
  } catch (err) {
    row.status = row.status === '0' ? '1' : '0';
  }
};

onMounted(() => {
  getList();
});
</script>
