package org.dromara.rpm.service.impl;

import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.GenericApplicationContext;

import java.util.Collections;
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
 * <p>独立运行：mock OSS 下载与异步执行器，仅注册 JSON 序列化器，不启动 Boot/MinIO/tessdata。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApplyFormParseTaskServiceImplTest {

    @BeforeAll
    static void initializeJsonMapperBeforeFileSizeValidation() {
        // 文件大小校验会首次触发 JsonUtils 静态初始化。提前注册真实 ObjectMapper，
        // 避免初始化失败被兜底逻辑吞掉后，整个测试 JVM 中该类永久处于错误状态。
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean("objectMapper", ObjectMapper.class, () -> new ObjectMapper());
        context.refresh();
        new SpringUtil().setApplicationContext(context);
    }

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
    @Mock
    private org.dromara.rpm.service.support.applyform.RpmApplyFormDataQualitySupport applyFormDataQualitySupport;

    @InjectMocks
    private RpmApplyFormParseTaskServiceImpl taskService;

    private RpmProject newProject() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setApplyAttachmentOssIds(String.valueOf(OSS_ID));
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
        when(projectMapper.selectByIds(Collections.singleton(PID))).thenReturn(List.of(newProject()));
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
        when(projectMapper.selectByIds(Collections.singleton(PID))).thenReturn(List.of(newProject()));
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
        pending.setProjectId(PID);
        pending.setTaskStatus(RpmApplyFormParseTask.STATUS_PENDING);
        when(taskMapper.selectById(1L)).thenReturn(pending);
        when(projectMapper.selectByIds(Collections.singleton(PID))).thenReturn(List.of(newProject()));
        doNothing().when(projectService).ensureApplyFormParseAllowed(PID);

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
        running.setProjectId(PID);
        running.setTaskStatus(RpmApplyFormParseTask.STATUS_RUNNING);
        when(taskMapper.selectById(2L)).thenReturn(running);
        when(projectMapper.selectByIds(Collections.singleton(PID))).thenReturn(List.of(newProject()));
        doNothing().when(projectService).ensureApplyFormParseAllowed(PID);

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
        success.setProjectId(PID);
        success.setTaskStatus(RpmApplyFormParseTask.STATUS_SUCCESS);
        when(taskMapper.selectById(3L)).thenReturn(success);
        when(projectMapper.selectByIds(Collections.singleton(PID))).thenReturn(List.of(newProject()));
        doNothing().when(projectService).ensureApplyFormParseAllowed(PID);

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
        when(projectMapper.selectByIds(Collections.singleton(PID))).thenReturn(List.of(newProject()));
        doNothing().when(projectService).ensureApplyFormParseAllowed(PID);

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
        when(projectMapper.selectByIds(Collections.singleton(PID))).thenReturn(List.of(newProject()));
        doNothing().when(projectService).ensureApplyFormParseAllowed(PID);

        List<RpmApplyFormParseTaskVo> list = taskService.listActiveTasks(PID, OSS_ID);

        assertEquals(1, list.size());
        RpmApplyFormParseTaskVo vo = list.get(0);
        assertEquals(RpmApplyFormParseTask.STATUS_RUNNING, vo.getStatus());
        assertEquals(RpmApplyFormParseTask.STAGE_OCR_FULL, vo.getStage());
        assertEquals(45, vo.getProgress());
        assertNull(vo.getViaOcr());
    }

    @Test
    void submitTask_whenOssNotInProjectAttachments_shouldThrow() {
        RpmProject project = newProject();
        project.setApplyAttachmentOssIds("999");
        when(projectMapper.selectByIds(Collections.singleton(PID))).thenReturn(List.of(project));
        doNothing().when(projectService).ensureApplyFormParseAllowed(PID);
        when(ossService.getById(OSS_ID)).thenReturn(newOss());

        ServiceException ex = assertThrows(ServiceException.class, () -> taskService.submitTask(PID, OSS_ID));
        assertEquals("所选附件不属于本项目申报附件，无法识别", ex.getMessage());
        verify(taskMapper, never()).insert(any(RpmApplyFormParseTask.class));
    }

    @Test
    void submitTask_whenFileTooLarge_shouldThrow() {
        when(projectMapper.selectByIds(Collections.singleton(PID))).thenReturn(List.of(newProject()));
        doNothing().when(projectService).ensureApplyFormParseAllowed(PID);
        SysOssVo oss = newOss();
        oss.setExt1("{\"fileSize\":" + (org.dromara.rpm.service.support.applyform.RpmApplyFormParseGuards.PARSE_MAX_FILE_SIZE_BYTES + 1) + "}");
        when(ossService.getById(OSS_ID)).thenReturn(oss);

        ServiceException ex = assertThrows(ServiceException.class, () -> taskService.submitTask(PID, OSS_ID));
        assertEquals("申报表文件过大(>50MB)，请拆分 PDF 或改用手工录入", ex.getMessage());
        verify(taskMapper, never()).insert(any(RpmApplyFormParseTask.class));
    }
}
