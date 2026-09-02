import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface InvoiceRecordVO {
  invoiceId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  budgetExecutionId?: string | number;
  ossId?: string | number;
  invoiceType?: string;
  invoiceCode?: string;
  invoiceNumber?: string;
  invoiceDate?: string;
  checkCode?: string;
  taxAmount?: number;
  amountWithTax?: number;
  buyerName?: string;
  sellerName?: string;
  subjectCode?: string;
  subjectName?: string;
  summary?: string;
  currency?: string;
  paymentMethod?: string;
  deptName?: string;
  collectMethod?: string;
  parseStatus?: string;
  parseMessage?: string;
  rawText?: string;
  remark?: string;
}

export interface InvoiceRecordForm {
  invoiceId?: string | number;
  projectId?: string | number;
  budgetExecutionId?: string | number;
  ossId?: string | number;
  invoiceType?: string;
  invoiceCode?: string;
  invoiceNumber?: string;
  invoiceDate?: string;
  checkCode?: string;
  taxAmount?: number;
  amountWithTax?: number;
  buyerName?: string;
  sellerName?: string;
  subjectCode?: string;
  subjectName?: string;
  summary?: string;
  currency?: string;
  paymentMethod?: string;
  deptName?: string;
  collectMethod?: string;
  parseStatus?: string;
  parseMessage?: string;
  rawText?: string;
  remark?: string;
  changeReason?: string;
  ossIds?: Array<string | number>;
  invoiceIds?: Array<string | number>;
  budgetItemId?: string | number;
  executionType?: string;
}

export const listInvoice = (query?: Record<string, any>): AxiosPromise<InvoiceRecordVO[]> => {
  return request({
    url: '/rpm/project/invoice/list',
    method: 'get',
    params: query
  });
};

export const getInvoice = (invoiceId: string | number): AxiosPromise<InvoiceRecordVO> => {
  return request({
    url: '/rpm/project/invoice/' + invoiceId,
    method: 'get'
  });
};

export const parseInvoice = (data: InvoiceRecordForm): AxiosPromise<InvoiceRecordVO[]> => {
  return request({
    url: '/rpm/project/invoice/parse',
    method: 'post',
    data
  });
};

export const addInvoice = (data: InvoiceRecordForm) => {
  return request({
    url: '/rpm/project/invoice',
    method: 'post',
    data
  });
};

export const updateInvoice = (data: InvoiceRecordForm) => {
  return request({
    url: '/rpm/project/invoice',
    method: 'put',
    data
  });
};

export const delInvoice = (invoiceIds: string | number | Array<string | number>) => {
  return request({
    url: '/rpm/project/invoice/' + invoiceIds,
    method: 'delete'
  });
};

export const invoiceToExecution = (data: InvoiceRecordForm): AxiosPromise<number> => {
  return request({
    url: '/rpm/project/invoice/toExecution',
    method: 'post',
    data
  });
};

export const exportInvoice = (query?: Record<string, any>) => {
  return request({
    url: '/rpm/project/invoice/export',
    method: 'post',
    params: query,
    responseType: 'blob'
  });
};
