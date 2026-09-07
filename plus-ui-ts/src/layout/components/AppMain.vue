<template>
  <section class="app-main">
    <router-view v-slot="{ Component, route }">
      <transition :enter-active-class="animate" mode="out-in">
        <keep-alive :include="tagsViewStore.cachedViews">
          <component :is="Component" v-if="!route.meta.link" :key="route.path" />
        </keep-alive>
      </transition>
    </router-view>
    <iframe-toggle />
  </section>
</template>

<script setup name="AppMain" lang="ts">
import { useSettingsStore } from '@/store/modules/settings';
import { useTagsViewStore } from '@/store/modules/tagsView';

import IframeToggle from './IframeToggle/index.vue';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();
const tagsViewStore = useTagsViewStore();

// 随机动画集合
const animate = ref<string>('');
const animationEnable = ref(useSettingsStore().animationEnable);
watch(
  () => useSettingsStore().animationEnable,
  (val: boolean) => {
    animationEnable.value = val;
    const list = proxy?.animate?.animateList;
    if (val && list?.length) {
      animate.value = list[Math.floor(Math.random() * list.length)] as string;
    } else {
      animate.value = (proxy?.animate?.defaultAnimate as string) || '';
    }
  },
  { immediate: true }
);

onMounted(() => {
  addIframe();
});

watchEffect(() => {
  addIframe();
});

function addIframe() {
  if (route.meta.link) {
    useTagsViewStore().addIframeView(route);
  }
}
</script>

<style lang="scss" scoped>
.app-main {
  /* navbar 56px */
  min-height: calc(100vh - var(--navbar-height, 56px));
  width: 100%;
  position: relative;
  overflow: hidden;
  background: var(--bg-page, #{$bg-page});
}

.fixed-header + .app-main {
  padding-top: var(--navbar-height, 56px);
}

.hasTagsView {
  .app-main {
    /* navbar + tags-view = 56 + 34 */
    min-height: calc(100vh - var(--navbar-height, 56px) - var(--tags-view-height, 34px));
  }

  .fixed-header + .app-main {
    padding-top: calc(var(--navbar-height, 56px) + var(--tags-view-height, 34px));
  }
}
</style>
<style lang="scss">
// fix css style bug in open el-dialog
.el-popup-parent--hidden {
  .fixed-header {
    padding-right: 6px;
  }
}

::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

::-webkit-scrollbar-track {
  background-color: var(--bg-elevated, #f1f1f1);
}

::-webkit-scrollbar-thumb {
  background-color: var(--border-medium, #c0c0c0);
  border-radius: 3px;
}
</style>
