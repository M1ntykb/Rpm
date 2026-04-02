import { getToken } from '@/utils/auth';
import { ElNotification } from 'element-plus';
import { useNoticeStore } from '@/store/modules/notice';

const normalizeNoticeMessage = (message: string): string => {
  return message.replaceAll('欢迎登录Ruoyi-Vue-Plus后台管理系统', '欢迎登录科研项目管理系统');
};

// 初始化
export const initSSE = (url: any) => {
  if (import.meta.env.VITE_APP_SSE === 'false') {
    return;
  }

  url = url + '?Authorization=Bearer ' + getToken() + '&clientid=' + import.meta.env.VITE_APP_CLIENT_ID;
  const { data, error } = useEventSource(url, [], {
    autoReconnect: {
      retries: 5,
      delay: 5000,
      onFailed() {
        console.log('Failed to connect after 5 retries');
      }
    }
  });

  watch(error, () => {
    console.log('SSE connection error:', error.value);
    error.value = null;
  });

  watch(data, () => {
    if (!data.value) return;
    const message = normalizeNoticeMessage(data.value);
    useNoticeStore().addNotice({
      message,
      read: false,
      time: new Date().toLocaleString()
    });
    ElNotification({
      title: '消息',
      message,
      type: 'success',
      duration: 3000
    });
    data.value = null;
  });
};
