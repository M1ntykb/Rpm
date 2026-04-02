import request from '@/utils/request';
import { AxiosPromise } from 'axios';
import { ApplyRuleForm, ApplyRuleQuery, ApplyRuleVO } from '@/api/rpm/apply/rule/types';

export const listApplyRule = (query?: ApplyRuleQuery): AxiosPromise<ApplyRuleVO[]> => {
  return request({
    url: '/rpm/apply/rule/list',
    method: 'get',
    params: query
  });
};

export const getApplyRule = (ruleId: string | number): AxiosPromise<ApplyRuleVO> => {
  return request({
    url: '/rpm/apply/rule/' + ruleId,
    method: 'get'
  });
};

export const addApplyRule = (data: ApplyRuleForm) => {
  return request({
    url: '/rpm/apply/rule',
    method: 'post',
    data: data
  });
};

export const updateApplyRule = (data: ApplyRuleForm) => {
  return request({
    url: '/rpm/apply/rule',
    method: 'put',
    data: data
  });
};

export const delApplyRule = (ruleId: string | number | Array<string | number>) => {
  return request({
    url: '/rpm/apply/rule/' + ruleId,
    method: 'delete'
  });
};
