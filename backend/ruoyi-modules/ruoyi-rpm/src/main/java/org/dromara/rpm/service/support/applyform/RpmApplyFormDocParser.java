package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.bo.RpmApplyFormBudgetLineBo;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Word 97-2003 .doc 申报表解析器（与 docx 共用 TemplateParser / 表格行列逻辑）。
 */
@Component
@Order(10)
public class RpmApplyFormDocParser implements IApplyFormParser {

    /** OLE2 复合文档（.doc / .xls 等）文件头 */
    private static final byte[] OLE_MAGIC = {(byte) 0xD0, (byte) 0xCF, (byte) 0x11, (byte) 0xE0};

    private static final byte[] ZIP_MAGIC = {0x50, 0x4B, 0x03, 0x04};

    @Override
    public boolean supports(String filename, InputStream peek) {
        if (RpmApplyFormParserSupport.hasSuffix(filename, "docx")) {
            return false;
        }
        if (RpmApplyFormParserSupport.hasSuffix(filename, "doc")) {
            return true;
        }
        try {
            return RpmApplyFormParserSupport.startsWithMagic(peek, OLE_MAGIC)
                && !RpmApplyFormParserSupport.startsWithMagic(peek, ZIP_MAGIC);
        } catch (IOException ex) {
            return false;
        }
    }

    @Override
    public RpmApplyFormParseVo parse(InputStream in, ParseOptions opts) throws RpmApplyFormParseException {
        try {
            byte[] bytes = RpmApplyFormParserSupport.readAllBytes(in);
            String text = RpmApplyFormDocLegacyTextExtractor.extractText(bytes);
            List<RpmProjectMemberBo> tableMembers = RpmApplyFormDocLegacyStructureReader.parseMembers(bytes);
            RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text, tableMembers);
            vo.setTemplateName(RpmApplyFormTemplateParser.templateNameForDoc());
            RpmApplyFormBodyStructureReader.enrichFromDoc(bytes, vo);
            RpmApplyFormTemplateParser.refreshSectionBoundaries(vo);
            RpmApplyFormTemplateParser.refreshRecognizedFields(vo);
            vo.getParseNotes().add(0, "已从 .doc 格式识别；复杂版式建议另存为 .docx 后重新识别以提高表格精度");
            if (tableMembers.isEmpty()) {
                vo.getParseNotes().add("成员表未按表格结构识别，已回退文本解析，请核对成员列");
            }
            RpmApplyFormParseSupport.applyMemberListHints(vo, opts);
            applyBudget(vo, bytes, text, opts);
            return vo;
        } catch (IOException ex) {
            throw RpmApplyFormParseException.parseFailed(ex.getMessage(),
                "doc 文件读取或解析失败，请确认文件未损坏；可尝试在 Word 中另存为 .docx 后重试。");
        } catch (Exception ex) {
            throw RpmApplyFormParseException.parseFailed(ex.getMessage(),
                "申报表 doc 解析异常，请核对样表格式或改用手工录入。");
        }
    }

    private void applyBudget(RpmApplyFormParseVo vo, byte[] bytes, String text, ParseOptions opts) {
        try {
            List<RpmApplyFormBudgetLineBo> budget = RpmApplyFormDocLegacyBudgetReader.parse(bytes);
            if (!RpmApplyFormBudgetParser.hasRecognizedAmounts(budget)) {
                budget = RpmApplyFormBudgetParser.parseFromText(text);
            }
            RpmApplyFormBudgetParseSupport.applyBudgetLines(vo, budget, opts);
        } catch (IOException ex) {
            vo.getParseNotes().add("预算表表格读取失败，已尝试文本回退");
            RpmApplyFormBudgetParseSupport.applyBudgetLines(vo, RpmApplyFormBudgetParser.parseFromText(text), opts);
        }
    }

    RpmApplyFormParseVo parseBytes(byte[] bytes) throws RpmApplyFormParseException {
        try (InputStream in = new ByteArrayInputStream(bytes)) {
            return parse(in, ParseOptions.defaults());
        } catch (IOException ex) {
            throw RpmApplyFormParseException.parseFailed(ex.getMessage(), "doc 流关闭失败");
        }
    }
}
