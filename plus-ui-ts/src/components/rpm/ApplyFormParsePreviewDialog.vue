<template>
  <el-dialog v-model="visible" :title="t('projectApply.parse.previewTitle')" width="860px" append-to-body destroy-on-close @closed="emit('closed')">
    <div v-if="result" class="parse-preview text-sm">
      <el-descriptions :column="2" border size="small" class="mb-3">
        <el-descriptions-item :label="t('projectApply.parse.template')">{{ result.templateName }}</el-descriptions-item>
        <el-descriptions-item :label="t('projectApply.parse.file')">{{ result.originalFileName }}</el-descriptions-item>
      </el-descriptions>

      <el-alert v-if="showOcrMemberHint" type="warning" :closable="false" class="!mb-2" show-icon :title="t('projectApply.parse.ocrMemberHint')" />

      <el-alert
        v-for="(note, idx) in result.parseNotes"
        :key="'note-' + idx"
        :type="parseNoteAlertType(note)"
        :closable="false"
        class="!mb-2"
        show-icon
      >
        <template #title>{{ note }}</template>
      </el-alert>

      <div class="flex flex-wrap gap-2 mb-3">
        <el-button size="small" @click="selectAll">{{ t('projectApply.parse.selectAll') }}</el-button>
        <el-button size="small" @click="selectNone">{{ t('projectApply.parse.selectNone') }}</el-button>
        <el-button v-if="pdfLike" size="small" type="warning" plain @click="selectPdfRecommended">
          {{ t('projectApply.parse.pdfRecommended') }}
        </el-button>
        <el-button v-if="result?.ossId" size="small" type="info" plain icon="View" @click="openOriginal">
          {{ t('projectApply.parse.viewOriginal') }}
        </el-button>
      </div>

      <template v-for="group in parseFieldGroups" :key="group.key">
        <div v-if="group.fields.some((f) => availableFields.includes(f))" class="mb-3">
          <div class="flex items-center justify-between mb-1">
            <span class="font-medium text-gray-700">{{ t(group.titleKey) }}</span>
            <el-button link type="primary" size="small" @click="toggleGroup(group.fields, true)">{{
              t('projectApply.parse.groupSelectAll')
            }}</el-button>
          </div>
          <el-checkbox-group v-model="selectedFields" class="flex flex-col gap-1 pl-1">
            <el-checkbox v-for="key in group.fields.filter((f) => availableFields.includes(f))" :key="key" :value="key">
              <span>{{ parseFieldLabel(key) }}</span>
              <el-tag v-if="isReviewField(key)" type="warning" size="small" effect="plain" class="ml-1">{{
                t('projectApply.parse.reviewTag')
              }}</el-tag>
            </el-checkbox>
          </el-checkbox-group>
        </div>
      </template>

      <div v-if="bodyPreview.length" class="mt-2">
        <div class="font-medium text-gray-700 mb-1">{{ t('projectApply.parse.bodyPreview') }}（{{ bodyPreview.length }}/8）</div>
        <el-table :data="bodyPreview" border size="small" max-height="200">
          <el-table-column prop="label" :label="t('projectApply.parse.bodyPreviewSection')" min-width="140" show-overflow-tooltip />
          <el-table-column prop="length" :label="t('projectApply.parse.bodyPreviewLength')" width="72" align="center" />
          <el-table-column prop="snippet" :label="t('projectApply.parse.bodyPreviewSnippet')" min-width="280" show-overflow-tooltip />
        </el-table>
      </div>

      <div v-if="memberPreview.length" class="mt-2">
        <div class="font-medium text-gray-700 mb-1">{{ t('projectApply.parse.memberPreview') }}（{{ memberPreview.length }}）</div>
        <el-table :data="memberPreview" border size="small" max-height="220">
          <el-table-column prop="name" :label="t('projectApply.form.members.columns.name')" min-width="88" />
          <el-table-column prop="deptName" :label="t('projectApply.form.members.columns.dept')" min-width="120" />
          <el-table-column prop="gender" :label="t('projectApply.form.members.columns.gender')" width="72" />
          <el-table-column prop="age" :label="t('projectApply.form.members.columns.age')" width="72" align="center" />
          <el-table-column prop="education" :label="t('projectApply.form.members.columns.education')" min-width="88" />
          <el-table-column prop="major" :label="t('projectApply.form.members.columns.major')" min-width="100" show-overflow-tooltip />
          <el-table-column prop="title" :label="t('projectApply.form.members.columns.title')" min-width="88" />
          <el-table-column prop="position" :label="t('projectApply.form.members.columns.position')" min-width="88" />
          <el-table-column prop="projectRole" :label="t('projectApply.form.members.columns.projectRole')" min-width="100" show-overflow-tooltip />
        </el-table>
      </div>

      <el-checkbox v-model="overwrite" class="mt-3">{{ t('projectApply.parse.overwrite') }}</el-checkbox>
    </div>
    <template #footer>
      <el-button type="primary" :disabled="!selectedFields.length" @click="emitApply">{{ t('projectApply.parse.apply') }}</el-button>
      <el-button @click="visible = false">{{ t('projectApply.dialog.cancel') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import type { ApplyFormParseVO } from '@/api/rpm/project/applyForm';
import {
  PARSE_BODY_FIELDS,
  PARSE_FIELD_LABEL_KEYS,
  buildPdfDefaultSelection,
  isPdfParseResult,
  needsOcrMemberHint,
  parseFieldGroups,
  parseNoteAlertType
} from '@/utils/rpm/rpmApplyFormParse';
import { computed, ref, watch } from 'vue';
import { useI18n } from 'vue-i18n';
import { openFilePreview } from '@/utils/filePreview';

const props = defineProps<{
  modelValue: boolean;
  result: ApplyFormParseVO | null;
  availableFields: string[];
  initialSelectedFields?: string[];
}>();

const emit = defineEmits<{
  'update:modelValue': [value: boolean];
  apply: [payload: { selectedFields: string[]; overwrite: boolean; result: ApplyFormParseVO }];
  closed: [];
}>();

const { t } = useI18n();

/** 正文摘要截断长度（与表格列宽匹配，超出显示省略号） */
const SNIPPET_MAX = 120;

const visible = computed({
  get: () => props.modelValue,
  set: (v: boolean) => emit('update:modelValue', v)
});

const selectedFields = ref<string[]>([]);
const overwrite = ref(false);

watch(
  () => [props.modelValue, props.result, props.availableFields, props.initialSelectedFields] as const,
  ([open]) => {
    if (open && props.result) {
      selectedFields.value = props.initialSelectedFields?.length
        ? [...props.initialSelectedFields]
        : isPdfParseResult(props.result)
          ? buildPdfDefaultSelection(props.availableFields, props.result)
          : [...props.availableFields];
      overwrite.value = false;
    }
  },
  { immediate: true }
);

const pdfLike = computed(() => (props.result ? isPdfParseResult(props.result) : false));
const showOcrMemberHint = computed(() => (props.result ? needsOcrMemberHint(props.result) : false));

/** 需人工复核字段（后端 sanitize 标记，5.5 高亮） */
const reviewFieldSet = computed(() => new Set(props.result?.reviewFields ?? []));
const isReviewField = (key: string) => reviewFieldSet.value.has(key);

/** OCR 结果 ↔ 原文档对照：新窗口预览原始申报附件 */
const openOriginal = () => {
  if (props.result?.ossId) {
    openFilePreview(props.result.ossId);
  }
};

const memberPreview = computed(() => props.result?.memberList ?? []);

const bodyPreview = computed(() => {
  const r = props.result;
  if (!r) return [];
  return PARSE_BODY_FIELDS.filter((key) => {
    const v = (r as Record<string, unknown>)[key];
    return typeof v === 'string' && v.trim().length > 0;
  }).map((key) => {
    const text = String((r as Record<string, unknown>)[key]).trim();
    const labelKey = PARSE_FIELD_LABEL_KEYS[key];
    return {
      key,
      label: labelKey ? t(labelKey) : key,
      length: text.length,
      snippet: text.length > SNIPPET_MAX ? `${text.slice(0, SNIPPET_MAX)}…` : text
    };
  });
});

const parseFieldLabel = (key: string) => {
  const labelKey = PARSE_FIELD_LABEL_KEYS[key];
  if (key === 'memberList') {
    const n = props.result?.memberList?.length ?? 0;
    return `${t(labelKey)}（${n}${t('projectApply.parse.memberCountSuffix')}）`;
  }
  if (key === 'budgetLines') {
    const n = props.result?.budgetLines?.filter((row) => Number(row.amountWan) > 0).length ?? 0;
    return `${t(labelKey)}（${n}${t('projectApply.parse.charCountSuffix')}）`;
  }
  return labelKey ? t(labelKey) : key;
};

const selectAll = () => {
  selectedFields.value = [...props.availableFields];
};

const selectNone = () => {
  selectedFields.value = [];
};

const selectPdfRecommended = () => {
  if (!props.result) return;
  selectedFields.value = buildPdfDefaultSelection(props.availableFields, props.result);
};

const toggleGroup = (fields: readonly string[], on: boolean) => {
  const set = new Set(selectedFields.value);
  for (const f of fields) {
    if (!props.availableFields.includes(f)) continue;
    if (on) set.add(f);
    else set.delete(f);
  }
  selectedFields.value = [...set];
};

const emitApply = () => {
  if (!props.result) return;
  emit('apply', {
    selectedFields: [...selectedFields.value],
    overwrite: overwrite.value,
    result: props.result
  });
  visible.value = false;
};
</script>
