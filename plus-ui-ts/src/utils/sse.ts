import { EventSourcePolyfill } from 'event-source-polyfill';
import { getToken } from '@/utils/auth';
import { ElNotification } from 'element-plus';
import { useNoticeStore } from '@/store/modules/notice';
import i18n from '@/lang/index';
import { formatNoticeTime, localizeNoticeMessage } from '@/utils/runtimeMessageI18n';

// 重连参数：与原 useEventSource autoReconnect 行为一致（5 次重试，间隔 5s）
const SSE_MAX_RETRIES = 5;
const SSE_RETRY_DELAY_MS = 5000;

// 初始化
export const initSSE = (url: any) => {
  if (import.meta.env.VITE_APP_SSE === 'false') {
    return;
  }

  const handleMessage = (raw: string) => {
    if (!raw) return;
    const message = localizeNoticeMessage(raw);
    const store = useNoticeStore();
    store.addNotice({
      message: raw,
      read: false,
      time: formatNoticeTime()
    });
    void store.refreshUnreadCount();
    ElNotification({
      title: String(i18n.global.t('notice.messageTitle')),
      message,
      type: 'success',
      duration: 3000
    });
  };

  // 安全：token 经请求头传递（原 URL query 方式会进入 nginx 访问日志/浏览器历史）
  const connect = (retriesLeft: number) => {
    const es = new EventSourcePolyfill(String(url), {
      headers: {
        Authorization: 'Bearer ' + getToken(),
        clientid: import.meta.env.VITE_APP_CLIENT_ID
      },
      heartbeatTimeout: 120000
    });
    es.onmessage = (event: MessageEvent) => {
      handleMessage(String(event.data ?? ''));
    };
    es.onerror = () => {
      es.close();
      if (retriesLeft > 0) {
        window.setTimeout(() => connect(retriesLeft - 1), SSE_RETRY_DELAY_MS);
      } else {
        console.log('Failed to connect after ' + SSE_MAX_RETRIES + ' retries');
      }
    };
  };

  connect(SSE_MAX_RETRIES);
};
