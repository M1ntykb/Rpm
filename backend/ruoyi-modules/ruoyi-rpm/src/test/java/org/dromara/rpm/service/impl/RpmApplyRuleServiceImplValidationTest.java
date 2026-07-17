package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.bo.RpmApplyRuleBo;
import org.dromara.rpm.mapper.RpmApplyRuleCategoryMapper;
import org.dromara.rpm.mapper.RpmApplyRuleMapper;
import org.dromara.rpm.mapper.RpmApplyRuleStageMapper;
import org.dromara.rpm.service.support.RpmApplyConfigErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApplyRuleServiceImplValidationTest {

    @Mock
    private RpmApplyRuleMapper ruleMapper;
    @Mock
    private RpmApplyRuleCategoryMapper ruleCategoryMapper;
    @Mock
    private RpmApplyRuleStageMapper ruleStageMapper;

    @InjectMocks
    private RpmApplyRuleServiceImpl applyRuleService;

    @Test
    void insertByBo_whenCategoryEmpty_shouldThrow520913() {
        RpmApplyRuleBo bo = new RpmApplyRuleBo();
        bo.setRuleCode("R01");
        bo.setRuleName("test");
        bo.setCheckType("REQUIRED");
        bo.setApplyStages(List.of("1"));

        ServiceException ex = assertThrows(ServiceException.class, () -> applyRuleService.insertByBo(bo));

        assertEquals(RpmApplyConfigErrorMessages.CODE_RULE_CATEGORY_REQUIRED, ex.getCode());
    }
}
