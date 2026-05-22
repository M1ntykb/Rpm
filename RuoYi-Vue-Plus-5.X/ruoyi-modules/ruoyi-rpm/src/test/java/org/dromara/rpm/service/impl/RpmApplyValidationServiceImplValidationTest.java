package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmApplyValidateLog;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmApplyRuleMapper;
import org.dromara.rpm.mapper.RpmApplyValidateLogMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.support.RpmApplyConfigErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApplyValidationServiceImplValidationTest {

    private static final long PROJECT_ID = 1L;

    @Mock
    private RpmProjectApplyMapper projectApplyMapper;
    @Mock
    private RpmApplyPlanMapper applyPlanMapper;
    @Mock
    private RpmApplyRuleMapper applyRuleMapper;
    @Mock
    private RpmApplyValidateLogMapper validateLogMapper;
    @Mock
    private RpmProjectMapper projectMapper;

    @InjectMocks
    private RpmApplyValidationServiceImpl applyValidationService;

    @Test
    void validatePreApply_whenPlanNotLinked_shouldThrow520921() {
        RpmProject project = new RpmProject();
        project.setProjectId(PROJECT_ID);
        when(projectApplyMapper.selectOne(any())).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> applyValidationService.validatePreApply(project));

        assertEquals(RpmApplyConfigErrorMessages.CODE_VALIDATION_PLAN_NOT_SELECTED, ex.getCode());
        verify(validateLogMapper).insert(org.mockito.ArgumentMatchers.any(RpmApplyValidateLog.class));
    }
}
