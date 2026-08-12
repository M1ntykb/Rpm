<template>
  <el-dialog
    v-model="previewDialogState.visible"
    :title="previewDialogState.title || t('upload.preview')"
    width="90%"
    top="5vh"
    append-to-body
    destroy-on-close
    class="file-preview-dialog"
    @closed="handleClosed"
  >
    <el-alert
      v-if="previewDialogState.previewHint"
      class="!mb-3"
      type="info"
      :closable="false"
      show-icon
      :title="previewDialogState.previewHint"
    />
    <el-alert
      v-if="previewDialogState.ocrUsed"
      class="!mb-3"
      type="warning"
      :closable="false"
      show-icon
      :title="t('upload.previewOcrHint')"
    />

    <div v-if="previewDialogState.previewMode === 'native-image' && previewDialogState.nativeUrl" class="file-preview-image-wrap">
      <img :src="previewDialogState.nativeUrl" class="file-preview-image" :alt="previewDialogState.title" />
    </div>

    <div v-else-if="previewDialogState.previewMode === 'native-pdf' && previewDialogState.nativeUrl" class="file-preview-frame-wrap">
      <!-- Edge/Chromium 内置 PDF 查看器在 sandbox iframe 中会被拦截；同源 content 流不设 sandbox -->
      <iframe :src="previewDialogState.nativeUrl" class="file-preview-frame" title="pdf-preview" />
    </div>

    <div v-else-if="previewDialogState.previewMode === 'content-html' && previewDialogState.contentHtml" class="file-preview-content-wrap">
      <div class="oss-doc-preview-shell" v-html="previewDialogState.contentHtml" />
    </div>

    <div v-else-if="previewDialogState.previewMode === 'content-text' && previewDialogState.contentText" class="file-preview-content-wrap">
      <pre class="file-preview-text">{{ previewDialogState.contentText }}</pre>
    </div>

    <div v-else-if="previewDialogState.previewUrl" class="file-preview-frame-wrap">
      <iframe :src="previewDialogState.previewUrl" class="file-preview-frame" title="file-preview" sandbox="allow-same-origin allow-scripts allow-popups allow-forms" @error="handleFrameError" />
    </div>

    <el-empty v-else :description="t('upload.previewFailed')" />
  </el-dialog>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { closePreviewDialog, previewDialogState } from '@/utils/filePreview';

const { t } = useI18n();

const handleClosed = () => {
  closePreviewDialog();
};

// 注意：iframe 的 @error 事件在跨域/404 时大多数浏览器不会触发，这里仅作同源失败兜底；
// 若需可靠探测，建议改用 fetch HEAD 预检 previewUrl，或在 onLoad 中检测 contentWindow.length（P1#3 iframe sandbox 决策后再统一实现）。
const handleFrameError = () => {
  ElMessage.error(t('upload.previewFailed'));
};
</script>

<style scoped lang="scss">
.file-preview-frame-wrap,
.file-preview-content-wrap,
.file-preview-image-wrap {
  width: 100%;
  height: 75vh;
  overflow: auto;
}

.file-preview-frame {
  width: 100%;
  height: 100%;
  border: 0;
}

.file-preview-image {
  display: block;
  max-width: 100%;
  margin: 0 auto;
}

.file-preview-text {
  margin: 0;
  padding: 16px;
  white-space: pre-wrap;
  word-break: break-word;
  font-family: Consolas, 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.6;
  background: var(--el-fill-color-light);
  border-radius: 6px;
}

:deep(.oss-doc-preview-shell) {
  background: var(--bg-card, #ffffff);
  padding: 24px 32px;
  min-height: 100%;
  color: var(--text-primary, #1f2329);
  font-family: 'Microsoft YaHei', '微软雅黑', SimSun, '宋体', Arial, sans-serif;
  font-size: 10.5pt;
  line-height: 1.7;
}

:deep(.oss-doc-preview-shell .oss-doc-preview) {
  padding: 0;
  line-height: 1.7;
  color: var(--text-primary, #1f2329);
}

:deep(.oss-doc-preview-shell .oss-doc-preview p) {
  margin: 4px 0;
  line-height: 1.7;
}

:deep(.oss-doc-preview-shell .oss-doc-table) {
  width: 100%;
  border-collapse: collapse;
  margin: 12px 0;
  table-layout: fixed;
  background: var(--bg-card, #ffffff);
  empty-cells: show;
}

:deep(.oss-doc-preview-shell .oss-doc-table td) {
  border: 1px solid var(--border-medium, #2c2c2c);
  padding: 4px 6px;
  vertical-align: middle;
  font-size: 10.5pt;
  line-height: 1.6;
  word-break: break-word;
  overflow-wrap: break-word;
}

:deep(.oss-doc-preview-shell .oss-doc-table td[style*="text-align:center"]) {
  text-align: center;
}

:deep(.oss-doc-preview-shell .oss-sheet-name) {
  margin: 0 0 8px;
  font-weight: 600;
}
</style>
