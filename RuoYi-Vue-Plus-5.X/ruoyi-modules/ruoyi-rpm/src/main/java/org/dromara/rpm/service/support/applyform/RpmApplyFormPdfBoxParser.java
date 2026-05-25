package org.dromara.rpm.service.support.applyform;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

/**
 * PDF 申报表解析器（M1：PDFBox 文本提取 + 现有 TemplateParser 回退，不含表格结构化成员）。
 */
@Component
public class RpmApplyFormPdfBoxParser implements IApplyFormParser {

    private static final byte[] PDF_MAGIC = {'%', 'P', 'D', 'F'};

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
            String text = extractText(bytes);
            if (StringUtils.isBlank(text)) {
                throw RpmApplyFormParseException.parseFailed("PDF 未提取到文本",
                    "可能为扫描件或图片 PDF，M1 暂不支持 OCR，请上传 docx 或改用手工录入。");
            }
            RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text);
            vo.setTemplateName("华北有色科技研发项目申报表(pdf-文本回退)");
            vo.getParseNotes().add("PDF 已回退为纯文本解析，成员职称/职务分列可能不准确，请人工核对");
            if (vo.getMemberList().isEmpty()) {
                vo.getParseNotes().add("PDF 成员表未结构化识别，请手工维护成员信息");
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

    private static String extractText(byte[] pdfBytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        }
    }
}
