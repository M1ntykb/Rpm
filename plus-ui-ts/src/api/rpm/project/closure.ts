import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface ProjectClosureVO {
  projectId?: string | number;
  closureSummary?: string;
  acceptanceResult?: string;
  acceptanceDate?: string;
  archiveTime?: string;
  archiveUserName?: string;
}

export const getProjectClosure = (
  projectId: string | number,
  opts?: { silentError?: boolean }
): AxiosPromise<ProjectClosureVO> => {
  return request({
    url: '/rpm/project/closure/' + projectId,
    method: 'get',
    silentError: opts?.silentError
  });
};
