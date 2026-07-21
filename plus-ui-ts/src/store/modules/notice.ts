import { defineStore } from 'pinia';
import { reactive, ref } from 'vue';
import { getUnreadMessageCount, listMyMessages, markAllMessagesRead } from '@/api/rpm/message';

interface NoticeItem {
  title?: string;
  read: boolean;
  message: any;
  time: string;
}

export const useNoticeStore = defineStore('notice', () => {
  const state = reactive({
    notices: [] as NoticeItem[]
  });

  const unreadCount = ref(0);

  const addNotice = (notice: NoticeItem) => {
    state.notices.push(notice);
    unreadCount.value = Math.max(unreadCount.value, 0) + (notice.read ? 0 : 1);
  };

  const removeNotice = (notice: NoticeItem) => {
    state.notices.splice(state.notices.indexOf(notice), 1);
  };

  const readAll = async () => {
    state.notices.forEach((item: any) => {
      item.read = true;
    });
    try {
      await markAllMessagesRead();
    } catch {
      // 无权限或离线时仍清空本地未读展示
    }
    unreadCount.value = 0;
  };

  const clearNotice = () => {
    state.notices = [];
  };

  const refreshUnreadCount = async () => {
    try {
      const res = await getUnreadMessageCount();
      unreadCount.value = Number(res.data ?? 0);
    } catch {
      // ignore
    }
  };

  /** 用收件箱最近未读填充铃铛列表（持久化） */
  const hydrateFromInbox = async () => {
    try {
      const res = await listMyMessages({ pageNum: 1, pageSize: 20, readFlag: '0' });
      const rows = res.rows || [];
      state.notices = rows.map((row: any) => ({
        title: row.title,
        message: row.content || row.title,
        read: row.readFlag === '1',
        time: row.createTime || ''
      }));
      await refreshUnreadCount();
    } catch {
      // ignore
    }
  };

  return {
    state,
    unreadCount,
    addNotice,
    removeNotice,
    readAll,
    clearNotice,
    refreshUnreadCount,
    hydrateFromInbox
  };
});
