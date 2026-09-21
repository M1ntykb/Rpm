<template>
  <RpmProjectApplyWorkspace :kind="kind" />
</template>

<script setup lang="ts">
import RpmProjectApplyWorkspace from '@/views/rpm/project/components/RpmProjectApplyWorkspace.vue';

defineProps<{
  kind: 'OPEN_TOPIC' | 'COOP_RD';
}>();
</script>
