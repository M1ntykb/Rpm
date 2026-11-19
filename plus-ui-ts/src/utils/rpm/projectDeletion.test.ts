import { describe, expect, it } from 'vitest';
import { getDeletableProjectIds, isDeletedProjectView, isProjectDeletionRelatedView } from './projectDeletion';

describe('getDeletableProjectIds', () => {
  it('preserves snowflake IDs and deduplicates eligible projects', () => {
    const rows = [
      { projectId: '1943591248793972736', deletable: true },
      { projectId: 31, deletable: true },
      { projectId: '31', deletable: true }
    ];
    expect(getDeletableProjectIds(rows)).toEqual(['1943591248793972736', '31']);
  });

  it('rejects the entire selection when any row is inaccessible or lacks a valid project ID', () => {
    const owned = { projectId: 31, deletable: true };
    expect(getDeletableProjectIds([owned, { projectId: 32, deletable: false }])).toEqual([]);
    expect(getDeletableProjectIds([owned, { projectId: 32 }])).toEqual([]);
    expect(getDeletableProjectIds([owned, { projectId: '', deletable: true }])).toEqual([]);
    expect(getDeletableProjectIds([])).toEqual([]);
  });
});

describe('project deletion tabs', () => {
  const ids = new Set(['1943591248793972736']);
  const path = '/workflow/rpmFlow/handle/index';
  const id = '1943591248793972736';

  it('invalidates research and workflow views without evicting unrelated system pages', () => {
    expect(isProjectDeletionRelatedView('/index')).toBe(true);
    expect(isProjectDeletionRelatedView('/rpm/funding/budgetExecution')).toBe(true);
    expect(isProjectDeletionRelatedView('/task/taskWaiting')).toBe(true);
    expect(isProjectDeletionRelatedView('/workflow/monitor/processInstance')).toBe(true);
    expect(isProjectDeletionRelatedView('/workflow/processDefinition')).toBe(false);
    expect(isProjectDeletionRelatedView('/system/user')).toBe(false);
  });

  it('closes project-scoped tabs and linked project approval tabs', () => {
    expect(isDeletedProjectView({ path: '/rpm/execution/projectDetail', query: { projectId: id } }, ids)).toBe(true);
    expect(isDeletedProjectView({ path, query: { id: id + ':rpm_project_pre_apply:1' } }, ids)).toBe(true);
    expect(isDeletedProjectView({ path, query: { id, flowCode: 'rpm_project_approval' } }, ids)).toBe(true);
  });

  it('preserves global lists, other projects and workflow tabs that use a different business entity', () => {
    expect(isDeletedProjectView({ path: '/index' }, ids)).toBe(false);
    expect(isDeletedProjectView({ path: '/rpm/execution/projectManage', query: {} }, ids)).toBe(false);
    expect(isDeletedProjectView({ path: '/rpm/execution/projectDetail', query: { projectId: '32' } }, ids)).toBe(false);
    expect(isDeletedProjectView({ path, query: { id: id + ':rpm_project_change:1' } }, ids)).toBe(false);
  });
});
