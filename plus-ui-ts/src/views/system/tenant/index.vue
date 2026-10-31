<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <search-panel v-show="showSearch" ref="queryFormRef" :model="queryParams" :collapsible="false" @search="handleQuery" @reset="resetQuery">
        <el-form-item :label="t('sysTenant.tenantId')" prop="tenantId">
          <el-input v-model="queryParams.tenantId" :placeholder="t('sysTenant.tenantIdPlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('sysTenant.contactUserName')" prop="contactUserName">
          <el-input
            v-model="queryParams.contactUserName"
            :placeholder="t('sysTenant.contactUserNamePlaceholder')"
            clearable
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item :label="t('sysTenant.contactPhone')" prop="contactPhone">
          <el-input v-model="queryParams.contactPhone" :placeholder="t('sysTenant.contactPhonePlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('sysTenant.companyName')" prop="companyName">
          <el-input v-model="queryParams.companyName" :placeholder="t('sysTenant.companyNamePlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
      </search-panel>
    </transition>

    <el-card shadow="hover">
      <template #header>
        <action-bar>
          <el-button v-hasPermi="['system:tenant:add']" type="primary" plain icon="Plus" @click="handleAdd">{{ t('common.add') }}</el-button>

          <el-button
            v-if="!isMobile"
            v-hasPermi="['system:tenant:edit']"
            type="success"
            plain
            icon="Edit"
            :disabled="single"
            @click="handleUpdate()"
            >{{ t('common.edit') }}</el-button
          >

          <el-button
            v-if="!isMobile"
            v-hasPermi="['system:tenant:remove']"
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            @click="handleDelete()"
          >
            {{ t('common.delete') }}
          </el-button>

          <el-button v-hasPermi="['system:tenant:export']" type="warning" plain icon="Download" @click="handleExport">{{
            t('common.export')
          }}</el-button>

          <el-button v-if="isSuperAdmin" type="success" plain icon="Refresh" @click="handleSyncTenantDict">{{
            t('sysTenant.syncTenantDict')
          }}</el-button>

          <el-button v-if="isSuperAdmin" type="success" plain icon="Refresh" @click="handleSyncTenantConfig">{{
            t('sysTenant.syncTenantConfig')
          }}</el-button>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
          </template>
        </action-bar>
      </template>

      <el-table v-if="!isMobile" v-loading="loading" border :data="tenantList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column v-if="false" label="id" align="center" prop="id" />
        <el-table-column :label="t('sysTenant.tenantId')" align="center" prop="tenantId" />
        <el-table-column :label="t('sysTenant.contactUserName')" align="center" prop="contactUserName" />
        <el-table-column :label="t('sysTenant.contactPhone')" align="center" prop="contactPhone" />
        <el-table-column :label="t('sysTenant.companyName')" align="center" prop="companyName" />
        <el-table-column :label="t('sysTenant.licenseNumber')" align="center" prop="licenseNumber" />
        <el-table-column :label="t('sysTenant.expireTime')" align="center" prop="expireTime" width="180">
          <template #default="scope">
            <span>{{ proxy.parseTime(scope.row.expireTime, '{y}-{m}-{d}') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('sysTenant.tenantStatus')" align="center" prop="status">
          <template #default="scope">
            <el-switch
              v-model="scope.row.status"
              active-value="0"
              inactive-value="1"
              :disabled="isDefaultTenant(scope.row.tenantId)"
              @change="handleStatusChange(scope.row)"
            ></el-switch>
          </template>
        </el-table-column>
        <el-table-column width="150" :label="t('common.operation')" align="center" fixed="right" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip :content="t('common.edit')" placement="top">
              <el-button v-hasPermi="['system:tenant:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="!isDefaultTenant(scope.row.tenantId)" :content="t('sysTenant.syncPackage')" placement="top">
              <el-button v-hasPermi="['system:tenant:edit']" link type="primary" icon="Refresh" @click="handleSyncTenantPackage(scope.row)">
              </el-button>
            </el-tooltip>
            <el-tooltip v-if="!isDefaultTenant(scope.row.tenantId)" :content="t('common.delete')" placement="top">
              <el-button v-hasPermi="['system:tenant:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in tenantList"
          :key="row.id"
          :title="row.companyName"
          :subtitle="String(row.tenantId ?? '')"
          :fields="[
            { label: t('sysTenant.contactUserName'), value: row.contactUserName },
            { label: t('sysTenant.contactPhone'), value: row.contactPhone },
            { label: t('sysTenant.expireTime'), value: proxy.parseTime(row.expireTime, '{y}-{m}-{d}') }
          ]"
        >
          <template #status>
            <el-switch
              v-model="row.status"
              active-value="0"
              inactive-value="1"
              :disabled="isDefaultTenant(row.tenantId)"
              @change="handleStatusChange(row)"
            />
          </template>
          <template #actions>
            <el-button v-hasPermi="['system:tenant:edit']" link type="primary" size="small" @click="handleUpdate(row)">{{
              t('common.edit')
            }}</el-button>
            <el-button
              v-if="!isDefaultTenant(row.tenantId)"
              v-hasPermi="['system:tenant:edit']"
              link
              type="primary"
              size="small"
              @click="handleSyncTenantPackage(row)"
              >{{ t('sysTenant.syncPackage') }}</el-button
            >
            <el-button
              v-if="!isDefaultTenant(row.tenantId)"
              v-hasPermi="['system:tenant:remove']"
              link
              type="danger"
              size="small"
              @click="handleDelete(row)"
              >{{ t('common.delete') }}</el-button
            >
          </template>
        </MobileDataCard>
        <empty-state v-if="!loading && !tenantList.length" :description="t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <!-- 添加或修改租户对话框 -->
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="500px" append-to-body>
      <el-form ref="tenantFormRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item :label="t('sysTenant.companyName')" prop="companyName">
          <el-input v-model="form.companyName" :placeholder="t('sysTenant.companyNamePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysTenant.contactUserName')" prop="contactUserName">
          <el-input v-model="form.contactUserName" :placeholder="t('sysTenant.contactUserNamePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysTenant.contactPhone')" prop="contactPhone">
          <el-input v-model="form.contactPhone" :placeholder="t('sysTenant.contactPhonePlaceholder')" />
        </el-form-item>
        <el-form-item v-if="!form.id" :label="t('sysTenant.username')" prop="username">
          <el-input v-model="form.username" :placeholder="t('sysTenant.usernamePlaceholder')" maxlength="30" />
        </el-form-item>
        <el-form-item v-if="!form.id" :label="t('sysTenant.password')" prop="password">
          <el-input v-model="form.password" type="password" :placeholder="t('sysTenant.passwordPlaceholder')" maxlength="20" />
        </el-form-item>
        <el-form-item :label="t('sysTenant.packageId')" prop="packageId">
          <el-select
            v-model="form.packageId"
            :disabled="!!form.tenantId"
            :placeholder="t('sysTenant.packageIdPlaceholder')"
            clearable
            style="width: 100%"
          >
            <el-option v-for="item in packageList" :key="item.packageId" :label="item.packageName" :value="item.packageId" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('sysTenant.expireTime')" prop="expireTime">
          <el-date-picker
            v-model="form.expireTime"
            clearable
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            :placeholder="t('sysTenant.expireTimePlaceholder')"
          >
          </el-date-picker>
        </el-form-item>
        <el-form-item :label="t('sysTenant.accountCount')" prop="accountCount">
          <el-input v-model="form.accountCount" :placeholder="t('sysTenant.accountCountPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysTenant.domain')" prop="domain">
          <el-input v-model="form.domain" :placeholder="t('sysTenant.domainPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysTenant.address')" prop="address">
          <el-input v-model="form.address" :placeholder="t('sysTenant.addressPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysTenant.enterpriseCode')" prop="licenseNumber">
          <el-input v-model="form.licenseNumber" :placeholder="t('sysTenant.licenseNumberPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysTenant.intro')" prop="intro">
          <el-input v-model="form.intro" type="textarea" :placeholder="t('sysTenant.introPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('common.remark')" prop="remark">
          <el-input v-model="form.remark" :placeholder="t('sysTenant.remarkPlaceholder')" />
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

<script setup name="Tenant" lang="ts">
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import {
  listTenant,
  getTenant,
  delTenant,
  addTenant,
  updateTenant,
  changeTenantStatus,
  syncTenantPackage,
  syncTenantDict,
  syncTenantConfig
} from '@/api/system/tenant';
import { selectTenantPackage } from '@/api/system/tenantPackage';
import { useUserStore } from '@/store/modules/user';
import { TenantForm, TenantQuery, TenantVO } from '@/api/system/tenant/types';
import { TenantPkgVO } from '@/api/system/tenantPackage/types';

const { t } = useI18n();
const { isMobile } = useMobileListView();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const DEFAULT_TENANT_ID = '000000';

const userStore = useUserStore();
const isSuperAdmin = computed(() => userStore.roles.includes('superadmin'));
const tenantList = ref<TenantVO[]>([]);
const packageList = ref<TenantPkgVO[]>([]);
const buttonLoading = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref<Array<string | number>>([]);
const selectedTenantIds = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);

const isDefaultTenant = (tenantId?: string | number) => String(tenantId ?? '') === DEFAULT_TENANT_ID;

const queryFormRef = ref<{ resetFields: () => void }>();
const tenantFormRef = ref<ElFormInstance>();

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

const initFormData: TenantForm = {
  id: undefined,
  tenantId: undefined,
  contactUserName: '',
  contactPhone: '',
  username: '',
  password: '',
  companyName: '',
  licenseNumber: '',
  domain: '',
  address: '',
  intro: '',
  remark: '',
  packageId: '',
  expireTime: '',
  accountCount: 0,
  status: '0'
};
const data = reactive<PageData<TenantForm, TenantQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    tenantId: '',
    contactUserName: '',
    contactPhone: '',
    companyName: ''
  },
  rules: {
    id: [{ required: true, message: t('sysTenant.idRequired'), trigger: 'blur' }],
    tenantId: [{ required: true, message: t('sysTenant.tenantIdRequired'), trigger: 'blur' }],
    contactUserName: [{ required: true, message: t('sysTenant.contactUserNameRequired'), trigger: 'blur' }],
    contactPhone: [{ required: true, message: t('sysTenant.contactPhoneRequired'), trigger: 'blur' }],
    companyName: [{ required: true, message: t('sysTenant.companyNameRequired'), trigger: 'blur' }],
    username: [
      { required: true, message: t('sysTenant.usernameRequired'), trigger: 'blur' },
      { min: 2, max: 20, message: t('sysTenant.usernameLength'), trigger: 'blur' }
    ],
    password: [
      { required: true, message: t('sysTenant.passwordRequired'), trigger: 'blur' },
      { min: 5, max: 20, message: t('sysTenant.passwordLength'), trigger: 'blur' }
    ]
  }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询所有租户套餐 */
const getTenantPackage = async () => {
  const res = await selectTenantPackage();
  packageList.value = res.data;
};

/** 查询租户列表 */
const getList = async () => {
  loading.value = true;
  const res = await listTenant(queryParams.value);
  tenantList.value = res.rows;
  total.value = res.total;
  loading.value = false;
};

// 租户套餐状态修改
const handleStatusChange = async (row: TenantVO) => {
  if (isDefaultTenant(row.tenantId)) {
    row.status = '0';
    proxy?.$modal.msgWarning(t('sysTenant.cannotDisableAdmin'));
    return;
  }
  const text = row.status === '0' ? t('common.enable') : t('common.disable');
  try {
    await proxy?.$modal.confirm(t('sysTenant.statusConfirm', { text, companyName: row.companyName }));
    await changeTenantStatus(row.id, row.tenantId, row.status);
    proxy?.$modal.msgSuccess(t('sysTenant.statusSuccess', { text }));
  } catch {
    row.status = row.status === '0' ? '1' : '0';
  }
};

// 取消按钮
const cancel = () => {
  reset();
  dialog.visible = false;
};

// 表单重置
const reset = () => {
  form.value = { ...initFormData };
  tenantFormRef.value?.resetFields();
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

// 多选框选中数据
const handleSelectionChange = (selection: TenantVO[]) => {
  ids.value = selection.map((item) => item.id);
  selectedTenantIds.value = selection.map((item) => item.tenantId);
  single.value = selection.length != 1;
  // 含管理租户时禁止批量删除
  multiple.value = !selection.length || selection.some((item) => isDefaultTenant(item.tenantId));
};

/** 新增按钮操作 */
const handleAdd = () => {
  reset();
  getTenantPackage();
  dialog.visible = true;
  dialog.title = t('sysTenant.addTenant');
};

/** 修改按钮操作 */
const handleUpdate = async (row?: TenantVO) => {
  reset();
  await getTenantPackage();
  const _id = row?.id || ids.value[0];
  const res = await getTenant(_id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = t('sysTenant.editTenant');
};

/** 提交按钮 */
const submitForm = () => {
  tenantFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      buttonLoading.value = true;
      if (form.value.id) {
        await updateTenant(form.value).finally(() => (buttonLoading.value = false));
      } else {
        await addTenant(form.value).finally(() => (buttonLoading.value = false));
      }
      proxy?.$modal.msgSuccess(t('common.operationSuccess'));
      dialog.visible = false;
      await getList();
    }
  });
};

/** 删除按钮操作 */
const handleDelete = async (row?: TenantVO) => {
  if (row ? isDefaultTenant(row.tenantId) : selectedTenantIds.value.some(isDefaultTenant)) {
    proxy?.$modal.msgWarning(t('sysTenant.cannotDeleteAdmin'));
    return;
  }
  const _ids = row?.id || ids.value;
  await proxy?.$modal.confirm(t('sysTenant.deleteConfirm', { ids: _ids }));
  loading.value = true;
  await delTenant(_ids).finally(() => (loading.value = false));
  await getList();
  proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
};

/** 同步租户套餐按钮操作 */
const handleSyncTenantPackage = async (row: TenantVO) => {
  try {
    await proxy?.$modal.confirm(t('sysTenant.syncPackageConfirm', { tenantId: row.tenantId }));
    loading.value = true;
    await syncTenantPackage(row.tenantId, row.packageId);
    await getList();
    proxy?.$modal.msgSuccess(t('sysTenant.syncSuccess'));
  } catch {
    return;
  } finally {
    loading.value = false;
  }
};

/** 导出按钮操作 */
const handleExport = () => {
  proxy?.download(
    'system/tenant/export',
    {
      ...queryParams.value
    },
    `tenant_${new Date().getTime()}.xlsx`
  );
};

/**同步租户字典*/
const handleSyncTenantDict = async () => {
  await proxy?.$modal.confirm(t('sysTenant.syncDictConfirm'));
  const res = await syncTenantDict();
  proxy?.$modal.msgSuccess(res.msg);
};

/**同步租户参数配置*/
const handleSyncTenantConfig = async () => {
  await proxy?.$modal.confirm(t('sysTenant.syncConfigConfirm'));
  const res = await syncTenantConfig();
  proxy?.$modal.msgSuccess(res.msg);
};

onMounted(() => {
  getList();
});
</script>
