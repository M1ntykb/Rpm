import { FlowTaskVO } from '@/api/workflow/task/types';

export interface FlowInstanceQuery extends PageQuery {
  category?: string | number;
  nodeName?: string;
  flowCode?: string;
  flowName?: string;
  createByIds?: Array<string | number>;
  businessId?: string;
  businessTitle?: string;
  flowStatus?: string;
  rpmOnly?: boolean;
  beginTime?: string;
  endTime?: string;
}

export interface FlowInstanceVO extends BaseEntity {
  id: string | number;
  definitionId: string;
  flowName: string;
  flowCode: string;
  nodeName?: string;
  version: string;
  businessId: string;
  activityStatus: number;
  tenantId: string;
  createTime: string;
  createBy: string;
  flowStatus: string;
  flowStatusName: string;
  flowTaskList: FlowTaskVO[];
  businessCode: string;
  businessTitle: string;
  categoryName?: string;
  categoryLabel?: string;
  updateTime?: string;
}

export interface FlowRouteNodeVO {
  nodeCode: string;
  nodeName: string;
  state: 'start' | 'end' | 'done' | 'current' | 'skipped' | 'upcoming';
  assigneeNames?: string[];
  message?: string;
  finishTime?: string;
}

export interface FlowInstanceRouteVO {
  instanceId: string | number;
  businessId: string;
  flowCode: string;
  flowName: string;
  categoryName?: string;
  businessTitle?: string;
  businessCode?: string;
  flowStatus?: string;
  skipDeptLeader?: boolean;
  nodes: FlowRouteNodeVO[];
}
