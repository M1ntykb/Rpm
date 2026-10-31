import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface PeriodRecordPersonnelLine {
  lineId?: string | number;
  personName?: string;
  roleTitle?: string;
  workHours?: number;
  workContent?: string;
  sortOrder?: number;
}

export interface PeriodRecordEquipmentLine {
  lineId?: string | number;
  equipmentName?: string;
  usageHours?: number;
  usageDesc?: string;
  sortOrder?: number;
}

export interface PeriodRecordVO {
  recordId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  recordMode?: string;
  recordModeLabel?: string;
  bizYearMonth?: string;
  phaseName?: string;
  reportFrom?: string;
  reportTo?: string;
  sourceSnapshot?: string;
  reportDate?: string;
  progressSummary?: string;
  equipmentUsage?: string;
  personnelNote?: string;
  remark?: string;
  personnelLines?: PeriodRecordPersonnelLine[];
  equipmentLines?: PeriodRecordEquipmentLine[];
  createTime?: string;
  updateTime?: string;
}

export interface PeriodRecordForm {
  recordId?: string | number;
  projectId?: string | number;
  recordMode?: string;
  bizYearMonth?: string;
  phaseName?: string;
  reportFrom?: string;
  reportTo?: string;
  sourceSnapshot?: string;
  reportDate?: string;
  progressSummary?: string;
  equipmentUsage?: string;
  personnelNote?: string;
  remark?: string;
  personnelLines?: PeriodRecordPersonnelLine[];
  equipmentLines?: PeriodRecordEquipmentLine[];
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

export const savePeriodRecordPersonnel = (recordId: string | number, lines: PeriodRecordPersonnelLine[]) => {
  return request({ url: '/rpm/project/periodRecord/' + recordId + '/personnel', method: 'put', data: lines });
};

export const savePeriodRecordEquipment = (recordId: string | number, lines: PeriodRecordEquipmentLine[]) => {
  return request({ url: '/rpm/project/periodRecord/' + recordId + '/equipment', method: 'put', data: lines });
};

export interface GenerateStageForm {
  projectId: string | number;
  phaseName: string;
  bizYearMonth: string;
}

export const generateStageReport = (data: GenerateStageForm): AxiosPromise<number> => {
  return request({ url: '/rpm/project/periodRecord/generateStage', method: 'post', data });
};

export interface ReportPreviewForm {
  projectId: string | number;
  phaseName: string;
  reportFrom: string;
  reportTo: string;
}

export const previewPeriodReport = (data: ReportPreviewForm): AxiosPromise<PeriodRecordVO> =>
  request({ url: '/rpm/project/periodRecord/previewReport', method: 'post', data });

export const reusePreviousPeriod = (projectId: string | number, bizYearMonth: string): AxiosPromise<PeriodRecordVO> =>
  request({ url: '/rpm/project/periodRecord/reusePrevious', method: 'get', params: { projectId, bizYearMonth } });

export const savePeriodDraft = (data: PeriodRecordForm): AxiosPromise<string | number> =>
  request({ url: '/rpm/project/periodRecord/saveDraft', method: 'post', data });
