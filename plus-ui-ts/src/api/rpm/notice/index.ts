import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface RpmNoticeVO {
  noticeId?: string | number;
  title?: string;
  content?: string;
  noticeType?: string;
  status?: string;
  publishTime?: string;
  publisherUserId?: string | number;
  remark?: string;
  createTime?: string;
  deptIds?: Array<string | number>;
}

export interface RpmNoticeForm {
  noticeId?: string | number;
  title?: string;
  content?: string;
  noticeType?: string;
  remark?: string;
  deptIds?: Array<string | number>;
}

export const listRpmNotice = (query?: Record<string, any>): AxiosPromise<RpmNoticeVO[]> => {
  return request({
    url: '/rpm/notice/list',
    method: 'get',
    params: query
  });
};

export const getRpmNotice = (noticeId: string | number): AxiosPromise<RpmNoticeVO> => {
  return request({
    url: '/rpm/notice/' + noticeId,
    method: 'get'
  });
};

export const addRpmNotice = (data: RpmNoticeForm) => {
  return request({
    url: '/rpm/notice',
    method: 'post',
    data
  });
};

export const updateRpmNotice = (data: RpmNoticeForm) => {
  return request({
    url: '/rpm/notice',
    method: 'put',
    data
  });
};

export const delRpmNotice = (noticeIds: string | number | Array<string | number>) => {
  return request({
    url: '/rpm/notice/' + noticeIds,
    method: 'delete'
  });
};

export const publishRpmNotice = (noticeId: string | number) => {
  return request({
    url: '/rpm/notice/publish/' + noticeId,
    method: 'post'
  });
};

export const closeRpmNotice = (noticeId: string | number) => {
  return request({
    url: '/rpm/notice/close/' + noticeId,
    method: 'post'
  });
};
