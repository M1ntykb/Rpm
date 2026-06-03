package org.dromara.rpm.service.support.applyform;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

@Tag("dev")
class RpmApplyFormCoverInspectTest {

    @Test
    void dumpCoverFields() throws Exception {
        Path docx = Path.of(System.getenv("TEMP"), "rpm_apply_sample.docx");
        Path pdf = Path.of(System.getenv("TEMP"), "test-download.pdf");
        if (Files.exists(docx)) {
            String text = RpmApplyFormDocxTextExtractor.extractText(Files.readAllBytes(docx));
            System.out.println("textLen=" + text.length());
            System.out.println("head=" + text.substring(0, Math.min(400, text.length())).replace("\n", "\\n"));
            for (String key : new String[] { "项目名称", "项目负责人", "项目总经费", "华北有色" }) {
                System.out.println("indexOf " + key + "=" + text.indexOf(key));
            }
            int idx = text.indexOf("项目名称");
            System.out.println("=== DOCX around projectName ===");
            if (idx >= 0) {
                String snippet = text.substring(Math.max(0, idx - 20), Math.min(text.length(), idx + 200));
                System.out.println("snippetLen=" + snippet.length());
                System.out.println(java.util.regex.Pattern.compile("项目名称\\s*([^项目负责人\\s]{2,120}?)\\s*项目负责人")
                    .matcher(text).find());
                var m = java.util.regex.Pattern.compile("项目名称\\s*([^项目负责人\\s]{2,120}?)\\s*项目负责人").matcher(text);
                if (m.find()) {
                    System.out.println("regex group1=" + m.group(1));
                } else {
                    System.out.println("regex no match at idx region: [" + text.substring(idx, Math.min(text.length(), idx + 80)) + "]");
                }
            }
            var vo = RpmApplyFormTemplateParser.parse(text);
            System.out.println("projectName=" + vo.getProjectName());
            System.out.println("leaderName=" + vo.getLeaderName());
        }
    }
}
