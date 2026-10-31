import i18n from '@/lang/index';

const ERROR_KEYS: Record<string, string> = {
  '401': 'http.authFailed',
  '403': 'http.noPermission',
  '404': 'http.resourceMissing',
  default: 'http.defaultError'
};

/** 读取时按当前界面语言翻译，避免模块加载时写死中文。 */
export const errorCode: Record<string, string> = new Proxy({} as Record<string, string>, {
  get(_target, prop) {
    if (typeof prop !== 'string') {
      return undefined;
    }
    const key = ERROR_KEYS[prop];
    return key ? String(i18n.global.t(key)) : undefined;
  },
  has(_target, prop) {
    return typeof prop === 'string' && Object.prototype.hasOwnProperty.call(ERROR_KEYS, prop);
  }
});

export default errorCode;
