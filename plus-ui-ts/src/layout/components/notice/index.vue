<template>
  <div v-loading="state.loading" class="layout-navbars-breadcrumb-user-news">
    <div class="head-box">
      <div class="head-box-title">{{ t('notice.title') }}</div>
      <div class="head-box-btn" @click="readAll">{{ t('notice.readAll') }}</div>
    </div>
    <div v-loading="state.loading" class="content-box">
      <template v-if="newsList.length > 0">
        <div v-for="(v, k) in newsList" :key="k" class="content-box-item" @click="onNewsClick(k)">
          <div class="item-conten">
            <div>{{ displayMessage(v.message) }}</div>
            <div class="content-box-msg"></div>
            <div class="content-box-time">{{ v.time }}</div>
          </div>
          <span v-if="v.read" class="el-tag el-tag--success el-tag--mini read">{{ t('notice.read') }}</span>
          <span v-else class="el-tag el-tag--danger el-tag--mini read">{{ t('notice.unread') }}</span>
        </div>
      </template>
      <el-empty v-else :description="t('notice.empty')"></el-empty>
    </div>
    <div v-if="newsList.length > 0" class="foot-box" @click="onGoToWorkbenchClick">{{ t('notice.goWorkbench') }}</div>
  </div>
</template>

<script setup lang="ts" name="layoutBreadcrumbUserNews">
import { useI18n } from 'vue-i18n';
import { useNoticeStore } from '@/store/modules/notice';
import { localizeNoticeMessage } from '@/utils/runtimeMessageI18n';

const { t, locale } = useI18n();
const noticeStore = useNoticeStore();
const { readAll } = useNoticeStore();

const state = reactive({
  loading: false
});
const newsList = ref([]) as any;

const displayMessage = (message: string) => {
  void locale.value;
  return localizeNoticeMessage(String(message ?? ''));
};

const getTableData = async () => {
  state.loading = true;
  try {
    await noticeStore.hydrateFromInbox();
    newsList.value = noticeStore.state.notices;
  } finally {
    state.loading = false;
  }
};

const onNewsClick = (item: any) => {
  newsList.value[item].read = true;
  noticeStore.state.notices = newsList.value;
};

const onGoToWorkbenchClick = () => {
  window.open('/rpm/archive/message', '_self');
};

onMounted(() => {
  nextTick(() => {
    getTableData();
  });
});
</script>

<style lang="scss" scoped>
.layout-navbars-breadcrumb-user-news {
  .head-box {
    display: flex;
    border-bottom: 1px solid var(--el-border-color-lighter);
    box-sizing: border-box;
    color: var(--el-text-color-primary);
    justify-content: space-between;
    height: 35px;
    align-items: center;
    .head-box-btn {
      color: var(--el-color-primary);
      font-size: 13px;
      cursor: pointer;
      opacity: 0.8;
      &:hover {
        opacity: 1;
      }
    }
  }
  .content-box {
    height: 300px;
    overflow: auto;
    font-size: 13px;
    .content-box-item {
      padding-top: 12px;
      display: flex;
      &:last-of-type {
        padding-bottom: 12px;
      }
      .content-box-msg {
        color: var(--el-text-color-secondary);
        margin-top: 5px;
        margin-bottom: 5px;
      }
      .content-box-time {
        color: var(--el-text-color-secondary);
      }
      .item-conten {
        width: 100%;
        display: flex;
        flex-direction: column;
      }
    }
  }
  .foot-box {
    height: 35px;
    color: var(--el-color-primary);
    font-size: 13px;
    cursor: pointer;
    opacity: 0.8;
    display: flex;
    align-items: center;
    justify-content: center;
    border-top: 1px solid var(--el-border-color-lighter);
    &:hover {
      opacity: 1;
    }
  }
  :deep(.el-empty__description p) {
    font-size: 13px;
  }
}
</style>
