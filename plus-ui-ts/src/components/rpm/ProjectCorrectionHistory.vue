<template>
  <section v-loading="loading" class="correction-history">
    <el-alert v-if="error" :title="t('correction.loadFailed')" type="error" :closable="false">
      <el-button link type="primary" @click="reload">{{ t('correction.retry') }}</el-button>
    </el-alert>
    <el-collapse v-else-if="rounds.length" v-model="expanded">
      <el-collapse-item v-for="round in rounds" :key="round.correctionId" :name="String(round.correctionId)">
        <template #title>
          <span class="correction-history__title">
            {{ t('correction.round', { round: round.submitRound }) }} · {{ t(`correction.${round.applyStage}`) }}
            <el-tag :type="round.status === 'OPEN' ? 'warning' : round.status === 'CLOSED' ? 'success' : 'info'" size="small">
              {{ t(`correction.${round.status}`) }}
            </el-tag>
            <time>{{ round.createTime }}</time>
          </span>
        </template>
        <p v-if="round.opinion" class="correction-history__opinion">{{ round.opinion }}</p>
        <ol v-if="round.items.length" class="correction-history__items">
          <li v-for="(item, index) in round.items" :key="index">
            <div class="correction-history__scope">
              <strong>{{ t(`correction.${item.targetType}`) }} · {{ targetLabel(item.targetCode) }}</strong>
              <el-button v-if="canLocate && round.status === 'OPEN'" link type="primary" @click="emit('locate', item)">{{
                t('correction.locate')
              }}</el-button>
            </div>
            <p>{{ item.instruction }}</p>
          </li>
        </ol>
      </el-collapse-item>
    </el-collapse>
  </section>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue';
import { useI18n } from 'vue-i18n';
import { listProjectCorrections } from '@/api/rpm/project/correction';
import type { ProjectCorrectionItem, ProjectCorrectionRound } from '@/api/rpm/project/correction';
import { rpmProjectCorrectionZh, rpmProjectCorrectionEn } from '@/lang/rpmProjectCorrection';

const props = withDefaults(defineProps<{ projectId?: string | number; canLocate?: boolean }>(), { canLocate: true });
const emit = defineEmits<{ locate: [item: ProjectCorrectionItem] }>();
const { t, te } = useI18n({ messages: { zh_CN: { correction: rpmProjectCorrectionZh }, en_US: { correction: rpmProjectCorrectionEn } } });
const rounds = ref<ProjectCorrectionRound[]>([]);
const expanded = ref<string[]>([]);
const loading = ref(false);
const error = ref(false);
let requestVersion = 0;
const targetLabel = (code: string) => (te(`correction.${code}`) ? t(`correction.${code}`) : code);
const reload = async () => {
  const version = ++requestVersion;
  rounds.value = [];
  error.value = false;
  if (props.projectId == null || props.projectId === '') {
    loading.value = false;
    return;
  }
  loading.value = true;
  try {
    const response = await listProjectCorrections(props.projectId);
    if (version !== requestVersion) return;
    rounds.value = response.data ?? [];
    expanded.value = rounds.value.filter((round) => round.status === 'OPEN').map((round) => String(round.correctionId));
  } catch {
    if (version === requestVersion) error.value = true;
  } finally {
    if (version === requestVersion) loading.value = false;
  }
};
watch(() => props.projectId, reload, { immediate: true });
defineExpose({ reload });
</script>

<style scoped>
.correction-history:empty {
  display: none;
}
.correction-history__title {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
}
.correction-history__title time {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
.correction-history__opinion,
.correction-history__items p {
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  margin: 6px 0 12px;
}
.correction-history__scope {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
}
.correction-history__items {
  padding-left: 24px;
}
</style>
