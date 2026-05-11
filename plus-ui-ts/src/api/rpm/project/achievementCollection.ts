import request from '@/utils/request';
import { AxiosPromise } from 'axios';
import type { AchievementStatsVO, AchievementVO } from '@/api/rpm/project/achievement';

export interface AchievementCollectionSummaryVO {
  projectId?: number;
  stats?: AchievementStatsVO;
  /** 后端 date 序列化为字符串 */
  lastPublishDate?: string;
}

export const getAchievementCollectionSummary = (projectId: string | number): AxiosPromise<AchievementCollectionSummaryVO> => {
  return request({
    url: '/rpm/project/achievementCollection/summary/' + projectId,
    method: 'get'
  });
};

export const getAchievementCollectionPortfolioSummary = (): AxiosPromise<AchievementCollectionSummaryVO> => {
  return request({
    url: '/rpm/project/achievementCollection/portfolio/summary',
    method: 'get'
  });
};

export const listAchievementCollection = (query?: Record<string, any>): AxiosPromise<AchievementVO[]> => {
  return request({
    url: '/rpm/project/achievementCollection/list',
    method: 'get',
    params: query
  });
};
