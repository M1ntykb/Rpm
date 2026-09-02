import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface RpmUserMessageVO {
  messageId?: string | number;
  bizType?: string;
  bizId?: string | number;
  remindSeq?: number;
  title?: string;
  content?: string;
  linkUrl?: string;
  readFlag?: string;
  readTime?: string;
  createTime?: string;
}

export const listMyMessages = (query?: Record<string, any>): AxiosPromise<RpmUserMessageVO[]> => {
  return request({
    url: '/rpm/message/inbox/list',
    method: 'get',
    params: query
  });
};

export const getUnreadMessageCount = (): AxiosPromise<number> => {
  return request({
    url: '/rpm/message/inbox/unreadCount',
    method: 'get'
  });
};

export const markMessageRead = (messageId: string | number) => {
  return request({
    url: '/rpm/message/inbox/read/' + messageId,
    method: 'put'
  });
};

export const markAllMessagesRead = () => {
  return request({
    url: '/rpm/message/inbox/readAll',
    method: 'put'
  });
};

/** 清空我的站内信 */
export const clearMyMessages = () => {
  return request({
    url: '/rpm/message/inbox/clear',
    method: 'delete'
  });
};

/** 通知偏好条目 */
export interface NotifyPreferenceVO {
  bizType?: string;
  enabled?: boolean;
}

export const getMyNotifyPreferences = (): AxiosPromise<NotifyPreferenceVO[]> => {
  return request({
    url: '/rpm/notifyPreference/my',
    method: 'get'
  });
};

export const saveMyNotifyPreference = (bizType: string, enabled: boolean) => {
  return request({
    url: '/rpm/notifyPreference/my/' + bizType,
    method: 'put',
    params: { enabled }
  });
};
