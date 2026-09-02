package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 批量审批结果（逐条容错：单条失败不影响其余，失败项带原因返回前端展示）。
 */
@Data
public class RpmBatchApproveResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private int totalCount;

    private int successCount;

    private int failCount;

    private List<FailItem> failures = new ArrayList<>();

    @Data
    public static class FailItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        private Long id;

        private String reason;

        public FailItem(Long id, String reason) {
            this.id = id;
            this.reason = reason;
        }
    }

    public void addSuccess() {
        this.successCount++;
    }

    public void addFailure(Long id, String reason) {
        this.failCount++;
        this.failures.add(new FailItem(id, reason));
    }
}
