import type { Router } from 'vue-router';

export type ProjectChangeNavKind = 'field' | 'member' | 'status' | 'terminate' | 'collection';

const HUB_ROUTES: Record<ProjectChangeNavKind, { hub: string; legacy?: string; extraQuery?: Record<string, string> }> = {
  field: { hub: '/rpm/projectChange/index', legacy: '/rpm/changeRequest/index' },
  member: { hub: '/rpm/projectChange/memberChange', legacy: '/rpm/changeRequest/index', extraQuery: { memberFocus: '1' } },
  status: { hub: '/rpm/projectChange/statusRequest', legacy: '/rpm/statusRequest' },
  terminate: { hub: '/rpm/projectChange/statusRequest', legacy: '/rpm/statusRequest', extraQuery: { tab: 'terminate' } },
  collection: { hub: '/rpm/projectChange/collectionSubmit', legacy: '/rpm/collectionSubmit' }
};

export function resolveProjectChangePath(router: Router, kind: ProjectChangeNavKind): string {
  const cfg = HUB_ROUTES[kind];
  if (router.resolve({ path: cfg.hub }).matched.length > 0) {
    return cfg.hub;
  }
  return cfg.legacy ?? cfg.hub;
}

export function navigateProjectChange(router: Router, projectId: string | number, kind: ProjectChangeNavKind) {
  const cfg = HUB_ROUTES[kind];
  const path = resolveProjectChangePath(router, kind);
  router.push({
    path,
    query: {
      projectId: String(projectId),
      ...cfg.extraQuery
    }
  });
}
