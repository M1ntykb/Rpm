package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RpmApplyFormHeadAnchorResolveTest {

    @org.junit.jupiter.api.Tag("dev")
    @Test
    void resolveHeadAnchoredParts_shouldMergePrefixMajorFragments() throws Exception {
        String flat = "硕士研 矿物学、岩石 孙江浩 男 33 中级工程师 主任助理 技术顾问 究生 学、矿床学";
        Object parts = invokeResolve(flat, false);
        assertNotNull(parts, "resolveHeadAnchoredParts should not be null");

        Method headMethod = parts.getClass().getDeclaredMethod("head");
        Object head = headMethod.invoke(parts);
        Method nameMethod = head.getClass().getDeclaredMethod("name");
        assertEquals("孙江浩", nameMethod.invoke(head));

        Method blobMethod = parts.getClass().getDeclaredMethod("blob");
        String blob = (String) blobMethod.invoke(parts);
        System.out.println("blob=" + blob);

        var members = RpmApplyFormMemberParser.parsePdfMemberBlock(
            Files.readString(Path.of("src/test/resources/rpm/applyform/pdf-member-block-real.txt")));
        RpmProjectMemberBo sun = members.stream().filter(m -> "孙江浩".equals(m.getName())).findFirst().orElseThrow();
        System.out.println("孙江浩 major=" + sun.getMajor() + " edu=" + sun.getEducation());
        assertEquals("矿物学、岩石学、矿床学", sun.getMajor());
        assertEquals("硕士研究生", sun.getEducation());
    }

    private static Object invokeResolve(String flat, boolean ocrPrepare) throws Exception {
        Method m = RpmApplyFormMemberParser.class.getDeclaredMethod(
            "resolveHeadAnchoredParts", String.class, boolean.class);
        m.setAccessible(true);
        return m.invoke(null, flat, ocrPrepare);
    }
}
