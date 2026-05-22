package org.dromara.rpm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 人事主数据对接配置（{@code rpm.hr.*}，RPM-EPIC-BUDVER M3 占位）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "rpm.hr")
public class RpmHrMasterProperties {

    /** LOCAL：回落系统用户；EXTERNAL：外部人事接口占位 */
    private String provider = "LOCAL";

    /** 锁定预算版本前是否自动同步负责人 */
    private boolean syncOnLock = true;

    private External external = new External();

    @Data
    public static class External {
        private boolean enabled = false;
        private String baseUrl = "";
        /** 占位：未实现真实 HTTP 时是否回落 LOCAL */
        private boolean fallbackToLocal = true;
    }
}
