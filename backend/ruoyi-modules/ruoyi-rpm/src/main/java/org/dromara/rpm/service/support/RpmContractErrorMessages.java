package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 合同模块错误（5205xx）
 */
public final class RpmContractErrorMessages {

    private RpmContractErrorMessages() {
    }

    public static ServiceException notFound() {
        return new ServiceException("合同不存在", 520501);
    }

    public static ServiceException nameRequired() {
        return new ServiceException("合同名称不能为空", 520502);
    }

    public static ServiceException deletePartialMissing() {
        return new ServiceException("部分合同不存在或无权删除", 520503);
    }
}
