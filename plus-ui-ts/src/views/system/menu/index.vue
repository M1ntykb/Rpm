<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <search-panel v-show="showSearch" ref="queryFormRef" :model="queryParams" :collapsible="false" @search="handleQuery" @reset="resetQuery">
        <el-form-item :label="t('sysMenu.menuName')" prop="menuName">
          <el-input v-model="queryParams.menuName" :placeholder="t('sysMenu.menuNamePlaceholder')" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item :label="t('common.status')" prop="status">
          <el-select v-model="queryParams.status" :placeholder="t('sysMenu.menuStatus')" clearable>
            <el-option v-for="dict in sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
      </search-panel>
    </transition>

    <el-card shadow="hover">
      <template #header>
        <action-bar>
          <el-button v-hasPermi="['system:menu:add']" type="primary" plain icon="Plus" @click="handleAdd()">{{ t('common.add') }}</el-button>

          <el-button v-hasPermi="['system:menu:remove']" type="danger" plain icon="Delete" @click="handleCascadeDelete" :loading="deleteLoading">{{
            t('sysMenu.cascadeDelete')
          }}</el-button>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
          </template>
        </action-bar>
      </template>

      <el-table
        v-if="!isMobile"
        ref="menuTableRef"
        v-loading="loading"
        :data="menuList"
        row-key="menuId"
        border
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        :default-expand-all="false"
        lazy
        :load="getChildrenList"
        :expand-change="expandMenuHandle"
      >
        <el-table-column prop="menuName" :label="t('sysMenu.menuName')" :show-overflow-tooltip="true" width="160"></el-table-column>
        <el-table-column prop="icon" :label="t('sysMenu.icon')" align="center" width="100">
          <template #default="scope">
            <svg-icon :icon-class="scope.row.icon" />
          </template>
        </el-table-column>
        <el-table-column prop="orderNum" :label="t('sysMenu.orderNum')" width="60"></el-table-column>
        <el-table-column prop="perms" :label="t('sysMenu.perms')" :show-overflow-tooltip="true"></el-table-column>
        <el-table-column prop="component" :label="t('sysMenu.component')" :show-overflow-tooltip="true"></el-table-column>
        <el-table-column prop="status" :label="t('common.status')" width="80">
          <template #default="scope">
            <dict-tag :options="sys_normal_disable" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column :label="t('sysMenu.createTime')" align="center" prop="createTime">
          <template #default="scope">
            <span>{{ scope.row.createTime }}</span>
          </template>
        </el-table-column>
        <el-table-column fixed="right" :label="t('sysMenu.operation')" width="180">
          <template #default="scope">
            <el-tooltip :content="t('common.edit')" placement="top">
              <el-button v-hasPermi="['system:menu:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)" />
            </el-tooltip>
            <el-tooltip :content="t('common.add')" placement="top">
              <el-button v-hasPermi="['system:menu:add']" link type="primary" icon="Plus" @click="handleAdd(scope.row)" />
            </el-tooltip>
            <el-tooltip :content="t('common.delete')" placement="top">
              <el-button v-hasPermi="['system:menu:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)" />
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div v-else v-loading="loading" class="mobile-card-list">
        <div v-for="row in menuCards" :key="row.menuId" class="mobile-tree-indent" :style="{ paddingLeft: `${Math.min(row.depth, 6) * 12}px` }">
          <MobileDataCard
            :title="row.menuName"
            :subtitle="row.perms"
            :fields="[
              { label: t('sysMenu.orderNum'), value: row.orderNum },
              { label: t('sysMenu.component'), value: row.component },
              { label: t('sysMenu.createTime'), value: row.createTime }
            ]"
          >
            <template #status>
              <dict-tag :options="sys_normal_disable" :value="row.status" />
            </template>
            <template #actions>
              <el-button v-hasPermi="['system:menu:edit']" link type="primary" size="small" @click="handleUpdate(row)">{{
                t('common.edit')
              }}</el-button>
              <el-button v-hasPermi="['system:menu:add']" link type="primary" size="small" @click="handleAdd(row)">{{ t('common.add') }}</el-button>
              <el-button v-hasPermi="['system:menu:remove']" link type="danger" size="small" @click="handleDelete(row)">{{
                t('common.delete')
              }}</el-button>
            </template>
          </MobileDataCard>
        </div>
        <empty-state v-if="!loading && !menuCards.length" :description="t('common.empty')" />
      </div>
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" destroy-on-close append-to-bod width="750px">
      <el-form ref="menuFormRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('sysMenu.parentMenu')">
              <el-tree-select
                v-model="form.parentId"
                :data="menuOptions"
                :props="{ value: 'menuId', label: 'menuName', children: 'children' } as any"
                value-key="menuId"
                :placeholder="t('sysMenu.selectParentMenu')"
                check-strictly
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('sysMenu.menuType')" prop="menuType">
              <el-radio-group v-model="form.menuType">
                <el-radio value="M">{{ t('sysMenu.typeDir') }}</el-radio>
                <el-radio value="C">{{ t('sysMenu.typeMenu') }}</el-radio>
                <el-radio value="F">{{ t('sysMenu.typeButton') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col v-if="form.menuType !== 'F'" :span="24">
            <el-form-item :label="t('sysMenu.menuIcon')" prop="icon">
              <!-- 图标选择器 -->
              <icon-select v-model="form.icon" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('sysMenu.menuName')" prop="menuName">
              <el-input v-model="form.menuName" :placeholder="t('sysMenu.menuNamePlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('sysMenu.displayOrder')" prop="orderNum">
              <el-input-number v-model="form.orderNum" controls-position="right" :min="0" />
            </el-form-item>
          </el-col>
          <el-col v-if="form.menuType !== 'F'" :span="12">
            <el-form-item>
              <template #label>
                <span>
                  <el-tooltip :content="t('sysMenu.isFrameTip')" placement="top">
                    <el-icon>
                      <question-filled />
                    </el-icon> </el-tooltip
                  >{{ t('sysMenu.isFrame') }}
                </span>
              </template>
              <el-radio-group v-model="form.isFrame">
                <el-radio value="0">{{ t('sysMenu.yes') }}</el-radio>
                <el-radio value="1">{{ t('sysMenu.no') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col v-if="form.menuType !== 'F'" :span="12">
            <el-form-item prop="path">
              <template #label>
                <span>
                  <el-tooltip :content="t('sysMenu.pathTip')" placement="top">
                    <el-icon>
                      <question-filled />
                    </el-icon>
                  </el-tooltip>
                  {{ t('sysMenu.path') }}
                </span>
              </template>
              <el-input v-model="form.path" :placeholder="t('sysMenu.pathPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col v-if="form.menuType === 'C'" :span="12">
            <el-form-item prop="component">
              <template #label>
                <span>
                  <el-tooltip :content="t('sysMenu.componentTip')" placement="top">
                    <el-icon>
                      <question-filled />
                    </el-icon>
                  </el-tooltip>
                  {{ t('sysMenu.component') }}
                </span>
              </template>
              <el-input v-model="form.component" :placeholder="t('sysMenu.componentPlaceholder')" />
            </el-form-item>
          </el-col>
          <el-col v-if="form.menuType !== 'M'" :span="12">
            <el-form-item>
              <el-input v-model="form.perms" :placeholder="t('sysMenu.permsPlaceholder')" maxlength="100" />
              <template #label>
                <span>
                  <el-tooltip :content="t('sysMenu.permsTip')" placement="top">
                    <el-icon>
                      <question-filled />
                    </el-icon>
                  </el-tooltip>
                  {{ t('sysMenu.permsChar') }}
                </span>
              </template>
            </el-form-item>
          </el-col>
          <el-col v-if="form.menuType === 'C'" :span="12">
            <el-form-item>
              <el-input v-model="form.queryParam" :placeholder="t('sysMenu.queryParamPlaceholder')" maxlength="255" />
              <template #label>
                <span>
                  <el-tooltip :content="t('sysMenu.queryParamTip')" placement="top">
                    <el-icon>
                      <question-filled />
                    </el-icon>
                  </el-tooltip>
                  {{ t('sysMenu.queryParam') }}
                </span>
              </template>
            </el-form-item>
          </el-col>
          <el-col v-if="form.menuType === 'C'" :span="12">
            <el-form-item>
              <template #label>
                <span>
                  <el-tooltip :content="t('sysMenu.isCacheTip')" placement="top">
                    <el-icon>
                      <question-filled />
                    </el-icon>
                  </el-tooltip>
                  {{ t('sysMenu.isCache') }}
                </span>
              </template>
              <el-radio-group v-model="form.isCache">
                <el-radio value="0">{{ t('sysMenu.cache') }}</el-radio>
                <el-radio value="1">{{ t('sysMenu.noCache') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col v-if="form.menuType !== 'F'" :span="12">
            <el-form-item>
              <template #label>
                <span>
                  <el-tooltip :content="t('sysMenu.visibleTip')" placement="top">
                    <el-icon>
                      <question-filled />
                    </el-icon>
                  </el-tooltip>
                  {{ t('sysMenu.visible') }}
                </span>
              </template>
              <el-radio-group v-model="form.visible">
                <el-radio v-for="dict in sys_show_hide" :key="dict.value" :value="dict.value">{{ dict.label }} </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item>
              <template #label>
                <span>
                  <el-tooltip :content="t('sysMenu.statusTip')" placement="top">
                    <el-icon>
                      <question-filled />
                    </el-icon>
                  </el-tooltip>
                  {{ t('sysMenu.menuStatus') }}
                </span>
              </template>
              <el-radio-group v-model="form.status">
                <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :value="dict.value">
                  {{ dict.label }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col v-if="form.visible !== '0'" :span="12">
            <el-form-item :label="t('sysMenu.activePath')" prop="form.remark">
              <template #label>
                <span>
                  <el-tooltip :content="t('sysMenu.activeRouteTip')" placement="top">
                    <el-icon>
                      <question-filled />
                    </el-icon>
                  </el-tooltip>
                  {{ t('sysMenu.activeRoute') }}
                </span>
              </template>
              <el-input v-model="form.remark" :placeholder="t('sysMenu.activePathPlaceholder')" />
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

    <el-dialog v-model="deleteDialog.visible" :title="deleteDialog.title" destroy-on-close append-to-bod width="750px">
      <el-tree
        ref="menuTreeRef"
        class="tree-border"
        :data="menuOptions"
        show-checkbox
        node-key="menuId"
        :check-strictly="false"
        :empty-text="t('sysMenu.loadingText')"
        :default-expanded-keys="[0]"
        :props="{ value: 'menuId', label: 'menuName', children: 'children' } as any"
      />
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitDeleteForm" :loading="deleteLoading">{{ t('common.confirm') }}</el-button>
          <el-button @click="cancelCascade">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Menu" lang="ts">
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { addMenu, cascadeDelMenu, delMenu, getMenu, listMenu, updateMenu } from '@/api/system/menu';
import { MenuForm, MenuQuery, MenuVO } from '@/api/system/menu/types';
import { MenuTypeEnum } from '@/enums/MenuTypeEnum';

interface MenuOptionsType {
  menuId: number;
  menuName: string;
  children: MenuOptionsType[] | undefined;
}

const { t } = useI18n();
const { isMobile } = useMobileListView();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sys_show_hide, sys_normal_disable } = toRefs<any>(proxy?.useDict('sys_show_hide', 'sys_normal_disable'));

const menuList = ref<MenuVO[]>([]);
const menuChildrenListMap = ref<Record<string, MenuVO[]>>({});
const menuCards = computed(() => {
  const out: Array<MenuVO & { depth: number }> = [];
  const walk = (nodes: MenuVO[] | undefined, depth: number) => {
    for (const node of nodes || []) {
      out.push({ ...node, depth });
      walk(menuChildrenListMap.value[String(node.menuId)], depth + 1);
    }
  };
  walk(menuList.value, 0);
  return out;
});
const menuExpandMap = ref({});
const loading = ref(true);
const showSearch = ref(true);
const menuOptions = ref<MenuOptionsType[]>([]);

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

const queryFormRef = ref<{ resetFields: () => void }>();
const menuFormRef = ref<ElFormInstance>();
const initFormData = {
  path: '',
  menuId: undefined,
  parentId: 0,
  menuName: '',
  icon: '',
  menuType: MenuTypeEnum.M,
  orderNum: 1,
  isFrame: '1',
  isCache: '0',
  visible: '0',
  status: '0'
};
const data = reactive<PageData<MenuForm, MenuQuery>>({
  form: { ...initFormData },
  queryParams: {
    menuName: undefined,
    status: undefined
  },
  rules: {
    menuName: [{ required: true, message: t('sysMenu.menuNameRequired'), trigger: 'blur' }],
    orderNum: [{ required: true, message: t('sysMenu.orderNumRequired'), trigger: 'blur' }],
    path: [{ required: true, message: t('sysMenu.pathRequired'), trigger: 'blur' }]
  }
});

const menuTableRef = ref<ElTableInstance>();

const { queryParams, form, rules } = toRefs<PageData<MenuForm, MenuQuery>>(data);

/** 获取子菜单列表 */
const getChildrenList = async (row: any, treeNode: unknown, resolve: (data: any[]) => void) => {
  menuExpandMap.value[row.menuId] = { row, treeNode, resolve };
  const children = menuChildrenListMap.value[row.menuId] || [];
  // 菜单的子菜单清空后关闭展开
  if (children.length == 0) {
    // fix: 处理当菜单只有一个子菜单并被删除，需要将父菜单的展开状态关闭
    menuTableRef.value?.updateKeyChildren(row.menuId, children);
  }
  resolve(children);
};

/** 收起菜单时从menuExpandMap中删除对应菜单id数据 */
const expandMenuHandle = async (row: any, expanded: boolean) => {
  if (!expanded) {
    menuExpandMap.value[row.menuId] = undefined;
  }
};

/** 刷新展开的菜单数据 */
const refreshLoadTree = (parentId: string | number) => {
  if (menuExpandMap.value[parentId]) {
    const { row, treeNode, resolve } = menuExpandMap.value[parentId];
    if (row) {
      getChildrenList(row, treeNode, resolve);
      if (row.parentId) {
        const grandpaMenu = menuExpandMap.value[row.parentId];
        getChildrenList(grandpaMenu.row, grandpaMenu.treeNode, grandpaMenu.resolve);
      }
    }
  }
};

/** 重新加载所有已展开的菜单的数据 */
const refreshAllExpandMenuData = () => {
  for (const menuId in menuExpandMap.value) {
    refreshLoadTree(menuId);
  }
};

/** 查询菜单列表 */
const getList = async () => {
  loading.value = true;
  const res = await listMenu(queryParams.value);

  const tempMap: Record<string, MenuVO[]> = {};
  // 存储 父菜单:子菜单列表
  for (const menu of res.data) {
    const parentId = menu.parentId;
    if (!tempMap[parentId]) {
      tempMap[parentId] = [];
    }
    tempMap[parentId].push(menu);
  }
  // 创建一个当前所有 menuId 的 Set，用于查找父菜单是否存在于当前数据中
  const menuIdSet = new Set();
  // 设置有没有子菜单
  for (const menu of res.data) {
    menu['hasChildren'] = tempMap[menu.menuId]?.length > 0;
    menuIdSet.add(menu.menuId);
  }
  menuChildrenListMap.value = tempMap;
  // 找出所有父ID不在当前菜单ID集合中的菜单项，作为新的顶层菜单
  menuList.value = res.data.filter((menu) => !menuIdSet.has(menu.parentId));
  // 根据新数据重新加载子菜单数据
  refreshAllExpandMenuData();
  loading.value = false;
};
/** 查询菜单下拉树结构 */
const getTreeselect = async () => {
  menuOptions.value = [];
  const response = await listMenu();
  const menu: MenuOptionsType = { menuId: 0, menuName: t('sysMenu.rootMenu'), children: [] };
  menu.children = proxy?.handleTree<MenuOptionsType>(response.data, 'menuId');
  menuOptions.value.push(menu);
};
/** 取消按钮 */
const cancel = () => {
  reset();
  dialog.visible = false;
};
/** 表单重置 */
const reset = () => {
  form.value = { ...initFormData };
  menuFormRef.value?.resetFields();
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
/** 新增按钮操作 */
const handleAdd = (row?: MenuVO) => {
  reset();
  getTreeselect();
  row && row.menuId ? (form.value.parentId = row.menuId) : (form.value.parentId = 0);
  dialog.visible = true;
  dialog.title = t('sysMenu.addMenu');
};
/** 修改按钮操作 */
const handleUpdate = async (row: MenuVO) => {
  reset();
  await getTreeselect();
  if (row.menuId) {
    const { data } = await getMenu(row.menuId);
    form.value = data;
  }
  dialog.visible = true;
  dialog.title = t('sysMenu.editMenu');
};
/** 提交按钮 */
const submitForm = () => {
  menuFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      form.value.menuId ? await updateMenu(form.value) : await addMenu(form.value);
      proxy?.$modal.msgSuccess(t('common.operationSuccess'));
      dialog.visible = false;
      await getList();
    }
  });
};
/** 删除按钮操作 */
const handleDelete = async (row: MenuVO) => {
  await proxy?.$modal.confirm(t('sysMenu.deleteConfirm', { menuName: row.menuName }));
  await delMenu(row.menuId);
  await getList();
  proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
};

const deleteLoading = ref<boolean>(false);
const menuTreeRef = ref<ElTreeInstance>();

const deleteDialog = reactive<DialogOption>({
  visible: false,
  title: t('sysMenu.cascadeDeleteTitle')
});

/** 级联删除按钮操作 */
const handleCascadeDelete = () => {
  menuTreeRef.value?.setCheckedKeys([]);
  getTreeselect();
  deleteDialog.visible = true;
};

/** 取消按钮 */
const cancelCascade = () => {
  menuTreeRef.value?.setCheckedKeys([]);
  deleteDialog.visible = false;
};

/** 删除提交按钮 */
const submitDeleteForm = async () => {
  const menuIds = menuTreeRef.value?.getCheckedKeys();
  if (menuIds.length < 0) {
    proxy?.$modal.msgWarning(t('sysMenu.selectDeleteMenu'));
    return;
  }

  deleteLoading.value = true;
  await cascadeDelMenu(menuIds).finally(() => (deleteLoading.value = false));
  await getList();
  proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
  deleteDialog.visible = false;
};

onMounted(() => {
  getList();
});
</script>

<style scoped lang="scss">
.tree-border {
  height: 300px;
  overflow: auto;
}
</style>
