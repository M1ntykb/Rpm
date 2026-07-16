<template>
  <el-form ref="basicInfoForm" :model="infoForm" :rules="rules" label-width="150px">
    <el-row>
      <el-col :span="12">
        <el-form-item :label="t('toolGen.tableName')" prop="tableName">
          <el-input v-model="infoForm.tableName" :placeholder="t('toolGen.warehouseNamePlaceholder')" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('toolGen.tableComment')" prop="tableComment">
          <el-input v-model="infoForm.tableComment" :placeholder="t('common.pleaseInput')" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('toolGen.className')" prop="className">
          <el-input v-model="infoForm.className" :placeholder="t('common.pleaseInput')" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item :label="t('toolGen.functionAuthor')" prop="functionAuthor">
          <el-input v-model="infoForm.functionAuthor" :placeholder="t('common.pleaseInput')" />
        </el-form-item>
      </el-col>
      <el-col :span="24">
        <el-form-item :label="t('toolGen.remark')" prop="remark">
          <el-input v-model="infoForm.remark" type="textarea" :rows="3"></el-input>
        </el-form-item>
      </el-col>
    </el-row>
  </el-form>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { propTypes } from '@/utils/propTypes';

const { t } = useI18n();
const prop = defineProps({
  info: propTypes.any.def({})
});

const infoForm = computed(() => prop.info);

// 表单校验
const rules = computed(() => ({
  tableName: [{ required: true, message: t('toolGen.tableNameRequired'), trigger: 'blur' }],
  tableComment: [{ required: true, message: t('toolGen.tableCommentRequired'), trigger: 'blur' }],
  className: [{ required: true, message: t('toolGen.classNameRequired'), trigger: 'blur' }],
  functionAuthor: [{ required: true, message: t('toolGen.functionAuthorRequired'), trigger: 'blur' }]
}));
</script>
