<template>
  <component :is="type" v-bind="linkProps()">
    <slot />
  </component>
</template>

<script setup lang="ts">
import { isAbsoluteHttpUrl, resolveTrustedExternalUrl } from '@/utils/securityUrl';

const props = defineProps({
  to: {
    type: [String, Object],
    required: true
  }
});

const rawTarget = computed(() => (typeof props.to === 'string' ? props.to : ''));
const externalUrl = computed(() => resolveTrustedExternalUrl(rawTarget.value));
const isBlockedExternalUrl = computed(() => isAbsoluteHttpUrl(rawTarget.value) && !externalUrl.value);

const type = computed(() => {
  if (externalUrl.value) return 'a';
  if (isBlockedExternalUrl.value) return 'span';
  return 'router-link';
});

function linkProps() {
  if (externalUrl.value) {
    return {
      href: externalUrl.value,
      target: '_blank',
      rel: 'noopener noreferrer'
    };
  }
  if (isBlockedExternalUrl.value) {
    return {
      'aria-disabled': 'true'
    };
  }
  return {
    to: props.to
  };
}
</script>
