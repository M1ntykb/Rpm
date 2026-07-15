<template>
  <div class="hamburger-wrap" @click="toggleClick">
    <div class="hamburger" :class="{ 'is-active': isActive }" aria-hidden="true">
      <span class="hamburger__line"></span>
      <span class="hamburger__line"></span>
      <span class="hamburger__line"></span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { propTypes } from '@/utils/propTypes';

defineProps({
  isActive: propTypes.bool.def(false)
});

const emit = defineEmits(['toggleClick']);
const toggleClick = () => {
  emit('toggleClick');
};
</script>

<style scoped lang="scss">
.hamburger-wrap {
  min-width: 44px;
  min-height: 44px;
  padding: 0 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  height: 100%;
}

.hamburger {
  width: 20px;
  height: 16px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  position: relative;

  &__line {
    display: block;
    width: 100%;
    height: 2px;
    border-radius: 2px;
    background: currentColor;
    color: inherit;
    transition:
      transform 0.28s cubic-bezier(0.4, 0, 0.2, 1),
      opacity 0.2s ease,
      width 0.2s ease;
    transform-origin: center;
  }

  &.is-active {
    .hamburger__line:nth-child(1) {
      transform: translateY(7px) rotate(45deg);
    }
    .hamburger__line:nth-child(2) {
      opacity: 0;
      width: 0;
    }
    .hamburger__line:nth-child(3) {
      transform: translateY(-7px) rotate(-45deg);
    }
  }
}
</style>
