import { defineStore } from 'pinia';
import router, { constantRoutes, dynamicRoutes } from '@/router';
import store from '@/store';
import { getRouters } from '@/api/menu';
import auth from '@/plugins/auth';
import { RouteRecordRaw } from 'vue-router';
import Layout from '@/layout/index.vue';
import ParentView from '@/components/ParentView/index.vue';
import InnerLink from '@/layout/components/InnerLink/index.vue';
import { ref } from 'vue';
import { createCustomNameComponent } from '@/utils/createCustomNameComponent';

// 匹配views里面所有的.vue文件
const modules = import.meta.glob('./../../views/**/*.vue');

const PRIORITY_MENU_TITLES = ['科研管理模块', '科研管理', '我的任务模块', '我的任务'];
const BRAND_MENU_KEYWORDS = ['plus-doc', 'dromara', 'github.com', 'gitee.com', 'ruoyi-vue-plus'];

const routeTitle = (route: RouteRecordRaw): string => {
  return String((route.meta as Record<string, unknown> | undefined)?.title ?? '');
};

const isBrandMenuRoute = (route: RouteRecordRaw): boolean => {
  const title = routeTitle(route);
  const path = String(route.path ?? '').toLowerCase();
  const component = String(route.component ?? '');
  if (title.includes('项目文档') || title.includes('官网') || title.includes('RuoYi')) {
    return true;
  }
  if (component === 'InnerLink' && BRAND_MENU_KEYWORDS.some((keyword) => path.includes(keyword))) {
    return true;
  }
  return BRAND_MENU_KEYWORDS.some((keyword) => path.includes(keyword));
};

const removeBrandMenuRoutes = (routes: RouteRecordRaw[]): RouteRecordRaw[] => {
  return routes
    .filter((route) => !isBrandMenuRoute(route))
    .map((route) => {
      if (route.children?.length) {
        route.children = removeBrandMenuRoutes(route.children);
      }
      return route;
    });
};

/** 内置演示「测试菜单」（sys_menu path=demo），不展示在侧栏与动态路由中 */
const isDemoMenuRoute = (route: RouteRecordRaw): boolean => {
  const title = routeTitle(route);
  if (title.includes('测试菜单')) {
    return true;
  }
  const raw = String(route.path ?? '').replace(/^\//, '');
  const firstSeg = raw.split('/')[0]?.toLowerCase() ?? '';
  return firstSeg === 'demo';
};

const removeDemoMenuRoutes = (routes: RouteRecordRaw[]): RouteRecordRaw[] => {
  return routes
    .filter((route) => !isDemoMenuRoute(route))
    .map((route) => {
      if (route.children?.length) {
        route.children = removeDemoMenuRoutes(route.children);
      }
      return route;
    });
};

const prioritizeResearchRoutes = (routes: RouteRecordRaw[]): RouteRecordRaw[] => {
  const prioritized: RouteRecordRaw[] = [];
  const rest: RouteRecordRaw[] = [];
  routes.forEach((route) => {
    const title = routeTitle(route);
    const path = String(route.path ?? '').toLowerCase();
    const isResearchRoute =
      PRIORITY_MENU_TITLES.includes(title) ||
      path.startsWith('/rpm') ||
      path.includes('/rpm/') ||
      path.startsWith('/rpmapproval');
    if (isResearchRoute) {
      prioritized.push(route);
    } else {
      rest.push(route);
    }
  });
  return [...prioritized, ...rest];
};
export const usePermissionStore = defineStore('permission', () => {
  const routes = ref<RouteRecordRaw[]>([]);
  const addRoutes = ref<RouteRecordRaw[]>([]);
  const defaultRoutes = ref<RouteRecordRaw[]>([]);
  const topbarRouters = ref<RouteRecordRaw[]>([]);
  const sidebarRouters = ref<RouteRecordRaw[]>([]);

  const getRoutes = (): RouteRecordRaw[] => {
    return routes.value as RouteRecordRaw[];
  };
  const getDefaultRoutes = (): RouteRecordRaw[] => {
    return defaultRoutes.value as RouteRecordRaw[];
  };
  const getSidebarRoutes = (): RouteRecordRaw[] => {
    return sidebarRouters.value as RouteRecordRaw[];
  };
  const getTopbarRoutes = (): RouteRecordRaw[] => {
    return topbarRouters.value as RouteRecordRaw[];
  };

  const setRoutes = (newRoutes: RouteRecordRaw[]): void => {
    addRoutes.value = newRoutes;
    routes.value = constantRoutes.concat(newRoutes);
  };
  const setDefaultRoutes = (routes: RouteRecordRaw[]): void => {
    defaultRoutes.value = constantRoutes.concat(routes);
  };
  const setTopbarRoutes = (routes: RouteRecordRaw[]): void => {
    topbarRouters.value = routes;
  };
  const setSidebarRouters = (routes: RouteRecordRaw[]): void => {
    sidebarRouters.value = routes;
  };
  const generateRoutes = async (): Promise<RouteRecordRaw[]> => {
    const res = await getRouters();
    const { data } = res;
    const sdata = JSON.parse(JSON.stringify(data));
    const rdata = JSON.parse(JSON.stringify(data));
    const defaultData = JSON.parse(JSON.stringify(data));
    const sidebarRoutes = prioritizeResearchRoutes(
      removeDemoMenuRoutes(removeBrandMenuRoutes(filterAsyncRouter(sdata)))
    );
    const rewriteRoutes = removeDemoMenuRoutes(filterAsyncRouter(rdata, undefined, true));
    const defaultRoutes = removeDemoMenuRoutes(filterAsyncRouter(defaultData));
    const asyncRoutes = filterDynamicRoutes(dynamicRoutes);
    asyncRoutes.forEach((route) => {
      router.addRoute(route);
    });
    setRoutes(rewriteRoutes);
    setSidebarRouters(constantRoutes.concat(sidebarRoutes));
    setDefaultRoutes(sidebarRoutes);
    setTopbarRoutes(defaultRoutes);
    // 路由name重复检查
    duplicateRouteChecker(asyncRoutes, sidebarRoutes);
    return new Promise<RouteRecordRaw[]>((resolve) => resolve(rewriteRoutes));
  };

  /**
   * 遍历后台传来的路由字符串，转换为组件对象
   * @param asyncRouterMap 后台传来的路由字符串
   * @param lastRouter 上一级路由
   * @param type 是否是重写路由
   */
  const filterAsyncRouter = (asyncRouterMap: RouteRecordRaw[], lastRouter?: RouteRecordRaw, type = false): RouteRecordRaw[] => {
    return asyncRouterMap.filter((route) => {
      if (type && route.children) {
        route.children = filterChildren(route.children, undefined);
      }
      // Layout ParentView 组件特殊处理
      if (route.component?.toString() === 'Layout') {
        route.component = Layout;
      } else if (route.component?.toString() === 'ParentView') {
        route.component = ParentView;
      } else if (route.component?.toString() === 'InnerLink') {
        route.component = InnerLink;
      } else {
        route.component = loadView(route.component, route.name as string);
      }
      if (route.children != null && route.children && route.children.length) {
        route.children = filterAsyncRouter(route.children, route, type);
        // 后端目录菜单使用 redirect=noRedirect 仅用于面包屑不可点；若保留该字面值，访问父路径（如 /task）时
        // 会重定向到无效子路径，子级 router-view 无匹配组件，主区域白屏。改为默认进入第一个可见子菜单。
        if (route.redirect === 'noRedirect' && route.children.length) {
          route.redirect = route.children[0].path as string;
        }
      } else {
        delete route.children;
        delete route.redirect;
      }
      return true;
    });
  };
  const filterChildren = (childrenMap: RouteRecordRaw[], lastRouter?: RouteRecordRaw): RouteRecordRaw[] => {
    let children: RouteRecordRaw[] = [];
    childrenMap.forEach((el) => {
      el.path = lastRouter ? lastRouter.path + '/' + el.path : el.path;
      if (el.children && el.children.length && el.component?.toString() === 'ParentView') {
        children = children.concat(filterChildren(el.children, el));
      } else {
        children.push(el);
      }
    });
    return children;
  };
  return {
    routes,
    topbarRouters,
    sidebarRouters,
    defaultRoutes,

    getRoutes,
    getDefaultRoutes,
    getSidebarRoutes,
    getTopbarRoutes,

    setRoutes,
    generateRoutes,
    setSidebarRouters
  };
});

// 动态路由遍历，验证是否具备权限
export const filterDynamicRoutes = (routes: RouteRecordRaw[]) => {
  const res: RouteRecordRaw[] = [];
  routes.forEach((route) => {
    if (route.permissions) {
      if (auth.hasPermiOr(route.permissions)) {
        res.push(route);
      }
    } else if (route.roles) {
      if (auth.hasRoleOr(route.roles)) {
        res.push(route);
      }
    }
  });
  return res;
};

export const loadView = (view: any, name: string) => {
  let res;
  for (const path in modules) {
    const viewsIndex = path.indexOf('/views/');
    let dir = path.substring(viewsIndex + 7);
    dir = dir.substring(0, dir.lastIndexOf('.vue'));
    if (dir === view) {
      res = createCustomNameComponent(modules[path], { name });
      return res;
    }
  }
  return res;
};

// 非setup
export const usePermissionStoreHook = () => {
  return usePermissionStore(store);
};

interface Route {
  name?: string | symbol;
  path: string;
  children?: Route[];
}

/**
 * 检查路由name是否重复
 * @param localRoutes 本地路由
 * @param routes 动态路由
 */
function duplicateRouteChecker(localRoutes: Route[], routes: Route[]) {
  // 展平
  function flatRoutes(routes: Route[]) {
    const res: Route[] = [];
    routes.forEach((route) => {
      if (route.children) {
        res.push(...flatRoutes(route.children));
      } else {
        res.push(route);
      }
    });
    return res;
  }

  const allRoutes = flatRoutes([...localRoutes, ...routes]);

  const nameList: string[] = [];
  allRoutes.forEach((route) => {
    const name = route.name.toString();
    if (name && nameList.includes(name)) {
      const message = `路由名称: [${name}] 重复, 会造成 404`;
      console.error(message);
      ElNotification({
        title: '路由名称重复',
        message,
        type: 'error'
      });
      return;
    }
    nameList.push(route.name.toString());
  });
}
