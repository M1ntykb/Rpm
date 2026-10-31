<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <div v-show="showSearch" class="mb-[10px]">
        <el-card shadow="hover">
          <el-form ref="queryFormRef" :model="queryParams" :inline="true">
            <el-form-item :label="t('monitorOperlog.operIp')" prop="operIp">
              <el-input v-model="queryParams.operIp" :placeholder="t('monitorOperlog.operIpPlaceholder')" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item :label="t('monitorOperlog.title')" prop="title">
              <el-input v-model="queryParams.title" :placeholder="t('monitorOperlog.titlePlaceholder')" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item :label="t('monitorOperlog.operName')" prop="operName">
              <el-input v-model="queryParams.operName" :placeholder="t('monitorOperlog.operNamePlaceholder')" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item :label="t('monitorOperlog.type')" prop="businessType">
              <el-select v-model="queryParams.businessType" :placeholder="t('monitorOperlog.businessTypePlaceholder')" clearable>
                <el-option v-for="dict in sys_oper_type" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('common.status')" prop="status">
              <el-select v-model="queryParams.status" :placeholder="t('monitorOperlog.statusPlaceholder')" clearable>
                <el-option v-for="dict in sys_common_status" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('monitorOperlog.operTime')" style="width: 308px">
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
            <el-form-item>
              <el-button type="primary" icon="Search" @click="handleQuery">{{ t('common.search') }}</el-button>
              <el-button icon="Refresh" @click="resetQuery">{{ t('common.reset') }}</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </div>
    </transition>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button
              v-if="!isMobile"
              v-hasPermi="['monitor:operlog:remove']"
              type="danger"
              plain
              icon="Delete"
              :disabled="multiple"
              @click="handleDelete()"
            >
              {{ t('common.delete') }}
            </el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['monitor:operlog:remove']" type="danger" plain icon="WarnTriangleFilled" @click="handleClean">
              {{ t('monitorOperlog.clean') }}
            </el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['monitor:operlog:export']" type="warning" plain icon="Download" @click="handleExport">
              {{ t('common.export') }}
            </el-button>
          </el-col>
          <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
        </el-row>
      </template>

      <el-table
        v-if="!isMobile"
        ref="operLogTableRef"
        v-loading="loading"
        :data="operlogList"
        border
        :default-sort="defaultSort"
        @selection-change="handleSelectionChange"
        @sort-change="handleSortChange"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column :label="t('monitorOperlog.operId')" align="center" prop="operId" />
        <el-table-column :label="t('monitorOperlog.title')" align="center" prop="title" :show-overflow-tooltip="true" />
        <el-table-column :label="t('monitorOperlog.businessType')" align="center" prop="businessType">
          <template #default="scope">
            <dict-tag :options="sys_oper_type" :value="scope.row.businessType" />
          </template>
        </el-table-column>
        <el-table-column
          :label="t('monitorOperlog.operName')"
          align="center"
          width="110"
          prop="operName"
          :show-overflow-tooltip="true"
          sortable="custom"
          :sort-orders="['descending', 'ascending']"
        />
        <el-table-column :label="t('monitorOperlog.deptName')" align="center" prop="deptName" width="130" :show-overflow-tooltip="true" />
        <el-table-column :label="t('monitorOperlog.operIp')" align="center" prop="operIp" width="130" :show-overflow-tooltip="true" />
        <el-table-column :label="t('monitorOperlog.operStatus')" align="center" prop="status">
          <template #default="scope">
            <dict-tag :options="sys_common_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column
          :label="t('monitorOperlog.operDate')"
          align="center"
          prop="operTime"
          width="180"
          sortable="custom"
          :sort-orders="['descending', 'ascending']"
        >
          <template #default="scope">
            <span>{{ proxy.parseTime(scope.row.operTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column
          :label="t('monitorOperlog.costTime')"
          align="center"
          prop="costTime"
          width="110"
          :show-overflow-tooltip="true"
          sortable="custom"
          :sort-orders="['descending', 'ascending']"
        >
          <template #default="scope">
            <span>{{ scope.row.costTime }}{{ t('monitorOperlog.ms') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('monitorOperlog.operation')" fixed="right" align="center" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip :content="t('monitorOperlog.detail')" placement="top">
              <el-button v-hasPermi="['monitor:operlog:query']" link type="primary" icon="View" @click="handleView(scope.row)"> </el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in operlogList"
          :key="row.operId"
          :title="row.title"
          :subtitle="row.operName"
          :fields="[
            { label: t('monitorOperlog.businessType'), value: typeFormat(row) },
            { label: t('monitorOperlog.operIp'), value: row.operIp },
            { label: t('monitorOperlog.deptName'), value: row.deptName },
            { label: t('monitorOperlog.operDate'), value: proxy.parseTime(row.operTime) }
          ]"
        >
          <template #status>
            <dict-tag :options="sys_common_status" :value="row.status" />
          </template>
          <template #actions>
            <el-button v-hasPermi="['monitor:operlog:query']" link type="primary" size="small" @click="handleView(row)">{{
              t('monitorOperlog.detail')
            }}</el-button>
            <el-button v-hasPermi="['monitor:operlog:remove']" link type="danger" size="small" @click="handleDelete(row)">{{
              t('common.delete')
            }}</el-button>
          </template>
        </MobileDataCard>
        <empty-state v-if="!loading && !operlogList.length" :description="t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <!-- 操作日志详细 -->
    <OperInfoDialog ref="operInfoDialogRef" />
  </div>
</template>

<script setup name="Operlog" lang="ts">
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { list, delOperlog, cleanOperlog } from '@/api/monitor/operlog';
import { OperLogForm, OperLogQuery, OperLogVO } from '@/api/monitor/operlog/types';
import OperInfoDialog from './oper-info-dialog.vue';

const { t } = useI18n();
const { isMobile } = useMobileListView();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sys_oper_type, sys_common_status } = toRefs<any>(proxy?.useDict('sys_oper_type', 'sys_common_status'));

const operlogList = ref<OperLogVO[]>([]);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref<Array<number | string>>([]);
const multiple = ref(true);
const total = ref(0);
const dateRange = ref<[string, string]>(['', '']);
const defaultSort = ref<any>({ prop: 'operTime', order: 'descending' });

const operLogTableRef = ref<ElTableInstance>();
const queryFormRef = ref<ElFormInstance>();

const data = reactive<PageData<OperLogForm, OperLogQuery>>({
  form: {
    operId: undefined,
    tenantId: undefined,
    title: '',
    businessType: 0,
    businessTypes: undefined,
    method: '',
    requestMethod: '',
    operatorType: 0,
    operName: '',
    deptName: '',
    operUrl: '',
    operIp: '',
    operLocation: '',
    operParam: '',
    jsonResult: '',
    status: 0,
    errorMsg: '',
    operTime: '',
    costTime: 0
  },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    operIp: '',
    title: '',
    operName: '',
    businessType: '',
    status: '',
    orderByColumn: defaultSort.value.prop,
    isAsc: defaultSort.value.order
  },
  rules: {}
});

const { queryParams, form } = toRefs(data);

/** 查询登录日志 */
const getList = async () => {
  loading.value = true;
  const res = await list(proxy?.addDateRange(queryParams.value, dateRange.value));
  operlogList.value = res.rows;
  total.value = res.total;
  loading.value = false;
};
/** 操作日志类型字典翻译 */
const typeFormat = (row: Pick<OperLogForm, 'businessType'>) => {
  return proxy?.selectDictLabel(sys_oper_type.value, row.businessType);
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
  queryParams.value.pageNum = 1;
  operLogTableRef.value?.sort(defaultSort.value.prop, defaultSort.value.order);
};
/** 多选框选中数据 */
const handleSelectionChange = (selection: OperLogVO[]) => {
  ids.value = selection.map((item) => item.operId);
  multiple.value = !selection.length;
};
/** 排序触发事件 */
const handleSortChange = (column: any) => {
  queryParams.value.orderByColumn = column.prop;
  queryParams.value.isAsc = column.order;
  getList();
};

const operInfoDialogRef = ref<InstanceType<typeof OperInfoDialog>>();
/** 详细按钮操作 */
const handleView = (row: OperLogVO) => {
  operInfoDialogRef.value.openDialog(row);
};

/** 删除按钮操作 */
const handleDelete = async (row?: OperLogVO) => {
  const operIds = row?.operId || ids.value;
  await proxy?.$modal.confirm(t('monitorOperlog.deleteConfirm', { operIds }));
  await delOperlog(operIds);
  await getList();
  proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
};

/** 清空按钮操作 */
const handleClean = async () => {
  await proxy?.$modal.confirm(t('monitorOperlog.cleanConfirm'));
  await cleanOperlog();
  await getList();
  proxy?.$modal.msgSuccess(t('monitorOperlog.cleanSuccess'));
};

/** 导出按钮操作 */
const handleExport = () => {
  proxy?.download(
    'monitor/operlog/export',
    {
      ...queryParams.value
    },
    `config_${new Date().getTime()}.xlsx`
  );
};
onMounted(() => {
  getList();
});
</script>
