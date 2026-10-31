<template>
  <div class="page-container">
    <el-row :gutter="20">
      <!-- 流程分类树 -->
      <el-col :lg="4" :xs="24" style="">
        <el-card shadow="hover">
          <div v-if="isMobile" class="mobile-tree-toggle">
            <span>{{ t('workflowMyDocument.categoryFilterPh') }}</span>
            <el-button text type="primary" @click="treeCollapsed = !treeCollapsed">
              {{ treeCollapsed ? t('common.expandFilter') : t('common.collapseFilter') }}
            </el-button>
          </div>
          <template v-if="!isMobile || !treeCollapsed">
            <el-input v-model="categoryName" :placeholder="t('workflowMyDocument.categoryFilterPh')" prefix-icon="Search" clearable />
            <el-tree
              ref="categoryTreeRef"
              class="mt-2"
              node-key="id"
              :data="categoryOptions"
              :props="{ label: 'label', children: 'children' } as any"
              :expand-on-click-node="false"
              :filter-node-method="filterNode"
              highlight-current
              default-expand-all
              @node-click="handleNodeClick"
            ></el-tree>
          </template>
        </el-card>
      </el-col>
      <el-col :lg="20" :xs="24">
        <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
          <div v-show="showSearch" class="mb-[10px]">
            <el-card shadow="hover">
              <el-form v-show="showSearch" ref="queryFormRef" :model="queryParams" :inline="true" label-width="120px">
                <el-form-item :label="t('workflowTaskWait.flowName')" prop="flowName">
                  <el-input v-model="queryParams.flowName" :placeholder="t('workflowTaskWait.flowNamePh')" clearable @keyup.enter="handleQuery" />
                </el-form-item>
                <el-form-item :label="t('workflowTaskWait.flowCode')" prop="flowCode">
                  <el-input v-model="queryParams.flowCode" :placeholder="t('workflowTaskWait.flowCodePh')" clearable @keyup.enter="handleQuery" />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" icon="Search" @click="handleQuery">{{ t('workflowTaskWait.search') }}</el-button>
                  <el-button icon="Refresh" @click="resetQuery">{{ t('workflowTaskWait.reset') }}</el-button>
                </el-form-item>
              </el-form>
            </el-card>
          </div>
        </transition>
        <el-card shadow="hover">
          <template #header>
            <el-row :gutter="10" class="mb8">
              <el-col v-hasPermi="['workflow:definition:edit']" :span="1.5">
                <el-button type="primary" icon="Plus" @click="handleAdd()">{{ t('workflowProcessDefinition.add') }}</el-button>
              </el-col>
              <el-col v-hasPermi="['workflow:definition:edit']" :span="1.5">
                <el-button type="success" icon="Edit" :disabled="single" @click="handleUpdate()">{{ t('workflowProcessDefinition.edit') }}</el-button>
              </el-col>
              <el-col v-hasPermi="['workflow:definition:edit']" :span="1.5">
                <el-button type="danger" icon="Delete" :disabled="multiple" @click="handleDelete()">{{
                  t('workflowProcessDefinition.delete')
                }}</el-button>
              </el-col>
              <el-col v-hasPermi="['workflow:definition:edit']" :span="1.5">
                <el-button type="primary" icon="UploadFilled" @click="uploadDialog.visible = true">{{
                  t('workflowProcessDefinition.deployFile')
                }}</el-button>
              </el-col>
              <el-col v-hasPermi="['workflow:definition:edit']" :span="1.5">
                <el-button type="warning" icon="Download" :disabled="single" @click="handleExportDef">{{
                  t('workflowProcessDefinition.export')
                }}</el-button>
              </el-col>
              <right-toolbar v-model:show-search="showSearch" @query-table="handleQuery"></right-toolbar>
            </el-row>
          </template>
          <el-tabs v-model="activeName" class="demo-tabs" @tab-click="handleClick">
            <el-tab-pane :label="t('workflowProcessDefinition.tabPublished')" name="0"></el-tab-pane>
            <el-tab-pane v-if="canEditDefinition" :label="t('workflowProcessDefinition.tabUnpublished')" name="1"></el-tab-pane>
            <el-table v-if="!isMobile" v-loading="loading" border :data="processDefinitionList" @selection-change="handleSelectionChange">
              <el-table-column v-if="canEditDefinition" type="selection" width="55" align="center" />
              <el-table-column align="center" prop="id" label="id" v-if="false"></el-table-column>
              <el-table-column align="center" prop="flowName" :label="t('workflowTaskWait.flowName')" :show-overflow-tooltip="true"></el-table-column>
              <el-table-column
                align="center"
                prop="flowCode"
                :label="t('workflowProcessInstance.identifierKey')"
                :show-overflow-tooltip="true"
              ></el-table-column>
              <el-table-column
                align="center"
                prop="categoryName"
                :label="t('workflowTaskWait.categoryName')"
                :show-overflow-tooltip="true"
              ></el-table-column>
              <el-table-column align="center" prop="version" :label="t('workflowTaskWait.version')" width="80">
                <template #default="scope"> v{{ scope.row.version }}.0</template>
              </el-table-column>
              <el-table-column
                v-if="canEditDefinition"
                align="center"
                prop="activityStatus"
                :label="t('workflowProcessDefinition.activityStatus')"
                width="130"
              >
                <template #default="scope">
                  <el-switch
                    v-model="scope.row.activityStatus"
                    :active-value="1"
                    :inactive-value="0"
                    @change="(status) => handleProcessDefState(scope.row, status)"
                  />
                </template>
              </el-table-column>
              <el-table-column align="center" prop="isPublish" :label="t('workflowProcessDefinition.publishStatus')" width="100">
                <template #default="scope">
                  <el-tag v-if="scope.row.isPublish == 0" type="danger">{{ t('workflowProcessDefinition.tagUnpublished') }}</el-tag>
                  <el-tag v-else-if="scope.row.isPublish == 1" type="success">{{ t('workflowProcessDefinition.tagPublished') }}</el-tag>
                  <el-tag v-else type="danger">{{ t('workflowProcessDefinition.tagInvalid') }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column
                fixed="right"
                :label="t('workflowTaskWait.actions')"
                align="center"
                :width="canEditDefinition ? 170 : 100"
                class-name="small-padding fixed-width"
              >
                <template #default="scope">
                  <el-row v-if="canEditDefinition" :gutter="10" class="mb8">
                    <el-col :span="1.5">
                      <el-button link type="primary" size="small" icon="Delete" @click="handleDelete(scope.row)">{{
                        t('workflowProcessDefinition.deleteFlow')
                      }}</el-button>
                    </el-col>
                    <el-col :span="1.5">
                      <el-button link type="primary" size="small" icon="CopyDocument" @click="handleCopyDef(scope.row)">{{
                        t('workflowProcessDefinition.copyFlow')
                      }}</el-button>
                    </el-col>
                  </el-row>
                  <el-row :gutter="10" class="mb8">
                    <el-col :span="1.5">
                      <el-button
                        v-if="canEditDefinition && scope.row.isPublish === 0"
                        link
                        type="primary"
                        icon="Pointer"
                        size="small"
                        @click="design(scope.row)"
                      >
                        {{ t('workflowProcessDefinition.designFlow') }}
                      </el-button>
                      <el-button v-else link type="primary" icon="View" size="small" @click="designView(scope.row)">
                        {{ t('workflowProcessDefinition.viewFlow') }}
                      </el-button>
                    </el-col>
                    <el-col v-if="canEditDefinition && scope.row.isPublish !== 1" :span="1.5">
                      <el-button link type="primary" size="small" icon="CircleCheck" @click="handlePublish(scope.row)">{{
                        t('workflowProcessDefinition.publishFlow')
                      }}</el-button>
                    </el-col>
                  </el-row>
                </template>
              </el-table-column>
            </el-table>
            <div v-else v-loading="loading" class="mobile-card-list">
              <MobileDataCard
                v-for="row in processDefinitionList"
                :key="row.id"
                :title="row.flowName"
                :subtitle="row.flowCode"
                :fields="[
                  { label: t('workflowTaskWait.categoryName'), value: row.categoryName },
                  { label: t('workflowTaskWait.version'), value: `v${row.version}.0` }
                ]"
              >
                <template #status>
                  <el-tag v-if="row.isPublish == 0" type="danger">{{ t('workflowProcessDefinition.tagUnpublished') }}</el-tag>
                  <el-tag v-else-if="row.isPublish == 1" type="success">{{ t('workflowProcessDefinition.tagPublished') }}</el-tag>
                  <el-tag v-else type="danger">{{ t('workflowProcessDefinition.tagInvalid') }}</el-tag>
                </template>
                <template #actions>
                  <el-button v-if="canEditDefinition && row.isPublish === 0" link type="primary" size="small" @click="design(row)">{{
                    t('workflowProcessDefinition.designFlow')
                  }}</el-button>
                  <el-button v-else link type="primary" size="small" @click="designView(row)">{{
                    t('workflowProcessDefinition.viewFlow')
                  }}</el-button>
                  <el-button v-if="canEditDefinition && row.isPublish !== 1" link type="primary" size="small" @click="handlePublish(row)">{{
                    t('workflowProcessDefinition.publishFlow')
                  }}</el-button>
                  <el-button v-if="canEditDefinition" link type="primary" size="small" @click="handleCopyDef(row)">{{
                    t('workflowProcessDefinition.copyFlow')
                  }}</el-button>
                  <el-button v-if="canEditDefinition" link type="danger" size="small" @click="handleDelete(row)">{{
                    t('workflowProcessDefinition.deleteFlow')
                  }}</el-button>
                </template>
              </MobileDataCard>
              <empty-state v-if="!loading && !processDefinitionList.length" :description="t('common.empty')" />
            </div>
            <pagination
              v-show="total > 0"
              v-model:page="queryParams.pageNum"
              v-model:limit="queryParams.pageSize"
              :total="total"
              @pagination="getPageList"
            />
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>

    <!-- 部署文件 -->
    <el-dialog v-if="uploadDialog.visible" v-model="uploadDialog.visible" :title="t('workflowProcessDefinition.dialogDeployTitle')" width="30%">
      <div v-loading="uploadDialogLoading">
        <div class="mb5">
          <el-text class="mx-1" size="large"><span class="text-danger">*</span>{{ t('workflowProcessDefinition.deployCategoryLabel') }}</el-text>
          <el-tree-select
            v-model="selectCategory"
            :data="categoryOptions"
            :props="{ value: 'id', label: 'label', children: 'children' } as any"
            filterable
            value-key="id"
            :render-after-expand="false"
            check-strictly
            style="width: 240px"
          />
        </div>
        <el-upload
          class="upload-demo"
          drag
          multiple
          accept="application/json,application/text"
          :before-upload="handlerBeforeUpload"
          :http-request="handlerImportDefinition"
        >
          <el-icon class="UploadFilled"><upload-filled /></el-icon>
          <div class="el-upload__text">
            <em>{{ t('workflowProcessDefinition.uploadClickJson') }}</em>
          </div>
          <div class="el-upload__text">{{ t('workflowProcessDefinition.uploadJsonOnly') }}</div>
          <div class="el-upload__text">{{ t('workflowProcessDefinition.uploadPsNote') }}</div>
        </el-upload>
      </div>
    </el-dialog>

    <!-- 新增/编辑流程定义 -->
    <el-dialog v-model="modelDialog.visible" :title="modelDialog.title" width="650px" append-to-body :close-on-click-modal="false">
      <template #footer>
        <el-form ref="defFormRef" :model="form" :rules="rules" label-width="120px">
          <el-form-item :label="t('workflowProcessDefinition.formCategory')" prop="category">
            <el-tree-select
              v-model="form.category"
              :data="categoryOptions"
              :props="{ value: 'id', label: 'label', children: 'children' } as any"
              filterable
              value-key="id"
              :render-after-expand="false"
              check-strictly
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item :label="t('workflowProcessDefinition.formFlowCode')" prop="flowCode">
            <el-input v-model="form.flowCode" :placeholder="t('workflowProcessDefinition.formFlowCodePh')" maxlength="40" show-word-limit />
          </el-form-item>
          <el-form-item :label="t('workflowProcessDefinition.formFlowName')" prop="flowName">
            <el-input v-model="form.flowName" :placeholder="t('workflowProcessDefinition.formFlowNamePh')" maxlength="100" show-word-limit />
          </el-form-item>
          <el-form-item :label="t('workflowProcessDefinition.designerMode')" prop="modelValue">
            <el-radio-group v-model="form.modelValue" :disabled="!!form.id">
              <el-radio value="CLASSICS" size="large" border>{{ t('workflowProcessDefinition.designerClassic') }}</el-radio>
              <el-radio value="MIMIC" size="large" border>{{ t('workflowProcessDefinition.designerMimic') }}</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item :label="t('workflowProcessDefinition.processConfig')">
            <el-checkbox v-model="autoPass" :label="t('workflowProcessDefinition.autoPassNext')" />
          </el-form-item>
          <el-form-item :label="t('workflowProcessDefinition.dynamicForm')" prop="formCustom">
            <el-radio-group v-model="form.formCustom">
              <el-radio value="Y" size="large" border disabled>{{ t('workflowProcessDefinition.yes') }}</el-radio>
              <el-radio value="N" size="large" border>{{ t('workflowProcessDefinition.no') }}</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item :label="t('workflowProcessDefinition.formPath')" prop="formPath">
            <el-input v-model="form.formPath" :placeholder="t('workflowProcessDefinition.formPathPh')" maxlength="100" show-word-limit />
          </el-form-item>
        </el-form>
        <div class="dialog-footer">
          <el-button @click="modelDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
          <el-button type="primary" @click="handleSubmit">{{ t('workflowProcessDefinition.dialogSave') }}</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="processDefinition" lang="ts">
import { computed } from 'vue';
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { listDefinition, deleteDefinition, active, importDef, unPublishList, publish, add, edit, getInfo, copy } from '@/api/workflow/definition';
import { categoryTree } from '@/api/workflow/category';
import { CategoryTreeVO } from '@/api/workflow/category/types';
import { FlowDefinitionQuery, FlowDefinitionVo, FlowDefinitionForm } from '@/api/workflow/definition/types';
import { ElMessageBox, UploadRequestOptions, TabsPaneContext } from 'element-plus';
import { ElMessageBoxOptions } from 'element-plus/es/components/message-box/src/message-box.type';
import { checkPermi } from '@/utils/permission';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { isMobile } = useMobileListView();
const treeCollapsed = ref(true);
/** 仅维护权限可改定义；业务角色仅查看定义图 */
const canEditDefinition = computed(() => checkPermi(['workflow:definition:edit']));

const queryFormRef = ref<ElFormInstance>();
const categoryTreeRef = ref<ElTreeInstance>();

const loading = ref(true);
const ids = ref<Array<any>>([]);
const flowCodeList = ref<Array<any>>([]);
const single = ref(true);
const multiple = ref(true);
const showSearch = ref(true);
const total = ref(0);
const uploadDialogLoading = ref(false);
const processDefinitionList = ref<FlowDefinitionVo[]>([]);
const categoryOptions = ref<CategoryTreeVO[]>([]);
const categoryName = ref('');
const autoPass = ref(false);
/** 部署文件分类选择 */
const selectCategory = ref();
const defFormRef = ref<ElFormInstance>();
const activeName = ref('0');
const uploadDialog = reactive<DialogOption>({
  visible: false
});

const processDefinitionDialog = reactive<DialogOption>({
  visible: false
});

const modelDialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

// 查询参数
const queryParams = ref<FlowDefinitionQuery>({
  pageNum: 1,
  pageSize: 10,
  flowName: undefined,
  flowCode: undefined,
  category: undefined
});
const rules = computed(() => ({
  category: [{ required: true, message: t('workflowProcessDefinition.validationCategory'), trigger: 'blur' }],
  flowName: [{ required: true, message: t('workflowProcessDefinition.validationFlowName'), trigger: 'blur' }],
  formCustom: [{ required: true, message: t('workflowProcessDefinition.validationFormCustom'), trigger: 'change' }],
  modelValue: [{ required: true, message: t('workflowProcessDefinition.validationModelValue'), trigger: 'change' }],
  flowCode: [{ required: true, message: t('workflowProcessDefinition.validationFlowCode'), trigger: 'blur' }]
}));
const initFormData: FlowDefinitionForm = {
  id: '',
  flowName: '',
  flowCode: '',
  category: '',
  ext: '',
  formPath: '',
  formCustom: '',
  modelValue: ''
};
//流程定义参数
const form = ref<FlowDefinitionForm>({
  id: '',
  flowName: '',
  flowCode: '',
  category: '',
  ext: '',
  formPath: '',
  formCustom: '',
  modelValue: ''
});
onMounted(() => {
  getPageList();
  getTreeselect();
});

/** 节点单击事件 */
const handleNodeClick = (data: CategoryTreeVO) => {
  queryParams.value.category = data.id;
  if (data.id === '0') {
    queryParams.value.category = '';
  }
  handleQuery();
};
/** 通过条件过滤节点  */
const filterNode = (value: string, data: any) => {
  if (!value) return true;
  return data.categoryName.indexOf(value) !== -1;
};
/** 根据名称筛选部门树 */
watchEffect(
  () => {
    categoryTreeRef.value.filter(categoryName.value);
  },
  {
    flush: 'post' // watchEffect会在DOM挂载或者更新之前就会触发，此属性控制在DOM元素更新后运行
  }
);

/** 查询流程分类下拉树结构 */
const getTreeselect = async () => {
  const res = await categoryTree();
  categoryOptions.value = res.data;
};
const handleClick = (tab: TabsPaneContext, event: Event) => {
  // v-model处理有延迟 需要手动处理
  activeName.value = tab.index;
  handleQuery();
};
/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.value.pageNum = 1;
  if (activeName.value === '0') {
    getList();
  } else {
    getUnPublishList();
  }
};
/** 重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value?.resetFields();
  queryParams.value.category = '';
  queryParams.value.pageNum = 1;
  queryParams.value.pageSize = 10;
  handleQuery();
};
// 多选框选中数据
const handleSelectionChange = (selection: any) => {
  ids.value = selection.map((item: any) => item.id);
  flowCodeList.value = selection.map((item: any) => item.flowCode);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};
//分页
const getPageList = async () => {
  const query = proxy.$route.query;
  if (query.activeName) {
    activeName.value = query.activeName as string;
    proxy.$route.query.activeName = '';
  }
  // 无维护权限时仅展示已发布定义（定义图只读）
  if (!canEditDefinition.value) {
    activeName.value = '0';
  }
  if (activeName.value === '0') {
    getList();
  } else {
    getUnPublishList();
  }
};
//分页
const getList = async () => {
  loading.value = true;
  const resp = await listDefinition(queryParams.value);
  processDefinitionList.value = resp.rows;
  total.value = resp.total;
  loading.value = false;
};
//查询未发布的流程定义列表
const getUnPublishList = async () => {
  loading.value = true;
  const resp = await unPublishList(queryParams.value);
  processDefinitionList.value = resp.rows;
  total.value = resp.total;
  loading.value = false;
};

/** 删除按钮操作 */
const handleDelete = async (row?: FlowDefinitionVo) => {
  const id = row?.id || ids.value;
  const defList = processDefinitionList.value.filter((x) => id.indexOf(x.id) != -1).map((x) => x.flowCode);
  await proxy?.$modal.confirm(t('workflowProcessDefinition.deleteConfirm', { codes: defList.join('、') }));
  loading.value = true;
  await deleteDefinition(id).finally(() => (loading.value = false));
  await handleQuery();
  proxy?.$modal.msgSuccess(t('workflowMyDocument.deleteSuccess'));
};

/** 发布流程定义 */
const handlePublish = async (row?: FlowDefinitionVo) => {
  await proxy?.$modal.confirm(t('workflowProcessDefinition.publishConfirm', { code: row.flowCode, version: row.version }));
  loading.value = true;
  await publish(row.id).finally(() => (loading.value = false));
  processDefinitionDialog.visible = false;
  activeName.value = '0';
  await handleQuery();
  proxy?.$modal.msgSuccess(t('workflowProcessDefinition.publishSuccess'));
};
/** 挂起/激活 */
const handleProcessDefState = async (row: FlowDefinitionVo, status: number | string | boolean) => {
  let msg: string;
  if (status === 0) {
    msg = t('workflowProcessDefinition.suspendConfirm', { name: row.flowName || row.flowCode });
  } else {
    msg = t('workflowProcessDefinition.activateConfirm', { name: row.flowName || row.flowCode });
  }
  try {
    loading.value = true;
    await proxy?.$modal.confirm(msg);
    await active(row.id, !!status);
    await handleQuery();
    proxy?.$modal.msgSuccess(t('workflowTaskWait.operationSuccess'));
  } catch (error) {
    row.activityStatus = status === 0 ? 1 : 0;
    console.error(error);
  } finally {
    loading.value = false;
  }
};

//上传文件前的钩子
const handlerBeforeUpload = () => {
  if (selectCategory.value === 'ALL') {
    proxy?.$modal.msgError(t('workflowProcessDefinition.errRootCategory'));
    return false;
  }
  if (!selectCategory.value) {
    proxy?.$modal.msgError(t('workflowProcessDefinition.errSelectCategory'));
    return false;
  }
};
//部署文件
const handlerImportDefinition = (data: UploadRequestOptions): XMLHttpRequest => {
  const formData = new FormData();
  uploadDialogLoading.value = true;
  formData.append('file', data.file);
  formData.append('category', selectCategory.value);
  importDef(formData)
    .then(() => {
      uploadDialog.visible = false;
      proxy?.$modal.msgSuccess(t('workflowProcessDefinition.deploySuccess'));
      activeName.value = '1';
      handleQuery();
    })
    .finally(() => {
      uploadDialogLoading.value = false;
    });
  return;
};
/**
 * 设计流程
 * @param row
 */
const design = async (row: FlowDefinitionVo) => {
  proxy.$router.push({
    path: `/workflow/design/index`,
    query: {
      definitionId: row.id,
      disabled: 'false',
      activeName: activeName.value
    }
  });
};

/**
 * 查看流程
 * @param row
 */
const designView = async (row: FlowDefinitionVo) => {
  proxy.$router.push({
    path: `/workflow/design/index`,
    query: {
      definitionId: row.id,
      disabled: 'true',
      activeName: activeName.value
    }
  });
};
/** 表单重置 */
const reset = () => {
  form.value = { ...initFormData };
  defFormRef.value?.resetFields();
};
/**
 * 新增
 */
const handleAdd = async () => {
  reset();
  if (queryParams.value.category != '') {
    form.value.category = String(queryParams.value.category ?? '');
  }
  form.value.modelValue = 'CLASSICS';
  form.value.formCustom = 'N';
  modelDialog.visible = true;
  modelDialog.title = t('workflowProcessDefinition.dialogAddTitle');
};
/** 修改按钮操作 */
const handleUpdate = async (row?: FlowDefinitionVo) => {
  reset();
  const id = row?.id || ids.value[0];
  const res = await getInfo(id);
  Object.assign(form.value, res.data);
  autoPass.value = false;
  if (form.value.ext != null && form.value.ext != '') {
    const extJson = JSON.parse(form.value.ext);
    if (extJson.autoPass != null && extJson.autoPass != '') {
      autoPass.value = extJson.autoPass;
    }
  }
  modelDialog.visible = true;
  modelDialog.title = t('workflowProcessDefinition.dialogEditTitle');
};

const handleSubmit = async () => {
  defFormRef.value.validate(async (valid: boolean) => {
    if (valid) {
      loading.value = true;
      const ext: { autoPass?: boolean } = {};
      ext.autoPass = autoPass.value;
      form.value.ext = JSON.stringify(ext);
      if (form.value.id) {
        await edit(form.value).finally(() => (loading.value = false));
      } else {
        await add(form.value).finally(() => (loading.value = false));
        activeName.value = '1';
      }
      proxy?.$modal.msgSuccess(t('workflowTaskWait.operationSuccess'));
      modelDialog.visible = false;
      handleQuery();
    }
  });
};
//复制
const handleCopyDef = async (row: FlowDefinitionVo) => {
  ElMessageBox.confirm(
    t('workflowProcessDefinition.copyConfirm', { code: row.flowCode, version: row.version }),
    t('workflowProcessDefinition.hint'),
    {
      confirmButtonText: t('workflowProcessDefinition.msgBoxConfirm'),
      cancelButtonText: t('workflowProcessDefinition.msgBoxCancel'),
      type: 'warning'
    } as ElMessageBoxOptions
  ).then(() => {
    loading.value = true;
    copy(row.id)
      .then((resp) => {
        if (resp.code === 200) {
          proxy?.$modal.msgSuccess(t('workflowTaskWait.operationSuccess'));
          activeName.value = '1';
          handleQuery();
        }
      })
      .finally(() => (loading.value = false));
  });
};

/** 导出按钮操作 */
const handleExportDef = () => {
  proxy?.download(`/workflow/definition/exportDef/${ids.value[0]}`, {}, `${flowCodeList.value[0]}.json`);
};
</script>
