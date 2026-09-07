package org.dromara.rpm.service.impl;

import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.bo.RpmApprovalManageBo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmWorkflowOutboxPublisher;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApprovalManageServiceImplValidationCodeTest {

    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmProjectApprovalMapper approvalMapper;
    @Mock
    private RpmWorkflowOutboxPublisher workflowOutboxPublisher;

    @InjectMocks
    private RpmApprovalManageServiceImpl approvalManageService;

    @Test
    void queryPageList_whenApplyStatusInvalid_shouldThrowWithCode() {
        RpmApprovalManageBo bo = new RpmApprovalManageBo();
        bo.setApplyStatusEq("3");

        LoginUser user = new LoginUser();
        user.setRolePermission(Set.of("rpm_admin"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class,
                () -> approvalManageService.queryPageList(bo, new PageQuery(1, 10)));
            assertEquals(RpmApprovalErrorMessages.APPLY_STATUS_PARAM_INVALID, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_APPLY_STATUS_PARAM_INVALID, ex.getCode());
        }
    }

    @Test
    void queryDetail_whenFormalApplyViewedByManager_shouldThrowWithCode() {
        RpmProjectVo project = new RpmProjectVo();
        project.setProjectId(9L);
        project.setApplyStatus("2");
        when(projectMapper.selectVoById(9L)).thenReturn(project);

        LoginUser user = new LoginUser();
        user.setRolePermission(Set.of("rpm_manager"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class, () -> approvalManageService.queryDetail(9L));
            assertEquals(RpmApprovalErrorMessages.FORMAL_APPROVAL_DETAIL_FORBIDDEN, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_FORMAL_APPROVAL_DETAIL_FORBIDDEN, ex.getCode());
        }
    }

    @Test
    void queryDetail_whenProjectNotInApprovalList_shouldThrowWithCode() {
        RpmProjectVo project = new RpmProjectVo();
        project.setProjectId(10L);
        project.setApplyStatus("0");
        when(projectMapper.selectVoById(10L)).thenReturn(project);

        LoginUser user = new LoginUser();
        user.setRolePermission(Set.of("rpm_admin"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class, () -> approvalManageService.queryDetail(10L));
            assertEquals(RpmApprovalErrorMessages.PROJECT_NOT_IN_APPROVAL_LIST, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_IN_APPROVAL_LIST, ex.getCode());
        }
    }
}
