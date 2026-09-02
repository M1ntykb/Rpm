package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * RPM OSS 上传域统一业务异常（错误码段 {@code 520941~520944}）。
 */
public final class RpmOssUploadErrorMessages {

    /** 项目 ID 不能为空。 */
    public static final int CODE_PROJECT_REQUIRED = 520941;
    /** 项目不存在。 */
    public static final int CODE_PROJECT_NOT_FOUND = 520942;
    /** 附件类别无效。 */
    public static final int CODE_CATEGORY_INVALID = 520943;
    /** 存储分区无效。 */
    public static final int CODE_ZONE_INVALID = 520944;
    /** 上传文件不能为空。 */
    public static final int CODE_FILE_REQUIRED = 520945;
    /** 文件类型不允许。 */
    public static final int CODE_FILE_TYPE_NOT_ALLOWED = 520946;
    /** 文件大小超限。 */
    public static final int CODE_FILE_SIZE_EXCEEDED = 520947;
    /** 文件内容与后缀不符。 */
    public static final int CODE_FILE_CONTENT_MISMATCH = 520948;

    public static final String PROJECT_REQUIRED = "项目ID不能为空";
    public static final String PROJECT_NOT_FOUND = "项目不存在";
    public static final String CATEGORY_INVALID = "附件类别无效";
    public static final String ZONE_INVALID = "存储分区无效";
    public static final String FILE_REQUIRED = "上传文件不能为空";
    public static final String FILE_TYPE_NOT_ALLOWED = "不支持的文件类型（仅允许办公文档/图片/压缩包等）";
    public static final String FILE_SIZE_EXCEEDED = "文件大小超过 50MB 限制";
    public static final String FILE_CONTENT_MISMATCH = "文件内容与扩展名不符，请上传原始文件";

    private RpmOssUploadErrorMessages() {
    }

    public static ServiceException projectRequired() {
        return new ServiceException(PROJECT_REQUIRED, CODE_PROJECT_REQUIRED);
    }

    public static ServiceException projectNotFound() {
        return new ServiceException(PROJECT_NOT_FOUND, CODE_PROJECT_NOT_FOUND);
    }

    public static ServiceException categoryInvalid() {
        return new ServiceException(CATEGORY_INVALID, CODE_CATEGORY_INVALID);
    }

    public static ServiceException zoneInvalid() {
        return new ServiceException(ZONE_INVALID, CODE_ZONE_INVALID);
    }

    public static ServiceException fileRequired() {
        return new ServiceException(FILE_REQUIRED, CODE_FILE_REQUIRED);
    }

    public static ServiceException fileTypeNotAllowed() {
        return new ServiceException(FILE_TYPE_NOT_ALLOWED, CODE_FILE_TYPE_NOT_ALLOWED);
    }

    public static ServiceException fileSizeExceeded() {
        return new ServiceException(FILE_SIZE_EXCEEDED, CODE_FILE_SIZE_EXCEEDED);
    }

    public static ServiceException fileContentMismatch() {
        return new ServiceException(FILE_CONTENT_MISMATCH, CODE_FILE_CONTENT_MISMATCH);
    }
}
