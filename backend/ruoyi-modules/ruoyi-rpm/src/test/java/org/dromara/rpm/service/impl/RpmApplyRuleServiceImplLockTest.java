package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmApplyRule;
import org.dromara.rpm.domain.bo.RpmApplyRuleBo;
import org.dromara.rpm.mapper.RpmApplyRuleCategoryMapper;
import org.dromara.rpm.mapper.RpmApplyRuleMapper;
import org.dromara.rpm.mapper.RpmApplyRuleStageMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApplyRuleServiceImplLockTest {

    @Mock
    private RpmApplyRuleMapper ruleMapper;
    @Mock
    private RpmApplyRuleCategoryMapper ruleCategoryMapper;
    @Mock
    private RpmApplyRuleStageMapper ruleStageMapper;

    @InjectMocks
    private RpmApplyRuleServiceImpl applyRuleService;

    @Test
    void updateByBo_missingRule_shouldUseLockedSelect() {
        RpmApplyRuleBo bo = new RpmApplyRuleBo();
        bo.setRuleId(6L);
        when(ruleMapper.selectByIdForUpdate(6L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> applyRuleService.updateByBo(bo));

        assertEquals("申报规则不存在", ex.getMessage());
        verify(ruleMapper).selectByIdForUpdate(6L);
    }

    @Test
    void updateByBo_invalidType_shouldUseLockedSelect() {
        RpmApplyRule exist = new RpmApplyRule();
        exist.setRuleId(7L);
        when(ruleMapper.selectByIdForUpdate(7L)).thenReturn(exist);

        RpmApplyRuleBo bo = new RpmApplyRuleBo();
        bo.setRuleId(7L);
        bo.setCheckType("bad");

        ServiceException ex = assertThrows(ServiceException.class, () -> applyRuleService.updateByBo(bo));
        assertTrue(ex.getMessage().startsWith("校验类型无效，允许："));
        verify(ruleMapper).selectByIdForUpdate(7L);
    }
}
