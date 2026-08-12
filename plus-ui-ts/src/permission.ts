import { to as tos } from 'await-to-js';
import router from './router';
import NProgress from 'nprogress';
import 'nprogress/nprogress.css';
import { isHttp, isPathMatch } from '@/utils/validate';
import { isRelogin } from '@/utils/request';
import { useUserStore } from '@/store/modules/user';
import { useSettingsStore } from '@/store/modules/settings';
import { usePermissionStore } from '@/store/modules/permission';
import { ElMessage } from 'element-plus/es';

NProgress.configure({ showSpinner: false });
const whiteList = ['/login', '/register', '/register*', '/register/*'];

const isWhiteList = (path: string) => {
  return whiteList.some((pattern) => isPathMatch(pattern, path));
};

const installAccessRoutes = async () => {
  const accessRoutes = await usePermissionStore().generateRoutes();
  accessRoutes.forEach((route) => {
    if (!isHttp(route.path)) {
      router.addRoute(route);
    }
  });
};

router.beforeEach(async (to, from, next) => {
  NProgress.start();
  const userStore = useUserStore();
  to.meta.title && useSettingsStore().setTitle(to.meta.title as string);

  // HttpOnly Cookie 无法由脚本读取；页面刷新后通过 getInfo 探测服务端会话。
  if (userStore.roles.length === 0 && !userStore.sessionChecked) {
    isRelogin.show = true;
    const [err] = await tos(userStore.getInfo());
    isRelogin.show = false;
    if (!err) {
      await installAccessRoutes();
      if (to.path === '/login') {
        next({ path: '/' });
      } else if (isWhiteList(to.path)) {
        next();
      } else {
        // @ts-expect-error hack方法 确保addRoute已完成
        next({ path: to.path, replace: true, params: to.params, query: to.query, hash: to.hash, name: to.name as string });
      }
      return;
    }
  }

  if (userStore.authenticated) {
    if (to.path === '/login') {
      next({ path: '/' });
    } else if (isWhiteList(to.path)) {
      next();
    } else if (userStore.roles.length === 0) {
      // 登录后首次跳转时加载用户信息与动态路由。
      isRelogin.show = true;
      const [err] = await tos(userStore.getInfo());
      isRelogin.show = false;
      if (err) {
        userStore.clearLocalSession();
        ElMessage.error(err);
        const redirect = encodeURIComponent(to.fullPath || '/');
        next(`/login?redirect=${redirect}`);
      } else {
        await installAccessRoutes();
        // @ts-expect-error hack方法 确保addRoute已完成
        next({ path: to.path, replace: true, params: to.params, query: to.query, hash: to.hash, name: to.name as string });
      }
    } else {
      next();
    }
  } else if (isWhiteList(to.path)) {
    next();
  } else {
    const redirect = encodeURIComponent(to.fullPath || '/');
    next(`/login?redirect=${redirect}`);
  }
});

router.afterEach(() => {
  NProgress.done();
});
