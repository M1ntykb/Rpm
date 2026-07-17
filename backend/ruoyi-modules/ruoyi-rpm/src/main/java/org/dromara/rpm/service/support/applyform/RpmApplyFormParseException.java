package org.dromara.rpm.service.support.applyform;

/**
 * 申报表智能识别解析异常（520307–520308，与里程碑 520301–520306 错开）。
 * <p>不继承 {@link org.dromara.common.core.exception.ServiceException}（其为 final），
 * 由 {@link org.dromara.rpm.service.impl.RpmProjectApplyFormParseServiceImpl} 转换为业务异常抛出。
 */
public class RpmApplyFormParseException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public static final int CODE_UNSUPPORTED = 520307;
    public static final int CODE_PARSE_FAILED = 520308;

    private final int code;

    /** 给用户/前端的友好提示信息（可直接展示） */
    private final String parseNotes;

    public RpmApplyFormParseException(int code, String message, String parseNotes) {
        super(message);
        this.code = code;
        this.parseNotes = parseNotes;
    }

    public RpmApplyFormParseException(int code, String message, Throwable cause, String parseNotes) {
        super(message, cause);
        this.code = code;
        this.parseNotes = parseNotes;
    }

    public int getCode() {
        return code;
    }

    public String getParseNotes() {
        return parseNotes;
    }

    public static RpmApplyFormParseException unsupportedFormat(String filename) {
        return new RpmApplyFormParseException(
            CODE_UNSUPPORTED,
            "不支持的申报表格式：" + filename,
            "当前仅支持标准 .doc / .docx / .pdf 申报表，请确认文件类型或改用手工录入。"
        );
    }

    public static RpmApplyFormParseException parseFailed(String reason, String parseNotes) {
        return new RpmApplyFormParseException(CODE_PARSE_FAILED, "申报表解析失败：" + reason, parseNotes);
    }
}
