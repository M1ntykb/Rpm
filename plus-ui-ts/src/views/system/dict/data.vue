<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <search-panel v-show="showSearch" ref="queryFormRef" :model="queryParams" :collapsible="false" @search="handleQuery" @reset="resetQuery">
        <el-form-item :label="t('sysDictData.dictName')" prop="dictType">
          <el-select v-model="queryParams.dictType">
            <el-option v-for="item in typeOptions" :key="item.dictId" :label="item.dictName" :value="item.dictType" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('sysDictData.dictLabel')" prop="dictLabel">
          <el-input v-model="queryParams.dictLabel" :placeholder="t('sysDictData.dictLabelPlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
      </search-panel>
    </transition>
    <el-card shadow="hover">
      <template #header>
        <action-bar>
          <el-button v-hasPermi="['system:dict:add']" type="primary" plain icon="Plus" @click="handleAdd">{{ t('common.add') }}</el-button>

          <el-button v-if="!isMobile" v-hasPermi="['system:dict:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">{{
            t('common.edit')
          }}</el-button>

          <el-button
            v-if="!isMobile"
            v-hasPermi="['system:dict:remove']"
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            @click="handleDelete()"
          >
            {{ t('common.delete') }}
          </el-button>

          <el-button v-hasPermi="['system:dict:export']" type="warning" plain icon="Download" @click="handleExport">{{
            t('common.export')
          }}</el-button>

          <el-button type="warning" plain icon="Close" @click="handleClose">{{ t('common.close') }}</el-button>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
          </template>
        </action-bar>
      </template>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column v-if="false" :label="t('sysDictData.dictCode')" align="center" prop="dictCode" />
        <el-table-column :label="t('sysDictData.dictLabel')" align="center" prop="dictLabel">
          <template #default="scope">
            <span
              v-if="(scope.row.listClass === '' || scope.row.listClass === 'default') && (scope.row.cssClass === '' || scope.row.cssClass == null)"
              >{{ scope.row.dictLabel }}</span
            >
            <el-tag
              v-else
              :type="scope.row.listClass === 'primary' || scope.row.listClass === 'default' ? 'primary' : scope.row.listClass"
              :class="scope.row.cssClass"
              >{{ scope.row.dictLabel }}</el-tag
            >
          </template>
        </el-table-column>
        <el-table-column :label="t('sysDictData.dictValue')" align="center" prop="dictValue" />
        <el-table-column :label="t('sysDictData.dictSort')" align="center" prop="dictSort" />
        <el-table-column :label="t('sysDictData.remark')" align="center" prop="remark" :show-overflow-tooltip="true" />
        <el-table-column :label="t('sysDictData.createTime')" align="center" prop="createTime" width="180">
          <template #default="scope">
            <span>{{ proxy.parseTime(scope.row.createTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('sysDictData.operation')" align="center" width="160" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip :content="t('common.edit')" placement="top">
              <el-button v-hasPermi="['system:dict:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('common.delete')" placement="top">
              <el-button v-hasPermi="['system:dict:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.dictCode"
          :title="row.dictLabel"
          :subtitle="row.dictValue"
          :fields="[
            { label: t('sysDictData.dictSort'), value: row.dictSort },
            { label: t('sysDictData.remark'), value: row.remark },
            { label: t('sysDictData.createTime'), value: proxy.parseTime(row.createTime) }
          ]"
        >
          <template #actions>
            <el-button v-hasPermi="['system:dict:edit']" link type="primary" size="small" @click="handleUpdate(row)">{{
              t('common.edit')
            }}</el-button>
            <el-button v-hasPermi="['system:dict:remove']" link type="danger" size="small" @click="handleDelete(row)">{{
              t('common.delete')
            }}</el-button>
          </template>
        </MobileDataCard>
        <empty-state v-if="!loading && !dataList.length" :description="t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <!-- 添加或修改参数配置对话框 -->
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="500px" append-to-body>
      <el-form ref="dataFormRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item :label="t('sysDictData.dictType')">
          <el-input v-model="form.dictType" :disabled="true" />
        </el-form-item>
        <el-form-item :label="t('sysDictData.dataLabel')" prop="dictLabel">
          <el-input v-model="form.dictLabel" :placeholder="t('sysDictData.dataLabelPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysDictData.dataValue')" prop="dictValue">
          <el-input v-model="form.dictValue" :placeholder="t('sysDictData.dataValuePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysDictData.cssClass')" prop="cssClass">
          <el-input v-model="form.cssClass" :placeholder="t('sysDictData.cssClassPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('sysDictData.displayOrder')" prop="dictSort">
          <el-input-number v-model="form.dictSort" controls-position="right" :min="0" />
        </el-form-item>
        <el-form-item :label="t('sysDictData.listClass')" prop="listClass">
          <el-select v-model="form.listClass">
            <el-option
              v-for="item in listClassOptions"
              :key="item.value"
              :label="item.label + '(' + item.value + ')'"
              :value="item.value"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item :label="t('sysDictData.remark')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :placeholder="t('sysDictData.contentPlaceholder')"></el-input>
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

<script setup name="Data" lang="ts">
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { useDictStore } from '@/store/modules/dict';
import { optionselect as getDictOptionselect, getType } from '@/api/system/dict/type';
import { listData, getData, delData, addData, updateData } from '@/api/system/dict/data';
import { DictTypeVO } from '@/api/system/dict/type/types';
import { DictDataForm, DictDataQuery, DictDataVO } from '@/api/system/dict/data/types';

const { t } = useI18n();
const { isMobile } = useMobileListView();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();

const dataList = ref<DictDataVO[]>([]);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const defaultDictType = ref('');
const typeOptions = ref<DictTypeVO[]>([]);

const dataFormRef = ref<ElFormInstance>();
const queryFormRef = ref<{ resetFields: () => void }>();

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

// 数据标签回显样式
const listClassOptions = computed(() => [
  { value: 'default', label: t('sysDictData.styleDefault') },
  { value: 'primary', label: t('sysDictData.stylePrimary') },
  { value: 'success', label: t('sysDictData.styleSuccess') },
  { value: 'info', label: t('sysDictData.styleInfo') },
  { value: 'warning', label: t('sysDictData.styleWarning') },
  { value: 'danger', label: t('sysDictData.styleDanger') }
]);

const initFormData: DictDataForm = {
  dictCode: undefined,
  dictLabel: '',
  dictValue: '',
  cssClass: '',
  listClass: 'primary',
  dictSort: 0,
  remark: ''
};
const data = reactive<PageData<DictDataForm, DictDataQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    dictName: '',
    dictType: '',
    dictLabel: ''
  },
  rules: {
    dictLabel: [{ required: true, message: t('sysDictData.dictLabelRequired'), trigger: 'blur' }],
    dictValue: [{ required: true, message: t('sysDictData.dictValueRequired'), trigger: 'blur' }],
    dictSort: [{ required: true, message: t('sysDictData.dictSortRequired'), trigger: 'blur' }]
  }
});

const { queryParams, form, rules } = toRefs(data);

/** 查询字典类型详细 */
const getTypes = async (dictId: string | number) => {
  const { data } = await getType(dictId);
  queryParams.value.dictType = data.dictType;
  defaultDictType.value = data.dictType;
  getList();
};

/** 查询字典类型列表 */
const getTypeList = async () => {
  const res = await getDictOptionselect();
  typeOptions.value = res.data;
};
/** 查询字典数据列表 */
const getList = async () => {
  loading.value = true;
  const res = await listData(queryParams.value);
  dataList.value = res.rows;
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
  dataFormRef.value?.resetFields();
};
/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};
/** 返回按钮操作 */
const handleClose = () => {
  proxy?.$tab.closeOpenPage({ path: '/system/dict' });
};
/** 重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value?.resetFields();
  queryParams.value.dictType = defaultDictType.value;
  handleQuery();
};
/** 新增按钮操作 */
const handleAdd = () => {
  reset();
  form.value.dictType = queryParams.value.dictType;
  dialog.visible = true;
  dialog.title = t('sysDictData.addDictData');
};
/** 多选框选中数据 */
const handleSelectionChange = (selection: DictDataVO[]) => {
  ids.value = selection.map((item) => item.dictCode);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
};
/** 修改按钮操作 */
const handleUpdate = async (row?: DictDataVO) => {
  reset();
  const dictCode = row?.dictCode || ids.value[0];
  const res = await getData(dictCode);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = t('sysDictData.editDictData');
};
/** 提交按钮 */
const submitForm = () => {
  dataFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      form.value.dictCode ? await updateData(form.value) : await addData(form.value);
      useDictStore().removeDict(queryParams.value.dictType);
      proxy?.$modal.msgSuccess(t('common.operationSuccess'));
      dialog.visible = false;
      await getList();
    }
  });
};
/** 删除按钮操作 */
const handleDelete = async (row?: DictDataVO) => {
  const dictCodes = row?.dictCode || ids.value;
  await proxy?.$modal.confirm(t('sysDictData.deleteConfirm', { dictCodes }));
  await delData(dictCodes);
  await getList();
  proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
  useDictStore().removeDict(queryParams.value.dictType);
};
/** 导出按钮操作 */
const handleExport = () => {
  proxy?.download(
    'system/dict/data/export',
    {
      ...queryParams.value
    },
    `dict_data_${new Date().getTime()}.xlsx`
  );
};

onMounted(() => {
  getTypes(route.params && (route.params.dictId as string));
  getTypeList();
});
</script>
