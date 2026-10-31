<template>
  <div class="page-container">
    <div class="mb-[10px]">
      <el-card shadow="hover">
        <el-form ref="queryFormRef" :model="queryParams" :inline="true">
          <el-form-item :label="t('monitorOnline.loginAddress')" prop="ipaddr">
            <el-input v-model="queryParams.ipaddr" :placeholder="t('monitorOnline.loginAddressPlaceholder')" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item :label="t('monitorOnline.userName')" prop="userName">
            <el-input v-model="queryParams.userName" :placeholder="t('monitorOnline.userNamePlaceholder')" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">{{ t('common.search') }}</el-button>
            <el-button icon="Refresh" @click="resetQuery">{{ t('common.reset') }}</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </div>
    <el-card shadow="hover">
      <el-table v-if="!isMobile" v-loading="loading" border :data="pagedOnlineList" style="width: 100%">
        <el-table-column :label="t('monitorOnline.index')" width="50" type="index" align="center">
          <template #default="scope">
            <span>{{ (queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1 }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('monitorOnline.tokenId')" align="center" prop="tokenId" :show-overflow-tooltip="true" />
        <el-table-column :label="t('monitorOnline.loginName')" align="center" prop="userName" :show-overflow-tooltip="true" />
        <el-table-column :label="t('monitorOnline.clientKey')" align="center" prop="clientKey" :show-overflow-tooltip="true" />
        <el-table-column :label="t('monitorOnline.deviceType')" align="center">
          <template #default="scope">
            <dict-tag :options="sys_device_type" :value="scope.row.deviceType" />
          </template>
        </el-table-column>
        <el-table-column :label="t('monitorOnline.deptName')" align="center" prop="deptName" :show-overflow-tooltip="true" />
        <el-table-column :label="t('monitorOnline.host')" align="center" prop="ipaddr" :show-overflow-tooltip="true" />
        <el-table-column :label="t('monitorOnline.loginLocation')" align="center" prop="loginLocation" :show-overflow-tooltip="true" />
        <el-table-column :label="t('monitorOnline.os')" align="center" prop="os" :show-overflow-tooltip="true" />
        <el-table-column :label="t('monitorOnline.browser')" align="center" prop="browser" :show-overflow-tooltip="true" />
        <el-table-column :label="t('monitorOnline.loginTime')" align="center" prop="loginTime" width="180">
          <template #default="scope">
            <span>{{ proxy.parseTime(scope.row.loginTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('monitorOnline.operation')" align="center" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip :content="t('monitorOnline.forceLogout')" placement="top">
              <el-button v-hasPermi="['monitor:online:forceLogout']" link type="primary" icon="Delete" @click="handleForceLogout(scope.row)">
              </el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in pagedOnlineList"
          :key="row.tokenId"
          :title="row.userName"
          :subtitle="row.ipaddr"
          :fields="[
            { label: t('monitorOnline.deptName'), value: row.deptName },
            { label: t('monitorOnline.loginLocation'), value: row.loginLocation },
            { label: t('monitorOnline.browser'), value: row.browser },
            { label: t('monitorOnline.loginTime'), value: proxy.parseTime(row.loginTime) }
          ]"
        >
          <template #status>
            <dict-tag :options="sys_device_type" :value="row.deviceType" />
          </template>
          <template #actions>
            <el-button v-hasPermi="['monitor:online:forceLogout']" link type="danger" size="small" @click="handleForceLogout(row)">{{
              t('monitorOnline.forceLogout')
            }}</el-button>
          </template>
        </MobileDataCard>
        <empty-state v-if="!loading && !pagedOnlineList.length" :description="t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" />
    </el-card>
  </div>
</template>

<script setup name="Online" lang="ts">
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { forceLogout, list as initData } from '@/api/monitor/online';
import { OnlineQuery, OnlineVO } from '@/api/monitor/online/types';
import api from '@/api/system/user';
import { to } from 'await-to-js';

const { t } = useI18n();
const { isMobile } = useMobileListView();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sys_device_type } = toRefs<any>(proxy?.useDict('sys_device_type'));

const onlineList = ref<OnlineVO[]>([]);
const pagedOnlineList = computed(() =>
  onlineList.value.slice((queryParams.value.pageNum - 1) * queryParams.value.pageSize, queryParams.value.pageNum * queryParams.value.pageSize)
);
const loading = ref(true);
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();

const queryParams = ref<OnlineQuery>({
  pageNum: 1,
  pageSize: 10,
  ipaddr: '',
  userName: ''
});

/** 查询登录日志列表 */
const getList = async () => {
  loading.value = true;
  const res = await initData(queryParams.value);
  onlineList.value = res.rows;
  total.value = res.total;
  loading.value = false;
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
/** 强退按钮操作 */
const handleForceLogout = async (row: OnlineVO) => {
  const [err] = await to(proxy?.$modal.confirm(t('monitorOnline.forceLogoutConfirm', { userName: row.userName })) as any);
  if (!err) {
    await forceLogout(row.tokenId);
    await getList();
    proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
  }
};

onMounted(() => {
  getList();
});
</script>
