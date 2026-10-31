package org.dromara.rpm.service.impl;

import org.apache.ibatis.annotations.Update;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.constant.RpmProjectStatus;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.RpmApprovalRoleSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 终止恢复：actual_end_date 须显式 SQL 置 NULL（非仅 updateById + set null）。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectServiceImplTerminateRestoreTest {

    private static final long PID = 7001L;
    private static final long OID = 9L;

    @Mock
    private RpmProjectMapper baseMapper;
    @Mock
    private RpmProjectStatusLogService projectStatusLogService;

    @InjectMocks
    private RpmProjectServiceImpl projectService;

    @Test
    void clearActualEndDate_mapperAnnotation_containsExplicitNullSet() throws Exception {
        Method m = RpmProjectMapper.class.getMethod("clearActualEndDate", Long.class);
        Update update = m.getAnnotation(Update.class);
        assertNotNull(update, "须有 @Update 显式 SQL");
        String sql = String.join(" ", update.value()).toLowerCase().replaceAll("\\s+", " ");
        assertTrue(sql.contains("update rpm_project"), sql);
        assertTrue(sql.contains("actual_end_date") && sql.contains("null"), sql);
        assertTrue(sql.contains("project_id"), sql);
        assertTrue(sql.contains("del_flag") && sql.contains("'0'"), "须限制未删除行: " + sql);
        assertNotNull(m.getAnnotation(org.dromara.common.mybatis.annotation.DataPermission.class),
            "须与 updateById 同口径 @DataPermission");
        // 不依赖实体 FieldStrategy.ALWAYS
        assertTrue(!RpmProject.class.getDeclaredField("actualEndDate")
            .isAnnotationPresent(com.baomidou.mybatisplus.annotation.TableField.class)
            || !hasAlwaysOnActualEnd());
    }

    private static boolean hasAlwaysOnActualEnd() throws Exception {
        var f = RpmProject.class.getDeclaredField("actualEndDate");
        var tf = f.getAnnotation(com.baomidou.mybatisplus.annotation.TableField.class);
        return tf != null && tf.updateStrategy() == com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS;
    }

    @Test
    void restoreFromTerminate_callsClearActualEndDate_afterUpdateById() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setProjectStatus(RpmProjectStatus.TERMINATED);
        p.setActualEndDate(new Date(1_700_000_000_000L));
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        when(baseMapper.updateById(any(RpmProject.class))).thenReturn(1);
        when(baseMapper.clearActualEndDate(PID)).thenReturn(1);

        try (MockedStatic<RpmApprovalRoleSupport> roles = Mockito.mockStatic(RpmApprovalRoleSupport.class);
             MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            roles.when(RpmApprovalRoleSupport::assertManagerOrAdminForTerminateApprove).thenAnswer(inv -> null);
            login.when(LoginHelper::getUserId).thenReturn(OID);
            assertTrue(projectService.restoreFromTerminate(PID, "恢复", OID));
        }

        // updateById 不依赖 setActualEndDate(null) 清库；随后显式 clear
        var order = Mockito.inOrder(baseMapper);
        order.verify(baseMapper).updateById(any(RpmProject.class));
        order.verify(baseMapper).clearActualEndDate(eq(PID));
        verify(projectStatusLogService).save(any(), eq("PROJECT_STATUS"), eq("project_status"),
            eq(RpmProjectStatus.TERMINATED), eq(RpmProjectStatus.IN_PROGRESS), any(), eq(OID), any());
        assertEquals(RpmProjectStatus.IN_PROGRESS, p.getProjectStatus());
    }
}
