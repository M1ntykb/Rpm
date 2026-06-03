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
 * DOCX 申报表解析器（委托现有 TemplateParser + StructureReader，行为与 M1 前一致）。
 */
@Component
@Order(20)
public class RpmApplyFormDocxParser implements IApplyFormParser {

    private static final byte[] ZIP_MAGIC = {0x50, 0x4B, 0x03, 0x04};

    @Override
    public boolean supports(String filename, InputStream peek) {
        if (RpmApplyFormParserSupport.hasSuffix(filename, "docx")) {
            return true;
        }
        try {
            return RpmApplyFormParserSupport.startsWithMagic(peek, ZIP_MAGIC);
        } catch (IOException ex) {
            return false;
        }
    }

    @Override
    public RpmApplyFormParseVo parse(InputStream in, ParseOptions opts) throws RpmApplyFormParseException {
        try {
            byte[] bytes = RpmApplyFormParserSupport.readAllBytes(in);
            String text = RpmApplyFormDocxTextExtractor.extractText(bytes);
            List<RpmProjectMemberBo> tableMembers = RpmApplyFormDocxStructureReader.parseMembers(bytes);
            RpmApplyFormParseVo vo = RpmApplyFormTemplateParser.parse(text, tableMembers);
            RpmApplyFormBodyStructureReader.enrichFromDocx(bytes, vo);
            RpmApplyFormTemplateParser.refreshSectionBoundaries(vo);
            RpmApplyFormTemplateParser.refreshRecognizedFields(vo);
            if (tableMembers.isEmpty()) {
                vo.getParseNotes().add("成员表未按表格结构识别，已回退文本解析，请核对成员列");
            }
            RpmApplyFormParseSupport.applyMemberListHints(vo, opts);
            applyBudget(vo, bytes, text, opts);
            return vo;
        } catch (IOException ex) {
            throw RpmApplyFormParseException.parseFailed(ex.getMessage(),
                "docx 文件读取或解析失败，请确认文件未损坏后重试。");
        } catch (Exception ex) {
            throw RpmApplyFormParseException.parseFailed(ex.getMessage(),
                "申报表 docx 解析异常，请核对样表格式或改用手工录入。");
        }
    }

    private void applyBudget(RpmApplyFormParseVo vo, byte[] bytes, String text, ParseOptions opts) {
        try {
            List<RpmApplyFormBudgetLineBo> budget = RpmApplyFormDocxBudgetReader.parse(bytes);
            if (!RpmApplyFormBudgetParser.hasRecognizedAmounts(budget)) {
                budget = RpmApplyFormBudgetParser.parseFromText(text);
            }
            RpmApplyFormBudgetParseSupport.applyBudgetLines(vo, budget, opts);
        } catch (IOException ex) {
            vo.getParseNotes().add("预算表表格读取失败，已尝试文本回退");
            RpmApplyFormBudgetParseSupport.applyBudgetLines(vo, RpmApplyFormBudgetParser.parseFromText(text), opts);
        }
    }

    /** 便于单测：直接从字节解析 */
    RpmApplyFormParseVo parseBytes(byte[] bytes) throws RpmApplyFormParseException {
        try (InputStream in = new ByteArrayInputStream(bytes)) {
            return parse(in, ParseOptions.defaults());
        } catch (IOException ex) {
            throw RpmApplyFormParseException.parseFailed(ex.getMessage(), "docx 流关闭失败");
        }
    }
}
