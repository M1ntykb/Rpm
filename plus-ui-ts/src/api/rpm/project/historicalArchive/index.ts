import request from '@/utils/request';
import { AxiosPromise } from 'axios';
import type { HistoricalArchiveDetailVO, HistoricalArchiveQuery, HistoricalArchiveSaveForm } from './types';
import { ProjectVO } from '@/api/rpm/project/types';

export const listHistoricalArchive = (query: HistoricalArchiveQuery): AxiosPromise<ProjectVO[]> => {
  return request({
    url: '/rpm/projectArchive/list',
    method: 'get',
    params: query
  });
};

export const getHistoricalArchive = (projectId: string | number): AxiosPromise<HistoricalArchiveDetailVO> => {
  return request({
    url: '/rpm/projectArchive/' + projectId,
    method: 'get'
  });
};

export const createHistoricalDraft = (): AxiosPromise<number> => {
  return request({
    url: '/rpm/projectArchive/draft',
    method: 'post'
  });
};

export const updateHistoricalDraft = (data: HistoricalArchiveSaveForm) => {
  return request({
    url: '/rpm/projectArchive/draft',
    method: 'put',
    data
  });
};

export const confirmHistoricalArchive = (projectId: string | number) => {
  return request({
    url: '/rpm/projectArchive/confirm/' + projectId,
    method: 'put'
  });
};

export const deleteHistoricalDraft = (projectIds: Array<string | number>) => {
  return request({
    url: '/rpm/projectArchive/draft/' + projectIds.join(','),
    method: 'delete'
  });
};

export const openArchiveSupplement = (projectId: string | number) => {
  return request({
    url: '/rpm/projectArchive/supplement/open/' + projectId,
    method: 'post'
  });
};

export const saveArchiveSupplement = (data: HistoricalArchiveSaveForm) => {
  return request({
    url: '/rpm/projectArchive/supplement/save',
    method: 'put',
    data
  });
};

export const confirmArchiveSupplement = (projectId: string | number) => {
  return request({
    url: '/rpm/projectArchive/supplement/confirm/' + projectId,
    method: 'put'
  });
};
