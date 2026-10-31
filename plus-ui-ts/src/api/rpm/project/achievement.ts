import request from '@/utils/request';
import { AxiosPromise } from 'axios';

export interface AchievementVO {
  achievementId?: string | number;
  projectId?: string | number;
  projectNo?: string;
  projectName?: string;
  achvType?: string;
  achvTitle?: string;
  achvNo?: string;
  achvLevel?: string;
  publishDate?: string;
  publishOrg?: string;
  authors?: string;
  remark?: string;
  isPublished?: string;
  publishTime?: string;
}

export interface AchievementForm {
  achievementId?: string | number;
  projectId?: string | number;
  achvType?: string;
  achvTitle?: string;
  achvNo?: string;
  achvLevel?: string;
  publishOrg?: string;
  publishDate?: string;
  authors?: string;
  remark?: string;
}

export const listAchievement = (
  query?: Record<string, any>,
  opts?: { silentError?: boolean }
): AxiosPromise<AchievementVO[]> => {
  return request({
    url: '/rpm/project/achievement/list',
    method: 'get',
    params: query,
    silentError: opts?.silentError
  });
};

export interface AchievementStatsVO {
  projectId?: number;
  totalCount?: number;
  byType?: { achvType?: string; count?: number }[];
}

export const getAchievementStats = (projectId: string | number): AxiosPromise<AchievementStatsVO> => {
  return request({
    url: '/rpm/project/achievement/stats/' + projectId,
    method: 'get'
  });
};

export const getAchievement = (achievementId: string | number): AxiosPromise<AchievementVO> => {
  return request({
    url: '/rpm/project/achievement/' + achievementId,
    method: 'get'
  });
};

export const addAchievement = (data: AchievementForm) => {
  return request({
    url: '/rpm/project/achievement',
    method: 'post',
    data: data
  });
};

export const updateAchievement = (data: AchievementForm) => {
  return request({
    url: '/rpm/project/achievement',
    method: 'put',
    data: data
  });
};

export const delAchievement = (achievementIds: string | number | Array<string | number>) => {
  return request({
    url: '/rpm/project/achievement/' + achievementIds,
    method: 'delete'
  });
};

export const publishAchievement = (achievementId: string | number) => {
  return request({
    url: '/rpm/project/achievement/publish/' + achievementId,
    method: 'put'
  });
};

export const listPublishedAchievement = (query?: Record<string, any>): AxiosPromise<AchievementVO[]> => {
  return request({
    url: '/rpm/project/achievement/published/list',
    method: 'get',
    params: query
  });
};
