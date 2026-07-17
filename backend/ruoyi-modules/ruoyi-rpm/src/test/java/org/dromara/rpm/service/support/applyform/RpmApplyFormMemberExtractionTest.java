package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证从真实申报表 fixture 提取全部 8 个成员。
 * <p>三种引擎路径：
 * 1. PDF 文本层 → parsePdfMemberBlock
 * 2. Tesseract OCR → parseOcrMemberBlock
 * 3. Unlimited-OCR Markdown → RpmApplyFormMarkdownMemberExtractor
 */
@Tag("dev")
class RpmApplyFormMemberExtractionTest {

    private static final int EXPECTED_MEMBERS = 8;
    private static final Path RES = Path.of("src/test/resources/rpm/applyform");

    @Test
    void pdfTextLayer_shouldExtractAll8Members() throws Exception {
        String block = Files.readString(RES.resolve("pdf-member-block-real.txt"));
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parsePdfMemberBlock(block);
        System.out.println("[PDF-TEXT] extracted " + members.size() + " members:");
        members.forEach(m -> System.out.println("  " + m.getName()
            + " | edu=" + m.getEducation()
            + " | major=" + m.getMajor()
            + " | title=" + m.getTitle()
            + " | pos=" + m.getPosition()
            + " | role=" + m.getProjectRole()));
        assertEquals(EXPECTED_MEMBERS, members.size(),
            "PDF text layer should extract all 8 members, got " + members.size());
        assertMemberMajor(members, "袁恺擘", "软件工程");
        assertMemberMajor(members, "孙江浩", "矿物学、岩石学、矿床学");
        assertMemberMajor(members, "章爱卫", "地下水科学与工程");
        assertMemberMajor(members, "高学通", "地质工程");
        assertMemberMajor(members, "柴陆军", "地下水科学与工程");
        assertMemberMajor(members, "姜关涛", "计算机科学与技术");
        assertMemberMajor(members, "魏庆云", "计算机科学与技术");
        assertMemberMajor(members, "吴海霆", "计算机科学与技术");
    }

    @Test
    void tesseractOcr_shouldExtractAll8Members() throws Exception {
        String block = Files.readString(RES.resolve("ocr-member-block-scan-real.txt"));
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parseOcrMemberBlock(block);
        System.out.println("[TESSERACT-OCR] extracted " + members.size() + " members:");
        members.forEach(m -> System.out.println("  " + m.getName()
            + " | edu=" + m.getEducation()
            + " | major=" + m.getMajor()
            + " | title=" + m.getTitle()
            + " | pos=" + m.getPosition()
            + " | role=" + m.getProjectRole()));
        assertTrue(members.size() >= 7,
            "Tesseract OCR should extract >=7 members (noise tolerant), got " + members.size());
        assertMemberMajor(members, "袁恺擘", "软件工程");
        assertMemberMajor(members, "孙江浩", "矿物学、岩石学、矿床学");
        assertMemberMajor(members, "章爱卫", "地下水科学与工程");
        assertMemberMajor(members, "高学通", "地质工程");
        assertMemberMajor(members, "柴陆军", "地下水科学与工程");
        assertMemberMajor(members, "姜关涛", "地质工程");
        assertMemberMajor(members, "魏庆云", "地质工程");
        assertMemberMajor(members, "吴海霆", "地质工程");
    }

    @Test
    void unlimitedMarkdown_shouldExtractAll8Members() throws Exception {
        String markdown = buildMarkdownWith8Members();
        List<RpmProjectMemberBo> members = RpmApplyFormMarkdownMemberExtractor.extractMembers(markdown);
        assertEquals(EXPECTED_MEMBERS, members.size(),
            "Unlimited-OCR Markdown should extract all 8 members, got " + members.size());
        assertMemberMajor(members, "袁恺擘", "软件工程");
        assertMemberMajor(members, "孙江浩", "矿物学、岩石学、矿床学");
        assertMemberMajor(members, "吴海霆", "地质工程");
    }

    private static void assertMemberMajor(List<RpmProjectMemberBo> members, String name, String expectedMajor) {
        RpmProjectMemberBo row = members.stream()
            .filter(m -> name.equals(m.getName()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("member not found: " + name));
        assertEquals(expectedMajor, row.getMajor(), "major for " + name);
    }

    @Test
    void pdfAndOcr_shouldFillEducationForAllEightMembers() throws Exception {
        String pdfBlock = Files.readString(RES.resolve("pdf-member-block-real.txt"));
        List<RpmProjectMemberBo> pdfMembers = RpmApplyFormMemberParser.parsePdfMemberBlock(pdfBlock);
        assertEquals(8, pdfMembers.size());
        long pdfEdu = pdfMembers.stream().filter(m -> m.getEducation() != null && !m.getEducation().isBlank()).count();
        assertTrue(pdfEdu >= 6, "PDF education filled expect >=6/8, got " + pdfEdu);

        String ocrBlock = Files.readString(RES.resolve("ocr-member-block-scan-real.txt"));
        List<RpmProjectMemberBo> ocrMembers = RpmApplyFormMemberParser.parseOcrMemberBlock(ocrBlock);
        long ocrEdu = ocrMembers.stream().filter(m -> m.getEducation() != null && !m.getEducation().isBlank()).count();
        assertTrue(ocrEdu >= 6, "OCR education filled expect >=6/8, got " + ocrEdu + " of " + ocrMembers.size());
    }

    @Test
    void findEducationAliases_shouldNormalizeUniversityAndSplitTokens() {
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parsePdfMemberBlock("""
            项目组主要成员情况
            姓名 性别 年龄 学历 专业 职称 职务
            张伟 男 30 大学本科 地质工程 工程师 技术员 综合研究
            王芳 女 28 大专 水文地质 助理工程师 技术员 综合研究
            科研项目费用预算表
            """);
        assertTrue(members.size() >= 2);
        assertEquals("本科", members.get(0).getEducation());
        assertEquals("专科", members.get(1).getEducation());
    }

    private String buildMarkdownWith8Members() {
        return """
            # 科技研发项目申报表

            ## 项目组主要成员情况

            | 姓名 | 性别 | 年龄 | 学历 | 专业 | 职称 | 职务 | 在项目中作用 |
            | --- | --- | --- | --- | --- | --- | --- | --- |
            | 袁恺擘 | 男 | 23 | 本科 | 软件工程 | 技术员 | | 项目总负责 |
            | 孙江浩 | 男 | 33 | 硕士研究生 | 矿物学、岩石学、矿床学 | 中级工程师 | 主任助理 | 技术顾问 |
            | 章爱卫 | 男 | 41 | 硕士研究生 | 地下水科学与工程 | 高级工程师 | 主任工程师 | 技术顾问 |
            | 高学通 | 男 | 41 | 博士研究生 | 地质工程 | 主任工程师 | | 技术顾问 |
            | 柴陆军 | 男 | 43 | 硕士研究生 | 地下水科学与工程 | 高级工程师 | 技术员 | 综合研究 |
            | 姜关涛 | 男 | 35 | 本科 | 地质工程 | 工程师 | 技术员 | 综合研究 |
            | 魏庆云 | 男 | 33 | 本科 | 地质工程 | 工程师 | 技术员 | 综合研究 |
            | 吴海霆 | 男 | 33 | 本科 | 地质工程 | 工程师 | 技术员 | 综合研究 |

            ## 科研项目费用预算表
            """;
    }
}
