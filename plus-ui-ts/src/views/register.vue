<template>
  <div class="register">
    <div class="register-overlay"></div>
    <div class="register-layout">
      <div class="register-brand">
        <div class="brand-badge">insights</div>
        <h2 class="brand-title">{{ proxy.$t('register.brandTitle') }}</h2>
        <p class="brand-desc">{{ proxy.$t('register.brandDesc') }}</p>
        <div class="brand-note">
          <div class="brand-edition">{{ proxy.$t('register.brandEdition') }}</div>
          <div class="brand-line">{{ proxy.$t('register.brandLine') }}</div>
        </div>
      </div>

      <el-form ref="registerRef" :model="registerForm" :rules="registerRules" class="register-form">
        <div class="title-box">
          <div>
            <h3 class="title">{{ proxy.$t('register.pageTitle') }}</h3>
            <div class="title-desc">{{ proxy.$t('register.pageDesc') }}</div>
          </div>
          <div class="title-box-actions">
            <theme-switch />
            <lang-select />
          </div>
        </div>

        <el-form-item v-if="tenantEnabled" prop="tenantId">
          <el-select v-model="registerForm.tenantId" filterable :placeholder="proxy.$t('register.selectPlaceholder')" style="width: 100%">
            <el-option v-for="item in tenantList" :key="item.tenantId" :label="item.companyName" :value="item.tenantId"> </el-option>
            <template #prefix><svg-icon icon-class="company" class="el-input__icon input-icon" /></template>
          </el-select>
        </el-form-item>

        <el-form-item prop="username">
          <el-input
            v-model="registerForm.username"
            type="text"
            size="large"
            auto-complete="off"
            clearable
            :placeholder="proxy.$t('register.username')"
          >
            <template #prefix><svg-icon icon-class="user" class="el-input__icon input-icon" /></template>
          </el-input>
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            v-model="registerForm.password"
            type="password"
            size="large"
            auto-complete="off"
            show-password
            :placeholder="proxy.$t('register.password')"
            @keyup.enter="handleRegister"
          >
            <template #prefix><svg-icon icon-class="password" class="el-input__icon input-icon" /></template>
          </el-input>
        </el-form-item>

        <el-form-item prop="confirmPassword">
          <el-input
            v-model="registerForm.confirmPassword"
            type="password"
            size="large"
            auto-complete="off"
            show-password
            :placeholder="proxy.$t('register.confirmPassword')"
            @keyup.enter="handleRegister"
          >
            <template #prefix><svg-icon icon-class="password" class="el-input__icon input-icon" /></template>
          </el-input>
        </el-form-item>

        <el-form-item v-if="captchaEnabled" prop="code">
          <el-input
            v-model="registerForm.code"
            size="large"
            auto-complete="off"
            :placeholder="proxy.$t('register.code')"
            style="width: 63%"
            @keyup.enter="handleRegister"
          >
            <template #prefix><svg-icon icon-class="validCode" class="el-input__icon input-icon" /></template>
          </el-input>
          <div class="register-code">
            <img :src="codeUrl" class="register-code-img" @click="getCode" />
          </div>
        </el-form-item>

        <el-form-item style="width: 100%">
          <el-alert v-if="!registerEnabled" type="warning" :closable="false" show-icon class="mb-2" :title="proxy.$t('register.registerDisabled')" />
          <el-button
            :loading="loading"
            :disabled="!registerEnabled"
            size="large"
            type="primary"
            class="register-btn"
            style="width: 100%"
            @click.prevent="handleRegister"
          >
            <span v-if="!loading">{{ proxy.$t('register.register') }} →</span>
            <span v-else>{{ proxy.$t('register.registering') }}</span>
          </el-button>
          <div class="helper-row">
            <span></span>
            <router-link class="link-type" :to="'/login'">{{ proxy.$t('register.switchLoginPage') }}</router-link>
          </div>
        </el-form-item>
      </el-form>
    </div>

    <!--  底部  -->
    <div class="el-register-footer">
      <span>Copyright © 2018-2026 All Rights Reserved.</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { getCodeImg, getRegisterEnabled, register, getTenantList } from '@/api/login';
import { RegisterForm, TenantVO } from '@/api/types';
import { resolveAuthErrorMessage } from '@/utils/authFeedback';
import { to } from 'await-to-js';
import { useI18n } from 'vue-i18n';
import ThemeSwitch from '@/components/ThemeSwitch/index.vue';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const router = useRouter();

const { t } = useI18n();

const registerForm = ref<RegisterForm>({
  tenantId: '',
  username: '',
  password: '',
  confirmPassword: '',
  code: '',
  uuid: '',
  userType: 'sys_user'
});

// 租户开关
const tenantEnabled = ref(true);

const equalToPassword = (rule: any, value: string, callback: any) => {
  if (registerForm.value.password !== value) {
    callback(new Error(t('register.rule.confirmPassword.equalToPassword')));
  } else {
    callback();
  }
};

const registerRules: ElFormRules = {
  tenantId: [{ required: true, trigger: 'blur', message: t('register.rule.tenantId.required') }],
  username: [
    { required: true, trigger: 'blur', message: t('register.rule.username.required') },
    { min: 2, max: 20, message: t('register.rule.username.length', { min: 2, max: 20 }), trigger: 'blur' }
  ],
  password: [
    { required: true, trigger: 'blur', message: t('register.rule.password.required') },
    { min: 5, max: 20, message: t('register.rule.password.length', { min: 5, max: 20 }), trigger: 'blur' },
    { pattern: /^[^<>"'|\\]+$/, message: t('register.rule.password.pattern', { strings: '< > " \' \\ |' }), trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, trigger: 'blur', message: t('register.rule.confirmPassword.required') },
    { required: true, validator: equalToPassword, trigger: 'blur' }
  ],
  code: [{ required: true, trigger: 'change', message: t('register.rule.code.required') }]
};

const codeUrl = ref('');
const loading = ref(false);
const captchaEnabled = ref(true);
const registerEnabled = ref(true);
const registerRef = ref<ElFormInstance>();
// 租户列表
const tenantList = ref<TenantVO[]>([]);

const handleRegister = () => {
  if (!registerEnabled.value) {
    proxy?.$modal.msgWarning(t('register.registerDisabled'));
    return;
  }
  registerRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      loading.value = true;
      const [err] = await to(register(registerForm.value));
      if (!err) {
        const username = registerForm.value.username;
        await ElMessageBox.alert(t('register.registerSuccess', { username }), t('register.systemPrompt'), {
          type: 'success'
        });
        await router.push('/login');
      } else {
        loading.value = false;
        const errMsg = resolveAuthErrorMessage('register', err, t as (key: string) => string);
        if (errMsg) {
          proxy?.$modal.msgError(errMsg);
        }
        if (captchaEnabled.value) {
          getCode();
        }
      }
    }
  });
};

const getCode = async () => {
  const res = await getCodeImg();
  const { data } = res;
  captchaEnabled.value = data.captchaEnabled === undefined ? true : data.captchaEnabled;
  if (captchaEnabled.value) {
    registerForm.value.code = '';
    codeUrl.value = 'data:image/gif;base64,' + data.img;
    registerForm.value.uuid = data.uuid;
  }
};

const initTenantList = async () => {
  const { data } = await getTenantList(false);
  tenantEnabled.value = data.tenantEnabled === undefined ? true : data.tenantEnabled;
  if (tenantEnabled.value) {
    tenantList.value = data.voList;
    if (tenantList.value != null && tenantList.value.length !== 0) {
      registerForm.value.tenantId = tenantList.value[0].tenantId;
    }
  }
};

const refreshRegisterEnabled = async () => {
  const tenantId = tenantEnabled.value ? String(registerForm.value.tenantId || '') : '000000';
  const { data } = await getRegisterEnabled(tenantId);
  registerEnabled.value = data === undefined ? false : !!data;
};

onMounted(() => {
  getCode();
  initTenantList().then(refreshRegisterEnabled);
});

watch(
  () => registerForm.value.tenantId,
  () => {
    refreshRegisterEnabled();
  }
);
</script>

<style lang="scss" scoped>
.register {
  position: relative;
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  background-image: url('../assets/images/login-background.jpg');
  background-size: cover;
}

.register-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(120deg, rgba(23, 32, 92, 0.72) 0%, rgba(67, 97, 238, 0.52) 100%);
}

.register-layout {
  z-index: 1;
  width: min(960px, calc(100% - 40px));
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 20px;
  align-items: stretch;
}

.register-brand {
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

.register-form {
  border-radius: calc(var(--card-radius, 12px) + 4px);
  background: var(--glass-bg-strong, rgba(255, 255, 255, 0.88));
  backdrop-filter: blur(var(--glass-blur, 12px)) saturate(1.5);
  -webkit-backdrop-filter: blur(var(--glass-blur, 12px)) saturate(1.5);
  border: 1px solid var(--glass-border, rgba(255, 255, 255, 0.6));
  box-shadow: var(--shadow-xl, 0 18px 48px rgba(12, 25, 82, 0.2));
  width: 100%;
  padding: 28px 28px 8px 28px;
  transition:
    transform 0.25s ease,
    box-shadow 0.25s ease;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 24px 56px rgba(12, 25, 82, 0.28);
  }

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
    margin-left: 0;
  }
}

.register-tip {
  font-size: 13px;
  text-align: center;
  color: #bfbfbf;
}

.register-code {
  width: 33%;
  height: 40px;
  float: right;

  img {
    cursor: pointer;
    vertical-align: middle;
  }
}

.el-register-footer {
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

.register-code-img {
  height: 40px;
  padding-left: 12px;
}

.register-btn {
  background: var(--brand-gradient, linear-gradient(135deg, #4361ee 0%, #3f8cff 100%));
  border: none;
  height: 44px;
  border-radius: var(--btn-radius, 10px);
  font-weight: 600;
  transition:
    opacity var(--transition-fast, 0.2s ease),
    box-shadow var(--transition-fast, 0.2s ease);

  &:hover {
    opacity: 0.92;
    box-shadow: var(--shadow-md);
  }
}

.helper-row {
  margin-top: 12px;
  display: flex;
  justify-content: space-between;
  font-size: 12px;
}

// 暗黑模式：遮罩加深
html.dark {
  .register-overlay {
    background: linear-gradient(120deg, rgba(2, 6, 23, 0.82) 0%, rgba(30, 41, 82, 0.66) 100%);
  }
}

@media (max-width: 991px) {
  .register {
    padding: env(safe-area-inset-top, 0) env(safe-area-inset-right, 0) env(safe-area-inset-bottom, 0) env(safe-area-inset-left, 0);
  }

  .register-layout {
    grid-template-columns: 1fr;
  }
  .register-brand {
    display: none;
  }

  .register-form {
    padding: 22px 18px 8px 18px;
  }

  .register-btn {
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

  .register-code {
    width: 35%;
  }

  .register-code-img {
    width: 100%;
    object-fit: cover;
    padding-left: 8px;
  }
}

@media (max-width: 480px) {
  .register-layout {
    width: calc(100% - 20px);
  }

  .register-form {
    padding: 18px 14px 8px 14px;
  }

  .title-box {
    gap: 8px;
  }

  .title-box .title {
    font-size: 22px;
  }

  .register-code {
    width: 38%;
  }

  .register-code-img {
    padding-left: 6px;
  }
}
</style>
