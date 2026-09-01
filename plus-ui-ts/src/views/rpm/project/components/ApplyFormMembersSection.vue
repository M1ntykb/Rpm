<template>
  <div>
    <el-divider content-position="left">{{ t('projectApply.form.members.divider') }}</el-divider>
    <div v-if="!disabled" class="mb10">
      <el-button type="primary" plain icon="Plus" @click="handleAddMember">{{ t('projectApply.form.members.addButton') }}</el-button>
    </div>
    <div v-if="isMobile" class="member-mobile-list">
      <div v-for="(row, index) in memberList" :key="index" class="member-mobile-card">
        <template v-if="!disabled">
          <el-form label-position="top" @submit.prevent>
            <el-form-item :label="t('projectApply.form.members.columns.name')">
              <el-input v-model="row.name" :placeholder="t('projectApply.form.members.placeholders.name')" />
            </el-form-item>
            <el-form-item :label="t('projectApply.form.members.columns.dept')">
              <el-tree-select
                v-model="row.deptId"
                :data="deptTree"
                :props="{ value: 'id', label: 'label', children: 'children' } as any"
                value-key="id"
                check-strictly
                filterable
                clearable
                :placeholder="t('projectApply.form.members.placeholders.dept')"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item :label="t('projectApply.form.members.columns.gender')">
              <el-select v-model="row.gender" :placeholder="t('projectApply.form.members.placeholders.gender')" style="width: 100%">
                <el-option :label="t('projectApply.form.members.gender.male')" :value="GENDER_MALE_VALUE" />
                <el-option :label="t('projectApply.form.members.gender.female')" :value="GENDER_FEMALE_VALUE" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('projectApply.form.members.columns.age')">
              <el-input-number v-model="row.age" :min="0" :max="99" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item :label="t('projectApply.form.members.columns.education')">
              <el-select
                v-model="row.education"
                filterable
                allow-create
                default-first-option
                :placeholder="t('projectApply.form.members.placeholders.education')"
                style="width: 100%"
              >
                <el-option v-for="opt in memberEducationOptions" :key="opt" :label="opt" :value="opt" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('projectApply.form.members.columns.major')">
              <el-input v-model="row.major" :placeholder="t('projectApply.form.members.placeholders.major')" />
            </el-form-item>
            <el-form-item :label="t('projectApply.form.members.columns.title')">
              <el-input v-model="row.title" :placeholder="t('projectApply.form.members.placeholders.title')" />
            </el-form-item>
            <el-form-item :label="t('projectApply.form.members.columns.position')">
              <el-input v-model="row.position" :placeholder="t('projectApply.form.members.placeholders.position')" />
            </el-form-item>
            <el-form-item :label="t('projectApply.form.members.columns.projectRole')">
              <el-input v-model="row.projectRole" :placeholder="t('projectApply.form.members.placeholders.projectRole')" />
            </el-form-item>
            <el-button link type="danger" icon="Delete" @click="handleRemoveMember(index)">{{ t('projectApply.actions.delete') }}</el-button>
          </el-form>
        </template>
        <MobileDataCard
          v-else
          :title="row.name"
          :fields="[
            { label: t('projectApply.form.members.columns.dept'), value: memberDeptLabel(row) },
            { label: t('projectApply.form.members.columns.gender'), value: row.gender },
            { label: t('projectApply.form.members.columns.age'), value: row.age },
            { label: t('projectApply.form.members.columns.education'), value: row.education },
            { label: t('projectApply.form.members.columns.projectRole'), value: row.projectRole }
          ]"
        />
      </div>
      <el-empty v-if="!memberList?.length" :description="t('common.empty')" />
    </div>
    <el-table v-else-if="!disabled" :data="memberList" border size="small" max-height="280">
      <el-table-column :label="t('projectApply.form.members.columns.name')" min-width="120">
        <template #default="scope">
          <el-input v-model="scope.row.name" :placeholder="t('projectApply.form.members.placeholders.name')" />
        </template>
      </el-table-column>
      <el-table-column :label="t('projectApply.form.members.columns.dept')" min-width="180">
        <template #default="scope">
          <el-tree-select
            v-model="scope.row.deptId"
            :data="deptTree"
            :props="{ value: 'id', label: 'label', children: 'children' } as any"
            value-key="id"
            check-strictly
            filterable
            clearable
            :placeholder="t('projectApply.form.members.placeholders.dept')"
            style="width: 100%"
          />
        </template>
      </el-table-column>
      <el-table-column :label="t('projectApply.form.members.columns.gender')" width="90">
        <template #default="scope">
          <el-select v-model="scope.row.gender" :placeholder="t('projectApply.form.members.placeholders.gender')">
            <el-option :label="t('projectApply.form.members.gender.male')" :value="GENDER_MALE_VALUE" />
            <el-option :label="t('projectApply.form.members.gender.female')" :value="GENDER_FEMALE_VALUE" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column :label="t('projectApply.form.members.columns.age')" width="90">
        <template #default="scope">
          <el-input-number v-model="scope.row.age" :min="0" :max="99" controls-position="right" />
        </template>
      </el-table-column>
      <el-table-column :label="t('projectApply.form.members.columns.education')" min-width="140">
        <template #default="scope">
          <el-select
            v-model="scope.row.education"
            filterable
            allow-create
            default-first-option
            :placeholder="t('projectApply.form.members.placeholders.education')"
            style="width: 100%"
          >
            <el-option v-for="opt in memberEducationOptions" :key="opt" :label="opt" :value="opt" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column :label="t('projectApply.form.members.columns.major')" min-width="150">
        <template #default="scope">
          <el-input v-model="scope.row.major" :placeholder="t('projectApply.form.members.placeholders.major')" />
        </template>
      </el-table-column>
      <el-table-column :label="t('projectApply.form.members.columns.title')" min-width="120">
        <template #default="scope">
          <el-input v-model="scope.row.title" :placeholder="t('projectApply.form.members.placeholders.title')" />
        </template>
      </el-table-column>
      <el-table-column :label="t('projectApply.form.members.columns.position')" min-width="120">
        <template #default="scope">
          <el-input v-model="scope.row.position" :placeholder="t('projectApply.form.members.placeholders.position')" />
        </template>
      </el-table-column>
      <el-table-column :label="t('projectApply.form.members.columns.projectRole')" min-width="180">
        <template #default="scope">
          <el-input v-model="scope.row.projectRole" :placeholder="t('projectApply.form.members.placeholders.projectRole')" />
        </template>
      </el-table-column>
      <el-table-column :label="t('projectApply.form.members.columns.actions')" width="90" fixed="right">
        <template #default="scope">
          <el-button link type="danger" icon="Delete" @click="handleRemoveMember(scope.$index)">{{ t('projectApply.actions.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-table v-else :data="memberList" border size="small" max-height="280">
      <el-table-column prop="name" :label="t('projectApply.form.members.columns.name')" min-width="88" />
      <el-table-column :label="t('projectApply.form.members.columns.dept')" min-width="120">
        <template #default="scope">{{ memberDeptLabel(scope.row) }}</template>
      </el-table-column>
      <el-table-column prop="gender" :label="t('projectApply.form.members.columns.gender')" width="72" />
      <el-table-column prop="age" :label="t('projectApply.form.members.columns.age')" width="72" />
      <el-table-column prop="education" :label="t('projectApply.form.members.columns.education')" min-width="88" />
      <el-table-column prop="major" :label="t('projectApply.form.members.columns.major')" min-width="100" />
      <el-table-column prop="title" :label="t('projectApply.form.members.columns.title')" min-width="88" />
      <el-table-column prop="position" :label="t('projectApply.form.members.columns.position')" min-width="88" />
      <el-table-column prop="projectRole" :label="t('projectApply.form.members.columns.projectRole')" min-width="100" />
    </el-table>
  </div>
</template>

<script setup lang="ts">
import type { ProjectMemberRow } from '@/api/rpm/project/types';
import type { DeptTreeVO } from '@/api/system/dept/types';
import { deptTreeSelect } from '@/api/system/user';
import { useI18n } from 'vue-i18n';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const GENDER_MALE_VALUE = '\u7537';
const GENDER_FEMALE_VALUE = '\u5973';

const props = withDefaults(
  defineProps<{
    disabled?: boolean;
    deptOptions?: DeptTreeVO[];
    defaultDeptId?: string | number;
  }>(),
  { disabled: false, deptOptions: () => [] }
);

const memberList = defineModel<ProjectMemberRow[]>('memberList', { default: () => [] });

const disabled = computed(() => props.disabled);
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const { t } = useI18n();

const loadedDeptTree = ref<DeptTreeVO[]>([]);
const deptTree = computed(() => (props.deptOptions && props.deptOptions.length ? props.deptOptions : loadedDeptTree.value));

const memberEducationOptions = computed(() => [
  t('projectApply.form.members.educationOptions.associate'),
  t('projectApply.form.members.educationOptions.bachelor'),
  t('projectApply.form.members.educationOptions.master'),
  t('projectApply.form.members.educationOptions.doctor')
]);

const findDeptLabel = (nodes: DeptTreeVO[] | undefined, id: string | number | undefined): string => {
  if (id === undefined || id === null || id === '' || !nodes?.length) {
    return '';
  }
  const want = String(id);
  for (const node of nodes) {
    if (String(node.id) === want) {
      return node.label || '';
    }
    const child = findDeptLabel(node.children, id);
    if (child) {
      return child;
    }
  }
  return '';
};

const memberDeptLabel = (row: ProjectMemberRow) => {
  if (row.deptName) {
    return row.deptName;
  }
  return findDeptLabel(deptTree.value, row.deptId);
};

onMounted(async () => {
  if (props.deptOptions && props.deptOptions.length) {
    return;
  }
  const res = await deptTreeSelect();
  loadedDeptTree.value = res.data || [];
});

const handleAddMember = () => {
  if (!memberList.value) {
    memberList.value = [];
  }
  memberList.value.push({
    name: '',
    gender: GENDER_MALE_VALUE,
    deptId: props.defaultDeptId,
    education: '',
    major: '',
    title: '',
    position: '',
    projectRole: ''
  });
};

const handleRemoveMember = (index: number) => {
  memberList.value?.splice(index, 1);
};
</script>

<style scoped lang="scss">
.member-mobile-card {
  background: var(--bg-card, #fff);
  border: 1px solid var(--border-light, #e2e8f0);
  border-radius: 12px;
  padding: 12px 14px;
  margin-bottom: 10px;

  :deep(.el-form-item) {
    margin-bottom: 10px;
  }
}
</style>
