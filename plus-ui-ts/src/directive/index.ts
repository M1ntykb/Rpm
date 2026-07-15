import copyText from './common/copyText';
import ripple from './common/ripple';
import { hasPermi, hasRoles } from './permission';
import { App } from 'vue';

export default (app: App) => {
  app.directive('copyText', copyText);
  app.directive('ripple', ripple);
  app.directive('hasPermi', hasPermi);
  app.directive('hasRoles', hasRoles);
};
