type AuthScene = 'login' | 'forgot' | 'register';

export const extractErrorText = (err: any): string => {
  if (!err) return '';
  if (typeof err === 'string') return err;
  return err?.response?.data?.msg || err?.message || '';
};

/**
 * 认证类页面错误提示统一映射
 */
export const resolveAuthErrorMessage = (scene: AuthScene, err: any, t: (key: string) => string): string => {
  const raw = extractErrorText(err);
  if (!raw || raw === 'error') return '';

  if (raw.includes('验证码') || raw.toLowerCase().includes('captcha')) {
    return scene === 'register' ? t('register.error.captchaInvalid') : t('login.error.captchaInvalid');
  }

  if (raw.includes('用户不存在') || raw.includes('user.not.exists')) {
    if (scene === 'forgot') return t('login.error.userNotExistsForReset');
    return t('login.error.userNotExists');
  }

  if (raw.includes('密码输入不一致')) {
    return t('login.error.passwordNotMatch');
  }

  if (raw.includes('用户名已存在') || raw.includes('already exists')) {
    return t('register.error.userExists');
  }

  if (raw.includes('当前系统没有开启注册功能') || raw.includes('未开启注册')) {
    return t('register.registerDisabled');
  }

  if (raw.includes('租户') && (raw.includes('停用') || raw.includes('过期') || raw.includes('不存在'))) {
    return scene === 'register' ? t('register.error.tenantInvalid') : t('login.error.tenantInvalid');
  }

  return raw;
};
