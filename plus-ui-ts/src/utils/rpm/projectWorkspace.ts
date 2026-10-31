import { resolveRouteEntityId } from './resolveRouteQueryId';

export type ProjectWorkspaceKey =
  | 'overview'
  | 'periodRecord'
  | 'projectFile'
  | 'budgetExecution'
  | 'collectionSubmit'
  | 'achievement'
  | 'achievementCollection'
  | 'processTrace'
  | 'startupPlan';

/** Each panel requires all of its list/summary permissions before mounting. */
export const PROJECT_WORKSPACE_PERMISSIONS: Record<ProjectWorkspaceKey, string[]> = {
  overview: ['rpm:project:query'],
  periodRecord: ['rpm:periodRecord:list'],
  projectFile: ['rpm:projectFile:list'],
  budgetExecution: ['rpm:budgetExec:list'],
  collectionSubmit: ['rpm:changeReq:list'],
  achievement: ['rpm:achievement:list'],
  achievementCollection: ['rpm:achievementCollection:list', 'rpm:achievementCollection:query'],
  processTrace: ['rpm:processRecord:query'],
  startupPlan: ['rpm:milestone:add']
};

export const canOpenProjectWorkspace = (key: ProjectWorkspaceKey, hasPermission: (permission: string) => boolean): boolean =>
  PROJECT_WORKSPACE_PERMISSIONS[key].every(hasPermission);

/** A bound project never falls back to the containing page's route. */
export const resolveWorkspaceProjectId = (boundProjectId: unknown, routeProjectId: unknown, embedded = false): string | undefined =>
  resolveRouteEntityId(boundProjectId == null && !embedded ? routeProjectId : boundProjectId);

export const projectWorkspaceForTrace = (traceType: string | undefined): ProjectWorkspaceKey | undefined => {
  switch (traceType) {
    case 'ACHIEVEMENT':
      return 'achievement';
    case 'PROJECT_FILE':
      return 'projectFile';
    case 'PERIOD_RECORD':
      return 'periodRecord';
    case 'BUDGET_EXEC':
      return 'budgetExecution';
    case 'MILESTONE':
      return 'overview';
    default:
      return undefined;
  }
};
