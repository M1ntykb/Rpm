package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmApplyFormDocxParserBudgetIntegrationTest {

    private final RpmApplyFormDocxParser parser = new RpmApplyFormDocxParser();

    @Test
    void parseSampleDocx_shouldIncludeBudgetLinesInVo() throws Exception {
        Path docx = RpmApplyFormTestPaths.tempFile("rpm_apply_sample.docx");
        if (!Files.exists(docx)) {
            return;
        }
        RpmApplyFormParseVo vo = parser.parseBytes(Files.readAllBytes(docx));
        assertTrue(Boolean.TRUE.equals(vo.getRecognizedFields().get("budgetLines")));
        assertTrue(vo.getBudgetLines().stream().anyMatch(l -> "D17".equals(l.getSubjectCode())
            && l.getAmountWan() != null && l.getAmountWan().compareTo(new BigDecimal("2.8")) == 0));
        assertEquals(0, new BigDecimal("3.1").compareTo(vo.getTotalBudgetWan()));
    }
}
