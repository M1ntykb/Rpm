package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** 开发调试：扫描 PDF 完整 parse 结果 */
public final class RpmApplyFormOcrParseDebugCli {

    private RpmApplyFormOcrParseDebugCli() {
    }

    public static void main(String[] args) throws Exception {
        Path pdf = Path.of(args[0]);
        RpmApplyFormOcrProperties props = new RpmApplyFormOcrProperties();
        props.setOcrEnabled(true);
        props.getOcrTesseract().setEnabled(true);
        props.getOcrTesseract().setDatapath("auto");
        props.getOcrTesseract().setDpi(300);
        props.getOcrTesseract().setMaxPages(10);

        RpmApplyFormTesseractOcrTextExtractor ocr = new RpmApplyFormTesseractOcrTextExtractor(props);
        byte[] bytes = Files.readAllBytes(pdf);
        String raw = ocr.extractFromPdf(bytes);
        String normalized = RpmApplyFormOcrTextNormalizer.forTemplate(raw);
        System.out.println("idxReporting=" + normalized.indexOf("填报单位"));
        System.out.println("idxUnit=" + normalized.indexOf("技术创新中心"));
        System.out.println("idxPlan=" + normalized.indexOf("2026.01-2026.7"));
        int idx = normalized.indexOf("填报单位");
        if (idx >= 0) {
            System.out.println("coverSnippet=" + normalized.substring(idx, Math.min(idx + 80, normalized.length())));
        }

        RpmApplyFormPdfBoxParser parser = new RpmApplyFormPdfBoxParser(ocr, new RpmApplyFormOcrTextPipeline(props));
        RpmApplyFormParseVo vo = parser.parse(new ByteArrayInputStream(bytes),
            ParseOptions.defaults().setEnableOcr(true));

        long recognized = vo.getRecognizedFields().values().stream().filter(Boolean::booleanValue).count();
        System.out.println("template=" + vo.getTemplateName());
        System.out.println("projectName=" + vo.getProjectName());
        System.out.println("leaderName=" + vo.getLeaderName());
        System.out.println("reportingUnit=" + vo.getReportingUnit());
        System.out.println("recognized=" + recognized);
        System.out.println("members=" + (vo.getMemberList() == null ? 0 : vo.getMemberList().size()));
        vo.getRecognizedFields().forEach((k, v) -> {
            if (Boolean.TRUE.equals(v)) {
                System.out.println("  field:" + k);
            }
        });
    }
}
