package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;

/**
 * 历史项目归档业务异常（5209xx）。
 * <p>勿与 {@link RpmProjectLifecycleErrorMessages} 的 5208xx 混用，避免前端误映射。</p>
 */
public final class RpmHistoricalArchiveErrorMessages {

    private RpmHistoricalArchiveErrorMessages() {
    }

    public static final int CODE_NOT_HISTORICAL_DRAFT = 520901;
    public static final int CODE_CONFIRM_VALIDATION = 520902;
    public static final int CODE_SUPPLEMENT_FORBIDDEN = 520903;
    public static final int CODE_SUPPLEMENT_NOT_OPEN = 520904;
    public static final int CODE_DELETE_FORBIDDEN = 520905;

    public static ServiceException notHistoricalDraft() {
        return new ServiceException("仅历史补录草稿可执行该操作", CODE_NOT_HISTORICAL_DRAFT);
    }

    public static ServiceException confirmValidation(String detail) {
        return new ServiceException("确认归档校验未通过：" + detail, CODE_CONFIRM_VALIDATION);
    }

    public static ServiceException supplementForbidden() {
        return new ServiceException("仅已结题或已归档项目可补全资料", CODE_SUPPLEMENT_FORBIDDEN);
    }

    public static ServiceException supplementNotOpen() {
        return new ServiceException("请先打开资料补全编辑态", CODE_SUPPLEMENT_NOT_OPEN);
    }

    public static ServiceException deleteForbidden() {
        return new ServiceException("仅历史补录草稿可删除", CODE_DELETE_FORBIDDEN);
    }
}
