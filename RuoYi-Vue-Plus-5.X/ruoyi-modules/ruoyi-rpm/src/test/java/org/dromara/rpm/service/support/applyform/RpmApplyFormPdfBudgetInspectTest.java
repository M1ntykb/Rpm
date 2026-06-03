package org.dromara.rpm.service.support.applyform;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

@Tag("dev")
class RpmApplyFormPdfBudgetInspectTest {

    @Test
    void dumpPdfBudgetLines() throws Exception {
        Path pdf = Path.of(System.getenv("TEMP"), "test-download.pdf");
        if (!Files.exists(pdf)) {
            return;
        }
        String raw;
        try (PDDocument document = Loader.loadPDF(Files.readAllBytes(pdf))) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            raw = stripper.getText(document);
        }
        int idx = raw.indexOf("科研项目费用预算表");
        if (idx < 0) {
            return;
        }
        int end = raw.indexOf("申报单位意见", idx);
        if (end < 0) {
            end = raw.length();
        }
        String section = raw.substring(idx, end);
        System.out.println("=== line-by-line budget section ===");
        for (String line : section.split("\n")) {
            String t = line.strip();
            if (!t.isEmpty()) {
                System.out.println("|" + t + "|");
            }
        }
    }
}
