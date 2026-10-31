import { describe, expect, it } from 'vitest';
import {
  JAVA_LONG_MAX_DECIMAL,
  applyRouteProjectIdToQuery,
  isValidJavaLongIdString,
  resolveRouteEntityId,
  resolveRouteQueryId
} from './resolveRouteQueryId';

describe('resolveRouteQueryId', () => {
  it('保留单个非空字符串与数字', () => {
    expect(resolveRouteQueryId('510001')).toBe('510001');
    expect(resolveRouteQueryId(510001)).toBe('510001');
  });

  it('数组取首个有效值，空首项视为无效', () => {
    expect(resolveRouteQueryId(['490101', 'ignored'])).toBe('490101');
    expect(resolveRouteQueryId([null, 'x'])).toBeUndefined();
    expect(resolveRouteQueryId([])).toBeUndefined();
  });

  it('拒绝空串与空白', () => {
    expect(resolveRouteQueryId(undefined)).toBeUndefined();
    expect(resolveRouteQueryId(null)).toBeUndefined();
    expect(resolveRouteQueryId('')).toBeUndefined();
    expect(resolveRouteQueryId('   ')).toBeUndefined();
  });
});

describe('isValidJavaLongIdString / resolveRouteEntityId', () => {
  it('接受合法短 ID 与 19 位雪花（字符串保真）', () => {
    expect(isValidJavaLongIdString('490201')).toBe(true);
    const snowflake = '1234567890123456789';
    expect(snowflake.length).toBe(19);
    expect(isValidJavaLongIdString(snowflake)).toBe(true);
    expect(resolveRouteEntityId(snowflake)).toBe(snowflake);
    expect(resolveRouteEntityId(snowflake)).not.toBe(Number(snowflake) as unknown as string);
  });

  it('接受 Long.MAX_VALUE，拒绝 MAX+1 与更长数字', () => {
    expect(isValidJavaLongIdString(JAVA_LONG_MAX_DECIMAL)).toBe(true);
    expect(resolveRouteEntityId(JAVA_LONG_MAX_DECIMAL)).toBe(JAVA_LONG_MAX_DECIMAL);
    expect(isValidJavaLongIdString('9223372036854775808')).toBe(false);
    expect(resolveRouteEntityId('9223372036854775808')).toBeUndefined();
    expect(isValidJavaLongIdString('92233720368547758070')).toBe(false);
  });

  it('拒绝 0、负数、前导零、小数、字母', () => {
    expect(resolveRouteEntityId('0')).toBeUndefined();
    expect(resolveRouteEntityId('-1')).toBeUndefined();
    expect(resolveRouteEntityId('-490201')).toBeUndefined();
    expect(resolveRouteEntityId('0123')).toBeUndefined();
    expect(resolveRouteEntityId('12.3')).toBeUndefined();
    expect(resolveRouteEntityId('invalid-project-id-0')).toBeUndefined();
    expect(resolveRouteEntityId('abc')).toBeUndefined();
  });

  it('多值数组只取首项并校验；次项非法不影响首项合法', () => {
    expect(resolveRouteEntityId(['490201', 'bad'])).toBe('490201');
    expect(resolveRouteEntityId(['bad', '490201'])).toBeUndefined();
    expect(resolveRouteEntityId(['0', '490201'])).toBeUndefined();
  });
});

describe('applyRouteProjectIdToQuery', () => {
  it('路由带新合法 projectId 时更新筛选并返回 true', () => {
    let current: string | number | undefined = 'A';
    // 'A' 非法，先用合法 ID
    current = '490201';
    const changed = applyRouteProjectIdToQuery('490202', current, (id) => {
      current = id;
    });
    expect(changed).toBe(true);
    expect(current).toBe('490202');
  });

  it('优先使用选项中的原始 value 类型，避免 select 失配', () => {
    let current: string | number | undefined;
    const options = [{ value: 510001 as string | number }];
    const changed = applyRouteProjectIdToQuery(
      '510001',
      current,
      (id) => {
        current = id;
      },
      options
    );
    expect(changed).toBe(true);
    expect(current).toBe(510001);
  });

  it('同一 projectId 重复进入不触发刷新', () => {
    let calls = 0;
    const changed = applyRouteProjectIdToQuery('490201', '490201', () => {
      calls += 1;
    });
    expect(changed).toBe(false);
    expect(calls).toBe(0);
  });

  it('无 projectId 或非法 ID 时保持现状（不清空用户手选）', () => {
    let current: string | number | undefined = '490201';
    expect(
      applyRouteProjectIdToQuery(undefined, current, (id) => {
        current = id;
      })
    ).toBe(false);
    expect(current).toBe('490201');
    expect(
      applyRouteProjectIdToQuery('invalid-project-id-0', current, (id) => {
        current = id;
      })
    ).toBe(false);
    expect(current).toBe('490201');
  });

  it('19 位雪花以字符串写入，避免 Number 精度丢失', () => {
    let current: string | number | undefined;
    const snowflake = '1234567890123456789';
    applyRouteProjectIdToQuery(snowflake, current, (id) => {
      current = id;
    });
    expect(current).toBe(snowflake);
    expect(typeof current).toBe('string');
  });
});
