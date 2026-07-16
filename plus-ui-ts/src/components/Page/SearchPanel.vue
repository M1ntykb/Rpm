<template>
  <div class="search-panel" :class="{ 'is-collapsed': collapsed }">
    <el-form ref="formRef" :model="model" inline class="search-panel__form" @submit.prevent>
      <slot />
      <el-collapse-transition>
        <div v-show="!collapsible || !collapsed" class="search-panel__more">
          <slot name="more" />
        </div>
      </el-collapse-transition>
      <el-form-item class="search-panel__actions">
        <el-button type="primary" icon="Search" @click="emit('search')">{{ resolvedSearchText }}</el-button>
        <el-button icon="Refresh" @click="emit('reset')">{{ resolvedResetText }}</el-button>
        <el-button v-if="collapsible && $slots.more" text type="primary" @click="toggle">
          {{ collapsed ? resolvedExpandText : resolvedCollapseText }}
          <el-icon class="ml-1">
            <ArrowDown v-if="collapsed" />
            <ArrowUp v-else />
          </el-icon>
        </el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { ArrowDown, ArrowUp } from '@element-plus/icons-vue';
import { useI18n } from 'vue-i18n';

const props = withDefaults(
  defineProps<{
    model?: Record<string, any>;
    collapsible?: boolean;
    defaultCollapsed?: boolean;
    searchText?: string;
    resetText?: string;
    expandText?: string;
    collapseText?: string;
  }>(),
  {
    model: () => ({}),
    collapsible: true,
    defaultCollapsed: true
  }
);

const { t } = useI18n();
const resolvedSearchText = computed(() => props.searchText || t('common.search'));
const resolvedResetText = computed(() => props.resetText || t('common.reset'));
const resolvedExpandText = computed(() => props.expandText || t('common.expand'));
const resolvedCollapseText = computed(() => props.collapseText || t('common.collapse'));

const emit = defineEmits<{
  search: [];
  reset: [];
}>();

const formRef = ref<ElFormInstance>();
const collapsed = ref(props.defaultCollapsed);

const toggle = () => {
  collapsed.value = !collapsed.value;
};

defineExpose({
  formRef,
  resetFields: () => formRef.value?.resetFields()
});
</script>

<style lang="scss" scoped>
.search-panel {
  background: var(--bg-card, #fff);
  border: 1px solid var(--border-light, #e2e8f0);
  border-radius: var(--card-radius, 12px);
  padding: 16px 16px 4px;
  margin-bottom: 16px;
  transition:
    box-shadow var(--transition-base, 0.25s ease),
    border-color var(--transition-base, 0.25s ease);

  &:hover {
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  }

  &__more {
    display: inline;
  }

  &__actions {
    margin-bottom: 12px;
  }
}

.ml-1 {
  margin-left: 4px;
}

@media (max-width: 991px) {
  .search-panel {
    padding: 12px 12px 4px;

    &__form {
      :deep(.el-form-item) {
        display: block;
        margin-right: 0;
        width: 100%;
      }

      :deep(.el-input),
      :deep(.el-select),
      :deep(.el-date-editor) {
        width: 100%;
      }
    }

    &__actions {
      :deep(.el-form-item__content) {
        display: flex;
        flex-wrap: wrap;
        gap: 8px;
      }
    }
  }
}
</style>
