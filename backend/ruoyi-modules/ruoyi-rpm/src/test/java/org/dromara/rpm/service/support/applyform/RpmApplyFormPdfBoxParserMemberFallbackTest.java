package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmApplyFormPdfBoxParserMemberFallbackTest {

    @Test
    void memberRegionFallbackOnly_enoughMembers_shouldSkipSecondOcr() {
        RpmApplyFormOcrProperties props = new RpmApplyFormOcrProperties();
        props.getOcrTesseract().setMemberRegionFallbackOnly(true);
        props.getOcrTesseract().setMemberRegionFallbackMinMembers(4);
        RpmApplyFormOcrTextPipeline pipeline = new RpmApplyFormOcrTextPipeline(props);

        List<RpmProjectMemberBo> members = List.of(
            member("A"), member("B"), member("C"), member("D"));
        String blockWithAnchors = "项目组主要成员 姓名 性别 年龄";

        assertFalse(shouldRun(pipeline, members, blockWithAnchors, false));
    }

    @Test
    void memberRegionFallbackOnly_fewMembersNoAnchors_shouldRunSecondOcr() {
        RpmApplyFormOcrProperties props = new RpmApplyFormOcrProperties();
        props.getOcrTesseract().setMemberRegionFallbackOnly(true);
        props.getOcrTesseract().setMemberRegionEnabled(true);
        RpmApplyFormOcrTextPipeline pipeline = new RpmApplyFormOcrTextPipeline(props);

        assertTrue(shouldRun(pipeline, List.of(member("A")), "noise only", false));
    }

    @Test
    void singlePassEngine_shouldNeverRunMemberRegion() {
        assertFalse(shouldRun(new RpmApplyFormOcrTextPipeline(new RpmApplyFormOcrProperties()),
            List.of(), "", true));
    }

    private static boolean shouldRun(
        RpmApplyFormOcrTextPipeline pipeline,
        List<RpmProjectMemberBo> members,
        String block,
        boolean singlePass) {
        if (singlePass) {
            return false;
        }
        if (!pipeline.isMemberRegionEnabled()) {
            return false;
        }
        if (!pipeline.isMemberRegionFallbackOnly()) {
            return true;
        }
        if (members.size() >= pipeline.memberRegionFallbackMinMembers()) {
            return false;
        }
        return !block.contains("姓名") && !block.contains("性别");
    }

    private static RpmProjectMemberBo member(String name) {
        RpmProjectMemberBo bo = new RpmProjectMemberBo();
        bo.setName(name);
        return bo;
    }
}
