import { ref, onBeforeUnmount } from 'vue';
import {
  APPLY_FORM_PARSE_POLL_INTERVAL_MS,
  APPLY_FORM_PARSE_POLL_TIMEOUT_MS,
  cancelParseTask,
  queryParseTask,
  submitParseTask,
  type ApplyFormParseTaskVO
} from '@/api/rpm/project/applyFormParseTask';
import type { ApplyFormParseVO } from '@/api/rpm/project/applyForm';
import i18n from '@/lang/index';

const parseMsg = (key: string) => String(i18n.global.t(`projectApply.parse.async.${key}`));

/**
 * 申报表异步解析任务轮询 composable（A 方案）。
 *
 * 用法：
 *   const parseTask = useApplyFormParseTask();
 *   await parseTask.start(projectId, ossId, {
 *     onProgress: (vo) => { ... },          // 每次 poll 回调，用于驱动进度对话框
 *     onSuccess: (resultVo) => { ... },     // status=SUCCESS
 *     onFail: (msg) => { ... },             // status=FAILED/CANCELED/超时
 *   });
 *   parseTask.stop();                       // 页面卸载/对话框关闭时停止轮询（任务后台继续）
 *
 * 轮询：2s 间隔 / 总超时 15min；超时提示「解析超时，请改用手工录入或上传 docx」。
 * 取消：调 cancelParseTask；后端 PENDING 立即终结 / RUNNING 在下个阶段检查点退出。
 */
export function useApplyFormParseTask() {
  const polling = ref(false);
  const task = ref<ApplyFormParseTaskVO | null>(null);
  let timer: ReturnType<typeof setTimeout> | null = null;
  let startedAt = 0;

  const clearTimer = () => {
    if (timer) {
      clearTimeout(timer);
      timer = null;
    }
  };

  const stop = () => {
    polling.value = false;
    clearTimer();
  };

  interface StartHandlers {
    onProgress?: (vo: ApplyFormParseTaskVO) => void;
    onSuccess?: (resultVo: ApplyFormParseVO) => void;
    onFail?: (msg: string, code: 'FAILED' | 'CANCELED' | 'TIMEOUT') => void;
  }

  const pollOnce = async (taskId: number, handlers: StartHandlers): Promise<boolean> => {
    const res = await queryParseTask(taskId);
    const vo = res.data as ApplyFormParseTaskVO;
    task.value = vo;
    handlers.onProgress?.(vo);
    if (vo.status === 'SUCCESS') {
      stop();
      if (vo.resultVo) {
        handlers.onSuccess?.(vo.resultVo);
      } else {
        handlers.onFail?.(parseMsg('emptyResult'), 'FAILED');
      }
      return true;
    }
    if (vo.status === 'FAILED') {
      stop();
      handlers.onFail?.(vo.failMsg || parseMsg('failed'), 'FAILED');
      return true;
    }
    if (vo.status === 'CANCELED') {
      stop();
      handlers.onFail?.(parseMsg('canceled'), 'CANCELED');
      return true;
    }
    // PENDING / RUNNING 继续轮询
    if (Date.now() - startedAt > APPLY_FORM_PARSE_POLL_TIMEOUT_MS) {
      stop();
      handlers.onFail?.(parseMsg('timeout'), 'TIMEOUT');
      return true;
    }
    return false;
  };

  const startPolling = (taskId: number, handlers: StartHandlers) => {
    polling.value = true;
    startedAt = Date.now();
    const loop = async () => {
      if (!polling.value) return;
      try {
        const done = await pollOnce(taskId, handlers);
        if (done) return;
      } catch {
        // 网络异常：停止轮询，交由 axios 拦截器提示
        stop();
        handlers.onFail?.(parseMsg('queryFailed'), 'FAILED');
        return;
      }
      timer = setTimeout(loop, APPLY_FORM_PARSE_POLL_INTERVAL_MS);
    };
    timer = setTimeout(loop, APPLY_FORM_PARSE_POLL_INTERVAL_MS);
  };

  /**
   * 启动异步解析：提交任务 → 开始轮询。
   * 返回 true 表示已提交（轮询进行中），false 表示提交失败（onFail 已触发）。
   */
  const start = async (projectId: string | number, ossId: string | number, handlers: StartHandlers): Promise<boolean> => {
    stop();
    try {
      const res = await submitParseTask(projectId, ossId);
      const vo = res.data as ApplyFormParseTaskVO;
      task.value = vo;
      // 提交即终态（缓存命中或池满）：直接派发
      if (vo.status === 'SUCCESS') {
        handlers.onProgress?.(vo);
        if (vo.resultVo) handlers.onSuccess?.(vo.resultVo);
        else handlers.onFail?.(parseMsg('emptyResult'), 'FAILED');
        return true;
      }
      if (vo.status === 'FAILED') {
        handlers.onProgress?.(vo);
        handlers.onFail?.(vo.failMsg || parseMsg('failed'), 'FAILED');
        return true;
      }
      handlers.onProgress?.(vo);
      startPolling(vo.taskId, handlers);
      return true;
    } catch {
      handlers.onFail?.(parseMsg('submitFailed'), 'FAILED');
      return false;
    }
  };

  const cancel = async (): Promise<void> => {
    const tid = task.value?.taskId;
    if (!tid) return;
    try {
      await cancelParseTask(tid);
    } finally {
      stop();
    }
  };

  /**
   * 接续已有任务的轮询（页面重新进入时按活跃任务恢复，不重新提交）。
   */
  const resume = (taskId: number, handlers: StartHandlers) => {
    stop();
    polling.value = true;
    startedAt = Date.now();
    // 立即先 poll 一次，再按间隔轮询
    const loop = async () => {
      if (!polling.value) return;
      try {
        const done = await pollOnce(taskId, handlers);
        if (done) return;
      } catch {
        stop();
        handlers.onFail?.(parseMsg('queryFailed'), 'FAILED');
        return;
      }
      timer = setTimeout(loop, APPLY_FORM_PARSE_POLL_INTERVAL_MS);
    };
    timer = setTimeout(loop, 0);
  };

  onBeforeUnmount(() => stop());

  return { polling, task, start, stop, cancel, resume };
}
