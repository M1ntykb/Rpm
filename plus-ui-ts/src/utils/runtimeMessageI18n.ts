import i18n from '@/lang/index';

type Translate = (key: string, values?: Record<string, unknown>) => string;

const t: Translate = (key, values) => String(i18n.global.t(key, values as any));

/** Canonicalize backend welcome text variants to the RPM wording. */
const canonicalizeWelcome = (message: string): string =>
  message
    .replaceAll('欢迎登录Ruoyi-Vue-Plus后台管理系统', '欢迎登录科研项目管理系统')
    .replaceAll('Welcome to the RuoYi-Vue-Plus admin system', '欢迎登录科研项目管理系统');

const WELCOME_RE = /^(凌晨|上午|中午|下午|晚上)好，欢迎登录科研项目管理系统$/;

/**
 * Localize SSE / WebSocket notice payloads for the current UI language.
 * Unknown messages are returned unchanged (business content / user data).
 */
export const localizeNoticeMessage = (message: string): string => {
  if (!message) {
    return message;
  }
  const canonical = canonicalizeWelcome(message);
  const welcome = canonical.match(WELCOME_RE);
  if (welcome) {
    return t(`notice.welcome.${welcome[1]}`);
  }
  return canonical;
};

const PLAN_DEADLINE_RE = /^计划「(.+)」将在 (\d+) 天后截止$/;
const PLAN_DEADLINE_TIME_RE = /^截止日期：(.+)$/;
const PROJECT_APPROVAL_RE = /^项目「(.+)」待立项审批$/;
const PROJECT_APPROVAL_TIME_RE = /^提交时间：(.+)$/;

/** Element Plus timeline item type; matches DashboardTodoVO.type. */
type DashboardTodoType = 'primary' | 'success' | 'warning' | 'danger' | 'info';

const toDashboardTodoType = (value?: string): DashboardTodoType => {
  switch (value) {
    case 'primary':
    case 'success':
    case 'warning':
    case 'danger':
    case 'info':
      return value;
    default:
      return 'info';
  }
};

export type LocalizedDashboardTodo = {
  title: string;
  time: string;
  type: DashboardTodoType;
};

/** Localize homepage dashboard todo title/time from backend Chinese templates. */
export const localizeDashboardTodo = (item: { title?: string; time?: string; type?: string }): LocalizedDashboardTodo => {
  const titleRaw = item.title ?? '';
  const timeRaw = item.time ?? '';

  let title = titleRaw;
  let time = timeRaw;

  if (titleRaw === '暂无紧急待办，系统运行正常') {
    title = t('dashboard.todos.noUrgent');
  } else {
    const plan = titleRaw.match(PLAN_DEADLINE_RE);
    if (plan) {
      title = t('dashboard.todos.planDeadline', { name: plan[1], days: plan[2] });
    } else {
      const approving = titleRaw.match(PROJECT_APPROVAL_RE);
      if (approving) {
        title = t('dashboard.todos.projectPendingApproval', { name: approving[1] });
      }
    }
  }

  if (timeRaw === '当前') {
    time = t('dashboard.current');
  } else {
    const deadline = timeRaw.match(PLAN_DEADLINE_TIME_RE);
    if (deadline) {
      time = t('dashboard.todos.deadlineAt', { date: deadline[1] });
    } else {
      const submitted = timeRaw.match(PROJECT_APPROVAL_TIME_RE);
      if (submitted) {
        time = t('dashboard.todos.submittedAt', { date: submitted[1] });
      }
    }
  }

  return {
    title,
    time,
    type: toDashboardTodoType(item.type)
  };
};

/** Format notice timestamp with the active UI locale. */
export const formatNoticeTime = (date: Date = new Date()): string => {
  const locale = String(i18n.global.locale.value || 'zh_CN');
  const tag = locale.startsWith('en') ? 'en-US' : 'zh-CN';
  return date.toLocaleString(tag);
};
