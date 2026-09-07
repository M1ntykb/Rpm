package org.dromara.rpm.domain.convert;

import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.vo.RpmApplyFormBudgetLineVo;
import org.dromara.rpm.domain.vo.RpmApplyFormMemberVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmApplyFormParseConvertTest {

    @Test
    void member_roundTrip_shouldKeepJsonFields() {
        RpmProjectMemberBo bo = new RpmProjectMemberBo();
        bo.setName("张三");
        bo.setGender("男");
        bo.setAge(40);
        bo.setEducation("硕士");
        bo.setMajor("地质");
        bo.setTitle("高工");
        bo.setPosition("室主任");
        bo.setProjectRole("项目总负责");
        bo.setDeptId(103L);

        RpmApplyFormMemberVo vo = RpmApplyFormParseConvert.toMemberVo(bo);
        RpmProjectMemberBo back = RpmApplyFormParseConvert.toMemberBo(vo);
        assertEquals("张三", vo.getName());
        assertEquals("项目总负责", vo.getProjectRole());
        assertEquals(103L, vo.getDeptId());
        assertEquals(bo.getName(), back.getName());
        assertEquals(bo.getDeptId(), back.getDeptId());
        assertEquals(bo.getAge(), back.getAge());
    }

    @Test
    void budgetLine_roundTrip_shouldKeepAmountWan() {
        RpmApplyFormBudgetLineBo bo = new RpmApplyFormBudgetLineBo();
        bo.setSubjectCode("D17");
        bo.setSubjectName("软件");
        bo.setAmountWan(new BigDecimal("1.50"));
        bo.setSortOrder(17);
        bo.setRemark("识别");

        RpmApplyFormBudgetLineVo vo = RpmApplyFormParseConvert.toBudgetLineVo(bo);
        assertEquals("D17", vo.getSubjectCode());
        assertEquals(new BigDecimal("1.50"), vo.getAmountWan());
        List<RpmApplyFormBudgetLineBo> back = RpmApplyFormParseConvert.toBudgetLineBos(List.of(vo));
        assertEquals(1, back.size());
        assertEquals("D17", back.get(0).getSubjectCode());
        assertEquals(new BigDecimal("1.50"), back.get(0).getAmountWan());
    }

    @Test
    void emptyAndNull_shouldBecomeEmptyList() {
        assertTrue(RpmApplyFormParseConvert.toMemberVos(null).isEmpty());
        assertTrue(RpmApplyFormParseConvert.toMemberVos(List.of()).isEmpty());
        assertTrue(RpmApplyFormParseConvert.toBudgetLineVos(null).isEmpty());
    }
}
