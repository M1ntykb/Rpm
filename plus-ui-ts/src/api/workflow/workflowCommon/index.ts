import { RouterJumpVo } from '@/api/workflow/workflowCommon/types';

/** 科研模块相关流程在节点未配置表单路径时的统一办理页（与 dynamicRoutes 一致） */
export const RPM_WORKFLOW_HANDLE_PATH = '/workflow/rpmFlow/handle/index';

export default {
  routerJump(routerJumpVo: RouterJumpVo, proxy) {
    proxy.$tab.closePage(proxy.$route);
    let path = routerJumpVo.formPath?.trim();
    const fc = routerJumpVo.flowCode?.trim();
    if (!path && fc?.startsWith('rpm_')) {
      path = RPM_WORKFLOW_HANDLE_PATH;
    }
    if (!path) {
      proxy?.$modal?.msgError?.(
        proxy?.$t?.('workflowTaskWait.formPathMissing') || '任务未配置审批表单路径（formPath），请联系管理员在流程定义中维护'
      );
      return;
    }
    const query: Record<string, string | number> = {
      id: routerJumpVo.businessId,
      type: routerJumpVo.type
    };
    const rawTaskId = routerJumpVo.taskId as string | number | undefined | null;
    if (rawTaskId != null && String(rawTaskId).trim() !== '') {
      query.taskId = rawTaskId;
    }
    if (fc) {
      query.flowCode = fc;
    }
    proxy.$router.push({ path, query });
  }
};
