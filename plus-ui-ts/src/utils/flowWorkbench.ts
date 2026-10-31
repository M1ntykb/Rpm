import i18n from '@/lang/index';

export const rpmFlowOptions = [
  { value: 'rpm_project_pre_apply' },
  { value: 'rpm_project_approval' },
  { value: 'rpm_project_status_request' },
  { value: 'rpm_project_change' },
  { value: 'rpm_project_acceptance' },
  { value: 'rpm_collection_submit' },
  { value: 'rpm_project_terminate' },
  { value: 'rpm_project_closure' },
  { value: 'rpm_project_upgrade' }
];

export const flowOptionLabel = (value: string): string => {
  const key = `workflowWorkbench.flow.${value}`;
  return i18n.global.te(key) ? String(i18n.global.t(key)) : value;
};

export const statusText = (status: string, t: (key: string) => string): string => {
  const key = `workflowWorkbench.statusMap.${status}`;
  const translated = t(key);
  return translated === key ? status : translated;
};

export const resolveCategory = (row?: { flowCode?: string; categoryLabel?: string; categoryName?: string }): string => {
  if (row?.flowCode) {
    const key = `workflowWorkbench.flow.${row.flowCode}`;
    if (i18n.global.te(key)) {
      return String(i18n.global.t(key));
    }
  }
  if (row?.categoryLabel) {
    return row.categoryLabel;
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
