package org.dromara.rpm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 预算执行预警配置（{@code rpm.budget-warn.*}）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "rpm.budget-warn")
public class RpmBudgetWarnProperties {

    /** 是否启用预算执行预警扫描 */
    private boolean enabled = true;

    /** 执行率预警档位（百分比，0-100）：达到即提醒负责人与申报成员；100% 用尽档始终生效 */
    private int rateThresholdPercent = 80;

    /** 「预算未启动」判定窗口（月）：项目进入在研超过该月数且窗口内零执行额时提醒 */
    private int idleMonths = 3;
}
