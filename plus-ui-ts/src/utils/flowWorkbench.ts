export const rpmFlowOptions = [
  { value: 'rpm_project_pre_apply', label: '预申报审批' },
  { value: 'rpm_project_approval', label: '立项审批' },
  { value: 'rpm_project_status_request', label: '状态变更' },
  { value: 'rpm_project_change', label: '字段变更' },
  { value: 'rpm_project_acceptance', label: '验收评审' },
  { value: 'rpm_collection_submit', label: '归集报批' },
  { value: 'rpm_project_terminate', label: '项目终止' },
  { value: 'rpm_project_closure', label: '结题完结' },
  { value: 'rpm_project_upgrade', label: '升类申报' }
];

export const statusText = (status: string, t: (key: string) => string): string => {
  const key = `workflowWorkbench.statusMap.${status}`;
  const translated = t(key);
  return translated === key ? status : translated;
};

export const resolveCategory = (row?: { flowCode?: string; categoryLabel?: string; categoryName?: string }): string => {
  if (row?.categoryLabel) {
    return row.categoryLabel;
  }
  const hit = rpmFlowOptions.find((opt) => opt.value === row?.flowCode);
  if (hit) {
    return hit.label;
  }
  return row?.categoryName || '';
};

export const statusTag = (status: string): 'success' | 'warning' | 'danger' | 'info' => {
  if (status === 'waiting') return 'warning';
  if (status === 'finish') return 'success';
  if (status === 'back') return 'danger';
  if (status === 'cancel' || status === 'invalid' || status === 'termination') return 'info';
  return 'info';
};
