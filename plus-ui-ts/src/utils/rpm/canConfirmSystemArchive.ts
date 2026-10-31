/**
 * 正常 SYSTEM 来源项目：结题完成后可由科研管理员确认归档。
 * 历史补录（HISTORICAL）不走本入口。
 */
export function canConfirmSystemArchive(detail: { projectStatus?: string | null; entrySource?: string | null }): boolean {
  if (detail.projectStatus !== 'COMPLETED') {
    return false;
  }
  const source = detail.entrySource;
  if (source != null && String(source).trim() !== '' && String(source) === 'HISTORICAL') {
    return false;
  }
  return true;
}
