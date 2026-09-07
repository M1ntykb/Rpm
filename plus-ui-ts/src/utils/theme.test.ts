import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('@/assets/styles/variables.module.scss', () => ({
  default: {
    pagePadding: '24px',
    pagePaddingCompact: '12px',
    tableRowHeight: '48px',
    tableRowHeightCompact: '40px',
    bgPage: '#f5f7fa'
  }
}));

import { applyAppearance } from './theme';

const readTokens = () => readFileSync(resolve(__dirname, '../assets/styles/_tokens.scss'), 'utf8');
const readCssVars = () => readFileSync(resolve(__dirname, '../assets/styles/variables.module.scss'), 'utf8');
const readPageCss = () => readFileSync(resolve(__dirname, '../assets/styles/page.scss'), 'utf8');

const tokenValue = (source: string, name: string): string => {
  const match = source.match(new RegExp(`\\$${name}:\\s*([^;]+);`));
  if (!match) {
    throw new Error(`missing SCSS token $${name}`);
  }
  return match[1].trim();
};

describe('design tokens: page bg / padding / table header', () => {
  it('keeps _tokens.scss as the aligned source of truth', () => {
    const source = readTokens();
    expect(tokenValue(source, 'bg-page')).toBe('#f5f7fa');
    expect(tokenValue(source, 'bg-page-dark')).toBe('#0f172a');
    expect(tokenValue(source, 'page-padding')).toBe('24px');
    expect(tokenValue(source, 'page-padding-compact')).toBe('12px');
    expect(tokenValue(source, 'table-row-height')).toBe('48px');
    expect(tokenValue(source, 'table-row-height-compact')).toBe('40px');
    expect(tokenValue(source, 'table-header-bg')).toBe('$bg-elevated');
    expect(tokenValue(source, 'table-header-text')).toBe('$text-secondary');
  });

  it('wires CSS vars and page-container padding to the same tokens', () => {
    const cssVars = readCssVars();
    const pageCss = readPageCss();
    expect(cssVars).toContain('--bg-page: #{$bg-page}');
    expect(cssVars).toContain('--bg-page: #{$bg-page-dark}');
    expect(cssVars).toContain('--page-padding: #{$page-padding}');
    expect(cssVars).toContain('--tableHeaderBg: #{$table-header-bg}');
    expect(cssVars).toContain('--tableHeaderTextColor: #{$table-header-text}');
    expect(cssVars).toContain('--brder-color: var(--border-color)');
    expect(pageCss).toContain('.page-container,\n.app-container');
    expect(pageCss).toContain('padding: var(--page-padding, #{$page-padding})');
    expect(pageCss).not.toContain('padding: 20px');
  });
});

describe('applyAppearance', () => {
  const props: Record<string, string> = {};

  beforeEach(() => {
    Object.keys(props).forEach((key) => {
      delete props[key];
    });
    vi.stubGlobal('document', {
      documentElement: {
        style: {
          setProperty: (name: string, value: string) => {
            props[name] = value;
          }
        }
      }
    });
  });

  it('writes tokenized default page padding and row height (not 20px)', () => {
    applyAppearance('default', false);
    expect(props['--page-padding']).toBe('24px');
    expect(props['--table-row-height']).toBe('48px');
    expect(props['--card-radius']).toBe('12px');
  });

  it('writes compact padding and row height from tokens', () => {
    applyAppearance('default', true);
    expect(props['--page-padding']).toBe('12px');
    expect(props['--table-row-height']).toBe('40px');
  });
});
