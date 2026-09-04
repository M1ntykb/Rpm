package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.vo.RpmBatchApproveResultVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmBatchApproveExecutorTest {

    @Test
    void unknownException_shouldUseStableCopy() {
        RpmBatchApproveResultVo result = RpmBatchApproveExecutor.execute(List.of(1L, 2L), id -> {
            if (id == 1L) {
                throw new IllegalStateException("### Error querying database. Cause: SQLException: SELECT * FROM t_secret");
            }
        });
        assertEquals(2, result.getTotalCount());
        assertEquals(1, result.getSuccessCount());
        assertEquals(1, result.getFailCount());
        RpmBatchApproveResultVo.FailItem fail = result.getFailures().get(0);
        assertEquals(1L, fail.getId());
        assertEquals(RpmBatchApproveExecutor.ERROR_ITEM_FAILED, fail.getErrorCode());
        assertEquals(RpmBatchApproveExecutor.MSG_ITEM_FAILED, fail.getReason());
        assertTrue(fail.getReason() == null || !fail.getReason().contains("SELECT"));
    }

    @Test
    void serviceException_shouldKeepBusinessCodeAndMessage() {
        RpmBatchApproveResultVo result = RpmBatchApproveExecutor.execute(List.of(9L), id -> {
            throw new ServiceException("项目不存在", 520109);
        });
        assertEquals(1, result.getFailCount());
        assertEquals("520109", result.getFailures().get(0).getErrorCode());
        assertEquals("项目不存在", result.getFailures().get(0).getReason());
    }
}
