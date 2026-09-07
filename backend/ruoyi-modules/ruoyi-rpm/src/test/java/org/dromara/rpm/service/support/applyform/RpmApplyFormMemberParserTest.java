package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class RpmApplyFormMemberParserTest {

    @Test
    void parsePdfMemberBlock_singleLineRow_shouldNotThrow() {
        String line = "袁恺擘 男 23 本科 软件工程 技术员 项目负责";
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parsePdfMemberBlock(
            "项目组主要成员情况\n姓名 性别 年龄 学历 专业 职称 职务\n" + line);
        assertEquals(1, members.size());
        assertMember(members.get(0), "袁恺擘", "项目总负责", "软件工程", null, "技术员");
    }

    @Test
    void parseMemberBlock_realDocText_shouldMatchNamesAndRoles() throws Exception {
        Path sample = RpmApplyFormTestPaths.tempFile("rpm_apply_text.txt");
        assumeTrue(Files.exists(sample), "本地夹具 %TEMP%/rpm_apply_text.txt 不存在，跳过实表回归");
        String text = Files.readString(sample, StandardCharsets.UTF_8);
        int start = text.indexOf("项目组主要成员情况");
        int end = text.indexOf("科研项目费用预算表", start);
        String block = text.substring(start, end);

        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parseMemberBlock(block);
        assertEquals(8, members.size());

        assertMember(members.get(0), "袁恺擘", "项目总负责", "软件工程", null, "技术员");
        assertMember(members.get(1), "孙江浩", "技术顾问", "矿物学、岩石学、矿床学", "中级工程师", "主任助理");
        assertMember(members.get(2), "章爱卫", "技术顾问", "地下水科学与工程", "高级工程师", "主任工程师");
        assertMember(members.get(3), "高学通", "技术顾问", "地质工程", "正高级工程师", "主任工程师");
        assertMember(members.get(4), "柴陆军", "综合研究", "地下水科学与工程", "高级工程师", "技术员");
        assertMember(members.get(5), "姜关涛", "综合研究", "计算机科学与技术", null, "技术员");
        assertMember(members.get(6), "魏庆云", "综合研究", "计算机科学与技术", null, "技术员");
        assertMember(members.get(7), "吴海霆", "综合研究", "计算机科学与技术", null, "技术员");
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
