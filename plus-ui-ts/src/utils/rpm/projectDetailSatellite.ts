/**
 * 项目详情附属模块：按查询权限决定是否请求；失败不拖垮核心详情。
 */

export type ProjectDetailSatelliteKey =
  | 'overview'
  | 'milestone'
  | 'budgetExec'
  | 'achievement'
  | 'closure'
  | 'upgrade'
  | 'lifecycle'
  | 'accuracy';

/** ok=成功；skipped=无权限未请求；unavailable=已请求但失败（权限/网络/业务） */
export type SatelliteLoadStatus = 'ok' | 'skipped' | 'unavailable';

export type SatellitePermissionChecker = (permission: string) => boolean;

/** 各附属接口对应的查询权限（与后端 @SaCheckPermission 对齐） */
export const PROJECT_DETAIL_SATELLITE_PERMS: Record<ProjectDetailSatelliteKey, string[]> = {
  overview: ['rpm:project:query'],
  milestone: ['rpm:milestone:list'],
  budgetExec: ['rpm:budgetExec:list'],
  achievement: ['rpm:achievement:list'],
  closure: ['rpm:project:query'],
  upgrade: ['rpm:upgrade:list'],
  lifecycle: ['rpm:project:query'],
  accuracy: ['rpm:project:list', 'rpm:projectArchive:list']
};

export const shouldRequestSatellite = (key: ProjectDetailSatelliteKey, hasPermi: SatellitePermissionChecker): boolean => {
  const perms = PROJECT_DETAIL_SATELLITE_PERMS[key];
  return perms.some((p) => hasPermi(p));
};

export const resolveSatelliteRequestPlan = (hasPermi: SatellitePermissionChecker): Record<ProjectDetailSatelliteKey, boolean> => {
  const keys = Object.keys(PROJECT_DETAIL_SATELLITE_PERMS) as ProjectDetailSatelliteKey[];
  const plan = {} as Record<ProjectDetailSatelliteKey, boolean>;
  for (const key of keys) {
    plan[key] = shouldRequestSatellite(key, hasPermi);
  }
  return plan;
};

export type SoftSatelliteResult<T> = {
  status: SatelliteLoadStatus;
  data: T;
};

/**
 * 无权限 → skipped；有权限则执行 loader，失败 → unavailable（不抛出）。
 */
export const softLoadSatellite = async <T>(
  enabled: boolean,
  loader: () => Promise<T>,
  empty: T
): Promise<SoftSatelliteResult<T>> => {
  if (!enabled) {
    return { status: 'skipped', data: empty };
  }
  try {
    const data = await loader();
    return { status: 'ok', data };
  } catch {
    return { status: 'unavailable', data: empty };
  }
};

/** 顶部提示：仅汇总「已请求但失败」的附属模块（skipped 在区块内单独标明无权限） */
export const collectSatelliteWarningKeys = (statusMap: Partial<Record<ProjectDetailSatelliteKey, SatelliteLoadStatus>>): ProjectDetailSatelliteKey[] => {
  const keys = Object.keys(statusMap) as ProjectDetailSatelliteKey[];
  return keys.filter((k) => statusMap[k] === 'unavailable');
};

export const satelliteSectionEmptyKind = (status: SatelliteLoadStatus | undefined): 'empty' | 'noAccess' | 'loadFailed' => {
  if (status === 'skipped') return 'noAccess';
  if (status === 'unavailable') return 'loadFailed';
  return 'empty';
};
