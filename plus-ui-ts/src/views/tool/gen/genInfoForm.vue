<template>
  <el-form ref="genInfoForm" :model="infoForm" :rules="rules" label-width="150px">
    <el-row>
      <el-col :span="12">
        <el-form-item prop="tplCategory">
          <template #label>{{ t('toolGen.tplCategory') }}</template>
          <el-select v-model="infoForm.tplCategory" @change="tplSelectChange">
            <el-option :label="t('toolGen.tplCrud')" value="crud" />
            <el-option :label="t('toolGen.tplTree')" value="tree" />
          </el-select>
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item prop="packageName">
          <template #label>
            {{ t('toolGen.packageName') }}
            <el-tooltip :content="t('toolGen.tips.packageName')" placement="top">
              <el-icon><question-filled /></el-icon>
            </el-tooltip>
          </template>
          <el-input v-model="infoForm.packageName" />
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item prop="moduleName">
          <template #label>
            {{ t('toolGen.moduleName') }}
            <el-tooltip :content="t('toolGen.tips.moduleName')" placement="top">
              <el-icon><question-filled /></el-icon>
            </el-tooltip>
          </template>
          <el-input v-model="infoForm.moduleName" />
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item prop="businessName">
          <template #label>
            {{ t('toolGen.businessName') }}
            <el-tooltip :content="t('toolGen.tips.businessName')" placement="top">
              <el-icon><question-filled /></el-icon>
            </el-tooltip>
          </template>
          <el-input v-model="infoForm.businessName" />
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item prop="functionName">
          <template #label>
            {{ t('toolGen.functionName') }}
            <el-tooltip :content="t('toolGen.tips.functionName')" placement="top">
              <el-icon><question-filled /></el-icon>
            </el-tooltip>
          </template>
          <el-input v-model="infoForm.functionName" />
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item>
          <template #label>
            {{ t('toolGen.parentMenu') }}
            <el-tooltip :content="t('toolGen.tips.parentMenu')" placement="top">
              <el-icon><question-filled /></el-icon>
            </el-tooltip>
          </template>
          <el-tree-select
            v-model="infoForm.parentMenuId"
            :data="menuOptions"
            :props="{ value: 'menuId', label: 'menuName', children: 'children' } as any"
            value-key="menuId"
            node-key="menuId"
            :placeholder="t('toolGen.parentMenuPlaceholder')"
            check-strictly
            filterable
            clearable
            highlight-current
          />
        </el-form-item>
      </el-col>

      <el-col :span="12">
        <el-form-item prop="genType">
          <template #label>
            {{ t('toolGen.genType') }}
            <el-tooltip :content="t('toolGen.tips.genType')" placement="top">
              <el-icon><question-filled /></el-icon>
            </el-tooltip>
          </template>
          <el-radio v-model="infoForm.genType" value="0">{{ t('toolGen.genTypeZip') }}</el-radio>
          <el-radio v-model="infoForm.genType" value="1">{{ t('toolGen.genTypeCustom') }}</el-radio>
        </el-form-item>
      </el-col>

      <el-col v-if="infoForm.genType == '1'" :span="24">
        <el-form-item prop="genPath">
          <template #label>
            {{ t('toolGen.genPath') }}
            <el-tooltip :content="t('toolGen.tips.genPath')" placement="top">
              <el-icon><question-filled /></el-icon>
            </el-tooltip>
          </template>
          <el-input v-model="infoForm.genPath">
            <template #append>
              <el-dropdown>
                <el-button type="primary">
                  {{ t('toolGen.recentPathQuickSelect') }}
                  <i class="el-icon-arrow-down el-icon--right"></i>
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item @click="infoForm.genPath = '/'">{{ t('toolGen.restoreDefaultPath') }}</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>
          </el-input>
        </el-form-item>
      </el-col>
    </el-row>

    <template v-if="info.tplCategory == 'tree'">
      <h4 class="form-header">{{ t('toolGen.otherInfo') }}</h4>
      <el-row v-show="info.tplCategory == 'tree'">
        <el-col :span="12">
          <el-form-item>
            <template #label>
              {{ t('toolGen.treeCode') }}
              <el-tooltip :content="t('toolGen.tips.treeCode')" placement="top">
                <el-icon><question-filled /></el-icon>
              </el-tooltip>
            </template>
            <el-select v-model="infoForm.treeCode" :placeholder="t('common.pleaseSelect')">
              <el-option
                v-for="(column, index) in info.columns"
                :key="index"
                :label="column.columnName + '：' + column.columnComment"
                :value="column.columnName"
              ></el-option>
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item>
            <template #label>
              {{ t('toolGen.treeParentCode') }}
              <el-tooltip :content="t('toolGen.tips.treeParentCode')" placement="top">
                <el-icon><question-filled /></el-icon>
              </el-tooltip>
            </template>
            <el-select v-model="infoForm.treeParentCode" :placeholder="t('common.pleaseSelect')">
              <el-option
                v-for="(column, index) in infoForm.columns"
                :key="index"
                :label="column.columnName + '：' + column.columnComment"
                :value="column.columnName"
              ></el-option>
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item>
            <template #label>
              {{ t('toolGen.treeName') }}
              <el-tooltip :content="t('toolGen.tips.treeName')" placement="top">
                <el-icon><question-filled /></el-icon>
              </el-tooltip>
            </template>
            <el-select v-model="infoForm.treeName" :placeholder="t('common.pleaseSelect')">
              <el-option
                v-for="(column, index) in info.columns"
                :key="index"
                :label="column.columnName + '：' + column.columnComment"
                :value="column.columnName"
              ></el-option>
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
    </template>

    <template v-if="info.tplCategory == 'sub'">
      <h4 class="form-header">{{ t('toolGen.relationInfo') }}</h4>
      <el-row>
        <el-col :span="12">
          <el-form-item>
            <template #label>
              {{ t('toolGen.subTableName') }}
              <el-tooltip :content="t('toolGen.tips.subTableName')" placement="top">
                <el-icon><question-filled /></el-icon>
              </el-tooltip>
            </template>
            <el-select v-model="infoForm.subTableName" :placeholder="t('common.pleaseSelect')" @change="subSelectChange">
              <el-option
                v-for="(tbl, index) in table"
                :key="index"
                :label="tbl.tableName + '：' + tbl.tableComment"
                :value="tbl.tableName"
              ></el-option>
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item>
            <template #label>
              {{ t('toolGen.subTableFkName') }}
              <el-tooltip :content="t('toolGen.tips.subTableFkName')" placement="top">
                <el-icon><question-filled /></el-icon>
              </el-tooltip>
            </template>
            <el-select v-model="infoForm.subTableFkName" :placeholder="t('common.pleaseSelect')">
              <el-option
                v-for="(column, index) in subColumns"
                :key="index"
                :label="column.columnName + '：' + column.columnComment"
                :value="column.columnName"
              ></el-option>
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
    </template>
  </el-form>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { listMenu } from '@/api/system/menu';
import { propTypes } from '@/utils/propTypes';

interface MenuOptionsType {
  menuId: number | string;
  menuName: string;
  children?: MenuOptionsType[];
}
const { t } = useI18n();
const { proxy } = getCurrentInstance();

const subColumns = ref<any>([]);
const menuOptions = ref<Array<MenuOptionsType>>([]);

const props = defineProps({
  info: propTypes.any.isRequired,
  tables: propTypes.any.isRequired
});

const infoForm = computed(() => props.info);

const table = computed(() => props.tables);

// 表单校验
const rules = computed(() => ({
  tplCategory: [{ required: true, message: t('toolGen.tplCategoryRequired'), trigger: 'blur' }],
  packageName: [{ required: true, message: t('toolGen.packageNameRequired'), trigger: 'blur' }],
  moduleName: [{ required: true, message: t('toolGen.moduleNameRequired'), trigger: 'blur' }],
  businessName: [{ required: true, message: t('toolGen.businessNameRequired'), trigger: 'blur' }],
  functionName: [{ required: true, message: t('toolGen.functionNameRequired'), trigger: 'blur' }]
}));
const subSelectChange = () => {
  infoForm.value.subTableFkName = '';
};
const tplSelectChange = (value: string) => {
  if (value !== 'sub') {
    infoForm.value.subTableName = '';
    infoForm.value.subTableFkName = '';
  }
};
const setSubTableColumns = (value: string) => {
  table.value.forEach((item: any) => {
    const name = item.tableName;
    if (value === name) {
      subColumns.value = item.columns;
      return;
    }
  });
};

/** 查询菜单下拉树结构 */
const getMenuTreeselect = async () => {
  const res = await listMenu();
  const data = proxy?.handleTree<MenuOptionsType>(res.data, 'menuId');

  if (data) {
    menuOptions.value = data;
  }
};

watch(
  () => props.info.subTableName,
  (val) => {
    setSubTableColumns(val);
  }
);

onMounted(() => {
  getMenuTreeselect();
});
</script>
