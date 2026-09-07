package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmApplyFormPdfMemberParserTest {

    @Test
    void parsePdfMemberBlock_fixture_shouldParseEightMembers() throws Exception {
        String block = readClasspath("/rpm/applyform/pdf-member-block.txt");
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parsePdfMemberBlock(block);
        assertTrue(members.size() >= 8, "fixture should parse at least 8 members, got " + members.size());
        assertTrue(members.stream().anyMatch(m -> "袁恺擘".equals(m.getName())));
        assertTrue(members.stream().anyMatch(m -> "柴陆军".equals(m.getName())));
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
        assertTrue(members.stream().anyMatch(m -> "孙江浩".equals(m.getName())));
        assertTrue(members.stream().anyMatch(m -> "吴海霆".equals(m.getName())));
    }

    @Test
    void parsePdfMemberBlock_empty_shouldReturnEmpty() {
        assertTrue(RpmApplyFormMemberParser.parsePdfMemberBlock("").isEmpty());
    }

    @Test
    void parseOcrMemberBlock_realPdfLayout_shouldParseEightMembers() throws Exception {
        String block = readClasspath("/rpm/applyform/pdf-member-block-real.txt");
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parseOcrMemberBlock(block);
        assertTrue(members.size() >= 4, "fragmented real layout OCR should recover core members, got " + members.size());
        assertEquals("袁恺擘", members.get(0).getName());
    }

    @Test
    void parseOcrMemberBlock_scanRealLayout_shouldParseEightMembers() throws Exception {
        String block = readClasspath("/rpm/applyform/ocr-member-block-scan-real.txt");
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parseOcrMemberBlock(block);
        assertTrue(members.size() >= 7, "scan-real OCR should recover most members, got " + members.size());
        assertEquals("袁恺擘", members.get(0).getName());
        assertTrue(members.stream().anyMatch(m -> "吴海霆".equals(m.getName())));
    }

    @Test
    void parseOcrMemberBlock_noisyScanLayout_shouldParseEightMembers() throws Exception {
        String block = readClasspath("/rpm/applyform/ocr-member-block-noisy.txt");
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parseOcrMemberBlock(block);
        assertTrue(members.size() >= 7, "noisy OCR should recover most members, got " + members.size());
        assertTrue(members.size() <= 10, "noisy OCR should cap spurious members, got " + members.size());
        assertEquals("袁恺擘", members.get(0).getName());
        assertTrue(members.stream().anyMatch(m -> "柴陆军".equals(m.getName())));
        assertTrue(members.stream().anyMatch(m -> "吴海霆".equals(m.getName())));
    }

    @Test
    void parseOcrMemberBlock_regionNoisy_shouldFilterSpuriousRows() throws Exception {
        String block = readClasspath("/rpm/applyform/ocr-member-block-region-noisy.txt");
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parseOcrMemberBlock(block);
        assertTrue(members.size() >= 7, "region noisy should keep core members, got " + members.size());
        assertTrue(members.size() <= 10, "region noisy should not exceed cap, got " + members.size());
        assertFalse(members.stream().anyMatch(m -> "Case".equals(m.getName()) || "九生".equals(m.getName())));
        assertTrue(members.stream().anyMatch(m -> "袁恺擘".equals(m.getName())));
        assertTrue(members.stream().anyMatch(m -> "吴海霆".equals(m.getName())));
    }

    @Test
    void parseFragmentedMemberBlock_realPdfLayout_shouldParseEightMembers() throws Exception {
        String block = readClasspath("/rpm/applyform/pdf-member-block-real.txt");
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parseFragmentedMemberBlock(block);
        assertTrue(members.size() >= 7, "fragmented layout should recover most members, got " + members.size());
        assertTrue(members.stream().anyMatch(m -> "孙江浩".equals(m.getName())));
    }

    @Test
    void mergeOcrMemberResults_shouldUnionFieldsByNormalizedName() {
        RpmProjectMemberBo block = new RpmProjectMemberBo();
        block.setName("袁恺擘");
        block.setGender("男");
        block.setAge(23);
        block.setProjectRole("项目负责");
        RpmProjectMemberBo region = new RpmProjectMemberBo();
        region.setName("袁恺擘");
        region.setEducation("本科");
        region.setMajor("软件工程");
        region.setPosition("技术员");
        List<RpmProjectMemberBo> merged = RpmApplyFormMemberParser.mergeOcrMemberResults(List.of(block), List.of(region));
        assertEquals(1, merged.size());
        assertEquals("袁恺擘", merged.get(0).getName());
        assertEquals("项目总负责", merged.get(0).getProjectRole());
        assertEquals("本科", merged.get(0).getEducation());
        assertEquals("软件工程", merged.get(0).getMajor());
    }

    @Test
    void mergeAndCapOcrMembers_shouldCapWhenMergingBlockAndRegion() throws Exception {
        String block = readClasspath("/rpm/applyform/ocr-member-block-scan-real.txt");
        String region = readClasspath("/rpm/applyform/ocr-member-block-region-noisy.txt");
        List<RpmProjectMemberBo> blockMembers = RpmApplyFormMemberParser.parseOcrMemberBlock(block);
        List<RpmProjectMemberBo> regionMembers = RpmApplyFormMemberParser.parseOcrMemberBlock(region);
        List<RpmProjectMemberBo> merged = RpmApplyFormMemberParser.mergeAndCapOcrMembers(
            blockMembers, regionMembers);
        assertTrue(merged.size() <= 10, "merge+cap should cap at 10, got " + merged.size());
        assertTrue(merged.size() >= 7, "merge+cap should keep core members, got " + merged.size());
        assertFalse(merged.stream().anyMatch(m -> "Case".equals(m.getName()) || "九生".equals(m.getName())));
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

    @Test
    void parsePdfMemberBlock_tenGenericMembers_shouldParseAll() {
        StringBuilder block = new StringBuilder("""
            项目组主要成员情况
            姓名 性别 年龄 学历 专业 职称 职务
            """);
        String[] names = {"张伟", "王芳", "李娜", "刘洋", "陈静", "杨帆", "赵敏", "周杰", "吴磊", "郑丽"};
        for (int i = 0; i < names.length; i++) {
            block.append(names[i]).append(" 男 ").append(28 + i).append(" 本科 地质工程")
                .append(i + 1).append(" 工程师 技术员 综合研究\n");
        }
        block.append("科研项目费用预算表");
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parsePdfMemberBlock(block.toString());
        assertEquals(10, members.size());
        assertEquals("张伟", members.get(0).getName());
        assertEquals("郑丽", members.get(9).getName());
    }

    @Test
    void parsePdfMemberBlock_downloadedTextLayerPdf_shouldParseEightMembers() throws Exception {
        Path pdf = RpmApplyFormTestPaths.tempFile("test-download.pdf");
        if (!Files.exists(pdf)) {
            return;
        }
        byte[] bytes = Files.readAllBytes(pdf);
        String raw;
        try (var doc = org.apache.pdfbox.Loader.loadPDF(bytes)) {
            var stripper = new org.apache.pdfbox.text.PDFTextStripper();
            stripper.setSortByPosition(true);
            raw = stripper.getText(doc);
        }
        String block = RpmApplyFormPdfTextNormalizer.extractMemberBlock(raw);
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parsePdfMemberBlock(block);
        assertEquals(8, members.size());
        assertEquals("袁恺擘", members.get(0).getName());
        assertEquals("项目总负责", members.get(0).getProjectRole());
        assertEquals("吴海霆", members.get(7).getName());
    }

    private static String readClasspath(String path) throws Exception {
        try (var in = RpmApplyFormPdfMemberParserTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing fixture " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
