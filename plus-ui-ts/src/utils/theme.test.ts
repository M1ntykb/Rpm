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
    expect(tokenValue(source, 'font-family')).toContain('Inter');
    expect(tokenValue(source, 'font-family')).toContain('PingFang SC');
    expect(tokenValue(source, 'font-family')).not.toContain('HarmonyOS');
    expect(tokenValue(source, 'font-family')).not.toContain('MiSans');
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
    expect(cssVars).toContain('--font-family: #{$font-family}');
    expect(cssVars).toContain('--el-font-family: var(--font-family)');
    expect(pageCss.replace(/\r\n/g, '\n')).toContain('.page-container,\n.app-container');
    expect(pageCss).toContain('padding: var(--page-padding, #{$page-padding})');
    expect(pageCss).not.toContain('padding: 20px');
  });

  it('keeps dashboard and uno on the same Inter + CJK stack', () => {
    const dashboard = readFileSync(resolve(__dirname, '../views/index.vue'), 'utf8');
    const uno = readFileSync(resolve(__dirname, '../../uno.config.ts'), 'utf8');
    const globalCss = readFileSync(resolve(__dirname, '../assets/styles/index.scss'), 'utf8');
    expect(dashboard).not.toContain('HarmonyOS');
    expect(dashboard).not.toContain('MiSans');
    expect(globalCss).toContain('font-family: var(--font-family, #{$font-family})');
    expect(uno).toContain("sans: 'Inter:400,500,600,700'");
  });

  it('adopts Page primitives on the two benchmark CRUD pages', () => {
    const userPage = readFileSync(resolve(__dirname, '../views/system/user/index.vue'), 'utf8');
    const planPage = readFileSync(resolve(__dirname, '../views/rpm/apply/plan/index.vue'), 'utf8');
    for (const source of [userPage, planPage]) {
      expect(source).toContain('<page-container>');
      expect(source).toContain('<search-panel');
      expect(source).toContain('<action-bar>');
      expect(source).toContain('<empty-state');
      expect(source).not.toContain('queryFormRef');
      expect(source).not.toContain('<el-form ref="queryFormRef"');
    }
    expect(userPage).toContain('v-has-permi="[\'system:user:add\']"');
    expect(planPage).toContain('v-hasPermi="[\'rpm:plan:add\']"');
    expect(planPage).toContain('<feature-hint');
    expect(userPage).toContain('MobileDataCard');
    expect(planPage).toContain('MobileDataCard');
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
