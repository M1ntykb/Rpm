package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormPdfMemberParserTest {

    @Test
    void parsePdfMemberBlock_fixture_shouldParseEightMembers() throws Exception {
        String block = readClasspath("/rpm/applyform/pdf-member-block.txt");
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parsePdfMemberBlock(block);
        assertEquals(8, members.size());
        assertEquals("袁恺擘", members.get(0).getName());
        assertEquals("项目总负责", members.get(0).getProjectRole());
        assertEquals("技术员", members.get(0).getPosition());
        assertEquals("柴陆军", members.get(4).getName());
        assertEquals("高级工程师", members.get(4).getTitle());
    }

    @Test
    void forTemplate_spacedChineseDate_shouldCompact() {
        String raw = "填报单位： 技术创新中心 2026 年 2 月 26 日 项目名称 测试";
        String normalized = RpmApplyFormPdfTextNormalizer.forTemplate(raw);
        assertTrue(normalized.contains("2026年2月26日"));
    }

    @Test
    void parseReportingUnit_pdfStyle_shouldNotSwallowBody() {
        String text = RpmApplyFormPdfTextNormalizer.forTemplate(
            "填报单位： 技术创新中心 2026 年 2 月 26 日 项目名称 科研项目管理系统 项目负责人 张三");
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text);
        assertEquals("技术创新中心", vo.getReportingUnit());
        assertEquals("2026-02-26", vo.getApplyFillDate());
    }

    @Test
    void parsePdfMemberBlock_realPdfLayout_shouldParseEightMembers() throws Exception {
        String block = readClasspath("/rpm/applyform/pdf-member-block-real.txt");
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parsePdfMemberBlock(block);
        assertEquals(8, members.size());
        assertEquals("袁恺擘", members.get(0).getName());
        assertEquals("项目总负责", members.get(0).getProjectRole());
        assertEquals("孙江浩", members.get(1).getName());
        assertEquals("硕士研究生", members.get(1).getEducation());
        assertEquals("柴陆军", members.get(4).getName());
        assertEquals("高级工程师", members.get(4).getTitle());
    }

    @Test
    void parsePdfMemberBlock_empty_shouldReturnEmpty() {
        assertTrue(RpmApplyFormMemberParser.parsePdfMemberBlock("").isEmpty());
    }

    @Test
    void parseOcrMemberBlock_realPdfLayout_shouldParseEightMembers() throws Exception {
        String block = readClasspath("/rpm/applyform/pdf-member-block-real.txt");
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parseOcrMemberBlock(block);
        assertEquals(8, members.size());
        assertEquals("袁恺擘", members.get(0).getName());
        assertEquals("项目总负责", members.get(0).getProjectRole());
        assertEquals("吴海霆", members.get(7).getName());
        assertEquals("综合研究", members.get(7).getProjectRole());
    }

    @Test
    void parseFragmentedMemberBlock_realPdfLayout_shouldParseEightMembers() throws Exception {
        String block = readClasspath("/rpm/applyform/pdf-member-block-real.txt");
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parseFragmentedMemberBlock(block);
        assertEquals(8, members.size());
        assertEquals("孙江浩", members.get(1).getName());
        assertEquals("硕士研究生", members.get(1).getEducation());
    }

    @Test
    void mergeMemberResults_shouldUnionByName() {
        RpmProjectMemberBo a = new RpmProjectMemberBo();
        a.setName("张三");
        a.setProjectRole("项目总负责");
        RpmProjectMemberBo b = new RpmProjectMemberBo();
        b.setName("张三");
        b.setEducation("本科");
        b.setMajor("地质");
        List<RpmProjectMemberBo> merged = RpmApplyFormMemberParser.mergeMemberResults(List.of(a), List.of(b));
        assertEquals(1, merged.size());
        assertEquals("本科", merged.get(0).getEducation());
        assertEquals("地质", merged.get(0).getMajor());
        assertEquals("项目总负责", merged.get(0).getProjectRole());
    }

    private static String readClasspath(String path) throws Exception {
        try (var in = RpmApplyFormPdfMemberParserTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing fixture " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
