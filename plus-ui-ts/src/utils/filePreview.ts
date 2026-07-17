import { reactive } from 'vue';
import DOMPurify from 'dompurify';
import { getOssPreviewUrl } from '@/api/system/oss';
import type { OssPreviewVO } from '@/api/system/oss/types';
import i18n from '@/lang/index';

const PREVIEWABLE_SUFFIXES = new Set(['doc', 'docx', 'txt', 'pdf', 'png', 'jpg', 'jpeg', 'gif', 'bmp', 'webp', 'csv', 'md']);

/** @deprecated 预览已统一新窗口；保留类型仅兼容旧调用 */
export type FilePreviewMode = 'window' | 'dialog';

export type OssPreviewMode = OssPreviewVO['previewMode'];

export const previewDialogState = reactive({
  visible: false,
  title: '',
  previewMode: '' as OssPreviewMode | '',
  previewUrl: '',
  nativeUrl: '',
  contentHtml: '',
  contentText: '',
  ocrUsed: false,
  previewHint: ''
});

export function isPreviewEnabled(): boolean {
  return import.meta.env.VITE_APP_OSS_PREVIEW_ENABLED !== 'false';
}

export function normalizeSuffix(suffix?: string): string {
  if (!suffix) {
    return '';
  }
  const normalized = suffix.trim().toLowerCase();
  return normalized.startsWith('.') ? normalized.slice(1) : normalized;
}

export function isPreviewableSuffix(suffix?: string): boolean {
  const normalized = normalizeSuffix(suffix);
  return normalized.length > 0 && PREVIEWABLE_SUFFIXES.has(normalized);
}

export function isPreviewableFileName(fileName?: string): boolean {
  if (!fileName) {
    return false;
  }
  const dotIndex = fileName.lastIndexOf('.');
  if (dotIndex < 0 || dotIndex >= fileName.length - 1) {
    return false;
  }
  return isPreviewableSuffix(fileName.slice(dotIndex + 1));
}

function applyPreviewData(data: OssPreviewVO) {
  previewDialogState.title = data.originalName || i18n.global.t('upload.preview');
  previewDialogState.previewMode = data.previewMode || '';
  previewDialogState.previewUrl = data.previewUrl || '';
  previewDialogState.nativeUrl = data.nativeUrl || '';
  previewDialogState.contentHtml = data.contentHtml ? DOMPurify.sanitize(data.contentHtml, { USE_PROFILES: { html: true } }) : '';
  previewDialogState.contentText = data.contentText || '';
  previewDialogState.ocrUsed = !!data.ocrUsed;
  previewDialogState.previewHint = data.previewHint || '';
}

/**
 * 将 content-html / content-text / native-image 写成独立 HTML 页，供 window.open 新开。
 */
function openContentPreviewInWindow(data: OssPreviewVO): boolean {
  const title = data.originalName || i18n.global.t('upload.preview');
  const hint = data.previewHint
    ? `<div style="margin:0 0 12px;padding:10px 12px;background:#f4f4f5;border-radius:6px;color:#606266;font-size:13px;">${escapeHtml(data.previewHint)}</div>`
    : '';
  let body = '';
  if (data.previewMode === 'content-html' && data.contentHtml) {
    const safeHtml = DOMPurify.sanitize(data.contentHtml, { USE_PROFILES: { html: true } });
    body = `${hint}<div class="oss-doc-preview-shell">${safeHtml}</div>`;
  } else if (data.previewMode === 'content-text' && data.contentText) {
    body = `${hint}<pre style="white-space:pre-wrap;word-break:break-word;font-family:Consolas,'Courier New',monospace;font-size:13px;line-height:1.6;">${escapeHtml(data.contentText)}</pre>`;
  } else if (data.previewMode === 'native-image' && data.nativeUrl && isSafePreviewUrl(data.nativeUrl)) {
    const abs = new URL(data.nativeUrl, window.location.origin).toString();
    body = `<img src="${escapeHtml(abs)}" alt="${escapeHtml(title)}" style="max-width:100%;display:block;margin:0 auto;" />`;
  } else {
    return false;
  }
  const doc = `<!DOCTYPE html><html><head><meta charset="utf-8"/><title>${escapeHtml(title)}</title>
<style>
html,body{margin:0;background:#e8e8e8;color:#1f2329;font-family:'Microsoft YaHei','微软雅黑',SimSun,Arial,sans-serif;}
.preview-chrome{position:sticky;top:0;z-index:2;padding:12px 20px;background:#fff;border-bottom:1px solid #dcdfe6;font-size:15px;font-weight:600;}
.preview-main{padding:24px 16px 48px;}
.oss-doc-preview-shell{max-width:920px;margin:0 auto;background:#fff;padding:28px 36px;min-height:70vh;box-shadow:0 2px 8px rgba(0,0,0,.14);}
.oss-doc-preview p{margin:6px 0;line-height:1.7;}
.oss-doc-table{width:100%;border-collapse:collapse;margin:12px 0;table-layout:fixed;background:#fff;}
.oss-doc-table td{border:1px solid #2c2c2c;padding:4px 6px;vertical-align:middle;font-size:10.5pt;line-height:1.6;word-break:break-word;}
</style></head><body>
<div class="preview-chrome">${escapeHtml(title)}</div>
<div class="preview-main">${body}</div>
</body></html>`;
  const blobUrl = URL.createObjectURL(new Blob([doc], { type: 'text/html;charset=utf-8' }));
  // 注意：带 noopener 时 window.open 成功也会返回 null，不能据此判断拦截
  window.open(blobUrl, '_blank', 'noopener,noreferrer');
  window.setTimeout(() => URL.revokeObjectURL(blobUrl), 60_000);
  return true;
}

function escapeHtml(raw: string): string {
  return raw
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function isSafePreviewUrl(rawUrl: string): boolean {
  if (!rawUrl) return false;
  try {
    const u = new URL(rawUrl, window.location.origin);
    return u.protocol === 'http:' || u.protocol === 'https:';
  } catch {
    return false;
  }
}

function openAppPreviewPage(ossId: string | number): void {
  const base = (import.meta.env.VITE_APP_CONTEXT_PATH || '/').replace(/\/?$/, '/');
  const href = `${base}oss/file-preview?ossId=${encodeURIComponent(String(ossId))}`;
  window.open(href, '_blank', 'noopener,noreferrer');
}

/**
 * 统一新窗口预览。第二参数仅兼容旧调用，已忽略。
 */
export async function openFilePreview(ossId: string | number, _mode: FilePreviewMode = 'window'): Promise<boolean> {
  if (!isPreviewEnabled()) {
    ElMessage.warning(i18n.global.t('upload.previewNotSupported'));
    return false;
  }
  try {
    const res = await getOssPreviewUrl(ossId);
    const data = res.data;
    applyPreviewData(data);

    // docx / pdf / LibreOffice 转 PDF：统一进应用内预览页（保证浏览器标签与页眉显示原文件名）
    if (
      data.previewMode === 'docx-preview' ||
      data.previewMode === 'native-pdf' ||
      data.previewMode === 'office-pdf'
    ) {
      openAppPreviewPage(ossId);
      return true;
    }

    if (
      data.previewMode === 'content-html' ||
      data.previewMode === 'content-text' ||
      data.previewMode === 'native-image'
    ) {
      if (!openContentPreviewInWindow(data)) {
        ElMessage.error(i18n.global.t('upload.previewFailed'));
        return false;
      }
      return true;
    }

    ElMessage.error(i18n.global.t('upload.previewFailed'));
    return false;
  } catch {
    ElMessage.error(i18n.global.t('upload.previewFailed'));
    return false;
  }
}

export function closePreviewDialog(): void {
  previewDialogState.visible = false;
  previewDialogState.title = '';
  previewDialogState.previewMode = '';
  previewDialogState.previewUrl = '';
  previewDialogState.nativeUrl = '';
  previewDialogState.contentHtml = '';
  previewDialogState.contentText = '';
  previewDialogState.ocrUsed = false;
  previewDialogState.previewHint = '';
}
