package org.dromara.rpm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 审批超时催办配置（{@code rpm.approval-urge.*}）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "rpm.approval-urge")
public class RpmApprovalUrgeProperties {

    /** 是否启用审批超时催办扫描 */
    private boolean enabled = true;

    /** 审批停留阈值（自然日）：超过未办结则催办申请人及审批角色 */
    private int thresholdDays = 3;
}
