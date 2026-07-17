package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 发票模块错误（5204xx）
 */
public final class RpmInvoiceErrorMessages {

    private RpmInvoiceErrorMessages() {
    }

    public static ServiceException notFound() {
        return new ServiceException("发票记录不存在", 520401);
    }

    public static ServiceException ossRequired() {
        return new ServiceException("请先上传发票文件", 520402);
    }

    public static ServiceException projectRequired() {
        return new ServiceException("请选择项目", 520403);
    }

    public static ServiceException toExecutionEmpty() {
        return new ServiceException("请选择要入账的发票", 520404);
    }

    public static ServiceException amountRequired() {
        return new ServiceException("价税合计无效，无法入账", 520405);
    }

    public static ServiceException deletePartialMissing() {
        return new ServiceException("部分发票记录不存在或无权删除", 520406);
    }
}
