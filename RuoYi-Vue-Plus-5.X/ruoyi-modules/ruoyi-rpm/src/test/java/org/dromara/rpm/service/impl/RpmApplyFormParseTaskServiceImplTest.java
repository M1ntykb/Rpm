package org.dromara.rpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.RpmApplyFormParseTask;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.vo.RpmApplyFormParseTaskVo;
import org.dromara.rpm.mapper.RpmApplyFormParseTaskMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.applyform.RpmApplyFormOcrAsyncExecutor;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.service.ISysOssService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 申报表异步解析任务服务单测：幂等拦截、状态机（PENDING/RUNNING/SUCCESS/FAILED/CANCELED）、取消语义。
 * <p>独立运行：mock OSS 下载与异步执行器，不依赖真实 MinIO/tessdata/Spring 上下文。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApplyFormParseTaskServiceImplTest {

    private static final long PID = 100L;
    private static final long OSS_ID = 200L;

    @Mock
    private RpmApplyFormParseTaskMapper taskMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private IRpmProjectService projectService;
    @Mock
    private ISysOssService ossService;
    @Mock
    private RpmApplyFormOcrProperties applyFormOcrProperties;
    @Mock
    private RpmApplyFormOcrAsyncExecutor asyncExecutor;

    @InjectMocks
    private RpmApplyFormParseTaskServiceImpl taskService;

    private RpmProject newProject() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        return p;
    }

    private SysOssVo newOss() {
        SysOssVo o = new SysOssVo();
        o.setOssId(OSS_ID);
        o.setOriginalName("apply.pdf");
        o.setFileSuffix("pdf");
        return o;
    }

    @Test
    void submitTask_whenActivePendingExists_shouldThrow409() {
        when(projectMapper.selectById(PID)).thenReturn(newProject());
        doNothing().when(projectService).ensureApplyFormParseAllowed(PID);
        when(ossService.getById(OSS_ID)).thenReturn(newOss());
        when(taskMapper.selectCount(any(Wrapper.class))).thenReturn(1L);

        ServiceException ex = assertThrows(ServiceException.class,
            () -> taskService.submitTask(PID, OSS_ID));
        assertEquals(409, ex.getCode());
        verify(taskMapper, never()).insert(any(RpmApplyFormParseTask.class));
        verify(asyncExecutor, never()).executeAsync(any(), any(), any(), any(), any());
    }

    @Test
    void submitTask_whenNoActive_shouldInsertPendingAndSubmitAsync() {
        when(projectMapper.selectById(PID)).thenReturn(newProject());
        doNothing().when(projectService).ensureApplyFormParseAllowed(PID);
        when(ossService.getById(OSS_ID)).thenReturn(newOss());
        when(taskMapper.selectCount(any(Wrapper.class))).thenReturn(0L);
        when(applyFormOcrProperties.isOcrEnabled()).thenReturn(true);
        when(taskMapper.insert(any(RpmApplyFormParseTask.class))).thenAnswer(inv -> {
            RpmApplyFormParseTask t = inv.getArgument(0);
            t.setTaskId(789L);
            return 1;
        });

        try (MockedStatic<TenantHelper> tenant = Mockito.mockStatic(TenantHelper.class);
             MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            tenant.when(TenantHelper::isEnable).thenReturn(false);
            login.when(LoginHelper::getUserId).thenReturn(55L);

            RpmApplyFormParseTaskVo vo = taskService.submitTask(PID, OSS_ID);

            assertNotNull(vo.getTaskId());
            assertEquals(RpmApplyFormParseTask.STATUS_PENDING, vo.getStatus());
        }

        ArgumentCaptor<RpmApplyFormParseTask> captor = ArgumentCaptor.forClass(RpmApplyFormParseTask.class);
        verify(taskMapper).insert(captor.capture());
        RpmApplyFormParseTask inserted = captor.getValue();
        assertEquals(PID, inserted.getProjectId());
        assertEquals(OSS_ID, inserted.getOssId());
        assertEquals(RpmApplyFormParseTask.STATUS_PENDING, inserted.getTaskStatus());
        assertEquals(1, inserted.getEnableOcr());
        verify(asyncExecutor).executeAsync(eq(789L), eq(PID), eq(OSS_ID), any(), eq(55L));
    }

    @Test
    void cancelTask_whenPending_shouldMarkCanceledWithFinishedTime() {
        RpmApplyFormParseTask pending = new RpmApplyFormParseTask();
        pending.setTaskId(1L);
        pending.setTaskStatus(RpmApplyFormParseTask.STATUS_PENDING);
        when(taskMapper.selectById(1L)).thenReturn(pending);

        taskService.cancelTask(1L);

        ArgumentCaptor<RpmApplyFormParseTask> captor = ArgumentCaptor.forClass(RpmApplyFormParseTask.class);
        verify(taskMapper).updateById(captor.capture());
        RpmApplyFormParseTask update = captor.getValue();
        assertEquals(RpmApplyFormParseTask.STATUS_CANCELED, update.getTaskStatus());
        assertNotNull(update.getFinishedTime());
    }

    @Test
    void cancelTask_whenRunning_shouldMarkCanceledWithoutFinishedTime() {
        RpmApplyFormParseTask running = new RpmApplyFormParseTask();
        running.setTaskId(2L);
        running.setTaskStatus(RpmApplyFormParseTask.STATUS_RUNNING);
        when(taskMapper.selectById(2L)).thenReturn(running);

        taskService.cancelTask(2L);

        ArgumentCaptor<RpmApplyFormParseTask> captor = ArgumentCaptor.forClass(RpmApplyFormParseTask.class);
        verify(taskMapper).updateById(captor.capture());
        RpmApplyFormParseTask update = captor.getValue();
        assertEquals(RpmApplyFormParseTask.STATUS_CANCELED, update.getTaskStatus());
        // RUNNING 仅标记，由执行器在下个检查点退出后补写 finished_time
        assertNull(update.getFinishedTime());
    }

    @Test
    void cancelTask_whenTerminalState_shouldBeIdempotentNoUpdate() {
        RpmApplyFormParseTask success = new RpmApplyFormParseTask();
        success.setTaskId(3L);
        success.setTaskStatus(RpmApplyFormParseTask.STATUS_SUCCESS);
        when(taskMapper.selectById(3L)).thenReturn(success);

        taskService.cancelTask(3L);

        verify(taskMapper, never()).updateById(any(RpmApplyFormParseTask.class));
    }

    @Test
    void queryTask_whenNotFound_shouldThrow404() {
        when(taskMapper.selectById(99L)).thenReturn(null);
        ServiceException ex = assertThrows(ServiceException.class, () -> taskService.queryTask(99L));
        assertEquals(404, ex.getCode());
    }

    @Test
    void queryTask_whenSuccess_shouldReturnStatusAndProgress() {
        RpmApplyFormParseTask task = new RpmApplyFormParseTask();
        task.setTaskId(10L);
        task.setProjectId(PID);
        task.setOssId(OSS_ID);
        task.setTaskStatus(RpmApplyFormParseTask.STATUS_SUCCESS);
        task.setStage(RpmApplyFormParseTask.STAGE_DONE);
        task.setProgress(100);
        task.setViaOcr(1);
        task.setElapsedMs(120000L);
        // resultVoJson 反序列化依赖 JsonUtils（需 Spring 上下文），单测不覆盖；端到端集成测验证
        when(taskMapper.selectById(10L)).thenReturn(task);

        RpmApplyFormParseTaskVo vo = taskService.queryTask(10L);

        assertEquals(RpmApplyFormParseTask.STATUS_SUCCESS, vo.getStatus());
        assertEquals(100, vo.getProgress());
        assertTrue(vo.getViaOcr());
        assertEquals(120000L, vo.getElapsedMs());
    }

    @Test
    void listActiveTasks_shouldReturnMappedVos() {
        RpmApplyFormParseTask t1 = new RpmApplyFormParseTask();
        t1.setTaskId(11L);
        t1.setProjectId(PID);
        t1.setOssId(OSS_ID);
        t1.setTaskStatus(RpmApplyFormParseTask.STATUS_RUNNING);
        t1.setStage(RpmApplyFormParseTask.STAGE_OCR_FULL);
        t1.setProgress(45);
        when(taskMapper.selectList(any(Wrapper.class))).thenReturn(List.of(t1));

        List<RpmApplyFormParseTaskVo> list = taskService.listActiveTasks(PID, OSS_ID);

        assertEquals(1, list.size());
        RpmApplyFormParseTaskVo vo = list.get(0);
        assertEquals(RpmApplyFormParseTask.STATUS_RUNNING, vo.getStatus());
        assertEquals(RpmApplyFormParseTask.STAGE_OCR_FULL, vo.getStage());
        assertEquals(45, vo.getProgress());
        assertNull(vo.getViaOcr());
    }
}
