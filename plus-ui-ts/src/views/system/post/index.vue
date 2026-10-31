<template>
  <div class="page-container">
    <el-row :gutter="20">
      <!-- 部门树 -->
      <el-col :lg="4" :xs="24" style="">
        <el-card shadow="hover">
          <div v-if="isMobile" class="mobile-tree-toggle">
            <span>{{ t('sysPost.deptNamePlaceholder') }}</span>
            <el-button text type="primary" @click="treeCollapsed = !treeCollapsed">
              {{ treeCollapsed ? t('common.expandFilter') : t('common.collapseFilter') }}
            </el-button>
          </div>
          <template v-if="!isMobile || !treeCollapsed">
            <el-input v-model="deptName" :placeholder="t('sysPost.deptNamePlaceholder')" prefix-icon="Search" clearable />
            <el-tree
              ref="deptTreeRef"
              class="mt-2"
              node-key="id"
              :data="deptOptions"
              :props="{ label: 'label', children: 'children' } as any"
              :expand-on-click-node="false"
              :filter-node-method="filterNode"
              highlight-current
              default-expand-all
              @node-click="handleNodeClick"
            />
          </template>
        </el-card>
      </el-col>
      <el-col :lg="20" :xs="24">
        <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
          <search-panel v-show="showSearch" ref="queryFormRef" :model="queryParams" :collapsible="false" @search="handleQuery" @reset="resetQuery">
            <el-form-item :label="t('sysPost.postCode')" prop="postCode">
              <el-input v-model="queryParams.postCode" :placeholder="t('sysPost.postCodePlaceholder')" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item :label="t('sysPost.postCategory')" prop="postCategory">
              <el-input
                v-model="queryParams.postCategory"
                :placeholder="t('sysPost.postCategoryPlaceholder')"
                clearable
                style="width: 200px"
                @keyup.enter="handleQuery"
              />
            </el-form-item>
            <el-form-item :label="t('sysPost.postName')" prop="postName">
              <el-input v-model="queryParams.postName" :placeholder="t('sysPost.postNamePlaceholder')" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item :label="t('sysPost.dept')" prop="deptId">
              <el-tree-select
                v-model="queryParams.deptId"
                :data="deptOptions"
                :props="{ value: 'id', label: 'label', children: 'children' } as any"
                value-key="id"
                :placeholder="t('sysPost.selectDept')"
                check-strictly
              />
            </el-form-item>
            <el-form-item :label="t('common.status')" prop="status">
              <el-select v-model="queryParams.status" :placeholder="t('sysPost.postStatus')" clearable>
                <el-option v-for="dict in sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </search-panel>
        </transition>
        <el-card shadow="hover">
          <template #header>
            <action-bar>
              <el-button v-hasPermi="['system:post:add']" type="primary" plain icon="Plus" @click="handleAdd">{{ t('common.add') }}</el-button>
              <el-button
                v-if="!isMobile"
                v-hasPermi="['system:post:edit']"
                type="success"
                plain
                icon="Edit"
                :disabled="single"
                @click="handleUpdate()"
                >{{ t('common.edit') }}</el-button
              >
              <el-button
                v-if="!isMobile"
                v-hasPermi="['system:post:remove']"
                type="danger"
                plain
                icon="Delete"
                :disabled="multiple"
                @click="handleDelete()"
              >
                {{ t('common.delete') }}
              </el-button>
              <el-button v-hasPermi="['system:post:export']" type="warning" plain icon="Download" @click="handleExport">{{
                t('common.export')
              }}</el-button>
              <template #right>
                <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
              </template>
            </action-bar>
          </template>
          <el-table v-if="!isMobile" v-loading="loading" border :data="postList" @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column v-if="false" :label="t('sysPost.postId')" align="center" prop="postId" />
            <el-table-column :label="t('sysPost.postCode')" align="center" prop="postCode" />
            <el-table-column :label="t('sysPost.postCategory')" align="center" prop="postCategory" />
            <el-table-column :label="t('sysPost.postName')" align="center" prop="postName" />
            <el-table-column :label="t('sysPost.dept')" align="center" prop="deptName" />
            <el-table-column :label="t('sysPost.orderNum')" align="center" prop="postSort" />
            <el-table-column :label="t('common.status')" align="center" prop="status">
              <template #default="scope">
                <dict-tag :options="sys_normal_disable" :value="scope.row.status" />
              </template>
            </el-table-column>
            <el-table-column :label="t('sysPost.createTime')" align="center" prop="createTime" width="180">
              <template #default="scope">
                <span>{{ proxy.parseTime(scope.row.createTime) }}</span>
              </template>
            </el-table-column>
            <el-table-column :label="t('sysPost.operation')" width="180" align="center" class-name="small-padding fixed-width">
              <template #default="scope">
                <el-tooltip :content="t('common.edit')" placement="top">
                  <el-button v-hasPermi="['system:post:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip :content="t('common.delete')" placement="top">
                  <el-button v-hasPermi="['system:post:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>
          <div v-else v-loading="loading" class="mobile-card-list">
            <MobileDataCard
              v-for="row in postList"
              :key="row.postId"
              :title="row.postName"
              :subtitle="row.postCode"
              :fields="[
                { label: t('sysPost.dept'), value: row.deptName },
                { label: t('sysPost.postCategory'), value: row.postCategory },
                { label: t('sysPost.createTime'), value: proxy.parseTime(row.createTime) }
              ]"
            >
              <template #status>
                <dict-tag :options="sys_normal_disable" :value="row.status" />
              </template>
              <template #actions>
                <el-button v-hasPermi="['system:post:edit']" link type="primary" size="small" @click="handleUpdate(row)">{{
                  t('common.edit')
                }}</el-button>
                <el-button v-hasPermi="['system:post:remove']" link type="danger" size="small" @click="handleDelete(row)">{{
                  t('common.delete')
                }}</el-button>
              </template>
            </MobileDataCard>
            <empty-state v-if="!loading && !postList.length" :description="t('common.empty')" />
          </div>

          <pagination
            v-show="total > 0"
            v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize"
            :total="total"
            @pagination="getList"
          />
        </el-card>

        <!-- 添加或修改岗位对话框 -->
        <el-dialog v-model="dialog.visible" :title="dialog.title" width="500px" append-to-body>
          <el-form ref="postFormRef" :model="form" :rules="rules" label-width="80px">
            <el-form-item :label="t('sysPost.postName')" prop="postName">
              <el-input v-model="form.postName" :placeholder="t('sysPost.postNamePlaceholder')" />
            </el-form-item>
            <el-form-item :label="t('sysPost.dept')" prop="deptId">
              <el-tree-select
                v-model="form.deptId"
                :data="deptOptions"
                :props="{ value: 'id', label: 'label', children: 'children' } as any"
                value-key="id"
                :placeholder="t('sysPost.selectDept')"
                check-strictly
              />
            </el-form-item>
            <el-form-item :label="t('sysPost.postCode')" prop="postCode">
              <el-input v-model="form.postCode" :placeholder="t('sysPost.postCodeNamePlaceholder')" />
            </el-form-item>
            <el-form-item :label="t('sysPost.postCategory')" prop="postCategory">
              <el-input v-model="form.postCategory" :placeholder="t('sysPost.postCategoryPlaceholder')" />
            </el-form-item>
            <el-form-item :label="t('sysPost.postSort')" prop="postSort">
              <el-input-number v-model="form.postSort" controls-position="right" :min="0" />
            </el-form-item>
            <el-form-item :label="t('sysPost.postStatus')" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item :label="t('sysPost.remark')" prop="remark">
              <el-input v-model="form.remark" type="textarea" :placeholder="t('sysPost.contentPlaceholder')" />
            </el-form-item>
          </el-form>
          <template #footer>
            <div class="dialog-footer">
              <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
              <el-button @click="cancel">{{ t('common.cancel') }}</el-button>
            </div>
          </template>
        </el-dialog>
      </el-col>
    </el-row>
  </div>
</template>

<script setup name="Post" lang="ts">
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { listPost, addPost, delPost, getPost, updatePost, deptTreeSelect } from '@/api/system/post';
import { PostForm, PostQuery, PostVO } from '@/api/system/post/types';
import { DeptTreeVO, DeptVO } from '@/api/system/dept/types';

const { t } = useI18n();
const { isMobile } = useMobileListView();
const treeCollapsed = ref(true);
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sys_normal_disable } = toRefs<any>(proxy?.useDict('sys_normal_disable'));

const postList = ref<PostVO[]>([]);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref<Array<number | string>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const deptName = ref('');
const deptOptions = ref<DeptTreeVO[]>([]);
const deptTreeRef = ref<ElTreeInstance>();
const postFormRef = ref<ElFormInstance>();
const queryFormRef = ref<{ resetFields: () => void }>();

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

const initFormData: PostForm = {
  postId: undefined,
  deptId: undefined,
  postCode: '',
  postName: '',
  postCategory: '',
  postSort: 0,
  status: '0',
  remark: ''
};

const data = reactive<PageData<PostForm, PostQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    deptId: undefined,
    belongDeptId: undefined,
    postCode: '',
    postName: '',
    postCategory: '',
    status: ''
  },
  rules: {
    postName: [{ required: true, message: t('sysPost.postNameRequired'), trigger: 'blur' }],
    postCode: [{ required: true, message: t('sysPost.postCodeRequired'), trigger: 'blur' }],
    deptId: [{ required: true, message: t('sysPost.deptRequired'), trigger: 'blur' }],
    postSort: [{ required: true, message: t('sysPost.postSortRequired'), trigger: 'blur' }]
  }
});

const { queryParams, form, rules } = toRefs<PageData<PostForm, PostQuery>>(data);

/** 通过条件过滤节点  */
const filterNode = (value: string, data: any) => {
  if (!value) return true;
  return data.label.indexOf(value) !== -1;
};

/** 根据名称筛选部门树 */
watchEffect(
  () => {
    deptTreeRef.value?.filter(deptName.value);
  },
  {
    flush: 'post' // watchEffect会在DOM挂载或者更新之前就会触发，此属性控制在DOM元素更新后运行
  }
);

/** 查询部门下拉树结构 */
const getTreeSelect = async () => {
  const res = await deptTreeSelect();
  deptOptions.value = res.data;
};

/** 节点单击事件 */
const handleNodeClick = (data: DeptVO) => {
  queryParams.value.belongDeptId = data.id;
  queryParams.value.deptId = undefined;
  handleQuery();
};

/** 查询岗位列表 */
const getList = async () => {
  loading.value = true;
  const res = await listPost(queryParams.value);
  postList.value = res.rows;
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
  postFormRef.value?.resetFields();
};

/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.value.pageNum = 1;
  if (queryParams.value.deptId) {
    queryParams.value.belongDeptId = undefined;
  }
  getList();
};

/** 重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value?.resetFields();
  queryParams.value.pageNum = 1;
  queryParams.value.deptId = undefined;
  deptTreeRef.value?.setCurrentKey(undefined);
  /** 清空左边部门树选中值 */
  queryParams.value.belongDeptId = undefined;
  handleQuery();
};

/** 多选框选中数据 */
const handleSelectionChange = (selection: PostVO[]) => {
  ids.value = selection.map((item) => item.postId);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
};

/** 新增按钮操作 */
const handleAdd = () => {
  reset();
  dialog.visible = true;
  dialog.title = t('sysPost.addPost');
};

/** 修改按钮操作 */
const handleUpdate = async (row?: PostVO) => {
  reset();
  const postId = row?.postId || ids.value[0];
  const res = await getPost(postId);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = t('sysPost.editPost');
};

/** 提交按钮 */
const submitForm = () => {
  postFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      form.value.postId ? await updatePost(form.value) : await addPost(form.value);
      proxy?.$modal.msgSuccess(t('common.operationSuccess'));
      dialog.visible = false;
      await getList();
    }
  });
};

/** 删除按钮操作 */
const handleDelete = async (row?: PostVO) => {
  const postIds = row?.postId || ids.value;
  await proxy?.$modal.confirm(t('sysPost.deleteConfirm', { postIds }));
  await delPost(postIds);
  await getList();
  proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
};

/** 导出按钮操作 */
const handleExport = () => {
  proxy?.download(
    'system/post/export',
    {
      ...queryParams.value
    },
    `post_${new Date().getTime()}.xlsx`
  );
};

onMounted(() => {
  getTreeSelect(); // 初始化部门数据
  getList();
});
</script>
