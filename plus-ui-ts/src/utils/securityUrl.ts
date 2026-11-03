const CONTROL_CHARACTER_PATTERN = /[\u0000-\u001f\u007f]/;
const ABSOLUTE_HTTP_URL_PATTERN = /^https?:\/\//i;

const currentOrigin = (): string => {
  if (typeof window !== 'undefined' && window.location?.origin) {
    return window.location.origin;
  }
  return 'http://localhost';
};

const configuredTrustedHosts = (): string[] => {
  const configured = import.meta.env.VITE_APP_TRUSTED_EXTERNAL_HOSTS || '';
  return configured
    .split(',')
    .map((host) => host.trim().toLowerCase())
    .filter(Boolean);
};

const isLoopbackHost = (hostname: string): boolean => {
  const host = hostname.toLowerCase().replace(/^\[|\]$/g, '');
  return host === 'localhost' || host === '127.0.0.1' || host === '::1';
};

const matchesTrustedHost = (hostname: string, trustedHosts: string[]): boolean => {
  const normalizedHostname = hostname.toLowerCase();
  return trustedHosts.some((trustedHost) => {
    if (trustedHost.startsWith('*.')) {
      const suffix = trustedHost.slice(1);
      return normalizedHostname.endsWith(suffix) && normalizedHostname.length > suffix.length;
    }
    return normalizedHostname === trustedHost;
  });
};

const decodeForValidation = (value: string): string | null => {
  let decoded = value;
  for (let i = 0; i < 3; i += 1) {
    try {
      const next = decodeURIComponent(decoded);
      if (next === decoded) break;
      decoded = next;
    } catch {
      return null;
    }
  }
  return decoded;
};

const hasUnsafeUrlSyntax = (value: string): boolean => {
  const decoded = decodeForValidation(value);
  return !decoded || decoded.startsWith('//') || decoded.includes('\\') || CONTROL_CHARACTER_PATTERN.test(decoded);
};

/** 严格判断绝对 HTTP(S) URL，仅用于区分菜单路由与外链。 */
export const isAbsoluteHttpUrl = (rawUrl?: string | null): boolean => {
  if (!rawUrl) return false;
  const value = rawUrl.trim();
  if (!ABSOLUTE_HTTP_URL_PATTERN.test(value) || hasUnsafeUrlSyntax(value)) return false;
  try {
    const url = new URL(value);
    return (url.protocol === 'http:' || url.protocol === 'https:') && !url.username && !url.password;
  } catch {
    return false;
  }
};

/**
 * 解析受信外链。只允许 HTTPS、无 URL 凭据且主机位于显式白名单中。
 * 白名单通过 VITE_APP_TRUSTED_EXTERNAL_HOSTS 配置，支持逗号分隔的精确主机名与 *.example.com。
 */
export const resolveTrustedExternalUrl = (
  rawUrl?: string | null,
  trustedHosts: string[] = configuredTrustedHosts(),
  origin: string = currentOrigin()
): string => {
  if (!rawUrl) return '';
  const value = rawUrl.trim();
  if (!isAbsoluteHttpUrl(value)) return '';

  try {
    const url = new URL(value);
    const pageUrl = new URL(origin);
    const isCurrentHost = url.hostname.toLowerCase() === pageUrl.hostname.toLowerCase();
    if (url.protocol !== 'https:' || url.username || url.password) return '';
    if (!isCurrentHost && !matchesTrustedHost(url.hostname, trustedHosts)) return '';
    return url.toString();
  } catch {
    return '';
  }
};

/** 在独立浏览上下文中打开受信外链，并阻断 opener 与 Referer 泄漏。 */
export const openTrustedExternalUrl = (rawUrl?: string | null): boolean => {
  const url = resolveTrustedExternalUrl(rawUrl);
  if (!url || typeof window === 'undefined') return false;
  window.open(url, '_blank', 'noopener,noreferrer');
  return true;
};

/**
 * 解析 iframe 地址：允许站内地址；外部地址必须为 HTTPS 且命中显式主机白名单。
 * 返回空字符串表示拒绝加载。
 */
export const resolveTrustedIframeUrl = (
  rawUrl?: string | null,
  trustedHosts: string[] = configuredTrustedHosts(),
  origin: string = currentOrigin()
): string => {
  if (!rawUrl) return '';
  const value = rawUrl.trim();
  if (hasUnsafeUrlSyntax(value)) return '';

  try {
    const url = new URL(value, origin);
    const page = new URL(origin);
    if (url.username || url.password) return '';
    // 本机开发才允许回环 HTTP（监控中心、调度中心）。公网页面不得嵌入这些地址。
    if (url.protocol === 'http:' && page.protocol === 'http:' && isLoopbackHost(url.hostname) && isLoopbackHost(page.hostname)) {
      return url.toString();
    }
    if (ABSOLUTE_HTTP_URL_PATTERN.test(value) && url.protocol !== 'https:') return '';
    if (url.origin === new URL(origin).origin) {
      return url.pathname + url.search + url.hash;
    }
    return resolveTrustedExternalUrl(url.toString(), trustedHosts, origin);
  } catch {
    return '';
  }
};

/** 安全地为已通过校验的 iframe 地址追加查询参数。 */
export const appendTrustedIframeQuery = (rawUrl: string | undefined, query: Record<string, unknown> | undefined): string => {
  const trustedUrl = resolveTrustedIframeUrl(rawUrl);
  if (!trustedUrl) return 'about:blank';

  const origin = currentOrigin();
  const url = new URL(trustedUrl, origin);
  Object.entries(query || {}).forEach(([key, value]) => {
    if (value === undefined || value === null) return;
    if (Array.isArray(value)) {
      url.searchParams.delete(key);
      value.forEach((item) => url.searchParams.append(key, String(item)));
      return;
    }
    url.searchParams.set(key, String(value));
  });

  return url.origin === origin ? url.pathname + url.search + url.hash : url.toString();
};

/** 将登录回跳参数规范化为同源站内路径，任何异常或编码绕过均回退首页。 */
export const normalizeInternalRedirect = (rawRedirect: unknown, origin: string = currentOrigin()): string => {
  if (typeof rawRedirect !== 'string') return '/';
  const decoded = decodeForValidation(rawRedirect.trim());
  if (!decoded || !decoded.startsWith('/') || hasUnsafeUrlSyntax(decoded)) return '/';

  try {
    const url = new URL(decoded, origin);
    if (url.origin !== new URL(origin).origin || url.username || url.password) return '/';
    return url.pathname + url.search + url.hash;
  } catch {
    return '/';
  }
};
