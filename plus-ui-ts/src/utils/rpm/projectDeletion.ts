import type { ProjectVO } from '@/api/rpm/project/types';
import type { RouteLocationNormalized } from 'vue-router';
import { resolveRouteEntityId } from './resolveRouteQueryId';

export const getDeletableProjectIds = (rows: Pick<ProjectVO, 'projectId' | 'deletable'>[]): string[] => {
  const ids = new Set<string>();
  for (const row of rows) {
    const id = resolveRouteEntityId(row.projectId);
    if (row.deletable !== true || id == null) return [];
    ids.add(id);
  }
  return [...ids];
};

export const isProjectDeletionRelatedView = (path: string): boolean => {
  return path === '/index' || /^\/(?:rpm|rpmapproval|task|workflow\/(?:monitor|processInstance|rpmFlow))(?:\/|$)/i.test(path);
};

export const isDeletedProjectView = (view: { path?: string; query?: RouteLocationNormalized['query'] }, ids: ReadonlySet<string>): boolean => {
  if (!view.path || !isProjectDeletionRelatedView(view.path)) return false;
  const query = view.query ?? {};
  const projectId = resolveRouteEntityId(query.projectId);
  if (projectId != null && ids.has(projectId)) return true;

  // 办理页的流程业务键也可能是变更、验收等申请 ID。只从项目本身的流程键提取项目 ID。
  if (view.path !== '/workflow/rpmFlow/handle/index') return false;
  const key = typeof query.id === 'string' ? query.id : '';
  const [entityId, code] = key.split(':');
  const flowCode = code || query.flowCode;
  return (flowCode === 'rpm_project_pre_apply' || flowCode === 'rpm_project_approval') && ids.has(entityId);
};
