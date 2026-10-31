<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <search-panel v-show="showSearch" ref="queryFormRef" :model="queryParams" :collapsible="false" @search="handleQuery" @reset="resetQuery">
        <el-form-item :label="t('sysOss.fileName')" prop="fileName">
          <el-input v-model="queryParams.fileName" :placeholder="t('sysOss.fileNamePlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('sysOss.originalName')" prop="originalName">
          <el-input v-model="queryParams.originalName" :placeholder="t('sysOss.originalNamePlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('sysOss.fileSuffix')" prop="fileSuffix">
          <el-input v-model="queryParams.fileSuffix" :placeholder="t('sysOss.fileSuffixPlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('sysOss.createTime')" style="width: 308px">
          <el-date-picker
            v-model="dateRangeCreateTime"
            value-format="YYYY-MM-DD HH:mm:ss"
            type="daterange"
            range-separator="-"
            :start-placeholder="t('common.startDate')"
            :end-placeholder="t('common.endDate')"
            :default-time="[new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)]"
          ></el-date-picker>
        </el-form-item>
        <el-form-item :label="t('sysOss.service')" prop="service">
          <el-input v-model="queryParams.service" :placeholder="t('sysOss.servicePlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
      </search-panel>
    </transition>

    <el-card shadow="hover">
      <template #header>
        <action-bar>
          <el-button v-hasPermi="['system:oss:upload']" type="primary" plain icon="Upload" @click="handleFile">{{
            t('sysOss.uploadFile')
          }}</el-button>

          <el-button v-hasPermi="['system:oss:upload']" type="primary" plain icon="Upload" @click="handleImage">{{
            t('sysOss.uploadImage')
          }}</el-button>

          <el-button
            v-if="!isMobile"
            v-hasPermi="['system:oss:remove']"
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            @click="handleDelete()"
          >
            {{ t('common.delete') }}
          </el-button>

          <el-button
            v-hasPermi="['system:oss:edit']"
            :type="previewListResource ? 'danger' : 'warning'"
            plain
            @click="handlePreviewListResource(!previewListResource)"
            >{{ t('sysOss.previewSwitch', { state: previewListResource ? t('common.disable') : t('common.enable') }) }}</el-button
          >

          <el-button v-hasPermi="['system:ossConfig:list']" type="info" plain icon="Operation" @click="handleOssConfig">{{
            t('sysOss.configManage')
          }}</el-button>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
          </template>
        </action-bar>
      </template>

      <el-table
        v-if="showTable && !isMobile"
        v-loading="loading"
        :data="ossList"
        border
        :header-cell-class-name="handleHeaderClass"
        @selection-change="handleSelectionChange"
        @header-click="handleHeaderCLick"
      >
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column v-if="false" :label="t('sysOss.ossId')" align="center" prop="ossId" />
        <el-table-column :label="t('sysOss.fileName')" align="center" prop="fileName" />
        <el-table-column :label="t('sysOss.originalName')" align="center" prop="originalName" />
        <el-table-column :label="t('sysOss.fileSuffix')" align="center" prop="fileSuffix" />
        <el-table-column :label="t('sysOss.fileDisplay')" align="center" prop="url">
          <template #default="scope">
            <ImagePreview
              v-if="previewListResource && checkFileSuffix(scope.row.fileSuffix)"
              :width="100"
              :height="100"
              :src="scope.row.url"
              :preview-src-list="[scope.row.url]"
            />
            <span v-if="!checkFileSuffix(scope.row.fileSuffix) || !previewListResource" v-text="scope.row.url" />
          </template>
        </el-table-column>
        <el-table-column :label="t('sysOss.createTime')" align="center" prop="createTime" width="180" sortable="custom">
          <template #default="scope">
            <span>{{ proxy.parseTime(scope.row.createTime, '{y}-{m}-{d}') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('sysOss.createBy')" align="center" prop="createByName" />
        <el-table-column :label="t('sysOss.service')" align="center" prop="service" sortable="custom" />
        <el-table-column :label="t('common.operation')" align="center" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip :content="t('sysOss.download')" placement="top">
              <el-button v-hasPermi="['system:oss:download']" link type="primary" icon="Download" @click="handleDownload(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="canPreviewRow(scope.row)" :content="t('sysOss.previewWindow')" placement="top">
              <el-button v-hasPermi="['system:oss:download']" link type="primary" icon="View" @click="handleFilePreview(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('common.delete')" placement="top">
              <el-button v-hasPermi="['system:oss:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div v-else-if="isMobile && showTable" v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in ossList"
          :key="row.ossId"
          :title="row.originalName || row.fileName"
          :subtitle="row.fileSuffix"
          :fields="[
            { label: t('sysOss.service'), value: row.service },
            { label: t('sysOss.createBy'), value: row.createByName },
            { label: t('sysOss.createTime'), value: proxy.parseTime(row.createTime, '{y}-{m}-{d}') }
          ]"
        >
          <template #actions>
            <el-button v-hasPermi="['system:oss:download']" link type="primary" size="small" @click="handleDownload(row)">{{
              t('sysOss.download')
            }}</el-button>
            <el-button
              v-if="canPreviewRow(row)"
              v-hasPermi="['system:oss:download']"
              link
              type="primary"
              size="small"
              @click="handleFilePreview(row)"
              >{{ t('sysOss.previewWindow') }}</el-button
            >
            <el-button v-hasPermi="['system:oss:remove']" link type="danger" size="small" @click="handleDelete(row)">{{
              t('common.delete')
            }}</el-button>
          </template>
        </MobileDataCard>
        <empty-state v-if="!loading && !ossList.length" :description="t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <!-- 添加或修改OSS对象存储对话框 -->
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="500px" append-to-body>
      <el-form ref="ossFormRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item :label="t('sysOss.fileName')">
          <fileUpload v-if="type === 0" v-model="form.file" />
          <imageUpload v-if="type === 1" v-model="form.file" />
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

<script setup name="Oss" lang="ts">
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { listOss, delOss } from '@/api/system/oss';
import ImagePreview from '@/components/ImagePreview/index.vue';
import { OssForm, OssQuery, OssVO } from '@/api/system/oss/types';
import { isPreviewableSuffix, isPreviewEnabled, openFilePreview } from '@/utils/filePreview';

const { t } = useI18n();
const { isMobile } = useMobileListView();
const router = useRouter();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const ossList = ref<OssVO[]>([]);
const showTable = ref(true);
const buttonLoading = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const type = ref(0);
const previewListResource = ref(true);
const dateRangeCreateTime = ref<[string, string]>(['', '']);

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

// 默认排序
const defaultSort = ref({ prop: 'createTime', order: 'ascending' });

const ossFormRef = ref<ElFormInstance>();
const queryFormRef = ref<{ resetFields: () => void }>();

const initFormData = {
  file: undefined
};
const data = reactive<PageData<OssForm, OssQuery>>({
  form: { ...initFormData },
  // 查询参数
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    fileName: '',
    originalName: '',
    fileSuffix: '',
    createTime: '',
    service: '',
    orderByColumn: defaultSort.value.prop,
    isAsc: defaultSort.value.order
  },
  rules: {
    file: [{ required: true, message: t('sysOss.fileRequired'), trigger: 'blur' }]
  }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询OSS对象存储列表 */
const getList = async () => {
  loading.value = true;
  try {
    const res = await proxy?.getConfigKey('sys.oss.previewListResource');
    previewListResource.value = res?.data === undefined ? true : res.data === 'true';
    const response = await listOss(proxy?.addDateRange(queryParams.value, dateRangeCreateTime.value, 'CreateTime'));
    ossList.value = response.rows;
    total.value = response.total;
    showTable.value = true;
  } catch (e) {
    ossList.value = [];
    total.value = 0;
    proxy?.$modal.msgError(t('sysOss.loadListFailed'));
  } finally {
    loading.value = false;
  }
};
function checkFileSuffix(fileSuffix: string | string[]) {
  const arr = ['.png', '.jpg', '.jpeg'];
  const suffixArray = Array.isArray(fileSuffix) ? fileSuffix : [fileSuffix];
  return suffixArray.some((suffix) => arr.includes(suffix.toLowerCase()));
}
/** 取消按钮 */
function cancel() {
  dialog.visible = false;
  reset();
}
/** 表单重置 */
function reset() {
  form.value = { ...initFormData };
  ossFormRef.value?.resetFields();
}
/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1;
  getList();
}
/** 重置按钮操作 */
function resetQuery() {
  showTable.value = false;
  dateRangeCreateTime.value = ['', ''];
  queryFormRef.value?.resetFields();
  queryParams.value.orderByColumn = defaultSort.value.prop;
  queryParams.value.isAsc = defaultSort.value.order;
  handleQuery();
}
/** 选择条数  */
function handleSelectionChange(selection: OssVO[]) {
  ids.value = selection.map((item) => item.ossId);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
}
/** 设置列的排序为我们自定义的排序 */
const handleHeaderClass = ({ column }: any): any => {
  column.order = column.multiOrder;
};
/** 点击表头进行排序 */
const handleHeaderCLick = (column: any) => {
  if (column.sortable !== 'custom') {
    return;
  }
  switch (column.multiOrder) {
    case 'descending':
      column.multiOrder = 'ascending';
      break;
    case 'ascending':
      column.multiOrder = '';
      break;
    default:
      column.multiOrder = 'descending';
      break;
  }
  handleOrderChange(column.property, column.multiOrder);
};
const handleOrderChange = (prop: string, order: string) => {
  const orderByArr = queryParams.value.orderByColumn ? queryParams.value.orderByColumn.split(',') : [];
  const isAscArr = queryParams.value.isAsc ? queryParams.value.isAsc.split(',') : [];
  const propIndex = orderByArr.indexOf(prop);
  if (propIndex !== -1) {
    if (order) {
      //排序里已存在 只修改排序
      isAscArr[propIndex] = order;
    } else {
      //如果order为null 则删除排序字段和属性
      isAscArr.splice(propIndex, 1); //删除排序
      orderByArr.splice(propIndex, 1); //删除属性
    }
  } else {
    //排序里不存在则新增排序
    orderByArr.push(prop);
    isAscArr.push(order);
  }
  //合并排序
  queryParams.value.orderByColumn = orderByArr.join(',');
  queryParams.value.isAsc = isAscArr.join(',');
  getList();
};
/** 任务日志列表查询 */
const handleOssConfig = () => {
  router.push('/system/oss-config/index');
};
/** 文件按钮操作 */
const handleFile = () => {
  reset();
  type.value = 0;
  dialog.visible = true;
  dialog.title = t('sysOss.uploadFile');
};
/** 图片按钮操作 */
const handleImage = () => {
  reset();
  type.value = 1;
  dialog.visible = true;
  dialog.title = t('sysOss.uploadImage');
};
/** 提交按钮 */
const submitForm = () => {
  dialog.visible = false;
  getList();
};
/** 下载按钮操作 */
const handleDownload = (row: OssVO) => {
  proxy?.$download.oss(row.ossId);
};

const canPreviewRow = (row: OssVO) => {
  return isPreviewEnabled() && isPreviewableSuffix(row.fileSuffix);
};

const handleFilePreview = async (row: OssVO) => {
  await openFilePreview(row.ossId);
};

/** 预览开关按钮  */
const handlePreviewListResource = async (preview: boolean) => {
  const text = preview ? t('common.enable') : t('common.disable');
  try {
    await proxy?.$modal.confirm(t('sysOss.previewConfirm', { text }));
    await proxy?.updateConfigByKey('sys.oss.previewListResource', preview);
    await getList();
    proxy?.$modal.msgSuccess(t('sysOss.statusSuccess', { text }));
  } catch {
    return;
  }
};
/** 删除按钮操作 */
const handleDelete = async (row?: OssVO) => {
  const ossIds = row?.ossId || ids.value;
  try {
    await proxy?.$modal.confirm(t('sysOss.deleteConfirm', { ossIds }));
    loading.value = true;
    await delOss(ossIds).finally(() => (loading.value = false));
    await getList();
    proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
  } catch (e) {
    if (e !== 'cancel') {
      proxy?.$modal.msgError(t('sysOss.deleteFailed'));
    }
  }
};

onMounted(() => {
  getList();
});
</script>
