<template>
  <div class="login">
    <div class="login-overlay"></div>
    <div class="login-layout">
      <div class="login-brand">
        <div class="brand-badge">insights</div>
        <h2 class="brand-title">{{ proxy.$t('login.brandTitle') }}</h2>
        <p class="brand-desc">{{ proxy.$t('login.brandDesc') }}</p>
        <div class="brand-note">
          <div class="brand-edition">{{ proxy.$t('login.brandEdition') }}</div>
          <div class="brand-line">{{ proxy.$t('login.brandLine') }}</div>
        </div>
      </div>

      <el-form ref="loginRef" :model="loginForm" :rules="loginRules" class="login-form">
        <div class="title-box">
          <div>
            <h3 class="title">{{ proxy.$t('login.pageTitle') }}</h3>
            <div class="title-desc">{{ proxy.$t('login.pageDesc') }}</div>
          </div>
          <div class="title-box-actions">
            <theme-switch />
            <lang-select />
          </div>
        </div>
        <el-form-item v-if="tenantEnabled" prop="tenantId">
          <el-select v-model="loginForm.tenantId" filterable :placeholder="proxy.$t('login.selectPlaceholder')" style="width: 100%">
            <el-option v-for="item in tenantList" :key="item.tenantId" :label="item.companyName" :value="item.tenantId"></el-option>
            <template #prefix><svg-icon icon-class="company" class="el-input__icon input-icon" /></template>
          </el-select>
        </el-form-item>
        <el-form-item prop="username">
          <el-input v-model="loginForm.username" type="text" size="large" autocomplete="username" clearable :placeholder="proxy.$t('login.username')">
            <template #prefix><svg-icon icon-class="user" class="el-input__icon input-icon" /></template>
          </el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            size="large"
            autocomplete="current-password"
            show-password
            :placeholder="proxy.$t('login.password')"
            @keyup.enter="handleLogin"
          >
            <template #prefix><svg-icon icon-class="password" class="el-input__icon input-icon" /></template>
          </el-input>
        </el-form-item>
        <div class="login-helper-row">
          <span></span>
          <el-link type="primary" :underline="false" @click="openForgotDialog">{{ proxy.$t('login.forgotPassword') }}</el-link>
        </div>
        <el-form-item v-if="captchaEnabled" prop="code">
          <el-input
            v-model="loginForm.code"
            size="large"
            auto-complete="off"
            :placeholder="proxy.$t('login.code')"
            style="width: 63%"
            @keyup.enter="handleLogin"
          >
            <template #prefix><svg-icon icon-class="validCode" class="el-input__icon input-icon" /></template>
          </el-input>
          <div class="login-code">
            <img :src="codeUrl" class="login-code-img" @click="getCode" />
          </div>
        </el-form-item>
        <el-checkbox v-model="loginForm.rememberMe" style="margin: 0 0 25px 0">{{ proxy.$t('login.rememberPassword') }}</el-checkbox>
        <el-form-item style="width: 100%">
          <el-button :loading="loading" size="large" type="primary" class="login-btn" style="width: 100%" @click.prevent="handleLogin">
            <span v-if="!loading">{{ proxy.$t('login.login') }} →</span>
            <span v-else>{{ proxy.$t('login.logging') }}</span>
          </el-button>
          <el-button v-if="register" size="large" class="secondary-action-btn" @click="goRegister">
            {{ proxy.$t('login.switchRegisterPage') }}
          </el-button>
        </el-form-item>
      </el-form>
    </div>
    <!--  底部  -->
    <div class="el-login-footer">
      <span>Copyright © 2018-2026 All Rights Reserved.</span>
    </div>

    <el-dialog v-model="forgotDialog.visible" :title="proxy.$t('login.forgotPassword')" width="500px" append-to-body destroy-on-close>
      <el-form ref="forgotRef" :model="forgotForm" :rules="forgotRules" label-width="100px">
        <el-form-item v-if="tenantEnabled" :label="proxy.$t('login.tenant')" prop="tenantId">
          <el-select v-model="forgotForm.tenantId" filterable style="width: 100%">
            <el-option v-for="item in tenantList" :key="item.tenantId" :label="item.companyName" :value="item.tenantId"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item :label="proxy.$t('login.username')" prop="username">
          <el-input v-model="forgotForm.username" clearable />
        </el-form-item>
        <el-form-item :label="proxy.$t('login.newPassword')" prop="newPassword">
          <el-input v-model="forgotForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item :label="proxy.$t('login.confirmPassword')" prop="confirmPassword">
          <el-input v-model="forgotForm.confirmPassword" type="password" show-password @keyup.enter="submitForgotPassword" />
        </el-form-item>
        <el-form-item v-if="captchaEnabled" :label="proxy.$t('login.code')" prop="code">
          <el-input v-model="forgotForm.code" style="width: 63%" />
          <div class="login-code">
            <img :src="forgotCodeUrl" class="login-code-img" @click="getForgotCode" />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="forgotLoading" type="primary" @click="submitForgotPassword">{{ proxy.$t('login.resetPassword') }}</el-button>
        <el-button @click="closeForgotDialog">{{ proxy.$t('login.cancel') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { forgotPassword, getCodeImg, getRegisterEnabled, getTenantList } from '@/api/login';
import { useUserStore } from '@/store/modules/user';
import { ForgotPasswordForm, LoginData, TenantVO } from '@/api/types';
import { resolveAuthErrorMessage } from '@/utils/authFeedback';
import { normalizeInternalRedirect } from '@/utils/securityUrl';
import { to } from 'await-to-js';
import { useI18n } from 'vue-i18n';
import ThemeSwitch from '@/components/ThemeSwitch/index.vue';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const userStore = useUserStore();
const router = useRouter();
const { t } = useI18n();

// 安全：默认账号密码仅在开发构建预填，生产构建必须留空（防默认凭据诱导登录）
const loginForm = ref<LoginData>({
  tenantId: '000000',
  username: import.meta.env.DEV ? 'admin' : '',
  password: import.meta.env.DEV ? '123456' : '',
  rememberMe: false,
  code: '',
  uuid: ''
} as LoginData);

const loginRules: ElFormRules = {
  tenantId: [{ required: true, trigger: 'blur', message: t('login.rule.tenantId.required') }],
  username: [{ required: true, trigger: 'blur', message: t('login.rule.username.required') }],
  password: [{ required: true, trigger: 'blur', message: t('login.rule.password.required') }],
  code: [{ required: true, trigger: 'change', message: t('login.rule.code.required') }]
};

const codeUrl = ref('');
const forgotCodeUrl = ref('');
const loading = ref(false);
const forgotLoading = ref(false);
// 验证码开关
const captchaEnabled = ref(true);
// 租户开关
const tenantEnabled = ref(true);

// 注册开关
const register = ref(false);
const redirect = ref('/');
const loginRef = ref<ElFormInstance>();
const forgotRef = ref<ElFormInstance>();
// 租户列表
const tenantList = ref<TenantVO[]>([]);
const forgotDialog = reactive<{ visible: boolean }>({ visible: false });
const closeForgotDialog = () => {
  forgotDialog.visible = false;
};
const forgotForm = ref<ForgotPasswordForm>({
  tenantId: '000000',
  username: '',
  newPassword: '',
  confirmPassword: '',
  code: '',
  uuid: ''
});
const equalToNewPassword = (_rule: any, value: string, callback: any) => {
  if (forgotForm.value.newPassword !== value) {
    callback(new Error(t('login.rule.confirmPassword.equalToPassword')));
  } else {
    callback();
  }
};
const forgotRules: ElFormRules = {
  tenantId: [{ required: true, trigger: 'change', message: t('login.rule.tenantId.required') }],
  username: [{ required: true, trigger: 'blur', message: t('login.rule.username.required') }],
  newPassword: [
    { required: true, trigger: 'blur', message: t('login.rule.newPassword.required') },
    { min: 5, max: 30, trigger: 'blur', message: t('login.rule.newPassword.length', { min: 5, max: 30 }) }
  ],
  confirmPassword: [
    { required: true, trigger: 'blur', message: t('login.rule.confirmPassword.required') },
    { required: true, validator: equalToNewPassword, trigger: 'blur' }
  ],
  code: [{ required: true, trigger: 'change', message: t('login.rule.code.required') }]
};

watch(
  () => router.currentRoute.value,
  (newRoute: any) => {
    redirect.value = normalizeInternalRedirect(newRoute.query?.redirect);
  },
  { immediate: true }
);

const handleLogin = () => {
  loginRef.value?.validate(async (valid: boolean, fields: any) => {
    if (valid) {
      loading.value = true;
      // “记住我”仅保存账号、租户与偏好，密码交由浏览器密码管理器处理。
      sessionStorage.removeItem('password');
      if (loginForm.value.rememberMe) {
        localStorage.setItem('tenantId', String(loginForm.value.tenantId));
        localStorage.setItem('username', String(loginForm.value.username));
        localStorage.setItem('rememberMe', 'true');
      } else {
        localStorage.removeItem('tenantId');
        localStorage.removeItem('username');
        localStorage.removeItem('rememberMe');
      }
      // 调用action的登录方法
      const [err] = await to(userStore.login(loginForm.value));
      if (!err) {
        const redirectUrl = redirect.value || '/';
        await router.push(redirectUrl);
        loading.value = false;
      } else {
        loading.value = false;
        const errMsg = resolveAuthErrorMessage('login', err, t as (key: string) => string);
        if (errMsg) {
          proxy?.$modal.msgError(errMsg);
        }
        // 重新获取验证码
        if (captchaEnabled.value) {
          await getCode();
        }
      }
    } else {
      console.log('error submit!', fields);
    }
  });
};

/**
 * 获取验证码
 */
const getCode = async () => {
  const res = await getCodeImg();
  const { data } = res;
  captchaEnabled.value = data.captchaEnabled === undefined ? true : data.captchaEnabled;
  if (captchaEnabled.value) {
    // 刷新验证码时清空输入框
    loginForm.value.code = '';
    codeUrl.value = 'data:image/gif;base64,' + data.img;
    loginForm.value.uuid = data.uuid;
  }
};

const getForgotCode = async () => {
  const res = await getCodeImg();
  const { data } = res;
  if (captchaEnabled.value) {
    forgotForm.value.code = '';
    forgotCodeUrl.value = 'data:image/gif;base64,' + data.img;
    forgotForm.value.uuid = data.uuid;
  }
};

const getLoginData = () => {
  const tenantId = localStorage.getItem('tenantId');
  const username = localStorage.getItem('username');
  // 清理旧版本遗留的明文密码，禁止从浏览器存储回填密码。
  sessionStorage.removeItem('password');
  const rememberMe = localStorage.getItem('rememberMe');
  loginForm.value = {
    tenantId: tenantId === null ? String(loginForm.value.tenantId) : tenantId,
    username: username === null ? String(loginForm.value.username) : username,
    password: String(loginForm.value.password),
    rememberMe: rememberMe === null ? false : Boolean(rememberMe)
  } as LoginData;
};

/**
 * 获取租户列表
 */
const initTenantList = async () => {
  const { data } = await getTenantList(false);
  tenantEnabled.value = data.tenantEnabled === undefined ? true : data.tenantEnabled;
  if (tenantEnabled.value) {
    tenantList.value = data.voList;
    if (tenantList.value != null && tenantList.value.length !== 0) {
      loginForm.value.tenantId = tenantList.value[0].tenantId;
      forgotForm.value.tenantId = tenantList.value[0].tenantId;
    }
  }
};

const refreshRegisterEnabled = async () => {
  const tenantId = tenantEnabled.value ? String(loginForm.value.tenantId || '') : '000000';
  const { data } = await getRegisterEnabled(tenantId);
  register.value = data === undefined ? false : !!data;
};

const openForgotDialog = async () => {
  forgotForm.value.tenantId = String(loginForm.value.tenantId || forgotForm.value.tenantId || '000000');
  forgotForm.value.username = String(loginForm.value.username || '');
  forgotForm.value.newPassword = '';
  forgotForm.value.confirmPassword = '';
  forgotForm.value.code = '';
  forgotDialog.visible = true;
  await getForgotCode();
};

const submitForgotPassword = () => {
  forgotRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    forgotLoading.value = true;
    try {
      await forgotPassword(forgotForm.value);
      proxy?.$modal.msgSuccess(t('login.resetPasswordSuccess'));
      forgotDialog.visible = false;
      forgotForm.value.newPassword = '';
      forgotForm.value.confirmPassword = '';
      forgotForm.value.code = '';
      if (captchaEnabled.value) {
        await getCode();
      }
    } catch (err) {
      const errMsg = resolveAuthErrorMessage('forgot', err, t as (key: string) => string);
      if (errMsg) {
        proxy?.$modal.msgError(errMsg);
      }
      if (captchaEnabled.value) {
        await getForgotCode();
      }
    } finally {
      forgotLoading.value = false;
    }
  });
};

const goRegister = () => {
  router.push('/register');
};

onMounted(() => {
  getCode();
  initTenantList().then(refreshRegisterEnabled);
  getLoginData();
});

watch(
  () => loginForm.value.tenantId,
  () => {
    refreshRegisterEnabled();
  }
);
</script>

<style lang="scss" scoped>
.login {
  position: relative;
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  background-image: url('../assets/images/login-background.jpg');
  background-size: cover;
  overflow: hidden;
}

// 品牌色渐变遮罩 + 装饰性光斑（替代原深蓝硬编码，与全局品牌色统一）
.login-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(120deg, rgba(23, 32, 92, 0.72) 0%, rgba(67, 97, 238, 0.52) 100%);

  &::before {
    content: '';
    position: absolute;
    top: -18%;
    right: -12%;
    width: 46vw;
    height: 46vw;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(124, 58, 237, 0.4) 0%, transparent 68%);
    pointer-events: none;
  }

  &::after {
    content: '';
    position: absolute;
    bottom: -22%;
    left: -10%;
    width: 40vw;
    height: 40vw;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(63, 140, 255, 0.35) 0%, transparent 68%);
    pointer-events: none;
  }
}

.login-layout {
  z-index: 1;
  width: min(960px, calc(100% - 40px));
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 20px;
  align-items: stretch;
}

.login-brand {
  color: #fff;
  padding: 32px;
  border-radius: calc(var(--card-radius, 12px) + 4px);
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.24);
  backdrop-filter: blur(var(--glass-blur, 12px));
  -webkit-backdrop-filter: blur(var(--glass-blur, 12px));
  box-shadow: var(--shadow-lg);
}

.brand-badge {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.2);
  font-size: 12px;
}

.brand-title {
  margin-top: 18px;
  font-size: 32px;
  line-height: 1.2;
  word-break: break-word;
}

.brand-desc {
  margin-top: 12px;
  max-width: 420px;
  color: rgba(255, 255, 255, 0.9);
  line-height: 1.5;
  word-break: break-word;
}

.brand-note {
  margin-top: 46px;
  color: rgba(255, 255, 255, 0.92);
}

.brand-edition {
  font-size: 13px;
  letter-spacing: 0.3px;
}

.brand-line {
  margin-top: 10px;
  font-size: 20px;
  font-weight: 600;
  line-height: 1.4;
  word-break: break-word;
}

.title-box {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;

  .title {
    margin: 0 0 6px 0;
    color: var(--el-color-primary, #4361ee);
    font-size: 28px;
  }

  .title-box-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
    padding-top: 4px;
  }

  :deep(.lang-select--style) {
    line-height: 0;
    color: var(--text-secondary, #64748b);
  }
}

.title-desc {
  margin-bottom: 22px;
  color: var(--text-secondary, #64748b);
  font-size: 13px;
  line-height: 1.5;
  word-break: break-word;
}

// 登录卡：玻璃拟态（模糊 + 半透明 + 高光边框），跟随圆角档位
.login-form {
  border-radius: calc(var(--card-radius, 12px) + 4px);
  background: var(--glass-bg-strong, rgba(255, 255, 255, 0.88));
  backdrop-filter: blur(var(--glass-blur, 12px)) saturate(1.5);
  -webkit-backdrop-filter: blur(var(--glass-blur, 12px)) saturate(1.5);
  border: 1px solid var(--glass-border, rgba(255, 255, 255, 0.6));
  box-shadow: var(--shadow-xl, 0 18px 48px rgba(12, 25, 82, 0.2));
  width: 100%;
  padding: 28px 28px 8px 28px;
  z-index: 1;
  transition:
    transform 0.25s ease,
    box-shadow 0.25s ease;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 24px 56px rgba(12, 25, 82, 0.28);
  }

  // 不支持 backdrop-filter 时降级为实色卡
  @supports not ((backdrop-filter: blur(1px)) or (-webkit-backdrop-filter: blur(1px))) {
    background: var(--bg-card, #fff);
  }

  .el-input {
    height: 40px;
    input {
      height: 40px;
    }
  }

  .input-icon {
    height: 39px;
    width: 14px;
    margin-left: 0px;
  }
}

// 主登录按钮：品牌渐变（跟随主题色）
.login-btn {
  background: var(--brand-gradient, linear-gradient(135deg, #4361ee 0%, #3f8cff 100%));
  border: none;
  height: 44px;
  border-radius: var(--btn-radius, 8px);
  font-weight: 600;
  transition:
    opacity var(--transition-fast, 0.2s ease),
    box-shadow var(--transition-fast, 0.2s ease);

  &:hover {
    opacity: 0.92;
    box-shadow: var(--shadow-md);
  }
}

.login-helper-row {
  margin: -6px 0 14px;
  display: flex;
  justify-content: space-between;
  font-size: 12px;
}

.secondary-action-btn {
  width: 100%;
  height: 44px;
  margin-top: 12px;
  margin-left: 0 !important;
  border-radius: var(--btn-radius, 8px);
  font-weight: 600;
  border-color: var(--border-medium, #d1d5db);
  color: var(--text-primary, #374151);
  background: transparent;
  box-sizing: border-box;
  padding: 0 16px;
}

.login-code {
  width: 33%;
  height: 40px;
  float: right;

  img {
    cursor: pointer;
    vertical-align: middle;
  }
}

.el-login-footer {
  height: 40px;
  line-height: 40px;
  position: fixed;
  bottom: 0;
  width: 100%;
  text-align: center;
  color: #fff;
  font-family: var(--font-family, #{$font-family});
  font-size: 12px;
  letter-spacing: 1px;
}

.login-code-img {
  height: 40px;
  padding-left: 12px;
}

// 暗黑模式：遮罩加深，卡片用暗色玻璃
html.dark {
  .login-overlay {
    background: linear-gradient(120deg, rgba(2, 6, 23, 0.82) 0%, rgba(30, 41, 82, 0.66) 100%);
  }

  .login-form {
    border-color: var(--glass-border, rgba(148, 163, 184, 0.14));

    &:hover {
      box-shadow: 0 24px 56px rgba(0, 0, 0, 0.5);
    }
  }

  .secondary-action-btn {
    border-color: var(--border-medium, #475569);
  }
}

@media (max-width: 991px) {
  .login {
    padding: env(safe-area-inset-top, 0) env(safe-area-inset-right, 0) env(safe-area-inset-bottom, 0) env(safe-area-inset-left, 0);
  }

  .login-layout {
    grid-template-columns: 1fr;
  }
  .login-brand {
    display: none;
  }

  .login-form {
    padding: 22px 18px 8px 18px;
  }

  .login-btn,
  .secondary-action-btn {
    min-height: 44px;
  }

  .title-box {
    .title {
      font-size: 24px;
    }
  }

  .title-desc {
    margin-bottom: 16px;
    font-size: 12px;
  }

  .login-code {
    width: 35%;
  }

  .login-code-img {
    width: 100%;
    object-fit: cover;
    padding-left: 8px;
  }
}

@media (max-width: 480px) {
  .login-layout {
    width: calc(100% - 20px);
  }

  .login-form {
    padding: 18px 14px 8px 14px;
  }

  .title-box {
    gap: 8px;
  }

  .title-box .title {
    font-size: 22px;
  }

  .login-code {
    width: 38%;
  }

  .login-code-img {
    padding-left: 6px;
  }
}
</style>
