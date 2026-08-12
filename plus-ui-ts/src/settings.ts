import { LanguageEnum } from '@/enums/LanguageEnum';

const setting: DefaultSettings = {
  /**
   * 网页标题
   */
  title: import.meta.env.VITE_APP_TITLE,

  theme: '#4361ee',

  /**
   * 侧边栏主题 深色主题theme-dark，浅色主题theme-light
   * 默认浅色，与主界面亮色风格一致（对齐 Pure Admin light）
   */
  sideTheme: 'theme-light',
  /**
   * 是否系统布局配置
   */
  showSettings: true,

  /**
   * 是否显示顶部导航
   */
  topNav: false,

  /**
   * 门户混合导航（图标轨 + 分类网格 + 域内侧栏）
   */
  portalNav: true,

  /**
   * 是否显示 tagsView
   */
  tagsView: true,

  /**
   * 显示页签图标
   */
  tagsIcon: false,

  /**
   * 是否固定头部
   */
  fixedHeader: false,

  /**
   * 是否显示logo
   */
  sidebarLogo: true,

  /**
   * 是否显示动态标题
   */
  dynamicTitle: false,

  /**
   * 是否开启动画 开启随机 关闭渐进渐出
   */
  animationEnable: false,

  /**
   * 是否暗黑模式
   */
  dark: false,

  /**
   * 默认语言
   */
  language: LanguageEnum.zh_CN,

  /**
   * 默认大小
   */
  size: 'default',

  /**
   * 默认布局
   */
  layout: '',

  /**
   * 圆角档位：square 直角 | default 默认 | round 圆润
   */
  radiusLevel: 'default',

  /**
   * 紧凑模式（更小页边距与表格行高）
   */
  compactMode: false,

  /**
   * 主按钮使用品牌渐变背景
   */
  gradientButton: false
};
export default setting;
