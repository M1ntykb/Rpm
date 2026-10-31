<template>
  <div v-loading="loading" class="oss-file-preview-page" :element-loading-text="loadingText">
    <header class="oss-file-preview-header">
      <span class="oss-file-preview-title">{{ title || t('upload.previewPageTitle') }}</span>
      <span v-if="hint" class="oss-file-preview-hint">{{ hint }}</span>
    </header>
    <div v-if="errorMsg" class="oss-file-preview-error">
      <p>{{ errorMsg }}</p>
      <el-button type="primary" @click="retry">{{ t('upload.retry') }}</el-button>
    </div>
    <div v-else-if="(mode === 'native-pdf' || mode === 'office-pdf') && pdfUrl" class="oss-file-preview-pdf-wrap">
      <iframe :src="pdfUrl" class="oss-file-preview-pdf" title="pdf-preview" />
    </div>
    <div v-else ref="containerRef" class="oss-file-preview-docx" />
  </div>
</template>

<script setup lang="ts" name="OssFilePreview">
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { renderAsync } from 'docx-preview';
import DOMPurify from 'dompurify';
import { getOssPreviewUrl, downloadOssBlob, downloadOssAsPdfBlob } from '@/api/system/oss';
import { blobValidate } from '@/utils/ruoyi';

type PreviewPageMode = 'docx-preview' | 'native-pdf' | 'office-pdf' | '';

const route = useRoute();
const { t } = useI18n();
const containerRef = ref<HTMLElement | null>(null);
const loading = ref(false);
const loadingText = ref(t('upload.previewLoading'));
const title = ref('');
const hint = ref('');
const errorMsg = ref('');
const mode = ref<PreviewPageMode>('');
const pdfUrl = ref('');
let objectUrlToRevoke = '';

const revokePdfObjectUrl = () => {
  if (objectUrlToRevoke) {
    URL.revokeObjectURL(objectUrlToRevoke);
    objectUrlToRevoke = '';
  }
};

const loadPreview = async () => {
  const ossId = String(route.query.ossId || '').trim();
  if (!ossId) {
    errorMsg.value = t('upload.previewMissingParam');
    return;
  }
  loading.value = true;
  loadingText.value = t('upload.previewLoading');
  errorMsg.value = '';
  title.value = '';
  hint.value = '';
  mode.value = '';
  revokePdfObjectUrl();
  pdfUrl.value = '';
  try {
    const previewRes = await getOssPreviewUrl(ossId);
    const meta = previewRes.data;
    title.value = meta.originalName || t('upload.preview');
    document.title = title.value;
    hint.value = meta.previewHint || '';

    if (meta.previewMode === 'office-pdf') {
      mode.value = 'office-pdf';
      loadingText.value = t('upload.previewConverting');
      const blob = await downloadOssAsPdfBlob(ossId);
      if (!blobValidate(blob)) {
        errorMsg.value = t('upload.previewFailed');
        return;
      }
      objectUrlToRevoke = URL.createObjectURL(new Blob([blob], { type: 'application/pdf' }));
      pdfUrl.value = objectUrlToRevoke;
      return;
    }

    if (meta.previewMode === 'docx-preview') {
      mode.value = 'docx-preview';
      const blob = await downloadOssBlob(ossId);
      if (!blobValidate(blob)) {
        errorMsg.value = t('upload.previewFailed');
        return;
      }
      await nextTick();
      const el = containerRef.value;
      if (!el) {
        errorMsg.value = t('upload.previewFailed');
        return;
      }
      el.innerHTML = '';
      await renderAsync(blob, el, undefined, {
        className: 'docx',
        inWrapper: true,
        ignoreWidth: false,
        ignoreHeight: false,
        breakPages: true,
        renderHeaders: true,
        renderFooters: true,
        experimental: true
      });
      // 安全：docx-preview 不做输出消毒（可含 javascript: 超链接等），渲染结果回写前统一 DOMPurify
      el.innerHTML = DOMPurify.sanitize(el.innerHTML, { USE_PROFILES: { html: true } });
      return;
    }

    if (meta.previewMode === 'native-pdf' && meta.nativeUrl) {
      mode.value = 'native-pdf';
      pdfUrl.value = new URL(meta.nativeUrl, window.location.origin).toString();
      return;
    }

    errorMsg.value = t('upload.previewModeUnsupported');
  } catch {
    errorMsg.value = t('upload.previewFailed');
  } finally {
    loading.value = false;
  }
};

const retry = () => {
  void loadPreview();
};

onMounted(() => {
  void loadPreview();
});

onBeforeUnmount(() => {
  revokePdfObjectUrl();
  document.title = t('upload.previewPageTitle');
});

watch(
  () => route.query.ossId,
  () => {
    void loadPreview();
  }
);
</script>

<style scoped lang="scss">
.oss-file-preview-page {
  min-height: 100vh;
  background: var(--bg-page, #{$bg-page});
}

.oss-file-preview-header {
  position: sticky;
  top: 0;
  z-index: 2;
  display: flex;
  align-items: baseline;
  gap: 12px;
  padding: 12px 20px;
  background: var(--bg-card, #fff);
  border-bottom: 1px solid var(--border-light, #dcdfe6);
  box-shadow: var(--shadow-sm, 0 1px 2px rgba(0, 0, 0, 0.04));
}

.oss-file-preview-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
}

.oss-file-preview-hint {
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
}

.oss-file-preview-error {
  margin: 24px auto;
  max-width: 480px;
  padding: 24px;
  text-align: center;
  background: var(--bg-card, #fff);
  border-radius: 8px;
  color: var(--el-text-color-regular, #606266);
}

.oss-file-preview-docx {
  padding: 24px 0 48px;
}

.oss-file-preview-docx :deep(.docx-wrapper) {
  background: transparent;
  padding: 0;
}

.oss-file-preview-docx :deep(.docx-wrapper > section.docx) {
  margin: 20px auto;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.14);
  background: #fff;
}

.oss-file-preview-pdf-wrap {
  height: calc(100vh - 49px);
}

.oss-file-preview-pdf {
  width: 100%;
  height: 100%;
  border: 0;
  display: block;
  background: #525659;
}

@media (max-width: 991px) {
  .oss-file-preview-header {
    flex-wrap: wrap;
    gap: 4px 12px;
    padding: 12px;
    padding-top: calc(12px + env(safe-area-inset-top, 0px));
  }

  .oss-file-preview-title,
  .oss-file-preview-hint {
    min-width: 0;
    word-break: break-word;
  }

  .oss-file-preview-error {
    margin: 16px;
    max-width: none;
  }

  .oss-file-preview-docx {
    padding: 8px 0 32px;
  }

  .oss-file-preview-pdf-wrap {
    height: calc(100dvh - 64px);
  }
}
</style>
