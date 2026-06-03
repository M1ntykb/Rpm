package org.dromara.rpm.service.support.applyform;

import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.hwpf.usermodel.Table;
import org.apache.poi.hwpf.usermodel.TableIterator;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

class RpmApplyFormKanukaDocInspectTest {

    private static final Path DOC = Path.of(System.getenv("TEMP"), "rpm_kanuka_sample.doc");

    @Tag("dev")
    @Test
    void inspectKanukaDoc() throws Exception {
        if (!Files.exists(DOC)) {
            return;
        }
        StringBuilder log = new StringBuilder();
        byte[] bytes = Files.readAllBytes(DOC);
        String text = RpmApplyFormDocLegacyTextExtractor.extractText(bytes);
        dumpSectionMarkers(text, log);
        dumpTableRows(bytes, log);
        RpmApplyFormParseVo vo = new RpmApplyFormDocParser().parseBytes(bytes);
        printField("progressPlan", vo.getProgressPlan(), log);
        printField("expectedTarget", vo.getExpectedTarget(), log);
        printField("researchSummary", vo.getResearchSummary(), log);
        printField("innovationPoints", vo.getInnovationPoints(), log);
        Files.writeString(Path.of("f:/Code/RuoYi-Vue-Plus-5.X/RuoYi-Vue-Plus-5.X/docs/_kanuka_inspect.txt"), log.toString());
    }

    private static void dumpSectionMarkers(String text, StringBuilder log) {
        String[] keys = {
            "项目进度安排", "研究目标", "主要研究开发内容", "项目创新点", "研究方法和工艺技术路线"
        };
        System.out.println("=== TEXT LENGTH " + text.length() + " ===");
        log.append("=== TEXT LENGTH ").append(text.length()).append(" ===\n");
        for (String key : keys) {
            int idx = text.indexOf(key);
            String line = key + " idx=" + idx;
            System.out.println(line);
            log.append(line).append('\n');
            if (idx >= 0) {
                String snip = text.substring(Math.max(0, idx - 20), Math.min(text.length(), idx + 180));
                log.append("  SNIP: ").append(snip).append('\n');
            }
        }
    }

    private static void dumpTableRows(byte[] bytes, StringBuilder log) throws Exception {
        log.append("=== TABLE ROWS (label|value) ===\n");
        try (HWPFDocument doc = new HWPFDocument(Files.newInputStream(DOC))) {
            Range range = doc.getRange();
            TableIterator iter = new TableIterator(range);
            int t = 0;
            while (iter.hasNext()) {
                Table table = iter.next();
                t++;
                for (int r = 0; r < table.numRows(); r++) {
                    var cells = RpmApplyFormWordTableRows.fromHwpf(table).get(r);
                    if (cells == null || cells.isEmpty()) {
                        continue;
                    }
                    String c0 = cells.size() > 0 ? cells.get(0) : "";
                    String c1 = cells.size() > 1 ? cells.get(1) : "";
                    if (c0.contains("进度") || c0.contains("研究目标") || c0.contains("研究开发")
                        || c0.contains("创新点") || c1.contains("进度") || c1.contains("研究目标")) {
                        System.out.println("T" + t + "R" + r + " c0=" + trunc(c0, 80));
                        log.append("T").append(t).append("R").append(r).append(" c0=").append(trunc(c0, 80)).append('\n');
                        log.append("       c1=").append(trunc(c1, 400)).append('\n');
                    }
                }
            }
        }
    }

    private static void printField(String name, String value, StringBuilder log) {
        log.append("=== ").append(name).append(" len=").append(value == null ? 0 : value.length()).append(" ===\n");
        log.append(value == null ? "(null)" : trunc(value, 800)).append('\n');
    }

    private static String trunc(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
