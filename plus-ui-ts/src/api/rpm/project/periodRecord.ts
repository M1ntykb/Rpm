import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface PeriodRecordVO {
  recordId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  recordMode?: string;
  recordModeLabel?: string;
  bizYearMonth?: string;
  phaseName?: string;
  reportDate?: string;
  progressSummary?: string;
  equipmentUsage?: string;
  personnelNote?: string;
  remark?: string;
  createTime?: string;
  updateTime?: string;
}

export interface PeriodRecordForm {
  recordId?: string | number;
  projectId?: string | number;
  recordMode?: string;
  bizYearMonth?: string;
  phaseName?: string;
  reportDate?: string;
  progressSummary?: string;
  equipmentUsage?: string;
  personnelNote?: string;
  remark?: string;
}

export interface PeriodRecordQuery {
  projectId?: string | number;
  pageNum?: number;
  pageSize?: number;
}

export const listPeriodRecord = (query: PeriodRecordQuery) => {
  return request({ url: '/rpm/project/periodRecord/list', method: 'get', params: query });
};

export const getPeriodRecord = (recordId: string | number): AxiosPromise<PeriodRecordVO> => {
  return request({ url: '/rpm/project/periodRecord/' + recordId, method: 'get' });
};

export const addPeriodRecord = (data: PeriodRecordForm) => {
  return request({ url: '/rpm/project/periodRecord', method: 'post', data });
};

export const updatePeriodRecord = (data: PeriodRecordForm) => {
  return request({ url: '/rpm/project/periodRecord', method: 'put', data });
};

export const delPeriodRecord = (recordId: string | number | Array<string | number>) => {
  return request({ url: '/rpm/project/periodRecord/' + recordId, method: 'delete' });
};
