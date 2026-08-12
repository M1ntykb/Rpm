<template>
  <div
    class="sidebar-logo-container"
    :class="{ collapse: collapse, 'is-dark': sideTheme === 'theme-dark', 'is-light': sideTheme === 'theme-light' }"
  >
    <transition :enter-active-class="proxy?.animate.logoAnimate.enter" mode="out-in">
      <router-link v-if="collapse" key="collapse" class="sidebar-logo-link" to="/">
        <img v-if="logo" :src="logo" class="sidebar-logo" alt="logo" />
        <h1 v-else class="sidebar-title">{{ title }}</h1>
      </router-link>
      <router-link v-else key="expand" class="sidebar-logo-link" to="/">
        <img v-if="logo" :src="logo" class="sidebar-logo" alt="logo" />
        <h1 class="sidebar-title">{{ title }}</h1>
      </router-link>
    </transition>
  </div>
</template>

<script setup lang="ts">
import logo from '@/assets/logo/logo.png';
import { useSettingsStore } from '@/store/modules/settings';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

defineProps({
  collapse: {
    type: Boolean,
    required: true
  }
});

const title = import.meta.env.VITE_APP_LOGO_TITLE;
const settingsStore = useSettingsStore();
const sideTheme = computed(() => settingsStore.sideTheme);
</script>

<style lang="scss" scoped>
.sidebar-logo-container {
  position: relative;
  width: 100%;
  height: var(--navbar-height, 56px);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex-shrink: 0;

  &.is-dark {
    background: var(--menuBg, #0f172a);
    border-bottom: 1px solid rgba(148, 163, 184, 0.12);

    .sidebar-title {
      color: var(--menuActiveText, #f8fafc);
    }
  }

  &.is-light {
    background: var(--menuLightLogoBg, var(--menuLightBg, #ffffff));
    border-bottom: 1px solid var(--menuLightBorder, rgba(5, 5, 5, 0.06));

    .sidebar-title {
      color: var(--menuLightActiveText, rgba(0, 0, 0, 0.85));
    }
  }

  .sidebar-logo-link {
    display: flex;
    align-items: center;
    justify-content: flex-start;
    height: 100%;
    width: 100%;
    padding: 0 12px;
    gap: 8px;
    text-decoration: none;
  }

  .sidebar-logo {
    width: 30px;
    height: 30px;
    flex-shrink: 0;
    border-radius: 8px;
    object-fit: contain;
    /* 相对文字略下移，与标题光学对齐 */
    margin-top: 3px;
  }

  .sidebar-title {
    display: inline-block;
    margin: 0;
    font-weight: 700;
    font-size: 12.5px;
    letter-spacing: 0.01em;
    line-height: 1.25;
    max-width: 160px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-family: var(--font-family, 'Inter', 'PingFang SC', 'Microsoft YaHei', sans-serif);
  }

  &.collapse {
    .sidebar-logo-link {
      padding: 0;
    }

    .sidebar-logo {
      margin: 0;
    }
  }
}
</style>
