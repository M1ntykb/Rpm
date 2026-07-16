/**
 * 规范化媒体地址。
 * 注意：不可改写 MinIO/S3 预签名 URL 的主机名（会破坏签名）。
 * 跨端访问应由后端 oss.browser-proxy-enabled 返回同源网关地址。
 */
export function resolveMediaUrl(url: string | null | undefined): string {
  if (!url) {
    return '';
  }
  return String(url).trim();
}
