import { LocationQueryRaw, RouteRecordRaw } from 'vue-router';
import i18n from '@/lang/index';
import { getNormalPath } from '@/utils/ruoyi';
import { isHttp } from '@/utils/validate';

export interface PortalMegaItem {
  path: string;
  title: string;
  icon: string;
  query?: string;
}

export interface PortalLeafTarget {
  path: string;
  query?: LocationQueryRaw;
}

export interface PortalMegaSection {
  title: string;
  icon: string;
  items: PortalMegaItem[];
}

const routeTitle = (route: RouteRecordRaw): string => String(route.meta?.title ?? '');

const routeIcon = (route: RouteRecordRaw): string => {
  const icon = String(route.meta?.icon ?? '');
  return icon && icon !== '#' ? icon : 'menu';
};

/** 轨上简要名：中文默认最多 6 字（配合双行省略标签，避免"科研经费管理"类名称信息丢失）；英文按更长截断 */
export const shortPortalTitle = (title: string, emptyFallback = String(i18n.global.t('common.menu')), max = 6): string => {
  const text = (title || '').trim();
  if (!text) return emptyFallback;
  const compact = text.replace(/模块$/, '').replace(/\s+Module$/i, '');
  const isAscii = /^[\x00-\x7F]+$/.test(compact);
  const limit = isAscii ? Math.max(max * 3, 12) : max;
  return compact.length > limit ? compact.slice(0, limit) : compact;
};

const ensureAbsPath = (p: string): string => {
  const n = getNormalPath(p || '');
  if (!n || isHttp(n) || n.startsWith('/')) return n;
  return `/${n}`;
};

/** 一级门户根（对齐 TopNav 可见一级）；统一补全 leading `/` */
export const listPortalRoots = (topbarRoutes: RouteRecordRaw[]): RouteRecordRaw[] => {
  const roots: RouteRecordRaw[] = [];
  topbarRoutes.forEach((menu) => {
    if (menu.hidden === true) return;
    let root = menu;
    if (menu.path === '/' && menu.children?.length) {
      root = menu.children[0];
    }
    roots.push({ ...root, path: ensureAbsPath(String(root.path ?? '')) });
  });
  return roots;
};

export const resolveChildPath = (parentPath: string, child: RouteRecordRaw): string => {
  if (isHttp(child.path)) return child.path;
  if (child.path.startsWith('/')) return getNormalPath(child.path);
  if (parentPath === '/') return getNormalPath('/' + child.path);
  return getNormalPath(parentPath + '/' + child.path);
};

/** 侧栏用：保留相对 path，由 SidebarItem 的 base-path=一级根 path 拼接 */
export const resolvePortalSidebarRoutes = (root: RouteRecordRaw | undefined): RouteRecordRaw[] => {
  if (!root?.children?.length) return [];
  // 深拷贝，避免污染 topbar 路由树
  return JSON.parse(JSON.stringify(root.children.filter((c) => c.hidden !== true))) as RouteRecordRaw[];
};

const toMegaItem = (absolutePath: string, route: RouteRecordRaw): PortalMegaItem => ({
  path: absolutePath,
  title: routeTitle(route),
  icon: routeIcon(route),
  query: (route as RouteRecordRaw & { query?: string }).query
});

const collectLeaves = (basePath: string, route: RouteRecordRaw, out: PortalMegaItem[]) => {
  if (route.hidden === true) return;
  const abs = resolveChildPath(basePath, route);
  const kids = (route.children || []).filter((c) => c.hidden !== true);
  if (kids.length) {
    kids.forEach((k) => collectLeaves(abs, k, out));
    return;
  }
  out.push(toMegaItem(abs, route));
};

/** 构建分类网格分区 */
export const buildMegaSections = (root: RouteRecordRaw | undefined): PortalMegaSection[] => {
  if (!root) return [];
  const children = (root.children || []).filter((c) => c.hidden !== true);
  if (!children.length) {
    if (root.path && !isHttp(root.path)) {
      return [
        {
          title: routeTitle(root) || String(i18n.global.t('common.feature')),
          icon: routeIcon(root),
          items: [toMegaItem(getNormalPath(root.path), root)]
        }
      ];
    }
    return [];
  }

  const sections: PortalMegaSection[] = [];
  const flatLeaves: PortalMegaItem[] = [];

  children.forEach((child) => {
    const childAbs = resolveChildPath(root.path, child);
    const kids = (child.children || []).filter((c) => c.hidden !== true);
    if (kids.length) {
      const items: PortalMegaItem[] = [];
      kids.forEach((k) => collectLeaves(childAbs, k, items));
      if (items.length) {
        sections.push({
          title: routeTitle(child) || '功能',
          icon: routeIcon(child),
          items
        });
      }
    } else {
      flatLeaves.push(toMegaItem(childAbs, child));
    }
  });

  if (flatLeaves.length) {
    sections.unshift({
      title: routeTitle(root) || '功能',
      icon: routeIcon(root),
      items: flatLeaves
    });
  }
  return sections;
};

/** 一级根下全部可见叶子（与应用中心网格同一套收集规则） */
export const listPortalLeaves = (root: RouteRecordRaw | undefined): PortalMegaItem[] => {
  if (!root) return [];
  return buildMegaSections(root).flatMap((section) => section.items);
};

/**
 * 仅有一个可进页面时返回该页。
 * 用于「审批管理」这类单页一级域：点轨直接进页，不再展开只有一项的二级侧栏。
 */
export const resolveSingleLeafTarget = (root: RouteRecordRaw | undefined): PortalLeafTarget | undefined => {
  const leaves = listPortalLeaves(root);
  if (leaves.length !== 1) return undefined;
  const leaf = leaves[0];
  if (!leaf.path || isHttp(leaf.path)) return undefined;
  if (!leaf.query) return { path: leaf.path };
  try {
    const parsed = typeof leaf.query === 'string' ? JSON.parse(leaf.query) : leaf.query;
    if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
      return { path: leaf.path, query: parsed as LocationQueryRaw };
    }
  } catch {
    // 菜单 query 非法时仍进页面，忽略 query
  }
  return { path: leaf.path };
};

/** 根据当前路径匹配一级根 */
export const matchPortalRootPath = (path: string, roots: RouteRecordRaw[]): string => {
  if (!path || !roots.length) return roots[0]?.path || '';
  if (path === '/index' || path === '/') {
    const home = roots.find((r) => r.path === '/index' || r.path === 'index');
    return home?.path || roots[0].path;
  }
  const normalized = getNormalPath(path);
  let best = '';
  let bestLen = -1;
  roots.forEach((root) => {
    const rp = getNormalPath(root.path);
    if (!rp || rp === '/') return;
    if (normalized === rp || normalized.startsWith(rp + '/')) {
      if (rp.length > bestLen) {
        best = root.path;
        bestLen = rp.length;
      }
    }
  });
  return best || roots[0].path;
};

export const findPortalRoot = (roots: RouteRecordRaw[], rootPath: string): RouteRecordRaw | undefined => {
  return roots.find((r) => r.path === rootPath || getNormalPath(r.path) === getNormalPath(rootPath));
};
