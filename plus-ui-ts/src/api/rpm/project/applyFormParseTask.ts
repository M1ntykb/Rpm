import request from '@/utils/request';
import { AxiosPromise } from 'axios';
import type { ApplyFormParseVO } from './applyForm';

/**
 * 申报表异步解析任务状态（与后端 RpmApplyFormParseTaskVo 对齐）。
 */
export interface ApplyFormParseTaskVO {
  taskId: number;
  projectId: number;
  ossId: number;
  /** PENDING / RUNNING / SUCCESS / FAILED / CANCELED */
  status: 'PENDING' | 'RUNNING' | 'SUCCESS' | 'FAILED' | 'CANCELED';
  /** DOWNLOAD / EXTRACT_TEXT / OCR_FULL / OCR_MEMBER / PARSE_TEMPLATE / DONE */
  stage?: string | null;
  progress?: number;
  viaOcr?: boolean | null;
  elapsedMs?: number | null;
  resultVo?: ApplyFormParseVO | null;
  failMsg?: string | null;
  startedTime?: string | null;
  finishedTime?: string | null;
}

/**
 * 前端灰度开关：是否走异步解析（A 方案）。
 * 与后端 rpm.apply-form.async-enabled 配置保持一致；切换时两端需同步。
 * - false：走同步 parseApplyFormFromAttachment（受后端 Semaphore(2) 限流）
 * - true（dev 默认）：走 submitParseTask + 进度对话框 + 2s 轮询
 */
export const APPLY_FORM_ASYNC_ENABLED = true;

/** 轮询间隔（ms），与后端总超时 15min 配套 */
export const APPLY_FORM_PARSE_POLL_INTERVAL_MS = 2000;
/** 轮询总超时（ms），超时提示改用手工录入或 docx */
export const APPLY_FORM_PARSE_POLL_TIMEOUT_MS = 15 * 60 * 1000;

/** 提交异步解析任务 */
export const submitParseTask = (
  projectId: string | number,
  ossId: string | number
): AxiosPromise<ApplyFormParseTaskVO> => {
  return request({
    url: '/rpm/project/applyForm/parseTask',
    method: 'post',
    params: { projectId, ossId }
  });
};

/** 查询异步解析任务状态（前端 2s 轮询） */
export const queryParseTask = (taskId: string | number): AxiosPromise<ApplyFormParseTaskVO> => {
  return request({
    url: `/rpm/project/applyForm/parseTask/${taskId}`,
    method: 'get'
  });
};

/** 取消异步解析任务 */
export const cancelParseTask = (taskId: string | number): AxiosPromise<void> => {
  return request({
    url: `/rpm/project/applyForm/parseTask/${taskId}`,
    method: 'delete'
  });
};

/** 查询项目的活跃解析任务（重新进入页面时恢复进度） */
export const listActiveParseTasks = (
  projectId: string | number,
  ossId?: string | number
): AxiosPromise<ApplyFormParseTaskVO[]> => {
  return request({
    url: '/rpm/project/applyForm/parseTask/active',
    method: 'get',
    params: { projectId, ossId }
  });
};
