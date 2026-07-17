package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@Tag("dev")
class RpmApplyFormMarkdownMemberExtractorTest {

    @Test
    void extractMembers_pipeTable_shouldParseRows() {
        String md = """
            | 姓名 | 性别 | 年龄 | 学历 | 职称 | 职务 | 作用 |
            | --- | --- | --- | --- | --- | --- | --- |
            | 李四 | 女 | 32 | 硕士 | 工程师 | 主任 | 负责人 |
            | 王五 | 男 | 40 | 本科 | 高工 | 副主任 | 成员 |
            """;
        List<RpmProjectMemberBo> members = RpmApplyFormMarkdownMemberExtractor.extractMembers(md);
        assertFalse(members.isEmpty());
        assertEquals("李四", members.get(0).getName());
        assertEquals("女", members.get(0).getGender());
        assertEquals(32, members.get(0).getAge());
    }
}
