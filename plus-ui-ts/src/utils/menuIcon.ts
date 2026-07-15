/**
 * 侧栏菜单图标解析：
 * - 兼容 RuoYi 空图标「#」
 * - 将 Element Plus / 历史 SQL 中不存在的 icon 名映射到本地 svg
 *   （见 src/assets/icons/svg）
 */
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
  if (ICON_ALIAS[raw]) {
    return ICON_ALIAS[raw];
  }
  // 兼容 el-icon-xxx / IconXxx
  const noPrefix = raw.replace(/^el-icon-/i, '').replace(/^Icon/, '');
  if (ICON_ALIAS[noPrefix]) {
    return ICON_ALIAS[noPrefix];
  }
  return raw;
}
