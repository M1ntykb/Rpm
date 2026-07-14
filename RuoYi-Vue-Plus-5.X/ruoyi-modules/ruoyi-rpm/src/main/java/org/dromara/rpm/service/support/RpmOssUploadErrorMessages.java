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

    public static final String PROJECT_REQUIRED = "项目ID不能为空";
    public static final String PROJECT_NOT_FOUND = "项目不存在";
    public static final String CATEGORY_INVALID = "附件类别无效";
    public static final String ZONE_INVALID = "存储分区无效";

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
}
