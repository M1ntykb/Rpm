import { describe, expect, it } from 'vitest';
import { canOpenProjectWorkspace, projectWorkspaceForTrace, resolveWorkspaceProjectId } from './projectWorkspace';

describe('project workspace context', () => {
  it('keeps the bound project when the containing route refers to a different project', () => {
    expect(resolveWorkspaceProjectId('2077582398139064322', '510001')).toBe('2077582398139064322');
    expect(resolveWorkspaceProjectId(undefined, ['510001', '510002'])).toBe('510001');
  });

  it('does not fall back to another project when the bound ID is invalid', () => {
    expect(resolveWorkspaceProjectId('invalid', '510001')).toBeUndefined();
    expect(resolveWorkspaceProjectId('', '510001')).toBeUndefined();
    expect(resolveWorkspaceProjectId(undefined, '510001', true)).toBeUndefined();
  });

  it('requires both list and summary access before opening achievement collection', () => {
    expect(canOpenProjectWorkspace('achievementCollection', (p) => p === 'rpm:achievementCollection:query')).toBe(false);
    expect(canOpenProjectWorkspace('achievementCollection', (p) => p.startsWith('rpm:achievementCollection:'))).toBe(true);
    expect(canOpenProjectWorkspace('projectFile', (p) => p === 'rpm:projectFile:list')).toBe(true);
    expect(canOpenProjectWorkspace('budgetExecution', () => false)).toBe(false);
  });

  it('keeps common trace source navigation inside the same project workspace', () => {
    expect(projectWorkspaceForTrace('ACHIEVEMENT')).toBe('achievement');
    expect(projectWorkspaceForTrace('PERIOD_RECORD')).toBe('periodRecord');
    expect(projectWorkspaceForTrace('PROJECT_FILE')).toBe('projectFile');
    expect(projectWorkspaceForTrace('BUDGET_EXEC')).toBe('budgetExecution');
    expect(projectWorkspaceForTrace('MILESTONE')).toBe('overview');
    expect(projectWorkspaceForTrace('unknown')).toBeUndefined();
  });
});
