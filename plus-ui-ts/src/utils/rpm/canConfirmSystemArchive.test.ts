import { describe, expect, it } from 'vitest';
import { canConfirmSystemArchive } from './canConfirmSystemArchive';

describe('canConfirmSystemArchive', () => {
  it('仅 COMPLETED 且非 HISTORICAL 可展示确认归档', () => {
    expect(canConfirmSystemArchive({ projectStatus: 'COMPLETED', entrySource: 'SYSTEM' })).toBe(true);
    expect(canConfirmSystemArchive({ projectStatus: 'COMPLETED', entrySource: undefined })).toBe(true);
    expect(canConfirmSystemArchive({ projectStatus: 'COMPLETED', entrySource: '' })).toBe(true);
    expect(canConfirmSystemArchive({ projectStatus: 'COMPLETED', entrySource: null })).toBe(true);
  });

  it('历史补录不展示（走历史归档确认）', () => {
    expect(canConfirmSystemArchive({ projectStatus: 'COMPLETED', entrySource: 'HISTORICAL' })).toBe(false);
  });

  it('非结题完成状态不展示', () => {
    expect(canConfirmSystemArchive({ projectStatus: 'IN_PROGRESS', entrySource: 'SYSTEM' })).toBe(false);
    expect(canConfirmSystemArchive({ projectStatus: 'CLOSING', entrySource: 'SYSTEM' })).toBe(false);
    expect(canConfirmSystemArchive({ projectStatus: 'ARCHIVED', entrySource: 'SYSTEM' })).toBe(false);
    expect(canConfirmSystemArchive({ projectStatus: undefined, entrySource: 'SYSTEM' })).toBe(false);
  });
});
