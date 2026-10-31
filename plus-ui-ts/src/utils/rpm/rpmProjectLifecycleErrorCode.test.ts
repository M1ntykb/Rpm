import { describe, expect, it } from 'vitest';
import {
  RPM_PROJECT_LIFECYCLE_ERROR_CODE_MAX,
  isRpmProjectLifecycleErrorCode,
  resolveRpmProjectLifecycleErrorMessage
} from './rpmProjectLifecycleErrorCode';

describe('rpmProjectLifecycleErrorCode archive range', () => {
  it('覆盖确认归档业务码 520841–520844', () => {
    expect(RPM_PROJECT_LIFECYCLE_ERROR_CODE_MAX).toBe(520844);
    expect(isRpmProjectLifecycleErrorCode(520841)).toBe(true);
    expect(isRpmProjectLifecycleErrorCode(520844)).toBe(true);
    expect(isRpmProjectLifecycleErrorCode(520845)).toBe(false);
  });

  it('解析归档错误码为中文文案（非空）', () => {
    for (const code of [520841, 520842, 520843, 520844]) {
      const msg = resolveRpmProjectLifecycleErrorMessage(code, 'fallback');
      expect(msg).toBeTruthy();
      expect(msg).not.toBe('fallback');
    }
  });

  it('520842 引导历史补录而非混用本入口', () => {
    const msg = resolveRpmProjectLifecycleErrorMessage(520842, '');
    expect(String(msg)).toMatch(/历史/);
  });
});
