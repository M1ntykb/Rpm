<template>
  <div class="dict-tag">
    <template v-for="(item, index) in options">
      <template v-if="isValueMatch(item.value)">
        <span
          v-if="(!item.elTagType || item.elTagType === 'default') && (item.elTagClass === '' || item.elTagClass == null)"
          :key="item.value"
          :index="index"
          :class="item.elTagClass"
          class="dict-tag__plain"
        >
          <span v-if="showDot" class="dict-tag__dot is-default"></span>
          {{ displayLabel(item) + ' ' }}
        </span>
        <el-tag
          v-else
          :key="item.value + ''"
          :disable-transitions="true"
          :index="index"
          class="dict-tag__pill"
          :type="
            item.elTagType === 'primary' ||
            item.elTagType === 'success' ||
            item.elTagType === 'info' ||
            item.elTagType === 'warning' ||
            item.elTagType === 'danger'
              ? item.elTagType
              : 'primary'
          "
          :class="item.elTagClass"
          round
        >
          <span v-if="showDot" class="dict-tag__dot" :class="`is-${item.elTagType || 'primary'}`"></span>
          {{ displayLabel(item) + ' ' }}
        </el-tag>
      </template>
    </template>
    <template v-if="unmatch && showValue">
      {{ unmatchArray }}
    </template>
  </div>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';

interface Props {
  options: Array<DictDataOption>;
  value: number | string | Array<number | string>;
  showValue?: boolean;
  separator?: string;
  showDot?: boolean;
}
const props = withDefaults(defineProps<Props>(), {
  showValue: true,
  separator: ',',
  showDot: true
});

const { t, te, locale } = useI18n();

/** Translate dict_label via dictLabel.<中文标签> when English locale has a mapping */
const displayLabel = (item: DictDataOption): string => {
  void locale.value;
  const label = item?.label ?? '';
  if (!label) return '';
  const key = `dictLabel.${label}`;
  if (te(key)) {
    return String(t(key));
  }
  return label;
};

const values = computed(() => {
  if (props.value === '' || props.value === null || typeof props.value === 'undefined') return [];
  if (typeof props.value === 'number' || typeof props.value === 'boolean') return [props.value];
  return Array.isArray(props.value) ? props.value.map((item) => '' + item) : String(props.value).split(props.separator);
});

const unmatch = computed(() => {
  if (props.options?.length == 0 || props.value === '' || props.value === null || typeof props.value === 'undefined') return false;
  let unmatch = false;
  values.value.forEach((item) => {
    if (!props.options.some((v) => v.value == item)) {
      unmatch = true;
    }
  });
  return unmatch;
});

const unmatchArray = computed(() => {
  const itemUnmatchArray: Array<string | number> = [];
  if (props.value !== '' && props.value !== null && typeof props.value !== 'undefined') {
    values.value.forEach((item) => {
      if (!props.options.some((v) => v.value === item)) {
        itemUnmatchArray.push(item);
      }
    });
  }
  return handleArray(itemUnmatchArray);
});

const handleArray = (array: Array<string | number>) => {
  if (array.length === 0) return '';
  return array.reduce((pre, cur) => {
    return pre + ' ' + cur;
  });
};

const isValueMatch = (itemValue: any) => {
  return values.value.some((val) => val == itemValue);
};
</script>

<style lang="scss" scoped>
.dict-tag {
  display: inline-flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.dict-tag__pill {
  border-radius: 999px !important;
}

.dict-tag__dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  margin-right: 4px;
  vertical-align: middle;
  background: currentColor;

  &.is-success {
    background: var(--semantic-success, #10b981);
  }
  &.is-warning {
    background: var(--semantic-warning, #f59e0b);
  }
  &.is-danger {
    background: var(--semantic-danger, #ef4444);
  }
  &.is-info {
    background: var(--semantic-info, #6366f1);
  }
  &.is-primary,
  &.is-default {
    background: var(--brand-primary, #4361ee);
  }
}

.dict-tag__plain {
  display: inline-flex;
  align-items: center;
}
</style>
