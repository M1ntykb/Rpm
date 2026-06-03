<template>
  <div>
    <el-divider content-position="left">{{ t('projectApply.form.members.divider') }}</el-divider>
    <div v-if="!disabled" class="mb10">
      <el-button type="primary" plain icon="Plus" @click="handleAddMember">{{ t('projectApply.form.members.addButton') }}</el-button>
    </div>
    <el-table v-if="!disabled" :data="memberList" border size="small" max-height="280">
      <el-table-column :label="t('projectApply.form.members.columns.name')" min-width="120">
        <template #default="scope">
          <el-input v-model="scope.row.name" :placeholder="t('projectApply.form.members.placeholders.name')" />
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
          <el-button link type="danger" icon="Delete" @click="handleRemoveMember(scope.$index)">{{
            t('projectApply.actions.delete')
          }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-table v-else :data="memberList" border size="small" max-height="280">
      <el-table-column prop="name" :label="t('projectApply.form.members.columns.name')" min-width="88" />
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
import { useI18n } from 'vue-i18n';

const GENDER_MALE_VALUE = '\u7537';
const GENDER_FEMALE_VALUE = '\u5973';

const props = withDefaults(
  defineProps<{
    disabled?: boolean;
  }>(),
  { disabled: false }
);

const memberList = defineModel<ProjectMemberRow[]>('memberList', { default: () => [] });

const disabled = computed(() => props.disabled);

const { t } = useI18n();

const memberEducationOptions = computed(() => [
  t('projectApply.form.members.educationOptions.highSchool'),
  t('projectApply.form.members.educationOptions.vocational'),
  t('projectApply.form.members.educationOptions.associate'),
  t('projectApply.form.members.educationOptions.bachelor'),
  t('projectApply.form.members.educationOptions.master'),
  t('projectApply.form.members.educationOptions.doctor'),
  t('projectApply.form.members.educationOptions.other')
]);

const handleAddMember = () => {
  if (!memberList.value) {
    memberList.value = [];
  }
  memberList.value.push({
    name: '',
    gender: GENDER_MALE_VALUE,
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
