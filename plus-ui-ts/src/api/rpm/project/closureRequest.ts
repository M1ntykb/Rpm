import request from '@/utils/request';
import type { AxiosPromise } from 'axios';

export interface ClosureRequestVO {
  requestId?: string | number;
  projectId?: string | number;
  projectName?: string;
  projectNo?: string;
  applyReason?: string;
  requestStatus?: string;
  approveRemark?: string;
  submitUserId?: string | number;
  approveUserId?: string | number;
  submitTime?: string;
  finishTime?: string;
  flowInstanceId?: string | number;
  remark?: string;
}

/** 结题完结申请详情（流程办理页） */
export const getClosureRequest = (requestId: string | number): AxiosPromise<ClosureRequestVO> => {
  return request({
    url: '/rpm/project/closureRequest/' + requestId,
    method: 'get'
  });
};
