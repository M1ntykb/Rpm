import { describe, expect, it } from 'vitest';
import {
  collectSatelliteWarningKeys,
  resolveSatelliteRequestPlan,
  satelliteSectionEmptyKind,
  softLoadSatellite,
  shouldRequestSatellite
} from './projectDetailSatellite';

describe('projectDetailSatellite', () => {
  it('gates milestone/achievement by list permission and keeps project:query modules', () => {
    const adminLike = (p: string) => p === 'rpm:project:query' || p === 'rpm:projectArchive:confirm';
    const plan = resolveSatelliteRequestPlan(adminLike);
    expect(plan.overview).toBe(true);
    expect(plan.closure).toBe(true);
    expect(plan.lifecycle).toBe(true);
    expect(plan.milestone).toBe(false);
    expect(plan.achievement).toBe(false);
    expect(plan.budgetExec).toBe(false);
    expect(plan.upgrade).toBe(false);
    expect(shouldRequestSatellite('accuracy', (p) => p === 'rpm:project:list')).toBe(true);
  });

  it('softLoadSatellite skips without calling loader when disabled', async () => {
    let called = false;
    const res = await softLoadSatellite(
      false,
      async () => {
        called = true;
        return [1];
      },
      []
    );
    expect(called).toBe(false);
    expect(res).toEqual({ status: 'skipped', data: [] });
  });

  it('softLoadSatellite marks unavailable on failure without throwing', async () => {
    const res = await softLoadSatellite(
      true,
      async () => {
        throw new Error('403');
      },
      []
    );
    expect(res.status).toBe('unavailable');
    expect(res.data).toEqual([]);
  });

  it('collectSatelliteWarningKeys only includes unavailable', () => {
    expect(
      collectSatelliteWarningKeys({
        milestone: 'skipped',
        achievement: 'unavailable',
        overview: 'ok'
      })
    ).toEqual(['achievement']);
  });

  it('satelliteSectionEmptyKind distinguishes noAccess / loadFailed / empty', () => {
    expect(satelliteSectionEmptyKind('skipped')).toBe('noAccess');
    expect(satelliteSectionEmptyKind('unavailable')).toBe('loadFailed');
    expect(satelliteSectionEmptyKind('ok')).toBe('empty');
    expect(satelliteSectionEmptyKind(undefined)).toBe('empty');
  });
});
