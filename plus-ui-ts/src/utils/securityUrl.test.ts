import { describe, expect, it } from 'vitest';
import { isAbsoluteHttpUrl, normalizeInternalRedirect, resolveTrustedExternalUrl, resolveTrustedIframeUrl } from './securityUrl';

const ORIGIN = 'https://app.example.com';

describe('normalizeInternalRedirect', () => {
  it.each(['/', '/index', '/foo?x=1#bar'])('保留安全的站内回跳地址 %s', (redirect) => {
    expect(normalizeInternalRedirect(redirect, ORIGIN)).toBe(redirect);
  });

  it.each([
    'https://evil.example',
    '//evil.example',
    '/%5cevil.example',
    '%2f%2fevil.example',
    '%252f%252fevil.example',
    'javascript:alert(1)',
    '/%'
  ])('拒绝不安全的回跳地址 %s', (redirect) => {
    expect(normalizeInternalRedirect(redirect, ORIGIN)).toBe('/');
  });
});

describe('resolveTrustedExternalUrl', () => {
  it('允许精确白名单中的 HTTPS 地址', () => {
    expect(resolveTrustedExternalUrl('https://trusted.example/path', ['trusted.example'], ORIGIN)).toBe('https://trusted.example/path');
  });

  it('允许通配符白名单的子域名，但不允许根域名', () => {
    expect(resolveTrustedExternalUrl('https://a.example.com', ['*.example.com'], ORIGIN)).toBe('https://a.example.com/');
    expect(resolveTrustedExternalUrl('https://example.com', ['*.example.com'], ORIGIN)).toBe('');
  });

  it.each([
    ['http://trusted.example', ['trusted.example']],
    ['https://trusted.example', []],
    ['https://trusted.example@evil.example', ['trusted.example']],
    ['javascript:alert(1)', ['trusted.example']],
    ['data:text/html,test', ['trusted.example']],
    ['//trusted.example', ['trusted.example']]
  ])('拒绝不可信外链 %s', (url, hosts) => {
    expect(resolveTrustedExternalUrl(url, hosts, ORIGIN)).toBe('');
  });
});

describe('resolveTrustedIframeUrl', () => {
  it.each(['/prod-api/warm-flow-ui/index.html', 'https://app.example.com/path'])('允许同源 iframe %s', (url) => {
    expect(resolveTrustedIframeUrl(url, [], ORIGIN)).toBe(new URL(url, ORIGIN).pathname);
  });

  it('允许白名单中的外部 HTTPS iframe', () => {
    expect(resolveTrustedIframeUrl('https://trusted.example/frame', ['trusted.example'], ORIGIN)).toBe('https://trusted.example/frame');
  });

  it('本机页面允许回环 HTTP 的监控与调度地址', () => {
    expect(resolveTrustedIframeUrl('http://127.0.0.1:9090/admin/applications', [], 'http://127.0.0.1')).toBe(
      'http://127.0.0.1:9090/admin/applications'
    );
    expect(resolveTrustedIframeUrl('http://localhost:8800/snail-job', [], 'http://localhost')).toBe('http://localhost:8800/snail-job');
  });

  it('公网页面不得嵌入本机回环地址', () => {
    expect(resolveTrustedIframeUrl('http://127.0.0.1:9090/admin/applications', [], 'https://app.example.com')).toBe('');
    expect(resolveTrustedIframeUrl('http://localhost:8800/snail-job', [], 'http://evil.example')).toBe('');
  });

  it.each([
    ['http://trusted.example/frame', ['trusted.example']],
    ['javascript:alert(1)', ['trusted.example']],
    ['data:text/html,test', ['trusted.example']],
    ['file:///tmp/test', ['trusted.example']],
    ['//evil.example/frame', ['evil.example']],
    ['https://evil.example/frame', ['trusted.example']],
    ['/%5cevil.example', ['evil.example']],
    ['/%252f%252fevil.example', ['evil.example']]
  ])('拒绝不安全 iframe 地址 %s', (url, hosts) => {
    expect(resolveTrustedIframeUrl(url, hosts, ORIGIN)).toBe('');
  });
});

describe('isAbsoluteHttpUrl', () => {
  it('只接受语法安全且无凭据的绝对 HTTP(S) URL', () => {
    expect(isAbsoluteHttpUrl('https://example.com/path')).toBe(true);
    expect(isAbsoluteHttpUrl('https://user@example.com/path')).toBe(false);
    expect(isAbsoluteHttpUrl('//example.com/path')).toBe(false);
    expect(isAbsoluteHttpUrl('javascript:alert(1)')).toBe(false);
  });
});
