<template>
  <inner-link
    v-for="(item, index) in tagsViewStore.iframeViews"
    v-show="route.path === item.path"
    :key="item.path"
    :iframe-id="'iframe' + index"
    :src="iframeUrl(item.meta ? item.meta.link : '', item.query)"
  ></inner-link>
</template>

<script setup lang="ts">
import InnerLink from '../InnerLink/index.vue';

import { useTagsViewStore } from '@/store/modules/tagsView';
import { appendTrustedIframeQuery } from '@/utils/securityUrl';

const route = useRoute();
const tagsViewStore = useTagsViewStore();

function iframeUrl(url: string | undefined, query: Record<string, unknown> | undefined) {
  return appendTrustedIframeQuery(url, query);
}
</script>
