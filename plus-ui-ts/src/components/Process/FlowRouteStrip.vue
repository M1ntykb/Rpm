<template>
  <div v-loading="loading" class="route-wrap">
    <el-empty v-if="!loading && loadError" :description="loadError" />
    <template v-else-if="route">
      <p v-if="route.skipDeptLeader" class="route-skip-hint">{{ t('flowRoute.skipLeaderHint') }}</p>
      <p class="route-back-hint">{{ t('flowRoute.backHint') }}</p>
      <ol class="route-strip" :aria-label="t('flowRoute.title')">
        <li v-for="(node, idx) in route.nodes" :key="node.nodeCode + idx" :class="['route-node', `is-${node.state}`]">
          <div class="route-dot" />
          <div class="route-card">
            <div class="route-name">{{ node.nodeName }}</div>
            <div class="route-state">{{ stateLabel(node.state) }}</div>
            <div class="route-people">{{ (node.assigneeNames || []).join('、') || '—' }}</div>
          </div>
          <div v-if="idx < route.nodes.length - 1" class="route-arrow" aria-hidden="true" />
        </li>
      </ol>
    </template>
  </div>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { queryInstanceRoute } from '@/api/workflow/instance';
import type { FlowInstanceRouteVO } from '@/api/workflow/instance/types';

const props = defineProps<{ instanceId: string | number }>();
const { t } = useI18n();
const loading = ref(false);
const loadError = ref('');
const route = ref<FlowInstanceRouteVO | null>(null);

const stateLabel = (state: string) => {
  const map: Record<string, string> = {
    start: t('flowRoute.state.start'),
    end: t('flowRoute.state.end'),
    done: t('flowRoute.state.done'),
    current: t('flowRoute.state.current'),
    skipped: t('flowRoute.state.skipped'),
    upcoming: t('flowRoute.state.upcoming')
  };
  return map[state] || state;
};

const load = async () => {
  if (props.instanceId == null || props.instanceId === '') {
    return;
  }
  loading.value = true;
  loadError.value = '';
  try {
    const res = await queryInstanceRoute(props.instanceId);
    route.value = res.data;
  } catch {
    loadError.value = t('flowRoute.loadFail');
  } finally {
    loading.value = false;
  }
};

watch(() => props.instanceId, load, { immediate: true });
</script>

<style scoped lang="scss">
.route-skip-hint,
.route-back-hint {
  margin: 0 0 8px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}
.route-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  list-style: none;
  padding: 0;
  margin: 0;
}
.route-node {
  display: flex;
  align-items: stretch;
  min-width: 140px;
  flex: 1;
}
.route-dot {
  width: 10px;
  height: 10px;
  margin-top: 18px;
  border-radius: 50%;
  background: var(--el-border-color);
  flex-shrink: 0;
}
.route-card {
  flex: 1;
  margin-left: 8px;
  padding: 10px 12px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  background: var(--el-bg-color);
}
.route-name {
  font-weight: 600;
  font-size: 13px;
}
.route-state {
  margin-top: 4px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.route-people {
  margin-top: 6px;
  font-size: 13px;
  line-height: 1.4;
}
.route-arrow {
  width: 16px;
  align-self: center;
  border-top: 2px solid var(--el-border-color);
}
.is-current .route-dot,
.is-current .route-card {
  border-color: var(--el-color-primary);
}
.is-current .route-dot {
  background: var(--el-color-primary);
}
.is-done .route-dot {
  background: var(--el-color-success);
}
.is-skipped .route-card {
  opacity: 0.72;
  border-style: dashed;
}
.is-skipped .route-dot {
  background: var(--el-color-info);
}
</style>
