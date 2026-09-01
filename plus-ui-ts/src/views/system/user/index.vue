<template>
  <div class="page-container">
    <el-row :gutter="20">
      <!-- 部门树 -->
      <el-col :lg="4" :xs="24" style="">
        <el-card shadow="hover">
          <div v-if="isMobile" class="mobile-tree-toggle">
            <span>{{ t('sysUser.deptNamePlaceholder') }}</span>
            <el-button text type="primary" @click="treeCollapsed = !treeCollapsed">
              {{ treeCollapsed ? t('common.expandFilter') : t('common.collapseFilter') }}
            </el-button>
          </div>
          <template v-if="!isMobile || !treeCollapsed">
            <el-input v-model="deptName" :placeholder="t('sysUser.deptNamePlaceholder')" prefix-icon="Search" clearable />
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
          <div v-show="showSearch" class="mb-[10px]">
            <el-card shadow="hover">
              <el-form ref="queryFormRef" :model="queryParams" :inline="true" label-position="top" class="search-form-top">
                <el-form-item :label="t('sysUser.userName')" prop="userName">
                  <el-input v-model="queryParams.userName" :placeholder="t('sysUser.userNamePlaceholder')" clearable @keyup.enter="handleQuery" />
                </el-form-item>
                <el-form-item :label="t('sysUser.nickName')" prop="nickName">
                  <el-input v-model="queryParams.nickName" :placeholder="t('sysUser.nickNamePlaceholder')" clearable @keyup.enter="handleQuery" />
                </el-form-item>
                <el-form-item :label="t('sysUser.phonenumber')" prop="phonenumber">
                  <el-input
                    v-model="queryParams.phonenumber"
                    :placeholder="t('sysUser.phonenumberPlaceholder')"
                    clearable
                    @keyup.enter="handleQuery"
                  />
                </el-form-item>

                <el-form-item :label="t('common.status')" prop="status">
                  <el-select v-model="queryParams.status" :placeholder="t('sysUser.userStatus')" clearable>
                    <el-option v-for="dict in sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value" />
                  </el-select>
                </el-form-item>
                <el-form-item :label="t('sysUser.createTime')" style="width: 308px">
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
                <el-form-item label=" ">
                  <el-button type="primary" icon="Search" @click="handleQuery">{{ t('common.search') }}</el-button>
                  <el-button icon="Refresh" @click="resetQuery">{{ t('common.reset') }}</el-button>
                </el-form-item>
              </el-form>
            </el-card>
          </div>
        </transition>

        <el-card shadow="hover">
          <template #header>
            <el-row :gutter="10">
              <el-col :span="1.5">
                <el-button v-has-permi="['system:user:add']" type="primary" plain icon="Plus" @click="handleAdd()">{{ t('common.add') }}</el-button>
              </el-col>
              <el-col v-if="!isMobile" :span="1.5">
                <el-button v-has-permi="['system:user:edit']" plain :disabled="single" icon="Edit" @click="handleUpdate()">
                  {{ t('common.edit') }}
                </el-button>
              </el-col>
              <el-col v-if="!isMobile" :span="1.5">
                <el-button v-has-permi="['system:user:remove']" plain :disabled="multiple" icon="Delete" @click="handleDelete()">
                  {{ t('common.delete') }}
                </el-button>
              </el-col>
              <el-col :span="1.5">
                <el-dropdown class="mt-[1px]">
                  <el-button plain>
                    {{ t('common.more') }}
                    <el-icon class="el-icon--right"><arrow-down /></el-icon
                  ></el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item icon="Download" @click="importTemplate">{{ t('sysUser.downloadTemplate') }}</el-dropdown-item>
                      <!-- 注意 由于el-dropdown-item标签是延迟加载的 所以v-has-permi自定义标签不生效 需要使用v-if调用方法执行 -->
                      <el-dropdown-item v-if="checkPermi(['system:user:import'])" icon="Top" @click="handleImport">{{
                        t('sysUser.importData')
                      }}</el-dropdown-item>
                      <el-dropdown-item v-if="checkPermi(['system:user:export'])" icon="Download" @click="handleExport">{{
                        t('sysUser.exportData')
                      }}</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </el-col>
              <right-toolbar v-model:show-search="showSearch" :columns="columns" :search="true" @query-table="getList"></right-toolbar>
            </el-row>
          </template>

          <!-- 首次加载用骨架屏保持版式，后续刷新仍走 v-loading 避免表格重挂载闪烁 -->
          <page-skeleton v-if="loading && !userList?.length" :search="false" :rows="8" />
          <el-table v-else-if="!isMobile" v-loading="loading" :data="userList" @selection-change="handleSelectionChange">
            <template #empty>
              <empty-state :description="t('sysUser.emptyData')" />
            </template>
            <el-table-column type="selection" width="50" align="center" />
            <el-table-column v-if="columns[0].visible" key="userId" :label="t('sysUser.userId')" prop="userId" width="90" />
            <el-table-column
              v-if="columns[1].visible"
              key="userName"
              :label="t('sysUser.userName')"
              prop="userName"
              :show-overflow-tooltip="true"
            />
            <el-table-column
              v-if="columns[2].visible"
              key="nickName"
              :label="t('sysUser.nickName')"
              prop="nickName"
              :show-overflow-tooltip="true"
            />
            <el-table-column
              v-if="columns[3].visible"
              key="deptName"
              :label="t('sysUser.dept')"
              prop="deptName"
              :show-overflow-tooltip="true"
            >
              <template #default="scope">
                <span>{{ scope.row.deptName || '-' }}</span>
                <el-tag v-if="scope.row.secondaryDeptIds && scope.row.secondaryDeptIds.length" size="small" type="info" class="ml-1">
                  {{ t('sysUser.secondaryDeptCount', { n: scope.row.secondaryDeptIds.length }) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column v-if="columns[4].visible" key="phonenumber" :label="t('sysUser.phonenumber')" prop="phonenumber" width="130" />
            <el-table-column v-if="columns[5].visible" key="status" :label="t('common.status')" align="center">
              <template #default="scope">
                <el-switch v-model="scope.row.status" active-value="0" inactive-value="1" @change="handleStatusChange(scope.row)"></el-switch>
              </template>
            </el-table-column>

            <el-table-column v-if="columns[6].visible" :label="t('sysUser.createTime')" align="center" prop="createTime" width="160">
              <template #default="scope">
                <span>{{ scope.row.createTime }}</span>
              </template>
            </el-table-column>

            <el-table-column :label="t('sysUser.operation')" fixed="right" align="right" width="180" class-name="small-padding fixed-width">
              <template #default="scope">
                <div class="table-row-actions">
                  <el-tooltip v-if="scope.row.userId !== 1" :content="t('common.edit')" placement="top">
                  <el-button v-hasPermi="['system:user:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip v-if="scope.row.userId !== 1" :content="t('common.delete')" placement="top">
                  <el-button v-hasPermi="['system:user:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
                </el-tooltip>

                <el-tooltip v-if="scope.row.userId !== 1" :content="t('sysUser.resetPwd')" placement="top">
                  <el-button v-hasPermi="['system:user:resetPwd']" link type="primary" icon="Key" @click="handleResetPwd(scope.row)"></el-button>
                </el-tooltip>

                  <el-tooltip v-if="scope.row.userId !== 1" :content="t('sysUser.authRole')" placement="top">
                    <el-button v-hasPermi="['system:user:edit']" link type="primary" icon="CircleCheck" @click="handleAuthRole(scope.row)"></el-button>
                  </el-tooltip>
                </div>
              </template>
            </el-table-column>
          </el-table>
          <div v-else v-loading="loading" class="mobile-card-list">
            <MobileDataCard
              v-for="row in userList"
              :key="row.userId"
              :title="row.nickName || row.userName"
              :subtitle="row.userName"
              :fields="[
                { label: t('sysUser.dept'), value: row.deptName },
                { label: t('sysUser.phonenumber'), value: row.phonenumber },
                { label: t('sysUser.createTime'), value: row.createTime }
              ]"
            >
              <template #status>
                <el-switch v-if="row.userId !== 1" v-model="row.status" active-value="0" inactive-value="1" @change="handleStatusChange(row)" />
              </template>
              <template #actions>
                <template v-if="row.userId !== 1">
                  <el-button v-hasPermi="['system:user:edit']" link type="primary" size="small" @click="handleUpdate(row as any)">{{
                    t('common.edit')
                  }}</el-button>
                  <el-button v-hasPermi="['system:user:remove']" link type="danger" size="small" @click="handleDelete(row)">{{
                    t('common.delete')
                  }}</el-button>
                  <el-button v-hasPermi="['system:user:resetPwd']" link type="primary" size="small" @click="handleResetPwd(row)">{{
                    t('sysUser.resetPwd')
                  }}</el-button>
                  <el-button v-hasPermi="['system:user:edit']" link type="primary" size="small" @click="handleAuthRole(row)">{{
                    t('sysUser.authRole')
                  }}</el-button>
                </template>
              </template>
            </MobileDataCard>
            <el-empty v-if="!loading && !userList?.length" :description="t('sysUser.emptyData')" />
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

    <!-- 添加或修改用户配置对话框 -->
    <el-dialog ref="formDialogRef" v-model="dialog.visible" :title="dialog.title" width="600px" append-to-body @close="closeDialog">
      <el-form ref="userFormRef" :model="form" :rules="rules" label-width="80px">
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('sysUser.nickName')" prop="nickName">
              <el-input v-model="form.nickName" :placeholder="t('sysUser.nickNamePlaceholder')" maxlength="30" />
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.userId == null || form.userId != useUserStore().userId">
            <el-form-item :label="t('sysUser.belongDept')" prop="deptId">
              <el-tree-select
                v-model="form.deptId"
                :data="enabledDeptOptions"
                :props="{ value: 'id', label: 'label', children: 'children' } as any"
                value-key="id"
                :placeholder="t('sysUser.selectDept')"
                check-strictly
                @change="handleDeptChange"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row v-if="form.userId == null || form.userId != useUserStore().userId">
          <el-col :span="24">
            <el-form-item :label="t('sysUser.secondaryDepts')" prop="secondaryDeptIds">
              <el-tree-select
                v-model="form.secondaryDeptIds"
                :data="secondaryDeptOptions"
                :props="{ value: 'id', label: 'label', children: 'children', disabled: 'disabled' } as any"
                value-key="id"
                multiple
                show-checkbox
                check-strictly
                filterable
                clearable
                :placeholder="t('sysUser.selectSecondaryDepts')"
                style="width: 100%"
              />
              <div class="text-xs text-[var(--el-text-color-secondary)] mt-1">{{ t('sysUser.secondaryDeptHint') }}</div>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('sysUser.phonenumber')" prop="phonenumber">
              <el-input v-model="form.phonenumber" :placeholder="t('sysUser.phonenumberPlaceholder')" maxlength="11" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('sysUser.email')" prop="email">
              <el-input v-model="form.email" :placeholder="t('sysUser.emailPlaceholder')" maxlength="50" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item v-if="form.userId == undefined" :label="t('sysUser.userName')" prop="userName">
              <el-input v-model="form.userName" :placeholder="t('sysUser.userNamePlaceholder')" maxlength="30" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item v-if="form.userId == undefined" :label="t('sysUser.password')" prop="password">
              <el-input v-model="form.password" :placeholder="t('sysUser.passwordPlaceholder')" type="password" maxlength="20" show-password />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('sysUser.sex')">
              <el-select v-model="form.sex" :placeholder="t('common.pleaseSelect')">
                <el-option v-for="dict in sys_user_sex" :key="dict.value" :label="dict.label" :value="dict.value"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('common.status')">
              <el-radio-group v-model="form.status">
                <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12" v-if="form.userId == null || form.userId != useUserStore().userId">
            <el-form-item :label="t('sysUser.post')">
              <el-select v-model="form.postIds" multiple :placeholder="t('common.pleaseSelect')">
                <el-option
                  v-for="item in postOptions"
                  :key="item.postId"
                  :label="item.postName"
                  :value="item.postId"
                  :disabled="item.status == '1'"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.userId == null || form.userId != useUserStore().userId">
            <el-form-item :label="t('sysUser.role')" prop="roleIds">
              <el-select v-model="form.roleIds" filterable multiple :placeholder="t('common.pleaseSelect')">
                <el-option
                  v-for="item in roleOptions"
                  :key="item.roleId"
                  :label="item.roleName"
                  :value="item.roleId"
                  :disabled="item.status == '1'"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('sysUser.remark')">
              <el-input v-model="form.remark" type="textarea" :placeholder="t('sysUser.contentPlaceholder')"></el-input>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="cancel()">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 用户导入对话框 -->
    <el-dialog v-model="upload.open" :title="upload.title" width="400px" append-to-body>
      <el-upload
        ref="uploadRef"
        :limit="1"
        accept=".xlsx, .xls"
        :headers="upload.headers"
        :action="upload.url + '?updateSupport=' + upload.updateSupport"
        :disabled="upload.isUploading"
        :on-progress="handleFileUploadProgress"
        :on-success="handleFileSuccess"
        :auto-upload="false"
        drag
      >
        <el-icon class="el-icon--upload">
          <i-ep-upload-filled />
        </el-icon>
        <div class="el-upload__text">
          {{ t('sysUser.dragUpload') }}<em>{{ t('sysUser.clickUpload') }}</em>
        </div>
        <template #tip>
          <div class="text-center el-upload__tip">
            <div class="el-upload__tip"><el-checkbox v-model="upload.updateSupport" />{{ t('sysUser.updateExistUser') }}</div>
            <span>{{ t('sysUser.importFormatTip') }}</span>
            <el-link type="primary" :underline="false" style="font-size: 12px; vertical-align: baseline" @click="importTemplate">{{
              t('sysUser.downloadTemplate')
            }}</el-link>
          </div>
        </template>
      </el-upload>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitFileForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="upload.open = false">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="User" lang="ts">
import { useI18n } from 'vue-i18n';
import DOMPurify from 'dompurify';
import api from '@/api/system/user';
import { UserForm, UserQuery, UserVO } from '@/api/system/user/types';
import { DeptTreeVO, DeptVO } from '@/api/system/dept/types';
import { RoleVO } from '@/api/system/role/types';
import { PostVO } from '@/api/system/post/types';
import { globalHeaders } from '@/utils/request';
import { to } from 'await-to-js';
import { optionselect } from '@/api/system/post';
import { checkPermi } from '@/utils/permission';
import { useUserStore } from '@/store/modules/user';
import PageSkeleton from '@/components/Page/PageSkeleton.vue';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { t } = useI18n();
const router = useRouter();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sys_normal_disable, sys_user_sex } = toRefs<any>(proxy?.useDict('sys_normal_disable', 'sys_user_sex'));
const userList = ref<UserVO[]>();
const loading = ref(true);
const { isMobile, showSearch } = useMobileListView();
const treeCollapsed = ref(true);
const ids = ref<Array<number | string>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const dateRange = ref<[DateModelType, DateModelType]>(['', '']);
const deptName = ref('');
const deptOptions = ref<DeptTreeVO[]>([]);
const enabledDeptOptions = ref<DeptTreeVO[]>([]);
const initPassword = ref<string>('');
const postOptions = ref<PostVO[]>([]);
const roleOptions = ref<RoleVO[]>([]);
/*** 用户导入参数 */
const upload = reactive<ImportOption>({
  // 是否显示弹出层（用户导入）
  open: false,
  // 弹出层标题（用户导入）
  title: '',
  // 是否禁用上传
  isUploading: false,
  // 是否更新已经存在的用户数据
  updateSupport: 0,
  // 设置上传的请求头部
  headers: globalHeaders(),
  // 上传的地址
  url: import.meta.env.VITE_APP_BASE_API + '/system/user/importData'
});
// 列显隐信息
const columns = ref<FieldOption[]>([
  { key: 0, label: t('sysUser.userId'), visible: false, children: [] },
  { key: 1, label: t('sysUser.userName'), visible: true, children: [] },
  { key: 2, label: t('sysUser.nickName'), visible: true, children: [] },
  { key: 3, label: t('sysUser.dept'), visible: true, children: [] },
  { key: 4, label: t('sysUser.phonenumber'), visible: true, children: [] },
  { key: 5, label: t('common.status'), visible: true, children: [] },
  { key: 6, label: t('sysUser.createTime'), visible: true, children: [] }
]);

const deptTreeRef = ref<ElTreeInstance>();
const queryFormRef = ref<ElFormInstance>();
const userFormRef = ref<ElFormInstance>();
const uploadRef = ref<ElUploadInstance>();
const formDialogRef = ref<ElDialogInstance>();

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

const initFormData: UserForm = {
  userId: undefined,
  deptId: undefined,
  secondaryDeptIds: [],
  userName: '',
  nickName: undefined,
  password: '',
  phonenumber: undefined,
  email: undefined,
  sex: undefined,
  status: '0',
  remark: '',
  postIds: [],
  roleIds: []
};

const initData: PageData<UserForm, UserQuery> = {
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    userName: '',
    phonenumber: '',
    status: '',
    deptId: '',
    roleId: ''
  },
  rules: {}
};
const data = reactive<PageData<UserForm, UserQuery>>(initData);

const { queryParams, form } = toRefs<PageData<UserForm, UserQuery>>(data);

/** 兼职组织树：禁用与主组织相同的节点 */
const secondaryDeptOptions = computed(() => markPrimaryDeptDisabled(enabledDeptOptions.value, form.value.deptId));

const rules = computed(() => ({
  userName: [
    { required: true, message: t('sysUser.userNameRequired'), trigger: 'blur' },
    {
      min: 2,
      max: 20,
      message: t('sysUser.userNameLength'),
      trigger: 'blur'
    }
  ],
  nickName: [{ required: true, message: t('sysUser.nickNameRequired'), trigger: 'blur' }],
  password: [
    { required: true, message: t('sysUser.passwordRequired'), trigger: 'blur' },
    {
      min: 5,
      max: 20,
      message: t('sysUser.passwordLength'),
      trigger: 'blur'
    },
    { pattern: /^[^<>"'|\\]+$/, message: t('sysUser.illegalChars'), trigger: 'blur' }
  ],
  email: [
    {
      type: 'email',
      message: t('sysUser.emailInvalid'),
      trigger: ['blur', 'change']
    }
  ],
  phonenumber: [
    {
      pattern: /^1[3456789][0-9]\d{8}$/,
      message: t('sysUser.phoneInvalid'),
      trigger: 'blur'
    }
  ],
  roleIds: [{ required: true, message: t('sysUser.roleRequired'), trigger: 'blur' }]
}));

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

/** 查询用户列表 */
const getList = async () => {
  loading.value = true;
  const res = await api.listUser(proxy?.addDateRange(queryParams.value, dateRange.value));
  loading.value = false;
  userList.value = res.rows;
  total.value = res.total;
};

/** 查询部门下拉树结构 */
const getDeptTree = async () => {
  const res = await api.deptTreeSelect();
  deptOptions.value = res.data;
  enabledDeptOptions.value = filterDisabledDept(res.data);
};

/** 过滤禁用的部门 */
const filterDisabledDept = (deptList: DeptTreeVO[]) => {
  return deptList.filter((dept) => {
    if (dept.disabled) {
      return false;
    }
    if (dept.children && dept.children.length) {
      dept.children = filterDisabledDept(dept.children);
    }
    return true;
  });
};

/** 节点单击事件 */
const handleNodeClick = (data: DeptVO) => {
  queryParams.value.deptId = data.id;
  handleQuery();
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
  queryParams.value.deptId = undefined;
  deptTreeRef.value?.setCurrentKey(undefined);
  handleQuery();
};

/** 删除按钮操作 */
const handleDelete = async (row?: UserVO) => {
  const userIds = row?.userId || ids.value;
  const [err] = await to(proxy?.$modal.confirm(t('sysUser.deleteConfirm', { userIds })) as any);
  if (!err) {
    await api.delUser(userIds);
    await getList();
    proxy?.$modal.msgSuccess(t('common.deleteSuccess'));
  }
};

/** 用户状态修改  */
const handleStatusChange = async (row: UserVO) => {
  const text = row.status === '0' ? t('common.enable') : t('common.disable');
  try {
    await proxy?.$modal.confirm(t('sysUser.statusConfirm', { text, userName: row.userName }));
    await api.changeUserStatus(row.userId, row.status);
    proxy?.$modal.msgSuccess(t('sysUser.statusSuccess', { text }));
  } catch (err) {
    row.status = row.status === '0' ? '1' : '0';
  }
};
/** 跳转角色分配 */
const handleAuthRole = (row: UserVO) => {
  const userId = row.userId;
  router.push('/system/user-auth/role/' + userId);
};

/** 重置密码按钮操作 */
const handleResetPwd = async (row: UserVO) => {
  const [err, res] = await to(
    ElMessageBox.prompt(t('sysUser.resetPwdPrompt', { userName: row.userName }), t('common.tip'), {
      confirmButtonText: t('common.confirm'),
      cancelButtonText: t('common.cancel'),
      closeOnClickModal: false,
      inputPattern: /^.{5,20}$/,
      inputErrorMessage: t('sysUser.passwordLength'),
      inputValidator: (value) => {
        if (/<|>|"|'|\||\\/.test(value)) {
          return t('sysUser.illegalChars');
        }
      }
    })
  );
  if (!err && res) {
    await api.resetUserPwd(row.userId, res.value);
    proxy?.$modal.msgSuccess(t('sysUser.resetPwdSuccess', { password: res.value }));
  }
};

/** 选择条数  */
const handleSelectionChange = (selection: UserVO[]) => {
  ids.value = selection.map((item) => item.userId);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
};

/** 导入按钮操作 */
const handleImport = () => {
  upload.title = t('sysUser.importTitle');
  upload.open = true;
};
/** 导出按钮操作 */
const handleExport = () => {
  proxy?.download(
    'system/user/export',
    {
      ...queryParams.value
    },
    `user_${new Date().getTime()}.xlsx`
  );
};
/** 下载模板操作 */
const importTemplate = () => {
  proxy?.download('system/user/importTemplate', {}, `user_template_${new Date().getTime()}.xlsx`);
};

/**文件上传中处理 */
const handleFileUploadProgress = () => {
  upload.isUploading = true;
};
/** 文件上传成功处理 */
const handleFileSuccess = (response: any, file: UploadFile) => {
  upload.open = false;
  upload.isUploading = false;
  uploadRef.value?.handleRemove(file);
  // 安全：导入结果回含 Excel 单元格内容（用户可控），先 DOMPurify 消毒再按 HTML 渲染，防存储型 XSS
  const safeMsg = DOMPurify.sanitize(String(response.msg ?? ''), { USE_PROFILES: { html: true } });
  ElMessageBox.alert(
    "<div style='overflow: auto;overflow-x: hidden;max-height: 70vh;padding: 10px 20px 0;'>" + safeMsg + '</div>',
    t('sysUser.importResult'),
    {
      dangerouslyUseHTMLString: true
    }
  );
  getList();
};

/** 提交上传文件 */
function submitFileForm() {
  uploadRef.value?.submit();
}

/** 重置操作表单 */
const reset = () => {
  form.value = { ...initFormData };
  userFormRef.value?.resetFields();
};
/** 取消按钮 */
const cancel = () => {
  dialog.visible = false;
  reset();
};

/** 新增按钮操作 */
const handleAdd = async () => {
  reset();
  const { data } = await api.getUser();
  dialog.visible = true;
  dialog.title = t('sysUser.addUser');
  postOptions.value = data.posts;
  roleOptions.value = data.roles;
  form.value.password = initPassword.value.toString();
};

/** 修改按钮操作 */
const handleUpdate = async (row?: UserForm) => {
  reset();
  const userId = row?.userId || ids.value[0];
  const { data } = await api.getUser(userId);
  dialog.visible = true;
  dialog.title = t('sysUser.editUser');
  Object.assign(form.value, data.user);
  postOptions.value = data.posts;
  roleOptions.value = Array.from(new Map([...data.roles, ...data.user.roles].map((role) => [role.roleId, role])).values());
  form.value.postIds = data.postIds;
  form.value.roleIds = data.roleIds;
  form.value.secondaryDeptIds = data.user.secondaryDeptIds ?? [];
  form.value.password = '';
};

/** 提交按钮 */
const submitForm = () => {
  userFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      if (form.value.userId) {
        // 自己编辑自己的情况下 不允许编辑角色部门岗位
        if (form.value.userId == useUserStore().userId) {
          form.value.roleIds = null;
          form.value.deptId = null;
          form.value.secondaryDeptIds = null as any;
          form.value.postIds = null;
        } else {
          form.value.secondaryDeptIds = form.value.secondaryDeptIds ?? [];
        }
        await api.updateUser(form.value);
      } else {
        form.value.secondaryDeptIds = form.value.secondaryDeptIds ?? [];
        await api.addUser(form.value);
      }
      proxy?.$modal.msgSuccess(t('common.operationSuccess'));
      dialog.visible = false;
      await getList();
    }
  });
};

/**
 * 关闭用户弹窗
 */
const closeDialog = () => {
  dialog.visible = false;
  resetForm();
};

/**
 * 重置表单
 */
const resetForm = () => {
  userFormRef.value?.resetFields();
  userFormRef.value?.clearValidate();

  form.value.id = undefined;
  form.value.status = '1';
};
onMounted(() => {
  getDeptTree(); // 初始化部门数据
  getList(); // 初始化列表数据
  proxy?.getConfigKey('sys.user.initPassword').then((response) => {
    initPassword.value = response.data;
  });
});

async function handleDeptChange(value: number | string) {
  const response = await optionselect(value);
  postOptions.value = response.data;
  form.value.postIds = [];
  // 主组织变更时，从兼职中移除重复项
  if (form.value.secondaryDeptIds?.length) {
    form.value.secondaryDeptIds = form.value.secondaryDeptIds.filter((id) => String(id) !== String(value));
  }
}

/** 复制组织树并将主组织节点标记为禁用 */
function markPrimaryDeptDisabled(nodes: DeptTreeVO[], primaryId?: number | string): DeptTreeVO[] {
  if (!nodes?.length) {
    return [];
  }
  return nodes.map((node) => {
    const cloned: DeptTreeVO = {
      ...node,
      disabled: node.disabled || (primaryId != null && primaryId !== '' && String(node.id) === String(primaryId)),
      children: node.children?.length ? markPrimaryDeptDisabled(node.children, primaryId) : []
    };
    return cloned;
  });
}
</script>

<style lang="scss" scoped>
// 方案 B 搜索区：顶部标签紧凑化，控件 min-width 自适应（全局已解除 68px/240px 写死）
.search-form-top {
  :deep(.el-form-item) {
    margin-right: 16px;
    margin-bottom: 10px;
  }

  :deep(.el-form-item__label) {
    margin-bottom: 4px;
    font-size: 12px;
    color: var(--text-secondary, #64748b);
  }
}
</style>
