package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.vo.RpmApplyFormMemberVo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** 本地调试 docx 解析，mvn -pl ruoyi-modules/ruoyi-rpm exec:java -Dexec.mainClass=... */
public final class RpmApplyFormDocxDebug {

    public static void main(String[] args) throws Exception {
        Path docx = Path.of(System.getenv("TEMP"), "rpm_apply_sample.docx");
        if (!Files.exists(docx)) {
            System.err.println("missing " + docx);
            return;
        }
        byte[] bytes = Files.readAllBytes(docx);
        String text = RpmApplyFormDocxTextExtractor.extractText(bytes);
        List<RpmProjectMemberBo> tableMembers = RpmApplyFormDocxStructureReader.parseMembers(bytes);
        System.out.println("TEXT_LEN=" + text.length());
        System.out.println("TABLE_MEMBERS=" + tableMembers.size());
        RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text, tableMembers);
        System.out.println("reportingUnit=" + vo.getReportingUnit());
        System.out.println("applyFillDate=" + vo.getApplyFillDate());
        for (RpmApplyFormMemberVo row : vo.getMemberList()) {
            System.out.printf("%s|%s|%s|%s|%s|%s%n",
                row.getName(), row.getMajor(), row.getTitle(), row.getPosition(), row.getProjectRole(), row.getEducation());
        }
    }

    private RpmApplyFormDocxDebug() {
    }
}
