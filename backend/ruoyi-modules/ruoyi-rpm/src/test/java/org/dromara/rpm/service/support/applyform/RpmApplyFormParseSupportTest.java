package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.vo.RpmApplyFormMemberVo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormParseSupportTest {

    @AfterEach
    void restoreVocabulary() {
        RpmApplyFormMemberVocabulary.install(RpmApplyFormMemberVocabulary.defaults());
    }

    @Test
    void applyMemberListHints_exceedsMax_shouldAddNote() {
        RpmApplyFormParseVo vo = new RpmApplyFormParseVo();
        for (int i = 0; i < 11; i++) {
            RpmApplyFormMemberVo row = new RpmApplyFormMemberVo();
            row.setName("成员" + i);
            vo.getMemberList().add(row);
        }
        RpmApplyFormParseSupport.applyMemberListHints(vo, ParseOptions.defaults().setMaxMembersHint(10));
        assertTrue(vo.getParseNotes().stream().anyMatch(n -> n.contains("超过建议上限 10")));
    }

    @Test
    void vocabulary_customRole_shouldMatchExtendedRole() {
        RpmApplyFormMemberVocabulary custom = RpmApplyFormMemberVocabulary.custom(
            List.of("现场负责人"),
            List.of(),
            List.of(),
            List.of()
        );
        RpmApplyFormMemberVocabulary.install(custom);
        String block = """
            项目组主要成员情况
            姓名 性别 年龄 学历 专业 职称 职务
            钱七 男 35 本科 测绘工程 工程师 技术员 现场负责人
            科研项目费用预算表
            """;
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parsePdfMemberBlock(block);
        assertEquals(1, members.size());
        assertEquals("钱七", members.get(0).getName());
        assertEquals("现场负责人", members.get(0).getProjectRole());
    }
}
