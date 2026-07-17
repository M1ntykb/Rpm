package org.dromara.rpm.service.support.applyform;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmApplyFormParseTask;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * PDF 申报表解析器（M2：PDFBox 文本 + 成员行解析；M2.5：扫描件检测与 OCR 扩展点）。
 */
@Component
@Order(30)
public class RpmApplyFormPdfBoxParser implements IApplyFormParser {

    private static final byte[] PDF_MAGIC = {'%', 'P', 'D', 'F'};

    private final RpmApplyFormOcrTextExtractor ocrTextExtractor;
    private final RpmApplyFormOcrTextPipeline ocrTextPipeline;

    public RpmApplyFormPdfBoxParser(
        RpmApplyFormOcrTextExtractor ocrTextExtractor,
        RpmApplyFormOcrTextPipeline ocrTextPipeline) {
        this.ocrTextExtractor = ocrTextExtractor;
        this.ocrTextPipeline = ocrTextPipeline;
    }

    @Override
    public boolean supports(String filename, InputStream peek) {
        if (RpmApplyFormParserSupport.hasSuffix(filename, "pdf")) {
            return true;
        }
        try {
            return RpmApplyFormParserSupport.startsWithMagic(peek, PDF_MAGIC);
        } catch (IOException ex) {
            return false;
        }
    }

    @Override
    public RpmApplyFormParseVo parse(InputStream in, ParseOptions opts) throws RpmApplyFormParseException {
        try {
            byte[] bytes = RpmApplyFormParserSupport.readAllBytes(in);
            ExtractedText extracted = resolveExtractedText(bytes, opts);
            RpmApplyFormParseVo vo = buildVo(extracted.text(), extracted.viaOcr(), bytes, opts);
            if (extracted.viaOcr()) {
                vo.setTemplateName("华北有色科技研发项目申报表(pdf-OCR)");
                vo.setOcrEngine(ocrTextExtractor.engineId());
                vo.getParseNotes().add(0, "已使用 " + ocrTextExtractor.engineDisplayName()
                    + " 识别扫描 PDF，字段与成员表请人工核对");
            }
            return vo;
        } catch (RpmApplyFormParseException ex) {
            throw ex;
        } catch (IOException ex) {
            throw RpmApplyFormParseException.parseFailed(ex.getMessage(),
                "PDF 文件读取失败，请确认文件未损坏。");
        } catch (Exception ex) {
            throw RpmApplyFormParseException.parseFailed(ex.getMessage(),
                "申报表 PDF 解析异常，请改用手工录入或上传 docx。");
        }
    }

    private record ExtractedText(String text, boolean viaOcr) {
    }

    private ExtractedText resolveExtractedText(byte[] bytes, ParseOptions opts) throws IOException {
        String text = extractText(bytes);
        if (!RpmApplyFormPdfScanDetector.isLikelyScanned(text)) {
            return new ExtractedText(text, false);
        }
        if (opts != null && opts.isEnableOcr() && ocrTextExtractor.isAvailable()) {
            OcrExtractOptions ocrOpts = OcrExtractOptions.from(opts);
            String ocrText = ocrTextExtractor.extractFromPdf(bytes, ocrOpts);
            if (StringUtils.isNotBlank(ocrText) && !RpmApplyFormPdfScanDetector.isLikelyScanned(ocrText)) {
                return new ExtractedText(ocrText, true);
            }
            throw RpmApplyFormParseException.parseFailed("OCR 未能识别有效文本",
                "扫描 PDF OCR 结果为空或不可用，请上传 docx 或改用手工录入。");
        }
        if (opts != null && opts.isEnableOcr() && !ocrTextExtractor.isAvailable()) {
            throw RpmApplyFormParseException.parseFailed("OCR 模块未启用",
                "已请求 OCR 但服务端未配置 Tesseract/Unlimited-OCR 实现，请上传 docx 或联系管理员。");
        }
        throw RpmApplyFormParseException.parseFailed("PDF 疑似扫描件，未提取到有效文本层",
            "可能为扫描件或图片 PDF。请上传 docx、启用 OCR（M2.5）或改用手工录入。");
    }

    private RpmApplyFormParseVo buildVo(String text, boolean viaOcr, byte[] pdfBytes, ParseOptions opts) throws IOException {
        if (opts != null && opts.getProgressCallback() != null) {
            opts.getProgressCallback().update(RpmApplyFormParseTask.STAGE_PARSE_TEMPLATE, 90);
        }

        String engineId = viaOcr ? ocrTextExtractor.engineId() : null;
        String normalized = viaOcr
            ? ocrTextPipeline.normalizeForTemplate(text, engineId)
            : RpmApplyFormPdfTextNormalizer.forTemplate(text);
        String memberBlock = viaOcr
            ? ocrTextPipeline.extractMemberBlock(text, engineId)
            : RpmApplyFormPdfTextNormalizer.extractMemberBlock(text);

        List<RpmProjectMemberBo> pdfMembers = viaOcr
            ? resolveOcrMembers(text, engineId, memberBlock)
            : RpmApplyFormMemberParser.parsePdfMemberBlock(memberBlock);

        boolean memberRegionOcrUsed = false;
        if (viaOcr && pdfBytes != null && ocrTextExtractor.isAvailable()
            && shouldRunMemberRegionOcr(pdfMembers, memberBlock)) {
            OcrExtractOptions ocrOpts = OcrExtractOptions.from(opts);
            String regionText = ocrTextExtractor.extractMemberRegionFromPdf(pdfBytes, ocrOpts);
            if (StringUtils.isNotBlank(regionText)) {
                List<RpmProjectMemberBo> regionMembers =
                    RpmApplyFormMemberParser.parseOcrMemberBlock(regionText);
                if (!regionMembers.isEmpty()) {
                    int beforeMerge = pdfMembers.size();
                    pdfMembers = RpmApplyFormMemberParser.mergeAndCapOcrMembers(pdfMembers, regionMembers);
                    memberRegionOcrUsed = pdfMembers.size() > beforeMerge || regionMembers.size() > beforeMerge;
                }
            }
        }

        RpmApplyFormParseVo vo = viaOcr
            ? RpmApplyFormTemplateParser.parseOcr(normalized, pdfMembers)
            : RpmApplyFormTemplateParser.parse(normalized, pdfMembers);
        if (memberRegionOcrUsed) {
            vo.getRecognizedFields().put("memberList", true);
        }
        vo.setTemplateName("华北有色科技研发项目申报表(pdf-文本回退)");
        if (pdfMembers.isEmpty()) {
            vo.getParseNotes().add("PDF 成员表未结构化识别，请手工维护成员信息");
        } else {
            String prefix = memberRegionOcrUsed ? "成员表区域高 DPI OCR 已解析（" : "PDF 成员表已按行解析（";
            vo.getParseNotes().add(prefix + pdfMembers.size() + " 人），职称/职务列请人工核对");
        }
        if (StringUtils.isNotBlank(vo.getReportingUnit()) && vo.getReportingUnit().length() > 80) {
            vo.setReportingUnit(null);
            vo.getParseNotes().add("PDF 封面填报单位识别异常，请手工填写");
        }
        RpmApplyFormParseSupport.applyMemberListHints(vo, opts);
        RpmApplyFormBudgetParseSupport.applyBudgetLines(vo, RpmApplyFormPdfBudgetReader.parse(text), opts);
        return vo;
    }

    private List<RpmProjectMemberBo> resolveOcrMembers(String rawText, String engineId, String memberBlock) {
        if (RpmApplyFormOcrEngineIds.UNLIMITED.equals(engineId)) {
            String rawMarkdown = RpmApplyFormUnlimitedOcrTextExtractorHolder.pollLastRawMarkdown();
            if (StringUtils.isNotBlank(rawMarkdown)) {
                List<RpmProjectMemberBo> fromTable = ocrTextPipeline.extractMarkdownMembers(rawMarkdown);
                if (!fromTable.isEmpty()) {
                    return fromTable;
                }
            }
        }
        return RpmApplyFormMemberParser.parseOcrMemberBlock(memberBlock);
    }

    private boolean shouldRunMemberRegionOcr(List<RpmProjectMemberBo> pdfMembers, String memberBlock) {
        if (ocrTextExtractor.supportsSinglePassMember()) {
            return false;
        }
        if (!ocrTextPipeline.isMemberRegionEnabled()) {
            return false;
        }
        if (!ocrTextPipeline.isMemberRegionFallbackOnly()) {
            return true;
        }
        int minMembers = ocrTextPipeline.memberRegionFallbackMinMembers();
        if (pdfMembers.size() >= minMembers) {
            return false;
        }
        return !hasMemberAnchors(memberBlock);
    }

    private static boolean hasMemberAnchors(String memberBlock) {
        if (StringUtils.isBlank(memberBlock)) {
            return false;
        }
        return memberBlock.contains("项目组主要成员") || memberBlock.contains("姓名")
            || memberBlock.contains("性别") || memberBlock.contains("年龄");
    }

    private static String extractText(byte[] pdfBytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        }
    }
}
