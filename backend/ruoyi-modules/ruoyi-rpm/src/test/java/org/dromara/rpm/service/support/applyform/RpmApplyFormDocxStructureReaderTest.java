package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmApplyFormDocxStructureReaderTest {

    @Test
    void parseMembers_sampleDocx_shouldReadTableColumns() throws Exception {
        byte[] docxBytes = loadSampleDocx();
        if (docxBytes == null || docxBytes.length == 0) {
            System.out.println("[SKIP] 申报表 DOCX 夹具未找到。请执行：将本地 %TEMP%\\rpm_apply_sample.docx 复制到 src/test/resources/rpm/applyform/科研项目申报表-科研项目管理系统.docx （或保持原名），然后重跑测试。详见 resources/rpm/applyform/README.md");
            return;
        }
        List<RpmProjectMemberBo> members = RpmApplyFormDocxStructureReader.parseMembers(docxBytes);
        assertEquals(8, members.size());
        assertMember(members.get(0), "袁恺擘", "项目总负责", "软件工程", null, "技术员");
        assertMember(members.get(1), "孙江浩", "项目副负责", "矿物学、岩石学、矿床学", "中级工程师", "主任助理");
        assertMember(members.get(4), "柴陆军", "综合研究", "地下水科学与工程", "高级工程师", "技术员");
        assertMember(members.get(5), "姜关涛", "综合研究", "计算机科学与技术", null, "技术员");
    }

    private static byte[] loadSampleDocx() throws Exception {
        // 优先 classpath 资源（CI 友好，已纳入 fixtures）
        String[] candidates = {
            "/rpm/applyform/rpm_apply_members_sample.docx",
            "/rpm/applyform/科研项目申报表-科研项目管理系统.docx",
            "/rpm/applyform/rpm_apply_sample.docx"
        };
        for (String res : candidates) {
            try (var is = RpmApplyFormDocxStructureReaderTest.class.getResourceAsStream(res)) {
                if (is != null) {
                    return is.readAllBytes();
                }
            }
        }
        // 回退本地 TEMP（兼容旧调试习惯）
        Path tempDocx = Path.of(System.getenv("TEMP"), "rpm_apply_sample.docx");
        if (Files.exists(tempDocx)) {
            return Files.readAllBytes(tempDocx);
        }
        return null;
    }

    private static void assertMember(
        RpmProjectMemberBo row,
        String name,
        String role,
        String major,
        String title,
        String position
    ) {
        assertEquals(name, row.getName(), "name");
        assertEquals(role, row.getProjectRole(), "role for " + name);
        assertEquals(major, row.getMajor(), "major for " + name);
        assertEquals(title, row.getTitle(), "title for " + name);
        if (position == null) {
            assertTrue(row.getPosition() == null || row.getPosition().isEmpty(), "position for " + name);
        } else {
            assertEquals(position, row.getPosition(), "position for " + name);
        }
    }
}
