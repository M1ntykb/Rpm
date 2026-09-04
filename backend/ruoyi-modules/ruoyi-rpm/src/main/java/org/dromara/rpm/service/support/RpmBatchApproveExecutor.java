package org.dromara.rpm.service.support;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.vo.RpmBatchApproveResultVo;

import java.util.List;

/**
 * 批量审批逐条执行：调用方不得标注 {@code @Transactional}，以便每条走独立事务。
 */
@Slf4j
public final class RpmBatchApproveExecutor {

    public static final String ERROR_ITEM_FAILED = "ITEM_FAILED";
    public static final String MSG_ITEM_FAILED = "单项处理失败，请稍后重试";
    public static final String ERROR_BUSINESS = "BUSINESS_ERROR";

    private RpmBatchApproveExecutor() {
    }

    @FunctionalInterface
    public interface ItemAction {
        void run(Long id);
    }

    public static RpmBatchApproveResultVo execute(List<Long> ids, ItemAction action) {
        RpmBatchApproveResultVo result = new RpmBatchApproveResultVo();
        if (ids == null || ids.isEmpty() || action == null) {
            return result;
        }
        result.setTotalCount(ids.size());
        for (Long id : ids) {
            try {
                action.run(id);
                result.addSuccess();
            } catch (Exception ex) {
                recordFailure(result, id, ex);
            }
        }
        return result;
    }

    public static void recordFailure(RpmBatchApproveResultVo result, Long id, Exception ex) {
        if (ex instanceof ServiceException se) {
            String code = se.getCode() != null ? String.valueOf(se.getCode()) : ERROR_BUSINESS;
            result.addFailure(id, code, se.getMessage());
            return;
        }
        log.warn("batch approve item failed id={}", id, ex);
        result.addFailure(id, ERROR_ITEM_FAILED, MSG_ITEM_FAILED);
    }
}
