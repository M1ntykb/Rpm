package org.dromara.rpm.service.support.applyform;

import org.dromara.rpm.domain.vo.RpmApplyFormParseVo;

import java.io.InputStream;

/**
 * 申报表智能识别解析器统一接口（DOC / DOCX / PDF 可插拔）。
 *
 * @see RpmApplyFormDocParser
 * @see RpmApplyFormDocxParser
 * @see RpmApplyFormPdfBoxParser
 */
public interface IApplyFormParser {

    /**
     * 判断当前解析器是否支持该文件。
     *
     * @param filename 文件原始名称（建议包含后缀）
     * @param peek     可用于探测文件类型的输入流（需支持 mark/reset）
     * @return true 表示支持解析
     */
    boolean supports(String filename, InputStream peek);

    /**
     * 执行申报表解析。
     *
     * @param in   申报表文件输入流（调用方负责关闭）
     * @param opts 解析选项（可为 null，使用默认值）
     * @return 结构化识别结果
     * @throws RpmApplyFormParseException 当解析失败或格式不支持时抛出
     */
    RpmApplyFormParseVo parse(InputStream in, ParseOptions opts) throws RpmApplyFormParseException;
}
