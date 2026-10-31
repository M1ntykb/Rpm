import { MessageBoxData } from 'element-plus';
import { LoadingInstance } from 'element-plus/es/components/loading/src/loading';
import i18n from '@/lang/index';

let loadingInstance: LoadingInstance;
const systemPrompt = () => String(i18n.global.t('common.systemPrompt'));
const confirmText = () => String(i18n.global.t('common.confirm'));
const cancelText = () => String(i18n.global.t('common.cancel'));
export default {
  // 消息提示
  msg(content: any) {
    ElMessage.info(content);
  },
  // 信息消息（与 msg 同语义，兼容历史调用）
  msgInfo(content: any) {
    ElMessage.info(content);
  },
  // 错误消息
  msgError(content: any) {
    ElMessage.error(content);
  },
  // 成功消息
  msgSuccess(content: any) {
    ElMessage.success(content);
  },
  // 警告消息
  msgWarning(content: any) {
    ElMessage.warning(content);
  },
  // 弹出提示
  alert(content: any) {
    ElMessageBox.alert(content, systemPrompt());
  },
  // 错误提示
  alertError(content: any) {
    ElMessageBox.alert(content, systemPrompt(), { type: 'error' });
  },
  // 成功提示
  alertSuccess(content: any) {
    ElMessageBox.alert(content, systemPrompt(), { type: 'success' });
  },
  // 警告提示
  alertWarning(content: any) {
    ElMessageBox.alert(content, systemPrompt(), { type: 'warning' });
  },
  // 通知提示
  notify(content: any) {
    ElNotification.info(content);
  },
  // 错误通知
  notifyError(content: any) {
    ElNotification.error(content);
  },
  // 成功通知
  notifySuccess(content: any) {
    ElNotification.success(content);
  },
  // 警告通知
  notifyWarning(content: any) {
    ElNotification.warning(content);
  },
  // 确认窗体
  confirm(content: any): Promise<MessageBoxData> {
    return ElMessageBox.confirm(content, systemPrompt(), {
      confirmButtonText: confirmText(),
      cancelButtonText: cancelText(),
      type: 'warning'
    });
  },
  // 提交内容
  prompt(content: any) {
    return ElMessageBox.prompt(content, systemPrompt(), {
      confirmButtonText: confirmText(),
      cancelButtonText: cancelText(),
      type: 'warning'
    });
  },
  // 打开遮罩层
  loading(content: string) {
    loadingInstance = ElLoading.service({
      lock: true,
      text: content,
      background: 'rgba(0, 0, 0, 0.7)'
    });
  },
  // 关闭遮罩层
  closeLoading() {
    loadingInstance.close();
  }
};
