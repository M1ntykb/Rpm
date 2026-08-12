import { to } from 'await-to-js';
import { clearSessionState, markSessionAuthenticated } from '@/utils/auth';
import { login as loginApi, logout as logoutApi, getInfo as getUserInfo } from '@/api/login';
import { LoginData } from '@/api/types';
import defAva from '@/assets/images/profile.jpg';
import { resolveMediaUrl } from '@/utils/mediaUrl';
import { defineStore } from 'pinia';
import { ref } from 'vue';

export const useUserStore = defineStore('user', () => {
  const authenticated = ref(false);
  const sessionChecked = ref(false);
  const name = ref('');
  const nickname = ref('');
  const userId = ref<string | number>('');
  /** 主组织（申报等场景默认承担组织） */
  const deptId = ref<string | number | undefined>(undefined);
  /** 主 + 兼职组织 ID（申报承担组织可选范围） */
  const deptIds = ref<Array<string | number>>([]);
  /** 担任组织负责人的组织 ID */
  const leaderDeptIds = ref<Array<string | number>>([]);
  const deptName = ref('');
  const tenantId = ref<string>('');
  const avatar = ref('');
  const roles = ref<Array<string>>([]); // 用户角色编码集合 → 判断路由权限
  const permissions = ref<Array<string>>([]); // 用户权限编码集合 → 判断按钮权限

  const clearLocalSession = () => {
    authenticated.value = false;
    sessionChecked.value = true;
    name.value = '';
    nickname.value = '';
    userId.value = '';
    avatar.value = '';
    roles.value = [];
    permissions.value = [];
    deptId.value = undefined;
    deptIds.value = [];
    leaderDeptIds.value = [];
    deptName.value = '';
    tenantId.value = '';
    clearSessionState();
    // 安全：清除旧版本遗留的明文密码，防止共享电脑上的下一位使用者读取。
    sessionStorage.removeItem('password');
  };

  /** 使用服务端下发的 HttpOnly Cookie 建立 Web 会话，不在浏览器存储访问令牌。 */
  const login = async (userInfo: LoginData): Promise<void> => {
    const [err, res] = await to(loginApi(userInfo));
    if (res) {
      authenticated.value = true;
      sessionChecked.value = true;
      markSessionAuthenticated();
      return Promise.resolve();
    }
    clearLocalSession();
    return Promise.reject(err);
  };

  // 获取用户信息，同时用于页面刷新后探测 HttpOnly Cookie 会话。
  const getInfo = async (): Promise<void> => {
    const [err, res] = await to(getUserInfo());
    sessionChecked.value = true;
    if (res) {
      const data = res.data;
      const user = data.user;
      const profile = user.avatar == '' || user.avatar == null ? defAva : resolveMediaUrl(user.avatar);

      if (data.roles && data.roles.length > 0) {
        // 验证返回的roles是否是一个非空数组
        roles.value = data.roles;
        permissions.value = data.permissions;
      } else {
        roles.value = ['ROLE_DEFAULT'];
      }
      name.value = user.userName;
      nickname.value = user.nickName;
      avatar.value = profile;
      userId.value = user.userId;
      deptId.value = user.deptId;
      deptIds.value = user.deptIds?.length ? [...user.deptIds] : user.deptId != null && user.deptId !== ('' as any) ? [user.deptId] : [];
      leaderDeptIds.value = user.leaderDeptIds?.length ? [...user.leaderDeptIds] : [];
      deptName.value = user.deptName ?? '';
      tenantId.value = user.tenantId;
      authenticated.value = true;
      markSessionAuthenticated();
      return Promise.resolve();
    }
    clearLocalSession();
    return Promise.reject(err);
  };

  // 注销；即使服务端会话已经失效，也必须清理本地状态。
  const logout = async (): Promise<void> => {
    try {
      await logoutApi();
    } finally {
      clearLocalSession();
    }
  };

  const setAvatar = (value: string) => {
    avatar.value = value ? resolveMediaUrl(value) : defAva;
  };

  /** 头像加载失败时回退默认图（如手机无法访问本机 MinIO） */
  const useDefaultAvatar = () => {
    avatar.value = defAva;
  };

  /** MinIO 预签名 URL 过期时，重新拉取用户信息以刷新头像地址 */
  const refreshAvatar = async (): Promise<void> => {
    await getInfo();
  };

  return {
    userId,
    deptId,
    deptIds,
    leaderDeptIds,
    deptName,
    tenantId,
    authenticated,
    sessionChecked,
    name,
    nickname,
    avatar,
    roles,
    permissions,
    login,
    getInfo,
    logout,
    clearLocalSession,
    setAvatar,
    useDefaultAvatar,
    refreshAvatar
  };
});
