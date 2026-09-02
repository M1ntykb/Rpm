package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RA-04：OCR/LLM 解析输出的结构化字段合理性校验（异常金额/日期剔除并标记人工复核）。
 */
@Tag("dev")
class RpmApplyFormSanitizeFieldsTest {

    @Test
    void implausibleBudgetShouldBeDroppedWithReviewNote() {
        String text = """
            填报单位：技术创新中心 2026年2月26日
            项目名称科研项目管理系统项目负责人袁恺擘项目总经费（万元）999999999申请经费（万元）3.1计划起止时间2026.01-2026.7
            """;
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text);
        assertNull(vo.getTotalBudgetWan());
        assertEquals(new java.math.BigDecimal("3.1"), vo.getAppliedBudgetWan());
        assertTrue(vo.getParseNotes().stream().anyMatch(n -> n.contains("项目总经费") && n.contains("人工复核")));
    }

    @Test
    void implausibleYearShouldBeDroppedWithReviewNote() {
        String text = """
            填报单位：技术创新中心 2026年2月26日
            项目名称科研项目管理系统项目负责人袁恺擘项目总经费（万元）3.1申请经费（万元）3.1计划起止时间1877.01-2026.7
            """;
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text);
        assertNull(vo.getPlanStartDate());
        assertTrue(vo.getParseNotes().stream().anyMatch(n -> n.contains("计划开始时间") && n.contains("人工复核")));
    }

    @Test
    void reversedPlanPeriodShouldBeNotedButKept() {
        String text = """
            填报单位：技术创新中心 2026年2月26日
            项目名称科研项目管理系统项目负责人袁恺擘项目总经费（万元）3.1申请经费（万元）3.1计划起止时间2028.01-2026.7
            """;
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text);
        assertEquals("2028-01-01", vo.getPlanStartDate());
        assertTrue(vo.getParseNotes().stream().anyMatch(n -> n.contains("起止时间顺序异常")));
    }

    @Test
    void normalValuesShouldPassThrough() {
        String text = """
            填报单位：技术创新中心 2026年2月26日
            项目名称科研项目管理系统项目负责人袁恺擘项目总经费（万元）3.1申请经费（万元）3.1计划起止时间2026.01-2026.7
            """;
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text);
        assertEquals(new java.math.BigDecimal("3.1"), vo.getTotalBudgetWan());
        assertEquals("2026-01-01", vo.getPlanStartDate());
        assertEquals("2026-07-31", vo.getPlanEndDate());
        assertTrue(vo.getParseNotes().stream().noneMatch(n -> n.contains("人工复核")));
    }
}
