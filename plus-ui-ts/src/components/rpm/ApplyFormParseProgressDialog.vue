<template>
  <el-dialog
    v-model="visible"
    :title="t('projectApply.parse.async.progressTitle')"
    width="520px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    @closed="emit('closed')"
  >
    <div class="parse-progress">
      <el-alert
        :type="alertType"
        :closable="false"
        show-icon
        class="!mb-3"
        :title="alertTitle"
      />

      <div class="mb-2 flex items-center justify-between text-sm">
        <span class="font-medium text-gray-700">{{ stageLabel }}</span>
        <span class="text-gray-500">{{ progress }}%</span>
      </div>
      <el-progress
        :percentage="progress"
        :status="progressStatus"
        :stroke-width="14"
        :indeterminate="progress < 5"
      />

      <div v-if="elapsedSeconds !== null" class="mt-2 text-xs text-gray-500">
        {{ t('projectApply.parse.async.elapsed') }} {{ elapsedSeconds }}{{ t('projectApply.parse.async.secondsSuffix') }}
      </div>

      <div v-if="failMsg" class="mt-2 text-sm text-red-600 break-all">
        {{ failMsg }}
      </div>
    </div>

    <template #footer>
      <el-button
        v-if="canCancel"
        :loading="canceling"
        @click="onCancel"
      >
        {{ t('projectApply.parse.async.cancel') }}
      </el-button>
      <el-button v-else @click="visible = false">
        {{ t('projectApply.dialog.cancel') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useI18n } from 'vue-i18n';
import type { ApplyFormParseTaskVO } from '@/api/rpm/project/applyFormParseTask';

const props = defineProps<{
  modelValue: boolean;
  task: ApplyFormParseTaskVO | null;
}>();

const emit = defineEmits<{
  'update:modelValue': [value: boolean];
  cancel: [];
  closed: [];
}>();

const { t } = useI18n();

const visible = computed({
  get: () => props.modelValue,
  set: (v: boolean) => emit('update:modelValue', v)
});

const canceling = ref(false);

watch(
  () => props.task?.status,
  (status) => {
    // 进入终态时取消按钮转为关闭按钮
    if (status && status !== 'PENDING' && status !== 'RUNNING') {
      canceling.value = false;
    }
  }
);

const canCancel = computed(() => {
  const s = props.task?.status;
  return s === 'PENDING' || s === 'RUNNING';
});

const stageLabel = computed(() => {
  const stage = props.task?.stage || props.task?.status || 'PENDING';
  const key = `projectApply.parse.async.stage.${stage}`;
  const tr = t(key);
  // 未匹配到翻译时回退原值
  return tr === key ? stage : tr;
});

const progress = computed(() => {
  const p = props.task?.progress;
  if (typeof p === 'number' && p >= 0) return Math.min(100, Math.max(0, p));
  return 0;
});

const elapsedSeconds = computed(() => {
  const ms = props.task?.elapsedMs;
  if (typeof ms === 'number' && ms > 0) return Math.round(ms / 1000);
  if (props.task?.startedTime) {
    const started = new Date(props.task.startedTime).getTime();
    if (!Number.isNaN(started)) return Math.max(0, Math.round((Date.now() - started) / 1000));
  }
  return null;
});

const failMsg = computed(() => props.task?.failMsg || '');

const progressStatus = computed<'success' | 'exception' | 'warning' | undefined>(() => {
  const s = props.task?.status;
  if (s === 'SUCCESS') return 'success';
  if (s === 'FAILED') return 'exception';
  if (s === 'CANCELED') return 'warning';
  return undefined;
});

const alertType = computed<'success' | 'warning' | 'error' | 'info'>(() => {
  const s = props.task?.status;
  if (s === 'SUCCESS') return 'success';
  if (s === 'FAILED') return 'error';
  if (s === 'CANCELED') return 'warning';
  return 'info';
});

const alertTitle = computed(() => {
  const s = props.task?.status;
  if (s === 'SUCCESS') return t('projectApply.parse.async.cacheHit');
  if (s === 'FAILED') return t('projectApply.parse.async.failed');
  if (s === 'CANCELED') return t('projectApply.parse.async.canceled');
  return t('projectApply.parse.async.progressHint');
});

const onCancel = async () => {
  if (canceling.value) return;
  canceling.value = true;
  emit('cancel');
};

defineExpose({ resetCanceling: () => (canceling.value = false) });
</script>
