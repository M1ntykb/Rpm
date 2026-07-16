<template>
  <div v-if="!item.hidden">
    <template v-if="hasOneShowingChild(item, item.children) && (!onlyOneChild.children || onlyOneChild.noShowingChildren) && !item.alwaysShow">
      <app-link v-if="onlyOneChild.meta" :to="resolvePath(onlyOneChild.path, onlyOneChild.query)">
        <el-menu-item :index="resolvePath(onlyOneChild.path)" :class="{ 'submenu-title-noDropdown': !isNest }">
          <svg-icon class="menu-icon" :icon-class="childIcon(onlyOneChild)" />
          <template #title>
            <span class="menu-title" :title="hasTitle(menuTitle(onlyOneChild.meta.title))">{{ menuTitle(onlyOneChild.meta.title) }}</span>
          </template>
        </el-menu-item>
      </app-link>
    </template>

    <el-sub-menu v-else ref="subMenu" :index="resolvePath(item.path)" teleported class="sidebar-sub-menu">
      <template v-if="item.meta" #title>
        <svg-icon class="menu-icon" :icon-class="resolveMenuIcon(item.meta?.icon)" />
        <span class="menu-title" :title="hasTitle(menuTitle(item.meta?.title))">{{ menuTitle(item.meta?.title) }}</span>
      </template>

      <sidebar-item
        v-for="(child, index) in item.children"
        :key="child.path + index"
        :is-nest="true"
        :item="child"
        :base-path="resolvePath(item.path)"
        class="nest-menu"
      />
    </el-sub-menu>
  </div>
</template>

<script setup lang="ts">
import { isExternal } from '@/utils/validate';
import AppLink from './Link.vue';
import { getNormalPath } from '@/utils/ruoyi';
import { resolveMenuIcon } from '@/utils/menuIcon';
import { translateRouteTitle } from '@/utils/i18n';
import { useI18n } from 'vue-i18n';
import { RouteRecordRaw } from 'vue-router';

const props = defineProps({
  item: {
    type: Object as PropType<RouteRecordRaw>,
    required: true
  },
  isNest: {
    type: Boolean,
    default: false
  },
  basePath: {
    type: String,
    default: ''
  }
});

const { locale } = useI18n();
const menuTitle = (title: unknown): string => {
  void locale.value;
  return translateRouteTitle(title == null ? '' : String(title));
};

const childIcon = (child: RouteRecordRaw) => {
  return resolveMenuIcon(child.meta?.icon || props.item.meta?.icon);
};

const onlyOneChild = ref<any>({});

const hasOneShowingChild = (parent: RouteRecordRaw, children?: RouteRecordRaw[]) => {
  if (!children) {
    children = [];
  }
  const showingChildren = children.filter((item) => {
    if (item.hidden) {
      return false;
    }
    onlyOneChild.value = item;
    return true;
  });

  if (showingChildren.length === 1) {
    return true;
  }

  if (showingChildren.length === 0) {
    // 叶子：用自身 path 与父级 base 拼接（勿置空，否则三级菜单会丢中间段）
    onlyOneChild.value = { ...parent, path: parent.path, noShowingChildren: true };
    return true;
  }

  return false;
};

const joinMenuPath = (base: string, routePath: string): string => {
  if (routePath == null || routePath === '') {
    return ensureAbs(base);
  }
  if (isExternal(routePath)) {
    return routePath;
  }
  // 已是绝对路径则不再拼接 base，避免 /rpm + /rpm/x 重复
  if (routePath.startsWith('/')) {
    return getNormalPath(routePath);
  }
  if (!base) {
    return ensureAbs(routePath);
  }
  if (isExternal(base)) {
    return base;
  }
  return ensureAbs(getNormalPath(`${base}/${routePath}`));
};

const ensureAbs = (p: string): string => {
  const n = getNormalPath(p || '');
  if (!n || isExternal(n) || n.startsWith('/')) {
    return n;
  }
  return `/${n}`;
};

const resolvePath = (routePath: string, routeQuery?: string): any => {
  if (isExternal(routePath)) {
    return routePath;
  }
  if (isExternal(props.basePath as string)) {
    return props.basePath;
  }
  // noShowingChildren 且 path 已是完整绝对路径时直接用
  const full = joinMenuPath(props.basePath as string, routePath ?? '');
  if (routeQuery) {
    const query = JSON.parse(routeQuery);
    return { path: full, query: query };
  }
  return full;
};

const hasTitle = (title: string | undefined): string => {
  if (!title || title.length <= 5) {
    return '';
  }
  return title;
};
</script>
