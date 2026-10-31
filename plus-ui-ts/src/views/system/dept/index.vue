<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <search-panel v-show="showSearch" ref="queryFormRef" :model="queryParams" :collapsible="false" @search="handleQuery" @reset="resetQuery">
        <el-form-item :label="t('sysDept.deptName')" prop="deptName">
          <el-input v-model="queryParams.deptName" :placeholder="t('sysDept.deptNamePlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('sysDept.deptCategory')" prop="deptCategory">
          <el-input
            v-model="queryParams.deptCategory"
            :placeholder="t('sysDept.deptCategoryPlaceholder')"
            clearable
            style="width: 240px"
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item :label="t('common.status')" prop="status">
          <el-select v-model="queryParams.status" :placeholder="t('sysDept.deptStatus')" clearable>
            <el-option v-for="dict in sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
      </search-panel>
    </transition>

    <el-card shadow="hover">
      <template #header>
        <action-bar>
          <el-button v-hasPermi="['system:dept:add']" type="primary" plain icon="Plus" @click="handleAdd()">{{ t('common.add') }} </el-button>

          <el-button v-if="!isMobile" type="info" plain icon="Sort" @click="handleToggleExpandAll">{{ t('sysDept.expandCollapse') }}</el-button>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
          </template>
        </action-bar>
      </template>

      <el-table
        v-if="!isMobile"
        ref="deptTableRef"
        v-loading="loading"
        :data="deptList"
        row-key="deptId"
        border
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        :default-expand-all="isExpandAll"
      >
        <el-table-column prop="deptName" :label="t('sysDept.deptName')" width="260"></el-table-column>
        <el-table-column prop="deptCategory" align="center" :label="t('sysDept.deptCategory')" width="200"></el-table-column>
        <el-table-column prop="orderNum" align="center" :label="t('sysDept.orderNum')" width="200"></el-table-column>
        <el-table-column prop="status" align="center" :label="t('common.status')" width="100">
          <template #default="scope">
            <dict-tag :options="sys_normal_disable" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column :label="t('sysDept.createTime')" align="center" prop="createTime" width="200">
          <template #default="scope">
            <span>{{ proxy.parseTime(scope.row.createTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column fixed="right" align="center" :label="t('sysDept.operation')">
          <template #default="scope">
            <el-tooltip :content="t('common.edit')" placement="top">
              <el-button v-hasPermi="['system:dept:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)" />
            </el-tooltip>
            <el-tooltip :content="t('common.add')" placement="top">
              <el-button v-hasPermi="['system:dept:add']" link type="primary" icon="Plus" @click="handleAdd(scope.row)" />
            </el-tooltip>
            <el-tooltip :content="t('common.delete')" placement="top">
              <el-button v-hasPermi="['system:dept:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)" />
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div v-else v-loading="loading" class="mobile-card-list">
        <div v-for="row in deptCards" :key="row.deptId" class="mobile-tree-indent" :style="{ paddingLeft: `${Math.min(row.depth, 6) * 12}px` }">
          <MobileDataCard
            :title="row.deptName"
            :subtitle="row.deptCategory"
            :fields="[
              { label: t('sysDept.orderNum'), value: row.orderNum },
              { label: t('sysDept.createTime'), value: proxy.parseTime(row.createTime) }
            ]"
          >
            <template #status>
              <dict-tag :options="sys_normal_disable" :value="row.status" />
            </template>
            <template #actions>
              <el-button v-hasPermi="['system:dept:edit']" link type="primary" size="small" @click="handleUpdate(row)">{{
                t('common.edit')
              }}</el-button>
              <el-button v-hasPermi="['system:dept:add']" link type="primary" size="small" @click="handleAdd(row)">{{ t('common.add') }}</el-button>
              <el-button v-hasPermi="['system:dept:remove']" link type="danger" size="small" @click="handleDelete(row)">{{
                t('common.delete')
              }}</el-button>
            </template>
          </MobileDataCard>
        </div>
        <empty-state v-if="!loading && !deptCards.length" :description="t('common.empty')" />
      </div>
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" destroy-on-close append-to-body width="600px">
      <el-form ref="deptFormRef" :model="form" :rules="rules" label-width="80px">
        <el-row>
          <el-col v-if="form.parentId !== 0" :span="24">
            <el-form-item :label="t('sysDept.parentDept')" prop="parentId">
              <el-tree-select
                v-model="form.parentId"
                :data="deptOptions"
                :props="{ value: 'deptId', label: 'deptName', children: 'children' } as any"
                value-key="deptId"
                :placeholder="t('sysDept.selectParentDept')"
                check-strictly
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('sysDept.deptName')" prop="deptName">
              <el-input v-model="form.deptName" :placeholder="t('sysDept.deptNamePlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('sysDept.deptCategory')" prop="deptCategory">
              <el-input v-model="form.deptCategory" :placeholder="t('sysDept.deptCategoryPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('sysDept.displayOrder')" prop="orderNum">
              <el-input-number v-model="form.orderNum" controls-position="right" :min="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('sysDept.leader')" prop="leaderIds">
              <el-select v-model="form.leaderIds" multiple filterable clearable :placeholder="t('sysDept.selectLeader')" style="width: 100%">
                <el-option v-for="item in deptUserList" :key="item.userId" :label="item.nickName || item.userName" :value="item.userId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('sysDept.phone')" prop="phone">
              <el-input v-model="form.phone" :placeholder="t('sysDept.phonePlaceholder')" maxlength="11" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('sysDept.email')" prop="email">
              <el-input v-model="form.email" :placeholder="t('sysDept.emailPlaceholder')" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('sysDept.deptStatus')">
              <el-radio-group v-model="form.status">
                <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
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

<script setup name="Dept" lang="ts">
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { listDept, getDept, delDept, addDept, updateDept, listDeptExcludeChild } from '@/api/system/dept';
import { DeptForm, DeptQuery, DeptVO } from '@/api/system/dept/types';
import { UserVO } from '@/api/system/user/types';
import { listUserByDeptId } from '@/api/system/user';

interface DeptOptionsType {
  deptId: number | string;
  deptName: string;
  children: DeptOptionsType[];
}

const { t } = useI18n();
const { isMobile } = useMobileListView();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sys_normal_disable } = toRefs<any>(proxy?.useDict('sys_normal_disable'));

const deptList = ref<DeptVO[]>([]);
const deptCards = computed(() => {
  const out: Array<DeptVO & { depth: number }> = [];
  const walk = (nodes: DeptVO[] | undefined, depth: number) => {
    for (const node of nodes || []) {
      out.push({ ...node, depth });
      walk(node.children, depth + 1);
    }
  };
  walk(deptList.value, 0);
  return out;
});
const loading = ref(true);
const showSearch = ref(true);
const deptOptions = ref<DeptOptionsType[]>([]);
const isExpandAll = ref(true);
const deptUserList = ref<UserVO[]>([]);

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

const deptTableRef = ref<ElTableInstance>();
const queryFormRef = ref<{ resetFields: () => void }>();
const deptFormRef = ref<ElFormInstance>();

const initFormData: DeptForm = {
  deptId: undefined,
  parentId: undefined,
  deptName: undefined,
  deptCategory: undefined,
  orderNum: 0,
  leader: undefined,
  leaderIds: [],
  phone: undefined,
  email: undefined,
  status: '0'
};
const initData: PageData<DeptForm, DeptQuery> = {
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    deptName: undefined,
    deptCategory: undefined,
    status: undefined
  },
  rules: {
    parentId: [{ required: true, message: t('sysDept.parentRequired'), trigger: 'blur' }],
    deptName: [{ required: true, message: t('sysDept.deptNameRequired'), trigger: 'blur' }],
    orderNum: [{ required: true, message: t('sysDept.orderNumRequired'), trigger: 'blur' }],
    email: [{ type: 'email', message: t('sysDept.emailInvalid'), trigger: ['blur', 'change'] }],
    phone: [{ pattern: /^1[3456789][0-9]\d{8}$/, message: t('sysDept.phoneInvalid'), trigger: 'blur' }]
  }
};
const data = reactive<PageData<DeptForm, DeptQuery>>(initData);

const { queryParams, form, rules } = toRefs<PageData<DeptForm, DeptQuery>>(data);

/** 查询菜单列表 */
const getList = async () => {
  loading.value = true;
  const res = await listDept(queryParams.value);
  const data = proxy?.handleTree<DeptVO>(res.data, 'deptId');
  if (data) {
    deptList.value = data;
  }
  loading.value = false;
};

/** 查询当前组织的所有用户 */
async function getDeptAllUser(deptId: any) {
  if (deptId !== null && deptId !== '' && deptId !== undefined) {
    const res = await listUserByDeptId(deptId);
    deptUserList.value = res.data;
  }
}

/** 取消按钮 */
const cancel = () => {
  reset();
  dialog.visible = false;
};
/** 表单重置 */
const reset = () => {
  form.value = { ...initFormData };
  deptFormRef.value?.resetFields();
};

/** 搜索按钮操作 */
const handleQuery = () => {
  getList();
};
/** 重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value?.resetFields();
  handleQuery();
};

/** 展开/折叠操作 */
const handleToggleExpandAll = () => {
  isExpandAll.value = !isExpandAll.value;
  toggleExpandAll(deptList.value, isExpandAll.value);
};
/** 展开/折叠所有 */
const toggleExpandAll = (data: DeptVO[], status: boolean) => {
  data.forEach((item) => {
    deptTableRef.value?.toggleRowExpansion(item, status);
    if (item.children && item.children.length > 0) toggleExpandAll(item.children, status);
  });
};

/** 新增按钮操作 */
const handleAdd = async (row?: DeptVO) => {
  reset();
  const res = await listDept();
  const data = proxy?.handleTree<DeptOptionsType>(res.data, 'deptId');
  if (data) {
    deptOptions.value = data;
    if (row && row.deptId) {
      form.value.parentId = row?.deptId;
    }
    dialog.visible = true;
    dialog.title = t('sysDept.addDept');
  }
};

/** 修改按钮操作 */
const handleUpdate = async (row: DeptVO) => {
  reset();
  //查询当前组织所有用户
  getDeptAllUser(row.deptId);
  const res = await getDept(row.deptId);
  form.value = {
    ...res.data,
    leaderIds: res.data.leaderIds?.length ? res.data.leaderIds : res.data.leader != null && res.data.leader !== '' ? [res.data.leader] : []
  };
  const response = await listDeptExcludeChild(row.deptId);
  const data = proxy?.handleTree<DeptOptionsType>(response.data, 'deptId');
  if (data) {
    deptOptions.value = data;
    if (data.length === 0) {
      const noResultsOptions: DeptOptionsType = {
        deptId: res.data.parentId,
        deptName: res.data.parentName,
        children: []
      };
      deptOptions.value.push(noResultsOptions);
    }
  }
  dialog.visible = true;
  dialog.title = t('sysDept.editDept');
};
/** 提交按钮 */
const submitForm = () => {
  deptFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      const payload: DeptForm = {
        ...form.value,
        leaderIds: form.value.leaderIds ?? [],
        leader: form.value.leaderIds?.length ? form.value.leaderIds[0] : undefined
      };
      payload.deptId ? await updateDept(payload) : await addDept(payload);
      proxy?.$modal.msgSuccess(t('common.operationSuccess'));
      dialog.visible = false;
      await getList();
    }
  });
};
/** 删除按钮操作 */
const handleDelete = async (row: DeptVO) => {
  await proxy?.$modal.confirm(t('sysDept.deleteConfirm', { deptName: row.deptName }));
  await delDept(row.deptId);
  await getList();
  proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
};

onMounted(() => {
  getList();
});
</script>
