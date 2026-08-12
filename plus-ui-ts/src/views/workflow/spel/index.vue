<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <div v-show="showSearch" class="mb-[10px]">
        <el-card shadow="hover">
          <el-form ref="queryFormRef" :model="queryParams" :inline="true">
            <el-form-item :label="t('workflowSpel.componentName')" prop="componentName">
              <el-input v-model="queryParams.componentName" :placeholder="t('workflowSpel.componentNamePh')" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item :label="t('workflowSpel.methodName')" prop="methodName">
              <el-input v-model="queryParams.methodName" :placeholder="t('workflowSpel.methodNamePh')" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Search" @click="handleQuery">{{ t('workflowTaskWait.search') }}</el-button>
              <el-button icon="Refresh" @click="resetQuery">{{ t('workflowTaskWait.reset') }}</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </div>
    </transition>

    <el-card shadow="never">
      <template #header>
        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['workflow:spel:add']">{{
              t('workflowProcessDefinition.add')
            }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()" v-hasPermi="['workflow:spel:edit']">{{
              t('workflowProcessDefinition.edit')
            }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()" v-hasPermi="['workflow:spel:remove']">{{
              t('workflowProcessDefinition.delete')
            }}</el-button>
          </el-col>
          <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>
      </template>

      <el-table v-loading="loading" border :data="spelList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column :label="t('workflowTaskWait.index')" type="index" width="60" align="center">
          <template #default="scope">
            <span>{{ (queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1 }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowSpel.componentName')" align="center">
          <template #default="scope">
            {{ scope.row.componentName || t('rpmApproval.dash') }}
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowSpel.methodNameCol')" align="center">
          <template #default="scope">
            {{ scope.row.methodName || t('rpmApproval.dash') }}
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowSpel.paramNames')" align="center">
          <template #default="scope">
            {{ scope.row.methodParams || t('rpmApproval.dash') }}
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowSpel.spelExpr')" align="center" prop="viewSpel" />
        <el-table-column :label="t('workflowMyDocument.instanceState')" align="center" prop="status">
          <template #default="scope">
            <el-tag v-if="scope.row.status === '0'">{{ t('workflowSpel.statusNormal') }}</el-tag>
            <el-tag v-else>{{ t('workflowSpel.statusDisabled') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowSpel.remark')" align="center">
          <template #default="scope">
            {{ scope.row.remark || t('rpmApproval.dash') }}
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowTaskWait.actions')" align="center" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip :content="t('workflowCategory.tooltipEdit')" placement="top">
              <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['workflow:spel:edit']"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('workflowCategory.tooltipDelete')" placement="top">
              <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['workflow:spel:remove']"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
    </el-card>
    <!-- 添加或修改流程spel表达式定义对话框 -->
    <el-dialog :title="dialog.title" v-model="dialog.visible" width="550px" append-to-body>
      <el-form ref="spelFormRef" :model="form" :rules="spelFormRules" label-width="100px">
        <el-form-item :label="t('workflowSpel.componentName')" prop="componentName">
          <el-input v-model="form.componentName" :placeholder="t('workflowSpel.componentNamePh')" @input="updateViewSpel" />
          <template #label>
            <span>
              <el-tooltip :content="t('workflowSpel.tipComponentBean')" placement="top">
                <el-icon><question-filled /></el-icon>
              </el-tooltip>
              {{ t('workflowSpel.componentName') }}
            </span>
          </template>
        </el-form-item>
        <el-form-item :label="t('workflowSpel.methodNameCol')" prop="methodName">
          <el-input v-model="form.methodName" :placeholder="t('workflowSpel.methodNamePh')" @input="updateViewSpel" />
          <template #label>
            <span>
              <el-tooltip :content="t('workflowSpel.tipMethodName')" placement="top">
                <el-icon><question-filled /></el-icon>
              </el-tooltip>
              {{ t('workflowSpel.methodNameCol') }}
            </span>
          </template>
        </el-form-item>
        <el-form-item :label="t('workflowSpel.methodParams')" prop="methodParams">
          <el-input v-model="form.methodParams" :placeholder="t('workflowSpel.methodParamsPh')" @input="updateViewSpel" />
          <template #label>
            <span>
              <el-tooltip :content="t('workflowSpel.tipMethodParams')" placement="top">
                <el-icon><question-filled /></el-icon>
              </el-tooltip>
              {{ t('workflowSpel.methodParams') }}
            </span>
          </template>
        </el-form-item>

        <el-form-item :label="t('workflowSpel.spelExpr')">
          <span class="preview-box">
            {{ form.viewSpel || t('workflowSpel.previewExample') }}
          </span>
        </el-form-item>
        <el-form-item :label="t('workflowMyDocument.instanceState')" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :label="dict.value">
              {{ dict.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('workflowSpel.remark')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="3" :placeholder="t('workflowSpel.remarkPh')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :loading="buttonLoading" type="primary" @click="submitForm">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
          <el-button @click="cancel">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Spel" lang="ts">
import { computed } from 'vue';
import { useI18n } from 'vue-i18n';
import { listSpel, getSpel, delSpel, addSpel, updateSpel } from '@/api/workflow/spel';
import { SpelVO, SpelQuery, SpelForm } from '@/api/workflow/spel/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { sys_normal_disable } = toRefs<any>(proxy?.useDict('sys_normal_disable'));

const spelList = ref<SpelVO[]>([]);
const buttonLoading = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();
const spelFormRef = ref<ElFormInstance>();

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

const initFormData: SpelForm = {
  id: undefined,
  componentName: undefined,
  methodName: undefined,
  methodParams: undefined,
  viewSpel: undefined,
  status: '0',
  remark: undefined
};
const data = reactive<PageData<SpelForm, SpelQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    componentName: undefined,
    methodName: undefined,
    methodParams: undefined,
    viewSpel: undefined,
    status: '0',
    params: {}
  },
  rules: {}
});

const { queryParams, form } = toRefs(data);

const spelFormRules = computed(() => ({
  status: [{ required: true, message: t('workflowSpel.validationStatus'), trigger: 'change' }]
}));

/** 查询流程spel表达式定义列表 */
const getList = async () => {
  loading.value = true;
  const res = await listSpel(queryParams.value);
  spelList.value = res.rows;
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
  spelFormRef.value?.resetFields();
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
const handleSelectionChange = (selection: SpelVO[]) => {
  ids.value = selection.map((item) => item.id);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
};

/** 新增按钮操作 */
const handleAdd = () => {
  reset();
  dialog.visible = true;
  dialog.title = t('workflowSpel.dialogAdd');
};

/** 修改按钮操作 */
const handleUpdate = async (row?: SpelVO) => {
  reset();
  const _id = row?.id || ids.value[0];
  const res = await getSpel(_id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = t('workflowSpel.dialogEdit');
};

/** 提交按钮 */
const submitForm = () => {
  spelFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      buttonLoading.value = true;
      if (form.value.id) {
        await updateSpel(form.value).finally(() => (buttonLoading.value = false));
      } else {
        await addSpel(form.value).finally(() => (buttonLoading.value = false));
      }
      proxy?.$modal.msgSuccess(t('workflowTaskWait.operationSuccess'));
      dialog.visible = false;
      await getList();
    }
  });
};

/** 删除按钮操作 */
const handleDelete = async (row?: SpelVO) => {
  const _ids = row?.id || ids.value;
  const idStr = Array.isArray(_ids) ? _ids.join(',') : String(_ids);
  await proxy?.$modal.confirm(t('workflowSpel.deleteConfirm', { id: idStr })).finally(() => (loading.value = false));
  await delSpel(_ids);
  proxy?.$modal.msgSuccess(t('workflowMyDocument.deleteSuccess'));
  await getList();
};

/** 更新 spel 预览值并决定是否显示输入框 */
const updateViewSpel = () => {
  const comp = (form.value.componentName || '').trim();
  const method = (form.value.methodName || '').trim();
  const paramStr = (form.value.methodParams || '').trim();

  if (!comp && !method && !paramStr) {
    form.value.viewSpel = '';
    return;
  }

  // 替换变量值：只有参数存在，组件和方法都不存在
  if (!comp && !method && paramStr) {
    const paramList = paramStr
      .split(',')
      .map((p) => p.trim())
      .filter((p) => p.length > 0);

    if (paramList.length === 1) {
      form.value.viewSpel = `\${${paramList[0]}}`;
      return;
    }
  }

  // 如果缺少组件或方法，提示填写
  if (!comp || !method) {
    form.value.viewSpel = t('workflowSpel.fillComponentMethod');
    return;
  }

  let paramList = [];

  if (paramStr) {
    // 分割并过滤掉空参数
    paramList = paramStr
      .split(',')
      .map((p) => p.trim())
      .filter((p) => p.length > 0);
  }

  const paramPart = paramList.length > 0 ? '(' + paramList.map((p) => `#${p}`).join(',') + ')' : '()';

  form.value.viewSpel = `#{@${comp}.${method}${paramPart}}`;
};

/** 监听所有字段变化 */
watch(() => [form.value.componentName, form.value.methodName, form.value.methodParams], updateViewSpel);

onMounted(() => {
  getList();
});
</script>
<style lang="scss">
.preview-box {
  width: 100%;
  padding: 10px 12px;
  background-color: var(--el-fill-color-light, #f5f7fa);
  border-radius: 4px;
  color: var(--el-text-color-primary, #333);
  font-family: monospace; /* 等宽字体更清晰 */
  white-space: nowrap; /* 禁止换行 */
  overflow-x: auto; /* 超出宽度时显示水平滚动条 */
  min-height: 36px; /* 与 el-input 高度对齐 */
  line-height: 1.5;
}
</style>
