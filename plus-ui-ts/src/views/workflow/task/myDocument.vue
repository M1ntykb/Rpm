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
        <transition :enter-active-class="proxy?.animate?.searchAnimate?.enter" :leave-active-class="proxy?.animate?.searchAnimate?.leave">
          <div v-show="showSearch" class="mb-[10px]">
            <el-card shadow="hover">
              <el-form v-show="showSearch" ref="queryFormRef" :model="queryParams" :inline="true" label-width="120px">
                <el-form-item :label="t('workflowTaskWait.flowCode')" prop="flowCode">
                  <el-input v-model="queryParams.flowCode" :placeholder="t('workflowTaskWait.flowCodePh')" @keyup.enter="handleQuery" />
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
              <right-toolbar v-model:show-search="showSearch" @query-table="handleQuery"></right-toolbar>
            </el-row>
          </template>

          <el-table v-if="!isMobile" v-loading="loading" border :data="processInstanceList" @selection-change="handleSelectionChange">
            <el-table-column type="selection" width="55" align="center" />
            <el-table-column align="center" type="index" :label="t('workflowTaskWait.index')" width="60"></el-table-column>
            <el-table-column v-if="false" align="center" prop="id" label="id"></el-table-column>
            <el-table-column :show-overflow-tooltip="true" prop="flowName" align="center" :label="t('workflowTaskWait.flowName')"> </el-table-column>
            <el-table-column align="center" prop="flowCode" :label="t('workflowTaskWait.flowCode')"></el-table-column>
            <el-table-column align="center" prop="categoryName" :label="t('workflowTaskWait.categoryName')"></el-table-column>
            <el-table-column align="center" prop="version" :label="t('workflowTaskWait.version')" width="90">
              <template #default="scope"> v{{ scope.row.version }}.0</template>
            </el-table-column>
            <el-table-column v-if="tab === 'running'" align="center" prop="isSuspended" :label="t('workflowMyDocument.instanceState')" min-width="70">
              <template #default="scope">
                <el-tag v-if="!scope.row.isSuspended" type="success">{{ t('workflowMyDocument.active') }}</el-tag>
                <el-tag v-else type="danger">{{ t('workflowMyDocument.suspended') }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column align="center" :label="t('workflowMyDocument.flowStatus')" min-width="70">
              <template #default="scope">
                <dict-tag :options="wf_business_status" :value="scope.row.flowStatus"></dict-tag>
              </template>
            </el-table-column>
            <el-table-column align="center" prop="createTime" :label="t('workflowMyDocument.startTime')" width="160"></el-table-column>
            <el-table-column :label="t('workflowTaskWait.actions')" align="center" width="162">
              <template #default="scope">
                <el-row :gutter="10" class="mb8">
                  <el-col :span="1.5" v-if="scope.row.flowStatus === 'draft' || scope.row.flowStatus === 'cancel' || scope.row.flowStatus === 'back'">
                    <el-button type="primary" size="small" icon="Edit" @click="handleOpen(scope.row, 'update')">{{
                      t('workflowMyDocument.edit')
                    }}</el-button>
                  </el-col>
                  <el-col :span="1.5" v-if="scope.row.flowStatus === 'draft' || scope.row.flowStatus === 'cancel' || scope.row.flowStatus === 'back'">
                    <el-button type="primary" size="small" icon="Delete" @click="handleDelete(scope.row)">{{
                      t('workflowMyDocument.delete')
                    }}</el-button>
                  </el-col>
                </el-row>
                <el-row :gutter="10" class="mb8">
                  <el-col :span="1.5">
                    <el-button type="primary" size="small" icon="View" @click="handleOpen(scope.row, 'view')">{{
                      t('workflowTaskWait.view')
                    }}</el-button>
                  </el-col>
                  <el-col :span="1.5" v-if="scope.row.flowStatus === 'waiting'">
                    <el-button type="primary" size="small" icon="Notification" @click="handleCancelProcessApply(scope.row.businessId)">{{
                      t('workflowMyDocument.revoke')
                    }}</el-button>
                  </el-col>
                </el-row>
              </template>
            </el-table-column>
          </el-table>
          <div v-else v-loading="loading" class="mobile-card-list">
            <MobileDataCard
              v-for="row in processInstanceList"
              :key="row.id"
              :title="row.flowName"
              :subtitle="row.createTime"
              :fields="[
                { label: t('workflowTaskWait.flowCode'), value: row.flowCode },
                { label: t('workflowTaskWait.businessTitle'), value: row.businessTitle }
              ]"
            >
              <template #status>
                <dict-tag :options="wf_business_status" :value="row.flowStatus"></dict-tag>
              </template>
              <template #actions>
                <el-button type="primary" size="small" icon="View" @click="handleOpen(row, 'view')">{{ t('workflowTaskWait.view') }}</el-button>
                <el-button
                  v-if="row.flowStatus === 'draft' || row.flowStatus === 'cancel' || row.flowStatus === 'back'"
                  type="primary"
                  size="small"
                  icon="Edit"
                  @click="handleOpen(row, 'update')"
                  >{{ t('workflowMyDocument.edit') }}</el-button
                >
                <el-button
                  v-if="row.flowStatus === 'draft' || row.flowStatus === 'cancel' || row.flowStatus === 'back'"
                  type="danger"
                  size="small"
                  icon="Delete"
                  @click="handleDelete(row)"
                  >{{ t('workflowMyDocument.delete') }}</el-button
                >
                <el-button
                  v-if="row.flowStatus === 'waiting'"
                  type="warning"
                  size="small"
                  icon="Notification"
                  @click="handleCancelProcessApply(row.businessId)"
                  >{{ t('workflowMyDocument.revoke') }}</el-button
                >
              </template>
            </MobileDataCard>
            <el-empty v-if="!loading && !processInstanceList.length" :description="t('common.empty')" />
          </div>
          <pagination
            v-show="total > 0"
            v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize"
            :total="total"
            @pagination="getList"
          />
        </el-card>
      </el-col>
    </el-row>
    <!-- 提交组件 -->
    <submitVerify ref="submitVerifyRef" @submit-callback="getList" />
  </div>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { pageByCurrent, deleteByInstanceIds, cancelProcessApply } from '@/api/workflow/instance';
import { categoryTree } from '@/api/workflow/category';
import { CategoryTreeVO } from '@/api/workflow/category/types';
import { FlowInstanceQuery, FlowInstanceVO } from '@/api/workflow/instance/types';
import workflowCommon from '@/api/workflow/workflowCommon';
import { RouterJumpVo } from '@/api/workflow/workflowCommon/types';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { wf_business_status } = toRefs<any>(proxy?.useDict('wf_business_status') ?? { wf_business_status: [] });
const { isMobile } = useMobileListView();
const treeCollapsed = ref(true);
const queryFormRef = ref<ElFormInstance>();
const categoryTreeRef = ref<ElTreeInstance>();

// 遮罩层
const loading = ref(true);
// 选中数组
const businessIds = ref<Array<number | string>>([]);
const instanceIds = ref<Array<number | string>>([]);
// 非单个禁用
const single = ref(true);
// 非多个禁用
const multiple = ref(true);
// 显示搜索条件
const showSearch = ref(true);
// 总条数
const total = ref(0);
// 模型定义表格数据
const processInstanceList = ref<FlowInstanceVO[]>([]);

const categoryOptions = ref<CategoryTreeVO[]>([]);
const categoryName = ref('');

const tab = ref('running');
// 查询参数
const queryParams = ref<FlowInstanceQuery>({
  pageNum: 1,
  pageSize: 10,
  flowCode: undefined,
  category: undefined
});

onMounted(() => {
  getList();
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

/** 搜索按钮操作 */
const handleQuery = () => {
  getList();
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
const handleSelectionChange = (selection: FlowInstanceVO[]) => {
  businessIds.value = selection.map((item: any) => item.businessId);
  instanceIds.value = selection.map((item: FlowInstanceVO) => item.id);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};
//分页
const getList = () => {
  loading.value = true;
  pageByCurrent(queryParams.value)
    .then((resp) => {
      processInstanceList.value = resp.rows;
      total.value = resp.total;
    })
    .catch(() => {
      processInstanceList.value = [];
      total.value = 0;
    })
    .finally(() => {
      loading.value = false;
    });
};

/** 删除按钮操作 */
const handleDelete = async (row: FlowInstanceVO) => {
  const instanceIdList = row.id || instanceIds.value;
  await proxy?.$modal.confirm(t('workflowMyDocument.confirmDelete'));
  loading.value = true;
  if ('running' === tab.value) {
    await deleteByInstanceIds(instanceIdList).finally(() => (loading.value = false));
    getList();
  }
  proxy?.$modal.msgSuccess(t('workflowMyDocument.deleteSuccess'));
};

/** 撤销按钮操作 */
const handleCancelProcessApply = async (businessId: string) => {
  await proxy?.$modal.confirm(t('workflowMyDocument.confirmRevoke'));
  loading.value = true;
  if ('running' === tab.value) {
    const data = {
      businessId: businessId,
      message: t('workflowMyDocument.revokeMessage')
    };
    await cancelProcessApply(data).finally(() => (loading.value = false));
    getList();
  }
  proxy?.$modal.msgSuccess(t('workflowMyDocument.revokeSuccess'));
};

// 办理（我发起的列表行 id 为流程实例 ID，不是 flow_task.id；科研 rpm_* 不传 taskId，避免误调 getTask）
const handleOpen = async (row, type) => {
  const fc = row.flowCode != null ? String(row.flowCode) : '';
  const isRpm = fc.startsWith('rpm_');
  const routerJumpVo = reactive<RouterJumpVo>({
    businessId: row.businessId,
    taskId: isRpm ? undefined : row.id,
    type: type,
    formCustom: row.formCustom,
    formPath: row.formPath,
    flowCode: row.flowCode
  });
  workflowCommon.routerJump(routerJumpVo, proxy);
};
</script>
