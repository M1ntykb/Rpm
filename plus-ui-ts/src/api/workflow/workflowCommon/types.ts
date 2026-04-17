export interface RouterJumpVo {
  businessId: string;
  /** 待办任务 id；我发起的科研流程查看场景可不传，避免误用流程实例 id 调用 getTask */
  taskId?: string | number;
  type: string;
  formCustom: string;
  formPath: string;
  /** 流程定义编码；用于表单路径为空时对科研类流程（rpm_*）回退到统一办理页 */
  flowCode?: string;
}

export interface StartProcessBo {
  businessId: string | number;
  flowCode: string;
  variables: any;
  bizExt: any;
}
