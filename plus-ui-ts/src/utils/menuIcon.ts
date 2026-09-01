/**
 * 侧栏菜单图标解析：
 * - 兼容 RuoYi 空图标「#」
 * - 本地 svg 文件存在则优先使用（新增图标文件即生效，无需登记别名）
 * - 其余将 Element Plus / 历史 SQL 中的 icon 名映射到本地 svg
 *   （见 src/assets/icons/svg）
 */
const svgModules = import.meta.glob('../assets/icons/svg/*.svg');
const EXISTING_ICONS = new Set(
  Object.keys(svgModules)
    .map((p) => p.split('/').pop() ?? '')
    .map((name) => name.replace(/\.svg$/i, ''))
);

const ICON_ALIAS: Record<string, string> = {
  // Element Plus 风格命名 → 本地 svg
  management: 'component',
  Management: 'component',
  wallet: 'money',
  Wallet: 'money',
  WalletFilled: 'money',
  tickets: 'clipboard',
  Ticket: 'clipboard',
  dataBoard: 'chart',
  DataBoard: 'chart',
  DataAnalysis: 'chart',
  DataLine: 'chart',
  Histogram: 'chart',
  PieChart: 'chart',
  TrendCharts: 'chart',
  medal: 'star',
  Medal: 'star',
  GoldMedal: 'star',
  Trophy: 'star',
  FolderOpened: 'documentation',
  Document: 'documentation',
  DocumentChecked: 'form',
  EditPen: 'edit',
  Calendar: 'date',
  Clock: 'time',
  Timer: 'time',
  Flag: 'guide',
  Briefcase: 'peoples',
  Collection: 'list',
  CollectionTag: 'list',
  Grid: 'table',
  Operation: 'tool',
  Setting: 'system',
  Tools: 'tool',
  User: 'user',
  UserFilled: 'user',
  HomeFilled: 'dashboard',
  Odometer: 'dashboard',
  Reading: 'education',
  Coin: 'money',
  Money: 'money',
  List: 'list',
  Menu: 'list'
};

/** 规范化菜单 icon，保证始终返回可用本地 svg 名 */
export function resolveMenuIcon(icon?: string | null, fallback = 'list'): string {
  const raw = (icon || '').trim();
  if (!raw || raw === '#' || raw === 'null' || raw === 'undefined') {
    return fallback;
  }
  // 本地 svg 文件优先（新增文件即生效）
  if (EXISTING_ICONS.has(raw)) {
    return raw;
  }
  if (ICON_ALIAS[raw]) {
    return ICON_ALIAS[raw];
  }
  // 兼容 el-icon-xxx / IconXxx
  const noPrefix = raw.replace(/^el-icon-/i, '').replace(/^Icon/, '');
  if (EXISTING_ICONS.has(noPrefix)) {
    return noPrefix;
  }
  if (ICON_ALIAS[noPrefix]) {
    return ICON_ALIAS[noPrefix];
  }
  return raw;
}
