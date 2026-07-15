<template>
  <span>{{ display }}</span>
</template>

<script setup lang="ts">
const props = withDefaults(
  defineProps<{
    endVal: number;
    startVal?: number;
    duration?: number;
    decimals?: number;
    separator?: string;
  }>(),
  {
    startVal: 0,
    duration: 1500,
    decimals: 0,
    separator: ','
  }
);

const current = ref(props.startVal);
let rafId = 0;

const format = (n: number) => {
  const fixed = n.toFixed(props.decimals);
  const parts = fixed.split('.');
  parts[0] = parts[0].replace(/\B(?=(\d{3})+(?!\d))/g, props.separator);
  return parts.join('.');
};

const display = computed(() => format(current.value));

const animate = () => {
  cancelAnimationFrame(rafId);
  const start = performance.now();
  const from = props.startVal;
  const to = Number(props.endVal) || 0;
  const run = (now: number) => {
    const progress = Math.min((now - start) / props.duration, 1);
    const eased = 1 - Math.pow(1 - progress, 3);
    current.value = from + (to - from) * eased;
    if (progress < 1) {
      rafId = requestAnimationFrame(run);
    } else {
      current.value = to;
    }
  };
  rafId = requestAnimationFrame(run);
};

watch(
  () => props.endVal,
  () => animate(),
  { immediate: true }
);

onBeforeUnmount(() => cancelAnimationFrame(rafId));
</script>
