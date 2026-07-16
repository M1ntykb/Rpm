// translate router.meta.title, be used in breadcrumb sidebar tagsview
import i18n from '@/lang/index';

/**
 * 获取国际化路由标题；语言包无对应 key 时回退原始 menuName（通常为中文）
 * @param title 路由名称 / 后端 menuName
 * @returns {string}
 */
export const translateRouteTitle = (title?: string | null): string => {
  if (title == null || title === '') {
    return '';
  }
  const key = 'route.' + title;
  if (i18n.global.te(key)) {
    return String(i18n.global.t(key));
  }
  return title;
};
