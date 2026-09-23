<template>
  <el-dialog v-model="visible" :title="dialogTitle" :width="isMobile ? '96%' : '920px'" destroy-on-close append-to-body @closed="reset">
    <div v-loading="loading">
      <el-empty v-if="!loading && loadError" :description="loadError" />
      <template v-else-if="route">
        <div class="route-meta">
          <div class="route-title">{{ route.businessTitle || route.flowName || '-' }}</div>
          <div class="route-sub">
            <span>{{ route.businessCode || '-' }}</span>
            <span>·</span>
            <span>{{ route.categoryName || route.flowName || '-' }}</span>
          </div>
        </div>
        <flow-route-strip :instance-id="instanceId!" />
        <el-collapse class="mt-4">
          <el-collapse-item :title="t('flowRoute.engineChart')" name="engine">
            <flow-chart v-if="instanceId" :ins-id="instanceId" />
          </el-collapse-item>
        </el-collapse>
      </template>
    </div>
  </el-dialog>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { queryInstanceRoute } from '@/api/workflow/instance';
import type { FlowInstanceRouteVO } from '@/api/workflow/instance/types';
import FlowChart from '@/components/Process/flowChart.vue';
import FlowRouteStrip from '@/components/Process/FlowRouteStrip.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { t } = useI18n();
const { isMobile } = useMobileListView();
const visible = ref(false);
const loading = ref(false);
const loadError = ref('');
const instanceId = ref<string | number | null>(null);
const route = ref<FlowInstanceRouteVO | null>(null);

const dialogTitle = computed(() => route.value?.businessTitle || t('flowRoute.title'));

const open = async (id: string | number) => {
  instanceId.value = id;
  visible.value = true;
  loading.value = true;
  loadError.value = '';
  route.value = null;
  try {
    const res = await queryInstanceRoute(id);
    route.value = res.data;
  } catch {
    loadError.value = t('flowRoute.loadFail');
  } finally {
    loading.value = false;
  }
};

const reset = () => {
  route.value = null;
  instanceId.value = null;
  loadError.value = '';
};

defineExpose({ open });
</script>

<style scoped lang="scss">
.route-meta {
  margin-bottom: 16px;
}
.route-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}
.route-sub {
  margin-top: 6px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}
</style>
