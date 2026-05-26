package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.config.RpmApplyFormOcrProperties;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** 开发调试：OCR 成员块提取与解析结果 */
public final class RpmApplyFormOcrMemberDebugCli {

    private RpmApplyFormOcrMemberDebugCli() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: RpmApplyFormOcrMemberDebugCli <scan.pdf> [out-dir]");
            System.exit(1);
        }
        Path pdf = Path.of(args[0]);
        Path outDir = args.length > 1 ? Path.of(args[1]) : pdf.getParent();

        RpmApplyFormOcrProperties props = new RpmApplyFormOcrProperties();
        props.getOcrTesseract().setEnabled(true);
        props.getOcrTesseract().setDatapath("auto");
        props.getOcrTesseract().setDpi(300);
        props.getOcrTesseract().setMaxPages(10);
        props.getOcrTesseract().setMemberRegionEnabled(true);
        props.getOcrTesseract().setMemberRegionDpi(450);
        props.getOcrTesseract().setMemberRegionPage(3);

        RpmApplyFormTesseractOcrTextExtractor ocr = new RpmApplyFormTesseractOcrTextExtractor(props);
        if (!ocr.isAvailable()) {
            System.err.println("OCR unavailable");
            System.exit(2);
        }
        String raw = ocr.extractFromPdf(Files.readAllBytes(pdf));
        String regionText = ocr.extractMemberRegionFromPdf(Files.readAllBytes(pdf));
        Files.writeString(outDir.resolve("ocr-member-region.txt"), regionText, StandardCharsets.UTF_8);
        List<RpmProjectMemberBo> regionMembers = RpmApplyFormMemberParser.parseOcrMemberBlock(regionText);
        System.out.println("regionLen=" + regionText.length() + " regionMembers=" + regionMembers.size()
            + " regionScore=" + RpmApplyFormMemberRegionOcrSelector.score(regionText));

        String memberBlock = RpmApplyFormOcrTextNormalizer.extractMemberBlock(raw);
        String normalized = RpmApplyFormOcrTextNormalizer.forTemplate(raw);
        List<RpmProjectMemberBo> members = RpmApplyFormMemberParser.parsePdfMemberBlock(memberBlock);

        Files.writeString(outDir.resolve("ocr-member-block.txt"), memberBlock, StandardCharsets.UTF_8);
        Files.writeString(outDir.resolve("ocr-raw.txt"), raw == null ? "" : raw, StandardCharsets.UTF_8);
        Files.writeString(outDir.resolve("ocr-normalized-snippet.txt"),
            normalized.substring(0, Math.min(3000, normalized.length())), StandardCharsets.UTF_8);

        for (String kw : new String[] { "项目组", "主要成员", "成员情况", "姓名", "性别", "袁", "恺", "预算表" }) {
            int i = raw == null ? -1 : RpmApplyFormOcrTextNormalizer.fuzzyIndexOf(raw, kw);
            System.out.println("fuzzy[" + kw + "]=" + i);
        }

        System.out.println("rawLen=" + (raw == null ? 0 : raw.length()));
        System.out.println("memberBlockLen=" + memberBlock.length());
        System.out.println("memberBlockStart=" + RpmApplyFormOcrTextNormalizer.fuzzyIndexOf(raw, "项目组主要成员情况"));
        System.out.println("parsedMembers=" + members.size());
        for (RpmProjectMemberBo m : members) {
            System.out.println("  " + m.getName() + " " + m.getGender() + " " + m.getAge()
                + " role=" + m.getProjectRole() + " title=" + m.getTitle());
        }
    }
}
