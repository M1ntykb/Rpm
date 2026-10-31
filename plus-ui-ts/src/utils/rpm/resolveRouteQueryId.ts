/**
 * Java `long` 最大值的十进制字符串（勿用 Number，以免超过 2^53-1 丢精度）。
 */
export const JAVA_LONG_MAX_DECIMAL = '9223372036854775807';

/**
 * 将 vue-router 的 query 值规范化为单个非空字符串。
 * 数组取首项；空串 / null / undefined 返回 undefined。
 * 不做业务合法性校验（可能含字母等）。
 */
export function resolveRouteQueryId(raw: unknown): string | undefined {
  const value = Array.isArray(raw) ? raw[0] : raw;
  if (value == null) {
    return undefined;
  }
  const normalized = String(value).trim();
  return normalized === '' ? undefined : normalized;
}

/**
 * 是否为可交给后端 Long 绑定的正整数 ID 字符串。
 * - 仅 `[1-9]\d*`（无符号、无前导零、无小数）
 * - 不超过 Java Long.MAX_VALUE
 * - 返回值始终以字符串保真（含合法 19 位雪花）
 */
export function isValidJavaLongIdString(id: string): boolean {
  if (!/^[1-9]\d*$/.test(id)) {
    return false;
  }
  if (id.length > JAVA_LONG_MAX_DECIMAL.length) {
    return false;
  }
  if (id.length < JAVA_LONG_MAX_DECIMAL.length) {
    return true;
  }
  return id <= JAVA_LONG_MAX_DECIMAL;
}

/**
 * 路由实体 ID：规范化 + Java Long 正整数校验，非法则 undefined（调用方勿发详情请求）。
 */
export function resolveRouteEntityId(raw: unknown): string | undefined {
  const id = resolveRouteQueryId(raw);
  if (id == null || !isValidJavaLongIdString(id)) {
    return undefined;
  }
  return id;
}

/**
 * 将路由 projectId 同步到页面筛选态。
 * 仅接受合法 Long 正整数字符串；非法 query 不覆盖当前筛选。
 * @returns true 表示筛选值发生了变化，调用方应刷新列表
 */
export function applyRouteProjectIdToQuery(
  raw: unknown,
  current: string | number | undefined | null,
  setProjectId: (id: string | number) => void,
  projectOptions?: ReadonlyArray<{ value: string | number }>
): boolean {
  const id = resolveRouteEntityId(raw);
  if (id == null) {
    return false;
  }
  if (String(current ?? '') === id) {
    return false;
  }
  const matched = projectOptions?.find((opt) => String(opt.value) === id);
  setProjectId(matched ? matched.value : id);
  return true;
}
