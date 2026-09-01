import request from '@/utils/request';
import { AxiosPromise } from 'axios';
import { ApplyPlanForm, ApplyPlanOption, ApplyPlanQuery, ApplyPlanVO } from '@/api/rpm/apply/plan/types';

export const listPublishedApplyPlans = (planPurpose?: string): AxiosPromise<ApplyPlanOption[]> => {
  return request({
    url: '/rpm/apply/plan/publishedOptions',
    method: 'get',
    params: planPurpose ? { planPurpose } : undefined
  });
};

export const listApplyPlan = (query?: ApplyPlanQuery): AxiosPromise<ApplyPlanVO[]> => {
  return request({
    url: '/rpm/apply/plan/list',
    method: 'get',
    params: query
  });
};

export const getApplyPlan = (planId: string | number): AxiosPromise<ApplyPlanVO> => {
  return request({
    url: '/rpm/apply/plan/' + planId,
    method: 'get'
  });
};

export const addApplyPlan = (data: ApplyPlanForm) => {
  return request({
    url: '/rpm/apply/plan',
    method: 'post',
    data: data
  });
};

export const updateApplyPlan = (data: ApplyPlanForm) => {
  return request({
    url: '/rpm/apply/plan',
    method: 'put',
    data: data
  });
};

export const delApplyPlan = (planId: string | number | Array<string | number>) => {
  return request({
    url: '/rpm/apply/plan/' + planId,
    method: 'delete'
  });
};

export const publishApplyPlan = (planId: string | number) => {
  return request({
    url: '/rpm/apply/plan/publish/' + planId,
    method: 'put'
  });
};

export const closeApplyPlan = (planId: string | number) => {
  return request({
    url: '/rpm/apply/plan/close/' + planId,
    method: 'put'
  });
};

export const disableApplyPlan = (planId: string | number) => {
  return request({
    url: '/rpm/apply/plan/disable/' + planId,
    method: 'put'
  });
};

export const reopenDraftApplyPlan = (planId: string | number) => {
  return request({
    url: '/rpm/apply/plan/reopenDraft/' + planId,
    method: 'put'
  });
};
