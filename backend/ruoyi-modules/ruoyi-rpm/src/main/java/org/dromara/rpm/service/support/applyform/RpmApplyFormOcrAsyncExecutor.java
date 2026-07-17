package org.dromara.rpm.service.support.applyform;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.rpm.domain.RpmApplyFormParseTask;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.dromara.rpm.mapper.RpmApplyFormParseTaskMapper;
import org.dromara.rpm.service.IRpmProjectApplyFormParseService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import cn.hutool.crypto.SecureUtil;

import java.util.Date;

/**
 * 申报表 OCR 异步执行器。
 * <p>由 {@link org.dromara.rpm.service.impl.RpmApplyFormParseTaskServiceImpl#submitTask} 调用，
 * 在 {@code ocrAsyncPool} 线程池中执行；通过 {@link TenantHelper#dynamic} 恢复租户上下文，
 * 通过 {@link DataPermissionHelper#ignore} 跳过数据权限（提交线程已完成项目/附件鉴权，
 * 异步线程无 Sa-Token 请求上下文，否则 {@code RpmProjectMapper#selectById} 会抛 SaTokenContextException），
 * 通过 {@link ParseProgressCallback} 在每个阶段回写 stage/progress 并检查取消标志。
 * <p>取消语义：RUNNING 任务被标 CANCELED 后，回调在下个 stage 检查点抛出
 * {@link ParseTaskCanceledException} 中断后续阶段，finally 补写 finished_time/elapsed_ms。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class RpmApplyFormOcrAsyncExecutor {

    private final RpmApplyFormParseTaskMapper taskMapper;
    private final IRpmProjectApplyFormParseService parseService;
    private final RpmApplyFormOcrResultCache resultCache;
    private final RpmApplyFormDelegatingOcrTextExtractor ocrRouter;

    /**
     * 异步执行解析任务。
     *
     * @param taskId    任务 ID
     * @param projectId 项目 ID
     * @param ossId     OSS ID
     * @param tenantId  提交线程捕获的租户 ID（null 表示租户未启用）
     * @param userId    提交线程捕获的用户 ID（用于日志，不强制写入）
     */
    @Async("ocrAsyncPool")
    public void executeAsync(Long taskId, Long projectId, Long ossId, String tenantId, Long userId) {
        long startTs = System.currentTimeMillis();
        Date now = new Date();
        // 1. 标记 RUNNING + startedTime + 初始阶段
        RpmApplyFormParseTask running = new RpmApplyFormParseTask();
        running.setTaskId(taskId);
        running.setTaskStatus(RpmApplyFormParseTask.STATUS_RUNNING);
        running.setStage(RpmApplyFormParseTask.STAGE_DOWNLOAD);
        running.setProgress(5);
        running.setStartedTime(now);
        taskMapper.updateById(running);

        try {
            // 2. 租户上下文 + 忽略数据权限：下载 → MD5 → 缓存命中判断 → 解析（或复用缓存）→ 回写缓存
            // submitTask 已在 HTTP 线程完成项目可见性与附件归属校验；此处勿再走需登录态的 DataPermission
            RpmApplyFormParseVo vo = TenantHelper.dynamic(tenantId, () -> DataPermissionHelper.ignore(() -> {
                ParseProgressCallback callback = new TaskProgressCallback(taskId);
                callback.update(RpmApplyFormParseTask.STAGE_DOWNLOAD, 5);
                byte[] bytes = parseService.downloadOssBytesForAsync(ossId);
                String md5 = SecureUtil.md5().digestHex(bytes);
                String engineId = ocrRouter.resolveActiveEngineId();
                // 回写 file_md5 便于运维排查与缓存键复现
                RpmApplyFormParseTask md5Update = new RpmApplyFormParseTask();
                md5Update.setTaskId(taskId);
                md5Update.setFileMd5(md5);
                taskMapper.updateById(md5Update);
                // 缓存命中：跳过 OCR 直接返回
                RpmApplyFormParseVo cached = resultCache.get(ossId, md5, engineId);
                if (cached != null) {
                    callback.update(RpmApplyFormParseTask.STAGE_DONE, 100);
                    log.info("applyForm parse task cache HIT taskId={} ossId={} md5={}", taskId, ossId, md5);
                    return cached;
                }
                // 缓存未命中：执行解析，成功后回写缓存
                RpmApplyFormParseVo parsed = parseService.doParseWithBytes(projectId, ossId, bytes, callback);
                resultCache.put(ossId, md5, engineId, parsed);
                return parsed;
            }));

            // 3. 成功：写 result_vo_json + viaOcr + SUCCESS + DONE
            RpmApplyFormParseTask success = new RpmApplyFormParseTask();
            success.setTaskId(taskId);
            success.setTaskStatus(RpmApplyFormParseTask.STATUS_SUCCESS);
            success.setStage(RpmApplyFormParseTask.STAGE_DONE);
            success.setProgress(100);
            success.setResultVoJson(JsonUtils.toJsonString(vo));
            success.setViaOcr(vo != null && StringUtils.isNotBlank(vo.getOcrEngine()) ? 1 : 0);
            success.setFinishedTime(new Date());
            success.setElapsedMs(System.currentTimeMillis() - startTs);
            taskMapper.updateById(success);
            log.info("applyForm parse task SUCCESS taskId={} projectId={} ossId={} elapsedMs={}",
                taskId, projectId, ossId, success.getElapsedMs());

        } catch (ParseTaskCanceledException ce) {
            RpmApplyFormParseTask cancel = new RpmApplyFormParseTask();
            cancel.setTaskId(taskId);
            cancel.setTaskStatus(RpmApplyFormParseTask.STATUS_CANCELED);
            cancel.setFinishedTime(new Date());
            cancel.setElapsedMs(System.currentTimeMillis() - startTs);
            taskMapper.updateById(cancel);
            log.info("applyForm parse task CANCELED taskId={} projectId={} elapsedMs={}",
                taskId, projectId, cancel.getElapsedMs());

        } catch (ServiceException se) {
            failTask(taskId, projectId, ossId, startTs, String.valueOf(se.getCode()),
                StringUtils.isNotBlank(se.getDetailMessage()) ? se.getDetailMessage() : se.getMessage());
            log.warn("applyForm parse task FAILED(service) taskId={} projectId={} code={} msg={}",
                taskId, projectId, se.getCode(), se.getMessage());

        } catch (Exception ex) {
            failTask(taskId, projectId, ossId, startTs, "PARSE_FAILED",
                "申报表解析失败：" + ex.getMessage());
            log.warn("applyForm parse task FAILED(unexpected) taskId={} projectId={}",
                taskId, projectId, ex);
        }
    }

    private void failTask(Long taskId, Long projectId, Long ossId, long startTs, String code, String msg) {
        RpmApplyFormParseTask fail = new RpmApplyFormParseTask();
        fail.setTaskId(taskId);
        fail.setTaskStatus(RpmApplyFormParseTask.STATUS_FAILED);
        fail.setFailCode(code);
        // fail_msg 列长度 500，超长截断避免 DB 写入失败
        fail.setFailMsg(StringUtils.substring(msg, 0, 490));
        fail.setFinishedTime(new Date());
        fail.setElapsedMs(System.currentTimeMillis() - startTs);
        taskMapper.updateById(fail);
    }

    /**
     * 进度回调实现：每个阶段回写 stage/progress，并在回写前检查任务是否已被取消。
     */
    private class TaskProgressCallback implements ParseProgressCallback {

        private final Long taskId;

        TaskProgressCallback(Long taskId) {
            this.taskId = taskId;
        }

        @Override
        public void update(String stage, int progress) {
            // 先查当前状态：若已被取消则抛异常中断后续阶段
            RpmApplyFormParseTask current = taskMapper.selectById(taskId);
            if (current == null) {
                throw new ParseTaskCanceledException("任务不存在 taskId=" + taskId);
            }
            if (RpmApplyFormParseTask.STATUS_CANCELED.equals(current.getTaskStatus())) {
                throw new ParseTaskCanceledException();
            }
            RpmApplyFormParseTask update = new RpmApplyFormParseTask();
            update.setTaskId(taskId);
            update.setStage(stage);
            update.setProgress(progress);
            taskMapper.updateById(update);
        }
    }
}
