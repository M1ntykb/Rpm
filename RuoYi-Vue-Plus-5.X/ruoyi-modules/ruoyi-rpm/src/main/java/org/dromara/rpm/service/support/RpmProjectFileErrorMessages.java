package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 项目材料域统一业务异常（错误码段 {@code 5206xx}）。
 */
public final class RpmProjectFileErrorMessages {

    private RpmProjectFileErrorMessages() {
    }

    /** 附件不存在。 */
    public static final int CODE_NOT_FOUND = 520601;
    /** 删除时部分附件不存在。 */
    public static final int CODE_DELETE_PARTIAL_MISSING = 520602;
    /** 材料类型无效或已停用。 */
    public static final int CODE_DOC_TYPE_INVALID = 520603;

    public static final String NOT_FOUND = "附件不存在";
    public static final String DELETE_PARTIAL_MISSING = "附件不存在或已删除";
    public static final String DOC_TYPE_INVALID = "材料类型无效或已停用";

    public static ServiceException notFound() {
        return new ServiceException(NOT_FOUND, CODE_NOT_FOUND);
    }

    public static ServiceException deletePartialMissing() {
        return new ServiceException(DELETE_PARTIAL_MISSING, CODE_DELETE_PARTIAL_MISSING);
    }

    public static ServiceException docTypeInvalid() {
        return new ServiceException(DOC_TYPE_INVALID, CODE_DOC_TYPE_INVALID);
    }
}
