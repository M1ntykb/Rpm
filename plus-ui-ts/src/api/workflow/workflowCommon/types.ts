export interface RouterJumpVo {
  businessId: string;
  taskId: string | number;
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
