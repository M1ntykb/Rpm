package org.dromara.rpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.RpmApplyFormParseTask;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmApplyFormParseApplyBo;
import org.dromara.rpm.domain.vo.RpmApplyFormAccuracyStatsVo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseTaskVo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.dromara.rpm.mapper.RpmApplyFormParseTaskMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmApplyFormParseTaskService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.applyform.RpmApplyFormDataQualitySupport;
import org.dromara.rpm.service.support.applyform.RpmApplyFormOcrAsyncExecutor;
import org.dromara.rpm.service.support.applyform.RpmApplyFormParseGuards;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.service.ISysOssService;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 申报表解析异步任务服务实现（方案 A）。
 * <p>提交—查询—取消三段式；任务表落 {@code @DS("slave")} 从库。
 * <p>租户上下文：submitTask 在 HTTP 线程捕获 tenantId 传给异步执行器，
 * 执行器内以 {@link TenantHelper#dynamic} 包裹整个 OCR 流程。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class RpmApplyFormParseTaskServiceImpl implements IRpmApplyFormParseTaskService {

    private final RpmApplyFormParseTaskMapper taskMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;
    private final ISysOssService ossService;
    private final RpmApplyFormOcrProperties applyFormOcrProperties;
    private final RpmApplyFormOcrAsyncExecutor asyncExecutor;
    private final RpmApplyFormDataQualitySupport applyFormDataQualitySupport;

    @Override
    public RpmApplyFormParseTaskVo submitTask(Long projectId, Long ossId) {
        // 1. 项目与附件校验（与同步入口一致，提前失败避免无效任务落表）
        RpmProject project = loadParseTaskAccessibleProject(projectId);
        projectService.ensureApplyFormParseAllowed(projectId);
        SysOssVo oss = ossService.getById(ossId);
        if (oss == null) {
            throw new ServiceException("附件不存在或已删除");
        }
        RpmApplyFormParseGuards.assertOssInProjectApplyAttachments(project, ossId);
        RpmApplyFormParseGuards.assertParseFileSize(oss);

        // 2. 幂等校验：同 project+oss 已有 PENDING/RUNNING 则 409
        Long activeCount = taskMapper.selectCount(new LambdaQueryWrapper<RpmApplyFormParseTask>()
            .eq(RpmApplyFormParseTask::getProjectId, projectId)
            .eq(RpmApplyFormParseTask::getOssId, ossId)
            .in(RpmApplyFormParseTask::getTaskStatus,
                RpmApplyFormParseTask.STATUS_PENDING,
                RpmApplyFormParseTask.STATUS_RUNNING));
        if (activeCount != null && activeCount > 0) {
            throw new ServiceException("已有解析任务进行中，请勿重复提交", 409);
        }

        // 3. 落表 PENDING（createBy/createTime/tenantId 由 MetaObjectHandler + TenantEntity 自动填充）
        RpmApplyFormParseTask task = new RpmApplyFormParseTask();
        task.setProjectId(projectId);
        task.setOssId(ossId);
        task.setTaskStatus(RpmApplyFormParseTask.STATUS_PENDING);
        task.setProgress(0);
        task.setEnableOcr(applyFormOcrProperties.isOcrEnabled() ? 1 : 0);
        taskMapper.insert(task);

        // 4. 捕获租户上下文，交执行器在异步线程内恢复
        String tenantId = TenantHelper.isEnable() ? TenantHelper.getTenantId() : null;
        Long userId = LoginHelper.getUserId();
        try {
            asyncExecutor.executeAsync(task.getTaskId(), projectId, ossId, tenantId, userId);
        } catch (java.util.concurrent.RejectedExecutionException ree) {
            // 线程池满（core+max+queue 全占满）：标 FAILED 引导用户稍后重试
            RpmApplyFormParseTask fail = new RpmApplyFormParseTask();
            fail.setTaskId(task.getTaskId());
            fail.setTaskStatus(RpmApplyFormParseTask.STATUS_FAILED);
            fail.setFailCode("POOL_FULL");
            fail.setFailMsg("OCR 解析队列已满，请稍后重试");
            fail.setFinishedTime(new Date());
            fail.setElapsedMs(0L);
            taskMapper.updateById(fail);
            log.warn("applyForm parse task rejected (pool full) taskId={} projectId={}", task.getTaskId(), projectId);
            throw new ServiceException("OCR 解析队列已满，请稍后重试");
        }

        log.info("applyForm parse task submitted taskId={} projectId={} ossId={} tenantId={}",
            task.getTaskId(), projectId, ossId, tenantId);
        return toVo(task);
    }

    @Override
    public RpmApplyFormParseTaskVo queryTask(Long taskId) {
        RpmApplyFormParseTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new ServiceException("解析任务不存在", 404);
        }
        ensureParseTaskProjectAccessible(task.getProjectId());
        projectService.ensureApplyFormParseAllowed(task.getProjectId());
        return toVo(task);
    }

    @Override
    public void cancelTask(Long taskId) {
        RpmApplyFormParseTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new ServiceException("解析任务不存在", 404);
        }
        ensureParseTaskProjectAccessible(task.getProjectId());
        projectService.ensureApplyFormParseAllowed(task.getProjectId());
        String status = task.getTaskStatus();
        if (!RpmApplyFormParseTask.STATUS_PENDING.equals(status)
            && !RpmApplyFormParseTask.STATUS_RUNNING.equals(status)) {
            // 已终态（SUCCESS/FAILED/CANCELED）直接返回成功，幂等
            return;
        }
        RpmApplyFormParseTask update = new RpmApplyFormParseTask();
        update.setTaskId(taskId);
        update.setTaskStatus(RpmApplyFormParseTask.STATUS_CANCELED);
        if (RpmApplyFormParseTask.STATUS_PENDING.equals(status)) {
            // PENDING 立即终结：执行器尚未启动，直接写 finished_time
            update.setFinishedTime(new Date());
        }
        // RUNNING：仅标记 CANCELED，执行器在下个 stage 检查点检测到后退出并补写 finished_time
        taskMapper.updateById(update);
        log.info("applyForm parse task canceled taskId={} prevStatus={}", taskId, status);
    }

    @Override
    public List<RpmApplyFormParseTaskVo> listActiveTasks(Long projectId, Long ossId) {
        ensureParseTaskProjectAccessible(projectId);
        projectService.ensureApplyFormParseAllowed(projectId);
        LambdaQueryWrapper<RpmApplyFormParseTask> wrapper = new LambdaQueryWrapper<RpmApplyFormParseTask>()
            .eq(RpmApplyFormParseTask::getProjectId, projectId)
            .in(RpmApplyFormParseTask::getTaskStatus,
                RpmApplyFormParseTask.STATUS_PENDING,
                RpmApplyFormParseTask.STATUS_RUNNING)
            .orderByDesc(RpmApplyFormParseTask::getCreateTime);
        if (ossId != null) {
            wrapper.eq(RpmApplyFormParseTask::getOssId, ossId);
        }
        return taskMapper.selectList(wrapper).stream().map(this::toVo).toList();
    }

    @Override
    public void recordApplied(RpmApplyFormParseApplyBo bo) {
        RpmProject project = loadParseTaskAccessibleProject(bo.getProjectId());
        projectService.ensureApplyFormParseAllowed(bo.getProjectId());
        Map<String, String> values = new LinkedHashMap<>();
        if (bo.getOcrValues() != null) {
            values.putAll(bo.getOcrValues());
        }
        boolean viaOcr = Boolean.TRUE.equals(bo.getViaOcr());
        if (bo.getTaskId() != null) {
            RpmApplyFormParseTask task = taskMapper.selectById(bo.getTaskId());
            if (task == null || !bo.getProjectId().equals(task.getProjectId())) {
                throw new ServiceException("解析任务不存在", 404);
            }
            viaOcr = viaOcr || (task.getViaOcr() != null && task.getViaOcr() == 1);
            RpmApplyFormParseVo parsed = parseResultVo(task);
            if (parsed != null) {
                Map<String, String> fromVo = RpmApplyFormDataQualitySupport.snapshotFromParseVo(
                    parsed, bo.getSelectedFields());
                for (Map.Entry<String, String> e : fromVo.entrySet()) {
                    values.putIfAbsent(e.getKey(), e.getValue());
                }
            }
        }
        applyFormDataQualitySupport.recordApplied(project, bo.getSelectedFields(), values, viaOcr);
    }

    @Override
    public RpmApplyFormAccuracyStatsVo accuracyStats(Long projectId) {
        RpmProject project = loadParseTaskAccessibleProject(projectId);
        projectService.ensureProjectAccessible(projectId);
        RpmApplyFormParseVo latestVo = null;
        List<RpmApplyFormParseTask> latest = taskMapper.selectList(
            new LambdaQueryWrapper<RpmApplyFormParseTask>()
                .eq(RpmApplyFormParseTask::getProjectId, projectId)
                .eq(RpmApplyFormParseTask::getTaskStatus, RpmApplyFormParseTask.STATUS_SUCCESS)
                .orderByDesc(RpmApplyFormParseTask::getFinishedTime)
                .orderByDesc(RpmApplyFormParseTask::getTaskId)
                .last("LIMIT 1"));
        if (latest != null && !latest.isEmpty()) {
            latestVo = parseResultVo(latest.get(0));
            if (latestVo != null && latest.get(0).getViaOcr() != null) {
                latestVo.setOcrEngine(latest.get(0).getViaOcr() == 1 ? "ocr" : latestVo.getOcrEngine());
            }
        }
        return applyFormDataQualitySupport.accuracyStats(project, latestVo);
    }

    private RpmApplyFormParseVo parseResultVo(RpmApplyFormParseTask task) {
        if (task == null || StringUtils.isBlank(task.getResultVoJson())) {
            return null;
        }
        try {
            return JsonUtils.parseObject(task.getResultVoJson(), RpmApplyFormParseVo.class);
        } catch (Exception ex) {
            log.warn("applyForm parse task resultVoJson deserialize failed taskId={} msg={}",
                task.getTaskId(), ex.getMessage());
            return null;
        }
    }

    /**
     * 实体 → VO 手工转换（taskStatus→status、resultVoJson→resultVo JSON 反序列化）。
     */
    private RpmApplyFormParseTaskVo toVo(RpmApplyFormParseTask task) {
        RpmApplyFormParseTaskVo vo = new RpmApplyFormParseTaskVo();
        vo.setTaskId(task.getTaskId());
        vo.setProjectId(task.getProjectId());
        vo.setOssId(task.getOssId());
        vo.setStatus(task.getTaskStatus());
        vo.setStage(task.getStage());
        vo.setProgress(task.getProgress());
        vo.setViaOcr(task.getViaOcr() == null ? null : task.getViaOcr() == 1);
        vo.setElapsedMs(task.getElapsedMs());
        vo.setFailMsg(task.getFailMsg());
        vo.setStartedTime(task.getStartedTime());
        vo.setFinishedTime(task.getFinishedTime());
        if (StringUtils.isNotBlank(task.getResultVoJson())) {
            try {
                vo.setResultVo(JsonUtils.parseObject(task.getResultVoJson(), RpmApplyFormParseVo.class));
            } catch (Exception ex) {
                log.warn("applyForm parse task resultVoJson deserialize failed taskId={} msg={}",
                    task.getTaskId(), ex.getMessage());
            }
        }
        return vo;
    }

    /**
     * 数据权限校验：无可见项目时与「项目不存在」同口径，避免 taskId 枚举越权。
     */
    private RpmProject loadParseTaskAccessibleProject(Long projectId) {
        if (projectId == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        List<RpmProject> visible = projectMapper.selectByIds(Collections.singleton(projectId));
        if (visible == null || visible.isEmpty()) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        return visible.get(0);
    }

    private void ensureParseTaskProjectAccessible(Long projectId) {
        loadParseTaskAccessibleProject(projectId);
    }
}
