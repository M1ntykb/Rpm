import { reactive } from 'vue';
import DOMPurify from 'dompurify';
import { getOssPreviewUrl } from '@/api/system/oss';
import type { OssPreviewVO } from '@/api/system/oss/types';
import i18n from '@/lang/index';

const PREVIEWABLE_SUFFIXES = new Set(['doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 'pdf', 'png', 'jpg', 'jpeg', 'gif', 'bmp', 'webp', 'csv', 'md']);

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
  // 在线预览总开关；kkFileView 不可用时后端可回退 content-html，故不再用 KKFILEVIEW_ENABLED 一刀切禁用。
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
  previewDialogState.previewMode = data.previewMode || 'kkfileview';
  previewDialogState.previewUrl = data.previewUrl || '';
  previewDialogState.nativeUrl = data.nativeUrl || '';
  // v-html 渲染前必须消毒：保留段落/表格/样式，剥离 script/onerror 等危险标签与属性。
  // 双层防护：前端 DOMPurify + 后端 HTML 渲染器应同时做白名单（后端 OssDocumentPreviewHtmlRenderer）。
  previewDialogState.contentHtml = data.contentHtml ? DOMPurify.sanitize(data.contentHtml, { USE_PROFILES: { html: true } }) : '';
  previewDialogState.contentText = data.contentText || '';
  previewDialogState.ocrUsed = !!data.ocrUsed;
  previewDialogState.previewHint = data.previewHint || '';
}

function shouldUseDialog(data: OssPreviewVO, mode: FilePreviewMode): boolean {
  if (mode === 'dialog') {
    return true;
  }
  const previewMode = data.previewMode || 'kkfileview';
  return previewMode === 'content-html' || previewMode === 'content-text' || previewMode === 'native-image';
}

/**
 * 校验预览跳转 URL：仅允许 http/https 协议，且必须能被 URL 解析。
 * 拒绝 javascript: / data: / vbscript: 等可执行协议，避免 window.open 注入。
 */
function isSafePreviewUrl(rawUrl: string): boolean {
  if (!rawUrl) return false;
  try {
    const u = new URL(rawUrl);
    return u.protocol === 'http:' || u.protocol === 'https:';
  } catch {
    return false;
  }
}

export async function openFilePreview(ossId: string | number, mode: FilePreviewMode = 'window'): Promise<boolean> {
  if (!isPreviewEnabled()) {
    ElMessage.warning(i18n.global.t('upload.previewNotSupported'));
    return false;
  }
  try {
    const res = await getOssPreviewUrl(ossId);
    const data = res.data;
    applyPreviewData(data);

    if (shouldUseDialog(data, mode)) {
      previewDialogState.visible = true;
      return true;
    }

    const openUrl = data.previewMode === 'native-pdf' ? data.nativeUrl : data.previewUrl;
    if (!openUrl) {
      previewDialogState.visible = true;
      return true;
    }
    // 跳转前校验协议：仅允许 http/https，拒绝 javascript:/data: 等注入；同时加 noopener,noreferrer 防反向劫持。
    // host 白名单策略：kkFileView baseUrl（server.nceii.cn:9997）与 OSS MinIO 预签名域均由后端下发，
    // 后端 getOssPreviewUrl 已做服务端校验，故前端只校验协议 + 加 noopener（简化方案，避免前端硬编码域导致 OSS 切换域失效）。
    if (!isSafePreviewUrl(openUrl)) {
      ElMessage.error(i18n.global.t('upload.previewUrlBlocked'));
      previewDialogState.visible = true;
      return true;
    }
    window.open(openUrl, '_blank', 'noopener,noreferrer');
    return true;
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
