import styleTokens from '@/assets/styles/variables.module.scss';

// 项目语义调色板，与 styles/_tokens.scss 语义色保持一致
// 品牌色切换时同步覆盖 Element Plus 默认语义色，保证全站语义色唯一来源
const SEMANTIC_COLORS = [
  { name: 'success', color: '#10b981' },
  { name: 'warning', color: '#f59e0b' },
  // Element Plus 中 danger 与 error 双变量同值（el-button type="danger" 读 error）
  { name: 'danger', color: '#ef4444' },
  { name: 'error', color: '#ef4444' },
  { name: 'info', color: '#6366f1' }
] as const;

// 间距/行高与 _tokens.scss :export 对齐（CSS 模块编译期取值，避免再写 20px 回退）
const PAGE_PADDING = styleTokens.pagePadding || '24px';
const PAGE_PADDING_COMPACT = styleTokens.pagePaddingCompact || '12px';
const TABLE_ROW_HEIGHT = styleTokens.tableRowHeight || '48px';
const TABLE_ROW_HEIGHT_COMPACT = styleTokens.tableRowHeightCompact || '40px';

// 处理主题样式：同步 Element Plus 主色、语义色与品牌 Token
export const handleThemeStyle = (theme: string) => {
  setColorScale('--el-color-primary', theme);
  document.documentElement.style.setProperty('--brand-primary', theme);
  // 品牌渐变跟随主题色：主色 → 提亮 15% 的同系色
  document.documentElement.style.setProperty('--brand-gradient', `linear-gradient(135deg, ${theme} 0%, ${getLightColor(theme, 0.15)} 100%)`);
  for (const { name, color } of SEMANTIC_COLORS) {
    setColorScale(`--el-color-${name}`, color);
    document.documentElement.style.setProperty(`--semantic-${name}`, color);
  }
};

// 主按钮品牌渐变开关（body.gradient-btn 挂/卸）
export const applyGradientButton = (enabled: boolean) => {
  document.body.classList.toggle('gradient-btn', enabled);
};

// 写入单个颜色及其 light-1~9 / dark-1~9 完整色阶
const setColorScale = (varName: string, color: string) => {
  document.documentElement.style.setProperty(varName, color);
  for (let i = 1; i <= 9; i++) {
    document.documentElement.style.setProperty(`${varName}-light-${i}`, `${getLightColor(color, i / 10)}`);
  }
  for (let i = 1; i <= 9; i++) {
    document.documentElement.style.setProperty(`${varName}-dark-${i}`, `${getDarkColor(color, i / 10)}`);
  }
};

// 读取运行时 CSS 变量（供 ECharts 等 JS 场景跟随主题，暗黑/换肤自动生效）
export const getCssVar = (name: string, fallback: string = ''): string => {
  const value = getComputedStyle(document.documentElement).getPropertyValue(name).trim();
  return value || fallback;
};

// 圆角档位：映射 --card-radius / --btn-radius / --input-radius
const RADIUS_PRESETS = {
  square: { card: '4px', btn: '4px', input: '4px' },
  default: { card: '12px', btn: '8px', input: '6px' },
  round: { card: '16px', btn: '999px', input: '12px' }
} as const;

export type RadiusLevel = keyof typeof RADIUS_PRESETS;

// 应用圆角档位与紧凑模式（布局设置抽屉调节，即时生效并随 layout-setting 持久化）
export const applyAppearance = (radiusLevel: RadiusLevel = 'default', compactMode: boolean = false) => {
  const radius = RADIUS_PRESETS[radiusLevel] ?? RADIUS_PRESETS.default;
  const root = document.documentElement.style;
  root.setProperty('--card-radius', radius.card);
  root.setProperty('--btn-radius', radius.btn);
  root.setProperty('--input-radius', radius.input);
  root.setProperty('--page-padding', compactMode ? PAGE_PADDING_COMPACT : PAGE_PADDING);
  root.setProperty('--table-row-height', compactMode ? TABLE_ROW_HEIGHT_COMPACT : TABLE_ROW_HEIGHT);
};

// hex颜色转rgb颜色
export const hexToRgb = (str: string): string[] => {
  str = str.replace('#', '');
  const hexs = str.match(/../g);
  for (let i = 0; i < 3; i++) {
    if (hexs) {
      hexs[i] = String(parseInt(hexs[i], 16));
    }
  }
  return hexs ? hexs : [];
};

// hex 颜色转 rgba 字符串（ECharts 渐变面积等需要带透明度的颜色）
export const hexToRgba = (hex: string, alpha: number): string => {
  const [r, g, b] = hexToRgb(hex);
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
};

// rgb颜色转Hex颜色
export const rgbToHex = (r: string, g: string, b: string) => {
  const hexs = [Number(r).toString(16), Number(g).toString(16), Number(b).toString(16)];
  for (let i = 0; i < 3; i++) {
    if (hexs[i].length == 1) {
      hexs[i] = `0${hexs[i]}`;
    }
  }
  return `#${hexs.join('')}`;
};

// 变浅颜色值
export const getLightColor = (color: string, level: number) => {
  const rgb = hexToRgb(color);
  for (let i = 0; i < 3; i++) {
    const s = (255 - Number(rgb[i])) * level + Number(rgb[i]);
    rgb[i] = String(Math.floor(s));
  }
  return rgbToHex(rgb[0], rgb[1], rgb[2]);
};

// 变深颜色值
export const getDarkColor = (color: string, level: number) => {
  const rgb = hexToRgb(color);
  for (let i = 0; i < 3; i++) {
    rgb[i] = String(Math.floor(Number(rgb[i]) * (1 - level)));
  }
  return rgbToHex(rgb[0], rgb[1], rgb[2]);
};
