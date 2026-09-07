package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmApplyFormDocxBudgetReaderTest {

    @Test
    void parseSampleDocx_shouldExtractIntangibleAssetLines() throws Exception {
        Path docx = RpmApplyFormTestPaths.tempFile("rpm_apply_sample.docx");
        if (!Files.exists(docx)) {
            return;
        }
        byte[] bytes = Files.readAllBytes(docx);
        var lines = RpmApplyFormDocxBudgetReader.parse(bytes);
        assertTrue(RpmApplyFormBudgetParser.hasRecognizedAmounts(lines));

        Map<String, RpmApplyFormBudgetLineBo> byCode = lines.stream()
            .collect(Collectors.toMap(RpmApplyFormBudgetLineBo::getSubjectCode, Function.identity()));

        assertAmount(byCode.get("D17"), "2.8");
        assertAmount(byCode.get("D18"), "0.3");
        assertAmount(byCode.get("D16"), "3.1");
    }

    @Test
    void parseFromText_fallbackOnFlattenedDocxText() throws Exception {
        Path docx = RpmApplyFormTestPaths.tempFile("rpm_apply_sample.docx");
        if (!Files.exists(docx)) {
            return;
        }
        String text = RpmApplyFormDocxTextExtractor.extractText(Files.readAllBytes(docx));
        var lines = RpmApplyFormBudgetParser.parseFromText(text);
        assertTrue(RpmApplyFormBudgetParser.hasRecognizedAmounts(lines));
    }

    private static void assertAmount(RpmApplyFormBudgetLineBo line, String expected) {
        assertNotNull(line, "missing budget line");
        assertEquals(0, new BigDecimal(expected).compareTo(line.getAmountWan()), line.getSubjectCode());
    }
}
